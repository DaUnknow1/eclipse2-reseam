package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.view.View;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Window size and fold posture of each Instagram activity.
 *
 * <p>Posture comes from the device's Jetpack WindowManager extensions library
 * ({@code androidx.window.extensions}), the same OEM library Instagram itself declares as an optional
 * {@code <uses-library>} in its 457 manifest and reaches through {@code WindowExtensionsProvider}
 * (smali classes5/X/0ADY). It is a system shared library on Pixel, Samsung and other foldables and
 * on the Android Studio foldable emulators, so it is loaded into Instagram's class loader there; on
 * phones without it the posture is simply "none" and only the size rules can apply. Width and
 * height come from {@link Configuration#screenWidthDp}/{@code screenHeightDp}.
 */
public final class WindowWatcher {
    private WindowWatcher() {}

    private static final String TAG = "(InstaEclipse | Foldable): ";

    /** FoldingFeature.STATE_HALF_OPENED and TYPE_HINGE in androidx.window.extensions. */
    static final int STATE_HALF_OPENED = 2, TYPE_HINGE = 2;

    private static final class Info {
        Object listener;
        Object component;
        Method remove;
        int[] fold;
        boolean halfOpened, separating;
    }

    private static final Map<Activity, Info> INFO = new WeakHashMap<>();
    private static volatile boolean extensionsMissing;
    private static volatile boolean extensionsLogged;

    public interface Callback { void onChanged(Activity activity); }

    /** Starts listening for fold changes of {@code activity}; {@code cb} runs on the main thread. */
    public static synchronized void register(Activity activity, Callback cb) {
        if (INFO.containsKey(activity)) return;
        Info info = new Info();
        INFO.put(activity, info);
        if (extensionsMissing) return;
        try {
            ClassLoader cl = activity.getClassLoader();
            Class<?> provider = Class.forName("androidx.window.extensions.WindowExtensionsProvider", true, cl);
            Object ext = provider.getMethod("getWindowExtensions").invoke(null);
            if (ext == null) throw new ClassNotFoundException("no WindowExtensions");
            Object component = ext.getClass().getMethod("getWindowLayoutComponent").invoke(ext);
            if (component == null) throw new ClassNotFoundException("no WindowLayoutComponent");
            Method add = null;
            for (Method m : component.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!m.getName().equals("addWindowLayoutInfoListener") || p.length != 2 || !p[1].isInterface()) continue;
                if (!p[0].isAssignableFrom(activity.getClass())) continue;
                // vendor API 1 takes java.util.function.Consumer; later ones also offer the
                // library's own Consumer. Prefer the platform one, both deliver WindowLayoutInfo.
                if (add == null || p[1] == java.util.function.Consumer.class) add = m;
            }
            if (add == null) throw new NoSuchMethodException("addWindowLayoutInfoListener");
            Class<?> consumerType = add.getParameterTypes()[1];
            Object listener = Proxy.newProxyInstance(consumerType.getClassLoader(), new Class<?>[]{consumerType},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "accept":
                                if (args != null && args.length == 1) onLayoutInfo(activity, args[0], cb);
                                return null;
                            case "hashCode": return System.identityHashCode(proxy);
                            case "equals": return args != null && proxy == args[0];
                            case "toString": return "EclipseFoldListener";
                            default: return null;
                        }
                    });
            add.invoke(component, activity, listener);
            info.listener = listener;
            info.component = component;
            for (Method m : component.getClass().getMethods()) {
                if (m.getName().equals("removeWindowLayoutInfoListener") && m.getParameterTypes().length == 1
                        && m.getParameterTypes()[0] == consumerType) info.remove = m;
            }
            if (!extensionsLogged) {
                extensionsLogged = true;
                ModuleLog.line(TAG + "window extensions found, posture tracking on");
            }
        } catch (ClassNotFoundException | NoClassDefFoundError e) {
            extensionsMissing = true;
            ModuleLog.line(TAG + "no window extensions on this device: size rules only");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "posture listener failed: " + t);
        }
    }

    public static synchronized void unregister(Activity activity) {
        Info info = INFO.remove(activity);
        if (info == null || info.listener == null || info.remove == null) return;
        try { info.remove.invoke(info.component, info.listener); } catch (Throwable ignored) {}
    }

    private static void onLayoutInfo(Activity activity, Object layoutInfo, Callback cb) {
        int[] fold = null;
        boolean half = false, separating = false;
        try {
            Object list = layoutInfo.getClass().getMethod("getDisplayFeatures").invoke(layoutInfo);
            if (list instanceof List) {
                for (Object f : (List<?>) list) {
                    Method getState;
                    try { getState = f.getClass().getMethod("getState"); } catch (NoSuchMethodException e) { continue; }
                    Rect b = (Rect) f.getClass().getMethod("getBounds").invoke(f);
                    int state = (Integer) getState.invoke(f);
                    int type = (Integer) f.getClass().getMethod("getType").invoke(f);
                    if (b == null) continue;
                    fold = new int[]{b.left, b.top, b.right, b.bottom};
                    half = state == STATE_HALF_OPENED;
                    separating = half || (type == TYPE_HINGE && (b.width() > 0 && b.height() > 0));
                    break;
                }
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "bad layout info: " + t);
        }
        synchronized (WindowWatcher.class) {
            Info info = INFO.get(activity);
            if (info == null) return;
            info.fold = fold;
            info.halfOpened = half;
            info.separating = separating;
        }
        View decor = activity.getWindow() != null ? activity.getWindow().peekDecorView() : null;
        if (decor != null) decor.post(() -> cb.onChanged(activity));
    }

    /** Current state of {@code activity}'s window. */
    public static FoldState state(Activity activity) {
        Configuration c = activity.getResources().getConfiguration();
        float density = activity.getResources().getDisplayMetrics().density;
        int wPx = 0, hPx = 0;
        View decor = activity.getWindow() != null ? activity.getWindow().peekDecorView() : null;
        if (decor != null) { wPx = decor.getWidth(); hPx = decor.getHeight(); }
        if (wPx <= 0 || hPx <= 0) {
            wPx = Math.round(c.screenWidthDp * density);
            hPx = Math.round(c.screenHeightDp * density);
        }
        boolean multi = false;
        try { multi = activity.isInMultiWindowMode(); } catch (Throwable ignored) {}
        int[] fold;
        boolean half, sep;
        synchronized (WindowWatcher.class) {
            Info info = INFO.get(activity);
            fold = info != null ? info.fold : null;
            half = info != null && info.halfOpened;
            sep = info != null && info.separating;
        }
        return new FoldState(c.screenWidthDp, c.screenHeightDp, wPx, hPx, density, multi, fold, half, sep);
    }
}
