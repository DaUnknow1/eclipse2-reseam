package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Reversible edits to Instagram's views. A rule calls {@link #begin}, edits the views it wants
 * (the original values are saved the first time a view is touched), then {@link #end}: every view
 * the rule touched last time but not this time gets its original values back. So unfolding,
 * folding or switching a feature off always restores Instagram's own layout.
 *
 * <p>Setters only write when the value differs, so re-applying a rule on every layout pass does
 * not cause another layout pass.
 */
final class ViewEdits {

    private static final class Saved {
        int pl, pt, pr, pb;
        boolean vertPad;
        /** Which properties this rule changed; only those are restored. */
        boolean fPad, fMargin, fSize, fGravity, fWeight, fOrient, fVis, fAlpha, fTransform, fBg, fClip;
        boolean hasMargins;
        int ml, mt, mr, mb;
        int width, height;
        int gravity = Integer.MIN_VALUE;
        float weight = Float.NaN;
        int orientation = -1;
        int visibility;
        float alpha, scaleX, scaleY, translationX, rotationY;
        Drawable background;
        int bgAlpha = -1;
        boolean clipChildren = true, clipToPadding = true, isGroup;
        View.OnTouchListener touch;
        boolean touchSet;
    }

    private final Map<String, WeakHashMap<View, Saved>> byRule = new HashMap<>();
    private String rule;
    private WeakHashMap<View, Boolean> touchedNow;

    void begin(String rule) {
        this.rule = rule;
        this.touchedNow = new WeakHashMap<>();
    }

    /** Restores every view of the current rule that was not touched since {@link #begin}. */
    void end() {
        WeakHashMap<View, Saved> saved = byRule.get(rule);
        if (saved != null) {
            for (Iterator<Map.Entry<View, Saved>> it = saved.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<View, Saved> e = it.next();
                if (e.getKey() == null || touchedNow.containsKey(e.getKey())) continue;
                restore(e.getKey(), e.getValue());
                it.remove();
            }
        }
        rule = null;
        touchedNow = null;
    }

    /** Restores everything (all rules), e.g. when the activity is destroyed or posture ends. */
    void restoreAll() {
        for (WeakHashMap<View, Saved> m : byRule.values()) {
            for (Map.Entry<View, Saved> e : new ArrayList<>(m.entrySet())) {
                if (e.getKey() != null) restore(e.getKey(), e.getValue());
            }
            m.clear();
        }
    }

    private Saved touch(View v) {
        touchedNow.put(v, Boolean.TRUE);
        WeakHashMap<View, Saved> saved = byRule.get(rule);
        if (saved == null) { saved = new WeakHashMap<>(); byRule.put(rule, saved); }
        Saved s = saved.get(v);
        if (s != null) return s;
        s = new Saved();
        s.pl = v.getPaddingLeft(); s.pt = v.getPaddingTop(); s.pr = v.getPaddingRight(); s.pb = v.getPaddingBottom();
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp != null) { s.width = lp.width; s.height = lp.height; }
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) lp;
            s.hasMargins = true;
            s.ml = m.leftMargin; s.mt = m.topMargin; s.mr = m.rightMargin; s.mb = m.bottomMargin;
        }
        if (lp instanceof FrameLayout.LayoutParams) s.gravity = ((FrameLayout.LayoutParams) lp).gravity;
        if (lp instanceof LinearLayout.LayoutParams) s.weight = ((LinearLayout.LayoutParams) lp).weight;
        if (v instanceof LinearLayout) s.orientation = ((LinearLayout) v).getOrientation();
        s.visibility = v.getVisibility();
        s.alpha = v.getAlpha(); s.scaleX = v.getScaleX(); s.scaleY = v.getScaleY();
        s.translationX = v.getTranslationX(); s.rotationY = v.getRotationY();
        s.background = v.getBackground();
        if (v instanceof ViewGroup) {
            s.isGroup = true;
            s.clipChildren = ((ViewGroup) v).getClipChildren();
            s.clipToPadding = ((ViewGroup) v).getClipToPadding();
        }
        saved.put(v, s);
        return s;
    }

    private void restore(View v, Saved s) {
        if (s.fPad) {
            int t = s.vertPad ? s.pt : v.getPaddingTop(), b = s.vertPad ? s.pb : v.getPaddingBottom();
            if (v.getPaddingLeft() != s.pl || v.getPaddingTop() != t || v.getPaddingRight() != s.pr || v.getPaddingBottom() != b) {
                v.setPadding(s.pl, t, s.pr, b);
            }
        }
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp != null) {
            boolean changed = false;
            if (s.fSize) {
                changed = lp.width != s.width || lp.height != s.height;
                lp.width = s.width; lp.height = s.height;
            }
            if (s.fMargin && s.hasMargins && lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) lp;
                changed |= m.leftMargin != s.ml || m.topMargin != s.mt || m.rightMargin != s.mr || m.bottomMargin != s.mb;
                m.leftMargin = s.ml; m.topMargin = s.mt; m.rightMargin = s.mr; m.bottomMargin = s.mb;
                // FrameLayout/ConstraintLayout resolve start/end margins first; keep them in sync
                m.setMarginStart(s.ml); m.setMarginEnd(s.mr);
            }
            if (s.fGravity && s.gravity != Integer.MIN_VALUE && lp instanceof FrameLayout.LayoutParams) {
                changed |= ((FrameLayout.LayoutParams) lp).gravity != s.gravity;
                ((FrameLayout.LayoutParams) lp).gravity = s.gravity;
            }
            if (s.fWeight && !Float.isNaN(s.weight) && lp instanceof LinearLayout.LayoutParams) {
                changed |= ((LinearLayout.LayoutParams) lp).weight != s.weight;
                ((LinearLayout.LayoutParams) lp).weight = s.weight;
            }
            if (changed) v.setLayoutParams(lp);
        }
        if (s.fOrient && s.orientation >= 0 && v instanceof LinearLayout && ((LinearLayout) v).getOrientation() != s.orientation) {
            ((LinearLayout) v).setOrientation(s.orientation);
            ((LinearLayout) v).setGravity(Gravity.NO_GRAVITY);
        }
        if (s.fVis && v.getVisibility() != s.visibility) v.setVisibility(s.visibility);
        if (s.fAlpha || s.fTransform) v.setAlpha(s.alpha);
        if (s.fTransform) {
            v.setScaleX(s.scaleX); v.setScaleY(s.scaleY);
            v.setTranslationX(s.translationX); v.setRotationY(s.rotationY);
        }
        if (s.fBg) {
            if (v.getBackground() != s.background) v.setBackground(s.background);
            if (s.bgAlpha >= 0 && s.background != null) s.background.setAlpha(s.bgAlpha);
        }
        if (s.fClip && s.isGroup) {
            ((ViewGroup) v).setClipChildren(s.clipChildren);
            ((ViewGroup) v).setClipToPadding(s.clipToPadding);
        }
        if (s.touchSet) v.setOnTouchListener(s.touch);
    }

    // ---- setters ----

    void padding(View v, int l, int t, int r, int b) {
        Saved s = touch(v);
        s.fPad = true;
        if (t != v.getPaddingTop() || b != v.getPaddingBottom()) s.vertPad = true;
        if (v.getPaddingLeft() != l || v.getPaddingTop() != t || v.getPaddingRight() != r || v.getPaddingBottom() != b) {
            v.setPadding(l, t, r, b);
        }
    }

    /** Side padding only; top/bottom keep the values the view had before any edit. */
    void sidePadding(View v, int l, int r) {
        padding(v, l, v.getPaddingTop(), r, v.getPaddingBottom());
    }

    /** Original padding of a touched view, {l,t,r,b}. */
    int[] originalPadding(View v) {
        Saved s = touch(v);
        return new int[]{s.pl, s.pt, s.pr, s.pb};
    }

    /** Original margins of a touched view, {l,t,r,b} (zeros when it has none). */
    int[] originalMargins(View v) {
        Saved s = touch(v);
        return new int[]{s.ml, s.mt, s.mr, s.mb};
    }

    int originalHeight(View v) {
        return touch(v).height;
    }

    void margins(View v, int l, int t, int r, int b) {
        touch(v).fMargin = true;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) return;
        ViewGroup.MarginLayoutParams m = (ViewGroup.MarginLayoutParams) lp;
        if (m.leftMargin == l && m.topMargin == t && m.rightMargin == r && m.bottomMargin == b
                && m.getMarginStart() == l && m.getMarginEnd() == r) return;
        m.leftMargin = l; m.topMargin = t; m.rightMargin = r; m.bottomMargin = b;
        m.setMarginStart(l); m.setMarginEnd(r);
        v.setLayoutParams(m);
    }

    void size(View v, int width, int height) {
        touch(v).fSize = true;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (lp == null || (lp.width == width && lp.height == height)) return;
        lp.width = width; lp.height = height;
        v.setLayoutParams(lp);
    }

    void frameGravity(View v, int gravity) {
        touch(v).fGravity = true;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (!(lp instanceof FrameLayout.LayoutParams) || ((FrameLayout.LayoutParams) lp).gravity == gravity) return;
        ((FrameLayout.LayoutParams) lp).gravity = gravity;
        v.setLayoutParams(lp);
    }

    void weight(View v, float weight) {
        touch(v).fWeight = true;
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        if (!(lp instanceof LinearLayout.LayoutParams) || ((LinearLayout.LayoutParams) lp).weight == weight) return;
        ((LinearLayout.LayoutParams) lp).weight = weight;
        v.setLayoutParams(lp);
    }

    void orientation(LinearLayout v, int orientation) {
        touch(v).fOrient = true;
        if (v.getOrientation() != orientation) {
            v.setOrientation(orientation);
            v.setGravity(orientation == LinearLayout.VERTICAL ? Gravity.CENTER_VERTICAL : Gravity.NO_GRAVITY);
        }
    }

    void visibility(View v, int visibility) {
        touch(v).fVis = true;
        if (v.getVisibility() != visibility) v.setVisibility(visibility);
    }

    void alpha(View v, float a) {
        touch(v).fAlpha = true;
        if (v.getAlpha() != a) v.setAlpha(a);
    }

    void transform(View v, float tx, float scale, float alpha) {
        touch(v).fTransform = true;
        if (v.getTranslationX() != tx) v.setTranslationX(tx);
        if (v.getRotationY() != 0f) v.setRotationY(0f);
        if (v.getScaleX() != scale) { v.setScaleX(scale); v.setScaleY(scale); }
        if (v.getAlpha() != alpha) v.setAlpha(alpha);
    }

    void background(View v, Drawable d) {
        touch(v).fBg = true;
        if (v.getBackground() != d) v.setBackground(d);
    }

    /** Background alpha on a mutated copy, so Instagram's shared drawable stays opaque elsewhere. */
    void backgroundAlpha(View v, int alpha) {
        Saved s = touch(v);
        s.fBg = true;
        Drawable d = v.getBackground();
        if (d == null) return;
        if (s.bgAlpha < 0) {
            s.bgAlpha = 255;
            d = d.mutate();
            if (d != v.getBackground()) v.setBackground(d);
        }
        if (d.getAlpha() != alpha) d.setAlpha(alpha);
    }

    void clip(ViewGroup v, boolean clipChildren, boolean clipToPadding) {
        touch(v).fClip = true;
        if (v.getClipChildren() != clipChildren) v.setClipChildren(clipChildren);
        if (v.getClipToPadding() != clipToPadding) v.setClipToPadding(clipToPadding);
    }

    /** Sets a touch listener; the view's previous listener (unknown, so null) is put back on restore. */
    void touchListener(View v, View.OnTouchListener l) {
        Saved s = touch(v);
        if (!s.touchSet) {
            s.touchSet = true;
            s.touch = null;
            v.setOnTouchListener(l);
        }
    }
}
