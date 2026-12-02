package io.github.somilkhan.instaeclipse2.mods.browse;

/** Pinch-zoom and swipe arithmetic, pure and unit-tested. */
public final class ZoomMath {
    private ZoomMath() {}

    public static final float MAX_SCALE = 4f;

    static float distance(float x0, float y0, float x1, float y1) {
        float dx = x1 - x0, dy = y1 - y0;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** New scale from the start scale and the finger spread ratio, kept within [1, MAX_SCALE]. */
    public static float scale(float startScale, float startSpan, float span) {
        if (startSpan <= 0f) return clamp(startScale, 1f, MAX_SCALE);
        return clamp(startScale * span / startSpan, 1f, MAX_SCALE);
    }

    /** Largest translation that keeps a view of {@code size} scaled by {@code scale} covering itself. */
    public static float maxShift(float size, float scale) {
        return Math.max(0f, (size * scale - size) / 2f);
    }

    public static float clampShift(float shift, float size, float scale) {
        float m = maxShift(size, scale);
        return clamp(shift, -m, m);
    }

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** Swipe direction: +1 next (finger moved left), -1 previous (right), 0 not a swipe. */
    public static int swipe(float dx, float dy, long durationMs, float width) {
        if (width <= 0 || durationMs > 700) return 0;
        if (Math.abs(dx) < width * 0.18f || Math.abs(dx) < Math.abs(dy) * 1.5f) return 0;
        return dx < 0 ? 1 : -1;
    }

    /** A tap: short and almost no movement. */
    public static boolean tap(float dx, float dy, long durationMs, float slop) {
        return durationMs < 300 && Math.abs(dx) <= slop && Math.abs(dy) <= slop;
    }
}
