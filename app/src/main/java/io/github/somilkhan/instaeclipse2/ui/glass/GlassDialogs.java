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
        LiquidGlassDialogBuilder builder = new LiquidGlassDialogBuilder(context, 0, 24f, 0.85f, true, true);
        builder.setOverLightTextColor(0xFF141416);
        builder.setOverDarkTextColor(0xFFFFFFFF);
        builder.configureGlass(glass -> {
            // Tuned to match the nav pill's glass (refraction + chromatic rim):
            // strong lens displacement, dispersion fringe, glowing edge, saturated backdrop.
            glass.setEnableBackdropBlur(true);
            glass.setHighQualityBlur(true);
            glass.setEnableChromaticAberration(true);
            glass.setEnableChromaticDispersion(true);
            glass.setEnableEdgeHighlight(true);
            glass.setEdgeHighlightOpacity(0.55f);
            glass.setEdgeHighlightBorderWidth(2f);
            glass.setDisplacementScale(1.35f);
            glass.setDispersionGain(1.5f);
            glass.setDispersionThickness(16f);
            glass.setSaturation(1.4f);
            glass.setRefractionHeight(28f * context.getResources().getDisplayMetrics().density);
            glass.setEnableShadow(true);
        });
        return builder;
    }
}
