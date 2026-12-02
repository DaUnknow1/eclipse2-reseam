package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class GalleryRulesTest {
    @Test public void recognisesGallery() {
        assertTrue(GalleryRules.isGalleryButton("row_thread_composer_button_gallery", null));
        assertTrue(GalleryRules.isGalleryButton("media_picker_button", ""));
        assertTrue(GalleryRules.isGalleryButton(null, "Gallery"));
        assertTrue(GalleryRules.isGalleryButton("", "Open gallery"));
        assertFalse(GalleryRules.isGalleryButton("row_thread_composer_button_camera", "Camera"));
        assertFalse(GalleryRules.isGalleryButton(null, null));
    }
}
