package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.Context;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;

/** In-Instagram menu screen of the MediaCenter parity batch, opened from the Eclipse main menu. */
public final class MediaCenterMenu {
    private MediaCenterMenu() {}

    public static void open(Context context, String accent) {
        DialogUtils.showCatalogSection(context, FeatureCatalog.S_MEDIA_CENTER, accent,
                DialogUtils.actionRow(context, R.drawable.ic_ui_gallery,
                        I18n.t(context, R.string.mediacenter_open_center), accent, () -> MediaCenterScreen.show(context)),
                DialogUtils.actionRow(context, R.drawable.ic_ui_folder,
                        I18n.t(context, R.string.mediacenter_manage_collections), accent,
                        () -> MediaCollections.manage(context, null)));
    }
}
