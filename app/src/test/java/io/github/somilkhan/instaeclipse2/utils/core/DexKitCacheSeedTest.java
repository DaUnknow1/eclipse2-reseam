package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.github.somilkhan.instaeclipse2.Xposed.Module;

/** Covers the real "shipped seed" path: asset → SharedPreferences → cache lookup. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class DexKitCacheSeedTest {

    private static final String SEEDED_BUILD = "386314291|s4";

    @Before public void reset() {
        // readSeed() prefers the module APK when present; tests must use the asset instead.
        Module.moduleSourceDir = null;
        DexKitCache.clearCache();
    }

    @After public void cleanup() {
        DexKitCache.clearCache();
        Module.moduleSourceDir = null;
    }

    @Test public void seedForTheCurrentSchemaIsRestored() {
        Context context = ApplicationProvider.getApplicationContext();
        DexKitCache.init(context, SEEDED_BUILD);

        assertTrue("a matching seed makes the cache valid on a fresh install",
                DexKitCache.isCacheValid());
        assertNotNull("string entries are still seeded",
                DexKitCache.loadString("MediaAdapter.bindings"));
    }

    @Test public void seedFromAnotherSchemaIsNotUsed() {
        Context context = ApplicationProvider.getApplicationContext();
        DexKitCache.init(context, "386314291|s3");

        assertFalse("a seed for an older cache schema must not be trusted", DexKitCache.isCacheValid());
        assertNull(DexKitCache.loadString("MediaAdapter.bindings"));
    }

    @Test public void schemaMigrationReseedsInsteadOfStartingCold() {
        Context context = ApplicationProvider.getApplicationContext();
        DexKitCache.init(context, "386314291|s3");
        assertFalse(DexKitCache.isCacheValid());

        // Same Instagram build, newer schema: init must clear the old entries and then seed.
        DexKitCache.init(context, SEEDED_BUILD);
        assertTrue(DexKitCache.isCacheValid());
        assertNotNull(DexKitCache.loadString("MediaAdapter.bindings"));
    }
}
