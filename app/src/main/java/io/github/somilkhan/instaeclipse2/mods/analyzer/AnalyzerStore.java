package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Local Analyzer database in Instagram's own files dir ({@code files/eclipse/analyzer/analyzer.db}).
 * Nothing here is ever uploaded or shared; every row belongs to the signed-in account
 * ({@code self_id}) whose own lists were opened on this device.
 *
 * <ul>
 *   <li>{@code accounts}: the current baseline of each list (followers / following).</li>
 *   <li>{@code lists}: per list, when it was last captured and whether that baseline is complete.</li>
 *   <li>{@code events}: the change log (new / lost followers and follows, profile changes, your own
 *       follows and unfollows).</li>
 *   <li>{@code runs}: the update log, one row per snapshot.</li>
 *   <li>{@code keep}: the keep list (accounts you chose to ignore).</li>
 *   <li>{@code full_starts}: start times of Full updates, for the rate limit.</li>
 *   <li>{@code kv}: small values (last account, last reminder, Full update notice).</li>
 * </ul>
 */
public final class AnalyzerStore {

    /** One update-log row. */
    public static final class Run {
        public long ts;
        public String kind, source;
        public int count, gained, lost, renamed;
        public boolean complete;
    }

    /** One keep-list row. */
    public static final class Kept {
        public String userId, username;
        public long added;
    }

    public static final String QUICK = "quick", FULL = "full";
    static final int MAX_RUNS = 500;
    private static final int VERSION = 1;

    private final File dir;
    private final SQLiteDatabase db;

    public AnalyzerStore(File dir) {
        this.dir = dir;
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        db = SQLiteDatabase.openOrCreateDatabase(new File(dir, "analyzer.db"), null);
        migrate();
    }

    private void migrate() {
        if (db.getVersion() >= VERSION) return;
        db.execSQL("CREATE TABLE IF NOT EXISTS accounts (self_id TEXT NOT NULL, kind TEXT NOT NULL, user_id TEXT NOT NULL, "
                + "username TEXT, full_name TEXT, pos INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(self_id, kind, user_id))");
        db.execSQL("CREATE TABLE IF NOT EXISTS lists (self_id TEXT NOT NULL, kind TEXT NOT NULL, captured_at INTEGER NOT NULL, "
                + "complete INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(self_id, kind))");
        db.execSQL("CREATE TABLE IF NOT EXISTS events (_id INTEGER PRIMARY KEY AUTOINCREMENT, self_id TEXT NOT NULL, kind TEXT, "
                + "type TEXT NOT NULL, user_id TEXT, username TEXT, full_name TEXT, old_value TEXT, ts INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS events_self_ts ON events(self_id, ts)");
        db.execSQL("CREATE TABLE IF NOT EXISTS runs (_id INTEGER PRIMARY KEY AUTOINCREMENT, self_id TEXT NOT NULL, kind TEXT NOT NULL, "
                + "source TEXT NOT NULL, ts INTEGER NOT NULL, count INTEGER NOT NULL, complete INTEGER NOT NULL, "
                + "gained INTEGER NOT NULL, lost INTEGER NOT NULL, renamed INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS keep (self_id TEXT NOT NULL, user_id TEXT NOT NULL, username TEXT, "
                + "added INTEGER NOT NULL, PRIMARY KEY(self_id, user_id))");
        db.execSQL("CREATE TABLE IF NOT EXISTS full_starts (self_id TEXT NOT NULL, ts INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS kv (k TEXT PRIMARY KEY, v TEXT)");
        db.setVersion(VERSION);
    }

    public File dir() { return dir; }

    public synchronized void close() { db.close(); }

    // ---- baselines + snapshots ----

    public synchronized AnalyzerDiff.Baseline baseline(String self, String kind) {
        AnalyzerDiff.Baseline b = new AnalyzerDiff.Baseline();
        try (Cursor c = db.query("lists", new String[]{"captured_at", "complete"}, "self_id=? AND kind=?",
                new String[]{self, kind}, null, null, null)) {
            if (!c.moveToFirst()) return b;
            b.capturedAt = c.getLong(0);
            b.complete = c.getInt(1) != 0;
        }
        try (Cursor c = db.query("accounts", new String[]{"user_id", "username", "full_name"}, "self_id=? AND kind=?",
                new String[]{self, kind}, null, null, "pos ASC")) {
            while (c.moveToNext()) b.accounts.put(c.getString(0), new AnalyzerDiff.Account(c.getString(0), c.getString(1), c.getString(2)));
        }
        return b;
    }

    /** Compares {@code snapshot} with the stored baseline and stores the result (one transaction). */
    public synchronized AnalyzerDiff.Result applySnapshot(String self, String kind, Map<String, AnalyzerDiff.Account> snapshot,
                                                          boolean complete, String source, AnalyzerSettings s, long now) {
        AnalyzerDiff.Baseline base = baseline(self, kind);
        AnalyzerDiff.Options o = new AnalyzerDiff.Options();
        o.profileChanges = s == null || s.profileChanges;
        o.keep = keepIds(self);
        o.ownLosses = ownLossesSince(self, kind, base.capturedAt);
        AnalyzerDiff.Result r = AnalyzerDiff.compare(kind, base, snapshot, complete, o, now);
        db.beginTransaction();
        try {
            db.delete("accounts", "self_id=? AND kind=?", new String[]{self, kind});
            int pos = 0;
            for (AnalyzerDiff.Account a : r.next.accounts.values()) {
                ContentValues v = new ContentValues();
                v.put("self_id", self);
                v.put("kind", kind);
                v.put("user_id", a.id);
                v.put("username", a.username);
                v.put("full_name", a.fullName);
                v.put("pos", pos++);
                db.insert("accounts", null, v);
            }
            ContentValues l = new ContentValues();
            l.put("self_id", self);
            l.put("kind", kind);
            l.put("captured_at", now);
            l.put("complete", r.next.complete ? 1 : 0);
            db.insertWithOnConflict("lists", null, l, SQLiteDatabase.CONFLICT_REPLACE);
            for (AnalyzerDiff.Event e : r.events) insertEvent(self, e);
            ContentValues run = new ContentValues();
            run.put("self_id", self);
            run.put("kind", kind);
            run.put("source", source);
            run.put("ts", now);
            run.put("count", snapshot.size());
            run.put("complete", complete ? 1 : 0);
            run.put("gained", r.gained);
            run.put("lost", r.lost);
            run.put("renamed", r.renamed);
            db.insert("runs", null, run);
            db.execSQL("DELETE FROM runs WHERE _id IN (SELECT _id FROM runs ORDER BY ts DESC, _id DESC LIMIT -1 OFFSET " + MAX_RUNS + ")");
            put("last_self", self);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return r;
    }

    private void insertEvent(String self, AnalyzerDiff.Event e) {
        ContentValues v = new ContentValues();
        v.put("self_id", self);
        v.put("kind", e.kind);
        v.put("type", e.type);
        v.put("user_id", e.userId);
        v.put("username", e.username);
        v.put("full_name", e.fullName);
        v.put("old_value", e.oldValue);
        v.put("ts", e.ts);
        db.insert("events", null, v);
    }

    public synchronized int count(String self, String kind) {
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM accounts WHERE self_id=? AND kind=?", new String[]{self, kind})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Newest snapshot time of any list of {@code self} (0 = none). */
    public synchronized long lastSnapshot(String self) {
        try (Cursor c = db.rawQuery("SELECT COALESCE(MAX(captured_at),0) FROM lists WHERE self_id=?", new String[]{self})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        }
    }

    /** Accounts with Analyzer data on this device. */
    public synchronized List<String> accounts() {
        Set<String> out = new LinkedHashSet<>();
        String last = get("last_self");
        if (last != null) out.add(last);
        try (Cursor c = db.rawQuery("SELECT self_id FROM lists UNION SELECT self_id FROM events UNION SELECT self_id FROM keep", null)) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return new ArrayList<>(out);
    }

    // ---- change log ----

    /** Your own follow / unfollow / remove (analyzer_own_actions). */
    public synchronized void logOwnAction(String self, String type, String userId, String username, long now) {
        insertEvent(self, new AnalyzerDiff.Event(null, type, userId, username, null, null, now));
    }

    /** Ids whose loss from {@code kind} you caused yourself after {@code since}. */
    synchronized Set<String> ownLossesSince(String self, String kind, long since) {
        String type = AnalyzerDiff.FOLLOWING.equals(kind) ? AnalyzerDiff.OWN_UNFOLLOW : AnalyzerDiff.OWN_REMOVE;
        Set<String> out = new HashSet<>();
        try (Cursor c = db.query("events", new String[]{"user_id"}, "self_id=? AND type=? AND ts>=?",
                new String[]{self, type, String.valueOf(since)}, null, null, null)) {
            while (c.moveToNext()) if (c.getString(0) != null) out.add(c.getString(0));
        }
        return out;
    }

    /** Newest first; {@code types} null = every type. */
    public synchronized List<AnalyzerDiff.Event> events(String self, Set<String> types, int limit, int offset) {
        StringBuilder where = new StringBuilder("self_id=?");
        List<String> args = new ArrayList<>();
        args.add(self);
        if (types != null && !types.isEmpty()) {
            where.append(" AND type IN (");
            int i = 0;
            for (String t : types) { where.append(i++ == 0 ? "?" : ",?"); args.add(t); }
            where.append(")");
        }
        List<AnalyzerDiff.Event> out = new ArrayList<>();
        try (Cursor c = db.query("events", new String[]{"kind", "type", "user_id", "username", "full_name", "old_value", "ts"},
                where.toString(), args.toArray(new String[0]), null, null, "ts DESC, _id DESC", offset + "," + limit)) {
            while (c.moveToNext())
                out.add(new AnalyzerDiff.Event(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getLong(6)));
        }
        return out;
    }

    /** Applies "Keep changes for": deletes change-log rows older than the cutoff (0 = keep all). */
    public synchronized int prune(long cutoff) {
        if (cutoff <= 0) return 0;
        return db.delete("events", "ts<?", new String[]{String.valueOf(cutoff)});
    }

    // ---- update log ----

    public synchronized List<Run> runs(String self, int limit) {
        List<Run> out = new ArrayList<>();
        try (Cursor c = db.query("runs", new String[]{"ts", "kind", "source", "count", "complete", "gained", "lost", "renamed"},
                "self_id=?", new String[]{self}, null, null, "ts DESC, _id DESC", String.valueOf(limit))) {
            while (c.moveToNext()) {
                Run r = new Run();
                r.ts = c.getLong(0);
                r.kind = c.getString(1);
                r.source = c.getString(2);
                r.count = c.getInt(3);
                r.complete = c.getInt(4) != 0;
                r.gained = c.getInt(5);
                r.lost = c.getInt(6);
                r.renamed = c.getInt(7);
                out.add(r);
            }
        }
        return out;
    }

    // ---- Full update rate limit ----

    public synchronized void markFullStart(String self, long now) {
        ContentValues v = new ContentValues();
        v.put("self_id", self);
        v.put("ts", now);
        db.insert("full_starts", null, v);
        db.delete("full_starts", "ts<?", new String[]{String.valueOf(now - 7 * AnalyzerSettings.DAY_MS)});
    }

    /** Full update start times of the last week, any account (the limit is per device). */
    public synchronized long[] fullStarts() {
        try (Cursor c = db.rawQuery("SELECT ts FROM full_starts ORDER BY ts DESC LIMIT 50", null)) {
            long[] out = new long[c.getCount()];
            int i = 0;
            while (c.moveToNext()) out[i++] = c.getLong(0);
            return out;
        }
    }

    // ---- keep list ----

    public synchronized void keep(String self, String userId, String username, long now) {
        if (userId == null) return;
        ContentValues v = new ContentValues();
        v.put("self_id", self);
        v.put("user_id", userId);
        v.put("username", username);
        v.put("added", now);
        db.insertWithOnConflict("keep", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized int unkeep(String self, String userId) {
        return db.delete("keep", "self_id=? AND user_id=?", new String[]{self, userId});
    }

    public synchronized Set<String> keepIds(String self) {
        Set<String> out = new HashSet<>();
        try (Cursor c = db.query("keep", new String[]{"user_id"}, "self_id=?", new String[]{self}, null, null, null)) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    public synchronized List<Kept> keepList(String self) {
        List<Kept> out = new ArrayList<>();
        try (Cursor c = db.query("keep", new String[]{"user_id", "username", "added"}, "self_id=?", new String[]{self},
                null, null, "added DESC")) {
            while (c.moveToNext()) {
                Kept k = new Kept();
                k.userId = c.getString(0);
                k.username = c.getString(1);
                k.added = c.getLong(2);
                out.add(k);
            }
        }
        return out;
    }

    // ---- clear ----

    /** analyzer_clear_account: every row of {@code self}; returns the number of rows deleted. */
    public synchronized int clearAccount(String self) {
        int n = 0;
        db.beginTransaction();
        try {
            String[] a = {self};
            // full_starts stays: clearing data must not reset the Full update rate limit
            for (String t : new String[]{"accounts", "lists", "events", "runs", "keep"})
                n += db.delete(t, "self_id=?", a);
            if (self.equals(get("last_self"))) db.delete("kv", "k=?", new String[]{"last_self"});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return n;
    }

    // ---- small values ----

    public synchronized String get(String k) {
        try (Cursor c = db.query("kv", new String[]{"v"}, "k=?", new String[]{k}, null, null, null)) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    public synchronized long getLong(String k) {
        try { String v = get(k); return v != null ? Long.parseLong(v) : 0; } catch (NumberFormatException e) { return 0; }
    }

    public synchronized void put(String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("k", k);
        cv.put("v", v);
        db.insertWithOnConflict("kv", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
