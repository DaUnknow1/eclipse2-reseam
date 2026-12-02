package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import java.lang.reflect.Method;

/**
 * foldable_gestures: taps in the empty side margins next to a centred column. On a list (feed,
 * Messages) a tap on the right scrolls one page down and on the left one page up; next to a
 * story it goes to the next / previous story (a tap forwarded to the story's own tap zones); next
 * to Reels it moves to the next / previous reel. Only taps are handled, so swipes and long
 * presses in the margins still reach Instagram.
 */
final class SideTaps implements View.OnTouchListener {
    static final int LIST = 0, STORY = 1, REELS = 2;

    private final int kind;
    private final View target;
    private float downX, downY;
    private long downAt;
    private boolean tracking;

    private SideTaps(int kind, View target) {
        this.kind = kind;
        this.target = target;
    }

    static SideTaps forList(View list) {
        return new SideTaps(LIST, list);
    }

    static SideTaps forMedia(View pager, boolean story) {
        return new SideTaps(story ? STORY : REELS, pager);
    }

    @Override
    public boolean onTouch(View v, MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                int side = side(v, ev.getX());
                tracking = side != 0;
                downX = ev.getX();
                downY = ev.getY();
                downAt = SystemClock.uptimeMillis();
                // a list only receives the rest of the gesture if it handles the down itself,
                // so don't consume it there; on the media parent nothing else wants the margin.
                return tracking && kind != LIST;
            }
            case MotionEvent.ACTION_MOVE:
                if (tracking) {
                    int slop = ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
                    if (Math.abs(ev.getX() - downX) > slop || Math.abs(ev.getY() - downY) > slop) tracking = false;
                }
                return false;
            case MotionEvent.ACTION_UP: {
                boolean tap = tracking && SystemClock.uptimeMillis() - downAt < ViewConfiguration.getLongPressTimeout();
                tracking = false;
                if (!tap) return false;
                int side = side(v, downX);
                if (side == 0) return false;
                act(v, side > 0);
                return kind != LIST;
            }
            case MotionEvent.ACTION_CANCEL:
                tracking = false;
                return false;
            default:
                return false;
        }
    }

    /** -1 left margin, +1 right margin, 0 inside the column. */
    private int side(View v, float x) {
        if (kind == LIST) return FoldMath.marginSide(x, v.getWidth(), v.getPaddingLeft(), v.getPaddingRight());
        int[] a = new int[2], b = new int[2];
        v.getLocationInWindow(a);
        target.getLocationInWindow(b);
        int left = b[0] - a[0], right = v.getWidth() - (left + target.getWidth());
        return FoldMath.marginSide(x, v.getWidth(), left, right);
    }

    private void act(View v, boolean forward) {
        switch (kind) {
            case LIST:
                scrollList(target, forward);
                break;
            case STORY:
                tapStory(forward);
                break;
            default:
                if (!pageReels(target, forward)) scrollList(innerRecycler(target), forward);
        }
    }

    static void scrollList(View list, boolean forward) {
        if (list == null) return;
        int dy = (int) (list.getHeight() * 0.8f) * (forward ? 1 : -1);
        try {
            Method smooth = list.getClass().getMethod("smoothScrollBy", int.class, int.class);
            smooth.invoke(list, 0, dy);
        } catch (Throwable t) {
            list.scrollBy(0, dy);
        }
    }

    /** Stories advance on a tap in the right part of the media and go back on the left. */
    private void tapStory(boolean forward) {
        int w = target.getWidth(), h = target.getHeight();
        if (w <= 0 || h <= 0) return;
        float x = forward ? w * 0.9f : w * 0.1f, y = h * 0.5f;
        long t = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_UP, x, y, 0);
        try {
            target.dispatchTouchEvent(down);
            target.dispatchTouchEvent(up);
        } finally {
            down.recycle();
            up.recycle();
        }
    }

    /** ViewPager2-style getCurrentItem/setCurrentItem(int, boolean); public androidx names. */
    static boolean pageReels(View pager, boolean forward) {
        try {
            Method get = pager.getClass().getMethod("getCurrentItem");
            Method set = pager.getClass().getMethod("setCurrentItem", int.class, boolean.class);
            int cur = (Integer) get.invoke(pager);
            int next = Math.max(0, cur + (forward ? 1 : -1));
            if (next != cur) set.invoke(pager, next, true);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static View innerRecycler(View v) {
        if (v == null) return null;
        for (Class<?> c = v.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
            if (c.getName().endsWith("RecyclerView")) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = innerRecycler(g.getChildAt(i));
                if (f != null) return f;
            }
        }
        return null;
    }
}
