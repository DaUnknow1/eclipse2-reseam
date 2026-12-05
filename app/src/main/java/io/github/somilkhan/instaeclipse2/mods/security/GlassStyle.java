package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Glass material for Eclipse's own sheets and dialogs (catalog {@code myinsta_glass}): the sheet
 * becomes translucent and, on Android 12+ (API 31), the Instagram screen behind it is blurred with
 * {@link RenderEffect} for as long as any Eclipse sheet is on screen. Older versions get a darker
 * dim and a nearly opaque sheet instead (tint fallback), so text stays readable.
 *
 * <p>{@link #attach} is called by DialogUtils (bottom sheets) and IeDialog (cards) right after they
 * build their content; it never touches a dialog's decor before it is shown.
 */
public final class GlassStyle {
    private GlassStyle() {}

    /** Sheets on screen per host activity; the blur goes away when the last one detaches. */
    private static final Map<Activity, Integer> open = new WeakHashMap<>();

    public static boolean enabled() { return FeatureCatalog.on("myinsta_glass"); }

    /** Applies the glass look to {@code sheet} (the dialog's content view) when the switch is on. */
    public static void attach(Context context, Dialog dialog, View sheet) {
        if (sheet == null || !enabled()) return;
        try {
            int sdk = Build.VERSION.SDK_INT;
            Drawable bg = sheet.getBackground();
            if (bg instanceof GradientDrawable) {
                GradientDrawable g = (GradientDrawable) bg.mutate();
                g.setAlpha(GlassPolicy.sheetAlpha(FeatureCatalog.num("glass_opacity"), sdk));
                g.setStroke(Math.max(1, Math.round(sheet.getResources().getDisplayMetrics().density)), 0x33FFFFFF);
            } else if (bg != null) {
                bg.mutate().setAlpha(GlassPolicy.sheetAlpha(FeatureCatalog.num("glass_opacity"), sdk));
            }
            // DialogUtils copies the rounded sheet background onto its scroll view: clear the
            // inner copy, or two translucent layers would stack into an opaque one.
            if (bg != null && sheet instanceof android.view.ViewGroup && ((android.view.ViewGroup) sheet).getChildCount() == 1) {
                Drawable inner = ((android.view.ViewGroup) sheet).getChildAt(0).getBackground();
                if (inner instanceof GradientDrawable) inner.mutate().setAlpha(0);
            }
            Window w = dialog == null ? null : dialog.getWindow();
            if (w != null) {
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                w.setDimAmount(GlassPolicy.dimAmount(sdk));
            }
            Activity host = activityOf(context);
            if (GlassPolicy.canBlur(sdk) && host != null) {
                sheet.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                    @Override public void onViewAttachedToWindow(View v) { change(host, +1); }
                    @Override public void onViewDetachedFromWindow(View v) { change(host, -1); }
                });
                if (sheet.isAttachedToWindow()) change(host, +1);
            }
            FeatureStatusTracker.setHooked("GlassDialogs");
        } catch (Throwable t) {
            ModuleLog.line("(IE|Glass) ⚠️ " + t);
            FeatureStatusTracker.setBroken("GlassDialogs", String.valueOf(t));
        }
    }

    @android.annotation.SuppressLint("NewApi") // guarded: returns below API 31
    private static synchronized void change(Activity host, int delta) {
        Integer n = open.get(host);
        int count = Math.max(0, (n == null ? 0 : n) + delta);
        if (count == 0) open.remove(host); else open.put(host, count);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        try {
            View root = host.getWindow().getDecorView();
            if (count > 0 && enabled()) {
                float px = GlassPolicy.blurPx(FeatureCatalog.num("glass_blur_radius"),
                        host.getResources().getDisplayMetrics().density);
                root.setRenderEffect(RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP));
            } else {
                root.setRenderEffect(null);
            }
        } catch (Throwable t) {
            ModuleLog.line("(IE|Glass) ⚠️ blur: " + t);
        }
    }

    private static Activity activityOf(Context c) {
        Context x = c;
        while (x instanceof android.content.ContextWrapper && !(x instanceof Activity)) {
            Context base = ((android.content.ContextWrapper) x).getBaseContext();
            if (base == null || base == x) break;
            x = base;
        }
        if (x instanceof Activity && !((Activity) x).isFinishing()) return (Activity) x;
        try { return io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager.getCurrentActivity(); } catch (Throwable t) { return null; }
    }
}
