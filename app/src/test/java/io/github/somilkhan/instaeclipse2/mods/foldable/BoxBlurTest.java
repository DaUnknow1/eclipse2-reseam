package io.github.somilkhan.instaeclipse2.mods.foldable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BoxBlurTest {

    @Test
    public void flatImageStaysFlat() {
        int[] px = new int[8 * 8];
        java.util.Arrays.fill(px, 0xFF336699);
        BoxBlur.blur(px, 8, 8, 2, 2);
        for (int p : px) assertEquals(0xFF336699, p);
    }

    @Test
    public void spreadsASinglePoint() {
        int[] px = new int[9 * 9];
        java.util.Arrays.fill(px, 0xFF000000);
        px[4 * 9 + 4] = 0xFFFFFFFF;
        BoxBlur.blur(px, 9, 9, 1, 1);
        int centre = px[4 * 9 + 4] & 0xFF, neighbour = px[4 * 9 + 5] & 0xFF, far = px[0] & 0xFF;
        assertTrue(centre < 255);
        assertTrue(neighbour > 0);
        assertEquals(0, far);
        assertEquals(0xFF, px[4 * 9 + 5] >>> 24);
    }

    @Test
    public void dimScalesChannels() {
        int[] px = {0xFFC8C8C8};
        BoxBlur.dim(px, 0.5f);
        assertEquals(0xFF646464, px[0]);
    }
}
