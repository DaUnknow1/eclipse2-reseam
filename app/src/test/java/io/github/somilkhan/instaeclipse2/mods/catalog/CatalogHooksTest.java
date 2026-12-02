package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

public class CatalogHooksTest {

    @After public void reset() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            if (e.type == FeatureCatalog.Type.BOOL) FeatureCatalog.set(e.key, e.def == 1);
        }
    }

    @Test public void composerKindsMapToTheirSwitches() {
        assertEquals("hide_composer_camera", ComposerButtonsHook.keyFor("CAMERA"));
        assertEquals("hide_composer_gallery", ComposerButtonsHook.keyFor("GALLERY"));
        assertEquals("hide_composer_voice", ComposerButtonsHook.keyFor("VOICE_MESSAGE"));
        assertEquals("hide_composer_sticker", ComposerButtonsHook.keyFor("STICKER"));
        assertEquals("hide_composer_sticker", ComposerButtonsHook.keyFor("STICKER_SEARCH"));
        assertNull(ComposerButtonsHook.keyFor("SEND"));
        assertNull(ComposerButtonsHook.keyFor(null));
        for (String k : new String[]{"CAMERA", "GALLERY", "VOICE_MESSAGE", "STICKER"}) {
            assertNotNull(FeatureCatalog.entry(ComposerButtonsHook.keyFor(k)));
        }
    }

    @Test public void composerHidesOnlySwitchedOnKinds() {
        FeatureCatalog.set("hide_composer_voice", true);
        assertTrue(ComposerButtonsHook.hidden("VOICE_MESSAGE"));
        assertFalse(ComposerButtonsHook.hidden("CAMERA"));
        assertFalse(ComposerButtonsHook.hidden("SEND"));
    }

    private static final List<String> TABS = Arrays.asList("profile_media_grid", "profile_clips", "profile_reposts",
            "profile_tagged_media_photos_of_you");

    @Test public void profileTabsUntouchedWhenNothingHidden() {
        assertSame(TABS, ProfileTabsHook.filter(TABS));
    }

    @Test public void profileTabsDropHiddenKeepOrder() {
        FeatureCatalog.set("hide_profile_reels_tab", true);
        FeatureCatalog.set("hide_profile_tagged_tab", true);
        assertEquals(Arrays.asList("profile_media_grid", "profile_reposts"), ProfileTabsHook.filter(TABS));
    }

    @Test public void profileTabsNeverEmpty() {
        FeatureCatalog.set("hide_profile_reels_tab", true);
        List<String> only = Arrays.asList("profile_clips");
        assertSame(only, ProfileTabsHook.filter(only));
    }

    @Test public void everyTabKeyExists() {
        for (String t : TABS) {
            String k = ProfileTabsHook.keyFor(t);
            if (k != null) assertNotNull(FeatureCatalog.entry(k));
        }
        assertNull(ProfileTabsHook.keyFor("profile_media_grid"));
    }
}
