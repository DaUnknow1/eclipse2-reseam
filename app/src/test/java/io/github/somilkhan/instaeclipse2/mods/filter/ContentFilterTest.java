package io.github.somilkhan.instaeclipse2.mods.filter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ContentFilterTest {

    private static List<String> l(String... s) { return Arrays.asList(s); }

    @Test public void accountsMatchCaseAndAt() {
        assertTrue(ContentFilter.decide(l("@Some.Brand"), null, false, false, "some.brand", null, false, false));
        assertTrue(ContentFilter.decide(l("https://www.instagram.com/some.brand/"), null, false, false, "Some.Brand", null, false, false));
        assertFalse(ContentFilter.decide(l("some.brand"), null, false, false, "some.brand2", null, false, false));
    }

    @Test public void filterOffNeverHides() {
        assertFalse(ContentFilter.decide(null, null, false, false, "x", "buy now", true, true));
    }

    @Test public void wordsAreWholeWordsIgnoringCaseAndAccents() {
        List<String> w = l("crypto", "giveaway time", "#ad");
        assertTrue(ContentFilter.decide(null, w, false, false, "u", "Big CRYPTO news!", false, false));
        assertFalse(ContentFilter.decide(null, w, false, false, "u", "cryptography class", false, false));
        assertTrue(ContentFilter.decide(null, w, false, false, "u", "It's giveaway   time.", false, false));
        assertTrue(ContentFilter.decide(null, w, false, false, "u", "new shoes #ad", false, false));
        assertFalse(ContentFilter.decide(null, w, false, false, "u", "an ad without hash", false, false));
        assertTrue(ContentFilter.decide(null, l("cafe"), false, false, "u", "Best CAFÉ in town", false, false));
    }

    @Test public void aiAndPaidOnlyWhenOn() {
        assertTrue(ContentFilter.decide(null, null, true, false, "u", null, true, false));
        assertFalse(ContentFilter.decide(null, null, false, false, "u", null, true, false));
        assertTrue(ContentFilter.decide(null, null, false, true, "u", null, false, true));
        assertFalse(ContentFilter.decide(null, null, true, true, "u", null, false, false));
    }

    @Test public void normText() {
        assertEquals("hello world #tag", ContentFilter.normText("  Hello, WORLD!! #Tag "));
        assertEquals("", ContentFilter.normText("!!!"));
    }
}
