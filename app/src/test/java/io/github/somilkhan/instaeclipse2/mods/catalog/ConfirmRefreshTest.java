package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ConfirmRefreshTest {
    @Test public void asksOnlyOnRefreshScreensWhileOn() {
        assertTrue(GestureHooks.askFirst(true, false, true));
        assertFalse(GestureHooks.askFirst(false, false, true));
        assertFalse(GestureHooks.askFirst(true, false, false));
    }

    @Test public void confirmedReplayIsNotAskedAgain() {
        assertFalse(GestureHooks.askFirst(true, true, true));
    }
}
