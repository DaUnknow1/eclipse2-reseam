package io.github.somilkhan.instaeclipse2.mods.history;

/** The kinds of things History records, with the catalog switch that turns each one on. */
public final class HistoryType {
    private HistoryType() {}

    public static final String POST = "post", REEL = "reel", STORY = "story", HIGHLIGHT = "highlight", PROFILE = "profile";

    /** In viewer tab order. */
    public static final String[] ALL = {POST, REEL, STORY, HIGHLIGHT, PROFILE};

    /** Catalog key of the per-type switch. */
    public static String key(String type) {
        switch (type) {
            case POST: return "history_posts";
            case REEL: return "history_reels";
            case STORY: return "history_stories";
            case HIGHLIGHT: return "history_highlights";
            case PROFILE: return "history_profiles";
            default: return null;
        }
    }

    public static boolean known(String type) {
        return key(type) != null;
    }
}
