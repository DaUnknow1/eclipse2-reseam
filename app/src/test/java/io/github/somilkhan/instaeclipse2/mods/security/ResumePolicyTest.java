package io.github.somilkhan.instaeclipse2.mods.security;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ResumePolicyTest {
    @Test public void signatureStable() {
        assertEquals("", ResumePolicy.signature(false, Collections.emptyList()));
        assertEquals(ResumePolicy.signature(false, Arrays.asList("B", "A")), ResumePolicy.signature(false, Arrays.asList("A", "B")));
        assertNotEquals(ResumePolicy.signature(true, null), ResumePolicy.signature(false, Arrays.asList("A")));
    }

    @Test public void decide() {
        assertEquals(ResumePolicy.Kind.NONE, ResumePolicy.decide(false, true, null, ""));
        assertEquals(ResumePolicy.Kind.NONE, ResumePolicy.decide(true, false, null, ""));
        assertEquals(ResumePolicy.Kind.SAFE_MODE, ResumePolicy.decide(true, true, null, ""));
        assertEquals(ResumePolicy.Kind.PAUSED_HOOKS, ResumePolicy.decide(true, false, Arrays.asList("Ghost"), null));
        String seen = ResumePolicy.signature(false, Arrays.asList("Ghost"));
        assertEquals(ResumePolicy.Kind.NONE, ResumePolicy.decide(true, false, Arrays.asList("Ghost"), seen));
        assertEquals(ResumePolicy.Kind.PAUSED_HOOKS, ResumePolicy.decide(true, false, Arrays.asList("Ghost", "Feed"), seen));
    }
}
