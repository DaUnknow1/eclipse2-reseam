package io.github.somilkhan.instaeclipse2.mods.analyzer;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

/**
 * Snapshot of the Analyzer settings plus the pure timing rules (retention, reminder, Full update
 * rate limit), so the store and the hooks never read the catalog halfway through a change and tests
 * can build one directly (AnalyzerSettingsTest).
 */
public final class AnalyzerSettings {

    static final long HOUR_MS = 60L * 60 * 1000;
    static final long DAY_MS = 24 * HOUR_MS;

    /** "Keep changes for" choice index -> days (0 = keep forever). */
    static final int[] KEEP_DAYS = {0, 7, 30, 90, 365};
    /** "Update reminder" choice index -> days (0 = off). */
    static final int[] REMINDER_DAYS = {0, 1, 3, 7, 30};

    /** Hard floor of the Full update rate limit, whatever the stored value says. */
    static final int MIN_FULL_INTERVAL_HOURS = 6;
    /** Hard cap of pages one Full update may request, whatever the stored value says. */
    static final int MAX_FULL_PAGES = 200;
    /** At most this many Full updates per rolling day, on top of the interval. */
    static final int MAX_FULL_PER_DAY = 2;

    public boolean enabled;
    public boolean profileChanges;
    public boolean ownActions;
    public int keepDays;
    public int reminderDays;
    public boolean fullUpdate;
    public boolean fullReadyNotify;
    public int fullIntervalHours;
    public int fullMaxPages;
    public boolean profileButton;

    public static int keepDays(int choice) {
        return choice >= 0 && choice < KEEP_DAYS.length ? KEEP_DAYS[choice] : 0;
    }

    public static int reminderDays(int choice) {
        return choice >= 0 && choice < REMINDER_DAYS.length ? REMINDER_DAYS[choice] : 0;
    }

    public static AnalyzerSettings fromCatalog() {
        AnalyzerSettings s = new AnalyzerSettings();
        s.enabled = FeatureCatalog.on("analyzer_quick_check");
        s.profileChanges = FeatureCatalog.on("analyzer_profile_changes");
        s.ownActions = FeatureCatalog.on("analyzer_own_actions");
        s.keepDays = keepDays(FeatureCatalog.num("analyzer_keep_changes"));
        s.reminderDays = reminderDays(FeatureCatalog.num("analyzer_reminder"));
        s.fullUpdate = FeatureCatalog.on("analyzer_full_update");
        s.fullReadyNotify = FeatureCatalog.on("analyzer_full_ready_notify");
        s.fullIntervalHours = FeatureCatalog.num("analyzer_safety");
        s.fullMaxPages = FeatureCatalog.num("analyzer_full_max_pages");
        s.profileButton = FeatureCatalog.on("analyzer_profile_button");
        return s;
    }

    /** Events older than this are deleted; 0 = keep forever. */
    public long eventCutoff(long now) {
        return keepDays > 0 ? now - keepDays * DAY_MS : 0;
    }

    /** Effective Full update interval: never below {@link #MIN_FULL_INTERVAL_HOURS}. */
    public long fullIntervalMs() {
        return Math.max(MIN_FULL_INTERVAL_HOURS, fullIntervalHours) * HOUR_MS;
    }

    /** Effective page cap: 1..{@link #MAX_FULL_PAGES}. */
    public int pageCap() {
        return Math.max(1, Math.min(MAX_FULL_PAGES, fullMaxPages));
    }

    /**
     * Milliseconds until the next Full update is allowed; 0 = allowed now; -1 = the switch is off.
     * {@code recentStarts}: start times of earlier Full updates (any order).
     */
    public long fullUpdateWait(long[] recentStarts, long now) {
        if (!fullUpdate) return -1;
        long last = 0;
        int inDay = 0;
        long oldestInDay = Long.MAX_VALUE;
        if (recentStarts != null) for (long t : recentStarts) {
            if (t > now) t = now; // clock moved back: treat as just now, never as "long ago"
            last = Math.max(last, t);
            if (now - t < DAY_MS) { inDay++; oldestInDay = Math.min(oldestInDay, t); }
        }
        long wait = last > 0 ? last + fullIntervalMs() - now : 0;
        if (inDay >= MAX_FULL_PER_DAY) wait = Math.max(wait, oldestInDay + DAY_MS - now);
        return Math.max(0, wait);
    }

    /** True when a "Full update is available" notice should show: allowed now, not yet told for {@code lastFull}. */
    public boolean fullReadyNotice(long[] recentStarts, long notifiedFor, long now) {
        if (!fullUpdate || !fullReadyNotify || recentStarts == null || recentStarts.length == 0) return false;
        long last = 0;
        for (long t : recentStarts) last = Math.max(last, t);
        return notifiedFor != last && fullUpdateWait(recentStarts, now) == 0;
    }

    /**
     * True when the refresh reminder is due: reminders on, the last snapshot (0 = none yet) is at
     * least {@link #reminderDays} old, and no reminder was shown within that interval.
     */
    public boolean reminderDue(long lastSnapshot, long lastReminder, long now) {
        if (!enabled || reminderDays <= 0) return false;
        long every = reminderDays * DAY_MS;
        if (lastSnapshot > 0 && now - lastSnapshot < every) return false;
        return lastReminder <= 0 || now - lastReminder >= every || lastReminder > now;
    }
}
