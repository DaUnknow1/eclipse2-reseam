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
                number("glass_blur_radius", "myinsta_glass", S_PERSONAL, R.string.cat_glass_blur_radius, R.string.cat_glass_blur_radius_s, R.drawable.ic_ui_tune, 18, 4, 40, 1)),
                // ---- Messages: composer buttons ----
                hook("HideComposerButtons",
                bool("hide_composer_camera", S_MESSAGES, R.string.cat_hide_composer_camera, R.string.cat_hide_composer_camera_s, R.drawable.ic_ui_camera),
                bool("hide_composer_gallery", S_MESSAGES, R.string.cat_hide_composer_gallery, R.string.cat_hide_composer_gallery_s, R.drawable.ic_ui_gallery),
                bool("hide_composer_voice", S_MESSAGES, R.string.cat_hide_composer_voice, R.string.cat_hide_composer_voice_s, R.drawable.ic_ui_live),
                bool("hide_composer_sticker", S_MESSAGES, R.string.cat_hide_composer_sticker, R.string.cat_hide_composer_sticker_s, R.drawable.ic_ui_sparkle)),
                hook("FullscreenBars",
                bool("fullscreen_home", S_FEED, R.string.cat_fullscreen_home, R.string.cat_fullscreen_home_s, R.drawable.ic_ui_home),
                bool("fullscreen_reels", S_REELS, R.string.cat_fullscreen_reels, R.string.cat_fullscreen_reels_s, R.drawable.ic_ui_movie)),
                hook("SkipRecentSearches", bool("privacy_recent_searches", S_PRIVACY, R.string.cat_privacy_recent_searches, R.string.cat_privacy_recent_searches_s, R.drawable.ic_ui_search)),
                hook("SplitMediaByType", bool("split_media_by_type", S_DOWNLOADS, R.string.cat_split_media_by_type, R.string.cat_split_media_by_type_s, R.drawable.ic_ui_folder)),
                hook("ActiveTime",
                bool("exact_active_time", S_MESSAGES, R.string.cat_exact_active_time, R.string.cat_exact_active_time_s, R.drawable.ic_ui_timer),
                bool("accurate_active_status", S_MESSAGES, R.string.cat_accurate_active_status, R.string.cat_accurate_active_status_s, R.drawable.ic_ui_eye)),
                hook("HideNoteReshare", bool("hide_note_reshare", S_MESSAGES, R.string.cat_hide_note_reshare, R.string.cat_hide_note_reshare_s, R.drawable.ic_ui_share)),

                // ---- Profiles: tabs ----
                hook("HideProfileTabs",
                bool("hide_profile_reels_tab", S_PROFILES, R.string.cat_hide_profile_reels_tab, R.string.cat_hide_profile_reels_tab_s, R.drawable.ic_ui_movie),
                bool("hide_profile_reposts_tab", S_PROFILES, R.string.cat_hide_profile_reposts_tab, R.string.cat_hide_profile_reposts_tab_s, R.drawable.ic_ui_restart),
                bool("hide_profile_tagged_tab", S_PROFILES, R.string.cat_hide_profile_tagged_tab, R.string.cat_hide_profile_tagged_tab_s, R.drawable.ic_ui_at)),
                hook("HideProfileNoteBubble", bool("hide_profile_note_bubble", S_PROFILES, R.string.cat_hide_profile_note_bubble, R.string.cat_hide_profile_note_bubble_s, R.drawable.ic_ui_chat)),

                // ---- Declutter (InstaEclipse 0.8.3) ----
                hook("HideFeedClutter",
                bool("hide_feed_follow_button", S_FEED, R.string.cat_hide_feed_follow_button, R.string.cat_hide_feed_follow_button_s, R.drawable.ic_ui_plus),
                bool("hide_feed_like_button", S_FEED, R.string.cat_hide_feed_like_button, R.string.cat_hide_feed_like_button_s, R.drawable.ic_ui_heart),
                bool("hide_feed_activity_bubbles", S_FEED, R.string.cat_hide_feed_activity_bubbles, R.string.cat_hide_feed_activity_bubbles_s, R.drawable.ic_ui_chat),
                bool("hide_feed_audio_icon", S_FEED, R.string.cat_hide_feed_audio_icon, R.string.cat_hide_feed_audio_icon_s, R.drawable.ic_ui_live),
                bool("hide_feed_made_with_edits", S_FEED, R.string.cat_hide_feed_made_with_edits, R.string.cat_hide_feed_made_with_edits_s, R.drawable.ic_ui_edit),
                bool("hide_feed_captions", S_FEED, R.string.cat_hide_feed_captions, R.string.cat_hide_feed_captions_s, R.drawable.ic_ui_text_aa)),
                hook("HideProfileClutter",
                bool("hide_profile_song", S_PROFILES, R.string.cat_hide_profile_song, R.string.cat_hide_profile_song_s, R.drawable.ic_ui_live),
                bool("hide_profile_bio_links", S_PROFILES, R.string.cat_hide_profile_bio_links, R.string.cat_hide_profile_bio_links_s, R.drawable.ic_ui_link),
                bool("hide_profile_interests", S_PROFILES, R.string.cat_hide_profile_interests, R.string.cat_hide_profile_interests_s, R.drawable.ic_ui_star),
                bool("hide_profile_banners", S_PROFILES, R.string.cat_hide_profile_banners, R.string.cat_hide_profile_banners_s, R.drawable.ic_ui_info)),

                // ---- Gestures ----
                hook("DisablePullToRefresh", bool("disable_pull_to_refresh", S_GESTURES, R.string.cat_disable_pull_to_refresh, R.string.cat_disable_pull_to_refresh_s, R.drawable.ic_ui_refresh)),
                hook("DisableSwipeNavigation", bool("disable_swipe_to_navigate", S_GESTURES, R.string.cat_disable_swipe_to_navigate, R.string.cat_disable_swipe_to_navigate_s, R.drawable.ic_ui_arrow_back)),
                hook("KeepHomeOnRetap", bool("disable_home_retap_refresh", S_GESTURES, R.string.cat_disable_home_retap_refresh, R.string.cat_disable_home_retap_refresh_s, R.drawable.ic_ui_home)),
                hook("BackLeavesHome", bool("back_leaves_home", S_GESTURES, R.string.cat_back_leaves_home, R.string.cat_back_leaves_home_s, R.drawable.ic_ui_external)),
                hook("DisablePinchZoom", bool("disable_pinch_zoom", S_GESTURES, R.string.cat_disable_pinch_zoom, R.string.cat_disable_pinch_zoom_s, R.drawable.ic_ui_search)),
                hook("DisableLongPressPreview", bool("disable_long_press_preview", S_GESTURES, R.string.cat_disable_long_press_preview, R.string.cat_disable_long_press_preview_s, R.drawable.ic_ui_eye_off)),
                hook("ConfirmRefresh", bool("confirm_refresh", S_GESTURES, R.string.cat_confirm_refresh, R.string.cat_confirm_refresh_s, R.drawable.ic_ui_refresh)),
                hook("DisableStorySwipeReply", bool("disable_story_swipe_reply", S_GESTURES, R.string.cat_disable_story_swipe_reply, R.string.cat_disable_story_swipe_reply_s, R.drawable.ic_ui_story_ring)),
                hook("DisableHdrBoost", bool("disable_hdr_boost", S_REELS, R.string.cat_disable_hdr_boost, R.string.cat_disable_hdr_boost_s, R.drawable.ic_ui_sun)),
                hook("CommentsWithoutKeyboard", bool("comments_without_keyboard", S_LIKES, R.string.cat_comments_without_keyboard, R.string.cat_comments_without_keyboard_s, R.drawable.ic_ui_chat)),
                hook("HideInterestPrompt", bool("hide_interest_prompt", S_FEED, R.string.cat_hide_interest_prompt, R.string.cat_hide_interest_prompt_s, R.drawable.ic_ui_eye_off)));
    }
}
