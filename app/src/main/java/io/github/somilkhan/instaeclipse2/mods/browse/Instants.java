package io.github.somilkhan.instaeclipse2.mods.browse;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Instants switches.
 * <ul>
 *   <li>Allow screenshots: while the Instants screen is open, FLAG_SECURE is cleared and refused
 *       (framework Window#setFlags, the method the global "Allow screenshots" also uses).</li>
 *   <li>Full-screen Instants ("New Instants UI"): hides the status and navigation bars in the Instants
 *       camera and viewer; a swipe from the edge shows them for a moment.</li>
 *   <li>Preview before sending: the photo capture handler of
 *       com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel (the method
 *       mods/media/InstantUploadHook already resolves on 457: A1C(Context, Bitmap, …)Object, a
 *       suspend function) is held back; the photo is shown with Send / Discard, and Send runs the
 *       original handler with the same arguments. It is hooked with the lowest priority, so
 *       "Upload Instants from gallery" swaps its photo in first and the preview shows that photo.</li>
 * </ul>
 */
final class Instants {
    private Instants() {}

    private static final String TAG = "(InstaEclipse | Browse.Instants): ";
    static final String VM = "com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel";

    static boolean screenshotsNow(Activity a) {
        if (!Keys.on(Keys.INSTANTS_SCREENSHOTS)) return false;
        if (SurfaceTracker.is(Surface.INSTANTS)) return true;
        return a != null && a.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("quicksnap");
    }

    static void installScreenshots() {
        XposedHelpers.findAndHookMethod(Window.class, "setFlags", int.class, int.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                int flags = (int) param.args[0], mask = (int) param.args[1];
                if ((flags & mask & WindowManager.LayoutParams.FLAG_SECURE) == 0) return;
                if (!screenshotsNow(SurfaceTracker.activity())) return;
                param.args[0] = flags & ~WindowManager.LayoutParams.FLAG_SECURE;
            }
        });
        SurfaceTracker.listen((a, now, before) -> {
            if (a == null) return;
            if (now == Surface.INSTANTS && Keys.on(Keys.INSTANTS_SCREENSHOTS))
                a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            if (Keys.on(Keys.INSTANTS_NEW_UI) && (now == Surface.INSTANTS || before == Surface.INSTANTS))
                immersive(a, now == Surface.INSTANTS);
        });
        ModuleLog.line(TAG + "✅ Hooked Window.setFlags (Instants screen only)");
        FeatureStatusTracker.setHooked("InstantsScreenshots");
        FeatureStatusTracker.setHooked("InstantsFullscreen");
    }

    @SuppressWarnings("deprecation")
    static void immersive(Activity a, boolean on) {
        Window w = a.getWindow();
        if (w == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = w.getInsetsController();
                if (c == null) return;
                if (on) {
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    c.hide(WindowInsets.Type.systemBars());
                } else c.show(WindowInsets.Type.systemBars());
            } else {
                View d = w.getDecorView();
                int f = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
                d.setSystemUiVisibility(on ? d.getSystemUiVisibility() | f : d.getSystemUiVisibility() & ~f);
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ immersive " + t);
        }
    }

    // ---- preview before sending ----

    /** The unique photo capture handler: (Context, Bitmap, model, …)Object with one Bitmap and no File. */
    static Method findCapture(Class<?> vm) {
        Method found = null;
        for (Method m : vm.getDeclaredMethods()) {
            if (m.getReturnType() != Object.class || m.isSynthetic() || m.isBridge()) continue;
            Class<?>[] p = m.getParameterTypes();
            if (!CaptureShape.matches(p, Context.class, Bitmap.class)) continue;
            if (found != null) return null;
            found = m;
        }
        return found;
    }

    static void installPreview() {
        Class<?> vm = XposedHelpers.findClass(VM, Module.hostClassLoader);
        Method capture = findCapture(vm);
        if (capture == null) {
            ModuleLog.line(TAG + "❌ capture handler not unique on " + VM);
            FeatureStatusTracker.setBroken("InstantsPreview", "capture handler not found");
            return;
        }
        Class<?> continuation;
        Object unit;
        try {
            continuation = Class.forName("kotlin.coroutines.Continuation", false, Module.hostClassLoader);
            unit = Class.forName("kotlin.Unit", false, Module.hostClassLoader).getField("INSTANCE").get(null);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ kotlin runtime: " + t);
            return;
        }
        capture.setAccessible(true);
        XposedBridge.hookMethod(capture, new XC_MethodHook(XC_MethodHook.PRIORITY_LOWEST) {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (!Keys.on(Keys.INSTANTS_PREVIEW)) return;
                Object[] args = param.args;
                if (args == null || args.length < 2 || !(args[1] instanceof Bitmap)) return;
                int ci = args.length - 1;
                if (!continuation.isInstance(args[ci])) return;
                Activity a = SurfaceTracker.activity();
                if (a == null) return;
                Object[] copy = args.clone();
                Object self = param.thisObject;
                boolean onMain = Looper.myLooper() == Looper.getMainLooper();
                param.setResult(unit);
                SurfaceTracker.MAIN.post(() -> preview(a, (Bitmap) copy[1], () -> send(capture, self, copy, ci, continuation, onMain)));
            }
        });
        ModuleLog.line(TAG + "✅ Hooked " + vm.getName() + "." + capture.getName() + " (preview)");
        FeatureStatusTracker.setHooked("InstantsPreview");
    }

    private static void preview(Activity a, Bitmap bmp, Runnable send) {
        try {
            IeDialog dlg = new IeDialog(a).title(I18n.t(a, R.string.browse_instants_preview_title));
            ImageView iv = new ImageView(a);
            iv.setImageBitmap(bmp);
            iv.setAdjustViewBounds(true);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int h = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.55f);
            iv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h));
            dlg.view(iv);
            dlg.primary(I18n.t(a, R.string.browse_send), send);
            dlg.secondary(I18n.t(a, R.string.browse_discard), () -> { });
            dlg.cancelable(false);
            dlg.show();
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ preview " + t + "; sending");
            send.run();
        }
    }

    /** Runs the original handler with a fresh continuation on the original continuation's context. */
    private static void send(Method capture, Object self, Object[] args, int ci, Class<?> continuation, boolean onMain) {
        Object orig = args[ci];
        Object fresh = Proxy.newProxyInstance(continuation.getClassLoader(), new Class<?>[]{continuation}, (proxy, m, a) -> {
            switch (m.getName()) {
                case "getContext": return continuation.getMethod("getContext").invoke(orig);
                case "resumeWith": return null;
                case "hashCode": return System.identityHashCode(proxy);
                case "equals": return proxy == a[0];
                case "toString": return "EclipsePreviewContinuation";
                default: return null;
            }
        });
        Object[] call = args.clone();
        call[ci] = fresh;
        Runnable r = () -> {
            try {
                XposedBridge.invokeOriginalMethod(capture, Modifier.isStatic(capture.getModifiers()) ? null : self, call);
            } catch (Throwable t) {
                ModuleLog.line(TAG + "❌ send " + t);
            }
        };
        if (onMain) r.run();
        else new Thread(r, "eclipse-instants-send").start();
    }
}
