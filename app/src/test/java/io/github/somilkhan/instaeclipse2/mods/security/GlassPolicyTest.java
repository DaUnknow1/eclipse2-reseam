package io.github.somilkhan.instaeclipse2.mods.security;

import static org.junit.Assert.*;

import org.junit.Test;

public class GlassPolicyTest {
    @Test public void blurNeedsApi31() {
        assertTrue(GlassPolicy.canBlur(31));
        assertFalse(GlassPolicy.canBlur(30));
    }

    @Test public void alphaClampedAndRaisedWithoutBlur() {
        assertEquals(Math.round(72 * 255f / 100f), GlassPolicy.sheetAlpha(72, 33));
        assertEquals(Math.round(GlassPolicy.OPACITY_MIN * 255f / 100f), GlassPolicy.sheetAlpha(0, 33));
        assertEquals(Math.round(GlassPolicy.OPACITY_MAX * 255f / 100f), GlassPolicy.sheetAlpha(100, 33));
        assertEquals(Math.round(GlassPolicy.FALLBACK_MIN_OPACITY * 255f / 100f), GlassPolicy.sheetAlpha(50, 29));
    }

    @Test public void blurPxAndColor() {
        assertEquals(18 * 3f, GlassPolicy.blurPx(18, 3f), 0.001f);
        assertEquals(GlassPolicy.BLUR_MAX * 2f, GlassPolicy.blurPx(999, 2f), 0.001f);
        assertEquals(0x80123456, GlassPolicy.withAlpha(0xFF123456, 0x80));
        assertTrue(GlassPolicy.dimAmount(29) > GlassPolicy.dimAmount(31));
    }
}
