package io.github.somilkhan.instaeclipse2.mods.likeprotect;

/**
 * Pure Like Protection rules (no Android, no Instagram classes), so they are unit-tested.
 *
 * Area: Instagram passes its analytics module to the like sender; {@code getModuleName()} is
 * an unobfuscated interface method, so the module name is the stable way to tell where a like
 * was made (feed_timeline, clips_viewer_*, feed_contextual_*, ...).
 */
public final class LikeRules {
    private LikeRules() {}

    public enum Area { FEED, REELS, POSTS, OTHER, COMMENTS }

    public static final int DELAY_MIN_S = 2, DELAY_MAX_S = 10, DELAY_DEFAULT_S = 4;

    public static final String K_DELAY = "like_protection_delay";
    public static final String K_NOTICE = "like_protection_notice";
    public static final String K_FEED = "like_protection_feed";
    public static final String K_REELS = "like_protection_reels";
    public static final String K_POSTS = "like_protection_posts";
    public static final String K_OTHER = "like_protection_other";
    public static final String K_COMMENTS = "like_protection_comments";

    /** Area of a media like from Instagram's analytics module name ({@code null} = unknown = OTHER). */
    public static Area areaOf(String module) {
        if (module == null || module.isEmpty()) return Area.OTHER;
        String m = module.toLowerCase(java.util.Locale.ROOT);
        if (m.startsWith("clips") || m.contains("clips_viewer") || m.contains("reels_viewer")) return Area.REELS;
        if (m.equals("feed_timeline") || m.startsWith("feed_timeline") || m.equals("main_feed")
                || m.startsWith("feed_following") || m.startsWith("feed_favorites")) return Area.FEED;
        if (m.startsWith("feed_contextual") || m.contains("single_media") || m.startsWith("media_viewer")
                || m.startsWith("profile") || m.contains("_profile")) return Area.POSTS;
        return Area.OTHER;
    }

    /** Catalog switch that turns protection on for {@code area}. */
    public static String keyFor(Area area) {
        switch (area) {
            case FEED: return K_FEED;
            case REELS: return K_REELS;
            case POSTS: return K_POSTS;
            case COMMENTS: return K_COMMENTS;
            default: return K_OTHER;
        }
    }

    /** Hold time in ms for the chosen seconds, clamped to the slider range (0 or junk = default). */
    public static long delayMs(int seconds) {
        if (seconds <= 0) seconds = DELAY_DEFAULT_S;
        if (seconds < DELAY_MIN_S) seconds = DELAY_MIN_S;
        if (seconds > DELAY_MAX_S) seconds = DELAY_MAX_S;
        return seconds * 1000L;
    }

    /**
     * Whether a comment like call is a LIKE (to hold) from the comment's current has_liked value as
     * read before the request is built. Instagram's 457 comment sender sends "comment_unlike" when
     * the value is TRUE and "comment_like" otherwise (FALSE or null). If the value could not be read
     * at all ({@code readOk == false}) the call is sent at once, so a failed read never delays or drops
     * anything.
     */
    public static boolean isCommentLike(boolean readOk, Boolean hasLikedBefore) {
        return readOk && !Boolean.TRUE.equals(hasLikedBefore);
    }
}
