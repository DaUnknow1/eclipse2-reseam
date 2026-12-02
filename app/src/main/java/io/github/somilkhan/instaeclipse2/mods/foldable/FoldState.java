package io.github.somilkhan.instaeclipse2.mods.foldable;

/**
 * Snapshot of one activity window: size class, cover screen, fold posture. Pure value type built
 * by {@link WindowWatcher}; every layout rule reads only this, so rules are testable without a device.
 */
public final class FoldState {
    public final int widthDp, heightDp;
    public final int widthPx, heightPx;
    public final float density;
    public final boolean multiWindow;
    /** Fold/hinge rectangle in window coordinates, or null when the window has none. */
    public final int[] fold;
    public final boolean halfOpened;
    /** A physical hinge or a half-open fold: content should not straddle it. */
    public final boolean separating;

    public FoldState(int widthDp, int heightDp, int widthPx, int heightPx, float density,
                     boolean multiWindow, int[] fold, boolean halfOpened, boolean separating) {
        this.widthDp = widthDp;
        this.heightDp = heightDp;
        this.widthPx = widthPx;
        this.heightPx = heightPx;
        this.density = density <= 0 ? 1f : density;
        this.multiWindow = multiWindow;
        this.fold = fold;
        this.halfOpened = halfOpened;
        this.separating = separating;
    }

    /** Unfolded inner screen (or any 600dp+ window). */
    public boolean wide() {
        return FoldMath.isWideWindow(widthDp, heightDp);
    }

    /** Flip phone cover screen (small, nearly square, not a split-screen half). */
    public boolean cover() {
        return !multiWindow && FoldMath.isCoverScreen(widthDp, heightDp);
    }

    /** Half-open with a horizontal fold: tabletop / flex mode. */
    public boolean tabletop() {
        return halfOpened && fold != null && FoldMath.isHorizontalFold(fold, widthPx, heightPx);
    }

    /** True when any foldable rule could act on this window; false on a normal phone. */
    public boolean special() {
        return wide() || cover() || halfOpened || separating;
    }

    public int dp(int v) {
        return Math.round(v * density);
    }

    @Override public String toString() {
        return "FoldState{" + widthDp + "x" + heightDp + "dp, wide=" + wide() + ", cover=" + cover()
                + ", halfOpened=" + halfOpened + ", separating=" + separating
                + (fold != null ? ", fold=[" + fold[0] + "," + fold[1] + "," + fold[2] + "," + fold[3] + "]" : "") + "}";
    }
}
