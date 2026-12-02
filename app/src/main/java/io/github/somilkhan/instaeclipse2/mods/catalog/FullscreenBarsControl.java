package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Full screen Home / Reels": while Home or the Reels tab is resumed, the status and navigation
 * bars are hidden; a swipe from the edge shows them for a moment (transient bars). Leaving the
 * screen, or Instagram, restores them.
 *
 * <p>Uses the stable {@code androidx.fragment.app.Fragment.onResume/onPause} and each screen's
 * analytics module name ({@code getModuleName()}), so no obfuscated names are needed.
 */
public class FullscreenBarsControl {

    static final String HOME = "fullscreen_home", REELS = "fullscreen_reels";
    private static final String TAG = "(InstaEclipse | Fullscreen): ";
    private static final Map<Class<?>, Method> MODULE = new ConcurrentHashMap<>();
    private static final Method NONE;
    static {
        Method m = null;
        try { m = Object.class.getMethod("toString"); } catch (Throwable ignored) { }
        NONE = m;
    }

    public void install() {
        try {
            Class<?> fragment = XposedHelpers.findClass("androidx.fragment.app.Fragment", Module.hostClassLoader);
            XposedHelpers.findAndHookMethod(fragment, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (!FeatureCatalog.on(HOME) && !FeatureCatalog.on(REELS)) return;
                    if (wants(moduleName(param.thisObject), FeatureCatalog.on(HOME), FeatureCatalog.on(REELS)))
                        apply(activity(param.thisObject), true);
                }
            });
            XposedHelpers.findAndHookMethod(fragment, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!FeatureCatalog.on(HOME) && !FeatureCatalog.on(REELS)) return;
                    if (wants(moduleName(param.thisObject), true, true)) apply(activity(param.thisObject), false);
                }
            });
            ModuleLog.line(TAG + "✅ Hooked Fragment.onResume/onPause");
            FeatureStatusTracker.setHooked("FullscreenBars");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }

    /** Pure decision, unit-tested. */
    static boolean wants(String module, boolean home, boolean reels) {
        if (module == null) return false;
        if (home && isHome(module)) return true;
        return reels && module.startsWith("clips_viewer_");
    }

    static boolean isHome(String module) {
        return "feed_timeline".equals(module) || "feed_timeline_following".equals(module)
                || "feed_timeline_favorites".equals(module) || "main_feed".equals(module);
    }

    private static String moduleName(Object fragment) {
        Class<?> c = fragment.getClass();
        Method m = MODULE.get(c);
        if (m == null) {
            try {
                m = c.getMethod("getModuleName");
                if (m.getReturnType() != String.class || m.getParameterCount() != 0) m = NONE;
            } catch (Throwable t) {
                m = NONE;
            }
            if (m != null) MODULE.put(c, m);
        }
        if (m == null || m == NONE) return null;
        try {
            return (String) m.invoke(fragment);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Activity activity(Object fragment) {
        try {
            Object a = XposedHelpers.callMethod(fragment, "getActivity");
            return a instanceof Activity ? (Activity) a : null;
        } catch (Throwable t) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static void apply(Activity activity, boolean hide) {
        if (activity == null) return;
        Window w = activity.getWindow();
        if (w == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = w.getInsetsController();
                if (c == null) return;
                if (hide) {
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    c.hide(WindowInsets.Type.systemBars());
                } else {
                    c.show(WindowInsets.Type.systemBars());
                }
            } else {
                View decor = w.getDecorView();
                int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
                int cur = decor.getSystemUiVisibility();
                decor.setSystemUiVisibility(hide ? cur | flags : cur & ~flags);
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ " + t);
        }
    }
}
