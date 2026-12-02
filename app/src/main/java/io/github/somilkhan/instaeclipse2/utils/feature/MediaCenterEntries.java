package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/** Catalog entries of the MediaCenter parity batch. Wrap account-risky entries in {@code risky(...)}. */
final class MediaCenterEntries {
    private MediaCenterEntries() {}

    static Entry[] build() {
        return flatten(
                // Media Center: downloads index + full-screen browser (mods/mediacenter/MediaCenterScreen).
                hook("MediaCenter",
                        bool("media_center_enabled", S_MEDIA_CENTER, R.string.cat_media_center, R.string.cat_media_center_sum, R.drawable.ic_ui_gallery),
                        sub("media_center_by_account", "media_center_enabled", S_MEDIA_CENTER, R.string.cat_media_center_by_account, R.string.cat_media_center_by_account_sum, R.drawable.ic_ui_at)),
                // Collections: file each new download into a named collection (mods/mediacenter/MediaCollections).
                hook("DownloadCollections",
                        sub("download_collections", "media_center_enabled", S_MEDIA_CENTER, R.string.cat_download_collections, R.string.cat_download_collections_sum, R.drawable.ic_ui_folder),
                        choice("download_collection_mode", S_MEDIA_CENTER, R.string.cat_download_collection_mode, R.string.cat_download_collection_mode_sum, R.drawable.ic_ui_tune, 0,
                                R.string.cat_download_collection_mode_ask, R.string.cat_download_collection_mode_default, R.string.cat_download_collection_mode_last)),
                // One-tap download buttons (mods/mediacenter/MediaButtons).
                hook("FeedDownloadButton",
                        bool("download_feed_button", S_DOWNLOADS, R.string.cat_download_feed_button, R.string.cat_download_feed_button_sum, R.drawable.ic_ui_download)),
                hook("ReelsDownloadButton",
                        bool("download_reels_button", S_DOWNLOADS, R.string.cat_download_reels_button, R.string.cat_download_reels_button_sum, R.drawable.ic_ui_movie)),
                hook("StoryDownloadButton",
                        bool("download_story_button", S_DOWNLOADS, R.string.cat_download_story_button, R.string.cat_download_story_button_sum, R.drawable.ic_ui_story_ring)),
                // Keep post date: EXIF / MP4 / file times set to the post's date (mods/mediacenter/PostDate).
                hook("KeepPostDate",
                        bool("download_keep_post_date", S_DOWNLOADS, R.string.cat_download_keep_post_date, R.string.cat_download_keep_post_date_sum, R.drawable.ic_ui_timer)));
    }
}
