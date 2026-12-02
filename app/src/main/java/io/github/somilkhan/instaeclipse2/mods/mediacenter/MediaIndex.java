package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Downloads index behind the Media Center: one row per file Eclipse saved (written by
 * {@link MediaCenterSink} on every successful save, plus a folder backfill), and named collections
 * with many-to-many membership. Exists in each process that saves (Instagram and the companion);
 * Instagram imports the companion's rows through {@link MediaCenterProvider}.
 */
public final class MediaIndex extends SQLiteOpenHelper {
    static final String DB = "eclipse_media_center.db";
    private static final int VERSION = 1;

    public static final String ORIGIN_HOST = "host", ORIGIN_COMPANION = "companion";

    private static volatile MediaIndex instance;

    public static MediaIndex get(Context ctx) {
        MediaIndex i = instance;
        if (i != null) return i;
        synchronized (MediaIndex.class) {
            if (instance == null) {
                Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
                instance = new MediaIndex(app, DB);
            }
            return instance;
        }
    }

    /** Separate instance on a named (or in-memory, when null) database. Used by tests. */
    public MediaIndex(Context ctx, String name) {
        super(ctx, name, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE items (id INTEGER PRIMARY KEY AUTOINCREMENT, location TEXT NOT NULL UNIQUE,"
                + " origin TEXT NOT NULL, uri TEXT, filename TEXT, mime TEXT, kind TEXT, owner TEXT,"
                + " source_type TEXT, media_id TEXT, code TEXT, slide INTEGER DEFAULT 0, size INTEGER DEFAULT 0,"
                + " saved_at INTEGER, taken_at INTEGER DEFAULT 0, remote_id INTEGER DEFAULT 0, token TEXT)");
        db.execSQL("CREATE INDEX items_owner ON items(owner)");
        db.execSQL("CREATE INDEX items_saved ON items(saved_at)");
        db.execSQL("CREATE TABLE collections (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " name TEXT NOT NULL UNIQUE COLLATE NOCASE, created INTEGER)");
        db.execSQL("CREATE TABLE members (collection_id INTEGER NOT NULL REFERENCES collections(id) ON DELETE CASCADE,"
                + " item_id INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE, added INTEGER,"
                + " PRIMARY KEY (collection_id, item_id))");
        db.execSQL("CREATE TABLE meta (k TEXT PRIMARY KEY, v TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    // ── Items ───────────────────────────────────────────────────────────────

    public static final class Item {
        public long id;
        public String location, origin = ORIGIN_HOST, token, uri, filename, mime, kind, owner, sourceType, mediaId, code;
        public int slide;
        public long size, savedAt, takenAt, remoteId;

        /** Best date for display/sorting: the post's date when known, else the save date. */
        public long date() { return takenAt > 0 ? takenAt : savedAt; }

        public String originalUrl() { return MediaNames.originalUrl(sourceType, owner, mediaId, code); }

        /** Fills owner/type/id/kind from the filename when they are missing. */
        public Item complete() {
            MediaNames.Parsed p = MediaNames.parse(filename);
            if (owner == null || owner.isEmpty()) owner = p.owner;
            if (sourceType == null) sourceType = p.type;
            if (mediaId == null) mediaId = p.mediaId;
            if (slide == 0) slide = p.slide;
            if (mime == null || mime.isEmpty()) mime = MediaNames.mimeFor(filename);
            if (kind == null) kind = MediaNames.kind(mime, filename);
            if (takenAt <= 0) takenAt = MediaNames.idToMillis(mediaId);
            if (savedAt <= 0) savedAt = System.currentTimeMillis();
            return this;
        }
    }

    /** Inserts or refreshes the row for {@code item.location}; returns its id. */
    public synchronized long record(Item item) {
        item.complete();
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("location", item.location);
        v.put("origin", item.origin);
        v.put("uri", item.uri);
        v.put("filename", item.filename);
        v.put("mime", item.mime);
        v.put("kind", item.kind);
        v.put("owner", item.owner);
        v.put("source_type", item.sourceType);
        v.put("media_id", item.mediaId);
        v.put("code", item.code);
        v.put("slide", item.slide);
        v.put("size", item.size);
        v.put("saved_at", item.savedAt);
        v.put("taken_at", item.takenAt);
        v.put("remote_id", item.remoteId);
        long existing = idOf(item.location);
        if (existing <= 0 || item.token == null) {
            String keep = existing > 0 ? tokenOf(existing) : null;
            item.token = keep != null ? keep : (item.token != null ? item.token : newToken());
        }
        v.put("token", item.token);
        if (existing > 0) {
            db.update("items", v, "id=?", new String[]{String.valueOf(existing)});
            item.id = existing;
        } else {
            item.id = db.insert("items", null, v);
        }
        return item.id;
    }

    public synchronized long idOf(String location) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM items WHERE location=?", new String[]{location})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    private String tokenOf(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT token FROM items WHERE id=?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() && !c.isNull(0) ? c.getString(0) : null;
        }
    }

    private static final java.security.SecureRandom RNG = new java.security.SecureRandom();

    /** Random capability token for provider URIs of companion-saved files. */
    static String newToken() {
        byte[] b = new byte[16];
        RNG.nextBytes(b);
        StringBuilder sb = new StringBuilder(32);
        for (byte x : b) sb.append(String.format(java.util.Locale.US, "%02x", x));
        return sb.toString();
    }

    public synchronized void setUri(String location, String uri) {
        ContentValues v = new ContentValues();
        v.put("uri", uri);
        getWritableDatabase().update("items", v, "location=?", new String[]{location});
    }

    public synchronized boolean delete(long id) {
        return getWritableDatabase().delete("items", "id=?", new String[]{String.valueOf(id)}) > 0;
    }

    public synchronized Item item(long id) {
        List<Item> l = query("SELECT * FROM items WHERE id=?", String.valueOf(id));
        return l.isEmpty() ? null : l.get(0);
    }

    /** Filter for {@link #items}: null fields match everything. */
    public static final class Filter {
        public String kind, owner;
        public long collectionId;
        public long sinceId;
        public String origin;
    }

    /** Items newest first. */
    public synchronized List<Item> items(Filter f) {
        StringBuilder sql = new StringBuilder("SELECT i.* FROM items i");
        List<String> args = new ArrayList<>();
        if (f != null && f.collectionId > 0) {
            sql.append(" JOIN members m ON m.item_id=i.id AND m.collection_id=?");
            args.add(String.valueOf(f.collectionId));
        }
        sql.append(" WHERE 1=1");
        if (f != null && f.kind != null) { sql.append(" AND i.kind=?"); args.add(f.kind); }
        if (f != null && f.owner != null) { sql.append(" AND IFNULL(i.owner,'')=?"); args.add(f.owner); }
        if (f != null && f.origin != null) { sql.append(" AND i.origin=?"); args.add(f.origin); }
        if (f != null && f.sinceId > 0) { sql.append(" AND i.id>?"); args.add(String.valueOf(f.sinceId)); }
        sql.append(" ORDER BY i.saved_at DESC, i.id DESC");
        return query(sql.toString(), args.toArray(new String[0]));
    }

    public synchronized int count() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM items", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Locations of every row of an origin (for pruning rows whose file was removed elsewhere). */
    public synchronized Map<String, Long> locations(String origin) {
        Map<String, Long> out = new LinkedHashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT location, id FROM items WHERE origin=?", new String[]{origin})) {
            while (c.moveToNext()) out.put(c.getString(0), c.getLong(1));
        }
        return out;
    }

    public synchronized long maxRemoteId() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT MAX(remote_id) FROM items WHERE origin=?",
                new String[]{ORIGIN_COMPANION})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    private List<Item> query(String sql, String... args) {
        List<Item> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) out.add(read(c));
        }
        return out;
    }

    private static Item read(Cursor c) {
        Item i = new Item();
        i.id = c.getLong(c.getColumnIndexOrThrow("id"));
        i.location = str(c, "location");
        i.origin = str(c, "origin");
        i.uri = str(c, "uri");
        i.token = str(c, "token");
        i.filename = str(c, "filename");
        i.mime = str(c, "mime");
        i.kind = str(c, "kind");
        i.owner = str(c, "owner");
        i.sourceType = str(c, "source_type");
        i.mediaId = str(c, "media_id");
        i.code = str(c, "code");
        i.slide = c.getInt(c.getColumnIndexOrThrow("slide"));
        i.size = c.getLong(c.getColumnIndexOrThrow("size"));
        i.savedAt = c.getLong(c.getColumnIndexOrThrow("saved_at"));
        i.takenAt = c.getLong(c.getColumnIndexOrThrow("taken_at"));
        i.remoteId = c.getLong(c.getColumnIndexOrThrow("remote_id"));
        return i;
    }

    private static String str(Cursor c, String col) {
        int i = c.getColumnIndexOrThrow(col);
        return c.isNull(i) ? null : c.getString(i);
    }

    // ── Collections ─────────────────────────────────────────────────────────

    public static final class Collection {
        public final long id;
        public final String name;
        public final int count;

        Collection(long id, String name, int count) { this.id = id; this.name = name; this.count = count; }
    }

    /** Trimmed, single-line, at most 60 chars; null when nothing usable is left. */
    public static String cleanName(String name) {
        if (name == null) return null;
        String n = name.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (n.length() > 60) n = n.substring(0, 60).trim();
        return n.isEmpty() ? null : n;
    }

    /** Creates a collection (or returns the existing one with the same name, any case). */
    public synchronized long createCollection(String name) {
        String n = cleanName(name);
        if (n == null) return 0;
        long existing = collectionId(n);
        if (existing > 0) return existing;
        ContentValues v = new ContentValues();
        v.put("name", n);
        v.put("created", System.currentTimeMillis());
        return getWritableDatabase().insert("collections", null, v);
    }

    public synchronized long collectionId(String name) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM collections WHERE name=? COLLATE NOCASE",
                new String[]{name == null ? "" : name.trim()})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    /** False when the name is empty or taken by another collection. */
    public synchronized boolean renameCollection(long id, String name) {
        String n = cleanName(name);
        if (n == null) return false;
        long other = collectionId(n);
        if (other > 0 && other != id) return false;
        ContentValues v = new ContentValues();
        v.put("name", n);
        return getWritableDatabase().update("collections", v, "id=?", new String[]{String.valueOf(id)}) == 1;
    }

    /** Deletes the collection only; its files stay in the Media Center. */
    public synchronized boolean deleteCollection(long id) {
        boolean ok = getWritableDatabase().delete("collections", "id=?", new String[]{String.valueOf(id)}) == 1;
        if (ok && String.valueOf(id).equals(meta("default_collection"))) setMeta("default_collection", null);
        return ok;
    }

    public synchronized List<Collection> collections() {
        List<Collection> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT c.id, c.name, COUNT(m.item_id) FROM collections c"
                + " LEFT JOIN members m ON m.collection_id=c.id GROUP BY c.id ORDER BY c.name COLLATE NOCASE", null)) {
            while (c.moveToNext()) out.add(new Collection(c.getLong(0), c.getString(1), c.getInt(2)));
        }
        return out;
    }

    public synchronized boolean addToCollection(long collectionId, long itemId) {
        if (collectionId <= 0 || itemId <= 0) return false;
        ContentValues v = new ContentValues();
        v.put("collection_id", collectionId);
        v.put("item_id", itemId);
        v.put("added", System.currentTimeMillis());
        try {
            return getWritableDatabase().insertWithOnConflict("members", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
        } catch (Throwable t) { return false; }
    }

    public synchronized boolean removeFromCollection(long collectionId, long itemId) {
        return getWritableDatabase().delete("members", "collection_id=? AND item_id=?",
                new String[]{String.valueOf(collectionId), String.valueOf(itemId)}) > 0;
    }

    /** Moves items from one collection to another (from = 0: just adds them to {@code to}). */
    public synchronized int move(List<Long> itemIds, long from, long to) {
        int moved = 0;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (Long id : itemIds) {
                if (id == null) continue;
                if (to > 0) addToCollection(to, id);
                if (from > 0 && from != to) removeFromCollection(from, id);
                moved++;
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        return moved;
    }

    /** Collection ids that contain {@code itemId}. */
    public synchronized List<Long> collectionsOf(long itemId) {
        List<Long> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT collection_id FROM members WHERE item_id=?",
                new String[]{String.valueOf(itemId)})) {
            while (c.moveToNext()) out.add(c.getLong(0));
        }
        return Collections.unmodifiableList(out);
    }

    // ── Meta ────────────────────────────────────────────────────────────────

    public synchronized String meta(String key) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT v FROM meta WHERE k=?", new String[]{key})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    public synchronized void setMeta(String key, String value) {
        if (value == null) { getWritableDatabase().delete("meta", "k=?", new String[]{key}); return; }
        ContentValues v = new ContentValues();
        v.put("k", key);
        v.put("v", value);
        getWritableDatabase().insertWithOnConflict("meta", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public long defaultCollection() {
        try { String v = meta("default_collection"); return v == null ? 0 : Long.parseLong(v); }
        catch (NumberFormatException e) { return 0; }
    }

    public void setDefaultCollection(long id) { setMeta("default_collection", id > 0 ? String.valueOf(id) : null); }
}
