package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

public class ScrollBreakTimerTest {
    private static final long MIN = 60_000L;

    @Test public void addsUpAcrossShortPauses() {
        ScrollBreakTimer t = new ScrollBreakTimer();
        t.enter(0);
        t.leave(10 * MIN);
        t.enter(11 * MIN);
        assertEquals(10 * MIN, t.watched(11 * MIN));
        assertFalse(t.due(15 * MIN, 20 * MIN));
        assertTrue(t.due(21 * MIN, 20 * MIN));
    }

    @Test public void longPauseResets() {
        ScrollBreakTimer t = new ScrollBreakTimer();
        t.enter(0);
        t.leave(10 * MIN);
        t.enter(10 * MIN + ScrollBreakTimer.RESET_AFTER_MS + 1);
        assertEquals(0, t.watched(10 * MIN + ScrollBreakTimer.RESET_AFTER_MS + 1));
    }

    @Test public void snoozeAndNotDueWhenAway() {
        ScrollBreakTimer t = new ScrollBreakTimer();
        t.enter(0);
        assertTrue(t.due(20 * MIN, 20 * MIN));
        t.snooze(20 * MIN, 5 * MIN);
        assertFalse(t.due(24 * MIN, 20 * MIN));
        assertTrue(t.due(25 * MIN, 20 * MIN));
        t.leave(26 * MIN);
        assertFalse(t.due(27 * MIN, 20 * MIN));
        t.reset();
        assertEquals(0, t.watched(30 * MIN));
        assertFalse(t.due(30 * MIN, 0));
    }
}
