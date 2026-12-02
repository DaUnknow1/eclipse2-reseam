package io.github.somilkhan.instaeclipse2.mods.browse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.SystemClock;
import android.view.View;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Scroll break: after the chosen number of minutes on Reels, a "take a break" prompt offers to leave
 * Reels (taps the Home tab, feed_tab) or keep watching for 5 more minutes. Uses the screen tracker
 * only (no Instagram lookups).
 */
final class ScrollBreak {
    private ScrollBreak() {}

    private static final ScrollBreakTimer TIMER = new ScrollBreakTimer();
    private static final long TICK_MS = 20_000L;
    private static boolean showing;
    /** True while the Reels timer is stopped because Instagram is not the focused window. */
    private static boolean paused;
    private static final Runnable TICK = ScrollBreak::tick;

    static void install() {
        SurfaceTracker.listen((a, now, before) -> {
            long t = SystemClock.uptimeMillis();
            if (now == Surface.REELS) {
                paused = false;
                TIMER.enter(t);
                SurfaceTracker.MAIN.removeCallbacks(TICK);
                SurfaceTracker.MAIN.postDelayed(TICK, TICK_MS);
            } else if (before == Surface.REELS) {
                TIMER.leave(t);
                SurfaceTracker.MAIN.removeCallbacks(TICK);
            }
        });
        FeatureStatusTracker.setHooked("ScrollBreak");
    }

    private static void tick() {
        if (SurfaceTracker.current() != Surface.REELS) return;
        SurfaceTracker.MAIN.postDelayed(TICK, TICK_MS);
        long now = SystemClock.uptimeMillis();
        // The surface does not change when the app is backgrounded; stop counting until it is focused again.
        Activity fg = SurfaceTracker.activity();
        boolean focused = fg != null && !fg.isFinishing() && fg.hasWindowFocus();
        if (!focused) {
            if (!paused) { TIMER.leave(now); paused = true; }
            return;
        }
        if (paused) { TIMER.enter(now); paused = false; }
        if (!Keys.on(Keys.SCROLL_BREAK) || showing) return;
        long limit = Math.max(1, Keys.num(Keys.SCROLL_BREAK_MINUTES)) * 60_000L;
        if (!TIMER.due(now, limit)) return;
        Activity a = SurfaceTracker.activity();
        if (a == null || a.isFinishing()) return;
        prompt(a, TIMER.watched(now) / 60_000L);
    }

    private static void prompt(Activity a, long minutes) {
        try {
            showing = true;
            TIMER.snooze(SystemClock.uptimeMillis(), 5 * 60_000L);
            IeDialog dlg = new IeDialog(a)
                    .title(I18n.t(a, R.string.browse_scroll_break_title))
                    .message(I18n.t(a, R.string.browse_scroll_break_msg, (int) minutes))
                    .onDismiss(() -> showing = false);
            dlg.primary(I18n.t(a, R.string.browse_scroll_break_leave), () -> leave(a));
            dlg.secondary(I18n.t(a, R.string.browse_scroll_break_more), () -> { });
            dlg.show();
        } catch (Throwable t) {
            showing = false;
            ModuleLog.line("(InstaEclipse | Browse.ScrollBreak): ⚠️ " + t);
        }
    }

    @SuppressLint("DiscouragedApi")
    private static void leave(Activity a) {
        int id = a.getResources().getIdentifier("feed_tab", "id", a.getPackageName());
        View tab = id != 0 ? a.findViewById(id) : null;
        if (tab != null) tab.performClick();
        else a.onBackPressed();
        TIMER.reset();
    }
}
