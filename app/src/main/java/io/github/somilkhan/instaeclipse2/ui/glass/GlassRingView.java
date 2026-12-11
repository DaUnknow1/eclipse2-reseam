package io.github.somilkhan.instaeclipse2.ui.glass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

/**
 * v6 Glass dashboard privacy ring: a circular progress track with a
 * coloured arc (0..1), drawn from the top, clockwise, with round caps —
 * the ring on the dark "2 of 4 / Privacy on" card. Colours come from the
 * palette via {@link GlassDashboardTheme} and are set with
 * {@link #setColors(int, int)}; progress with {@link #setProgress(float)}.
 * No colours are hardcoded here.
 */
public class GlassRingView extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private float progress;
    private float strokeWidth;

    public GlassRingView(Context context) {
        this(context, null);
    }

    public GlassRingView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GlassRingView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        strokeWidth = getResources().getDimension(
                io.github.somilkhan.instaeclipse2.R.dimen.glass_v6_ring_stroke);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokeWidth);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(strokeWidth);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        // Transparent until the dashboard sets palette colours; avoids a
        // flash of a hardcoded grey on first layout.
        trackPaint.setColor(0);
        arcPaint.setColor(0);
    }

    /** Track colour (grey) and arc colour (palette accent). */
    public void setColors(@ColorInt int track, @ColorInt int arc) {
        trackPaint.setColor(track);
        arcPaint.setColor(arc);
        invalidate();
    }

    /** Progress 0..1 (clamped); 0.5 draws a half ring. */
    public void setProgress(float progress) {
        float p = Math.max(0f, Math.min(1f, progress));
        if (p != this.progress) {
            this.progress = p;
            invalidate();
        }
    }

    public float getProgress() {
        return progress;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float inset = strokeWidth / 2f;
        bounds.set(inset, inset, w - inset, h - inset);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawOval(bounds, trackPaint);
        if (progress > 0f) {
            canvas.drawArc(bounds, -90f, progress * 360f, false, arcPaint);
        }
    }
}
