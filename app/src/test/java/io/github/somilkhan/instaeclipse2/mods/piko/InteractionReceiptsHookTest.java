package io.github.somilkhan.instaeclipse2.mods.piko;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Set;

import org.junit.Test;

public class InteractionReceiptsHookTest {

    @Test
    public void mediaIdsDropOwnerSuffix() {
        Set<String> ids = InteractionReceiptsHook.mediaIds("story|3456789012345678901_123456|x");
        assertTrue(ids.contains("3456789012345678901"));
        assertEquals(1, ids.size());
    }

    @Test
    public void mediaIdsIgnoreShortNumbers() {
        assertTrue(InteractionReceiptsHook.mediaIds("like|42|2026|reel").isEmpty());
        assertTrue(InteractionReceiptsHook.mediaIds(null).isEmpty());
    }

    @Test
    public void mediaIdsAreCapped() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 40; i++) sb.append(1000000000L + i).append('|');
        assertEquals(16, InteractionReceiptsHook.mediaIds(sb.toString()).size());
    }
}
