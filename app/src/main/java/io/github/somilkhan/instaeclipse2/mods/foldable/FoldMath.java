package io.github.somilkhan.instaeclipse2.mods.foldable;

import java.util.List;

/**
 * Pure layout math of the Foldable batch (no Android types, unit-tested in FoldMathTest).
 * Rectangles are {@code int[]{left, top, right, bottom}} in pixels; insets are
 * {@code int[]{left, top, right, bottom}} too.
 */
public final class FoldMath {
    private FoldMath() {}

    /** Window width classes, same breakpoints as Android's window size classes. */
    public static final int COMPACT = 0, MEDIUM = 1, EXPANDED = 2;

    /** Column position (foldable_inner_layout choice index). */
    public static final int POS_CENTER = 0, POS_START = 1, POS_END = 2;

    public static int widthClass(int widthDp) {
        if (widthDp >= 840) return EXPANDED;
        if (widthDp >= 600) return MEDIUM;
        return COMPACT;
    }

    /** True on an unfolded inner screen or tablet-sized window (600dp and wider). */
    public static boolean isWide(int widthDp) {
        return widthClass(widthDp) != COMPACT;
    }

    /**
     * Large window: 600dp+ wide and at least 480dp in the short direction, so a normal phone
     * turned to landscape (about 360-430dp tall) is never treated as an unfolded screen.
     */
    public static boolean isWideWindow(int widthDp, int heightDp) {
        return isWide(widthDp) && Math.min(widthDp, heightDp) >= 480;
    }

    /**
     * A flip phone's cover screen: a small, nearly square window. Normal phones are much taller
     * than wide (aspect about 2), so they never match; a split-screen half on a normal phone is
     * excluded by the caller (multi-window).
     */
    public static boolean isCoverScreen(int widthDp, int heightDp) {
        if (widthDp <= 0 || heightDp <= 0) return false;
        int lo = Math.min(widthDp, heightDp), hi = Math.max(widthDp, heightDp);
        return hi < 600 && lo >= 160 && hi * 100 <= lo * 135;
    }

    /**
     * Side padding {left, right} that keeps a column at most {@code maxPx} wide inside
     * {@code containerPx}, at the given position. No padding when the container already fits.
     */
    public static int[] columnPadding(int containerPx, int maxPx, int position) {
        if (containerPx <= 0 || maxPx <= 0 || containerPx <= maxPx) return new int[]{0, 0};
        int spare = containerPx - maxPx;
        switch (position) {
            case POS_START: return new int[]{0, spare};
            case POS_END: return new int[]{spare, 0};
            default: return new int[]{spare / 2, spare - spare / 2};
        }
    }

    /**
     * Widest column in which a post of {@code ratioH/ratioW} (4:5 is the tallest feed ratio)
     * still fits on screen with {@code chromePx} of header and buttons around it.
     */
    public static int fitTallWidth(int availHeightPx, int chromePx, int ratioW, int ratioH) {
        if (ratioW <= 0 || ratioH <= 0) return Integer.MAX_VALUE;
        int media = availHeightPx - Math.max(0, chromePx);
        if (media <= 0) return Integer.MAX_VALUE;
        return (int) ((long) media * ratioW / ratioH);
    }

    /** Column width to use: the smaller of the user's cap and the fit-tall limit (0 = no cap). */
    public static int capWidth(int capPx, int fitTallPx) {
        int c = capPx > 0 ? capPx : Integer.MAX_VALUE;
        int f = fitTallPx > 0 ? fitTallPx : Integer.MAX_VALUE;
        int w = Math.min(c, f);
        return w == Integer.MAX_VALUE ? 0 : w;
    }

    /**
     * Rectangle of a {@code mw:mh} media box fitted (whole media visible) and centered inside a
     * {@code cw x ch} container.
     */
    public static int[] fitBox(int cw, int ch, int mw, int mh) {
        if (cw <= 0 || ch <= 0 || mw <= 0 || mh <= 0) return new int[]{0, 0, Math.max(cw, 0), Math.max(ch, 0)};
        long wForH = (long) ch * mw / mh;
        int w, h;
        if (wForH <= cw) { w = (int) wForH; h = ch; }
        else { w = cw; h = (int) ((long) cw * mh / mw); }
        int l = (cw - w) / 2, t = (ch - h) / 2;
        return new int[]{l, t, l + w, t + h};
    }

    /** Side margin of a 9:16 column inside a container (0 when the container is not wider). */
    public static int portraitColumnMargin(int cw, int ch) {
        int[] box = fitBox(cw, ch, 9, 16);
        return box[0];
    }

    /** Fold orientation of a hinge rectangle: true if it runs left to right. */
    public static boolean isHorizontalFold(int[] fold, int windowW, int windowH) {
        if (fold == null) return false;
        int w = fold[2] - fold[0], h = fold[3] - fold[1];
        if (w != h) return w > h;
        // a zero-width fold line: decide by which window edge it spans
        return fold[0] <= 0 && fold[2] >= windowW;
    }

    /**
     * Insets that keep content off the fold (foldable_flex_avoid_fold).
     * <ul>
     *   <li>Half-open with a horizontal fold (tabletop / flex mode): everything in the top half
     *       (the upright screen), also when the fold is exactly in the middle.</li>
     *   <li>Half-open with a vertical fold (book mode), or a physical separating hinge: content
     *       in the larger pane (the top / left one on a tie).</li>
     *   <li>Flat with a plain fold line: nothing to avoid.</li>
     *   <li>A fold that leaves less than a quarter of the window on one side is not really in
     *       this window (multi-window, or a fold at the very edge): nothing to avoid.</li>
     * </ul>
     * {@code fold} is in window coordinates; returns null when there is nothing to do.
     */
    public static int[] avoidFoldInsets(int windowW, int windowH, int[] fold, boolean halfOpened, boolean separating) {
        if (fold == null || windowW <= 0 || windowH <= 0) return null;
        if (!halfOpened && !separating) return null;
        if (isHorizontalFold(fold, windowW, windowH)) {
            int topPane = clamp(fold[1], 0, windowH), bottomPane = windowH - clamp(fold[3], 0, windowH);
            if (topPane < windowH * 0.25 || bottomPane < windowH * 0.25) return null;
            if (halfOpened || topPane >= bottomPane) return new int[]{0, 0, 0, bottomPane};
            return new int[]{0, windowH - bottomPane, 0, 0};
        }
        int leftPane = clamp(fold[0], 0, windowW), rightPane = windowW - clamp(fold[2], 0, windowW);
        if (leftPane < windowW * 0.25 || rightPane < windowW * 0.25) return null;
        return leftPane >= rightPane ? new int[]{0, 0, rightPane, 0} : new int[]{windowW - rightPane, 0, 0, 0};
    }

    /**
     * Bottom inset that puts a video above a horizontal fold in tabletop posture
     * (foldable_flex_video); 0 when not half-open with a horizontal fold in a useful place.
     */
    public static int flexVideoBottom(int windowH, int windowW, int[] fold, boolean halfOpened) {
        if (!halfOpened || fold == null || !isHorizontalFold(fold, windowW, windowH)) return 0;
        int top = clamp(fold[1], 0, windowH);
        return top >= windowH * 0.25 ? windowH - top : 0;
    }

    /**
     * Smallest edge insets that keep content clear of each cut-out rectangle (cover-screen
     * cameras on flip phones). Each rectangle is cleared from the window edge it is nearest to.
     */
    public static int[] cutoutInsets(int windowW, int windowH, List<int[]> cutouts) {
        int[] in = new int[4];
        if (cutouts == null) return in;
        for (int[] r : cutouts) {
            if (r == null || r[2] <= r[0] || r[3] <= r[1]) continue;
            int dl = r[0], dt = r[1], dr = windowW - r[2], db = windowH - r[3];
            int min = Math.min(Math.min(dl, dt), Math.min(dr, db));
            if (min == dt) in[1] = Math.max(in[1], clamp(r[3], 0, windowH));
            else if (min == db) in[3] = Math.max(in[3], clamp(windowH - r[1], 0, windowH));
            else if (min == dl) in[0] = Math.max(in[0], clamp(r[2], 0, windowW));
            else in[2] = Math.max(in[2], clamp(windowW - r[0], 0, windowW));
        }
        return in;
    }

    /** Navigation rail width in dp for a window width (wider rail on expanded windows). */
    public static int railWidthDp(int widthDp) {
        return widthClass(widthDp) == EXPANDED ? 88 : 72;
    }

    /** Width of the comments side pane: 40% of the window, kept between 320dp and 480dp. */
    public static int sidePaneWidth(int windowPx, float density) {
        int min = Math.round(320 * density), max = Math.round(480 * density);
        int w = Math.round(windowPx * 0.4f);
        w = Math.max(min, Math.min(max, w));
        return Math.min(w, windowPx / 2);
    }

    /** Width of the inbox list in the side-by-side Messages layout: the user's list width, at most 45%. */
    public static int splitListWidth(int windowPx, int listPx) {
        int w = listPx > 0 ? listPx : Math.round(windowPx * 0.38f);
        return Math.max(0, Math.min(w, Math.round(windowPx * 0.45f)));
    }

    /** Height of the compact cover-screen bar: 75% of the normal height, never below 40dp. */
    public static int compactBarHeight(int normalPx, float density) {
        int min = Math.round(40 * density);
        return Math.max(min, Math.round(normalPx * 0.75f));
    }

    /**
     * Which side of a column a tap landed in: -1 left margin, +1 right margin, 0 inside the
     * column (or no margins).
     */
    public static int marginSide(float x, int width, int padLeft, int padRight) {
        if (padLeft > 0 && x < padLeft) return -1;
        if (padRight > 0 && x > width - padRight) return 1;
        return 0;
    }

    /** True if two window sizes differ enough to be a fold/unfold rather than a small resize. */
    public static boolean isFoldChange(int oldWDp, int oldHDp, int newWDp, int newHDp) {
        if (oldWDp <= 0 || oldHDp <= 0) return false;
        boolean classChanged = widthClass(oldWDp) != widthClass(newWDp)
                || isCoverScreen(oldWDp, oldHDp) != isCoverScreen(newWDp, newHDp);
        return classChanged || Math.abs(oldWDp - newWDp) >= 120;
    }

    /** True when {@code orientation} is a request that pins Instagram to portrait. */
    public static boolean isPortraitLock(int orientation) {
        // SCREEN_ORIENTATION_PORTRAIT 1, SENSOR_PORTRAIT 7, USER_PORTRAIT 12, LOCKED 14, NOSENSOR 5
        return orientation == 1 || orientation == 7 || orientation == 12 || orientation == 14 || orientation == 5;
    }

    /**
     * Horizontal shift of a neighbouring pager page (dir -1 previous, +1 next) scaled by
     * {@code scale} around its centre, so its inner edge sits a small gap outside the centred
     * column (a tenth of the side margin).
     */
    public static float neighbourShift(int pagerW, int sideMargin, float scale, int dir) {
        if (dir == 0 || pagerW <= 0) return 0f;
        float shrink = pagerW * (1f - scale) / 2f;
        float gap = Math.max(0, sideMargin) / 10f;
        return dir < 0 ? shrink - gap : gap - shrink;
    }

    /**
     * Centre-crop box: rectangle (l, t, r, b) relative to a {@code cw}x{@code ch} container where
     * content of size {@code bw}x{@code bh} is drawn so it covers the container completely.
     */
    public static int[] coverBox(int cw, int ch, int bw, int bh) {
        if (cw <= 0 || ch <= 0 || bw <= 0 || bh <= 0) return new int[]{0, 0, Math.max(cw, 0), Math.max(ch, 0)};
        float scale = Math.max(cw / (float) bw, ch / (float) bh);
        int w = Math.round(bw * scale), h = Math.round(bh * scale);
        int l = (cw - w) / 2, t = (ch - h) / 2;
        return new int[]{l, t, l + w, t + h};
    }

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
