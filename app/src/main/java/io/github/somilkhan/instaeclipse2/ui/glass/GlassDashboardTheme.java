package io.github.somilkhan.instaeclipse2.ui.glass;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.drawable.GradientDrawable;
import android.view.ContextThemeWrapper;

import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.core.graphics.ColorUtils;

import io.github.somilkhan.instaeclipse2.R;

/**
 * v6 Glass dashboard palette mapping (friend design).
 *
 * <p>The dashboard background gradient and accent colours come from the
 * palette the user selected in Appearance colour settings — the picture's
 * purple-to-orange is one palette's rendering, not fixed colours. Nothing
 * here is hardcoded: every colour below is resolved from the active
 * palette's variant for the selected night mode (dark overlay in night,
 * light overlay in day), so the dashboard follows the same theme mode and
 * palette as the rest of the app.</p>
 *
 * <p>Palette-attribute mapping:</p>
 * <ul>
 *   <li>Gradient top (0%) — {@code ieBackground}</li>
 *   <li>Gradient middle (50%) — {@code iePrimaryContainer}</li>
 *   <li>Gradient bottom (100%, the warm end) — {@code iePrimary} (the
 *   palette's accent; there is no separate warm/tertiary role in any
 *   palette, so the primary doubles as the warm end)</li>
 *   <li>Progress-bar fill and privacy-ring arc — {@code iePrimary}</li>
 *   <li>Updates card background — {@code iePrimary}, text {@code ieOnPrimary}</li>
 *   <li>Dark cards and dock — {@code ieSurfaceContainer}; raised pills and
 *   the selected dock tab — {@code ieSurfaceHighest}</li>
 *   <li>Light Instagram card — {@code ieOnSurface}, dark text {@code ieSurface}</li>
 * </ul>
 *
 * <p>Resolution deliberately bypasses {@link Appearance#color} (which applies
 * the dynamic-wallpaper path) and resolves from a configuration-matched
 * {@link ContextThemeWrapper} built from the base theme plus the palette
 * overlay for the selected night mode, so the dashboard always matches the
 * app's current light/dark selection. Known exception: with dynamic color
 * on, the dashboard still uses the static selected palette while the rest
 * of the app follows the wallpaper scheme (API 31+ system scheme is applied
 * to the activity theme only, not to this wrapper).</p>
 */
public final class GlassDashboardTheme {

    private GlassDashboardTheme() {}

    /**
     * The active palette's variant for the selected night mode as a theme
     * context: the base theme under a configuration matching
     * {@link Appearance#isNight}, plus the palette's dark or light overlay
     * (ECLIPSE dark is the base theme itself, overlay 0). Inflate the v6
     * layout with this context (via {@code LayoutInflater.cloneInContext})
     * so every {@code ?attr/ie*} reference in it resolves to the same
     * variant the rest of the app is using.
     */
    public static Context paletteContext(Context context) {
        Appearance.Palette palette = Appearance.palette(context);
        boolean night = Appearance.isNight(context);
        Configuration config = new Configuration(
                context.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (night ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        Context themedCtx = context.createConfigurationContext(config);
        ContextThemeWrapper themed = new ContextThemeWrapper(
                themedCtx, R.style.Theme_InstaEclipse);
        int overlay = night ? palette.overlay : palette.lightOverlay;
        if (overlay != 0) {
            themed.getTheme().applyStyle(overlay, true);
        }
        return themed;
    }

    /** Resolves one {@code ie*} attribute against the active palette variant. */
    @ColorInt
    public static int color(Context context, @AttrRes int attr) {
        return resolve(paletteContext(context), attr);
    }

    /** Resolves one {@code ie*} attribute against an already-themed context. */
    @ColorInt
    public static int colorOnPalette(Context themedContext, @AttrRes int attr) {
        return resolve(themedContext, attr);
    }

    @ColorInt
    private static int resolve(Context themedContext, @AttrRes int attr) {
        TypedArray a = themedContext.obtainStyledAttributes(new int[]{attr});
        try {
            return a.getColor(0, 0xFF000000);
        } finally {
            a.recycle();
        }
    }

    /**
     * Vertical background gradient for the dashboard: {@code ieBackground}
     * at the top, {@code iePrimaryContainer} in the middle, {@code iePrimary}
     * (warm end) at the bottom. Set on the Home scroller so it runs behind
     * the dock area too.
     */
    public static GradientDrawable backgroundGradient(Context context) {
        Context themed = paletteContext(context);
        int top = resolve(themed, R.attr.ieBackground);
        int mid = resolve(themed, R.attr.iePrimaryContainer);
        int bottom = resolve(themed, R.attr.iePrimary);
        if (!Appearance.isNight(context)) {
            // In light mode the full-strength primary wash reads as a green leak
            // behind the white cards: keep the gradient, but pull it toward the
            // background so it stays a tint instead of a colour block.
            mid = ColorUtils.blendARGB(top, mid, 0.45f);
            bottom = ColorUtils.blendARGB(top, bottom, 0.22f);
        }
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, mid, bottom});
    }

    /**
     * Light-grey track for the progress bar on the white Instagram card:
     * {@code ieSurface} at ~12% alpha.
     */
    @ColorInt
    public static int trackOnLight(Context context) {
        return ColorUtils.setAlphaComponent(
                color(context, R.attr.ieSurface), 31);
    }

    /**
     * Grey track for the privacy ring on dark cards: {@code ieOnSurface}
     * at ~16% alpha.
     */
    @ColorInt
    public static int trackOnDark(Context context) {
        return ColorUtils.setAlphaComponent(
                color(context, R.attr.ieOnSurface), 41);
    }
}
