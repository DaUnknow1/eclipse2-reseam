package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * The small hook-in called by {@code mods.media.DownloadPublisher} (shared file) around every
 * publish, in both the Instagram process and the companion:
 * <ul>
 *   <li>{@link #prepare} — "Keep post date": returns a stamped copy of the verified temp file.</li>
 *   <li>{@link #saved} — records the published file in the {@link MediaIndex} and, in Instagram,
 *   files it into a collection; the companion tells Instagram to import its new row.</li>
 * </ul>
 * Every method swallows its own failures: a Media Center problem never fails a download.
 */
public final class MediaCenterSink {
    private MediaCenterSink() {}

    static final String TAG = "(IE|MediaCenter) ";
    public static final String ACTION_SAVED = CommonUtils.MY_PACKAGE_NAME + ".MEDIA_CENTER_SAVED";

    public static final String KEY_CENTER = "media_center_enabled";
    public static final String KEY_BY_ACCOUNT = "media_center_by_account";
    public static final String KEY_COLLECTIONS = "download_collections";
    public static final String KEY_COLLECTION_MODE = "download_collection_mode";
    public static final String KEY_KEEP_DATE = "download_keep_post_date";
    public static final String KEY_FEED_BUTTON = "download_feed_button";
    public static final String KEY_REELS_BUTTON = "download_reels_button";
    public static final String KEY_STORY_BUTTON = "download_story_button";

    /** Post facts learned at download-button tap time, keyed by media pk. */
    private static final Map<String, Hint> HINTS = new LinkedHashMap<String, Hint>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Hint> e) { return size() > 200; }
    };

    static final class Hint {
        final long takenAt;
        final String code;
        Hint(long takenAt, String code) { this.takenAt = takenAt; this.code = code; }
    }

    static void hint(String mediaId, long takenAtMs, String code) {
        long pk = MediaNames.pk(mediaId);
        if (pk <= 0) return;
        synchronized (HINTS) { HINTS.put(String.valueOf(pk), new Hint(takenAtMs, code)); }
    }

    static Hint hintFor(String mediaId) {
        long pk = MediaNames.pk(mediaId);
        if (pk <= 0) return null;
        synchronized (HINTS) { return HINTS.get(String.valueOf(pk)); }
    }

    static boolean isCompanion(Context ctx) {
        return ctx != null && CommonUtils.MY_PACKAGE_NAME.equals(ctx.getPackageName());
    }

    /** Catalog switch in this process: Instagram has the live catalog, the companion its synced cache. */
    static boolean flag(Context ctx, String key) {
        if (!isCompanion(ctx)) return FeatureCatalog.on(key);
        try {
            SharedPreferences p = CommonUtils.companionCache(ctx);
            if (!p.getBoolean(key, false)) return false;
            FeatureCatalog.Entry e = FeatureCatalog.entry(key);
            return e == null || e.parent == null || flag(ctx, e.parent);
        } catch (Throwable t) { return false; }
    }

    /** Post date for a download: tap-time taken_at, else the date encoded in the media id. */
    static long postDate(String filename) {
        MediaNames.Parsed p = MediaNames.parse(filename);
        Hint h = hintFor(p.mediaId);
        if (h != null && h.takenAt > 0) return h.takenAt;
        return MediaNames.idToMillis(p.mediaId);
    }

    /**
     * Returns the file to publish: {@code source} itself, or (Keep post date on) a copy stamped
     * with the post's date. The engine's verified temp file is never modified in place.
     */
    public static File prepare(Context ctx, File source, String filename, String mime) {
        try {
            if (source == null || !flag(ctx, KEY_KEEP_DATE)) return source;
            long ms = postDate(filename);
            if (ms <= 0) return source;
            File dir = source.getParentFile() != null ? source.getParentFile() : ctx.getCacheDir();
            String ext = MediaNames.extension(filename);
            File copy = new File(dir, ".ie_date_" + System.nanoTime() + (ext.isEmpty() ? "" : "." + ext));
            try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(copy)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            if (copy.length() != source.length()) { copy.delete(); return source; }
            PostDate.apply(copy, mime, ms);
            return copy;
        } catch (Throwable t) {
            ModuleLog.line(TAG + "keep post date: " + t);
            return source;
        }
    }

    /** Deletes the stamped copy made by {@link #prepare}. */
    public static void finish(File prepared, File source) {
        if (prepared != null && prepared != source) {
            try { prepared.delete(); } catch (Throwable ignored) { }
        }
    }

    /**
     * A file was published. {@code location} is the absolute path (raw saves) or the content URI
     * (MediaStore/SAF); {@code uri} the content URI when already known.
     */
    public static void saved(Context ctx, String location, String uri, String filename, String mime,
                             String owner, long size) {
        try {
            if (ctx == null || location == null || !flag(ctx, KEY_CENTER)) return;
            if (!location.startsWith("content://") && flag(ctx, KEY_KEEP_DATE)) {
                long ms = postDate(filename);
                if (ms > 0) new File(location).setLastModified(ms);
            }
            MediaIndex.Item item = new MediaIndex.Item();
            item.location = MediaBackfill.locationFor(location);
            item.uri = uri != null ? uri : (location.startsWith("content://") ? location : null);
            item.filename = filename;
            item.mime = mime;
            item.owner = owner != null && !owner.isEmpty() && !"unknown".equals(owner) ? owner : null;
            item.size = size;
            item.savedAt = System.currentTimeMillis();
            item.origin = isCompanion(ctx) ? MediaIndex.ORIGIN_COMPANION : MediaIndex.ORIGIN_HOST;
            MediaNames.Parsed p = MediaNames.parse(filename);
            Hint h = hintFor(p.mediaId);
            if (h != null) { item.takenAt = h.takenAt; item.code = h.code; }
            long id = MediaIndex.get(ctx).record(item);
            ModuleLog.line(TAG + "indexed #" + id + " " + filename);
            if (isCompanion(ctx)) {
                CommonUtils.broadcastToInstagram(ctx, new Intent(ACTION_SAVED).putExtra("id", id));
            } else {
                MediaCollections.onSaved(ctx, id);
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "index: " + t);
        }
    }

    /** MediaScanner callback for raw saves: remembers the gallery URI used to open/share the file. */
    public static void scanned(Context ctx, String path, Uri uri) {
        try {
            if (ctx != null && path != null && uri != null && flag(ctx, KEY_CENTER))
                MediaIndex.get(ctx).setUri(path, uri.toString());
        } catch (Throwable ignored) { }
    }
}
