package io.github.somilkhan.instaeclipse2.ui.glass;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Glass-only segmented control (prototype {@code .segmented} + {@code .seg-thumb}).
 * Track: {@code ieGlassFillRaised} capsule; sliding thumb: {@code ieGlassFill}
 * capsule at 2dp elevation; selected label {@code ieOnSurface} 600, unselected
 * {@code ieOnSurfaceVariant} 500. Thumb slides with {@link Motion#EMPHASIZED}
 * over {@link Motion#scaledDuration(long)} 450ms, and snaps instantly when
 * screen animations are off or reduced motion is on. RTL-aware: the thumb
 * position is taken from the selected button's laid-out left edge, so mirrored
 * layouts place it correctly. Callers must gate construction on Glass mode.
 *
 * <p>The control is a {@link LinearLayout} whose single child is the track
 * {@link FrameLayout} holding the thumb view and the button row.</p>
 *
 * <p>Label colours crossfade over 300ms on a selection change (prototype
 * {@code .segmented button { transition:color .3s }}); the weight change
 * snaps, as in the prototype (only colour is transitioned there). The
 * crossfade animator is cancelled and replaced on a re-select and on detach,
 * and the final colours are always set directly, so state never depends on
 * an animation finishing.</p>
 */
public class GlassSegmentedControl extends LinearLayout {

    public interface OnSelectedListener {
        void onSelected(int index);
    }

    private final FrameLayout track;
    private final LinearLayout buttonRow;
    private final View thumb;
    private final TextView[] buttons;
    private final GradientDrawable trackBg = new GradientDrawable();
    private final GradientDrawable thumbBg = new GradientDrawable();

    private int selected = 0;
    private ObjectAnimator thumbAnimator;
    private android.animation.ValueAnimator labelColorAnimator;
    private OnSelectedListener listener;

    public GlassSegmentedControl(@NonNull Context context, @NonNull String[] labels) {
        super(context);
        setOrientation(VERTICAL);
        int inset = getResources().getDimensionPixelSize(R.dimen.glass_segmented_thumb_inset);

        trackBg.setColor(Appearance.color(context, R.attr.ieGlassFillRaised));
        trackBg.setCornerRadius(Float.MAX_VALUE);
        track = new FrameLayout(context);
        track.setBackground(trackBg);
        LayoutParams trackLp = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addView(track, trackLp);

        thumbBg.setColor(Appearance.color(context, R.attr.ieGlassFill));
        thumbBg.setCornerRadius(Float.MAX_VALUE);
        thumb = new View(context);
        thumb.setBackground(thumbBg);
        float thumbElevation = getResources().getDimension(R.dimen.glass_segmented_elevation);
        thumb.setElevation(thumbElevation);
        // Keep the lift shadow, but seat the thumb below the labels: FrameLayout
        // sorts children by z (elevation + translationZ), so without this the
        // elevated thumb draws over the selected button and hides its text.
        thumb.setTranslationZ(-thumbElevation);
        FrameLayout.LayoutParams thumbLp = new FrameLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT);
        thumbLp.topMargin = inset;
        thumbLp.bottomMargin = inset;
        thumbLp.setMarginStart(inset);
        thumbLp.setMarginEnd(inset);
        track.addView(thumb, thumbLp);

        buttonRow = new LinearLayout(context);
        buttonRow.setOrientation(HORIZONTAL);
        track.addView(buttonRow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buttons = new TextView[labels.length];
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground, ripple, true);
        int minHeight = getResources().getDimensionPixelSize(R.dimen.glass_segmented_height);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView b = new TextView(context);
            b.setText(labels[i]);
            b.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    getResources().getDimension(R.dimen.glass_segmented_text_size));
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(minHeight);
            b.setMaxLines(2);
            b.setEllipsize(android.text.TextUtils.TruncateAt.END);
            b.setClickable(true);
            b.setFocusable(true);
            if (ripple.resourceId != 0) b.setBackgroundResource(ripple.resourceId);
            b.setOnClickListener(v -> setSelected(index, true));
            buttons[i] = b;
            buttonRow.addView(b, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        applySelection(false);
    }

    public void setOnSelectedListener(@Nullable OnSelectedListener listener) {
        this.listener = listener;
    }

    public int getSelected() {
        return selected;
    }

    public void setSelected(int index, boolean animate) {
        if (index < 0 || index >= buttons.length) return;
        boolean changed = index != selected;
        selected = index;
        applySelection(animate);
        if (changed && listener != null) listener.onSelected(index);
    }

    private void applySelection(boolean animate) {
        Context ctx = getContext();
        boolean instant = !animate || !Appearance.screenAnimations(ctx)
                || Motion.reduceMotion();
        for (int i = 0; i < buttons.length; i++) {
            boolean sel = i == selected;
            buttons[i].setTypeface(Fonts.inter(ctx, sel ? 600 : 500));
            buttons[i].setSelected(sel);
        }
        if (instant) {
            cancelLabelColorAnimation();
            setLabelColors();
        } else {
            animateLabelColors();
        }
        positionThumb(animate);
    }

    /** Selected {@code ieOnSurface}, unselected {@code ieOnSurfaceVariant}. */
    private void setLabelColors() {
        Context ctx = getContext();
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setTextColor(Appearance.color(ctx, i == selected
                    ? R.attr.ieOnSurface : R.attr.ieOnSurfaceVariant));
        }
    }

    /** 300ms crossfade between the old and new label colours. */
    private void animateLabelColors() {
        // Capture the current (possibly mid-blend) colours BEFORE cancelling
        // the in-flight animator: its cancel callback snaps to the final
        // colours, which would make this crossfade a no-op if read after.
        final int[] from = new int[buttons.length];
        for (int i = 0; i < buttons.length; i++) {
            from[i] = buttons[i].getCurrentTextColor();
        }
        cancelLabelColorAnimation();
        final int[] to = new int[buttons.length];
        Context ctx = getContext();
        for (int i = 0; i < buttons.length; i++) {
            to[i] = Appearance.color(ctx, i == selected
                    ? R.attr.ieOnSurface : R.attr.ieOnSurfaceVariant);
        }
        android.animation.ValueAnimator animator =
                android.animation.ValueAnimator.ofFloat(0f, 1f);
        labelColorAnimator = animator;
        animator.setInterpolator(Motion.EMPHASIZED);
        animator.setDuration(Motion.scaledDuration(300));
        animator.addUpdateListener(va -> {
            float t = (Float) va.getAnimatedValue();
            for (int i = 0; i < buttons.length; i++) {
                buttons[i].setTextColor(androidx.core.graphics.ColorUtils.blendARGB(
                        from[i], to[i], t));
            }
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                setLabelColors();
                if (labelColorAnimator == animator) labelColorAnimator = null;
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                setLabelColors();
                if (labelColorAnimator == animator) labelColorAnimator = null;
            }
        });
        animator.start();
    }

    private void cancelLabelColorAnimation() {
        if (labelColorAnimator != null) {
            labelColorAnimator.cancel();
            labelColorAnimator = null;
        }
    }

    /** Moves the thumb over the selected button; no-op until the first layout. */
    private void positionThumb(boolean animate) {
        if (buttonRow.getWidth() == 0 || selected >= buttons.length) return;
        View target = buttons[selected];
        int inset = getResources().getDimensionPixelSize(R.dimen.glass_segmented_thumb_inset);
        int width = Math.max(0, target.getWidth() - inset * 2);
        ViewGroup.LayoutParams lp = thumb.getLayoutParams();
        if (lp.width != width) {
            lp.width = width;
            thumb.setLayoutParams(lp);
        }
        if (thumbAnimator != null) thumbAnimator.cancel();
        boolean instant = !animate || !Appearance.screenAnimations(getContext())
                || Motion.reduceMotion();
        // Thumb is laid out at the track's start edge (left margin = inset) with
        // width = button width - 2*inset, so translating by the button's left
        // edge seats it inset inside the selected button.
        float targetX = (float) target.getLeft();
        if (instant) {
            thumb.setTranslationX(targetX);
        } else {
            // Prototype .seg-thumb: transition:transform .45s var(--spring);
            // --spring maps to POWER3_OUT per the token map.
            thumbAnimator = ObjectAnimator.ofFloat(thumb, View.TRANSLATION_X,
                    thumb.getTranslationX(), targetX);
            thumbAnimator.setInterpolator(Motion.POWER3_OUT);
            thumbAnimator.setDuration(Motion.scaledDuration(450));
            thumbAnimator.start();
        }
        if (!instant) Motion.selectionTick(thumb);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (changed) positionThumb(false);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (thumbAnimator != null) {
            thumbAnimator.cancel();
            thumbAnimator = null;
        }
        cancelLabelColorAnimation();
        setLabelColors();
        // Reset the thumb to the selected button so a re-attach never shows it adrift.
        thumb.setTranslationX(0f);
        super.onDetachedFromWindow();
    }

    /** Re-reads palette colours (e.g. after a palette change) and re-seats the thumb. */
    public void refreshColors() {
        Context ctx = getContext();
        trackBg.setColor(Appearance.color(ctx, R.attr.ieGlassFillRaised));
        thumbBg.setColor(Appearance.color(ctx, R.attr.ieGlassFill));
        applySelection(false);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (TextView b : buttons) b.setEnabled(enabled);
        setAlpha(enabled ? 1f : 0.4f);
    }
}
