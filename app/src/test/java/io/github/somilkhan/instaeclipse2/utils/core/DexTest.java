package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.github.somilkhan.instaeclipse2.Xposed.Module;

/**
 * The point of {@link Dex} is that a launch where every lookup is cached opens no dex file, so the
 * tests here are about when the bridge is created, not about DexKit itself (no native library on
 * the JVM: {@link Dex#kit()} returns null here, which is the "DexKit unusable" path).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DexTest {

    @Before public void reset() {
        Module.dexKitBridge = null;
        Dex.configure("/data/app/com.instagram.android/base.apk", "/data/app/eclipse2/lib/arm64");
    }

    @Test public void configureOpensNothing() {
        assertFalse(Dex.opened());
        assertNull(Dex.peek());
        assertEquals("not opened", Dex.report());
    }

    @Test public void kitReportsTheStepsThatAskedForALookup() {
        assertNull(Dex.kit()); // no libdexkit.so on the JVM
        assertFalse(Dex.opened());
        String report = Dex.report();
        assertTrue(report, report.startsWith("not opened"));
        assertTrue(report, report.contains("lookups from -=1")); // "-" = outside a hook step
    }

    @Test public void aFailedOpenIsNotRetriedForEveryHook() {
        assertNull(Dex.kit());
        assertNull(Dex.kit());
        assertNull(Dex.kit());
        // Three asks, still counted, so the log names the steps; only the first tried to open.
        assertTrue(Dex.report(), Dex.report().contains("-=3"));
    }

    @Test public void queriesAreAttributedToTheInstallingStep() {
        io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader.run("GestureHooks.home", Dex::kit);
        assertTrue(Dex.report(), Dex.report().contains("GestureHooks.home=1"));
    }
}
