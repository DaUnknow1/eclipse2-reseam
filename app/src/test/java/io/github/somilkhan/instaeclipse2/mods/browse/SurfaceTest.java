package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class SurfaceTest {
    @Test public void modules() {
        assertEquals(Surface.HOME, Surface.classify("feed_timeline", "X.Abc"));
        assertEquals(Surface.REELS, Surface.classify("clips_viewer_clips_tab", "X.Abc"));
        assertEquals(Surface.STORIES, Surface.classify("reel_feed_timeline", "X.Abc"));
        assertEquals(Surface.THREAD, Surface.classify("direct_thread", "X.Abc"));
        assertEquals(Surface.INBOX, Surface.classify("direct_inbox", "X.Abc"));
        assertEquals(Surface.NEWS, Surface.classify("newsfeed_you", "X.Abc"));
        assertEquals(Surface.SEARCH, Surface.classify("explore_popular", "X.Abc"));
        assertEquals(Surface.SEARCH, Surface.classify("blended_search", "X.Abc"));
        assertEquals(Surface.COMMENTS, Surface.classify("comments_v2", "X.Abc"));
        assertEquals(Surface.PROFILE, Surface.classify("profile", "X.Abc"));
        assertEquals(Surface.OTHER, Surface.classify("settings_category_options", "X.Abc"));
    }

    @Test public void instantsWinsOverModule() {
        assertEquals(Surface.INSTANTS, Surface.classify("direct_inbox", "com.instagram.quicksnap.QuickSnapFragment"));
        assertEquals(Surface.INSTANTS, Surface.classify("", "com.instagram.quicksnap.ui.Host"));
    }

    @Test public void classNameFallback() {
        assertEquals(Surface.STORIES, Surface.classify(null, "com.instagram.reels.fragment.ReelViewerFragment"));
        assertEquals(Surface.PROFILE, Surface.classify("", "com.instagram.profile.fragment.UserDetailFragment"));
        assertNull(Surface.classify(null, "X.Child"));
        assertNull(Surface.classify("  ", null));
    }
}
