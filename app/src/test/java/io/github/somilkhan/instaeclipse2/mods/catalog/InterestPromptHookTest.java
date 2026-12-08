package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class InterestPromptHookTest {
    @Test public void skipsOnlyTheContentControlRowInsideABinder() {
        assertTrue(InterestPromptHook.skip(true, 7, 7));
        assertFalse(InterestPromptHook.skip(false, 7, 7));
        assertFalse(InterestPromptHook.skip(true, 6, 7));
        assertFalse(InterestPromptHook.skip(true, 7, -1));
    }
}
