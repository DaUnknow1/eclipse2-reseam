package io.github.somilkhan.instaeclipse2.mods.leftovers;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * "Listen to voice notes secretly": drops the voice "played" receipt.
 *
 * <p>Instagram 457.0.0.55.73: the voice sibling of the view-once seen reporter
 * ({@code GhostViewOnceHook}) posts {@code direct_v2/visual_threads/%s/item_seen/} with
 * {@code target_item_type=voice_media} (X.05ti.HCv(?, ?, X.0ArI), mutation X.0ISU
 * "send_voice_item_seen_marker"). Both strings in one 3-param void method select only it; the
 * view-once reporter carries "raven_media" instead.
 */
final class SecretVoiceHook {

    static final String KEY = "secret_voice_notes";
    private static final String CACHE = "SecretVoiceNotes";
    private static final String TAG = "(InstaEclipse | SecretVoice): ";

    void install(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        if (DexKitCache.isCacheValid()) {
            Method cached = DexKitCache.loadMethod(CACHE, cl);
            if (cached != null) { hook(cached, "cached"); return; }
        }
        List<MethodData> found = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .usingStrings("direct_v2/visual_threads/%s/item_seen/", "voice_media")));
        for (MethodData md : found) {
            if (!isReporterShape(md.getParamCount(), md.getReturnTypeName())) continue;
            Method m = (Method) md.getMethodInstance(cl);
            DexKitCache.saveMethod(CACHE, m);
            hook(m, "lookup");
            return;
        }
        ModuleLog.line(TAG + "❌ voice seen reporter not found (" + found.size() + " candidates)");
        FeatureStatusTracker.setBroken("SecretVoiceNotes");
    }

    /** The reporter is {@code (session, thread-context, item) -> void}. */
    static boolean isReporterShape(int paramCount, String returnType) {
        return paramCount == 3 && "void".equals(returnType);
    }

    private static void hook(Method m, String how) {
        XposedBridge.hookMethod(m, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (FeatureCatalog.on(KEY)) param.setResult(null);
            }
        });
        ModuleLog.line(TAG + "✅ Hooked (" + how + "): " + m.getDeclaringClass().getName() + "." + m.getName());
        FeatureStatusTracker.setHooked("SecretVoiceNotes");
    }
}
