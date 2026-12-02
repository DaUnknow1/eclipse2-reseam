package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class DiscoverRulesTest {
    @Test public void paths() {
        assertTrue(DiscoverRules.isSuggestionPath("/api/v1/discover/ayml/"));
        assertTrue(DiscoverRules.isSuggestionPath("/api/v1/discover/chaining/"));
        assertTrue(DiscoverRules.isSuggestionPath("/api/v1/fbsearch/accounts_recs/"));
        assertFalse(DiscoverRules.isSuggestionPath("/api/v1/feed/timeline/"));
        assertFalse(DiscoverRules.isSuggestionPath(null));
        assertFalse(DiscoverRules.isSuggestionPath(""));
    }

    @Test public void views() {
        assertTrue(DiscoverRules.isSuggestionView("netego_carousel_container"));
        assertTrue(DiscoverRules.isSuggestionView("suggested_users_header"));
        assertFalse(DiscoverRules.isSuggestionView("row_feed_photo_imageview"));
        assertFalse(DiscoverRules.isSuggestionView(null));
    }

    @Test public void perScreen() {
        assertTrue(DiscoverRules.wanted(Surface.INBOX, true, false, false, false, false));
        assertFalse(DiscoverRules.wanted(Surface.NEWS, true, false, false, false, false));
        assertTrue(DiscoverRules.wanted(Surface.NEWS, false, true, false, false, false));
        assertTrue(DiscoverRules.wanted(Surface.REELS, false, false, true, false, false));
        assertTrue(DiscoverRules.wanted(Surface.SEARCH, false, false, false, true, false));
        assertTrue(DiscoverRules.wanted(Surface.STORIES, false, false, false, false, true));
        assertFalse(DiscoverRules.wanted(Surface.HOME, true, true, true, true, true));
        assertFalse(DiscoverRules.wanted(null, true, true, true, true, true));
    }
}
