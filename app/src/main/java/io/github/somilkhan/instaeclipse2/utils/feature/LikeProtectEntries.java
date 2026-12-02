package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Catalog entries of the LikeProtect parity batch. The master switch stays the existing "likeUndo"
 * flag (Likes &amp; comments menu), so there is no duplicate toggle; these rows tune it. Everything is
 * local (a like is only delayed or never sent), so nothing here is account-risky.
 */
final class LikeProtectEntries {
    private LikeProtectEntries() {}

    static Entry[] build() {
        return flatten(
                hook("LikeUndo",
                number("like_protection_delay", null, S_LIKE_PROTECT, R.string.likeprotect_delay, R.string.likeprotect_delay_s, R.drawable.ic_ui_timer, 4, 2, 10, 1),
                subOn("like_protection_notice", null, S_LIKE_PROTECT, R.string.likeprotect_notice, R.string.likeprotect_notice_s, R.drawable.ic_ui_sparkle),
                subOn("like_protection_feed", null, S_LIKE_PROTECT, R.string.likeprotect_feed, R.string.likeprotect_feed_s, R.drawable.ic_ui_home),
                subOn("like_protection_reels", null, S_LIKE_PROTECT, R.string.likeprotect_reels, R.string.likeprotect_reels_s, R.drawable.ic_ui_movie),
                subOn("like_protection_posts", null, S_LIKE_PROTECT, R.string.likeprotect_posts, R.string.likeprotect_posts_s, R.drawable.ic_ui_gallery),
                subOn("like_protection_other", null, S_LIKE_PROTECT, R.string.likeprotect_other, R.string.likeprotect_other_s, R.drawable.ic_ui_heart)),
                hook("LikeProtectComments",
                sub("like_protection_comments", null, S_LIKE_PROTECT, R.string.likeprotect_comments, R.string.likeprotect_comments_s, R.drawable.ic_ui_chat)));
    }
}
