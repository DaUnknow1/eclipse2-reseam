package io.github.somilkhan.instaeclipse2.mods.security;

import static org.junit.Assert.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

public class ExperimentMergeTest {
    private static final String CUR = "{\"a\":1,\"b\":{\"x\":true,\"y\":2},\"c\":\"keep\"}";
    private static final String IN = "{\"a\":5,\"b\":{\"y\":9,\"z\":3},\"d\":7}";

    private static JsonObject o(String s) { return JsonParser.parseString(s).getAsJsonObject(); }

    @Test public void modes() {
        assertEquals(ExperimentMerge.Mode.REPLACE, ExperimentMerge.fromIndex(0));
        assertEquals(ExperimentMerge.Mode.MERGE, ExperimentMerge.fromIndex(1));
        assertEquals(ExperimentMerge.Mode.MERGE_OVERWRITE, ExperimentMerge.fromIndex(2));
        assertEquals(ExperimentMerge.Mode.REPLACE, ExperimentMerge.fromIndex(-1));
    }

    @Test public void replace() {
        assertEquals(IN, ExperimentMerge.merge(CUR, IN, ExperimentMerge.Mode.REPLACE));
    }

    @Test public void mergeKeepsExisting() {
        JsonObject r = o(ExperimentMerge.merge(CUR, IN, ExperimentMerge.Mode.MERGE));
        assertEquals(1, r.get("a").getAsInt());
        assertEquals(2, r.getAsJsonObject("b").get("y").getAsInt());
        assertEquals(3, r.getAsJsonObject("b").get("z").getAsInt());
        assertTrue(r.getAsJsonObject("b").get("x").getAsBoolean());
        assertEquals("keep", r.get("c").getAsString());
        assertEquals(7, r.get("d").getAsInt());
    }

    @Test public void mergeOverwriteTakesIncoming() {
        JsonObject r = o(ExperimentMerge.merge(CUR, IN, ExperimentMerge.Mode.MERGE_OVERWRITE));
        assertEquals(5, r.get("a").getAsInt());
        assertEquals(9, r.getAsJsonObject("b").get("y").getAsInt());
        assertTrue(r.getAsJsonObject("b").get("x").getAsBoolean());
        assertEquals("keep", r.get("c").getAsString());
    }

    @Test public void emptyOrBrokenCurrentUsesIncoming() {
        assertEquals(IN, ExperimentMerge.merge("", IN, ExperimentMerge.Mode.MERGE));
        assertEquals(IN, ExperimentMerge.merge("{broken", IN, ExperimentMerge.Mode.MERGE));
    }

    @Test(expected = IllegalArgumentException.class)
    public void incomingMustBeObject() {
        ExperimentMerge.merge(CUR, "[1,2]", ExperimentMerge.Mode.MERGE);
    }

    @Test public void stats() {
        // added: b.z, d; a and b.y differ
        assertArrayEquals(new int[]{2, 0, 2}, ExperimentMerge.stats(CUR, IN, ExperimentMerge.Mode.MERGE));
        assertArrayEquals(new int[]{2, 2, 0}, ExperimentMerge.stats(CUR, IN, ExperimentMerge.Mode.MERGE_OVERWRITE));
    }
}
