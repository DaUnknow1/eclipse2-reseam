package io.github.somilkhan.instaeclipse2.mods.analyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure comparison of two snapshots of one of your own lists (no Android types; unit-tested in
 * AnalyzerDiffTest).
 *
 * <p>A snapshot is what Instagram had already loaded into your Followers or Following list when you
 * left it. It is {@code complete} when the list's pager had no further page (you scrolled to the
 * end, the list is short, or a Full update loaded every page). From that:
 * <ul>
 *   <li>Someone in the new snapshot who is not in the baseline is a new follower / new follow, but
 *       only when the baseline was complete (otherwise they may simply sit further down the list).</li>
 *   <li>Someone in the baseline who is missing from the new snapshot is an unfollow only when the
 *       new snapshot is complete.</li>
 *   <li>A changed username or name of the same account id is a profile change (optional).</li>
 *   <li>Accounts on your keep list never produce an entry, and a loss you caused yourself (you
 *       unfollowed them / removed them as a follower, see {@link AnalyzerOwnActions}) is not
 *       reported a second time.</li>
 * </ul>
 */
public final class AnalyzerDiff {
    private AnalyzerDiff() {}

    /** List kinds. */
    public static final String FOLLOWERS = "followers", FOLLOWING = "following";

    /** Event types. */
    public static final String GAINED = "gained", LOST = "lost", USERNAME = "username", NAME = "name",
            OWN_FOLLOW = "own_follow", OWN_UNFOLLOW = "own_unfollow", OWN_REMOVE = "own_remove";

    /** One account of a list. */
    public static final class Account {
        public final String id, username, fullName;

        public Account(String id, String username, String fullName) {
            this.id = id;
            this.username = username;
            this.fullName = fullName;
        }

        @Override public boolean equals(Object o) {
            if (!(o instanceof Account)) return false;
            Account a = (Account) o;
            return Objects.equals(id, a.id) && Objects.equals(username, a.username) && Objects.equals(fullName, a.fullName);
        }

        @Override public int hashCode() { return Objects.hash(id, username, fullName); }
    }

    /** One noticed change. {@code oldValue} is the previous username / name for profile changes. */
    public static final class Event {
        public final String kind, type, userId, username, fullName, oldValue;
        public final long ts;

        public Event(String kind, String type, String userId, String username, String fullName, String oldValue, long ts) {
            this.kind = kind;
            this.type = type;
            this.userId = userId;
            this.username = username;
            this.fullName = fullName;
            this.oldValue = oldValue;
            this.ts = ts;
        }
    }

    /** The stored state of one list: who is in it, and whether that was a complete list. */
    public static final class Baseline {
        public final Map<String, Account> accounts = new LinkedHashMap<>();
        public boolean complete;
        /** 0 = no snapshot yet. */
        public long capturedAt;
    }

    /** What one snapshot changed. */
    public static final class Result {
        public final List<Event> events = new ArrayList<>();
        /** The baseline to store after this snapshot. */
        public final Baseline next = new Baseline();
        public boolean first;
        public int gained, lost, renamed;
    }

    /** Options of one comparison. */
    public static final class Options {
        public boolean profileChanges = true;
        public Set<String> keep = Collections.emptySet();
        /** Ids whose loss you caused yourself since the baseline (no LOST entry for them). */
        public Set<String> ownLosses = Collections.emptySet();
    }

    /**
     * Compares {@code snapshot} (ids already loaded, in list order) with {@code base}.
     *
     * <p>The next baseline is the new snapshot when it is complete; otherwise the old baseline plus
     * the newly seen accounts (still a superset of the real list, so later new-follower checks stay
     * correct), with {@code complete} kept from the old baseline.
     */
    public static Result compare(String kind, Baseline base, Map<String, Account> snapshot, boolean complete,
                                 Options opt, long now) {
        Result r = new Result();
        Options o = opt != null ? opt : new Options();
        Baseline b = base != null ? base : new Baseline();
        r.first = b.capturedAt == 0;
        if (!r.first) {
            for (Account a : snapshot.values()) {
                Account old = b.accounts.get(a.id);
                if (o.keep.contains(a.id)) continue;
                if (old == null) {
                    if (b.complete) { r.events.add(ev(kind, GAINED, a, null, now)); r.gained++; }
                    continue;
                }
                if (!o.profileChanges) continue;
                if (a.username != null && old.username != null && !a.username.equals(old.username)) {
                    r.events.add(ev(kind, USERNAME, a, old.username, now));
                    r.renamed++;
                }
                if (a.fullName != null && old.fullName != null && !a.fullName.equals(old.fullName)) {
                    r.events.add(ev(kind, NAME, a, old.fullName, now));
                    r.renamed++;
                }
            }
            if (complete) {
                for (Account old : b.accounts.values()) {
                    if (snapshot.containsKey(old.id) || o.keep.contains(old.id) || o.ownLosses.contains(old.id)) continue;
                    r.events.add(ev(kind, LOST, old, null, now));
                    r.lost++;
                }
            }
        }
        if (complete) {
            for (Account a : snapshot.values()) r.next.accounts.put(a.id, merge(b.accounts.get(a.id), a));
            r.next.complete = true;
        } else {
            r.next.accounts.putAll(b.accounts);
            for (Account a : snapshot.values()) r.next.accounts.put(a.id, merge(b.accounts.get(a.id), a));
            r.next.complete = b.complete;
        }
        r.next.capturedAt = now;
        return r;
    }

    /** Newer values win, but a missing (null) field keeps the old one. */
    static Account merge(Account old, Account now) {
        if (old == null) return now;
        return new Account(now.id, now.username != null ? now.username : old.username,
                now.fullName != null ? now.fullName : old.fullName);
    }

    private static Event ev(String kind, String type, Account a, String oldValue, long now) {
        return new Event(kind, type, a.id, a.username, a.fullName, oldValue, now);
    }

    /** Snapshot map (id -> account) from FollowListExportHook's {username, full name, id} rows. */
    public static Map<String, Account> fromRows(Map<String, String[]> rows) {
        Map<String, Account> out = new LinkedHashMap<>();
        if (rows == null) return out;
        for (String[] u : rows.values()) {
            if (u == null || u.length < 3 || u[2] == null || !u[2].matches("\\d+")) continue;
            out.put(u[2], new Account(u[2], u[0], u[1]));
        }
        return out;
    }

    /** List kind for the FollowListFragment list-type enum constant name, or null for other tabs. */
    public static String kindOf(String enumName) {
        if (enumName == null) return null;
        switch (enumName) {
            case "FOLLOWERS": return FOLLOWERS;
            case "FOLLOWING": return FOLLOWING;
            default: return null;
        }
    }
}
