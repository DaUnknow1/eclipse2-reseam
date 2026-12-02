package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.util.Size;
import android.widget.ImageView;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Background thumbnail loader with a small memory cache, for the Media Center grid. */
final class Thumbs {
    private Thumbs() {}

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(
            (int) Math.min(24L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 10)) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    static String key(MediaIndex.Item i) { return i.location; }

    /** Binds the thumbnail of {@code item} into {@code view}; stale results are dropped via the tag. */
    static void load(Context ctx, MediaIndex.Item item, ImageView view, int px) {
        String k = key(item);
        view.setTag(k);
        Bitmap hit = CACHE.get(k);
        if (hit != null) { view.setImageBitmap(hit); return; }
        view.setImageDrawable(null);
        if (MediaNames.KIND_AUDIO.equals(item.kind)) return;
        Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        POOL.execute(() -> {
            Bitmap b = null;
            try { b = decode(app, item, Math.max(64, px)); } catch (Throwable ignored) { }
            if (b == null) return;
            CACHE.put(k, b);
            Bitmap fb = b;
            MAIN.post(() -> { if (k.equals(view.getTag())) view.setImageBitmap(fb); });
        });
    }

    static void forget(MediaIndex.Item item) { CACHE.remove(key(item)); }

    private static Bitmap decode(Context ctx, MediaIndex.Item i, int px) throws Exception {
        boolean video = MediaNames.KIND_VIDEO.equals(i.kind);
        if (i.location.startsWith("/")) {
            File f = new File(i.location);
            return video ? videoFrame(f.getAbsolutePath(), null, px) : sampled(f, null, ctx, px);
        }
        Uri u = MediaActions.contentUri(ctx, i);
        if (u == null) return null;
        if (Build.VERSION.SDK_INT >= 29 && !u.getAuthority().equals(MediaCenterProvider.AUTHORITY)) {
            try { return ctx.getContentResolver().loadThumbnail(u, new Size(px, px), new CancellationSignal()); }
            catch (Throwable ignored) { /* fall through to manual decode */ }
        }
        return video ? videoFrame(null, ctx.getContentResolver().openFileDescriptor(u, "r"), px) : sampled(null, u, ctx, px);
    }

    private static Bitmap sampled(File f, Uri u, Context ctx, int px) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        decodeInto(f, u, ctx, o);
        int s = 1;
        while (o.outWidth / (s * 2) >= px && o.outHeight / (s * 2) >= px) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        return decodeInto(f, u, ctx, o);
    }

    private static Bitmap decodeInto(File f, Uri u, Context ctx, BitmapFactory.Options o) throws Exception {
        if (f != null) return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        try (java.io.InputStream in = ctx.getContentResolver().openInputStream(u)) {
            return in == null ? null : BitmapFactory.decodeStream(in, null, o);
        }
    }

    private static Bitmap videoFrame(String path, ParcelFileDescriptor pfd, int px) throws Exception {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            if (path != null) r.setDataSource(path);
            else r.setDataSource(pfd.getFileDescriptor());
            Bitmap b = Build.VERSION.SDK_INT >= 27
                    ? r.getScaledFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, px, px)
                    : r.getFrameAtTime(1_000_000);
            if (b == null) b = r.getFrameAtTime();
            return b;
        } finally {
            try { r.release(); } catch (Throwable ignored) { }
            if (pfd != null) try { pfd.close(); } catch (Throwable ignored) { }
        }
    }
}
