package io.github.somilkhan.instaeclipse2.mods.history;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Local History database: one row per viewed post, reel, story, highlight or profile, in
 * Instagram's own files dir ({@code files/eclipse/history/history.db}) with the small previews
 * next to it ({@code previews/<row id>.jpg}). Nothing leaves the device.
 *
 * <p>Seeing the same item again updates its row (last seen, views, time on screen) instead of
 * adding one. {@link #enforce} applies the retention, size and expiry settings; the recorder runs
 * it after writes and once at startup.
 */
public final class HistoryStore {

    public static final class Item {
        public long rowId;
        public String type, itemId, code, owner, ownerId, title, thumbUrl, preview;
        public long firstSeen, lastSeen, dwellMs, expiresAt, previewBytes;
        public int views;

        public Item() {}

        public Item(String type, String itemId) { this.type = type; this.itemId = itemId; }
    }

    /** A second sighting within this window is the same view (e.g. two hooks saw it). */
    static final long SAME_VIEW_MS = 60_000;

    private static final String T = "items";
    private static final int VERSION = 1;

    private final File dir;
    private final SQLiteDatabase db;

    public HistoryStore(File dir) {
        this.dir = dir;
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        db = SQLiteDatabase.openOrCreateDatabase(new File(dir, "history.db"), null);
        migrate();
    }

    private void migrate() {
        if (db.getVersion() >= VERSION) return;
        db.execSQL("CREATE TABLE IF NOT EXISTS " + T + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, item_id TEXT NOT NULL, "
                + "code TEXT, owner TEXT, owner_id TEXT, title TEXT, thumb_url TEXT, preview TEXT, "
                + "preview_bytes INTEGER NOT NULL DEFAULT 0, first_seen INTEGER NOT NULL, last_seen INTEGER NOT NULL, "
                + "views INTEGER NOT NULL DEFAULT 1, dwell_ms INTEGER NOT NULL DEFAULT 0, expires_at INTEGER NOT NULL DEFAULT 0, "
                + "UNIQUE(type, item_id))");
        db.execSQL("CREATE INDEX IF NOT EXISTS items_last_seen ON " + T + "(last_seen)");
        db.execSQL("CREATE INDEX IF NOT EXISTS items_type ON " + T + "(type, last_seen)");
        db.setVersion(VERSION);
    }

    public File dir() { return dir; }

    public File previewDir() {
        File p = new File(dir, "previews");
        //noinspection ResultOfMethodCallIgnored
        p.mkdirs();
        return p;
    }

    public synchronized void close() { db.close(); }

    // ---- writes ----

    /** Inserts or updates the item seen at {@code now}; returns the stored row (with its id). */
    public synchronized Item record(Item it, long now) {
        if (it == null || it.type == null || it.itemId == null || it.itemId.isEmpty()) return null;
        Item old = find(it.type, it.itemId);
        if (old == null) {
            ContentValues v = new ContentValues();
            v.put("type", it.type);
            v.put("item_id", it.itemId);
            v.put("code", it.code);
            v.put("owner", it.owner);
            v.put("owner_id", it.ownerId);
            v.put("title", it.title);
            v.put("thumb_url", it.thumbUrl);
            v.put("first_seen", now);
            v.put("last_seen", now);
            v.put("views", 1);
            v.put("dwell_ms", Math.max(0, it.dwellMs));
            v.put("expires_at", it.expiresAt);
            it.rowId = db.insert(T, null, v);
            it.firstSeen = now;
            it.lastSeen = now;
            it.views = 1;
            return it;
        }
        ContentValues v = new ContentValues();
        putIfSet(v, "code", it.code);
        putIfSet(v, "owner", it.owner);
        putIfSet(v, "owner_id", it.ownerId);
        putIfSet(v, "title", it.title);
        putIfSet(v, "thumb_url", it.thumbUrl);
        if (it.expiresAt > 0) v.put("expires_at", it.expiresAt);
        boolean newView = now - old.lastSeen >= SAME_VIEW_MS;
        v.put("last_seen", Math.max(now, old.lastSeen));
        v.put("views", old.views + (newView ? 1 : 0));
        v.put("dwell_ms", old.dwellMs + Math.max(0, it.dwellMs));
        db.update(T, v, "_id=?", new String[]{String.valueOf(old.rowId)});
        return find(it.type, it.itemId);
    }

    private static void putIfSet(ContentValues v, String k, String s) {
        if (s != null && !s.isEmpty()) v.put(k, s);
    }

    public synchronized void setPreview(long rowId, String path, long bytes) {
        ContentValues v = new ContentValues();
        v.put("preview", path);
        v.put("preview_bytes", bytes);
        db.update(T, v, "_id=?", new String[]{String.valueOf(rowId)});
    }

    // ---- reads ----

    public synchronized Item find(String type, String itemId) {
        try (Cursor c = db.query(T, null, "type=? AND item_id=?", new String[]{type, itemId}, null, null, null)) {
            return c.moveToFirst() ? read(c) : null;
        }
    }

    public synchronized Item get(long rowId) {
        try (Cursor c = db.query(T, null, "_id=?", new String[]{String.valueOf(rowId)}, null, null, null)) {
            return c.moveToFirst() ? read(c) : null;
        }
    }

    /**
     * Newest first. {@code type} null = every type; {@code search} matches the account, title or
     * shortcode (case-insensitive).
     */
    public synchronized List<Item> query(String type, String search, int limit, int offset) {
        StringBuilder where = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();
        if (type != null) { where.append(" AND type=?"); args.add(type); }
        if (search != null && !search.trim().isEmpty()) {
            String q = "%" + search.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            where.append(" AND (owner LIKE ? ESCAPE '\\' OR title LIKE ? ESCAPE '\\' OR code LIKE ? ESCAPE '\\')");
            args.add(q); args.add(q); args.add(q);
        }
        List<Item> out = new ArrayList<>();
        try (Cursor c = db.query(T, null, where.toString(), args.toArray(new String[0]), null, null,
                "last_seen DESC, _id DESC", offset + "," + limit)) {
            while (c.moveToNext()) out.add(read(c));
        }
        return out;
    }

    public synchronized int count(String type) {
        try (Cursor c = type == null ? db.rawQuery("SELECT COUNT(*) FROM " + T, null)
                : db.rawQuery("SELECT COUNT(*) FROM " + T + " WHERE type=?", new String[]{type})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public synchronized int previewCount() {
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + T + " WHERE preview IS NOT NULL", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public synchronized long previewBytes() {
        try (Cursor c = db.rawQuery("SELECT COALESCE(SUM(preview_bytes),0) FROM " + T + " WHERE preview IS NOT NULL", null)) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    /** Bytes on disk: database (+ journal) and every preview file. */
    public synchronized long usedBytes() {
        long n = 0;
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) if (f.isFile()) n += f.length();
        File[] prev = previewDir().listFiles();
        if (prev != null) for (File f : prev) n += f.length();
        return n;
    }

    private static Item read(Cursor c) {
        Item it = new Item();
        it.rowId = c.getLong(c.getColumnIndexOrThrow("_id"));
        it.type = c.getString(c.getColumnIndexOrThrow("type"));
        it.itemId = c.getString(c.getColumnIndexOrThrow("item_id"));
        it.code = c.getString(c.getColumnIndexOrThrow("code"));
        it.owner = c.getString(c.getColumnIndexOrThrow("owner"));
        it.ownerId = c.getString(c.getColumnIndexOrThrow("owner_id"));
        it.title = c.getString(c.getColumnIndexOrThrow("title"));
        it.thumbUrl = c.getString(c.getColumnIndexOrThrow("thumb_url"));
        it.preview = c.getString(c.getColumnIndexOrThrow("preview"));
        it.previewBytes = c.getLong(c.getColumnIndexOrThrow("preview_bytes"));
        it.firstSeen = c.getLong(c.getColumnIndexOrThrow("first_seen"));
        it.lastSeen = c.getLong(c.getColumnIndexOrThrow("last_seen"));
        it.views = c.getInt(c.getColumnIndexOrThrow("views"));
        it.dwellMs = c.getLong(c.getColumnIndexOrThrow("dwell_ms"));
        it.expiresAt = c.getLong(c.getColumnIndexOrThrow("expires_at"));
        return it;
    }

    // ---- deletes ----

    public synchronized int delete(long rowId) {
        return deleteWhere("_id=?", new String[]{String.valueOf(rowId)});
    }

    public synchronized int clearAll() {
        int n = deleteWhere("1=1", null);
        File[] prev = previewDir().listFiles();
        if (prev != null) for (File f : prev) //noinspection ResultOfMethodCallIgnored
            f.delete();
        db.execSQL("VACUUM");
        return n;
    }

    /** Deletes entries last seen before {@code cutoff}. */
    public synchronized int clearOlder(long cutoff) {
        return deleteWhere("last_seen<?", new String[]{String.valueOf(cutoff)});
    }

    public synchronized int clearType(String type) {
        return deleteWhere("type=?", new String[]{type});
    }

    /** Removes every preview file; the entries stay. */
    public synchronized int clearPreviews() {
        return dropPreviews("preview IS NOT NULL", null);
    }

    private int deleteWhere(String where, String[] args) {
        deletePreviewFiles(where, args);
        return db.delete(T, where, args);
    }

    private int dropPreviews(String where, String[] args) {
        int n = deletePreviewFiles(where, args);
        ContentValues v = new ContentValues();
        v.putNull("preview");
        v.put("preview_bytes", 0);
        db.update(T, v, where, args);
        return n;
    }

    private int deletePreviewFiles(String where, String[] args) {
        int n = 0;
        try (Cursor c = db.query(T, new String[]{"preview"}, "(" + where + ") AND preview IS NOT NULL", args, null, null, null)) {
            while (c.moveToNext()) {
                File f = new File(c.getString(0));
                if (f.delete() || !f.exists()) n++;
            }
        }
        return n;
    }

    // ---- limits ----

    /** Result of one {@link #enforce} pass (for the log and tests). */
    public static final class Pruned {
        public int expiredStories, retention, overLimit, previewsOld, previewsOverLimit, previewsOverSpace;
        public int total() { return expiredStories + retention + overLimit + previewsOld + previewsOverLimit + previewsOverSpace; }
    }

    /** Applies retention, expired stories, the entry limit and the preview age/count/space caps. */
    public synchronized Pruned enforce(HistorySettings s, long now) {
        Pruned p = new Pruned();
        db.beginTransaction();
        try {
            if (s.expireStories)
                p.expiredStories = deleteWhere("type=? AND expires_at>0 AND expires_at<?", new String[]{HistoryType.STORY, String.valueOf(now)});
            long cut = s.entryCutoff(now);
            if (cut > 0) p.retention = deleteWhere("last_seen<?", new String[]{String.valueOf(cut)});
            if (s.keepLimit > 0) {
                String sel = "_id IN (SELECT _id FROM " + T + " ORDER BY last_seen DESC, _id DESC LIMIT -1 OFFSET " + s.keepLimit + ")";
                p.overLimit = deleteWhere(sel, null);
            }
            long pcut = s.previewCutoff(now);
            if (pcut > 0) p.previewsOld = dropPreviews("preview IS NOT NULL AND last_seen<?", new String[]{String.valueOf(pcut)});
            if (s.previewKeepLimit > 0) {
                String sel = "_id IN (SELECT _id FROM " + T + " WHERE preview IS NOT NULL ORDER BY last_seen DESC, _id DESC LIMIT -1 OFFSET " + s.previewKeepLimit + ")";
                p.previewsOverLimit = dropPreviews(sel, null);
            }
            long cap = s.previewSpaceBytes();
            if (cap > 0) p.previewsOverSpace = trimPreviewSpace(cap);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return p;
    }

    /** Drops the least recently seen previews until their total size fits {@code cap}. */
    private int trimPreviewSpace(long cap) {
        long total = previewBytes();
        if (total <= cap) return 0;
        List<Long> drop = new ArrayList<>();
        try (Cursor c = db.query(T, new String[]{"_id", "preview_bytes"}, "preview IS NOT NULL", null, null, null, "last_seen ASC, _id ASC")) {
            while (total > cap && c.moveToNext()) {
                drop.add(c.getLong(0));
                total -= c.getLong(1);
            }
        }
        for (Long id : drop) dropPreviews("_id=?", new String[]{String.valueOf(id)});
        return drop.size();
    }
}
