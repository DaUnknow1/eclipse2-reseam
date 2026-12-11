package io.github.somilkhan.instaeclipse2.ui.glass;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Material 3 Expressive wavy linear progress (indeterminate), after the
 * reference specs: 40dp wavelength, 3dp amplitude, 4dp track with round
 * caps, two active segments on a 2000ms cycle, wave phase drifting at
 * 40dp/s. Colors come from the theme (colorPrimary active in Material,
 * ieOnSurface ink in Glass, colorSecondaryContainer track) so
 * palettes/dynamic color apply.
 * Animation respects reduced-motion / the screen-animations setting:
 * when off it draws one static wave segment and never animates.
 */
public class WavyProgressView extends View {

    private static final float WAVELENGTH_DP = 40f;
    private static final float AMPLITUDE_DP = 3f;
    private static final float TRACK_DP = 4f;
    private static final float TRACK_GAP_DP = 4f;
    private static final long CYCLE_MS = 2000L;

    private static final PathInterpolator HEAD_1 = new PathInterpolator(0.2f, 0f, 0f, 1f);
    private static final PathInterpolator TAIL_1 = new PathInterpolator(0.2f, 0f, 0.4f, 1f);
    private static final PathInterpolator HEAD_2 = new PathInterpolator(0f, 0f, 0.65f, 1f);
    private static final PathInterpolator TAIL_2 = new PathInterpolator(0.1f, 0f, 0.45f, 1f);

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float[][] segBuffer = new float[2][2];
    private final float density;
    private ValueAnimator animator;
    private boolean animating;

    public WavyProgressView(@NonNull Context context) {
        this(context, null);
    }

    public WavyProgressView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(TRACK_DP * density);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(Appearance.color(context,
                com.google.android.material.R.attr.colorSecondaryContainer));
        activePaint.setStyle(Paint.Style.STROKE);
        activePaint.setStrokeWidth(TRACK_DP * density);
        activePaint.setStrokeCap(Paint.Cap.ROUND);
        // Monochrome Glass: the active wave is ink (ieOnSurface) in Glass
        // mode; Material keeps the theme accent. The track stays the muted
        // secondary-container tone in both modes.
        activePaint.setColor(Appearance.color(context,
                Appearance.isMaterial3(context)
                        ? com.google.android.material.R.attr.colorPrimary
                        : R.attr.ieOnSurface));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int wantH = Math.round((TRACK_DP + AMPLITUDE_DP * 2 + 2) * density);
        int wantW = Math.round(160 * density);
        int w = resolveSize(wantW, widthMeasureSpec);
        int h = resolveSize(wantH, heightMeasureSpec);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        boolean animate = Appearance.screenAnimations(getContext()) && !Motion.reduceMotion();
        if (animate && animator == null) {
            animating = true;
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(Motion.scaledDuration(CYCLE_MS));
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.RESTART);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> invalidate());
            animator.start();
        }
    }

    /** Stops the wave animator (faded out): keeps drawing one static frame. */
    public void stopAnimation() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        animating = false;
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        animating = false;
        super.onDetachedFromWindow();
    }

    private static float seg(float cycleMs, float start, float end, PathInterpolator ease) {
        if (cycleMs <= start) return 0f;
        if (cycleMs >= end) return 1f;
        return ease.getInterpolation((cycleMs - start) / (end - start));
    }

    private void wavePath(float x0, float x1, float mid, float amp, float phase, float wavelength) {
        path.reset();
        if (x1 - x0 < 0.5f) return;
        float step = amp > 0 ? 2f * density : Math.max(2f * density, x1 - x0);
        boolean first = true;
        for (float x = x0; ; x += step) {
            float xx = Math.min(x, x1);
            float y = mid + amp * (float) Math.sin((2 * Math.PI * xx) / wavelength + phase);
            if (first) {
                path.moveTo(xx, y);
                first = false;
            } else {
                path.lineTo(xx, y);
            }
            if (xx >= x1) break;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float inset = TRACK_DP * density / 2f;
        float mid = getHeight() / 2f;
        float w = getWidth() - TRACK_DP * density;
        if (w <= 0) return;
        float wavelength = WAVELENGTH_DP * density;
        float amp = AMPLITUDE_DP * density;
        float gap = (TRACK_GAP_DP + TRACK_DP / 2f) * density;

        float phase = 0f;
        float[][] segs = segBuffer;
        if (animating && animator != null) {
            long elapsed = animator.getCurrentPlayTime();
            phase = (float) (-(elapsed / 1000f) * (40f * density) * 2 * Math.PI / wavelength);
            float c = elapsed % CYCLE_MS;
            float h1 = seg(c, 0, 750, HEAD_1);
            float t1 = seg(c, 333, 1183, TAIL_1);
            float h2 = seg(c, 1000, 1567, HEAD_2);
            float t2 = seg(c, 1267, 1800, TAIL_2);
            segs[0][0] = inset + w * t1;
            segs[0][1] = inset + w * h1;
            segs[1][0] = inset + w * t2;
            segs[1][1] = inset + w * h2;
        } else {
            segs[0][0] = inset;
            segs[0][1] = inset + w * 0.4f;
            segs[1][0] = inset + w;
            segs[1][1] = inset + w;
        }

        float cursor = inset;
        if (segs[1][0] < segs[0][0]) {
            float[] tmp = segs[0];
            segs[0] = segs[1];
            segs[1] = tmp;
        }
        for (float[] s : segs) {
            float to = s[0] - gap;
            if (to - cursor > 0.5f) {
                wavePath(cursor, to, mid, 0, 0, wavelength);
                canvas.drawPath(path, trackPaint);
            }
            cursor = Math.max(cursor, s[1] + gap);
        }
        if (inset + w - cursor > 0.5f) {
            wavePath(cursor, inset + w, mid, 0, 0, wavelength);
            canvas.drawPath(path, trackPaint);
        }
        for (float[] s : segs) {
            if (s[1] - s[0] > 0.5f) {
                wavePath(s[0], s[1], mid, amp, phase, wavelength);
                canvas.drawPath(path, activePaint);
            }
        }
    }
}
