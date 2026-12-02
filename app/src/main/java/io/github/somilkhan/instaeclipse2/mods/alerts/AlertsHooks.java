package io.github.somilkhan.instaeclipse2.mods.alerts;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/** Entry point of the alerts batch (called from mods/BatchHooks). Every part fails on its own. */
public final class AlertsHooks {
    private AlertsHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        run("pins", () -> PinnedInboxSort.install(bridge, cl));
        run("calls", () -> CallConfirm.install(bridge, cl));
        run("screens", AlertsScreens::install);
        run("notifications", NotificationRouter::install);
        run("unsent", () -> {
            UnsentAlerts.install();
            UnsentGate.markInstalled();
            io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker.setHooked(UnsentOwn.STATUS);
        });
    }

    private static void run(String part, Runnable r) {
        try { r.run(); } catch (Throwable t) { ModuleLog.line("(IE|Alerts) " + part + " install failed: " + t); }
    }
}
