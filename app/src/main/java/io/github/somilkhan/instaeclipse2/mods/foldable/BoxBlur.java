package io.github.somilkhan.instaeclipse2.mods.foldable;

/**
 * Small separable box blur over ARGB pixels (pure Java, unit-tested), used for the blurred
 * backdrop behind letterboxed Reels and Stories. Runs on a tiny bitmap (about 54x96), so a few
 * passes cost well under a millisecond and look like a Gaussian blur once scaled up.
 */
public final class BoxBlur {
    private BoxBlur() {}

    /** Blurs {@code px} (w*h ARGB) in place with {@code passes} box passes of {@code radius}. */
    public static void blur(int[] px, int w, int h, int radius, int passes) {
        if (px == null || w <= 0 || h <= 0 || radius <= 0 || px.length < w * h) return;
        int[] tmp = new int[w * h];
        for (int p = 0; p < passes; p++) {
            pass(px, tmp, w, h, radius, true);
            pass(tmp, px, w, h, radius, false);
        }
    }

    private static void pass(int[] src, int[] dst, int w, int h, int r, boolean horizontal) {
        int lines = horizontal ? h : w, len = horizontal ? w : h;
        for (int line = 0; line < lines; line++) {
            long a = 0, rr = 0, g = 0, b = 0;
            int count = 0;
            // prime the window [-r, r] clamped to the line
            for (int i = -r; i <= r; i++) {
                int c = src[index(line, clampI(i, len), w, horizontal)];
                a += (c >>> 24); rr += (c >> 16) & 0xff; g += (c >> 8) & 0xff; b += c & 0xff;
                count++;
            }
            for (int i = 0; i < len; i++) {
                dst[index(line, i, w, horizontal)] = (int) ((a / count) << 24 | (rr / count) << 16 | (g / count) << 8 | (b / count));
                int out = src[index(line, clampI(i - r, len), w, horizontal)];
                int in = src[index(line, clampI(i + r + 1, len), w, horizontal)];
                a += (in >>> 24) - (out >>> 24);
                rr += ((in >> 16) & 0xff) - ((out >> 16) & 0xff);
                g += ((in >> 8) & 0xff) - ((out >> 8) & 0xff);
                b += (in & 0xff) - (out & 0xff);
            }
        }
    }

    private static int index(int line, int i, int w, boolean horizontal) {
        return horizontal ? line * w + i : i * w + line;
    }

    private static int clampI(int i, int len) {
        return i < 0 ? 0 : (i >= len ? len - 1 : i);
    }

    /** Darkens every pixel by {@code factor} (0..1) so white text stays readable on the backdrop. */
    public static void dim(int[] px, float factor) {
        if (px == null) return;
        float f = Math.max(0f, Math.min(1f, factor));
        for (int i = 0; i < px.length; i++) {
            int c = px[i];
            int r = (int) (((c >> 16) & 0xff) * f), g = (int) (((c >> 8) & 0xff) * f), b = (int) ((c & 0xff) * f);
            px[i] = 0xff000000 | r << 16 | g << 8 | b;
        }
    }
}
