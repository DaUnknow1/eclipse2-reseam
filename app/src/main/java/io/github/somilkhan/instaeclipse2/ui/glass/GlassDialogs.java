package io.github.somilkhan.instaeclipse2.ui.glass;

import android.content.Context;

import com.example.liquidglass.LiquidGlassDialogBuilder;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Companion-app dialog factory: QWEA0 Liquid Glass when the library is usable on this device
 * (see {@link LiquidSupport}), plain Material otherwise. Use instead of constructing builders
 * directly so every popup gets the same glass treatment. In-Instagram dialogs deliberately do
 * not use this — they keep the functional in-house sheet for stability inside the host app.
 */
public final class GlassDialogs {
    private GlassDialogs() { }

    public static MaterialAlertDialogBuilder builder(Context context) {
        if (!LiquidSupport.available(context)) {
            return new MaterialAlertDialogBuilder(context);
        }
        LiquidGlassDialogBuilder builder = new LiquidGlassDialogBuilder(context);
        builder.configureGlass(glass -> {
            glass.setEnableBackdropBlur(true);
            glass.setHighQualityBlur(true);
            glass.setBlurAmount(42f);
            glass.setCornerRadius(24f * context.getResources().getDisplayMetrics().density);
            glass.setEnableChromaticAberration(true);
            glass.setEnableEdgeHighlight(true);
            glass.setEnableShadow(true);
        });
        return builder;
    }
}
