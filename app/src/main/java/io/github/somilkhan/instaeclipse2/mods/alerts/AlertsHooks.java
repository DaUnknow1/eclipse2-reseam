package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/** Entry point of the alerts batch (called from mods/BatchHooks). Every part fails on its own. */
public final class AlertsHooks {
    private AlertsHooks() {}

    private static int started;

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        run("pins", () -> PinnedInboxSort.install(bridge, cl));
        run("calls", () -> CallConfirm.install(bridge, cl));
        run("screens", AlertsScreens::install);
        run("notifications", NotificationRouter::install);
        run("unsent", () -> {
            UnsentAlerts.install();
            UnsentGate.markInstalled();
            io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker.setHooked(UnsentOwn.STATUS);
            relockInBackground();
        });
    }

    private static void relockInBackground() {
        XposedBridge.hookAllMethods(Activity.class, "onStart", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) { synchronized (AlertsHooks.class) { started++; } }
        });
        XposedBridge.hookAllMethods(Activity.class, "onStop", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                synchronized (AlertsHooks.class) {
                    started = Math.max(0, started - 1);
                    if (started == 0) UnsentGate.relock();
                }
            }
        });
    }

    private static void run(String part, Runnable r) {
        try { r.run(); } catch (Throwable t) { ModuleLog.line("(IE|Alerts) " + part + " install failed: " + t); }
    }
}
