package io.github.somilkhan.instaeclipse2.mods.alerts;

/** Pure unlock-timeout logic for the fallback lock of the unsent log (unit tested). */
public final class UnlockWindow {
    public static final long DEFAULT_MS = 60_000;
    private final long windowMs;
    private long unlockedAt = Long.MIN_VALUE;

    public UnlockWindow(long windowMs) { this.windowMs = windowMs; }

    public synchronized void unlock(long now) { unlockedAt = now; }
    public synchronized void relock() { unlockedAt = Long.MIN_VALUE; }

    public synchronized boolean isUnlocked(long now) {
        return unlockedAt != Long.MIN_VALUE && now >= unlockedAt && now - unlockedAt < windowMs;
    }
}
