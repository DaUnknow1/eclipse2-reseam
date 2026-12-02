package io.github.somilkhan.instaeclipse2.mods.browse;

/**
 * Shape of the Instants photo capture handler, pure so it is unit-tested with plain classes:
 * (Context, Bitmap, model, …) with exactly one Bitmap, no File and at least four parameters.
 */
public final class CaptureShape {
    private CaptureShape() {}

    public static boolean matches(Class<?>[] p, Class<?> context, Class<?> bitmap) {
        if (p == null || p.length < 4 || p[0] != context || p[1] != bitmap) return false;
        Class<?> model = p[2];
        if (model.isPrimitive() || model == bitmap || model == String.class || model == Object.class || model == java.io.File.class)
            return false;
        int bitmaps = 0;
        for (Class<?> t : p) {
            if (t == bitmap) bitmaps++;
            if (t == java.io.File.class) return false;
        }
        return bitmaps == 1;
    }
}
