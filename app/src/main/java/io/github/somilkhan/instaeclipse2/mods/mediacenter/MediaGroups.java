package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure grouping/filtering for the Media Center lists. Unit-tested. */
public final class MediaGroups {
    private MediaGroups() {}

    /** Type filter tabs: index 0 = all. */
    public static final String[] KINDS = {null, MediaNames.KIND_PHOTO, MediaNames.KIND_VIDEO, MediaNames.KIND_AUDIO};

    /** Account folder of one owner. */
    public static final class Account {
        public final String owner;
        public final List<MediaIndex.Item> items = new ArrayList<>();
        public long latest;

        Account(String owner) { this.owner = owner; }
    }

    /**
     * Groups items by account; accounts ordered by their newest download, items keep input order.
     * Items without a known owner go into a "" account listed last.
     */
    public static List<Account> byAccount(List<MediaIndex.Item> items) {
        Map<String, Account> map = new LinkedHashMap<>();
        for (MediaIndex.Item i : items) {
            String key = i.owner == null ? "" : i.owner.toLowerCase(Locale.ROOT);
            Account a = map.get(key);
            if (a == null) { a = new Account(i.owner == null ? "" : i.owner); map.put(key, a); }
            a.items.add(i);
            a.latest = Math.max(a.latest, i.savedAt);
        }
        List<Account> out = new ArrayList<>(map.values());
        out.sort((x, y) -> {
            if (x.owner.isEmpty() != y.owner.isEmpty()) return x.owner.isEmpty() ? 1 : -1;
            return Long.compare(y.latest, x.latest);
        });
        return out;
    }

    /** Items of {@code kind} (null = all) whose owner/filename contains {@code query} (null = any). */
    public static List<MediaIndex.Item> filter(List<MediaIndex.Item> items, String kind, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<MediaIndex.Item> out = new ArrayList<>();
        for (MediaIndex.Item i : items) {
            if (kind != null && !kind.equals(i.kind)) continue;
            if (!q.isEmpty()) {
                String o = i.owner == null ? "" : i.owner.toLowerCase(Locale.ROOT);
                String f = i.filename == null ? "" : i.filename.toLowerCase(Locale.ROOT);
                if (!o.contains(q) && !f.contains(q)) continue;
            }
            out.add(i);
        }
        return out;
    }

    /** "12 photos · 3 videos" style counts per kind: [photo, video, audio]. */
    public static int[] counts(List<MediaIndex.Item> items) {
        int[] c = new int[3];
        for (MediaIndex.Item i : items) {
            if (MediaNames.KIND_PHOTO.equals(i.kind)) c[0]++;
            else if (MediaNames.KIND_VIDEO.equals(i.kind)) c[1]++;
            else if (MediaNames.KIND_AUDIO.equals(i.kind)) c[2]++;
        }
        return c;
    }
}
