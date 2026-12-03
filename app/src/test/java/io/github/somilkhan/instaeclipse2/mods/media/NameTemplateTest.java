package io.github.somilkhan.instaeclipse2.mods.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Date;

import org.junit.Test;

public class NameTemplateTest {
    private static final Date AT = new Date(1_700_000_000_000L);

    @Test
    public void blankKeepsDefault() {
        assertNull(NameTemplate.render("", "u", "post", "1", AT));
        assertNull(NameTemplate.render("  ", "u", "post", "1", AT));
        assertNull(NameTemplate.render(null, "u", "post", "1", AT));
    }

    @Test
    public void tokensAreFilled() {
        String s = NameTemplate.render("{user}-{type}-{id}", "bob", "reel", "42", AT);
        assertEquals("bob-reel-42", s);
    }

    @Test
    public void missingIdIsAppendedAndUnsafeCharsReplaced() {
        assertEquals("a_b_7", NameTemplate.render("a/b", "u", "post", "7", AT));
        assertEquals("x_9", NameTemplate.render("..x", "u", "post", "9", AT));
    }

    @Test
    public void dateTokenIsFormatted() {
        String s = NameTemplate.render("{date}_{id}", "u", "post", "1", AT);
        assertEquals(10, s.length()); // yyyyMMdd + "_1"
    }
}
