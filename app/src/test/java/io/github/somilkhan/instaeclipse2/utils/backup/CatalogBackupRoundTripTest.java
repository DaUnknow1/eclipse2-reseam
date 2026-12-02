package io.github.somilkhan.instaeclipse2.utils.backup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.HashMap;
import java.util.Map;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;

/** Every FeatureCatalog entry (0.10.0 features) must survive a settings backup and restore. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class CatalogBackupRoundTripTest {

    @After public void reset() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) FeatureCatalog.set(e.key, defaultOf(e));
    }

    private static Object defaultOf(FeatureCatalog.Entry e) {
        switch (e.type) {
            case BOOL: return e.def == 1;
            case TEXT: return "";
            default: return e.def;
        }
    }

    /** A value that differs from the default and is valid for the entry's type and range. */
    private static Object changedOf(FeatureCatalog.Entry e) {
        switch (e.type) {
            case BOOL: return e.def != 1;
            case TEXT: return "x-" + e.key;
            case CHOICE: return (e.def + 1) % e.choices.length;
            default: return e.range[0] == e.def ? e.range[1] : e.range[0];
        }
    }

    /** backup stage() routes a key to FeatureFlags first, so a shared name would hide the catalog entry. */
    @Test public void catalogKeysDoNotShadowFeatureFlagsFields() {
        Map<String, ?> flags = SettingsBackupManager.backupFields();
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            assertFalse("catalog key is also a FeatureFlags field: " + e.key, flags.containsKey(e.key));
            for (java.lang.reflect.Field f : FeatureFlags.class.getDeclaredFields()) {
                assertFalse("catalog key equals FeatureFlags." + f.getName(), f.getName().equals(e.key));
            }
        }
    }

    @Test public void everyCatalogEntryRoundTripsThroughBackup() throws Exception {
        Map<String, Object> changed = new HashMap<>();
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            Object v = changedOf(e);
            changed.put(e.key, v);
            FeatureCatalog.set(e.key, v);
        }
        String json = SettingsBackupManager.toJson();
        reset();
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            assertFalse("reset failed for " + e.key, FeatureCatalog.value(e).equals(changed.get(e.key)));
        }
        assertTrue(SettingsBackupManager.fromJson(json) >= FeatureCatalog.ALL.length);
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            assertEquals("not restored: " + e.key, changed.get(e.key), FeatureCatalog.value(e));
        }
    }

    @Test public void outOfRangeCatalogValuesAreClampedNotRejected() throws Exception {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            if (e.type != FeatureCatalog.Type.NUMBER) continue;
            Object staged = SettingsBackupManager.stageCatalog(e.key, Integer.MAX_VALUE);
            assertEquals(e.key, e.range[1], staged);
        }
    }
}
