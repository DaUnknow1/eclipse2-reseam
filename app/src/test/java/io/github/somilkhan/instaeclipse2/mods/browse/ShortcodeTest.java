package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class ShortcodeTest {
    @Test public void encodes() {
        assertEquals("B", Shortcode.fromMediaId("1"));
        assertEquals("BA", Shortcode.fromMediaId("64"));
        assertEquals("_", Shortcode.fromMediaId("63"));
        assertEquals("A", Shortcode.fromMediaId("0"));
        assertEquals("CnOAG9Tl0uH", Shortcode.fromMediaId("3012345678901234567"));
        assertEquals("CnOAG9Tl0uH", Shortcode.fromMediaId("3012345678901234567_25025320"));
    }

    @Test public void rejectsJunk() {
        assertNull(Shortcode.fromMediaId(null));
        assertNull(Shortcode.fromMediaId(""));
        assertNull(Shortcode.fromMediaId("abc"));
        assertNull(Shortcode.reelUrl("x_1"));
        assertEquals("https://www.instagram.com/reel/CnOAG9Tl0uH/", Shortcode.reelUrl("3012345678901234567_1"));
    }
}
