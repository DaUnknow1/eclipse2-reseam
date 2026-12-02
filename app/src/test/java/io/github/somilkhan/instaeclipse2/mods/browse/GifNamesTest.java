package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class GifNamesTest {
    @Test public void fromTitle() {
        assertEquals("Happy Dance", GifNames.clean("Happy Dance GIF by Giphy Studios", null));
        assertEquals("Happy Dance", GifNames.clean("Happy Dance GIF", "x"));
        assertEquals("Cat", GifNames.clean("  Cat  ", null));
    }

    @Test public void fromSlug() {
        assertEquals("happy dance", GifNames.clean(null, "happy-dance-l0HlBO7eyXzSZkJri"));
        assertEquals("happy dance", GifNames.clean("GIF", "happy-dance-l0HlBO7eyXzSZkJri"));
        assertEquals("thumbs up", GifNames.clean("", "thumbs-up"));
        assertNull(GifNames.clean(null, null));
        assertNull(GifNames.clean(" ", " "));
    }
}
