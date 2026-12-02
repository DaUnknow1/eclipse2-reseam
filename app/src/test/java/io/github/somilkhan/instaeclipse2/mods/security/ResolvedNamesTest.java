package io.github.somilkhan.instaeclipse2.mods.security;

import static org.junit.Assert.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResolvedNamesTest {
    private static Map<String, Object> prefs() {
        Map<String, Object> p = new HashMap<>();
        p.put("_v", "457|12");
        p.put("m_seen", "X.a1b\u0000c\u0000(I)V");
        p.put("m_bad", "only\u0000two");
        p.put("s_feed", "X.q9z");
        p.put("s_text", "not a class");
        p.put("m_num", 5);
        return p;
    }

    @Test public void parseSkipsMalformed() {
        List<ResolvedNames.Row> rows = ResolvedNames.parse(prefs());
        assertEquals(3, rows.size());
        assertEquals("feed", rows.get(0).key); // sorted by key
        assertEquals("X.a1b#c(I)V", rows.get(1).name());
        assertTrue(ResolvedNames.parse(null).isEmpty());
    }

    @Test public void fullReport() {
        List<ResolvedNames.Row> rows = ResolvedNames.parse(prefs());
        JsonObject o = JsonParser.parseString(ResolvedNames.fullJson("457|12", rows, r -> "method".equals(r.kind))).getAsJsonObject();
        assertEquals(3, o.get("count").getAsInt());
        assertEquals(1, o.get("resolving").getAsInt());
        assertEquals("457|12", o.get("build").getAsString());
    }

    @Test public void nameList() {
        JsonObject o = JsonParser.parseString(ResolvedNames.nameListJson("v", ResolvedNames.parse(prefs()))).getAsJsonObject();
        assertEquals("[\"X.a1b\",\"X.a1b#c(I)V\",\"X.q9z\"]", o.get("names").toString());
        assertTrue(ResolvedNames.looksLikeClass("a.b.C$1"));
        assertFalse(ResolvedNames.looksLikeClass("plain"));
    }
}
