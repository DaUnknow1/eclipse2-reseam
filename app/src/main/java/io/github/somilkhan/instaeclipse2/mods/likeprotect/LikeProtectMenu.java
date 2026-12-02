package io.github.somilkhan.instaeclipse2.mods.likeprotect;

import android.content.Context;

import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

/** In-Instagram menu screen of the LikeProtect parity batch, opened from the Eclipse main menu. */
public final class LikeProtectMenu {
    private LikeProtectMenu() {}

    public static void open(Context context, String accent) {
        DialogUtils.showCatalogSection(context, FeatureCatalog.S_LIKE_PROTECT, accent);
    }
}
