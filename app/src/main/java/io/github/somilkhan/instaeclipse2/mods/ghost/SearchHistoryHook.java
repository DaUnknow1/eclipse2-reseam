package io.github.somilkhan.instaeclipse2.mods.ghost;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import io.github.somilkhan.instaeclipse2.xposedcompat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.xposedcompat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitQueryCache;

/**
 * Don't save searches (#280): profiles, tags and places you open from Search stay out of Recent.
 *
 * <p>Instagram keeps Recent in two places. On the server, a tap on a result is registered with
 * fbsearch/register_recent_search_click/, which IGNetworkInterceptor drops. On the phone,
 * RecentSearchCache (found by its "Error saving recent searches" log) adds the entry to the top of
 * its list and saves it; that add is skipped here. Searches saved before stay until cleared in
 * Instagram.
 */
public final class SearchHistoryHook {

    private static final String TAG = "(Eclipse2|SearchHistory) ";
    private static final String CACHE_KEY = "RecentSearchCache_add";

    private SearchHistoryHook() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        try {
            Method add = DexKitCache.isCacheValid() ? DexKitCache.loadMethod(CACHE_KEY, cl) : null;
            if (add == null) {
                List<MethodData> owners = DexKitQueryCache.findMethod(bridge, FindMethod.create().matcher(MethodMatcher.create()
                        .usingStrings("Error saving recent searches. Clearing results.")));
                if (owners.isEmpty()) {
                    ModuleLog.line(TAG + "❌ RecentSearchCache not found");
                    return;
                }
                // The add: (Object) -> void that puts the new entry at the top (List.add(0, entry)).
                for (MethodData md : DexKitQueryCache.findMethod(bridge, FindMethod.create().matcher(MethodMatcher.create()
                        .declaredClass(owners.get(0).getClassName())
                        .paramCount(1).returnType("void")
                        .addInvoke("Ljava/util/List;->add(ILjava/lang/Object;)V")))) {
                    Method m = md.getMethodInstance(cl);
                    if (Modifier.isStatic(m.getModifiers()) || m.getParameterTypes()[0] == List.class) continue;
                    add = m;
                    break;
                }
                if (add == null) {
                    ModuleLog.line(TAG + "❌ add method not found in " + owners.get(0).getClassName());
                    return;
                }
                DexKitCache.saveMethod(CACHE_KEY, add);
            }
            XposedBridge.hookMethod(add, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                    if (FeatureFlags.disableSearchHistory) param.setResult(null);
                }
            });
            FeatureStatusTracker.setHooked("DisableSearchHistory");
            ModuleLog.line(TAG + "✅ " + add.getDeclaringClass().getName() + "." + add.getName());
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }
}
