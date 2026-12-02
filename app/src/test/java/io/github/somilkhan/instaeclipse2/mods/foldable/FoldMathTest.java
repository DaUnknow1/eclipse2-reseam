package io.github.somilkhan.instaeclipse2.mods.foldable;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class FoldMathTest {

    @Test
    public void widthClasses() {
        assertEquals(FoldMath.COMPACT, FoldMath.widthClass(411));
        assertEquals(FoldMath.MEDIUM, FoldMath.widthClass(673));
        assertEquals(FoldMath.EXPANDED, FoldMath.widthClass(841));
    }

    @Test
    public void phoneIsNeverWideOrCover() {
        assertFalse(FoldMath.isWideWindow(411, 891));   // portrait phone
        assertFalse(FoldMath.isWideWindow(891, 411));   // landscape phone
        assertFalse(FoldMath.isCoverScreen(411, 891));
        assertFalse(FoldMath.isCoverScreen(891, 411));
    }

    @Test
    public void innerScreensAreWide() {
        assertTrue(FoldMath.isWideWindow(673, 841));    // Galaxy Z Fold inner, portrait
        assertTrue(FoldMath.isWideWindow(841, 701));    // Pixel Fold inner
        assertFalse(FoldMath.isCoverScreen(841, 701));
    }

    @Test
    public void flipCoverScreens() {
        assertTrue(FoldMath.isCoverScreen(306, 360));   // Z Flip 5/6 cover
        assertTrue(FoldMath.isCoverScreen(260, 260));
        assertFalse(FoldMath.isCoverScreen(120, 120));  // too small (watch-like)
        assertFalse(FoldMath.isCoverScreen(320, 600));  // too tall
    }

    @Test
    public void columnPaddingPositions() {
        assertArrayEquals(new int[]{100, 101}, FoldMath.columnPadding(801, 600, FoldMath.POS_CENTER));
        assertArrayEquals(new int[]{0, 200}, FoldMath.columnPadding(800, 600, FoldMath.POS_START));
        assertArrayEquals(new int[]{200, 0}, FoldMath.columnPadding(800, 600, FoldMath.POS_END));
        assertArrayEquals(new int[]{0, 0}, FoldMath.columnPadding(500, 600, FoldMath.POS_CENTER));
        assertArrayEquals(new int[]{0, 0}, FoldMath.columnPadding(800, 0, FoldMath.POS_CENTER));
    }

    @Test
    public void fitTallAndCap() {
        assertEquals(800, FoldMath.fitTallWidth(1200, 200, 4, 5));
        assertEquals(Integer.MAX_VALUE, FoldMath.fitTallWidth(100, 200, 4, 5));
        assertEquals(600, FoldMath.capWidth(600, 800));
        assertEquals(800, FoldMath.capWidth(0, 800));
        assertEquals(0, FoldMath.capWidth(0, Integer.MAX_VALUE));
    }

    @Test
    public void fitBoxAndPortraitColumn() {
        assertArrayEquals(new int[]{0, 0, 900, 1600}, FoldMath.fitBox(900, 1600, 9, 16));
        int[] wide = FoldMath.fitBox(1800, 1600, 9, 16);
        assertEquals(900, wide[2] - wide[0]);
        assertEquals(450, FoldMath.portraitColumnMargin(1800, 1600));
        assertEquals(0, FoldMath.portraitColumnMargin(800, 1600));
    }

    @Test
    public void coverBoxCrops() {
        assertArrayEquals(new int[]{0, -50, 100, 150}, FoldMath.coverBox(100, 100, 50, 100));
        assertArrayEquals(new int[]{-50, 0, 150, 100}, FoldMath.coverBox(100, 100, 100, 50));
    }

    @Test
    public void foldOrientation() {
        assertTrue(FoldMath.isHorizontalFold(new int[]{0, 1000, 1800, 1000}, 1800, 2000));
        assertFalse(FoldMath.isHorizontalFold(new int[]{900, 0, 900, 2000}, 1800, 2000));
        assertTrue(FoldMath.isHorizontalFold(new int[]{0, 990, 1800, 1010}, 1800, 2000));
    }

    @Test
    public void avoidFoldTabletopAndBook() {
        int[] h = {0, 1000, 1800, 1000};
        assertNull(FoldMath.avoidFoldInsets(1800, 2000, h, false, false)); // flat: nothing
        assertArrayEquals(new int[]{0, 0, 0, 1000}, FoldMath.avoidFoldInsets(1800, 2000, h, true, false));
        int[] v = {880, 0, 920, 2000};
        assertArrayEquals(new int[]{0, 0, 880, 0}, FoldMath.avoidFoldInsets(1800, 2000, v, true, false));
        assertArrayEquals(new int[]{0, 0, 880, 0}, FoldMath.avoidFoldInsets(1800, 2000, v, false, true));
        // fold at the very edge (not in this window): ignore
        assertNull(FoldMath.avoidFoldInsets(1800, 2000, new int[]{0, 1950, 1800, 1950}, true, false));
        assertNull(FoldMath.avoidFoldInsets(1800, 2000, new int[]{1750, 0, 1750, 2000}, true, false));
        // tabletop keeps the upright top half even when it is the smaller one
        assertArrayEquals(new int[]{0, 0, 0, 1200}, FoldMath.avoidFoldInsets(1800, 2000, new int[]{0, 800, 1800, 800}, true, false));
        // flat separating hinge: the larger pane wins
        assertArrayEquals(new int[]{0, 800, 0, 0}, FoldMath.avoidFoldInsets(1800, 2000, new int[]{0, 760, 1800, 800}, false, true));
        assertArrayEquals(new int[]{1000, 0, 0, 0}, FoldMath.avoidFoldInsets(1800, 2000, new int[]{600, 0, 1000, 2000}, false, true));
    }

    @Test
    public void flexVideoBottom() {
        assertEquals(1000, FoldMath.flexVideoBottom(2000, 1800, new int[]{0, 1000, 1800, 1000}, true));
        assertEquals(0, FoldMath.flexVideoBottom(2000, 1800, new int[]{0, 1000, 1800, 1000}, false));
        assertEquals(0, FoldMath.flexVideoBottom(2000, 1800, new int[]{900, 0, 900, 2000}, true));
    }

    @Test
    public void cutoutInsetsByNearestEdge() {
        int[] in = FoldMath.cutoutInsets(720, 748, Arrays.asList(
                new int[]{100, 0, 200, 60},     // top
                new int[]{0, 300, 40, 380},     // left
                new int[]{300, 700, 400, 748})); // bottom
        assertArrayEquals(new int[]{40, 60, 0, 48}, in);
        assertArrayEquals(new int[4], FoldMath.cutoutInsets(720, 748, Collections.emptyList()));
        assertArrayEquals(new int[4], FoldMath.cutoutInsets(720, 748, null));
    }

    @Test
    public void railPaneSplitBar() {
        assertEquals(72, FoldMath.railWidthDp(673));
        assertEquals(88, FoldMath.railWidthDp(900));
        assertEquals(Math.round(2208 * 0.4f), FoldMath.sidePaneWidth(2208, 2.625f));
        assertEquals(Math.round(320 * 2f), FoldMath.sidePaneWidth(1400, 2f));
        assertEquals(500, FoldMath.sidePaneWidth(1000, 2f)); // never more than half
        assertEquals(380, FoldMath.splitListWidth(1000, 0));
        assertEquals(450, FoldMath.splitListWidth(1000, 900));
        assertEquals(300, FoldMath.splitListWidth(1000, 300));
        assertEquals(105, FoldMath.compactBarHeight(140, 2f));
        assertEquals(80, FoldMath.compactBarHeight(80, 2f));
    }

    @Test
    public void marginSides() {
        assertEquals(-1, FoldMath.marginSide(10, 1000, 100, 100));
        assertEquals(1, FoldMath.marginSide(950, 1000, 100, 100));
        assertEquals(0, FoldMath.marginSide(500, 1000, 100, 100));
        assertEquals(0, FoldMath.marginSide(10, 1000, 0, 0));
    }

    @Test
    public void foldChanges() {
        assertTrue(FoldMath.isFoldChange(411, 891, 673, 841));  // unfold
        assertTrue(FoldMath.isFoldChange(673, 841, 411, 891));  // fold
        assertTrue(FoldMath.isFoldChange(411, 891, 306, 360));  // flip closed
        assertFalse(FoldMath.isFoldChange(411, 891, 411, 860)); // keyboard / bars
        assertFalse(FoldMath.isFoldChange(0, 0, 673, 841));
    }

    @Test
    public void portraitLocks() {
        for (int o : new int[]{1, 5, 7, 12, 14}) assertTrue(FoldMath.isPortraitLock(o));
        for (int o : new int[]{-1, 0, 2, 4, 10, 13}) assertFalse(FoldMath.isPortraitLock(o));
    }

    @Test
    public void neighbourShift() {
        assertEquals(150f - 20f, FoldMath.neighbourShift(1000, 200, 0.7f, -1), 0.01f);
        assertEquals(20f - 150f, FoldMath.neighbourShift(1000, 200, 0.7f, 1), 0.01f);
        assertEquals(0f, FoldMath.neighbourShift(1000, 200, 0.7f, 0), 0f);
    }
}
