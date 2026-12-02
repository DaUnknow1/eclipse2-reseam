package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FollowsLabelMigrationTest {
    @Test public void toastUsersGetLabel() { assertTrue(FollowsLabelMigration.labelAfterMigration(false, true)); }
    @Test public void labelUsersKeepLabel() { assertTrue(FollowsLabelMigration.labelAfterMigration(true, false)); }
    @Test public void neitherStaysOff() { assertFalse(FollowsLabelMigration.labelAfterMigration(false, false)); }
    @Test public void noToastWhileLabelOn() { assertFalse(FollowsLabelMigration.showLegacyToast(true, true)); }
    @Test public void legacyToastOnlyFromOldCompanionWithLabelOff() { assertTrue(FollowsLabelMigration.showLegacyToast(true, false)); }
    @Test public void noToastWhenNeither() { assertFalse(FollowsLabelMigration.showLegacyToast(false, false)); }
}
