package io.github.somilkhan.instaeclipse2.mods.history;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the History parity batch. Installs the four recorders (feed viewpoints,
 * Clips player, story viewer bind, profile / screen lifecycle), each catching its own failure, and
 * reports HistoryRecorder / HistoryProfileShortcut / HistoryLock to hook health.
 */
public final class HistoryHooks {
    private HistoryHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        try { IgModels.ensure(bridge, cl); } catch (Throwable ignored) {}
        boolean feed = safe(() -> HistoryFeedTracker.install(bridge, cl));
        boolean reels = safe(() -> HistoryReelsTracker.install(bridge, cl));
        boolean stories = safe(() -> HistoryStoryTracker.install(bridge, cl));
        boolean lifecycle = safe(() -> HistoryProfileTracker.install(cl));
        ModuleLog.line(HistoryRecorder.TAG + "feed=" + feed + " reels=" + reels + " stories=" + stories + " profiles=" + lifecycle);
        if (feed || reels || stories || lifecycle) FeatureStatusTracker.setHooked("HistoryRecorder");
        else FeatureStatusTracker.setBroken("HistoryRecorder");
        if (lifecycle) FeatureStatusTracker.setHooked("HistoryProfileShortcut");
        else FeatureStatusTracker.setBroken("HistoryProfileShortcut");
        FeatureStatusTracker.setHooked("HistoryLock"); // pure module UI: nothing to resolve in Instagram
        HistoryRecorder.enforceSoon();
    }

    interface Step { boolean run() throws Throwable; }

    private static boolean safe(Step s) {
        try { return s.run(); }
        catch (Throwable t) { ModuleLog.line(HistoryRecorder.TAG + "❌ " + t); return false; }
    }
}
