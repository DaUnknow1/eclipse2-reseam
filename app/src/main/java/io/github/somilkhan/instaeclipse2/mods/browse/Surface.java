package io.github.somilkhan.instaeclipse2.mods.browse;

import java.util.Locale;

/**
 * The Instagram screen the user is on, derived from the resumed fragment's analytics module name
 * ({@code getModuleName()}, the same stable source FullscreenBarsControl uses) and, as a fallback,
 * from the fragment / activity class name (com.instagram.quicksnap.* and ReelViewerFragment keep
 * their names). Pure, so the classification is unit-tested.
 */
public enum Surface {
    HOME, REELS, STORIES, INBOX, THREAD, NEWS, SEARCH, PROFILE, INSTANTS, COMMENTS, OTHER;

    /** Classifies a resumed screen; null when nothing identifies it (child fragments etc.). */
    public static Surface classify(String module, String className) {
        String c = className == null ? "" : className.toLowerCase(Locale.ROOT);
        String m = module == null ? "" : module.toLowerCase(Locale.ROOT).trim();
        if (c.contains(".quicksnap.") || c.contains("quicksnap") || m.contains("quicksnap") || m.contains("instants"))
            return INSTANTS;
        if (m.isEmpty()) {
            if (c.endsWith("reelviewerfragment")) return STORIES;
            if (c.endsWith("userdetailfragment")) return PROFILE;
            return null;
        }
        if (m.startsWith("clips_viewer") || m.startsWith("clips_tab") || m.equals("clips_home")) return REELS;
        if (m.startsWith("reel_") || m.contains("story_viewer") || m.equals("reel")) return STORIES;
        if (m.equals("feed_timeline") || m.startsWith("feed_timeline_") || m.equals("main_feed")) return HOME;
        if (m.startsWith("direct_thread") || m.equals("direct_v2_thread") || m.startsWith("direct_thread_")) return THREAD;
        if (m.startsWith("direct")) return INBOX;
        if (m.startsWith("newsfeed") || m.contains("activity_feed") || m.equals("news") || m.startsWith("news_")) return NEWS;
        if (m.contains("search") || m.startsWith("explore") || m.contains("typeahead")) return SEARCH;
        if (m.contains("comments")) return COMMENTS;
        if (m.contains("profile")) return PROFILE;
        return OTHER;
    }
}
