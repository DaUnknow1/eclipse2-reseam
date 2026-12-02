package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.view.View;
import android.view.ViewGroup;

/**
 * foldable_story_neighbours: the story pager keeps the previous and next reel pages attached as
 * children laid out one pager-width to the left / right. With clipping off they would be drawn
 * edge to edge in the side bars; this moves them in so they peek next to the column, smaller and
 * dimmed, like a carousel. Only applied while the pager is settled so swipe animations are left
 * alone.
 */
final class Neighbours {
    private Neighbours() {}

    static final float SCALE = 0.85f, ALPHA = 0.55f;

    /** True while no page is mid-swipe (the current page sits exactly at the pager's origin). */
    static boolean settled(ViewGroup pager) {
        for (int i = 0; i < pager.getChildCount(); i++) {
            View c = pager.getChildAt(i);
            float x = c.getLeft() + c.getTranslationX() - pager.getScrollX();
            if (Math.abs(x) < 2f) return true;
        }
        return false;
    }

    static void apply(ViewGroup pager, int sideMargin, ViewEdits e) {
        int w = pager.getWidth();
        if (w <= 0) return;
        for (int i = 0; i < pager.getChildCount(); i++) {
            View c = pager.getChildAt(i);
            float x = c.getLeft() - pager.getScrollX(); // untransformed position relative to the pager
            int dir = x <= -w / 2f ? -1 : x >= w / 2f ? 1 : 0;
            if (dir == 0 || Math.abs(x) > w * 1.5f) continue;
            float tx = FoldMath.neighbourShift(w, sideMargin, SCALE, dir);
            e.transform(c, tx, SCALE, ALPHA);
        }
    }
}
