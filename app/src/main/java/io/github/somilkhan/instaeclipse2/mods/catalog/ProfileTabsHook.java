package io.github.somilkhan.instaeclipse2.mods.catalog;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexQuery;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hides profile tabs (Reels, Reposts, Tagged).
 *
 * <p>457.0.0.55.73: X.0Bqi.A00(User)List returns the ordered tab ids for a profile
 * ("profile_media_grid", "profile_clips", "profile_reposts", "profile_tagged_media_photos_of_you", ...).
 * We drop the hidden ids from the result; the grid tab is never removed.
 */
public class ProfileTabsHook {

    private static final String TAG = "(InstaEclipse | ProfileTabs): ";

    public void install(DexKitBridge bridge) {
        try {
            ClassLoader cl = Module.hostClassLoader;
            List<MethodData> found = DexQuery.findMethod(bridge, "q_fc4821a99f60786d", FindMethod.create().matcher(MethodMatcher.create()
                    .usingStrings("profile_clips", "profile_reposts", "profile_tagged_media_photos_of_you")
                    .returnType("java.util.List").paramTypes("com.instagram.user.model.User")));
            if (found.size() != 1) {
                ModuleLog.line(TAG + "❌ expected 1 profile tab list builder, found " + found.size());
                return;
            }
            Method target = found.get(0).getMethodInstance(cl);
            XposedBridge.hookMethod(target, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    Object r = param.getResult();
                    if (r instanceof List) param.setResult(filter((List<?>) r));
                }
            });
            ModuleLog.line(TAG + "✅ Hooked " + target.getDeclaringClass().getName() + "." + target.getName());
            FeatureStatusTracker.setHooked("HideProfileTabs");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }

    public static String keyFor(String tab) {
        if (tab == null) return null;
        switch (tab) {
            case "profile_clips": return "hide_profile_reels_tab";
            case "profile_reposts": return "hide_profile_reposts_tab";
            case "profile_tagged_media_photos_of_you": return "hide_profile_tagged_tab";
            default: return null;
        }
    }

    /** Returns the same list when nothing is hidden, never an empty list. */
    static List<?> filter(List<?> tabs) {
        List<Object> out = null;
        for (int i = 0; i < tabs.size(); i++) {
            Object t = tabs.get(i);
            String key = t instanceof String ? keyFor((String) t) : null;
            boolean drop = key != null && FeatureCatalog.on(key);
            if (drop && out == null) out = new ArrayList<>(tabs.subList(0, i));
            else if (!drop && out != null) out.add(t);
        }
        return out == null || out.isEmpty() ? tabs : out;
    }
}
