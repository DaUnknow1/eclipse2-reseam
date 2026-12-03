package io.github.somilkhan.instaeclipse2.mods.leftovers;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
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
 * "Don't report Blend visits": skips the {@code UpdateBlendLastVisitedTime} GraphQL mutation
 * ({@code xdt_update_blend_last_visit_time}) that opening a Blend sends.
 *
 * <p>Instagram 457.0.0.55.73: the mutation is built in case 1 of the shared Kotlin coroutine
 * lambda X.0561 (the switch field {@code $t}, created by the Blend refresh with {@code $t = 1}
 * next to {@code updateBlendMetadataViaRest}). Hooking that class's {@code invokeSuspend} and
 * returning {@code Unit} for {@code $t == 1} ends only that coroutine; the metadata refresh and
 * every other case of the class run untouched. {@code VISIT_CASE} is build specific: the
 * lookup (both strings in the same method) and the check below fail safe on another build.
 */
final class BlendVisitHook {

    static final String KEY = "hide_blend_visits";
    static final int VISIT_CASE = 1;
    private static final String CACHE = "BlendVisits";
    private static final String TAG = "(InstaEclipse | BlendVisits): ";

    void install(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        Method m = null;
        if (DexKitCache.isCacheValid()) m = DexKitCache.loadMethod(CACHE, cl);
        if (m == null) {
            List<MethodData> found = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                    .name("invokeSuspend").usingStrings("UpdateBlendLastVisitedTime", "xdt_update_blend_last_visit_time")));
            if (found.size() != 1) {
                ModuleLog.line(TAG + "❌ " + found.size() + " visit coroutines");
                FeatureStatusTracker.setBroken("BlendVisits");
                return;
            }
            m = (Method) found.get(0).getMethodInstance(cl);
            // the case switch must exist on this build, else the hook would never match
            m.getDeclaringClass().getDeclaredField("$t");
            DexKitCache.saveMethod(CACHE, m);
        }
        final Object unit = Class.forName("kotlin.Unit", false, cl).getField("INSTANCE").get(null);
        XposedBridge.hookMethod(m, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (isVisitCase(param.thisObject) && FeatureCatalog.on(KEY)) param.setResult(unit);
            }
        });
        ModuleLog.line(TAG + "✅ Hooked " + m.getDeclaringClass().getName() + "." + m.getName());
        FeatureStatusTracker.setHooked("BlendVisits");
    }

    /** True when the coroutine instance is the visit case (its {@code $t} switch field is {@link #VISIT_CASE}). */
    static boolean isVisitCase(Object coroutine) {
        if (coroutine == null) return false;
        try {
            Field f = coroutine.getClass().getDeclaredField("$t");
            f.setAccessible(true);
            return f.getInt(coroutine) == VISIT_CASE;
        } catch (Throwable t) {
            return false;
        }
    }
}
