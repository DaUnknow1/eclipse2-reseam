package io.github.somilkhan.instaeclipse2.mods.browse;

/**
 * Reels watch time for "Scroll break". Time on the Reels screen adds up; a pause away from Reels
 * longer than {@link #RESET_AFTER_MS} starts over. Pure (times passed in), unit-tested.
 */
public final class ScrollBreakTimer {
    public static final long RESET_AFTER_MS = 2 * 60_000L;

    private long watched, enteredAt = -1, leftAt = -1, dueAt;

    public void enter(long now) {
        if (enteredAt >= 0) return;
        if (leftAt >= 0 && now - leftAt > RESET_AFTER_MS) { watched = 0; dueAt = 0; }
        enteredAt = now;
    }

    public void leave(long now) {
        if (enteredAt < 0) return;
        watched += Math.max(0, now - enteredAt);
        enteredAt = -1;
        leftAt = now;
    }

    public long watched(long now) {
        return watched + (enteredAt >= 0 ? Math.max(0, now - enteredAt) : 0);
    }

    /** True when a break is due after {@code limitMs} of watching (each limit fires once). */
    public boolean due(long now, long limitMs) {
        if (limitMs <= 0 || enteredAt < 0) return false;
        long target = dueAt > 0 ? dueAt : limitMs;
        return watched(now) >= target;
    }

    /** After a break prompt: the next one comes {@code moreMs} later. */
    public void snooze(long now, long moreMs) {
        dueAt = watched(now) + Math.max(60_000L, moreMs);
    }

    public void reset() {
        watched = 0;
        dueAt = 0;
        enteredAt = -1;
        leftAt = -1;
    }
}
