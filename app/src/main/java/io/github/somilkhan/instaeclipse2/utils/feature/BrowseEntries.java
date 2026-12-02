package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/** Catalog entries of the Browse parity batch. Wrap account-risky entries in {@code risky(...)}. */
final class BrowseEntries {
    private BrowseEntries() {}

    static Entry[] build() {
        final String org = "story_organizer_enabled", tb = "home_toolbar_settings";
        return flatten(
                // ---- Account suggestions (mods/browse: DiscoverRules + ViewFilter, network drop) ----
                hook("HideDiscoverSurfaces",
                bool("hide_discover_inbox", S_DISCOVER, R.string.cat_hide_discover_inbox, R.string.cat_hide_discover_inbox_s, R.drawable.ic_ui_chat),
                bool("hide_discover_news", S_DISCOVER, R.string.cat_hide_discover_news, R.string.cat_hide_discover_news_s, R.drawable.ic_ui_heart),
                bool("hide_discover_reels", S_DISCOVER, R.string.cat_hide_discover_reels, R.string.cat_hide_discover_reels_s, R.drawable.ic_ui_movie),
                bool("hide_discover_search", S_DISCOVER, R.string.cat_hide_discover_search, R.string.cat_hide_discover_search_s, R.drawable.ic_ui_search),
                bool("hide_discover_stories", S_DISCOVER, R.string.cat_hide_discover_stories, R.string.cat_hide_discover_stories_s, R.drawable.ic_ui_story_ring)),

                // ---- Story organizer (mods/browse: StoryOrganizer + TrayOrganizer) ----
                hook("StoryOrganizer",
                bool(org, S_STORY_ORGANIZER, R.string.cat_story_organizer_enabled, R.string.cat_story_organizer_enabled_s, R.drawable.ic_ui_story_ring),
                choiceUnder("story_organizer_order", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_order, R.string.cat_story_organizer_order_s, R.drawable.ic_ui_tune, 0,
                        R.string.browse_order_instagram, R.string.browse_order_newest, R.string.browse_order_oldest, R.string.browse_order_az, R.string.browse_order_most),
                choiceUnder("story_organizer_seen", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_seen, R.string.cat_story_organizer_seen_s, R.drawable.ic_ui_eye, 0,
                        R.string.browse_place_keep, R.string.browse_place_last, R.string.browse_place_hide),
                choiceUnder("story_organizer_muted", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_muted, R.string.cat_story_organizer_muted_s, R.drawable.ic_ui_eye_off, 0,
                        R.string.browse_place_keep, R.string.browse_place_last, R.string.browse_place_hide),
                sub("story_organizer_friends", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_friends, R.string.cat_story_organizer_friends_s, R.drawable.ic_ui_star),
                number("story_organizer_hours", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_hours, R.string.cat_story_organizer_hours_s, R.drawable.ic_ui_timer, 0, 0, 48, 1),
                sub("story_organizer_continuous", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_continuous, R.string.cat_story_organizer_continuous_s, R.drawable.ic_ui_jump_first)),
                hook("StoryOrganizerCount",
                sub("story_organizer_count", org, S_STORY_ORGANIZER, R.string.cat_story_organizer_count, R.string.cat_story_organizer_count_s, R.drawable.ic_ui_info)),
                hook("StoriesSound", bool("stories_sound_autoplay", S_STORY_ORGANIZER, R.string.cat_stories_sound_autoplay, R.string.cat_stories_sound_autoplay_s, R.drawable.ic_ui_live)),

                // ---- Instants (mods/browse: Instants + TouchRouter) ----
                hook("InstantsScreenshots", bool("instants_allow_screenshots", S_INSTANTS, R.string.cat_instants_allow_screenshots, R.string.cat_instants_allow_screenshots_s, R.drawable.ic_ui_camera)),
                hook("InstantsPreview", bool("instants_capture_preview", S_INSTANTS, R.string.cat_instants_capture_preview, R.string.cat_instants_capture_preview_s, R.drawable.ic_ui_eye)),
                hook("InstantsFullscreen", bool("instants_new_ui", S_INSTANTS, R.string.cat_instants_new_ui, R.string.cat_instants_new_ui_s, R.drawable.ic_ui_app_window)),
                hook("InstantsGestures",
                bool("instants_photo_zoom", S_INSTANTS, R.string.cat_instants_photo_zoom, R.string.cat_instants_photo_zoom_s, R.drawable.ic_ui_search),
                bool("instants_swipe_navigation", S_INSTANTS, R.string.cat_instants_swipe_navigation, R.string.cat_instants_swipe_navigation_s, R.drawable.ic_ui_chevron_right)),

                // ---- Reels ----
                hook("ReelsPinchZoom", bool("reels_pinch_zoom", S_REELS, R.string.cat_reels_pinch_zoom, R.string.cat_reels_pinch_zoom_s, R.drawable.ic_ui_search)),
                hook("ScrollBreak",
                bool("scroll_break", S_REELS, R.string.cat_scroll_break, R.string.cat_scroll_break_s, R.drawable.ic_ui_timer),
                number("scroll_break_minutes", "scroll_break", S_REELS, R.string.cat_scroll_break_minutes, R.string.cat_scroll_break_minutes_s, R.drawable.ic_ui_timer, 20, 5, 120, 5)),
                hook("HideSaveReels", bool("hide_save_reels", S_REELS, R.string.cat_hide_save_reels, R.string.cat_hide_save_reels_s, R.drawable.ic_ui_save)),

                // ---- Feed ----
                hook("FeedTapPause", bool("feed_video_tap_pause", S_FEED, R.string.cat_feed_video_tap_pause, R.string.cat_feed_video_tap_pause_s, R.drawable.ic_ui_movie)),
                hook("CommentGifName", bool("comment_gif_name", S_FEED, R.string.cat_comment_gif_name, R.string.cat_comment_gif_name_s, R.drawable.ic_ui_content_copy)),
                hook("HideSavePosts", bool("hide_save_posts", S_FEED, R.string.cat_hide_save_posts, R.string.cat_hide_save_posts_s, R.drawable.ic_ui_save)),
                hook("HomeToolbar",
                bool(tb, S_FEED, R.string.cat_home_toolbar_settings, R.string.cat_home_toolbar_settings_s, R.drawable.ic_ui_home),
                sub("home_toolbar_hide_create", tb, S_FEED, R.string.cat_home_toolbar_hide_create, R.string.cat_home_toolbar_hide_create_s, R.drawable.ic_ui_plus),
                sub("home_toolbar_hide_activity", tb, S_FEED, R.string.cat_home_toolbar_hide_activity, R.string.cat_home_toolbar_hide_activity_s, R.drawable.ic_ui_heart),
                sub("home_toolbar_hide_messages", tb, S_FEED, R.string.cat_home_toolbar_hide_messages, R.string.cat_home_toolbar_hide_messages_s, R.drawable.ic_ui_chat),
                sub("home_toolbar_explore", tb, S_FEED, R.string.cat_home_toolbar_explore, R.string.cat_home_toolbar_explore_s, R.drawable.ic_ui_search),
                sub("home_toolbar_reels", tb, S_FEED, R.string.cat_home_toolbar_reels, R.string.cat_home_toolbar_reels_s, R.drawable.ic_ui_movie),
                sub("home_toolbar_profile", tb, S_FEED, R.string.cat_home_toolbar_profile, R.string.cat_home_toolbar_profile_s, R.drawable.ic_ui_at),
                text("home_toolbar_order", tb, S_FEED, R.string.cat_home_toolbar_order, R.string.cat_home_toolbar_order_s, R.drawable.ic_ui_tune)),

                // ---- Profiles ----
                hook("FindReelOrigin",
                bool("find_reel_origin", S_PROFILES, R.string.cat_find_reel_origin, R.string.cat_find_reel_origin_s, R.drawable.ic_ui_link),
                sub("find_reel_origin_wait", "find_reel_origin", S_PROFILES, R.string.cat_find_reel_origin_wait, R.string.cat_find_reel_origin_wait_s, R.drawable.ic_ui_pin)),
                hook("HighlightCoverViewer", bool("highlight_cover_viewer", S_PROFILES, R.string.cat_highlight_cover_viewer, R.string.cat_highlight_cover_viewer_s, R.drawable.ic_ui_gallery)),

                // ---- Messages ----
                hook("ChatGalleryOptions", bool("chat_options_gallery", S_MESSAGES, R.string.cat_chat_options_gallery, R.string.cat_chat_options_gallery_s, R.drawable.ic_ui_gallery)));
    }

    /** A CHOICE row shown under (and greyed out with) a parent switch. */
    private static Entry choiceUnder(String key, String parent, String section, int label, int summary, int icon, int def, int... choices) {
        return new Entry(key, section, Type.CHOICE, label, summary, icon, def, choices, null, parent, CURRENT_RELEASE, false);
    }
}
