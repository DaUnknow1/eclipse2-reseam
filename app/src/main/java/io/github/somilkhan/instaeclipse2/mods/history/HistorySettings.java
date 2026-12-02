package io.github.somilkhan.instaeclipse2.mods.history;

import java.util.HashSet;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

/**
 * Snapshot of the History settings, so the store and the recorder never read the catalog
 * halfway through a change (and tests can build one directly).
 */
public final class HistorySettings {

    /** Index of the "Delete after" choices -> days (0 = keep forever). */
    static final int[] RETENTION_DAYS = {0, 1, 7, 30, 90, 365};
    static final long DAY_MS = 24L * 60 * 60 * 1000;
    /** A story disappears from Instagram 24h after it was posted. */
    static final long STORY_LIFETIME_MS = DAY_MS;

    public boolean enabled;
    public final Set<String> types = new HashSet<>();
    /** Record only items that stayed on screen at least this long (0 = everything). */
    public int minSeconds;
    public boolean previews;
    /** Preview space cap in MB (0 = no cap). */
    public int previewSpaceMb;
    /** Max history entries kept (0 = no limit). */
    public int keepLimit;
    /** Entries not seen for this many days are deleted (0 = never). */
    public int retentionDays;
    /** Delete story entries once the story has expired on Instagram. */
    public boolean expireStories;
    /** Max previews kept (0 = no limit). */
    public int previewKeepLimit;
    /** Previews of entries not seen for this many days are deleted (0 = never). */
    public int previewRetentionDays;

    public static int retentionDays(int choiceIndex) {
        return choiceIndex >= 0 && choiceIndex < RETENTION_DAYS.length ? RETENTION_DAYS[choiceIndex] : 0;
    }

    /** Current values from the feature catalog. */
    public static HistorySettings fromCatalog() {
        HistorySettings s = new HistorySettings();
        s.enabled = FeatureCatalog.on("history_enabled");
        for (String t : HistoryType.ALL) if (FeatureCatalog.on(HistoryType.key(t))) s.types.add(t);
        s.minSeconds = FeatureCatalog.num("history_min_seconds");
        s.previews = FeatureCatalog.on("history_previews");
        s.previewSpaceMb = FeatureCatalog.num("history_preview_space");
        s.keepLimit = FeatureCatalog.num("history_keep_limit");
        s.retentionDays = retentionDays(FeatureCatalog.num("history_retention"));
        s.expireStories = FeatureCatalog.on("history_expire_stories");
        s.previewKeepLimit = FeatureCatalog.num("history_storage_keep_limit");
        s.previewRetentionDays = retentionDays(FeatureCatalog.num("history_storage_retention"));
        return s;
    }

    /** True if an item of {@code type} that stayed on screen {@code dwellMs} should be recorded. */
    public boolean accepts(String type, long dwellMs) {
        if (!enabled || type == null || !types.contains(type)) return false;
        return dwellMs >= minSeconds * 1000L;
    }

    /** last_seen cutoff for entry retention, or 0 when entries are kept forever. */
    public long entryCutoff(long now) {
        return retentionDays > 0 ? now - retentionDays * DAY_MS : 0;
    }

    /** last_seen cutoff for preview retention, or 0 when previews are kept forever. */
    public long previewCutoff(long now) {
        return previewRetentionDays > 0 ? now - previewRetentionDays * DAY_MS : 0;
    }

    public long previewSpaceBytes() {
        return previewSpaceMb > 0 ? previewSpaceMb * 1024L * 1024L : 0;
    }

    /**
     * When a story stops being viewable: Instagram's expiring_at if known, else 24h after it was
     * posted, else 24h after we first saw it.
     */
    public static long storyExpiry(long expiringAtMs, long takenAtMs, long firstSeenMs) {
        if (expiringAtMs > 0) return expiringAtMs;
        if (takenAtMs > 0) return takenAtMs + STORY_LIFETIME_MS;
        return firstSeenMs + STORY_LIFETIME_MS;
    }

    /** Seconds or milliseconds epoch -> milliseconds (Instagram mixes both). */
    public static long toMillis(long epoch) {
        if (epoch <= 0) return 0;
        return epoch < 100_000_000_000L ? epoch * 1000L : epoch;
    }
}
