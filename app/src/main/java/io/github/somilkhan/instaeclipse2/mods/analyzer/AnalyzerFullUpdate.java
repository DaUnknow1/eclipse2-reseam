package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.util.Map;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.mods.misc.FollowListExportHook;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.pacing.SafePacer;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * Full update (analyzer_full_update, account-risky, off by default): user-initiated only, from the
 * pill on your own list, after a confirmation that repeats the risk warning. It asks Instagram's own
 * list pager for one page at a time (Instagram sends the request, exactly as when you scroll),
 * waiting {@link #BASE_DELAY_MS} plus a SafePacer delay between pages, and stops at the page cap.
 * Rate limit (analyzer_safety): at least the chosen hours (never under 6) between Full updates and
 * at most two per day, counted per device and kept even when the account's data is cleared.
 */
final class AnalyzerFullUpdate {
    private AnalyzerFullUpdate() {}

    static final long BASE_DELAY_MS = 1200;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean running, stop;

    static boolean running() { return running; }

    static void start(Context ctx, View root, Object frag, String self, String kind) {
        if (running) { stop = true; return; }
        AnalyzerSettings s = AnalyzerSettings.fromCatalog();
        if (!s.fullUpdate) return;
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            long wait = s.fullUpdateWait(st.fullStarts(), System.currentTimeMillis());
            MAIN.post(() -> {
                if (wait != 0) {
                    IeToast.makeText(ctx, I18n.t(ctx, R.string.analyzer_full_wait, waitText(wait)), Toast.LENGTH_LONG).show();
                    return;
                }
                confirm(ctx, root, frag, self, kind, s);
            });
        });
    }

    /** "3 h 20 min" style text for a wait in ms (rounded up to a minute). */
    static String waitText(long ms) {
        long min = Math.max(1, (ms + 59_999) / 60_000);
        long h = min / 60, m = min % 60;
        return h > 0 ? h + " h " + m + " min" : m + " min";
    }

    private static void confirm(Context ctx, View root, Object frag, String self, String kind, AnalyzerSettings s) {
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_full_pill))
                .message(I18n.t(ctx, R.string.risk_warning) + "\n\n" + I18n.t(ctx, R.string.analyzer_full_confirm, s.pageCap()));
        d.primary(I18n.t(ctx, R.string.analyzer_full_start), () -> run(ctx, root, frag, self, kind, s));
        d.secondary(I18n.t(ctx, R.string.analyzer_cancel), () -> {});
        d.show();
    }

    private static void run(Context ctx, View root, Object frag, String self, String kind, AnalyzerSettings s) {
        if (FollowListExportHook.hasMorePages(frag) == null) {
            FeatureStatusTracker.setBroken("AnalyzerFullUpdate", "list pager not resolved");
            IeToast.makeText(ctx, I18n.t(ctx, R.string.analyzer_full_unavailable), Toast.LENGTH_LONG).show();
            return;
        }
        FeatureStatusTracker.setHooked("AnalyzerFullUpdate");
        running = true;
        stop = false;
        long started = System.currentTimeMillis();
        AnalyzerRecorder.io(() -> { AnalyzerStore st = AnalyzerRecorder.store(); if (st != null) st.markFullStart(self, started); });
        SafePacer pacer = SafePacer.create(true);
        IeDialog dlg = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_full_pill))
                .message(I18n.t(ctx, R.string.analyzer_full_progress, 0, s.pageCap())).cancelable(false);
        ProgressBar bar = new ProgressBar(dlg.ctx, null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(true);
        bar.setIndeterminateTintList(ColorStateList.valueOf(dlg.accent));
        dlg.view(bar);
        dlg.primary(I18n.t(ctx, R.string.analyzer_full_stop), () -> stop = true);
        dlg.onClose(() -> stop = true);
        dlg.show();
        new Runnable() {
            int pages = 0, idle = 0;
            @Override public void run() {
                Boolean more = FollowListExportHook.hasMorePages(frag);
                boolean attached = root.isAttachedToWindow();
                boolean capped = pages >= s.pageCap();
                if (stop || !attached || more == null || capped || (!more && ++idle >= 2)) {
                    boolean complete = !stop && attached && Boolean.FALSE.equals(more);
                    finish(ctx, root, self, kind, complete, pages, dlg);
                    return;
                }
                long delay = 800;
                if (more) {
                    idle = 0;
                    if (FollowListExportHook.requestNextPage(frag)) pages++;
                    delay = BASE_DELAY_MS + pacer.delayBefore(pages);
                }
                try { dlg.message(I18n.t(ctx, R.string.analyzer_full_progress, pages, s.pageCap())); } catch (Throwable ignored) {}
                MAIN.postDelayed(this, delay);
            }
        }.run();
    }

    private static void finish(Context ctx, View root, String self, String kind, boolean complete, int pages, IeDialog dlg) {
        running = false;
        try { dlg.dismiss(); } catch (Throwable ignored) {}
        Map<String, String[]> rows = FollowListExportHook.loadedUsers(root);
        ModuleLog.line(AnalyzerRecorder.TAG + "full update " + kind + ": " + pages + " pages, " + rows.size() + " rows, complete=" + complete);
        AnalyzerRecorder.snapshot(self, kind, rows, complete, AnalyzerStore.FULL, r -> MAIN.post(() -> {
            String msg = complete
                    ? I18n.t(ctx, R.string.analyzer_full_done, rows.size(), r.gained, r.lost)
                    : I18n.t(ctx, R.string.analyzer_full_partial, rows.size());
            IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_full_pill)).message(msg);
            d.primary(I18n.t(ctx, R.string.analyzer_open), () -> AnalyzerLock.open(ctx));
            d.secondary(I18n.t(ctx, R.string.analyzer_close), () -> {});
            d.show();
        }));
    }
}
