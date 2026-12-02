package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * Local reminders, shown as an Eclipse toast when Instagram comes to the front (no system
 * notification, no network):
 * <ul>
 *   <li>analyzer_reminder: your last snapshot is older than the chosen interval, so open your
 *       Followers / Following list to refresh it.</li>
 *   <li>analyzer_full_ready_notify: the Full update rate limit has passed (once per Full update).</li>
 * </ul>
 */
final class AnalyzerReminder {
    private AnalyzerReminder() {}

    /** Check at most this often per process. */
    static final long CHECK_EVERY_MS = 10 * 60 * 1000;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile long lastCheck = -CHECK_EVERY_MS;

    static boolean install() throws Throwable {
        XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                JitGuard.tick(param.method);
                long now = SystemClock.elapsedRealtime();
                if (now - lastCheck < CHECK_EVERY_MS) return;
                AnalyzerSettings s = AnalyzerSettings.fromCatalog();
                if (!s.enabled || (s.reminderDays <= 0 && !(s.fullUpdate && s.fullReadyNotify))) return;
                lastCheck = now;
                check((Activity) param.thisObject, s);
            }
        });
        FeatureStatusTracker.setHooked("AnalyzerReminder");
        return true;
    }

    private static void check(Activity a, AnalyzerSettings s) {
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            long now = System.currentTimeMillis();
            String self = st.get("last_self");
            String text = null;
            if (self != null && s.reminderDays > 0 && s.reminderDue(st.lastSnapshot(self), st.getLong("last_reminder"), now)) {
                st.put("last_reminder", String.valueOf(now));
                text = I18n.t(a, R.string.analyzer_reminder_text, s.reminderDays);
            } else {
                long[] starts = st.fullStarts();
                if (s.fullReadyNotice(starts, st.getLong("full_notified_for"), now)) {
                    long last = 0;
                    for (long t : starts) last = Math.max(last, t);
                    st.put("full_notified_for", String.valueOf(last));
                    text = I18n.t(a, R.string.analyzer_full_ready_text);
                }
            }
            if (text == null) return;
            String msg = text;
            MAIN.post(() -> {
                try { IeToast.makeText(a, msg, Toast.LENGTH_LONG).show(); }
                catch (Throwable t) { ModuleLog.line(AnalyzerRecorder.TAG + "⚠️ reminder: " + t); }
            });
        });
    }
}
