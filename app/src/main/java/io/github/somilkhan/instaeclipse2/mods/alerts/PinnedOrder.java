package io.github.somilkhan.instaeclipse2.mods.alerts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Pure logic of "Pin any number of chats" (unit tested): the pinned-id list format and the inbox
 * reorder. Pinned chats move to the top in pin order (most recently pinned first); every other row
 * keeps Instagram's own order. Rows whose id is unknown are never moved.
 */
public final class PinnedOrder {
    private PinnedOrder() {}

    /** Ids from the stored newline-separated value, trimmed, empty and duplicate lines dropped. */
    public static List<String> parse(String stored) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (stored != null) for (String line : stored.split("\n")) {
            String t = line.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return new ArrayList<>(out);
    }

    public static String format(List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (id == null || id.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(id.trim());
        }
        return sb.toString();
    }

    /** Pins {@code id} (to the front) or unpins it; returns the new list. */
    public static List<String> toggle(List<String> pins, String id, boolean pin) {
        List<String> out = new ArrayList<>(pins);
        out.remove(id);
        if (pin) out.add(0, id);
        return out;
    }

    /**
     * Returns {@code rows} with pinned rows first, or {@code rows} itself (same instance) when
     * nothing moves, so callers can skip replacing Instagram's result.
     */
    public static <T> List<T> reorder(List<T> rows, List<String> pins, Function<T, String> idOf) {
        if (rows == null || rows.isEmpty() || pins == null || pins.isEmpty()) return rows;
        Map<String, Integer> rank = new HashMap<>();
        for (int i = 0; i < pins.size(); i++) rank.put(pins.get(i), i);
        List<T> pinned = new ArrayList<>();
        List<Integer> pinnedRank = new ArrayList<>();
        List<T> rest = new ArrayList<>(rows.size());
        for (T row : rows) {
            String id = row == null ? null : idOf.apply(row);
            Integer r = id == null ? null : rank.get(id);
            if (r == null) { rest.add(row); continue; }
            int at = 0;
            while (at < pinnedRank.size() && pinnedRank.get(at) <= r) at++;
            pinned.add(at, row);
            pinnedRank.add(at, r);
        }
        if (pinned.isEmpty()) return rows;
        List<T> out = new ArrayList<>(rows.size());
        out.addAll(pinned);
        out.addAll(rest);
        return out.equals(rows) && sameOrder(out, rows) ? rows : out;
    }

    private static <T> boolean sameOrder(List<T> a, List<T> b) {
        for (int i = 0; i < a.size(); i++) if (a.get(i) != b.get(i)) return false;
        return true;
    }

    static List<String> unmodifiable(List<String> l) { return Collections.unmodifiableList(l); }
}
