package io.github.somilkhan.instaeclipse2.mods.browse;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

/** Catalog keys of the Browse batch (see utils/feature/BrowseEntries). */
public final class Keys {
    private Keys() {}

    public static final String DISCOVER_INBOX = "hide_discover_inbox", DISCOVER_NEWS = "hide_discover_news",
            DISCOVER_REELS = "hide_discover_reels", DISCOVER_SEARCH = "hide_discover_search",
            DISCOVER_STORIES = "hide_discover_stories";

    public static final String ORG = "story_organizer_enabled", ORG_ORDER = "story_organizer_order",
            ORG_SEEN = "story_organizer_seen", ORG_MUTED = "story_organizer_muted",
            ORG_FRIENDS = "story_organizer_friends", ORG_HOURS = "story_organizer_hours",
            ORG_COUNT = "story_organizer_count", ORG_CONTINUOUS = "story_organizer_continuous";

    public static final String INSTANTS_SCREENSHOTS = "instants_allow_screenshots",
            INSTANTS_PREVIEW = "instants_capture_preview", INSTANTS_NEW_UI = "instants_new_ui",
            INSTANTS_ZOOM = "instants_photo_zoom", INSTANTS_SWIPE = "instants_swipe_navigation";

    public static final String REELS_ZOOM = "reels_pinch_zoom", SCROLL_BREAK = "scroll_break",
            SCROLL_BREAK_MINUTES = "scroll_break_minutes", REEL_ORIGIN = "find_reel_origin",
            REEL_ORIGIN_WAIT = "find_reel_origin_wait", HIDE_SAVE_POSTS = "hide_save_posts",
            HIDE_SAVE_REELS = "hide_save_reels";

    public static final String FEED_TAP_PAUSE = "feed_video_tap_pause", COMMENT_GIF = "comment_gif_name",
            STORIES_SOUND = "stories_sound_autoplay", HIGHLIGHT_COVER = "highlight_cover_viewer",
            CHAT_GALLERY = "chat_options_gallery";

    public static final String TOOLBAR = "home_toolbar_settings", TOOLBAR_HIDE_CREATE = "home_toolbar_hide_create",
            TOOLBAR_HIDE_ACTIVITY = "home_toolbar_hide_activity", TOOLBAR_HIDE_MESSAGES = "home_toolbar_hide_messages",
            TOOLBAR_EXPLORE = "home_toolbar_explore", TOOLBAR_REELS = "home_toolbar_reels",
            TOOLBAR_PROFILE = "home_toolbar_profile", TOOLBAR_ORDER = "home_toolbar_order";

    static boolean on(String key) {
        try { return FeatureCatalog.on(key); } catch (Throwable t) { return false; }
    }

    static int num(String key) {
        try { return FeatureCatalog.num(key); } catch (Throwable t) { return 0; }
    }

    static boolean anyDiscover() {
        return on(DISCOVER_INBOX) || on(DISCOVER_NEWS) || on(DISCOVER_REELS) || on(DISCOVER_SEARCH) || on(DISCOVER_STORIES);
    }

    static boolean anyTouch() {
        return on(REELS_ZOOM) || on(INSTANTS_ZOOM) || on(INSTANTS_SWIPE) || on(FEED_TAP_PAUSE)
                || on(HIGHLIGHT_COVER) || on(CHAT_GALLERY);
    }
}
