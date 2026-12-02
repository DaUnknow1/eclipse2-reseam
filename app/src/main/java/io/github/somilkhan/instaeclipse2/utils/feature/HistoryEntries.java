package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Catalog entries of the History parity batch (mods/history). Nothing here sends requests to
 * Instagram (the recorder only reads what is already on screen; previews are fetched from the
 * image CDN like any thumbnail), so no entry is risky.
 */
final class HistoryEntries {
    private HistoryEntries() {}

    static Entry[] build() {
        return flatten(
                hook("HistoryRecorder",
                bool("history_enabled", S_HISTORY, R.string.cat_history_enabled, R.string.cat_history_enabled_s, R.drawable.ic_ui_timer),
                subOn("history_posts", "history_enabled", S_HISTORY, R.string.cat_history_posts, R.string.cat_history_posts_s, R.drawable.ic_ui_gallery),
                subOn("history_reels", "history_enabled", S_HISTORY, R.string.cat_history_reels, R.string.cat_history_reels_s, R.drawable.ic_ui_movie),
                subOn("history_stories", "history_enabled", S_HISTORY, R.string.cat_history_stories, R.string.cat_history_stories_s, R.drawable.ic_ui_story_ring),
                subOn("history_highlights", "history_enabled", S_HISTORY, R.string.cat_history_highlights, R.string.cat_history_highlights_s, R.drawable.ic_ui_star),
                subOn("history_profiles", "history_enabled", S_HISTORY, R.string.cat_history_profiles, R.string.cat_history_profiles_s, R.drawable.ic_ui_at),
                number("history_min_seconds", "history_enabled", S_HISTORY, R.string.cat_history_min_seconds, R.string.cat_history_min_seconds_s, R.drawable.ic_ui_timer, 0, 0, 60, 1),
                subOn("history_previews", "history_enabled", S_HISTORY, R.string.cat_history_previews, R.string.cat_history_previews_s, R.drawable.ic_ui_gallery),
                number("history_preview_space", "history_previews", S_HISTORY, R.string.cat_history_preview_space, R.string.cat_history_preview_space_s, R.drawable.ic_ui_folder, 200, 0, 2000, 10),
                number("history_keep_limit", "history_enabled", S_HISTORY, R.string.cat_history_keep_limit, R.string.cat_history_keep_limit_s, R.drawable.ic_ui_logs, 10000, 0, 100000, 500),
                choice("history_retention", S_HISTORY, R.string.cat_history_retention, R.string.cat_history_retention_s, R.drawable.ic_ui_delete, 0,
                        R.string.history_keep_forever, R.string.history_days_1, R.string.history_days_7, R.string.history_days_30, R.string.history_days_90, R.string.history_days_365),
                subOn("history_expire_stories", "history_enabled", S_HISTORY, R.string.cat_history_expire_stories, R.string.cat_history_expire_stories_s, R.drawable.ic_ui_story_ring),
                number("history_storage_keep_limit", "history_previews", S_HISTORY, R.string.cat_history_storage_keep_limit, R.string.cat_history_storage_keep_limit_s, R.drawable.ic_ui_gallery, 0, 0, 100000, 500),
                choice("history_storage_retention", S_HISTORY, R.string.cat_history_storage_retention, R.string.cat_history_storage_retention_s, R.drawable.ic_ui_trash, 0,
                        R.string.history_keep_forever, R.string.history_days_1, R.string.history_days_7, R.string.history_days_30, R.string.history_days_90, R.string.history_days_365)),
                hook("HistoryProfileShortcut",
                bool("history_profile_shortcut", S_HISTORY, R.string.cat_history_profile_shortcut, R.string.cat_history_profile_shortcut_s, R.drawable.ic_ui_home)),
                hook("HistoryLock",
                bool("security_history", S_HISTORY, R.string.cat_security_history, R.string.cat_security_history_s, R.drawable.ic_ui_lock),
                sub("biometric_history", "security_history", S_HISTORY, R.string.cat_biometric_history, R.string.cat_biometric_history_s, R.drawable.ic_ui_shield)));
    }
}
