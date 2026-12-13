package io.github.somilkhan.instaeclipse2.ui.glass;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;

/**
 * Glass-only press scale (prototype {@code :active { transform: scale(.97) }}).
 * Glass rows/cards/pills only; never attached in Material mode. The listener
 * returns false so the view's own click handling is untouched.
 *
 * <p>Scale factor 0.97 is a unitless press factor, not a dimension. Animations
 * are skipped when screen animations are off or reduced motion is on.</p>
 */
public final class GlassPress {
    private GlassPress() { }

    /** Press scale for rows/cards/pills (prototype {@code .feat-card:active}). */
    public static final float SCALE = 0.97f;
    /** Slightly shallower press for KPI cards (prototype KPI press). */
    public static final float SCALE_KPI = 0.985f;

    @SuppressLint("ClickableViewAccessibility")
    public static void attach(View view, float scale) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    press(v, scale);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    release(v);
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    public static void attach(View view) {
        attach(view, SCALE);
    }

    private static boolean animationsOn(View v) {
        return Appearance.screenAnimations(v.getContext()) && !Motion.reduceMotion();
    }

    private static void press(View v, float scale) {
        if (!animationsOn(v)) return;
        v.animate().cancel();
        // Prototype :active transform .18s var(--spring); --spring maps to
        // POWER3_OUT per the token map.
        v.animate().scaleX(scale).scaleY(scale)
                .setInterpolator(Motion.POWER3_OUT)
                .setDuration(Motion.scaledDuration(180)).start();
    }

    private static void release(View v) {
        if (!animationsOn(v)) {
            cancel(v);
            return;
        }
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f)
                .setInterpolator(Motion.POWER3_OUT)
                .setDuration(Motion.scaledDuration(180)).start();
    }

    /** Cancels any in-flight press animation and resets the view to its rest state. */
    public static void cancel(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.setAlpha(1f);
        v.setTranslationX(0f);
        v.setTranslationY(0f);
    }
}
