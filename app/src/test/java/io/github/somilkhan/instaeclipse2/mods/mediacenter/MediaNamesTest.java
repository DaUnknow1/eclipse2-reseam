package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MediaNamesTest {

    @Test public void parsesPlainPostName() {
        MediaNames.Parsed p = MediaNames.parse("natgeo_post_3412345678901234567.jpg");
        assertEquals("natgeo", p.owner);
        assertEquals("post", p.type);
        assertEquals("3412345678901234567", p.mediaId);
        assertEquals(0, p.slide);
    }

    @Test public void parsesOwnerWithUnderscoresTimestampAndSlide() {
        MediaNames.Parsed p = MediaNames.parse("the_real_post_fan_reel_3412345678901234567_20261202_101500_03of10.mp4");
        assertEquals("the_real_post_fan", p.owner);
        assertEquals("reel", p.type);
        assertEquals(3412345678901234567L, MediaNames.pk(p.mediaId));
        assertEquals(3, p.slide);
        assertEquals(10, p.slides);
    }

    @Test public void prefersLongerAudioType() {
        MediaNames.Parsed p = MediaNames.parse("dj_post_audio_3412345678901234567.m4a");
        assertEquals("dj", p.owner);
        assertEquals("post_audio", p.type);
    }

    @Test public void storyIdWithUserSuffix() {
        MediaNames.Parsed p = MediaNames.parse("Download/Eclipse2/someone_story_3412345678901234567_123456789.jpg");
        assertEquals("someone", p.owner);
        assertEquals("story", p.type);
        assertEquals(3412345678901234567L, MediaNames.pk(p.mediaId));
    }

    @Test public void unknownNamesParseToNulls() {
        MediaNames.Parsed p = MediaNames.parse("IMG_2024.jpg");
        assertNull(p.owner);
        assertNull(p.type);
        assertNull(p.mediaId);
        assertNull(MediaNames.parse("unknown_post_1234567.jpg").owner);
    }

    @Test public void mediaIdEncodesCreationTime() {
        long ms = 1764672000000L; // 2025-12-02
        long pk = ((ms - MediaNames.IG_EPOCH_MS) << 23) | 4321;
        assertEquals(ms, MediaNames.idToMillis(String.valueOf(pk)));
        assertEquals(ms, MediaNames.idToMillis(pk + "_987654"));
        assertEquals(0, MediaNames.idToMillis("12"));
        assertEquals(0, MediaNames.idToMillis("abc"));
        assertEquals(0, MediaNames.idToMillis(null));
    }

    @Test public void shortcodeIsBase64OfPk() {
        assertEquals("B", MediaNames.shortcode("1"));
        assertEquals("BA", MediaNames.shortcode("64"));
        assertEquals("_", MediaNames.shortcode("63"));
        assertNull(MediaNames.shortcode("0"));
        // Round trip on a real-sized id.
        String code = MediaNames.shortcode("3412345678901234567");
        long back = 0;
        String a = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";
        for (char c : code.toCharArray()) back = back * 64 + a.indexOf(c);
        assertEquals(3412345678901234567L, back);
    }

    @Test public void originalUrls() {
        assertEquals("https://www.instagram.com/p/BA/", MediaNames.originalUrl("post", "a", "64", null));
        assertEquals("https://www.instagram.com/p/XYZ/", MediaNames.originalUrl("post", "a", "64", "XYZ"));
        assertEquals("https://www.instagram.com/reel/BA/", MediaNames.originalUrl("reel", "a", "64", null));
        assertEquals("https://www.instagram.com/stories/bob/64/", MediaNames.originalUrl("story", "bob", "64_1", null));
        assertEquals("https://www.instagram.com/bob/", MediaNames.originalUrl("highlight", "bob", null, null));
        assertNull(MediaNames.originalUrl(null, null, null, null));
    }

    @Test public void kindsAndListable() {
        assertEquals(MediaNames.KIND_PHOTO, MediaNames.kind("image/jpeg", "x.bin"));
        assertEquals(MediaNames.KIND_VIDEO, MediaNames.kind(null, "x.MP4"));
        assertEquals(MediaNames.KIND_AUDIO, MediaNames.kind("", "x.m4a"));
        assertEquals(MediaNames.KIND_OTHER, MediaNames.kind(null, "x.txt"));
        assertTrue(MediaNames.listable("a_post_123456.jpg"));
        assertFalse(MediaNames.listable(".ie_pending_123.tmp"));
        assertFalse(MediaNames.listable(".ie_date_1.jpg"));
        assertFalse(MediaNames.listable("notes.txt"));
        assertEquals("video/mp4", MediaNames.mimeFor("a.mp4"));
    }
}
