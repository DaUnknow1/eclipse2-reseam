package io.github.somilkhan.instaeclipse2.mods.security;

import static org.junit.Assert.*;

import org.junit.Test;

public class LockPolicyTest {
    @Test public void graceWindow() {
        assertTrue(LockPolicy.withinGrace(1_000, 31_000, 30));
        assertFalse(LockPolicy.withinGrace(1_000, 31_001, 30));
        assertFalse(LockPolicy.withinGrace(1_000, 2_000, 0));
        assertFalse(LockPolicy.withinGrace(0, 2_000, 30));
        assertFalse("clock went backwards", LockPolicy.withinGrace(5_000, 1_000, 30));
    }

    @Test public void graceSecondsClamped() {
        assertEquals(0, LockPolicy.graceSeconds(false, 60));
        assertEquals(60, LockPolicy.graceSeconds(true, 60));
        assertEquals(LockPolicy.GRACE_MAX, LockPolicy.graceSeconds(true, 100_000));
        assertEquals(LockPolicy.GRACE_MIN, LockPolicy.graceSeconds(true, -5));
    }

    @Test public void authenticatorsAndNegativeButton() {
        assertEquals(0x00FF, LockPolicy.authenticators(false));
        assertEquals(0x00FF | 0x8000, LockPolicy.authenticators(true));
        assertTrue(LockPolicy.needsNegativeButton(33, false));
        assertFalse(LockPolicy.needsNegativeButton(30, true));
        assertFalse(LockPolicy.needsNegativeButton(29, true));
        assertTrue(LockPolicy.needsNegativeButton(28, true));
        assertTrue(LockPolicy.deviceCredentialSupported(29));
        assertFalse(LockPolicy.deviceCredentialSupported(28));
    }

    @Test public void gate() {
        assertEquals(LockPolicy.Gate.OPEN, LockPolicy.gate(false, false, true, true));
        assertEquals(LockPolicy.Gate.OPEN, LockPolicy.gate(true, true, true, true));
        assertEquals(LockPolicy.Gate.PASSCODE, LockPolicy.gate(true, false, true, false));
        assertEquals(LockPolicy.Gate.SYSTEM_ONLY, LockPolicy.gate(true, false, false, true));
        assertEquals(LockPolicy.Gate.NO_SECRET, LockPolicy.gate(true, false, false, false));
    }

    @Test public void companionFallsBackToScreenLock() {
        assertTrue(LockPolicy.companionAllowsCredential(true, true));
        assertFalse(LockPolicy.companionAllowsCredential(false, true));
        assertTrue(LockPolicy.companionAllowsCredential(false, false));
    }
}
