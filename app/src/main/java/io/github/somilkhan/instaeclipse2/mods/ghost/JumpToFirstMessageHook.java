package io.github.somilkhan.instaeclipse2.mods.ghost;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import android.widget.ViewAnimator;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.ghost.CurrentThreadTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Jump to the first message of a DM thread (#244).
 *
 * <p>Registers a "jump" entry in the thread header menu. Tapping it repeatedly drives the
 * thread's message RecyclerView to its oldest end until Instagram has loaded every older page:
 * each tick steps the list a pixel off its old end and back (Instagram only asks for an older
 * page on a real scroll toward that end, not on a jump), then layout-scrolls to the old-end row.
 * Progress is judged by the adapter's row count and by the oldest loaded message's timestamp,
 * so a page still counts when the list lets its newest rows go. When Instagram's own
 * load-more/retry row is showing at the old end it is tapped; when it stops offering pages and
 * nothing has changed for a while, the first message is scrolled into place at the top.
 *
 * <p>Fail-safe: if no message list can be found, nothing is touched — no synthetic input is
 * ever dispatched into the thread.
 */
public class JumpToFirstMessageHook {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** How often the list is driven to its old end and looked at again. */
    private static final long TICK_MS = 450;
    /** Ticks with nothing new in a row before the chat counts as fully loaded. */
    private static final int STALL_TICKS = 24;
    /** The longest a page shown as loading is waited for, in ticks (about a minute). */
    private static final int LOADING_TICKS = (int) (60_000 / TICK_MS);
    /** Taps on Instagram's retry/load-more row before the jump stops asking. */
    private static final int END_TAPS = 3;
    /** Ticks between two of those taps, so Instagram has time to show the page loading. */
    private static final int TAP_GAP = 4;
    /** Pixels the list steps off its old end and back to ask for an older page. */
    private static final int ASK_STEP = 1;
    /** Layout passes a found row is waited for before it is left where the list put it. */
    private static final int TOP_TRIES = 5;
    /** How long the message list is looked for before giving up (tries x delay). */
    private static final int FIND_TRIES = 10;
    private static final long FIND_MS = 300;
    /** Overall cap for one jump, as before. */
    private static final long CAP_MS = 5 * 60_000L;
    /** How deep under a row Instagram's old-end row is looked for. */
    private static final int END_DEPTH = 3;

    /** Instagram's row at a chat's old end: a page loading, load more, retry, or nothing more. */
    private static final String LOAD_MORE_CLASS = "com.instagram.ui.widget.loadmore.LoadMoreButton";
    private static final int END_NONE = -1;
    private static final int END_EMPTY = 0;
    private static final int END_LOADING = 1;
    private static final int END_MORE = 2;
    private static final int END_RETRY = 3;

    private static int threadHeaderId, actionBarEndId;
    private static volatile Runnable running;

    /** Element class -> its timestamp field (direct, or nested one level down). */
    private static final Map<Class<?>, Field> TIME_FIELDS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, Field[]> TIME_NESTED =
            Collections.synchronizedMap(new WeakHashMap<>());
    /** Element classes already known to carry no readable time, so ticks don't rescan them. */
    private static final Set<Class<?>> NO_TIME =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public void install() {
        CurrentThreadTracker.addListener((activity, threadId) -> {
            if (!FeatureFlags.jumpToFirstMessage) return;
            final int[] tries = {0};
            MAIN.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (inject(activity)) return;
                    if (++tries[0] < 15) MAIN.postDelayed(this, 300);
                    else ModuleLog.line("(IE|JumpFirst) ⚠️ gave up: header=" + (threadHeaderId != 0 && activity.findViewById(threadHeaderId) != null)
                            + " unsentBtn=" + (activity.getWindow().getDecorView().findViewWithTag("ie_unsent_btn") != null)
                            + " endBtns=" + (actionBarEndId != 0 && activity.findViewById(actionBarEndId) != null));
                }
            }, 300);
        });
        ModuleLog.line("(IE|JumpFirst) ✅ installed");
    }

    @SuppressLint("DiscouragedApi")
    /** Returns true once the entry is in the thread menu (or can't be placed in this screen). */
    static boolean inject(Activity a) {
        try {
            if (threadHeaderId == 0) {
                threadHeaderId = a.getResources().getIdentifier("direct_thread_header", "id", a.getPackageName());
                actionBarEndId = a.getResources().getIdentifier("action_bar_end_action_buttons", "id", a.getPackageName());
            }
            View header = threadHeaderId != 0 ? a.findViewById(threadHeaderId) : null;
            // Header may be Compose (457): registration still proceeds — ThreadHeaderMenu
            // falls back to its header long-press gesture when no View button can be placed.
            if (header == null && !ThreadHeaderMenu.has(a, "jump")) {
                if (ThreadHeaderMenu.add(a, "jump", I18n.t(a, R.string.ig_jump_first_message), () -> toggle(a))) {
                    FeatureStatusTracker.setHooked("JumpToFirstMessage");
                    ModuleLog.line("(IE|JumpFirst) ✅ added to the thread menu (fallback)");
                }
                return true;
            }
            if (ThreadHeaderMenu.has(a, "jump")) {
                FeatureStatusTracker.setHooked("JumpToFirstMessage");
                return true;
            }
            if (ThreadHeaderMenu.add(a, "jump", I18n.t(a, R.string.ig_jump_first_message), () -> toggle(a))) {
                FeatureStatusTracker.setHooked("JumpToFirstMessage");
                ModuleLog.line("(IE|JumpFirst) ✅ added to the thread menu");
            }
            return true;
        } catch (Throwable t) {
            ModuleLog.line("(IE|JumpFirst) ⚠️ inject: " + t);
            return true;
        }
    }

    private static void toggle(Activity a) {
        run(a, null);
    }

    /** Jumps to the first message; {@code onDone} runs once it is reached, the list is missing,
     *  or the cap hits — not when the user stops it. Tapping again stops. */
    static void run(Activity a, Runnable onDone) {
        if (running != null) {
            MAIN.removeCallbacks(running);
            running = null;
            io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(a, I18n.t(a, R.string.ig_jump_first_stopped), Toast.LENGTH_SHORT).show();
            return;
        }
        final View decor = a.getWindow().getDecorView();
        final int[] tries = {0};
        Runnable finder = new Runnable() {
            @Override
            public void run() {
                if (running != this) return;
                View list = findMessageList(decor);
                if (list != null) {
                    io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(a, I18n.t(a, R.string.ig_jump_first_loading), Toast.LENGTH_SHORT).show();
                    PagerRun pager = new PagerRun(a, list, onDone);
                    running = pager;
                    MAIN.post(pager);
                    return;
                }
                if (++tries[0] < FIND_TRIES) {
                    MAIN.postDelayed(this, FIND_MS);
                    return;
                }
                // Fail-safe: no list, no touching the thread.
                running = null;
                ModuleLog.line("(IE|JumpFirst) ⚠️ message list not found — not jumping");
                if (onDone != null) onDone.run();
            }
        };
        running = finder;
        MAIN.post(finder);
    }

    /** One jump: drives one list to its old end until nothing older loads, then puts the
     *  first message at the top. One tick per look; the list is re-read every tick. */
    private static final class PagerRun implements Runnable {
        private final Activity activity;
        private final View list;
        private final Runnable onDone;
        private final long startedAt = System.currentTimeMillis();
        /** Which end the oldest message sits at once the rows have shown it: 0 unknown, 1 first row, 2 last row. */
        private int oldSide;
        private int lastCount = -1;
        private long lastOldestStamp;
        private int stalls;
        private int waits;
        private int taps;
        private int lastTapTick = -TAP_GAP;
        private int tickNo;
        private int lastEnd = END_NONE;
        private boolean done;

        PagerRun(Activity activity, View list, Runnable onDone) {
            this.activity = activity;
            this.list = list;
            this.onDone = onDone;
        }

        @Override
        public void run() {
            if (done || running != this) return;
            if (!list.isAttachedToWindow() || System.currentTimeMillis() - startedAt > CAP_MS) {
                ModuleLog.line("(IE|JumpFirst) ⚠️ jump timed out");
                finish(readSnapshot(list), true);
                return;
            }
            tickNo++;
            Snapshot snap = readSnapshot(list);
            boolean olderPage = snap.oldestStamp > 0
                    && (lastOldestStamp == 0 || snap.oldestStamp < lastOldestStamp);
            if (snap.count != lastCount || olderPage) {
                stalls = 0;
                waits = 0;
                taps = 0;
                lastEnd = END_NONE;
            } else if (snap.count > 0) {
                lastEnd = endState(list);
                if (lastEnd == END_LOADING && waits < LOADING_TICKS) {
                    waits++;
                } else if ((lastEnd == END_RETRY || lastEnd == END_MORE) && taps < END_TAPS
                        && tickNo - lastTapTick >= TAP_GAP && pressEnd(list)) {
                    taps++;
                    lastTapTick = tickNo;
                    stalls = 0;
                } else {
                    stalls++;
                }
            }
            lastCount = snap.count;
            if (snap.oldestStamp > 0) lastOldestStamp = snap.oldestStamp;
            if (stalls >= STALL_TICKS) {
                boolean stoppedShort = lastEnd == END_LOADING || lastEnd == END_RETRY || lastEnd == END_MORE;
                finish(snap, stoppedShort);
                return;
            }
            toOldest(snap);
            MAIN.postDelayed(this, TICK_MS);
        }

        private void finish(Snapshot snap, boolean stoppedShort) {
            if (done) return;
            done = true;
            if (running == this) running = null;
            int position = snap.oldestPos >= 0 ? snap.oldestPos : oldEndPos(snap);
            if (snap.count > 0 && position >= 0) {
                jumpToPosition(position);
                alignTop(position, snap.messageRows);
            }
            ModuleLog.line("(IE|JumpFirst) jump finished: count=" + snap.count
                    + " firstPos=" + snap.oldestPos + " stoppedShort=" + stoppedShort);
            io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(activity,
                    I18n.t(activity, stoppedShort ? R.string.ig_jump_first_stopped : R.string.ig_jump_first_done),
                    Toast.LENGTH_SHORT).show();
            if (onDone != null) onDone.run();
        }

        /** The row at the old end: the end the oldest message sits toward, else the end the
         *  layout puts it at. Latched once the rows themselves have shown it. */
        private int oldEndPos(Snapshot snap) {
            if (snap.count <= 0) return -1;
            if (oldSide == 0 && snap.oldestPos >= 0 && snap.newestPos >= 0
                    && snap.oldestPos != snap.newestPos) {
                oldSide = snap.oldestPos < snap.newestPos ? 1 : 2;
            }
            if (oldSide != 0) return oldSide == 1 ? 0 : snap.count - 1;
            return isReversed() ? snap.count - 1 : 0;
        }

        private boolean isReversed() {
            try {
                Object manager = layoutManager();
                if (manager == null) return false;
                return Boolean.TRUE.equals(
                        manager.getClass().getMethod("isLayoutReversed").invoke(manager));
            } catch (Throwable ignored) {
                return false;
            }
        }

        /**
         * Asks Instagram for an older page if the list is at its old end, then scrolls it there.
         * Instagram requests an older page only from a scroll that moves toward the old end with
         * that end's row on screen; sitting at the end leaves no room to move that way, so the
         * list steps off the end and straight back before the layout jump.
         */
        private void toOldest(Snapshot snap) {
            try {
                int end = oldEndPos(snap);
                if (end < 0) return;
                int toward = end == 0 ? -ASK_STEP : ASK_STEP;
                list.scrollBy(0, -toward);
                list.scrollBy(0, toward);
                jumpToPosition(end);
            } catch (Throwable t) {
                ModuleLog.line("(IE|JumpFirst) ⚠️ toOldest: " + t);
            }
        }

        private boolean jumpToPosition(int position) {
            try {
                Object manager = layoutManager();
                if (manager == null) return false;
                manager.getClass().getMethod("scrollToPosition", int.class).invoke(manager, position);
                return true;
            } catch (Throwable t) {
                ModuleLog.line("(IE|JumpFirst) ⚠️ scrollToPosition: " + t);
                return false;
            }
        }

        /**
         * Scrolls [position]'s row, with the rows right above it that hold no message (a date
         * stamp, the chat's start), to the top of the list. Retried over a few layout passes
         * while the list hasn't laid the row out yet.
         */
        private void alignTop(final int position, final Set<Integer> messageRows) {
            MAIN.post(new Runnable() {
                private int tries = TOP_TRIES;

                @Override
                public void run() {
                    if (!alignTopOnce(position, messageRows) && --tries > 0) MAIN.post(this);
                }
            });
        }

        private boolean alignTopOnce(int position, Set<Integer> messageRows) {
            try {
                Object manager = layoutManager();
                if (manager == null) return true;
                Method find = manager.getClass().getMethod("findViewByPosition", int.class);
                View row = (View) find.invoke(manager, position);
                if (row == null) return false;
                // Which way the rows above run depends on the layout; read it off the screen.
                int step = 0;
                for (int side : new int[]{1, -1}) {
                    View next = (View) find.invoke(manager, position + side);
                    if (next != null && next.getTop() < row.getTop()) {
                        step = side;
                        break;
                    }
                }
                View top = row;
                if (step != 0) {
                    for (int at = position + step; !messageRows.contains(at); at += step) {
                        View above = (View) find.invoke(manager, at);
                        if (above == null || above.getTop() >= top.getTop()) break;
                        top = above;
                    }
                }
                int by = top.getTop() - list.getPaddingTop();
                if (by != 0) list.scrollBy(0, by);
            } catch (Throwable t) {
                ModuleLog.line("(IE|JumpFirst) ⚠️ align top: " + t);
            }
            return true;
        }

        private Object layoutManager() {
            try {
                return list.getClass().getMethod("getLayoutManager").invoke(list);
            } catch (Throwable ignored) {
                return null;
            }
        }
    }

    /** What one look at the list found: its row count, and the oldest/newest loaded messages
     *  with the rows that hold them. Stamps are 0 and positions -1 when they can't be read. */
    private static final class Snapshot {
        int count;
        long oldestStamp;
        int oldestPos = -1;
        long newestStamp;
        int newestPos = -1;
        final Set<Integer> messageRows = new HashSet<>();
    }

    private static Snapshot readSnapshot(View list) {
        Snapshot snap = new Snapshot();
        try {
            Object adapter = adapterOf(list);
            snap.count = adapter == null ? 0 : countOf(adapter);
            if (adapter == null || snap.count <= 0) return snap;
            List<?> items = itemListOf(adapter, snap.count);
            if (items == null) return snap;
            int n = Math.min(items.size(), snap.count);
            for (int i = 0; i < n; i++) {
                Object element = items.get(i);
                if (element == null) continue;
                long stamp = stampOf(element);
                if (stamp <= 0) continue;
                snap.messageRows.add(i);
                if (snap.oldestPos < 0 || stamp < snap.oldestStamp) {
                    snap.oldestStamp = stamp;
                    snap.oldestPos = i;
                }
                if (snap.newestPos < 0 || stamp > snap.newestStamp) {
                    snap.newestStamp = stamp;
                    snap.newestPos = i;
                }
            }
        } catch (Throwable ignored) {
            // What was found so far stands.
        }
        return snap;
    }

    private static Object adapterOf(View list) {
        try {
            return list.getClass().getMethod("getAdapter").invoke(list);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int countOf(Object adapter) {
        try {
            Object value = adapter.getClass().getMethod("getItemCount").invoke(adapter);
            return value instanceof Number ? ((Number) value).intValue() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static int adapterCountOf(View list) {
        Object adapter = adapterOf(list);
        return adapter == null ? 0 : countOf(adapter);
    }

    /**
     * The list an adapter keeps its rows in: the one holding as many items as the adapter
     * counts. A plain array with room to spare also counts when its first [count] slots are
     * exactly the filled ones. Null when no such list is found; the jump then falls back to
     * row counts alone.
     */
    private static List<?> itemListOf(Object adapter, int count) {
        if (adapter == null || count <= 0) return null;
        try {
            Object current = adapter.getClass().getMethod("getCurrentList").invoke(adapter);
            if (current instanceof List && ((List<?>) current).size() == count) return (List<?>) current;
        } catch (Throwable ignored) {
            // Not a list adapter.
        }
        List<Object> level = new ArrayList<>();
        level.add(adapter);
        // The adapter itself, then one hop into the holders it keeps.
        for (int depth = 0; depth < 2 && !level.isEmpty(); depth++) {
            List<Object> next = new ArrayList<>();
            for (Object holder : level) {
                for (Field f : allFields(holder.getClass())) {
                    Object value;
                    try {
                        f.setAccessible(true);
                        value = f.get(holder);
                    } catch (Throwable ignored) {
                        continue;
                    }
                    if (value instanceof List && ((List<?>) value).size() == count) return (List<?>) value;
                    if (value instanceof Object[]) {
                        Object[] array = (Object[]) value;
                        if (filledTo(array, count)) {
                            List<Object> rows = new ArrayList<>(count);
                            for (int i = 0; i < count; i++) rows.add(array[i]);
                            return rows;
                        }
                    }
                    if (value != null && depth == 0 && !isLeaf(value)) next.add(value);
                }
            }
            level = next;
        }
        return null;
    }

    private static boolean filledTo(Object[] array, int count) {
        if (array.length < count) return false;
        for (int i = 0; i < count; i++) if (array[i] == null) return false;
        return array.length == count || array[count] == null;
    }

    /** Values a hop into a holder must not follow: the whole app, and the views themselves. */
    private static boolean isLeaf(Object value) {
        return value instanceof android.content.Context
                || value instanceof View
                || value instanceof String
                || value instanceof Number
                || value instanceof Boolean
                || value.getClass().getPackageName() != null
                        && value.getClass().getPackageName().startsWith("java.");
    }

    /** A message's send time in epoch millis (any of seconds/millis/micros), or 0. */
    private static long stampOf(Object element) {
        try {
            Field direct = timeFieldFor(element.getClass());
            if (direct != null) return epochMillis(direct.get(element));
            Field[] nested = nestedTimeFieldFor(element.getClass());
            if (nested != null) {
                Object inner = nested[0].get(element);
                return inner == null ? 0 : epochMillis(nested[1].get(inner));
            }
            if (NO_TIME.contains(element.getClass())) return 0;
            // One level down, once per element class.
            for (Field f : allFields(element.getClass())) {
                Object value;
                try {
                    f.setAccessible(true);
                    value = f.get(element);
                } catch (Throwable ignored) {
                    continue;
                }
                if (value == null || isLeaf(value)) continue;
                long stamp = epochMillisOf(value);
                if (stamp > 0) return stamp;
            }
            NO_TIME.add(element.getClass());
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static long epochMillisOf(Object holder) {
        Field direct = timeFieldFor(holder.getClass());
        if (direct == null) return 0;
        try {
            return epochMillis(direct.get(holder));
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** Normalizes a stored time (seconds, millis or micros since 1970) to epoch millis.
     *  0 for anything that is not a plausible time in this century. */
    private static long epochMillis(Object value) {
        long raw;
        if (value instanceof Number) {
            raw = ((Number) value).longValue();
        } else if (value instanceof String) {
            String text = ((String) value).trim();
            if (text.isEmpty() || text.length() > 18) return 0;
            try {
                raw = Long.parseLong(text);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        } else {
            return 0;
        }
        if (raw <= 0) return 0;
        long millis = raw >= 100_000_000_000_000L ? raw / 1000
                : raw >= 100_000_000_000L ? raw
                : raw * 1000;
        // 2000-01-01 .. 2100-01-01; ids and counters fall outside.
        return millis >= 946_684_800_000L && millis < 4_102_444_800_000L ? millis : 0;
    }

    private static Field timeFieldFor(Class<?> type) {
        synchronized (TIME_FIELDS) {
            if (TIME_FIELDS.containsKey(type)) return TIME_FIELDS.get(type);
        }
        Field best = null;
        int bestScore = -1;
        for (Field f : allFields(type)) {
            String name = f.getName().toLowerCase();
            int score;
            if (name.contains("timestamp")) score = 3;
            else if (name.contains("time")) score = 2;
            else if (f.getType() == long.class || f.getType() == Long.class) score = 1;
            else continue;
            if (score > bestScore) {
                bestScore = score;
                best = f;
            }
        }
        try {
            if (best != null) best.setAccessible(true);
        } catch (Throwable ignored) {
            best = null;
        }
        synchronized (TIME_FIELDS) {
            TIME_FIELDS.put(type, best);
        }
        return best;
    }

    private static Field[] nestedTimeFieldFor(Class<?> type) {
        synchronized (TIME_NESTED) {
            if (TIME_NESTED.containsKey(type)) return TIME_NESTED.get(type);
        }
        Field[] found = null;
        outer:
        for (Field f : allFields(type)) {
            Class<?> inner = f.getType();
            if (inner.isPrimitive() || inner == String.class || inner == Number.class
                    || inner.getPackageName() != null
                            && inner.getPackageName().startsWith("java.")) continue;
            Field direct = timeFieldFor(inner);
            if (direct != null) {
                try {
                    f.setAccessible(true);
                } catch (Throwable ignored) {
                    continue;
                }
                found = new Field[]{f, direct};
                break outer;
            }
        }
        synchronized (TIME_NESTED) {
            TIME_NESTED.put(type, found);
        }
        return found;
    }

    private static List<Field> allFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            Collections.addAll(fields, c.getDeclaredFields());
        }
        return fields;
    }

    /** What Instagram's row at the old end shows, by the child it displays; END_NONE when
     *  no such row is on screen. */
    private static int endState(View list) {
        try {
            ViewAnimator row = endRow(list);
            return row == null ? END_NONE : row.getDisplayedChild();
        } catch (Throwable ignored) {
            return END_NONE;
        }
    }

    /** Taps what the old-end row shows (load more / retry) through Instagram's own listener. */
    private static boolean pressEnd(View list) {
        try {
            ViewAnimator row = endRow(list);
            View shown = row == null ? null : row.getCurrentView();
            View tappable = shown == null ? null : firstListened(shown);
            if (tappable == null) return false;
            ModuleLog.line("(IE|JumpFirst) tapping Instagram's old-end row (child " + row.getDisplayedChild() + ")");
            return tappable.performClick();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static ViewAnimator endRow(View list) {
        if (!(list instanceof ViewGroup)) return null;
        ViewGroup rows = (ViewGroup) list;
        for (int i = 0; i < rows.getChildCount(); i++) {
            ViewAnimator found = endRowIn(rows.getChildAt(i), END_DEPTH);
            if (found != null) return found;
        }
        return null;
    }

    private static ViewAnimator endRowIn(View view, int depth) {
        if (view.getVisibility() != View.VISIBLE) return null;
        if (view instanceof ViewAnimator && isInstanceOf(view.getClass(), LOAD_MORE_CLASS)) {
            return (ViewAnimator) view;
        }
        if (depth <= 0 || !(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            ViewAnimator found = endRowIn(group.getChildAt(i), depth - 1);
            if (found != null) return found;
        }
        return null;
    }

    /** [view] or the first view under it with a click listener. */
    private static View firstListened(View view) {
        if (view.hasOnClickListeners()) return view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View found = firstListened(group.getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    private static boolean isInstanceOf(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (c.getName().equals(name)) return true;
        }
        return false;
    }

    /**
     * The message list under [root]: the biggest RecyclerView that holds rows (an adapter with
     * items), else the biggest RecyclerView of all. Null when the thread has no RecyclerView —
     * the caller then does nothing rather than touching the screen blindly.
     */
    private static View findMessageList(View root) {
        List<View> found = new ArrayList<>();
        collectRecyclerViews(root, found);
        View bestWithRows = null;
        View bestAny = null;
        for (View candidate : found) {
            long area = (long) candidate.getWidth() * candidate.getHeight();
            if (bestAny == null
                    || area > (long) bestAny.getWidth() * bestAny.getHeight()) {
                bestAny = candidate;
            }
            if (adapterCountOf(candidate) > 0
                    && (bestWithRows == null
                            || area > (long) bestWithRows.getWidth() * bestWithRows.getHeight())) {
                bestWithRows = candidate;
            }
        }
        return bestWithRows != null ? bestWithRows : bestAny;
    }

    private static void collectRecyclerViews(View view, List<View> out) {
        if (view == null) return;
        if (isInstanceOf(view.getClass(), "androidx.recyclerview.widget.RecyclerView")) out.add(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collectRecyclerViews(group.getChildAt(i), out);
        }
    }
}
