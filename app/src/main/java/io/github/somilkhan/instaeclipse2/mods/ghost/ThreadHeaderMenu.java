package io.github.somilkhan.instaeclipse2.mods.ghost;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * One module button in the DM thread header (next to the back arrow) whose popup lists the
 * thread actions (unsent messages, export, jump to first, hide chat). Each feature registers its
 * entry with {@link #add}; a separate 40dp button per feature pushed the chat name off the header.
 */
final class ThreadHeaderMenu {
    static final String TAG = "ie_thread_menu";
    private static final String[] ORDER = {"unsent", "export", "jump", "read", "hide"};

    /** menu button -> key -> entry; weak so a closed thread's views can go */
    private static final Map<View, Map<String, Entry>> entries = new WeakHashMap<>();

    private record Entry(CharSequence label, Runnable action) {}

    private ThreadHeaderMenu() {}

    /** Fallback entries for when the thread header is not a View hierarchy (IG 457 Compose). */
    private static final Map<Activity, Map<String, Entry>> fallbackEntries = new WeakHashMap<>();

    /** True if the open thread's menu already lists {@code key}. */
    static boolean has(Activity a, String key) {
        View btn = a.getWindow().getDecorView().findViewWithTag(TAG);
        Map<String, Entry> m = btn != null ? entries.get(btn) : null;
        if (m != null && m.containsKey(key)) return true;
        Map<String, Entry> f = fallbackEntries.get(a);
        return f != null && f.containsKey(key);
    }

    /** Adds (or replaces) an entry, creating the menu button if needed. Falls back to the
     *  long-press-header gesture on builds whose thread header has no View (457 Compose). */
    static boolean add(Activity a, String key, CharSequence label, Runnable action) {
        try {
            View btn = a.getWindow().getDecorView().findViewWithTag(TAG);
            if (btn == null) btn = createButton(a);
            if (btn == null) {
                Map<String, Entry> f = fallbackEntries.get(a);
                if (f == null) fallbackEntries.put(a, f = new LinkedHashMap<>());
                f.put(key, new Entry(label, action));
                installHeaderLongPress(a);
                return true;
            }
            Map<String, Entry> m = entries.get(btn);
            if (m == null) entries.put(btn, m = new LinkedHashMap<>());
            m.put(key, new Entry(label, action));
            return true;
        } catch (Throwable t) {
            ModuleLog.line("(Eclipse2|ThreadMenu) ⚠️ add " + key + ": " + t);
            return false;
        }
    }

    private static final java.util.Set<Activity> longPressInstalled =
            java.util.Collections.newSetFromMap(new WeakHashMap<>());

    private static boolean sLongPressHooked = false;

    /** Long-press on the thread header title area opens the same menu (Compose fallback).
     *  One global dispatchTouchEvent hook; it only acts for activities with fallback entries. */
    private static void installHeaderLongPress(Activity a) {
        if (!longPressInstalled.add(a)) return;
        if (sLongPressHooked) return;
        sLongPressHooked = true;
        try {
            io.github.somilkhan.instaeclipse2.compat.XposedBridge.hookMethod(
                    android.app.Activity.class.getMethod("dispatchTouchEvent", android.view.MotionEvent.class),
                    new io.github.somilkhan.instaeclipse2.compat.XC_MethodHook() {
                        private long downAt;
                        private float downX, downY;
                        private Activity downActivity;

                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                            if (!(param.thisObject instanceof Activity a) || !(param.args[0] instanceof android.view.MotionEvent ev)) return;
                            if (!fallbackEntries.containsKey(a)) return;
                            float d = a.getResources().getDisplayMetrics().density;
                            int act = ev.getActionMasked();
                            if (act == android.view.MotionEvent.ACTION_DOWN) {
                                downAt = ev.getDownTime(); downX = ev.getX(); downY = ev.getY();
                            } else if (act == android.view.MotionEvent.ACTION_UP) {
                                long held = ev.getEventTime() - downAt;
                                float dx = Math.abs(ev.getX() - downX), dy = Math.abs(ev.getY() - downY);
                                // Header band: below the status bar, clear of the back button
                                // (left ~56dp) and the call buttons (right ~120dp).
                                if (held >= 550 && dx < 18 * d && dy < 18 * d
                                        && downY > 24 * d && downY < 92 * d
                                        && downX > 56 * d && downX < a.getWindow().getDecorView().getWidth() - 120 * d
                                        && (io.github.somilkhan.instaeclipse2.utils.ghost.CurrentThreadTracker.currentThreadId() != null
                                            || "ModalActivity".equals(a.getClass().getSimpleName()))) {
                                    Map<String, Entry> f = fallbackEntries.get(a);
                                    if (f != null && !f.isEmpty()) {
                                        param.setResult(true);
                                        showEntries(a, f);
                                    }
                                }
                            }
                        }
                    });
            ModuleLog.line("(Eclipse2|ThreadMenu) header long-press fallback installed");
        } catch (Throwable t) {
            ModuleLog.line("(Eclipse2|ThreadMenu) ⚠️ long-press install: " + t);
        }
    }

    private static void showEntries(android.content.Context ctx, Map<String, Entry> m) {
        java.util.List<Entry> list = new java.util.ArrayList<>();
        for (String k : ORDER) if (m.containsKey(k)) list.add(m.get(k));
        for (Map.Entry<String, Entry> e : m.entrySet())
            if (!java.util.Arrays.asList(ORDER).contains(e.getKey())) list.add(e.getValue());
        CharSequence[] labels = new CharSequence[list.size()];
        for (int i = 0; i < list.size(); i++) labels[i] = list.get(i).label();
        new IeDialog(ctx)
                .title(I18n.t(ctx, R.string.ig_thread_menu))
                .choices(labels, -1, which -> {
                    try { list.get(which).action().run(); }
                    catch (Throwable t) { ModuleLog.line("(Eclipse2|ThreadMenu) ⚠️ action: " + t); }
                })
                .show();
    }

    @SuppressLint("DiscouragedApi")
    private static View createButton(Activity a) {
        String pkg = a.getPackageName();
        int headerId = a.getResources().getIdentifier("direct_thread_header", "id", pkg);
        int backId = a.getResources().getIdentifier("action_bar_button_back", "id", pkg);
        View header = headerId != 0 ? a.findViewById(headerId) : null;
        if (header == null) return null;
        ViewGroup target;
        int insertAt;
        View back = backId != 0 ? a.findViewById(backId) : null;
        if (back != null && back.getParent() instanceof ViewGroup g) {
            target = g;
            int bi = g.indexOfChild(back);
            // visually to the right of the back arrow: after it in LTR, before it in RTL
            insertAt = g.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? bi : bi + 1;
        } else if (header instanceof ViewGroup g) {
            target = g;
            insertAt = 0;
        } else return null;

        android.widget.ImageView btn = new android.widget.ImageView(a);
        btn.setTag(TAG);
        android.graphics.drawable.Drawable icon =
                io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils.moduleIcon(R.drawable.ic_tune, Color.WHITE);
        if (icon != null) btn.setImageDrawable(icon);
        btn.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        float d = a.getResources().getDisplayMetrics().density;
        int pad = (int) (9 * d);
        btn.setPadding(pad, pad, pad, pad);
        btn.setContentDescription(I18n.t(a, R.string.ig_thread_menu));
        int sz = (int) (40 * d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.gravity = Gravity.CENTER_VERTICAL;
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> show(v));
        try { target.addView(btn, Math.min(insertAt, target.getChildCount())); }
        catch (Throwable t) { target.addView(btn); }
        ModuleLog.line("(Eclipse2|ThreadMenu) ✅ button injected in " + target.getClass().getSimpleName());
        return btn;
    }

    private static void show(View btn) {
        Map<String, Entry> m = entries.get(btn);
        if (m == null || m.isEmpty()) return;
        java.util.List<Entry> list = new java.util.ArrayList<>();
        for (String k : ORDER) if (m.containsKey(k)) list.add(m.get(k));
        for (Map.Entry<String, Entry> e : m.entrySet())
            if (!java.util.Arrays.asList(ORDER).contains(e.getKey())) list.add(e.getValue());
        CharSequence[] labels = new CharSequence[list.size()];
        for (int i = 0; i < list.size(); i++) labels[i] = list.get(i).label();
        new IeDialog(btn.getContext())
                .title(I18n.t(btn.getContext(), R.string.ig_thread_menu))
                .choices(labels, -1, which -> {
                    try { list.get(which).action().run(); }
                    catch (Throwable t) { ModuleLog.line("(Eclipse2|ThreadMenu) ⚠️ action: " + t); }
                })
                .show();
    }
}
