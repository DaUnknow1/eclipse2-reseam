package io.github.somilkhan.instaeclipse2.mods.likeprotect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import io.github.somilkhan.instaeclipse2.mods.likeprotect.LikeRules.Area;

public class LikeRulesTest {

    @Test
    public void feedModules() {
        assertEquals(Area.FEED, LikeRules.areaOf("feed_timeline"));
        assertEquals(Area.FEED, LikeRules.areaOf("feed_following"));
        assertEquals(Area.FEED, LikeRules.areaOf("main_feed"));
    }

    @Test
    public void reelsModules() {
        assertEquals(Area.REELS, LikeRules.areaOf("clips_viewer_clips_tab"));
        assertEquals(Area.REELS, LikeRules.areaOf("clips_viewer_explore_popular_major_unit"));
        assertEquals(Area.REELS, LikeRules.areaOf("CLIPS_VIEWER_CLIPS_TAB"));
    }

    @Test
    public void postModules() {
        assertEquals(Area.POSTS, LikeRules.areaOf("feed_contextual_profile"));
        assertEquals(Area.POSTS, LikeRules.areaOf("profile"));
        assertEquals(Area.POSTS, LikeRules.areaOf("self_profile"));
        assertEquals(Area.POSTS, LikeRules.areaOf("single_media_viewer"));
    }

    @Test
    public void everythingElseIsOther() {
        assertEquals(Area.OTHER, LikeRules.areaOf(null));
        assertEquals(Area.OTHER, LikeRules.areaOf(""));
        assertEquals(Area.OTHER, LikeRules.areaOf("explore_popular"));
        assertEquals(Area.OTHER, LikeRules.areaOf("direct_thread"));
    }

    @Test
    public void keysMatchCatalog() {
        assertEquals("like_protection_feed", LikeRules.keyFor(Area.FEED));
        assertEquals("like_protection_reels", LikeRules.keyFor(Area.REELS));
        assertEquals("like_protection_posts", LikeRules.keyFor(Area.POSTS));
        assertEquals("like_protection_other", LikeRules.keyFor(Area.OTHER));
        assertEquals("like_protection_comments", LikeRules.keyFor(Area.COMMENTS));
    }

    @Test
    public void delayIsClamped() {
        assertEquals(4000L, LikeRules.delayMs(0));
        assertEquals(4000L, LikeRules.delayMs(-3));
        assertEquals(2000L, LikeRules.delayMs(1));
        assertEquals(7000L, LikeRules.delayMs(7));
        assertEquals(10000L, LikeRules.delayMs(60));
    }

    @Test
    public void commentDirection() {
        assertTrue(LikeRules.isCommentLike(true, Boolean.FALSE));
        assertTrue(LikeRules.isCommentLike(true, null));       // Instagram also sends a like for null
        assertFalse(LikeRules.isCommentLike(true, Boolean.TRUE)); // already liked -> unlike, send now
        assertFalse(LikeRules.isCommentLike(false, Boolean.FALSE)); // unreadable -> send now
    }
}
