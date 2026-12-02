package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class SaveRulesTest {
    @Test public void withoutTrackerHomeSwitchIsAppWide() {
        assertTrue(SaveRules.hideUfiSave(null, true, false));
        assertFalse(SaveRules.hideUfiSave(null, false, true));
    }

    @Test public void perScreen() {
        assertTrue(SaveRules.hideUfiSave(Surface.HOME, true, false));
        assertFalse(SaveRules.hideUfiSave(Surface.HOME, false, true));
        assertTrue(SaveRules.hideUfiSave(Surface.PROFILE, false, true));
        assertFalse(SaveRules.hideUfiSave(Surface.PROFILE, true, false));
        assertFalse(SaveRules.hideUfiSave(Surface.REELS, true, true));
    }

    @Test public void reelsSaveView() {
        assertTrue(SaveRules.isReelsSaveView("clips_ufi_save_button"));
        assertTrue(SaveRules.isReelsSaveView("bookmark_button"));
        assertFalse(SaveRules.isReelsSaveView("saved_collections_header"));
        assertFalse(SaveRules.isReelsSaveView("like_button"));
        assertFalse(SaveRules.isReelsSaveView(null));
    }
}
