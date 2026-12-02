package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class CoverNamesTest {
    @Test public void names() {
        assertEquals("eclipse_Summer_24_7.png", CoverNames.fileName("Summer '24", 7));
        assertEquals("eclipse_highlight_7.png", CoverNames.fileName(null, 7));
        assertEquals("eclipse_highlight_7.png", CoverNames.fileName(" !! ", 7));
        assertEquals("eclipse_Café_7.png", CoverNames.fileName("Café", 7));
        String longName = CoverNames.fileName("abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyz", 1);
        assertEquals("eclipse_" + "abcdefghijklmnopqrstuvwxyzabcdefghijklmn" + "_1.png", longName);
    }
}
