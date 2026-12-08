package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FullscreenBarsControlTest {
    @Test public void homeScreens() {
        assertTrue(FullscreenBarsControl.wants("feed_timeline", true, false));
        assertTrue(FullscreenBarsControl.wants("feed_timeline_following", true, false));
        assertFalse(FullscreenBarsControl.wants("feed_timeline", false, true));
    }

    @Test public void reelsScreens() {
        assertTrue(FullscreenBarsControl.wants("clips_viewer_clips_tab", false, true));
        assertFalse(FullscreenBarsControl.wants("clips_viewer_clips_tab", true, false));
    }

    @Test public void otherScreensUntouched() {
        assertFalse(FullscreenBarsControl.wants("direct_inbox", true, true));
        assertFalse(FullscreenBarsControl.wants("profile", true, true));
        assertFalse(FullscreenBarsControl.wants(null, true, true));
    }
}
