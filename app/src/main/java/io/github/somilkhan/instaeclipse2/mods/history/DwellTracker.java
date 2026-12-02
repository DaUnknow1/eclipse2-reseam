package io.github.somilkhan.instaeclipse2.mods.history;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Measures how long each item stays on screen. {@link #enter} starts the clock for an item (a
 * second enter while it is still on screen is ignored), {@link #exit} stops it and returns the
 * time on screen. Holds the item's model until it leaves, so the recorder reads it then.
 * Bounded: the oldest open item is dropped past {@code max} (a missed exit never leaks).
 */
public final class DwellTracker<T> {

    public static final class Visit<T> {
        public final String key;
        public final T model;
        public final long dwellMs;
        Visit(String key, T model, long dwellMs) { this.key = key; this.model = model; this.dwellMs = dwellMs; }
    }

    private static final class Open<T> {
        final T model; final long start;
        final java.util.Set<String> parts = new java.util.HashSet<>();
        Open(T model, long start) { this.model = model; this.start = start; }
    }

    private final int max;
    private final Map<String, Open<T>> open = new LinkedHashMap<>();

    public DwellTracker(int max) { this.max = Math.max(1, max); }

    public synchronized boolean isOpen(String key) { return key != null && open.containsKey(key); }

    public synchronized int size() { return open.size(); }

    /** Item came on screen at {@code now}. Returns false if it was already on screen. */
    public synchronized boolean enter(String key, T model, long now) {
        return enter(key, key, model, now);
    }

    /**
     * One part of an item came on screen (a feed post is several list rows sharing one Media). The
     * visit starts with the first visible part and ends when the last one leaves.
     */
    public synchronized boolean enter(String key, String part, T model, long now) {
        if (key == null) return false;
        Open<T> o = open.get(key);
        if (o != null) { o.parts.add(part); return false; }
        if (open.size() >= max) {
            String oldest = open.keySet().iterator().next();
            open.remove(oldest);
        }
        o = new Open<>(model, now);
        o.parts.add(part);
        open.put(key, o);
        return true;
    }

    /** Item left the screen at {@code now}: its visit, or null if it was not on screen. */
    public synchronized Visit<T> exit(String key, long now) {
        return exit(key, key, now);
    }

    /** One part left; returns the visit once no part of the item is on screen any more. */
    public synchronized Visit<T> exit(String key, String part, long now) {
        Open<T> o = key == null ? null : open.get(key);
        if (o == null) return null;
        o.parts.remove(part);
        if (!o.parts.isEmpty()) return null;
        open.remove(key);
        return new Visit<>(key, o.model, Math.max(0, now - o.start));
    }

    /** Everything leaves the screen (app backgrounded, screen closed). */
    public synchronized List<Visit<T>> exitAll(long now) {
        List<Visit<T>> out = new ArrayList<>();
        for (Map.Entry<String, Open<T>> e : open.entrySet())
            out.add(new Visit<>(e.getKey(), e.getValue().model, Math.max(0, now - e.getValue().start)));
        open.clear();
        return out;
    }
}
