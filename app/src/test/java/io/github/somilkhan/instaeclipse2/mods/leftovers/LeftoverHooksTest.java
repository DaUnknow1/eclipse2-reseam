package io.github.somilkhan.instaeclipse2.mods.leftovers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LeftoverHooksTest {

    /** Same shape as X.0561: an int switch field named {@code $t}. */
    @SuppressWarnings("unused")
    static final class Coroutine {
        final int $t;
        Coroutine(int t) { $t = t; }
    }

    @Test
    public void visitCaseIsOnlyTheMutationCase() {
        assertTrue(BlendVisitHook.isVisitCase(new Coroutine(BlendVisitHook.VISIT_CASE)));
        assertFalse(BlendVisitHook.isVisitCase(new Coroutine(0)));
        assertFalse(BlendVisitHook.isVisitCase(new Coroutine(13)));
    }

    @Test
    public void visitCaseFailsSafe() {
        assertFalse(BlendVisitHook.isVisitCase(null));
        assertFalse(BlendVisitHook.isVisitCase("no switch field"));
    }

    @Test
    public void voiceReporterShape() {
        assertTrue(SecretVoiceHook.isReporterShape(3, "void"));
        assertFalse(SecretVoiceHook.isReporterShape(3, "boolean"));
        assertFalse(SecretVoiceHook.isReporterShape(2, "void"));
    }
}
