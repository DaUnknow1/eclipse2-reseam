package io.github.somilkhan.instaeclipse2.utils.core;

/**
 * Phase 3 replacement of the "Show follower toast" duplicate by the inline profile relationship
 * label. Pure, unit-tested (FollowsLabelMigrationTest).
 */
public final class FollowsLabelMigration {
    private FollowsLabelMigration() {}

    /** One-time: a user who had the toast on gets the label on; nobody loses information. */
    public static boolean labelAfterMigration(boolean label, boolean legacyToast) {
        return label || legacyToast;
    }

    /** The legacy toast never competes with the label: it shows only while the label is off. */
    public static boolean showLegacyToast(boolean legacyToast, boolean label) {
        return legacyToast && !label;
    }
}
