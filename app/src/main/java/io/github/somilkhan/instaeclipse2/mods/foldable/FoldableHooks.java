package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.res.Configuration;

import org.luckypray.dexkit.DexKitBridge;

import java.lang.reflect.Method;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the Foldable parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 *
 * <p>Everything here hooks framework entry points only (Instrumentation activity callbacks,
 * Activity.onConfigurationChanged / setRequestedOrientation); Instagram's own views are found by
 * resource name at runtime, so no obfuscated Instagram names are needed and DexKit is not used.
 */
public final class FoldableHooks {
    private FoldableHooks() {}

    private static final String TAG = "(InstaEclipse | Foldable): ";

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        boolean lifecycle = false;
        try {
            lifecycle = hookLifecycle();
        } catch (Throwable t) {
            ModuleLog.line(TAG + "lifecycle hooks failed: " + t);
        }
        if (lifecycle) {
            FeatureStatusTracker.setHooked("FoldableLayout");
            FeatureStatusTracker.setHooked("FoldablePosture");
            FeatureStatusTracker.setHooked("FoldableCover");
        } else {
            FeatureStatusTracker.setBroken("FoldableLayout");
            FeatureStatusTracker.setBroken("FoldablePosture");
            FeatureStatusTracker.setBroken("FoldableCover");
        }
        try {
            hookConfig();
            if (lifecycle) FeatureStatusTracker.setHooked("FoldableKeepPlace");
            else FeatureStatusTracker.setBroken("FoldableKeepPlace");
        } catch (Throwable t) {
            FeatureStatusTracker.setBroken("FoldableKeepPlace");
            ModuleLog.line(TAG + "onConfigurationChanged hook failed: " + t);
        }
        try {
            hookOrientation();
            FeatureStatusTracker.setHooked("FoldableRotation");
        } catch (Throwable t) {
            FeatureStatusTracker.setBroken("FoldableRotation");
            ModuleLog.line(TAG + "setRequestedOrientation hook failed: " + t);
        }
    }

    private static boolean hookLifecycle() {
        int resume = 0, destroy = 0;
        for (Method m : Instrumentation.class.getDeclaredMethods()) {
            if (m.getName().equals("callActivityOnResume")) {
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        JitGuard.tick(param.method);
                        if (!(param.args[0] instanceof Activity)) return;
                        Activity a = (Activity) param.args[0];
                        try {
                            if (FoldableLayout.anyOn() || FoldableLayout.host(a) != null) FoldableLayout.attach(a);
                        } catch (Throwable t) {
                            ModuleLog.line(TAG + "attach failed: " + t);
                        }
                    }
                });
                resume++;
            } else if (m.getName().equals("callActivityOnDestroy")) {
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        JitGuard.tick(param.method);
                        if (param.args[0] instanceof Activity) FoldableLayout.detach((Activity) param.args[0]);
                    }
                });
                destroy++;
            }
        }
        ModuleLog.line(TAG + "hooked callActivityOnResume x" + resume + ", callActivityOnDestroy x" + destroy);
        return resume > 0;
    }

    private static void hookConfig() throws NoSuchMethodException {
        Method m = Activity.class.getDeclaredMethod("onConfigurationChanged", Configuration.class);
        XposedBridge.hookMethod(m, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                JitGuard.tick(param.method);
                try {
                    FoldableLayout.beforeConfigChange((Activity) param.thisObject, (Configuration) param.args[0]);
                } catch (Throwable t) {
                    ModuleLog.line(TAG + "keep place capture failed: " + t);
                }
            }

            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    FoldableLayout.afterConfigChange((Activity) param.thisObject);
                } catch (Throwable t) {
                    ModuleLog.line(TAG + "config refresh failed: " + t);
                }
            }
        });
    }

    private static void hookOrientation() throws NoSuchMethodException {
        Method m = Activity.class.getDeclaredMethod("setRequestedOrientation", int.class);
        XposedBridge.hookMethod(m, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                JitGuard.tick(param.method);
                try {
                    int want = (Integer) param.args[0];
                    int use = Rotation.filter((Activity) param.thisObject, want);
                    if (use != want) param.args[0] = use;
                } catch (Throwable ignored) {}
            }
        });
    }
}
