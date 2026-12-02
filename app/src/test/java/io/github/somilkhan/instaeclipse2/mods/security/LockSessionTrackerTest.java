package io.github.somilkhan.instaeclipse2.mods.security;

import static org.junit.Assert.*;

import org.junit.Test;

public class LockSessionTrackerTest {
    @Test public void noGraceRelocksOnEveryBackground() {
        LockSession.Tracker t = new LockSession.Tracker();
        t.onStarted(1_000, 0);
        long e = t.epoch();
        t.onStopped(2_000, 0);
        assertNotEquals(e, t.epoch());
        assertFalse(t.inForeground());
    }

    @Test public void returnWithinGraceKeepsEpoch() {
        LockSession.Tracker t = new LockSession.Tracker();
        t.onStarted(1_000, 30);
        long e = t.epoch();
        t.onStopped(2_000, 30);
        t.onStarted(20_000, 30);
        assertEquals(e, t.epoch());
        assertTrue(t.inForeground());
    }

    @Test public void returnAfterGraceRelocks() {
        LockSession.Tracker t = new LockSession.Tracker();
        t.onStarted(1_000, 30);
        long e = t.epoch();
        t.onStopped(2_000, 30);
        t.onStarted(40_000, 30);
        assertNotEquals(e, t.epoch());
    }

    @Test public void switchingActivitiesAndRotationKeepEpoch() {
        LockSession.Tracker t = new LockSession.Tracker();
        t.onStarted(1_000, 0);
        long e = t.epoch();
        t.onStarted(1_100, 0);   // second activity starts before the first stops
        t.onStopped(1_200, 0);
        assertEquals(e, t.epoch());
        t.onStopped(1_300, 0, true); // rotation of the last one
        t.onStarted(1_400, 0);
        assertEquals(e, t.epoch());
    }
}
