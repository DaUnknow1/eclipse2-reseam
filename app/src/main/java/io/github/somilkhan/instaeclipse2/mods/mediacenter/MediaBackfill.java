package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Fills the index with downloads saved before the Media Center existed (or while it was off) and
 * drops rows whose file was deleted elsewhere. Scans the same three destinations the publisher
 * writes to: the chosen SAF folder, a raw custom folder, and MediaStore Downloads/Eclipse2.
 */
final class MediaBackfill {
    private MediaBackfill() {}

    private static final int MAX_DEPTH = 3;
    private static final int MAX_FILES = 20000;

    static final String MEDIASTORE_PREFIX = "mediastore:";

    /** Stable index key for a MediaStore row, whatever volume name the URI carries. */
    static String locationFor(String uriOrPath) {
        if (uriOrPath == null) return null;
        if (uriOrPath.startsWith("content://media/")) {
            try { return MEDIASTORE_PREFIX + ContentUris.parseId(Uri.parse(uriOrPath)); }
            catch (Throwable ignored) { }
        }
        return uriOrPath;
    }

    /** Runs the scan for this process's own destinations. Returns the number of rows added/updated. */
    static int run(Context ctx) {
        MediaIndex index = MediaIndex.get(ctx);
        String origin = MediaCenterSink.isCompanion(ctx) ? MediaIndex.ORIGIN_COMPANION : MediaIndex.ORIGIN_HOST;
        String customPath, customUri;
        if (MediaCenterSink.isCompanion(ctx)) {
            SharedPreferences p = CommonUtils.companionCache(ctx);
            customPath = p.getString("downloaderCustomPath", "");
            customUri = p.getString("downloaderCustomUri", "");
        } else {
            customPath = FeatureFlags.downloaderCustomPath == null ? "" : FeatureFlags.downloaderCustomPath;
            customUri = FeatureFlags.downloaderCustomUri == null ? "" : FeatureFlags.downloaderCustomUri;
        }
        Set<String> seen = new HashSet<>();
        int[] n = {0};
        try { if (!customUri.isEmpty()) walkSaf(ctx, index, origin, customUri, seen, n); }
        catch (Throwable t) { ModuleLog.line(MediaCenterSink.TAG + "backfill SAF: " + t); }
        try {
            if (!customPath.isEmpty() && !customPath.startsWith("content://"))
                walkDir(index, origin, new File(customPath), 0, seen, n);
            if (Build.VERSION.SDK_INT < 29)
                walkDir(index, origin, new File(Environment.getExternalStorageDirectory(), "Eclipse2"), 0, seen, n);
        } catch (Throwable t) { ModuleLog.line(MediaCenterSink.TAG + "backfill folder: " + t); }
        try { if (Build.VERSION.SDK_INT >= 29) queryMediaStore(ctx, index, origin, customPath, seen, n); }
        catch (Throwable t) { ModuleLog.line(MediaCenterSink.TAG + "backfill MediaStore: " + t); }
        prune(ctx, index, origin, seen);
        ModuleLog.line(MediaCenterSink.TAG + "backfill " + origin + ": " + n[0] + " file(s)");
        return n[0];
    }

    private static void add(MediaIndex index, String origin, String location, String uri, String name,
                            String mime, long size, long modified, Set<String> seen, int[] n) {
        if (location == null || !MediaNames.listable(name) || n[0] >= MAX_FILES) return;
        seen.add(location);
        if (index.idOf(location) > 0) return; // keep the richer row written at save time
        MediaIndex.Item i = new MediaIndex.Item();
        i.location = location;
        i.uri = uri;
        i.filename = name;
        i.mime = mime;
        i.size = size;
        i.savedAt = modified > 0 ? modified : System.currentTimeMillis();
        i.origin = origin;
        index.record(i);
        n[0]++;
    }

    private static void walkSaf(Context ctx, MediaIndex index, String origin, String tree, Set<String> seen, int[] n) {
        DocumentFile root = DocumentFile.fromTreeUri(ctx, Uri.parse(tree));
        if (root == null || !root.canRead()) return;
        walkDoc(index, origin, root, 0, seen, n);
    }

    private static void walkDoc(MediaIndex index, String origin, DocumentFile dir, int depth, Set<String> seen, int[] n) {
        if (depth > MAX_DEPTH) return;
        for (DocumentFile f : dir.listFiles()) {
            if (f.isDirectory()) { walkDoc(index, origin, f, depth + 1, seen, n); continue; }
            String u = f.getUri().toString();
            add(index, origin, u, u, f.getName(), f.getType(), f.length(), f.lastModified(), seen, n);
        }
    }

    private static void walkDir(MediaIndex index, String origin, File dir, int depth, Set<String> seen, int[] n) {
        if (depth > MAX_DEPTH || dir == null || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) { walkDir(index, origin, f, depth + 1, seen, n); continue; }
            add(index, origin, f.getAbsolutePath(), null, f.getName(), null, f.length(), f.lastModified(), seen, n);
        }
    }

    /** RELATIVE_PATH root the publisher uses for MediaStore saves (mirrors DownloadPublisher). */
    static String mediaStoreBase(String customPath, String externalRoot) {
        String base = "Download/Eclipse2";
        if (customPath != null && !customPath.isEmpty() && !customPath.startsWith("content://")
                && customPath.startsWith(externalRoot + "/")) {
            String relative = customPath.substring(externalRoot.length() + 1);
            String top = relative.split("/")[0];
            Set<String> roots = new HashSet<>(java.util.Arrays.asList("Download", "Downloads", "Pictures", "DCIM",
                    "Movies", "Music", "Ringtones", "Alarms", "Notifications", "Podcasts", "Audiobooks"));
            base = roots.contains(top) ? relative : "Download/" + relative;
        }
        return base;
    }

    @SuppressWarnings("deprecation")
    private static void queryMediaStore(Context ctx, MediaIndex index, String origin, String customPath,
                                        Set<String> seen, int[] n) {
        String base = mediaStoreBase(customPath, Environment.getExternalStorageDirectory().getAbsolutePath());
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        Uri table = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
        String[] cols = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.DATA};
        String sel = "(" + MediaStore.MediaColumns.RELATIVE_PATH + "=? OR " + MediaStore.MediaColumns.RELATIVE_PATH
                + " LIKE ?) AND " + MediaStore.MediaColumns.IS_PENDING + "=0";
        ContentResolver cr = ctx.getContentResolver();
        try (Cursor c = cr.query(table, cols, sel, new String[]{base + "/", base + "/%"}, null)) {
            if (c == null) return;
            while (c.moveToNext()) {
                long id = c.getLong(0);
                String data = c.isNull(5) ? null : c.getString(5);
                if (data != null && index.idOf(data) > 0) { seen.add(data); continue; }
                String loc = MEDIASTORE_PREFIX + id;
                add(index, origin, loc, ContentUris.withAppendedId(table, id).toString(), c.getString(1),
                        c.getString(2), c.getLong(3), c.getLong(4) * 1000L, seen, n);
            }
        }
    }

    /** Removes rows of this origin whose file no longer exists. */
    private static void prune(Context ctx, MediaIndex index, String origin, Set<String> seen) {
        for (Map.Entry<String, Long> e : index.locations(origin).entrySet()) {
            String loc = e.getKey();
            if (seen.contains(loc)) continue;
            if (!exists(ctx, index.item(e.getValue()))) index.delete(e.getValue());
        }
    }

    static boolean exists(Context ctx, MediaIndex.Item i) {
        if (i == null) return false;
        try {
            String loc = i.location;
            if (loc.startsWith("companion:")) return true; // synced separately
            if (!loc.startsWith("content://") && !loc.startsWith(MEDIASTORE_PREFIX)) return new File(loc).exists();
            Uri u = Uri.parse(i.uri != null ? i.uri : loc);
            try (Cursor c = ctx.getContentResolver().query(u, new String[]{"_display_name"}, null, null, null)) {
                return c != null && c.moveToFirst();
            }
        } catch (SecurityException lostAccess) {
            return true; // permission gone is not proof of deletion
        } catch (Throwable t) {
            return false;
        }
    }
}
