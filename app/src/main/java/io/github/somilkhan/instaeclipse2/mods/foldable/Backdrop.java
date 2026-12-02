package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.View;

import java.lang.ref.WeakReference;

/**
 * foldable_media_backdrop: fills the side bars next to a centred Reel / story with a blurred,
 * dimmed copy of what is playing. About once a second the media rectangle is copied from the
 * window (PixelCopy, no access to Instagram's player needed) into a tiny bitmap, blurred with
 * {@link BoxBlur} and drawn centre-cropped behind the column.
 */
final class Backdrop {
    private static final int SMALL_W = 27, SMALL_H = 48;
    private static final long PERIOD_MS = 1000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final BlurDrawable drawable = new BlurDrawable();
    private WeakReference<Activity> activity = new WeakReference<>(null);
    private WeakReference<View> media = new WeakReference<>(null);
    private boolean running, inFlight;

    Drawable drawable() {
        return drawable;
    }

    void start(Activity a, View mediaView) {
        activity = new WeakReference<>(a);
        media = new WeakReference<>(mediaView);
        if (running) return;
        running = true;
        main.post(tick);
    }

    void stop() {
        running = false;
        main.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            capture();
            main.postDelayed(this, PERIOD_MS);
        }
    };

    private void capture() {
        Activity a = activity.get();
        View v = media.get();
        if (a == null || v == null || inFlight || !v.isShown() || v.getWidth() <= 0 || a.getWindow() == null) {
            if (a == null || a.isDestroyed()) stop();
            return;
        }
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        Rect src = new Rect(loc[0], loc[1], loc[0] + v.getWidth(), loc[1] + v.getHeight());
        View decor = a.getWindow().getDecorView();
        if (!src.intersect(0, 0, decor.getWidth(), decor.getHeight()) || src.isEmpty()) return;
        final Bitmap small = Bitmap.createBitmap(SMALL_W, SMALL_H, Bitmap.Config.ARGB_8888);
        inFlight = true;
        try {
            PixelCopy.request(a.getWindow(), src, small, result -> {
                inFlight = false;
                if (result != PixelCopy.SUCCESS) return;
                int[] px = new int[SMALL_W * SMALL_H];
                small.getPixels(px, 0, SMALL_W, 0, 0, SMALL_W, SMALL_H);
                BoxBlur.blur(px, SMALL_W, SMALL_H, 3, 2);
                BoxBlur.dim(px, 0.6f);
                small.setPixels(px, 0, SMALL_W, 0, 0, SMALL_W, SMALL_H);
                drawable.set(small);
            }, main);
        } catch (Throwable t) {
            inFlight = false;
            stop();
        }
    }

    /** Draws the blurred frame centre-cropped to its bounds; black until the first frame. */
    static final class BlurDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private Bitmap bitmap;
        private final Rect dst = new Rect();

        void set(Bitmap b) {
            bitmap = b;
            invalidateSelf();
        }

        @Override
        public void draw(Canvas c) {
            Rect r = getBounds();
            c.drawColor(0xFF000000);
            if (bitmap == null || r.isEmpty()) return;
            int[] box = FoldMath.coverBox(r.width(), r.height(), bitmap.getWidth(), bitmap.getHeight());
            dst.set(r.left + box[0], r.top + box[1], r.left + box[2], r.top + box[3]);
            c.drawBitmap(bitmap, null, dst, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
