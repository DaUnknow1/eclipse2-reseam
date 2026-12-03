package io.github.somilkhan.instaeclipse2.mods.analyzer;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the Analyzer parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once
 * from BatchHooks after the core hooks (FollowListExportHook has resolved the list fragment and
 * IG's pager by then). Each part catches its own failure and reports its status id.
 *
 * <p>Local-only: snapshots, the change log, the keep list and the update log live in a SQLite file
 * in Instagram's private files; nothing is uploaded or shared. Only Full update (risky, off by
 * default, user-started, rate-limited) makes Instagram load more pages of your own list.
 */
public final class AnalyzerHooks {
    private AnalyzerHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        boolean lists = safe(() -> AnalyzerLists.install(bridge, cl));
        if (lists) {
            AnalyzerLists.markHooked();
            FeatureStatusTracker.setHooked("AnalyzerFullUpdate"); // re-checked (pager) when a Full update starts
        } else {
            FeatureStatusTracker.setBroken("AnalyzerSnapshot", "FollowListFragment not resolved");
            FeatureStatusTracker.setBroken("AnalyzerFullUpdate", "FollowListFragment not resolved");
        }
        if (safe(() -> AnalyzerProfileButton.install(cl))) FeatureStatusTracker.setHooked("AnalyzerProfileButton");
        else FeatureStatusTracker.setBroken("AnalyzerProfileButton");
        if (!safe(AnalyzerReminder::install)) FeatureStatusTracker.setBroken("AnalyzerReminder");
        FeatureStatusTracker.setHooked("AnalyzerLock"); // pure module UI (LockGate): nothing to resolve in Instagram
        ModuleLog.line(AnalyzerRecorder.TAG + "lists=" + lists);
    }

    interface Step { boolean run() throws Throwable; }

    private static boolean safe(Step s) {
        try { return s.run(); }
        catch (Throwable t) { ModuleLog.line(AnalyzerRecorder.TAG + "❌ " + t); return false; }
    }
}
