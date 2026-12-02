package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ToolbarRulesTest {
    @Test public void classify() {
        assertEquals(ToolbarRules.Kind.MESSAGES, ToolbarRules.classify("action_bar_inbox_button", null));
        assertEquals(ToolbarRules.Kind.MESSAGES, ToolbarRules.classify(null, "Messenger"));
        assertEquals(ToolbarRules.Kind.ACTIVITY, ToolbarRules.classify("action_bar_newsfeed_button", null));
        assertEquals(ToolbarRules.Kind.ACTIVITY, ToolbarRules.classify("", "Activity"));
        assertEquals(ToolbarRules.Kind.CREATE, ToolbarRules.classify("creation_tab", null));
        assertEquals(ToolbarRules.Kind.CREATE, ToolbarRules.classify(null, "New post"));
        assertEquals(ToolbarRules.Kind.OTHER, ToolbarRules.classify("action_bar_search", "Search"));
    }

    @Test public void shortcutOrder() {
        assertEquals(Arrays.asList("explore", "reels", "profile"), ToolbarRules.shortcuts(null, true, true, true));
        assertEquals(Arrays.asList("profile", "explore", "reels"),
                ToolbarRules.shortcuts(Arrays.asList(" Profile ", "nope", "explore", "profile"), true, true, true));
        assertEquals(Collections.singletonList("reels"), ToolbarRules.shortcuts(Arrays.asList("profile", "reels"), false, true, false));
        assertTrue(ToolbarRules.shortcuts(Arrays.asList("explore"), false, false, false).isEmpty());
    }

    @Test public void tabs() {
        assertEquals("search_tab", ToolbarRules.tabFor("explore"));
        assertEquals("clips_tab", ToolbarRules.tabFor("reels"));
        assertEquals("profile_tab", ToolbarRules.tabFor("profile"));
        assertNull(ToolbarRules.tabFor("x"));
    }
}
