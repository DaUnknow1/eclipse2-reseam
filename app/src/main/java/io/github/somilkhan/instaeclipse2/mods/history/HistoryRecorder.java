package io.github.somilkhan.instaeclipse2.mods.history;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.core.MediaFields;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Turns what the trackers saw (a Media, a story ReelItem, a profile User) into History rows. Model
 * reads happen on the calling thread (cheap reflection); the database write, the preview download
 * and the limit pass run on one background thread so scrolling never waits on disk or network.
 */
public final class HistoryRecorder {
    private HistoryRecorder() {}

    static final String TAG = "(InstaEclipse | History): ";
    /** Longest preview side in pixels. */
    static final int PREVIEW_PX = 240;
    private static final int ENFORCE_EVERY = 25;

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ie-history");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private static volatile HistoryStore store;
    private static int writes;

    /** The store in Instagram's files dir, opened on first use; null before the app exists. */
    public static synchronized HistoryStore store() {
        if (store != null) return store;
        Context c = AndroidAppHelper.currentApplication();
        if (c == null) return null;
        try {
            store = new HistoryStore(new File(new File(c.getFilesDir(), "eclipse"), "history"));
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ store: " + t);
        }
        return store;
    }

    /** Runs on the History thread (used by the menu and viewer too, so the DB is single-threaded in practice). */
    public static void io(Runnable r) {
        IO.execute(() -> {
            try { r.run(); } catch (Throwable t) { ModuleLog.line(TAG + "⚠️ " + t); }
        });
    }

    /** Startup pass: retention, expired stories and size caps. */
    public static void enforceSoon() {
        io(() -> {
            HistoryStore s = store();
            if (s == null) return;
            HistoryStore.Pruned p = s.enforce(HistorySettings.fromCatalog(), System.currentTimeMillis());
            if (p.total() > 0) ModuleLog.line(TAG + "pruned " + p.total() + " (stories " + p.expiredStories
                    + ", age " + p.retention + ", limit " + p.overLimit + ", previews " + (p.previewsOld + p.previewsOverLimit + p.previewsOverSpace) + ")");
        });
    }

    // ---- entry points used by the trackers ----

    /** A feed/Explore/profile-grid item or a reel left the screen after {@code dwellMs}. */
    public static void media(Object media, long dwellMs, boolean fromReelsViewer) {
        if (media == null) return;
        HistorySettings s = HistorySettings.fromCatalog();
        String type = fromReelsViewer || isReel(media) ? HistoryType.REEL : HistoryType.POST;
        if (!s.accepts(type, dwellMs)) return;
        String id = MediaFields.mediaId(media);
        if (id == null) return;
        HistoryStore.Item it = new HistoryStore.Item(type, id);
        it.code = MediaFields.code(media);
        Object user = MediaFields.author(media);
        it.owner = MediaFields.username(user);
        it.ownerId = MediaFields.userId(user);
        it.title = shorten(MediaFields.caption(media));
        it.thumbUrl = thumbnail(media);
        it.dwellMs = dwellMs;
        write(it, s);
    }

    /** A story (or a highlight item) was on screen for {@code dwellMs}. */
    public static void story(Object reelItem, Object media, String highlightId, String ownerName, long dwellMs) {
        if (media == null) return;
        HistorySettings s = HistorySettings.fromCatalog();
        boolean hl = highlightId != null;
        String type = hl ? HistoryType.HIGHLIGHT : HistoryType.STORY;
        if (!s.accepts(type, dwellMs)) return;
        String pk = MediaFields.mediaId(media);
        if (pk == null && !hl) return;
        HistoryStore.Item it = new HistoryStore.Item(type, hl ? highlightId : pk);
        Object user = MediaFields.author(media);
        it.owner = ownerName != null ? ownerName : MediaFields.username(user);
        it.ownerId = MediaFields.userId(user);
        it.code = pk;
        it.title = shorten(MediaFields.caption(media));
        it.thumbUrl = thumbnail(media);
        it.dwellMs = dwellMs;
        if (!hl) {
            long exp = HistorySettings.toMillis(asLong(MediaFields.get(media, "expiring_at")));
            long taken = HistorySettings.toMillis(asLong(MediaFields.get(media, "taken_at")));
            it.expiresAt = HistorySettings.storyExpiry(exp, taken, System.currentTimeMillis());
        }
        write(it, s);
    }

    /** A profile screen was open for {@code dwellMs}. */
    public static void profile(Object user, long dwellMs) {
        if (user == null) return;
        HistorySettings s = HistorySettings.fromCatalog();
        if (!s.accepts(HistoryType.PROFILE, dwellMs)) return;
        String name = MediaFields.username(user);
        String id = MediaFields.userId(user);
        if (name == null && id == null) return;
        HistoryStore.Item it = new HistoryStore.Item(HistoryType.PROFILE, id != null ? id : name);
        it.owner = name;
        it.ownerId = id;
        it.title = IgModels.readString(user, "full_name");
        it.thumbUrl = urlOf(IgModels.read(user, "profile_pic_url"));
        if (it.thumbUrl == null) it.thumbUrl = urlOf(IgModels.read(user, "hd_profile_pic_url_info"));
        it.dwellMs = dwellMs;
        write(it, s);
    }

    private static void write(HistoryStore.Item it, HistorySettings s) {
        io(() -> {
            HistoryStore st = store();
            if (st == null) return;
            long now = System.currentTimeMillis();
            HistoryStore.Item row = st.record(it, now);
            if (row != null && s.previews && row.preview == null && row.thumbUrl != null) savePreview(st, row);
            if (++writes % ENFORCE_EVERY == 1) st.enforce(s, now);
        });
    }

    // ---- previews ----

    static void savePreview(HistoryStore st, HistoryStore.Item row) {
        try {
            byte[] raw = fetch(row.thumbUrl);
            if (raw == null) return;
            byte[] jpg = downscale(raw, PREVIEW_PX);
            if (jpg == null) return;
            File f = new File(st.previewDir(), row.rowId + ".jpg");
            try (FileOutputStream out = new FileOutputStream(f)) { out.write(jpg); }
            st.setPreview(row.rowId, f.getAbsolutePath(), jpg.length);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ preview: " + t.getMessage());
        }
    }

    private static byte[] fetch(String url) throws Exception {
        if (url == null || !url.startsWith("https://")) return null;
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10_000);
        c.setReadTimeout(15_000);
        try {
            if (c.getResponseCode() != 200) return null;
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[16 * 1024];
                int n, total = 0;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > 8 * 1024 * 1024) return null; // not a thumbnail
                    bo.write(buf, 0, n);
                }
                return bo.toByteArray();
            }
        } finally {
            c.disconnect();
        }
    }

    /** Decodes {@code raw} at a power-of-two sample size, scales the long side to {@code px}, JPEG 75. */
    static byte[] downscale(byte[] raw, int px) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        o.inSampleSize = sampleSize(o.outWidth, o.outHeight, px);
        o.inJustDecodeBounds = false;
        Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
        if (b == null) return null;
        int w = b.getWidth(), h = b.getHeight();
        float k = Math.min(1f, px / (float) Math.max(w, h));
        Bitmap sc = k < 1f ? Bitmap.createScaledBitmap(b, Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k)), true) : b;
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        sc.compress(Bitmap.CompressFormat.JPEG, 75, bo);
        if (sc != b) sc.recycle();
        b.recycle();
        return bo.toByteArray();
    }

    /** Largest power of two that keeps the long side at least {@code px}. */
    static int sampleSize(int w, int h, int px) {
        int s = 1;
        while (Math.max(w, h) / (s * 2) >= px) s *= 2;
        return s;
    }

    // ---- model reads ----

    static boolean isReel(Object media) {
        Object pt = MediaFields.get(media, "product_type");
        return pt != null && "clips".equalsIgnoreCase(String.valueOf(pt));
    }

    /**
     * Smallest image candidate at least {@link #PREVIEW_PX} wide: image_versions2.candidates, the
     * first carousel child's, then any ImageUrl the Media holds.
     */
    static String thumbnail(Object media) {
        String u = fromCandidates(MediaFields.get(media, "image_versions2"));
        if (u != null) return u;
        List<?> car = IgModels.readList(media, "carousel_media");
        if (car != null && !car.isEmpty()) {
            u = fromCandidates(MediaFields.get(car.get(0), "image_versions2"));
            if (u != null) return u;
        }
        return imageUrlField(media);
    }

    private static String fromCandidates(Object iv2) {
        if (iv2 == null) return null;
        List<?> cands = iv2 instanceof List ? (List<?>) iv2 : IgModels.readList(iv2, "candidates");
        if (cands == null || cands.isEmpty()) return urlOf(iv2);
        String best = null, any = null;
        int bestW = Integer.MAX_VALUE;
        for (Object c : cands) {
            String url = urlOf(c);
            if (url == null) continue;
            if (any == null) any = url;
            int w = widthOf(c);
            if (w >= PREVIEW_PX && w < bestW) { best = url; bestW = w; }
        }
        return best != null ? best : any;
    }

    /** URL of an ImageUrl-like object (getUrl()), a model with a "url" key, or a String. */
    static String urlOf(Object o) {
        if (o == null) return null;
        if (o instanceof String) return ((String) o).startsWith("http") ? (String) o : null;
        try {
            Method m = o.getClass().getMethod("getUrl");
            Object v = m.invoke(o);
            if (v instanceof String && ((String) v).startsWith("http")) return (String) v;
        } catch (Throwable ignored) {}
        String s = IgModels.readString(o, "url");
        return s != null && s.startsWith("http") ? s : null;
    }

    private static int widthOf(Object o) {
        try {
            Object v = o.getClass().getMethod("getWidth").invoke(o);
            if (v instanceof Integer) return (Integer) v;
        } catch (Throwable ignored) {}
        Object v = IgModels.read(o, "width");
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    /** Media fields typed with Instagram's image URL classes (covers builds without the accessor key). */
    private static String imageUrlField(Object media) {
        for (Class<?> c = media.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                if (!f.getType().getName().contains("ImageUrl")) continue;
                try {
                    f.setAccessible(true);
                    String u = urlOf(f.get(media));
                    if (u != null) return u;
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    static long asLong(Object v) {
        if (v instanceof Number) return ((Number) v).longValue();
        if (v instanceof String) try { return Long.parseLong((String) v); } catch (NumberFormatException ignored) {}
        return 0;
    }

    static String shorten(String s) {
        if (s == null) return null;
        String t = s.replace('\n', ' ').trim();
        return t.length() > 200 ? t.substring(0, 200) : t;
    }
}
