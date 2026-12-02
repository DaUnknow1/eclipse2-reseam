package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class ZoomMathTest {
    @Test public void scaleIsClamped() {
        assertEquals(2f, ZoomMath.scale(1f, 100f, 200f), 1e-4);
        assertEquals(1f, ZoomMath.scale(1f, 100f, 50f), 1e-4);
        assertEquals(ZoomMath.MAX_SCALE, ZoomMath.scale(2f, 100f, 1000f), 1e-4);
        assertEquals(1.5f, ZoomMath.scale(1.5f, 0f, 10f), 1e-4);
    }

    @Test public void shift() {
        assertEquals(50f, ZoomMath.maxShift(100f, 2f), 1e-4);
        assertEquals(0f, ZoomMath.maxShift(100f, 1f), 1e-4);
        assertEquals(50f, ZoomMath.clampShift(80f, 100f, 2f), 1e-4);
        assertEquals(-50f, ZoomMath.clampShift(-80f, 100f, 2f), 1e-4);
        assertEquals(10f, ZoomMath.clampShift(10f, 100f, 2f), 1e-4);
    }

    @Test public void swipeAndTap() {
        assertEquals(1, ZoomMath.swipe(-300f, 10f, 200, 1000f));
        assertEquals(-1, ZoomMath.swipe(300f, 10f, 200, 1000f));
        assertEquals(0, ZoomMath.swipe(100f, 10f, 200, 1000f));
        assertEquals(0, ZoomMath.swipe(300f, 300f, 200, 1000f));
        assertEquals(0, ZoomMath.swipe(-300f, 0f, 900, 1000f));
        assertTrue(ZoomMath.tap(2f, 3f, 120, 10f));
        assertFalse(ZoomMath.tap(20f, 3f, 120, 10f));
        assertFalse(ZoomMath.tap(2f, 3f, 500, 10f));
    }
}
