package io.github.somilkhan.instaeclipse2.utils.hooks;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class HookGuardPolicyTest {

    private static List<String> stack(String... classes) { return Arrays.asList(classes); }

    private static final String GESTURE = "io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks$3";

    @Test public void blamesFirstModsFrameAsOuterSimpleName() {
        assertEquals("GestureHooks", HookGuardPolicy.blame(stack("android.view.View", GESTURE, "io.github.somilkhan.instaeclipse2.mods.ui.Other")));
        assertNull(HookGuardPolicy.blame(stack("android.view.View", "io.github.somilkhan.instaeclipse2.utils.Foo")));
        assertNull(HookGuardPolicy.blame(null));
    }

    @Test public void partsShareTheirHooksQuarantine() {
        assertEquals("GestureHooks", HookGuardPolicy.baseName("GestureHooks.refresh"));
        assertEquals("X", HookGuardPolicy.baseName("X"));
        assertEquals("", HookGuardPolicy.baseName(null));
    }

    @Test public void twoStrikesQuarantineOnlyThatHook() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("457|1");
        assertEquals("GestureHooks", p.onCrash(stack(GESTURE), 120_000));
        assertFalse(p.shouldSkip("GestureHooks.pinch", false));
        p.onCrash(stack(GESTURE), 120_000);
        assertTrue(p.shouldSkip("GestureHooks.pinch", false));
        assertTrue(p.shouldSkip("GestureHooks.refresh", false));
        assertFalse(p.shouldSkip("ProfileTabsHook", false));
        assertFalse("core hooks always install", p.shouldSkip("GestureHooks", true));
        assertTrue(p.skipReason("GestureHooks").startsWith("quarantined"));
    }

    @Test public void dyingDuringInstallIsAStrike() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.beginInstall("ProfileTabsHook");
        // process dies; next start
        HookGuardPolicy next = HookGuardPolicy.parse(p.serialize());
        assertTrue(next.onProcessStart("b"));
        assertEquals(1, next.strikes("ProfileTabsHook"));
        next.beginInstall("ProfileTabsHook");
        HookGuardPolicy third = HookGuardPolicy.parse(next.serialize());
        third.onProcessStart("b");
        assertTrue(third.shouldSkip("ProfileTabsHook", false));
    }

    @Test public void processDeathQuarantineLiftsAfterASurvivedLaunch() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.beginInstall("ReelDownloadHook");
        HookGuardPolicy next = HookGuardPolicy.parse(p.serialize());
        next.onProcessStart("b");
        next.beginInstall("ReelDownloadHook");
        HookGuardPolicy third = HookGuardPolicy.parse(next.serialize());
        third.onProcessStart("b");
        assertTrue("two deaths during install quarantine it", third.shouldSkip("ReelDownloadHook", false));
        // That launch lives through the early window: the quarantine lifts for the next launch.
        third.onSurvivedEarlyWindow();
        HookGuardPolicy later = HookGuardPolicy.parse(third.serialize());
        later.onProcessStart("b");
        assertFalse("a clean launch clears a process-death quarantine", later.shouldSkip("ReelDownloadHook", false));
    }

    @Test public void javaCrashQuarantineSurvivesAnEarlyWindow() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.onCrash(stack(GESTURE), 120_000);
        p.onCrash(stack(GESTURE), 120_000);
        p.onSurvivedEarlyWindow();
        assertTrue("a crash blamed on our code stays quarantined", p.shouldSkip("GestureHooks", false));
    }

    @Test public void finishedInstallClearsMarker() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.beginInstall("A");
        p.endInstall("A");
        HookGuardPolicy next = HookGuardPolicy.parse(p.serialize());
        assertFalse(next.onProcessStart("b"));
        assertEquals(0, next.strikes("A"));
    }

    @Test public void threeEarlyCrashesInARowEnterSafeMode() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.onCrash(Collections.emptyList(), 5_000);
        p.onCrash(Collections.emptyList(), 5_000);
        assertFalse(p.isSafeMode());
        p.onCrash(Collections.emptyList(), 5_000);
        assertTrue(p.isSafeMode());
        assertTrue(p.shouldSkip("Anything", false));
        assertFalse(p.shouldSkip("SettingsBridge", true));
        p.exitSafeMode();
        assertFalse(p.isSafeMode());
    }

    @Test public void lateCrashOrSurvivalResetsTheEarlyCount() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.onCrash(Collections.emptyList(), 5_000);
        p.onCrash(Collections.emptyList(), 5_000);
        p.onCrash(Collections.emptyList(), 90_000);
        p.onCrash(Collections.emptyList(), 5_000);
        assertFalse(p.isSafeMode());
        p.onCrash(stack(GESTURE), 90_000);
        p.onSurvivedEarlyWindow();
        assertEquals("unquarantined strikes are forgiven", 0, p.strikes("GestureHooks"));
    }

    @Test public void newBuildStartsClean() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("457|1");
        p.onCrash(stack(GESTURE), 90_000);
        p.onCrash(stack(GESTURE), 90_000);
        assertTrue(p.shouldSkip("GestureHooks", false));
        assertTrue(p.onProcessStart("458|1"));
        assertFalse(p.shouldSkip("GestureHooks", false));
    }

    @Test public void roundTripsAndToleratesDamage() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("4\t5\n7=x");
        p.onCrash(stack(GESTURE), 90_000);
        p.onCrash(stack(GESTURE), 90_000);
        HookGuardPolicy q = HookGuardPolicy.parse(p.serialize() + "strike=Bad\tnotanumber\ngarbage\n");
        assertEquals(p.serialize(), q.serialize());
        assertFalse(q.onProcessStart("4\t5\n7=x"));
        assertNotNull(HookGuardPolicy.parse(null));
    }

    @Test public void resetClearsQuarantine() {
        HookGuardPolicy p = new HookGuardPolicy();
        p.onProcessStart("b");
        p.onCrash(stack(GESTURE), 90_000);
        p.onCrash(stack(GESTURE), 90_000);
        p.resetQuarantine();
        assertTrue(p.quarantined().isEmpty());
        assertFalse(p.shouldSkip("GestureHooks", false));
    }
}
