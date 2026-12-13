package io.github.somilkhan.instaeclipse2.mods.catalog;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindClass;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.ClassMatcher;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.ClassData;
import org.luckypray.dexkit.result.MethodData;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexQuery;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Don't save recent searches": opening an account, tag, place or keyword from search neither
 * tells the server ({@code fbsearch/register_recent_search_click/}) nor adds it to the local
 * recent list ({@code RecentSearchCache}). Entries already in Recent stay until cleared.
 *
 * <p>457.0.0.55.73: {@code X.0GVW.A00(UserSession, String, String, int)} posts the click;
 * {@code X.0C1a.A04(Object)} moves or inserts the item at the top of the cache (the only
 * {@code (Object)V} there that stamps {@code System.currentTimeMillis()}).
 */
public class RecentSearchesHook {

    static final String KEY = "privacy_recent_searches";
    private static final String TAG = "(InstaEclipse | RecentSearches): ";

    public void install(DexKitBridge bridge) {
        ClassLoader cl = Module.hostClassLoader;
        XC_MethodHook skip = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (FeatureCatalog.on(KEY)) param.setResult(null);
            }
        };
        int hooks = 0;
        try {
            for (MethodData md : DexQuery.findMethod(bridge, "q_72ec943ff20e74a7", FindMethod.create().matcher(MethodMatcher.create()
                    .returnType("void").paramCount(4)
                    .usingStrings("fbsearch/register_recent_search_click/")))) {
                if (!md.isMethod()) continue;
                XposedBridge.hookMethod(md.getMethodInstance(cl), skip);
                hooks++;
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ register click: " + t);
        }
        try {
            for (ClassData cache : bridge.findClass(FindClass.create().matcher(ClassMatcher.create()
                    .usingStrings("Error saving recent searches. Clearing results.")))) {
                for (MethodData md : DexQuery.findMethod(bridge, "q_a75cc77f1cbb3dfe", FindMethod.create().matcher(MethodMatcher.create()
                        .declaredClass(cache.getName()).returnType("void").paramTypes("java.lang.Object")
                        .addInvoke(MethodMatcher.create().declaredClass("java.lang.System").name("currentTimeMillis"))))) {
                    XposedBridge.hookMethod(md.getMethodInstance(cl), skip);
                    hooks++;
                }
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ local cache: " + t);
        }
        ModuleLog.line(TAG + (hooks > 0 ? "✅ " : "❌ ") + hooks + " hook(s)");
        if (hooks > 0) FeatureStatusTracker.setHooked("SkipRecentSearches");
    }
}
