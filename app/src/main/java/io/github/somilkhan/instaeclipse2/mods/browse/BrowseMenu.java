package io.github.somilkhan.instaeclipse2.mods.browse;

import android.content.Context;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;

/** In-Instagram menu screen of the Browse parity batch, opened from the Eclipse main menu. */
public final class BrowseMenu {
    private BrowseMenu() {}

    public static void open(Context context, String accent) {
        DialogUtils.showCatalogSection(context, FeatureCatalog.S_DISCOVER, accent,
                DialogUtils.actionRow(context, R.drawable.ic_ui_story_ring, I18n.t(context, R.string.browse_menu_story_organizer), accent,
                        () -> DialogUtils.showCatalogSection(context, FeatureCatalog.S_STORY_ORGANIZER, accent)),
                DialogUtils.actionRow(context, R.drawable.ic_ui_camera, I18n.t(context, R.string.browse_menu_instants), accent,
                        () -> DialogUtils.showCatalogSection(context, FeatureCatalog.S_INSTANTS, accent)));
    }
}
