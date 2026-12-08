package io.github.somilkhan.instaeclipse2.mods.security;

/**
 * Pure numbers of the Glass material for Eclipse dialogs (unit-tested in GlassPolicyTest): how
 * see-through a sheet is, how strongly the screen behind it is blurred, and the fallback tint on
 * Android versions without RenderEffect (API &lt; 31).
 */
public final class GlassPolicy {
    private GlassPolicy() {}

    public static final int OPACITY_MIN = 40, OPACITY_MAX = 95, OPACITY_DEFAULT = 72;
    public static final int BLUR_MIN = 4, BLUR_MAX = 40, BLUR_DEFAULT = 18;
    /** Without a blur the text behind would show through: keep the sheet at least this opaque. */
    public static final int FALLBACK_MIN_OPACITY = 90;
    public static final int RENDER_EFFECT_SDK = 31;

    public static boolean canBlur(int sdk) { return sdk >= RENDER_EFFECT_SDK; }

    /** Sheet alpha 0..255 for the user's opacity percent; raised to the fallback floor without blur. */
    public static int sheetAlpha(int opacityPct, int sdk) {
        int pct = clamp(opacityPct, OPACITY_MIN, OPACITY_MAX);
        if (!canBlur(sdk)) pct = Math.max(pct, FALLBACK_MIN_OPACITY);
        return Math.round(pct * 255f / 100f);
    }

    /** Blur radius in px for {@code radiusDp} at {@code density}. */
    public static float blurPx(int radiusDp, float density) {
        return clamp(radiusDp, BLUR_MIN, BLUR_MAX) * Math.max(0.5f, density);
    }

    /** Dim behind the sheet: lighter when the background is blurred, darker as the tint fallback. */
    public static float dimAmount(int sdk) { return canBlur(sdk) ? 0.15f : 0.55f; }

    /** {@code color} with its alpha replaced by {@code alpha}. */
    public static int withAlpha(int color, int alpha) {
        return (clamp(alpha, 0, 255) << 24) | (color & 0x00FFFFFF);
    }

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
