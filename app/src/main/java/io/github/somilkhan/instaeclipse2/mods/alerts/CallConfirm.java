package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * confirm_calls: asks "Start a call?" before an audio or video call starts. Hooks the DM call
 * starter every call button goes through (457: classes4 X/07Es.A02(?, ?,
 * RtcStartCoWatchPlaybackArguments, boolean) void, the only method with that signature, logging
 * "itas-android"; callers: thread header 07QN audio/video, 0EwM, 08NK, 08Nq). The original call
 * runs unchanged after the user confirms.
 */
final class CallConfirm {
    static final String STATUS = "ConfirmCalls";
    static final String KEY = "confirm_calls";
    private static final String ARGS = "com.instagram.model.rtc.cowatch.RtcStartCoWatchPlaybackArguments";
    private static final String CACHE = "Alerts_call_start_v1";
    private static volatile boolean asking;

    private CallConfirm() {}

    static void install(DexKitBridge bridge, ClassLoader loader) {
        Method m = DexKitCache.isCacheValid() ? DexKitCache.loadMethod(CACHE, loader) : null;
        if (!valid(m)) m = find(bridge, loader);
        if (m == null) { FeatureStatusTracker.setBroken(STATUS, "call starter not found"); return; }
        DexKitCache.saveMethod(CACHE, m);
        final Method target = m;
        try {
            XposedBridge.hookMethod(target, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (!FeatureCatalog.on(KEY)) return;
                    Activity a = UIHookManager.getCurrentActivity();
                    if (a == null || a.isFinishing()) return; // no screen to ask on: keep Instagram's behavior
                    p.setResult(null);
                    if (asking) return; // a confirmation is already open
                    Object self = p.thisObject;
                    Object[] args = p.args.clone();
                    a.runOnUiThread(() -> ask(a, target, self, args));
                }
            });
            FeatureStatusTracker.setHooked("ConfirmCalls");
            ModuleLog.line("(IE|Calls) call starter hooked: " + target.getDeclaringClass().getName() + "." + target.getName());
        } catch (Throwable t) {
            FeatureStatusTracker.setBroken(STATUS, "hook failed");
        }
    }

    private static void ask(Activity a, Method target, Object self, Object[] args) {
        asking = true;
        IeDialog d = new IeDialog(a).title(I18n.t(a, R.string.alerts_call_confirm_title))
                .message(I18n.t(a, R.string.alerts_call_confirm_msg));
        d.onDismiss(() -> asking = false);
        d.primary(I18n.t(a, R.string.alerts_call_confirm_yes), () -> {
            asking = false;
            try {
                XposedBridge.invokeOriginalMethod(target, self, args);
                FeatureStatusTracker.setRuntimeObserved(STATUS);
            } catch (Throwable t) { ModuleLog.line("(IE|Calls) confirmed call failed: " + t.getClass().getSimpleName()); }
        });
        d.secondary(I18n.t(a, R.string.alerts_cancel), null);
        d.show();
    }

    private static Method find(DexKitBridge bridge, ClassLoader loader) {
        try {
            for (MethodData data : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                    .usingStrings("itas-android").returnType("void").paramCount(4)))) {
                Method m = data.getMethodInstance(loader);
                if (valid(m)) return m;
            }
        } catch (Throwable ignored) {}
        try { // Fallback: signature only.
            for (MethodData data : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                    .returnType("void").paramTypes(null, null, ARGS, "boolean")))) {
                Method m = data.getMethodInstance(loader);
                if (valid(m)) return m;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static boolean valid(Method m) {
        if (m == null || Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class) return false;
        Class<?>[] p = m.getParameterTypes();
        return p.length == 4 && p[2].getName().equals(ARGS) && p[3] == boolean.class;
    }
}
