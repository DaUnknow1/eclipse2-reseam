package io.github.somilkhan.instaeclipse2.mods.browse;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Keeps track of the screen (Surface) the user is on. Hooks the stable
 * androidx.fragment.app.Fragment#onResume and Activity#onResume (both resolved on 457) and reads
 * each fragment's analytics module name. Listeners run on the main thread when the surface changes.
 */
public final class SurfaceTracker {
    private SurfaceTracker() {}

    public interface Listener { void onSurface(Activity activity, Surface now, Surface before); }

    private static final String TAG = "(InstaEclipse | Browse.Surface): ";
    private static final Map<Class<?>, Method> MODULE = new ConcurrentHashMap<>();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static volatile Surface current;
    private static volatile Surface previous;
    private static volatile long changedAt;
    private static volatile WeakReference<Activity> activity = new WeakReference<>(null);
    private static volatile boolean installed;

    public static Surface current() { return current; }
    public static Surface previous() { return previous; }
    public static long changedAt() { return changedAt; }
    public static boolean installed() { return installed; }
    public static Activity activity() { return activity.get(); }
    public static boolean is(Surface s) { return s != null && s == current; }

    public static void listen(Listener l) { LISTENERS.add(l); }

    static void install() {
        if (installed) return;
        Class<?> fragment = XposedHelpers.findClass("androidx.fragment.app.Fragment", Module.hostClassLoader);
        XposedHelpers.findAndHookMethod(fragment, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                Object f = param.thisObject;
                Surface s = Surface.classify(moduleName(f), f.getClass().getName());
                if (s != null) update(activityOf(f), s);
            }
        });
        XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                Activity a = (Activity) param.thisObject;
                activity = new WeakReference<>(a);
                String n = a.getClass().getName();
                if (n.toLowerCase(java.util.Locale.ROOT).contains("quicksnap")) update(a, Surface.INSTANTS);
            }
        });
        installed = true;
        ModuleLog.line(TAG + "✅ Hooked Fragment.onResume + Activity.onResume");
    }

    private static void update(Activity a, Surface s) {
        if (a != null) activity = new WeakReference<>(a);
        Surface before = current;
        if (before == s) return;
        previous = before;
        current = s;
        changedAt = SystemClock.uptimeMillis();
        final Activity act = a != null ? a : activity.get();
        MAIN.post(() -> {
            for (Listener l : LISTENERS) {
                try { l.onSurface(act, s, before); } catch (Throwable t) { ModuleLog.line(TAG + "⚠️ listener: " + t); }
            }
        });
    }

    static String moduleName(Object fragment) {
        Class<?> c = fragment.getClass();
        Method m = MODULE.get(c);
        if (m == null) {
            Method found;
            try {
                found = c.getMethod("getModuleName");
                if (found.getReturnType() != String.class || found.getParameterCount() != 0) found = null;
            } catch (Throwable t) {
                found = null;
            }
            m = found != null ? found : NONE;
            MODULE.put(c, m);
        }
        if (m == NONE) return null;
        try {
            return (String) m.invoke(fragment);
        } catch (Throwable t) {
            return null;
        }
    }

    private static final Method NONE;
    static {
        Method n = null;
        try { n = Object.class.getMethod("hashCode"); } catch (Throwable ignored) { }
        NONE = n;
    }

    private static Activity activityOf(Object fragment) {
        try {
            Object a = XposedHelpers.callMethod(fragment, "getActivity");
            return a instanceof Activity ? (Activity) a : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
