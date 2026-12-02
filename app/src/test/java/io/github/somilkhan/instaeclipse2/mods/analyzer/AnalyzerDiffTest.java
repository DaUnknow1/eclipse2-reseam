package io.github.somilkhan.instaeclipse2.mods.analyzer;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

public class AnalyzerDiffTest {
    private static final long T0 = 1_700_000_000_000L;
    private static final String K = AnalyzerDiff.FOLLOWERS;

    private static Map<String, AnalyzerDiff.Account> snap(String... idsAndNames) {
        Map<String, AnalyzerDiff.Account> m = new LinkedHashMap<>();
        for (String s : idsAndNames) {
            String[] p = s.split(":");
            m.put(p[0], new AnalyzerDiff.Account(p[0], p.length > 1 ? p[1] : "u" + p[0], p.length > 2 ? p[2] : null));
        }
        return m;
    }

    private static AnalyzerDiff.Baseline base(boolean complete, String... ids) {
        AnalyzerDiff.Baseline b = new AnalyzerDiff.Baseline();
        b.accounts.putAll(snap(ids));
        b.complete = complete;
        b.capturedAt = T0;
        return b;
    }

    private static int count(AnalyzerDiff.Result r, String type) {
        int n = 0;
        for (AnalyzerDiff.Event e : r.events) if (e.type.equals(type)) n++;
        return n;
    }

    @Test public void firstSnapshotHasNoEventsAndBecomesBaseline() {
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, new AnalyzerDiff.Baseline(), snap("1", "2"), false, null, T0);
        assertTrue(r.first);
        assertTrue(r.events.isEmpty());
        assertEquals(2, r.next.accounts.size());
        assertFalse(r.next.complete);
        assertEquals(T0, r.next.capturedAt);
    }

    @Test public void completeAgainstCompleteFindsGainedAndLost() {
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, base(true, "1", "2", "3"), snap("2", "3", "4"), true, null, T0 + 1);
        assertEquals(1, r.gained);
        assertEquals(1, r.lost);
        assertEquals(1, count(r, AnalyzerDiff.GAINED));
        assertEquals(1, count(r, AnalyzerDiff.LOST));
        for (AnalyzerDiff.Event e : r.events) {
            if (e.type.equals(AnalyzerDiff.GAINED)) assertEquals("4", e.userId);
            if (e.type.equals(AnalyzerDiff.LOST)) { assertEquals("1", e.userId); assertEquals("u1", e.username); }
            assertEquals(K, e.kind);
            assertEquals(T0 + 1, e.ts);
        }
        assertEquals(new HashSet<>(Arrays.asList("2", "3", "4")), r.next.accounts.keySet());
        assertTrue(r.next.complete);
    }

    @Test public void partialSnapshotNeverReportsLosses() {
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, base(true, "1", "2", "3"), snap("9", "1"), false, null, T0 + 1);
        assertEquals(0, r.lost);
        assertEquals(1, r.gained); // 9 is new: the baseline was complete
        // baseline keeps everyone it knew plus the new account, and stays complete
        assertEquals(new HashSet<>(Arrays.asList("1", "2", "3", "9")), r.next.accounts.keySet());
        assertTrue(r.next.complete);
    }

    @Test public void partialBaselineNeverReportsGains() {
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, base(false, "1"), snap("1", "2", "3"), false, null, T0 + 1);
        assertTrue(r.events.isEmpty());
        assertFalse(r.next.complete);
        assertEquals(3, r.next.accounts.size());
    }

    @Test public void completeAfterPartialBaselineReportsOnlyLosses() {
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, base(false, "1", "2"), snap("2", "3"), true, null, T0 + 1);
        assertEquals(0, r.gained);
        assertEquals(1, r.lost);
        assertTrue(r.next.complete);
    }

    @Test public void keepListIsIgnoredBothWays() {
        AnalyzerDiff.Options o = new AnalyzerDiff.Options();
        o.keep = new HashSet<>(Arrays.asList("1", "4"));
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, base(true, "1", "2"), snap("2", "4"), true, o, T0 + 1);
        assertTrue(r.events.isEmpty());
        assertEquals(new HashSet<>(Arrays.asList("2", "4")), r.next.accounts.keySet());
    }

    @Test public void ownLossesAreNotReportedAgain() {
        AnalyzerDiff.Options o = new AnalyzerDiff.Options();
        o.ownLosses = new HashSet<>(Arrays.asList("1"));
        AnalyzerDiff.Result r = AnalyzerDiff.compare(AnalyzerDiff.FOLLOWING, base(true, "1", "2"), snap("2"), true, o, T0 + 1);
        assertEquals(0, r.lost);
    }

    @Test public void profileChangesAreOptional() {
        AnalyzerDiff.Baseline b = base(true, "1:alice:Alice", "2:bob:Bob");
        Map<String, AnalyzerDiff.Account> now = snap("1:alice2:Alice", "2:bob:Robert");
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, b, now, true, null, T0 + 1);
        assertEquals(2, r.renamed);
        for (AnalyzerDiff.Event e : r.events) {
            if (e.type.equals(AnalyzerDiff.USERNAME)) { assertEquals("alice2", e.username); assertEquals("alice", e.oldValue); }
            else { assertEquals(AnalyzerDiff.NAME, e.type); assertEquals("Bob", e.oldValue); assertEquals("Robert", e.fullName); }
        }
        AnalyzerDiff.Options off = new AnalyzerDiff.Options();
        off.profileChanges = false;
        assertTrue(AnalyzerDiff.compare(K, b, now, true, off, T0 + 1).events.isEmpty());
    }

    @Test public void missingNameIsNotAChangeAndIsMerged() {
        AnalyzerDiff.Baseline b = base(true, "1:alice:Alice");
        Map<String, AnalyzerDiff.Account> now = new LinkedHashMap<>();
        now.put("1", new AnalyzerDiff.Account("1", "alice", null));
        AnalyzerDiff.Result r = AnalyzerDiff.compare(K, b, now, false, null, T0 + 1);
        assertTrue(r.events.isEmpty());
        assertEquals("Alice", r.next.accounts.get("1").fullName);
    }

    @Test public void fromRowsKeepsNumericIdsOnly() {
        Map<String, String[]> rows = new LinkedHashMap<>();
        rows.put("a", new String[]{"alice", "Alice", "11"});
        rows.put("b", new String[]{"bob", null, null});
        rows.put("c", new String[]{"carl", null, "x1"});
        Map<String, AnalyzerDiff.Account> m = AnalyzerDiff.fromRows(rows);
        assertEquals(1, m.size());
        assertEquals("alice", m.get("11").username);
        assertTrue(AnalyzerDiff.fromRows(null).isEmpty());
    }

    @Test public void kindOfMapsListTabs() {
        assertEquals(AnalyzerDiff.FOLLOWERS, AnalyzerDiff.kindOf("FOLLOWERS"));
        assertEquals(AnalyzerDiff.FOLLOWING, AnalyzerDiff.kindOf("FOLLOWING"));
        assertNull(AnalyzerDiff.kindOf("MUTUAL"));
        assertNull(AnalyzerDiff.kindOf(null));
    }
}
