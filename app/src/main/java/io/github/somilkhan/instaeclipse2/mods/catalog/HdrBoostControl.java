package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Turn off HDR brightness boost": HDR videos and photos make the screen flash brighter on
 * Android 15+ phones with HDR panels. Android 15 lets an app cap that per window and per
 * SurfaceView with {@code setDesiredHdrHeadroom(float)}: 1.0 means "no HDR headroom" (plain SDR
 * brightness), 0.0 means "system default".
 *
 * <p>Not an Instagram hook: it uses public platform APIs on Instagram's windows, so it does not
 * depend on the Instagram build. Called through reflection because Eclipse compiles against
 * API 34. Video players add SurfaceViews late, so the scan reruns (debounced) after layouts.
 */
public final class HdrBoostControl {

    static final String KEY = "disable_hdr_boost";
    private static final String TAG = "(InstaEclipse | HdrBoost): ";
    /** Window / SurfaceView headroom: 1.0 = SDR only, 0.0 = let the system decide. */
    static final float NO_HEADROOM = 1.0f, SYSTEM_DEFAULT = 0.0f;
    private static final long DEBOUNCE_MS = 250;

    private static Handler main;
    private static final Map<Object, Float> APPLIED = new WeakHashMap<>();
    private static final Map<Activity, Watcher> WATCHERS = new WeakHashMap<>();
    private static Method windowSetter, surfaceSetter;
    private static boolean registered;

    private HdrBoostControl() { }

    private static Handler main() {
        if (main == null) main = new Handler(Looper.getMainLooper());
        return main;
    }

    /** Platform support: Android 15 (API 35) and newer. */
    public static boolean supported() { return Build.VERSION.SDK_INT >= 35; }

    /** Headroom to request for the current switch state. */
    static float headroom(boolean on) { return on ? NO_HEADROOM : SYSTEM_DEFAULT; }

    public static synchronized void register(Application app) {
        if (registered || app == null) return;
        registered = true;
        if (!supported()) {
            ModuleLog.line(TAG + "framework-only; inactive below Android 15 (API 35), device has " + Build.VERSION.SDK_INT);
            return;
        }
        try {
            windowSetter = Window.class.getMethod("setDesiredHdrHeadroom", float.class);
            surfaceSetter = SurfaceView.class.getMethod("setDesiredHdrHeadroom", float.class);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ platform API missing: " + t);
            return;
        }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity a) {
                Watcher w = WATCHERS.get(a);
                if (w == null) WATCHERS.put(a, w = new Watcher(a));
                w.attach();
            }
            @Override public void onActivityPaused(Activity a) {
                Watcher w = WATCHERS.get(a);
                if (w != null) w.detach();
            }
            @Override public void onActivityDestroyed(Activity a) {
                Watcher w = WATCHERS.remove(a);
                if (w != null) w.detach();
            }
            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
        });
        FeatureStatusTracker.setHooked("DisableHdrBoost");
        ModuleLog.line(TAG + "✅ framework-only: watching Instagram windows");
    }

    private static void set(Method setter, Object target, float value) {
        if (Float.valueOf(value).equals(APPLIED.get(target))) return;
        try {
            setter.invoke(target, value);
            APPLIED.put(target, value);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ " + target.getClass().getSimpleName() + ": " + t);
            APPLIED.put(target, value); // don't retry a failing target on every layout
        }
    }

    private static void applyTree(View v, float value) {
        if (v instanceof SurfaceView) {
            set(surfaceSetter, v, value);
        } else if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) applyTree(g.getChildAt(i), value);
        }
    }

    private static final class Watcher implements ViewTreeObserver.OnGlobalLayoutListener, Runnable {
        private final java.lang.ref.WeakReference<Activity> ref;
        private boolean attached, queued;

        Watcher(Activity a) { ref = new java.lang.ref.WeakReference<>(a); }

        void attach() {
            Activity a = ref.get();
            if (attached || a == null || a.getWindow() == null) return;
            attached = true;
            a.getWindow().getDecorView().getViewTreeObserver().addOnGlobalLayoutListener(this);
            run();
        }

        void detach() {
            attached = false;
            queued = false;
            main().removeCallbacks(this);
            Activity a = ref.get();
            if (a == null || a.getWindow() == null) return;
            ViewTreeObserver vto = a.getWindow().getDecorView().getViewTreeObserver();
            if (vto.isAlive()) vto.removeOnGlobalLayoutListener(this);
        }

        @Override public void onGlobalLayout() {
            if (!attached || queued) return;
            queued = true;
            main().postDelayed(this, DEBOUNCE_MS);
        }

        @Override public void run() {
            queued = false;
            Activity a = ref.get();
            if (!attached || a == null || a.getWindow() == null) return;
            float value = headroom(FeatureCatalog.on(KEY));
            set(windowSetter, a.getWindow(), value);
            applyTree(a.getWindow().getDecorView(), value);
        }
    }
}
