package io.github.somilkhan.instaeclipse2.mods.foldable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FoldStateTest {

    private static FoldState s(int w, int h, boolean multi, int[] fold, boolean half) {
        return new FoldState(w, h, Math.round(w * 2.625f), Math.round(h * 2.625f), 2.625f, multi, fold, half, false);
    }

    @Test
    public void normalPhoneIsNotSpecial() {
        assertFalse(s(411, 891, false, null, false).special());
        assertFalse(s(891, 411, false, null, false).special());
    }

    @Test
    public void splitScreenHalfIsNotCover() {
        assertFalse(s(330, 380, true, null, false).cover());
        assertTrue(s(330, 380, false, null, false).cover());
    }

    @Test
    public void innerScreenAndTabletop() {
        FoldState flat = s(841, 701, false, new int[]{0, 920, 2208, 920}, false);
        assertTrue(flat.wide());
        assertTrue(flat.special());
        assertFalse(flat.tabletop());
        FoldState table = s(841, 701, false, new int[]{0, 920, 2208, 920}, true);
        assertTrue(table.tabletop());
    }

    @Test
    public void dpConversion() {
        assertEquals(168, s(841, 701, false, null, false).dp(64));
    }
}
