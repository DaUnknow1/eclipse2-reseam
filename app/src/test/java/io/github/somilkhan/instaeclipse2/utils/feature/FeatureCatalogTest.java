package io.github.somilkhan.instaeclipse2.utils.feature;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.HashSet;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class FeatureCatalogTest {

    @After public void reset() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            FeatureCatalog.set(e.key, e.type == FeatureCatalog.Type.BOOL ? (Object) (e.def == 1)
                    : e.type == FeatureCatalog.Type.TEXT ? "" : (Object) e.def);
        }
    }

    @Test public void entriesAreWellFormed() {
        Context ctx = ApplicationProvider.getApplicationContext();
        Set<String> keys = new HashSet<>();
        assertTrue(FeatureCatalog.ALL.length >= 13);
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) {
            assertTrue("duplicate " + e.key, keys.add(e.key));
            assertTrue("pref key style " + e.key, e.key.matches("[a-z][a-z0-9_]+"));
            assertNotEquals(e.key, 0, FeatureCatalog.sectionTitle(e.section));
            assertFalse("label " + e.key, ctx.getString(e.label).trim().isEmpty());
            if (e.summary != 0) assertFalse(ctx.getString(e.summary).trim().isEmpty());
            assertNotEquals("icon " + e.key, 0, e.icon);
            if (e.type == FeatureCatalog.Type.BOOL && e.parent == null) assertNotNull("status id " + e.key, e.status);
            if (e.parent != null) {
                FeatureCatalog.Entry p = FeatureCatalog.entry(e.parent);
                assertNotNull("parent of " + e.key, p);
                assertEquals(FeatureCatalog.Type.BOOL, p.type);
            }
            if (e.type == FeatureCatalog.Type.CHOICE) assertTrue(e.choices.length >= 2 && e.def >= 0 && e.def < e.choices.length);
            if (e.type == FeatureCatalog.Type.NUMBER) assertTrue(e.range[0] <= e.def && e.def <= e.range[1]);
        }
        for (String[] pair : FeatureCatalog.LEGACY) assertNotNull(FeatureCatalog.entry(pair[1]));
    }

    @Test public void analyzerOptionsCarryRiskLabelsExceptTheLock() {
        for (FeatureCatalog.Entry e : FeatureCatalog.section(FeatureCatalog.S_ANALYZER)) {
            if ("biometric_analyzer".equals(e.key)) assertFalse(e.key, e.risk);
            else assertTrue(e.key, e.risk);
        }
    }

    @Test public void everyEntryAddedThisReleaseIsMarkedNew() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL) assertTrue(e.key, e.isNew());
    }

    @Test public void prefsRoundTrip() {
        SharedPreferences prefs = ApplicationProvider.getApplicationContext().getSharedPreferences("cat_test", Context.MODE_PRIVATE);
        FeatureCatalog.set("hide_composer_voice", true);
        FeatureCatalog.set("disable_pinch_zoom", true);
        SharedPreferences.Editor ed = prefs.edit();
        CatalogPrefs.save(ed);
        ed.commit();
        reset();
        assertFalse(FeatureCatalog.on("hide_composer_voice"));
        CatalogPrefs.load(prefs);
        assertTrue(FeatureCatalog.on("hide_composer_voice"));
        assertTrue(FeatureCatalog.on("disable_pinch_zoom"));
        assertFalse(FeatureCatalog.on("hide_composer_camera"));
    }

    @Test public void wrongTypeInPrefsKeepsDefault() {
        SharedPreferences prefs = ApplicationProvider.getApplicationContext().getSharedPreferences("cat_test2", Context.MODE_PRIVATE);
        prefs.edit().putString("hide_composer_voice", "yes").commit();
        CatalogPrefs.load(prefs);
        assertFalse(FeatureCatalog.on("hide_composer_voice"));
    }

    @Test public void unknownKeysAreOff() {
        assertFalse(FeatureCatalog.on("no_such_key"));
        assertNull(FeatureCatalog.entry(null));
        assertEquals("", FeatureCatalog.text("no_such_key"));
    }
}
