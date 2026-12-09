package io.github.somilkhan.instaeclipse2.screenshots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.ContextThemeWrapper;

import androidx.core.content.ContextCompat;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.ui.glass.Appearance;

/**
 * Appearance studio plumbing: defaults reproduce the original look, palette
 * overlays remap every ie* token through the theme, and Material 3 flips the
 * glass-effects flag the glass components branch on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppearanceThemeTest {

    private Context base;

    @Before
    public void setUp() {
        base = RuntimeEnvironment.getApplication();
        base.getSharedPreferences("ie_appearance", Context.MODE_PRIVATE).edit().clear().commit();
    }

    private Context themed(Appearance.Palette palette, Appearance.Style style, boolean amoled) {
        Appearance.setPalette(base, palette);
        Appearance.setStyle(base, style);
        Appearance.setAmoled(base, amoled);
        ContextThemeWrapper ctx = new ContextThemeWrapper(base, R.style.Theme_InstaEclipse);
        if (palette != Appearance.Palette.ECLIPSE) {
            ctx.getTheme().applyStyle(palette.overlay, true);
        }
        if (style == Appearance.Style.MATERIAL3) {
            ctx.getTheme().applyStyle(R.style.ThemeOverlay_IE_Style_Material3, true);
        }
        if (amoled) {
            ctx.getTheme().applyStyle(R.style.ThemeOverlay_IE_Amoled, true);
        }
        return ctx;
    }

    @Test
    public void defaultsMatchOriginalLook() {
        assertEquals(Appearance.Palette.ECLIPSE, Appearance.palette(base));
        assertEquals(Appearance.Style.GLASS, Appearance.style(base));
        assertTrue(Appearance.glassOutlines(base));
        assertFalse(Appearance.amoled(base));
        assertEquals(100, Appearance.animationSpeed(base));
        assertEquals(100, Appearance.interfaceSize(base));
        Context ctx = themed(Appearance.Palette.ECLIPSE, Appearance.Style.GLASS, false);
        assertEquals(ContextCompat.getColor(base, R.color.ie_primary),
                Appearance.color(ctx, R.attr.iePrimary));
        assertTrue(Appearance.glassEffects(ctx));
        assertFalse(Appearance.isMaterial3(ctx));
    }

    @Test
    public void paletteRemapsTokens() {
        Context ctx = themed(Appearance.Palette.FOREST, Appearance.Style.GLASS, false);
        assertEquals(ContextCompat.getColor(base, R.color.ie_forest_primary),
                Appearance.color(ctx, R.attr.iePrimary));
        assertEquals(ContextCompat.getColor(base, R.color.ie_forest_background),
                Appearance.color(ctx, R.attr.ieBackground));
        assertEquals(ContextCompat.getColor(base, R.color.ie_forest_on_surface),
                Appearance.color(ctx, R.attr.ieOnSurface));
        assertEquals(ContextCompat.getColor(base, R.color.ie_forest_glass_fill),
                Appearance.color(ctx, R.attr.ieGlassFill));
        // Status colors are palette-independent by design.
        assertEquals(ContextCompat.getColor(base, R.color.ie_ok),
                Appearance.color(ctx, R.attr.ieOk));
    }

    @Test
    public void everyPaletteApplies() {
        for (Appearance.Palette palette : Appearance.Palette.values()) {
            if (palette == Appearance.Palette.WALLPAPER) continue; // generated, tested below
            Context ctx = themed(palette, Appearance.Style.GLASS, false);
            assertEquals("primary for " + palette,
                    ContextCompat.getColor(base, palette.swatch),
                    Appearance.color(ctx, R.attr.iePrimary));
        }
    }

    @Test
    public void wallpaperPaletteGeneratesDarkScheme() {
        // Dynamic color is a separate switch now, not a palette swatch.
        Appearance.setDynamicColor(base, true);
        Context ctx = themed(Appearance.Palette.ECLIPSE, Appearance.Style.MATERIAL3, false);
        assertTrue(Appearance.dynamicColor(base));
        int primary = Appearance.color(ctx, R.attr.iePrimary);
        int background = Appearance.color(ctx, R.attr.ieBackground);
        int eclipse = ContextCompat.getColor(base, R.color.ie_primary);
        assertTrue(primary != eclipse);
        // Dark scheme: background stays near-black, primary readable on it.
        double lum = (0.299 * android.graphics.Color.red(background)
                + 0.587 * android.graphics.Color.green(background)
                + 0.114 * android.graphics.Color.blue(background)) / 255.0;
        assertTrue("background lum " + lum, lum < 0.25);
        assertTrue(Appearance.wallpaperSeed(base) != 0);
    }

    @Test
    public void material3DisablesGlassEffects() {
        Context ctx = themed(Appearance.Palette.OCEAN, Appearance.Style.MATERIAL3, false);
        assertTrue(Appearance.isMaterial3(ctx));
        assertFalse(Appearance.glassEffects(ctx));
        assertFalse(Appearance.glassOutlinesVisible(ctx));
        // Palette still applies under Material 3.
        assertEquals(ContextCompat.getColor(base, R.color.ie_ocean_primary),
                Appearance.color(ctx, R.attr.iePrimary));
    }

    @Test
    public void amoledForcesPureBlackBase() {
        Context ctx = themed(Appearance.Palette.AMBER, Appearance.Style.GLASS, true);
        assertEquals(0xFF000000, Appearance.color(ctx, R.attr.ieBackground));
        assertEquals(0xFF000000, Appearance.color(ctx, R.attr.ieSurface));
        // Accent untouched.
        assertEquals(ContextCompat.getColor(base, R.color.ie_amber_primary),
                Appearance.color(ctx, R.attr.iePrimary));
    }

    @Test
    public void material3SwitchUsesStockDrawables() {
        Context glass = themed(Appearance.Palette.ECLIPSE, Appearance.Style.GLASS, false);
        io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch glassSwitch =
                new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch(glass);
        assertEquals(null, glassSwitch.getThumbDrawable());

        Context material = themed(Appearance.Palette.ECLIPSE, Appearance.Style.MATERIAL3, false);
        io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch materialSwitch =
                new io.github.somilkhan.instaeclipse2.ui.glass.IosSwitch(material);
        assertTrue(materialSwitch.getThumbDrawable() != null);
        assertTrue(materialSwitch.getTrackDrawable() != null);
    }

    @Test
    public void material3StyleShowsStockNavBar() {
        Appearance.setStyle(base, Appearance.Style.MATERIAL3);
        org.robolectric.android.controller.ActivityController<io.github.somilkhan.instaeclipse2.MainActivity> controller =
                org.robolectric.Robolectric.buildActivity(io.github.somilkhan.instaeclipse2.MainActivity.class);
        io.github.somilkhan.instaeclipse2.MainActivity activity = controller.create().get();
        android.view.View pill = activity.findViewById(R.id.bottom_navigation);
        android.view.View bar = activity.findViewById(R.id.material_navigation);
        assertEquals(android.view.View.GONE, pill.getVisibility());
        assertEquals(android.view.View.VISIBLE, bar.getVisibility());
        activity.selectTab(R.id.nav_help);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(R.id.nav_help, bar.getId() == R.id.material_navigation
                ? ((com.google.android.material.bottomnavigation.BottomNavigationView) bar)
                        .getSelectedItemId() : -1);
        controller.pause().stop().destroy();
    }

    @Test
    public void appearancePageUsesMaterialRadioButtonsInMaterial3() {
        Appearance.setStyle(base, Appearance.Style.MATERIAL3);
        org.robolectric.android.controller.ActivityController<io.github.somilkhan.instaeclipse2.ui.glass.AppearanceActivity> controller =
                org.robolectric.Robolectric.buildActivity(
                        io.github.somilkhan.instaeclipse2.ui.glass.AppearanceActivity.class);
        io.github.somilkhan.instaeclipse2.ui.glass.AppearanceActivity activity =
                controller.create().start().resume().get();
        java.util.List<com.google.android.material.radiobutton.MaterialRadioButton> radios =
                new java.util.ArrayList<>();
        collectRadios(activity.findViewById(android.R.id.content), radios);
        // Style radios (Glass off, Material 3 on) + features-view radios (List on, Grid off).
        assertEquals(4, radios.size());
        assertFalse(radios.get(0).isChecked());
        assertTrue(radios.get(1).isChecked());
        assertTrue(radios.get(2).isChecked());
        assertFalse(radios.get(3).isChecked());
        controller.pause().stop().destroy();
    }

    private static void collectRadios(android.view.View v,
            java.util.List<com.google.android.material.radiobutton.MaterialRadioButton> out) {
        if (v instanceof com.google.android.material.radiobutton.MaterialRadioButton) {
            out.add((com.google.android.material.radiobutton.MaterialRadioButton) v);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) v;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectRadios(group.getChildAt(i), out);
            }
        }
    }

    @Test
    public void invalidStoredValuesFallBackToDefaults() {
        base.getSharedPreferences("ie_appearance", Context.MODE_PRIVATE).edit()
                .putString("palette", "NOPE").putString("style", "NOPE2")
                .putInt("anim_speed", 9999).putInt("interface_size", 1).commit();
        assertEquals(Appearance.Palette.ECLIPSE, Appearance.palette(base));
        assertEquals(Appearance.Style.GLASS, Appearance.style(base));
        assertEquals(150, Appearance.animationSpeed(base));
        assertEquals(85, Appearance.interfaceSize(base));
    }
}
