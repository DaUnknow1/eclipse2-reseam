package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Every catalog feature, one line each, grouped by menu section. Entries added in
 * {@link FeatureCatalog#CURRENT_RELEASE} show a "New" badge in the menu.
 *
 * <p>Keys are stable pref keys: never rename one without adding a {@link FeatureCatalog#LEGACY} alias.
 */
final class CatalogEntries {
    private CatalogEntries() {}

    static Entry[] build() {
        return flatten(
                // ---- Theme: Glass dialogs (Eclipse's own sheets) ----
                hook("GlassDialogs",
                bool("myinsta_glass", S_PERSONAL, R.string.cat_myinsta_glass, R.string.cat_myinsta_glass_s, R.drawable.ic_ui_sparkle),
                number("glass_opacity", "myinsta_glass", S_PERSONAL, R.string.cat_glass_opacity, R.string.cat_glass_opacity_s, R.drawable.ic_ui_tune, 72, 40, 95, 1),
                number("glass_blur_radius", "myinsta_glass", S_PERSONAL, R.string.cat_glass_blur_radius, R.string.cat_glass_blur_radius_s, R.drawable.ic_ui_tune, 18, 4, 40, 1)));
    }
}
