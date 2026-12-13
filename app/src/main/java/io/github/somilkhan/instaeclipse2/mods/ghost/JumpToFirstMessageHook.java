package io.github.somilkhan.instaeclipse2.mods.ghost;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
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
 * ever dispatched into the thread. The list is re-found every tick while its adapter holds
 * no rows yet, and every wait, page, and exit is logged.
 *
 * <p>The host thread screen may run adapter-less: its RecyclerView keeps a layout manager
 * while the visible rows are rendered by a sibling surface, so every adapter count reads
 * zero even though messages are on screen. For that shape the pager drops counting and
 * drives the layout manager to position 0 each tick, judging progress by the bound views
 * themselves (first visible position and the oldest bound message's stamp). The bound
 * first view — not any count — is the landing proof in that mode.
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
    /** Overall cap for one jump, as before. */
    private static final long CAP_MS = 5 * 60_000L;
    /** Ticks spent re-finding the message list while its adapter holds no rows yet. */
    private static final int LIST_WAIT_TICKS = (int) (60_000 / TICK_MS);
    /** Ticks between progress log lines while waiting, or paging, so a stall is visible. */
    private static final int LIST_LOG_TICKS = 8;
    /** How deep under a row Instagram's old-end row is looked for. */
    private static final int END_DEPTH = 3;

    /** Instagram's row at a chat's old end: a page loading, load more, retry, or nothing more. */
    private static final String LOAD_MORE_CLASS = "com.instagram.ui.widget.loadmore.LoadMoreButton";
    private static final String RECYCLER_VIEW_CLASS = "androidx.recyclerview.widget.RecyclerView";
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
            ModuleLog.line("(IE|JumpFirst) jump stopped (tap again)");
            io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(a, I18n.t(a, R.string.ig_jump_first_stopped), Toast.LENGTH_SHORT).show();
            return;
        }
        ModuleLog.line("(IE|JumpFirst) jump start requested (tap) hasCallback=" + (onDone != null));
        final View decor = a.getWindow().getDecorView();
        PagerRun pager = new PagerRun(a, decor, onDone);
        running = pager;
        MAIN.post(pager);
    }

    /** One jump: drives one list to its old end until nothing older loads, then puts the
     *  first message at the top. One tick per look; the list is re-read every tick. */
    private static final class PagerRun implements Runnable {
        private final Activity activity;
        private final View root;
        private final Runnable onDone;
        private final long startedAt = System.currentTimeMillis();
        private View list;
        private ListSearch lastSearch;
        private boolean hasList;
        private boolean announced;
        private int listWaitTicks;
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
        /** Whether the current snapshot came from a counted list (adapter rows visible). */
        private boolean counted;
        private boolean countFreeAnnounced;
        private int lastFirstVisible = -1;
        private View lastBoundView;
        private long lastBoundStamp;

        PagerRun(Activity activity, View root, Runnable onDone) {
            this.activity = activity;
            this.root = root;
            this.onDone = onDone;
        }

        @Override
        public void run() {
            if (done) {
                ModuleLog.line("(IE|JumpFirst) tick ignored: jump already finished");
                return;
            }
            if (running != this) {
                ModuleLog.line("(IE|JumpFirst) tick ignored: jump stopped or superseded");
                return;
            }
            if (System.currentTimeMillis() - startedAt > CAP_MS) {
                ModuleLog.line("(IE|JumpFirst) ⚠️ jump timed out: ticks=" + tickNo
                        + " count=" + lastCount + " stalls=" + stalls + " " + describeSearch());
                if (hasList && list != null) {
                    Snapshot timedOut = acquireSnapshot();
                    finish(timedOut != null ? timedOut : readSnapshot(list), true);
                } else abortNotFound("timed out still waiting for the list");
                return;
            }
            tickNo++;
            Snapshot snap = acquireSnapshot();
            if (snap == null) {
                hasList = false;
                listWaitTicks++;
                if (listWaitTicks == 1 || listWaitTicks % LIST_LOG_TICKS == 0) {
                    ModuleLog.line("(IE|JumpFirst) waiting for message list: tick=" + tickNo
                            + " waitedTicks=" + listWaitTicks + " " + describeSearch());
                }
                if (listWaitTicks >= LIST_WAIT_TICKS) {
                    abortNotFound("no usable list after waiting");
                } else {
                    MAIN.postDelayed(this, TICK_MS);
                }
                return;
            }
            if (!hasList) {
                hasList = true;
                listWaitTicks = 0;
                ModuleLog.line("(IE|JumpFirst) message list found: class="
                        + list.getClass().getName() + " count=" + snap.count
                        + " countSource=" + snap.countSource + " countFree=" + snap.countFree
                        + " lm=" + classNameOf(layoutManagerOf(list))
                        + " adapter=" + snap.adapterClass
                        + " candidates=" + (lastSearch == null ? 0 : lastSearch.candidates)
                        + " nested=" + (lastSearch == null ? 0 : lastSearch.nestedCandidates));
                if (!announced) {
                    announced = true;
                    io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(activity,
                            I18n.t(activity, R.string.ig_jump_first_loading), Toast.LENGTH_SHORT).show();
                }
            }
            boolean isCounted = snap.count > 0;
            if (isCounted != counted) {
                ModuleLog.line("(IE|JumpFirst) list mode changed: counted=" + isCounted
                        + " count=" + snap.count + " countSource=" + snap.countSource);
                counted = isCounted;
            }
            if (isCounted) {
                boolean olderPage = snap.oldestStamp > 0
                        && (lastOldestStamp == 0 || snap.oldestStamp < lastOldestStamp);
                int prevCount = lastCount;
                if (snap.count != lastCount || olderPage) {
                    if (prevCount >= 0 && snap.count != prevCount) {
                        ModuleLog.line("(IE|JumpFirst) paging progress: tick=" + tickNo
                                + " count=" + prevCount + "->" + snap.count
                                + " oldestPos=" + snap.oldestPos + " olderPage=" + olderPage);
                    }
                    stalls = 0;
                    waits = 0;
                    taps = 0;
                    lastEnd = END_NONE;
                } else {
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
                if (tickNo % LIST_LOG_TICKS == 0 && snap.count == prevCount) {
                    ModuleLog.line("(IE|JumpFirst) paging: tick=" + tickNo + " count=" + snap.count
                            + " stalls=" + stalls + " waits=" + waits + " end=" + lastEnd);
                }
            } else {
                countFreeTick(snap);
            }
            lastCount = snap.count;
            if (snap.oldestStamp > 0) lastOldestStamp = snap.oldestStamp;
            if (stalls >= STALL_TICKS) {
                boolean stoppedShort = lastEnd == END_LOADING || lastEnd == END_RETRY || lastEnd == END_MORE;
                finish(snap, stoppedShort);
                return;
            }
            if (counted) toOldest(snap);
            MAIN.postDelayed(this, TICK_MS);
        }

        /**
         * One count-free tick: every count source reads zero (an adapter-less host list),
         * so the layout manager is driven to position 0 and progress is judged by the
         * bound views — the first visible position moving, the bound row changing, or its
         * message stamp getting older. The old-end row keeps the counted mode's loading
         * wait and bounded retry taps; a stall for long enough finishes the jump, with
         * the bound first view (or its absence) logged as the landing proof.
         */
        private void countFreeTick(Snapshot snap) {
            if (!countFreeAnnounced) {
                countFreeAnnounced = true;
                ModuleLog.line("(IE|JumpFirst) count-free fallback engaged: no count source"
                        + " reports rows, driving the layout manager to position 0 and judging"
                        + " progress by bound views (" + describeSearch() + ")");
            }
            jumpToPosition(0);
            boolean progressed = false;
            if (snap.firstVisiblePos >= 0 && snap.firstVisiblePos != lastFirstVisible) progressed = true;
            if (snap.boundView != null && snap.boundView != lastBoundView) progressed = true;
            if (snap.boundStamp > 0 && lastBoundStamp > 0 && snap.boundStamp < lastBoundStamp) progressed = true;
            if (snap.firstVisiblePos >= 0) lastFirstVisible = snap.firstVisiblePos;
            if (snap.boundView != null) lastBoundView = snap.boundView;
            if (snap.boundStamp > 0) lastBoundStamp = snap.boundStamp;
            if (progressed) {
                ModuleLog.line("(IE|JumpFirst) count-free progress: tick=" + tickNo
                        + " firstVisible=" + snap.firstVisiblePos
                        + " boundStamp=" + snap.boundStamp);
                stalls = 0;
                waits = 0;
                taps = 0;
                lastEnd = END_NONE;
            } else {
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
            if (tickNo % LIST_LOG_TICKS == 0) {
                ModuleLog.line("(IE|JumpFirst) count-free paging: tick=" + tickNo
                        + " firstVisible=" + snap.firstVisiblePos
                        + " lastVisible=" + snap.lastVisiblePos
                        + " bound=" + (snap.boundView == null ? "none"
                                : snap.boundView.getClass().getSimpleName())
                        + " boundTop=" + (snap.boundView == null ? -1 : snap.boundView.getTop())
                        + " boundStamp=" + snap.boundStamp
                        + " boundFirstStamp=" + snap.boundFirstStamp
                        + " stalls=" + stalls + " waits=" + waits + " end=" + lastEnd
                        + " " + describeSearch());
            }
        }

        /**
         * Re-finds the message list under [root] and reads it. A counted candidate (some
         * count source holds rows) always wins the tick. When none does but a candidate
         * with a layout manager exists, that biggest candidate serves a count-free
         * snapshot instead of stalling the pager in the wait. Null only when no candidate
         * with a layout manager exists at all, so the caller waits and searches again.
         */
        private Snapshot acquireSnapshot() {
            lastSearch = searchMessageList(root, activity);
            if (lastSearch.list == null) {
                if (lastSearch.biggest == null || layoutManagerOf(lastSearch.biggest) == null) {
                    if (hasList) {
                        ModuleLog.line("(IE|JumpFirst) message list lost, re-searching: "
                                + lastSearch.describe());
                        list = null;
                    }
                    return null;
                }
                list = lastSearch.biggest;
                return readCountFreeSnapshot(list);
            }
            list = lastSearch.list;
            return readSnapshot(list);
        }

        /** Terminal exit when no usable list appeared: logged, callback runs, thread untouched. */
        private void abortNotFound(String reason) {
            if (done) {
                ModuleLog.line("(IE|JumpFirst) abort ignored: jump already finished");
                return;
            }
            done = true;
            list = null;
            hasList = false;
            if (running == this) running = null;
            ModuleLog.line("(IE|JumpFirst) ⚠️ message list not found — not jumping (" + reason
                    + ", waitedTicks=" + listWaitTicks
                    + ", " + describeSearch() + ")");
            if (onDone != null) onDone.run();
        }

        private void finish(Snapshot snap, boolean stoppedShort) {
            if (done) {
                ModuleLog.line("(IE|JumpFirst) finish ignored: jump already finished");
                return;
            }
            done = true;
            if (running == this) running = null;
            int position = snap.oldestPos >= 0 ? snap.oldestPos : oldEndPos(snap);
            if (snap.count > 0 && position >= 0) {
                boolean scrolled = jumpToPosition(position);
                alignTop(position, snap.messageRows);
                ModuleLog.line("(IE|JumpFirst) jump landed: position=" + position
                        + " scrolled=" + scrolled);
            } else if (snap.countFree) {
                if (snap.boundFirstView != null) {
                    alignTop(0, snap.messageRows);
                    ModuleLog.line("(IE|JumpFirst) count-free landing proof: bound first view="
                            + snap.boundFirstView.getClass().getSimpleName()
                            + " top=" + snap.boundFirstView.getTop()
                            + " stamp=" + snap.boundFirstStamp
                            + " firstVisible=" + snap.firstVisiblePos);
                } else {
                    ModuleLog.line("(IE|JumpFirst) ⚠️ count-free finish without a bound first"
                            + " view: firstVisible=" + snap.firstVisiblePos
                            + " boundStamp=" + snap.boundStamp + " (no landing proof)");
                }
            }
            ModuleLog.line("(IE|JumpFirst) jump finished: count=" + snap.count
                    + " firstPos=" + snap.oldestPos + " stoppedShort=" + stoppedShort
                    + " countSource=" + snap.countSource + " countFree=" + snap.countFree
                    + " " + describeSearch());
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
                if (end < 0) {
                    ModuleLog.line("(IE|JumpFirst) ⚠️ toOldest skipped: no old end (count=" + snap.count + ")");
                    return;
                }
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
                if (manager == null) {
                    ModuleLog.line("(IE|JumpFirst) ⚠️ scrollToPosition skipped: no layout manager");
                    return false;
                }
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
                    boolean aligned = alignTopOnce(position, messageRows);
                    if (!aligned && --tries > 0) MAIN.post(this);
                    else if (!aligned) ModuleLog.line("(IE|JumpFirst) ⚠️ align top gave up: position=" + position);
                }
            });
        }

        private boolean alignTopOnce(int position, Set<Integer> messageRows) {
            try {
                Object manager = layoutManager();
                if (manager == null) {
                    ModuleLog.line("(IE|JumpFirst) ⚠️ align top skipped: no layout manager");
                    return true;
                }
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
            return layoutManagerOf(list);
        }

        /** The last search as one diagnostic line: candidates, best and biggest counts, and
         *  the biggest candidate's layout manager and adapter classes. */
        private String describeSearch() {
            return lastSearch == null ? new ListSearch().describe() : lastSearch.describe();
        }
    }

    /** What one look at the list found: its row count, and the oldest/newest loaded messages
     *  with the rows that hold them. Stamps are 0 and positions -1 when they can't be read. */
    private static final class Snapshot {
        int count;
        String countSource = "none";
        String adapterClass = "none";
        long oldestStamp;
        int oldestPos = -1;
        long newestStamp;
        int newestPos = -1;
        final Set<Integer> messageRows = new HashSet<>();
        /** Count-free probe fields, filled only by [readCountFreeSnapshot]. */
        boolean countFree;
        int firstVisiblePos = -1;
        int lastVisiblePos = -1;
        View boundView;
        View boundFirstView;
        long boundStamp;
        long boundFirstStamp;
    }

    private static Snapshot readSnapshot(View list) {
        Snapshot snap = new Snapshot();
        try {
            CountInfo info = countInfoOf(list);
            Object adapter = info.adapter;
            snap.count = info.count;
            snap.countSource = info.source;
            snap.adapterClass = classNameOf(info.adapter);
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
        } catch (Throwable t) {
            // What was found so far stands.
            ModuleLog.line("(IE|JumpFirst) ⚠️ readSnapshot: " + t);
        }
        return snap;
    }

    /**
     * A count-free look at [list]: no count source reports rows, so the layout manager's
     * visible range and the views bound at the first visible position and at position 0
     * carry the progress signal. Stamps come from the bound rows' holders when they can
     * be read; unreadable stamps stay 0 and the positions/views alone judge progress.
     */
    private static Snapshot readCountFreeSnapshot(View list) {
        Snapshot snap = new Snapshot();
        snap.countFree = true;
        try {
            CountInfo info = countInfoOf(list);
            snap.count = info.count;
            snap.countSource = info.source;
            snap.adapterClass = classNameOf(info.adapter);
            Object manager = layoutManagerOf(list);
            if (manager == null) return snap;
            snap.firstVisiblePos = visiblePositionOf(manager, "findFirstVisibleItemPosition");
            snap.lastVisiblePos = visiblePositionOf(manager, "findLastVisibleItemPosition");
            int boundPos = snap.firstVisiblePos >= 0 ? snap.firstVisiblePos : 0;
            snap.boundView = findViewByPositionOf(manager, boundPos);
            snap.boundFirstView = findViewByPositionOf(manager, 0);
            snap.boundStamp = stampOfBoundView(list, snap.boundView);
            snap.boundFirstStamp = snap.boundFirstView == snap.boundView
                    ? snap.boundStamp : stampOfBoundView(list, snap.boundFirstView);
        } catch (Throwable t) {
            ModuleLog.line("(IE|JumpFirst) ⚠️ readCountFreeSnapshot: " + t);
        }
        return snap;
    }

    /** A layout manager's first/last visible item position by method name, or -1. */
    private static int visiblePositionOf(Object manager, String method) {
        try {
            Object value = manager.getClass().getMethod(method).invoke(manager);
            return value instanceof Number ? ((Number) value).intValue() : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    /** The view bound at [position], or null when the layout manager has none bound. */
    private static View findViewByPositionOf(Object manager, int position) {
        try {
            Object value = manager.getClass()
                    .getMethod("findViewByPosition", int.class).invoke(manager, position);
            return value instanceof View ? (View) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** A bound row's message stamp via its holder, best effort; 0 when unreadable. */
    private static long stampOfBoundView(View list, View bound) {
        if (bound == null) return 0;
        try {
            Object holder = list.getClass().getMethod("getChildViewHolder", View.class)
                    .invoke(list, bound);
            return holder == null ? 0 : stampOf(holder);
        } catch (Throwable ignored) {
            return 0;
        }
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

    private static Object layoutManagerOf(View list) {
        try {
            return list.getClass().getMethod("getLayoutManager").invoke(list);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String classNameOf(Object value) {
        return value == null ? "none" : value.getClass().getName();
    }

    /** What one count probe found: the row count, which source reported it, and the
     *  adapter it came through (null on an adapter-less host list). */
    private static final class CountInfo {
        int count;
        String source = "none";
        Object adapter;
        boolean adapterFromField;
    }

    /** An adapter lookup result: the adapter itself, and whether the field path found it. */
    private static final class AdapterRef {
        Object adapter;
        boolean fromField;
    }

    /**
     * A list's row count from the first source that reports rows, in this order: the
     * adapter's own item count (the adapter reached through the getter, or through the
     * RecyclerView superclass's adapter field when the getter yields nothing), the layout
     * manager's item count, the largest list the adapter itself holds, then a list
     * adapter's current list. The winning source is named in [CountInfo.source] so the
     * log shows where the count came from. Zero (source "none") when no source reports
     * rows, so the caller falls back to the count-free probe rather than waiting forever.
     */
    private static CountInfo countInfoOf(View list) {
        CountInfo info = new CountInfo();
        AdapterRef ref = adapterRefOf(list);
        info.adapter = ref.adapter;
        info.adapterFromField = ref.fromField;
        if (ref.adapter != null) {
            int count = countOf(ref.adapter);
            if (count > 0) {
                info.count = count;
                info.source = ref.fromField ? "adapterField.getItemCount" : "adapter.getItemCount";
                return info;
            }
        }
        Object manager = layoutManagerOf(list);
        if (manager != null) {
            int count = countOf(manager);
            if (count > 0) {
                info.count = count;
                info.source = "lm.getItemCount";
                return info;
            }
        }
        if (ref.adapter != null) {
            int count = largestListFieldSizeOf(ref.adapter);
            if (count > 0) {
                info.count = count;
                info.source = "adapter.listField";
                return info;
            }
        }
        if (ref.adapter != null) {
            int count = currentListCountOf(ref.adapter);
            if (count > 0) {
                info.count = count;
                info.source = "adapter.getCurrentList";
                return info;
            }
        }
        return info;
    }

    /**
     * The list's adapter: the getter first; when it yields nothing, the declared adapter
     * field on the RecyclerView superclass chain (read even when null — a host that
     * cleared its adapter is adapter-less, and no other field should be guessed at).
     * Only when no such field is declared at all (a renamed-field build) does the bounded
     * scan below look for a superclass field holding an adapter-shaped value.
     */
    private static AdapterRef adapterRefOf(View list) {
        AdapterRef ref = new AdapterRef();
        Object adapter = adapterOf(list);
        if (adapter != null) {
            ref.adapter = adapter;
            return ref;
        }
        for (Class<?> type = list.getClass(); type != null && type != Object.class;
             type = type.getSuperclass()) {
            Field field;
            try {
                field = type.getDeclaredField("mAdapter");
            } catch (Throwable ignored) {
                continue;
            }
            ref.fromField = true;
            try {
                field.setAccessible(true);
                ref.adapter = field.get(list);
            } catch (Throwable ignored) {
                // Declared but unreadable: treated as no adapter, never guessed.
            }
            return ref;
        }
        for (Class<?> type = list.getClass().getSuperclass(); type != null && type != Object.class;
             type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                Object value;
                try {
                    field.setAccessible(true);
                    value = field.get(list);
                } catch (Throwable ignored) {
                    continue;
                }
                if (value == null || !looksLikeAdapter(value)) continue;
                ref.adapter = value;
                ref.fromField = true;
                return ref;
            }
        }
        return ref;
    }

    /** Whether [value] walks and quacks like a list adapter — and not like a layout
     *  manager, which also reports an item count but is never the adapter. */
    private static boolean looksLikeAdapter(Object value) {
        if (value instanceof View) return false;
        try {
            Method count = value.getClass().getMethod("getItemCount");
            if (count.getReturnType() == void.class) return false;
        } catch (Throwable ignored) {
            return false;
        }
        if (hasPublicMethod(value.getClass(), "findViewByPosition", int.class)) return false;
        return hasPublicMethod(value.getClass(), "getItemViewType", int.class);
    }

    private static boolean hasPublicMethod(Class<?> type, String name, Class<?>... params) {
        try {
            type.getMethod(name, params);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Size of the largest list held in the adapter's own fields, or 0 when it holds none. */
    private static int largestListFieldSizeOf(Object adapter) {
        int largest = 0;
        for (Field field : allFields(adapter.getClass())) {
            Object value;
            try {
                field.setAccessible(true);
                value = field.get(adapter);
            } catch (Throwable ignored) {
                continue;
            }
            if (value instanceof List) largest = Math.max(largest, ((List<?>) value).size());
        }
        return largest;
    }

    /** Size of the list a list adapter currently shows, or 0 when it is not one. */
    private static int currentListCountOf(Object adapter) {
        try {
            Object current = adapter.getClass().getMethod("getCurrentList").invoke(adapter);
            return current instanceof List ? ((List<?>) current).size() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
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
        } catch (Throwable t) {
            ModuleLog.line("(IE|JumpFirst) ⚠️ endState: " + t);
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
        } catch (Throwable t) {
            ModuleLog.line("(IE|JumpFirst) ⚠️ pressEnd: " + t);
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

    /** What one search of the thread screen found: the usable list (some count source
     *  holds rows), how many lists were seen and how many of them nest inside another
     *  list, and the biggest list overall — with its layout manager and adapter classes
     *  and the count source that reported its rows — for the log when none is usable. */
    private static final class ListSearch {
        View list;
        int candidates;
        int nestedCandidates;
        int bestCount;
        String bestSource = "none";
        View biggest;
        int biggestCount;
        String biggestSource = "none";
        boolean biggestAdapterFromField;
        String biggestLmClass = "none";
        String biggestAdapterClass = "none";
        String biggestParentClass = "none";

        String describe() {
            return "candidates=" + candidates
                    + " nested=" + nestedCandidates
                    + " bestCount=" + bestCount
                    + " bestSource=" + bestSource
                    + " biggestClass=" + (biggest == null ? "none" : biggest.getClass().getName())
                    + " biggestCount=" + biggestCount
                    + " biggestSource=" + biggestSource
                    + " biggestLm=" + biggestLmClass
                    + " biggestAdapter=" + biggestAdapterClass
                    + " biggestAdapterField=" + biggestAdapterFromField
                    + " biggestParent=" + biggestParentClass;
        }
    }

    /** One RecyclerView candidate with where it sits: nested under another RecyclerView
     *  (insideRecycler) and the class of the view holding it. */
    private static final class CandidateInfo {
        View view;
        boolean nested;
        String parentClass = "none";
    }

    /**
     * Searches [root] for the message list: the biggest RecyclerView holding rows, in any
     * thread mode. The walk descends recursively through every descendant — including a
     * RecyclerView's own children, past item decorations and clip-path views — so a list
     * nested inside another list (for example under a fading-edge container) is collected
     * and scored as its own candidate by area and row count; the biggest candidate's
     * parent class is kept for the log. Ties go to the candidate running in the thread
     * [activity]'s own context. When no candidate holds rows yet, [ListSearch.list] stays
     * null and the caller falls back to the count-free probe on the biggest candidate.
     */
    private static ListSearch searchMessageList(View root, Activity activity) {
        ListSearch search = new ListSearch();
        List<CandidateInfo> found = new ArrayList<>();
        collectCandidates(root, "none", false, found);
        search.candidates = found.size();
        long bestArea = -1;
        boolean bestInActivity = false;
        long biggestArea = -1;
        for (CandidateInfo candidate : found) {
            View view = candidate.view;
            if (candidate.nested) search.nestedCandidates++;
            long area = (long) view.getWidth() * view.getHeight();
            CountInfo info = countInfoOf(view);
            int count = info.count;
            boolean inActivity = inActivityContext(view, activity);
            if (area > biggestArea) {
                biggestArea = area;
                search.biggest = view;
                search.biggestCount = count;
                search.biggestSource = info.source;
                search.biggestAdapterFromField = info.adapterFromField;
                search.biggestLmClass = classNameOf(layoutManagerOf(view));
                search.biggestAdapterClass = classNameOf(info.adapter);
                search.biggestParentClass = candidate.parentClass;
            }
            if (count <= 0) continue;
            boolean better = search.list == null || area > bestArea
                    || (area == bestArea && inActivity && !bestInActivity);
            if (better) {
                search.list = view;
                search.bestCount = count;
                search.bestSource = info.source;
                bestArea = area;
                bestInActivity = inActivity;
            }
        }
        return search;
    }

    /** Whether [view]'s context chain reaches the thread [activity] itself. */
    private static boolean inActivityContext(View view, Activity activity) {
        Context context = view.getContext();
        while (context != null) {
            if (context == activity) return true;
            if (!(context instanceof ContextWrapper)) return false;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return false;
    }

    /**
     * Every RecyclerView among [view]'s descendants, recursively: a RecyclerView's own
     * children are walked too, so a list nested inside another list (under item views,
     * decorations or clip-path views) is collected as its own candidate and flagged
     * nested. [parentClass] is the holding view's class for the diagnostic log.
     */
    private static void collectCandidates(View view, String parentClass, boolean insideRecycler,
                                          List<CandidateInfo> out) {
        if (view == null) return;
        boolean isRecycler = isInstanceOf(view.getClass(), RECYCLER_VIEW_CLASS);
        if (isRecycler) {
            CandidateInfo info = new CandidateInfo();
            info.view = view;
            info.nested = insideRecycler;
            info.parentClass = parentClass;
            out.add(info);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectCandidates(group.getChildAt(i), view.getClass().getSimpleName(),
                        insideRecycler || isRecycler, out);
            }
        }
    }
}
