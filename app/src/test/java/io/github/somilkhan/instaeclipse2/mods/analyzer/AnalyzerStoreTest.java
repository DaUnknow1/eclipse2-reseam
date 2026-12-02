package io.github.somilkhan.instaeclipse2.mods.analyzer;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class AnalyzerStoreTest {
    private static final long T0 = 1_700_000_000_000L, D = AnalyzerSettings.DAY_MS;
    private static final String ME = "100", F = AnalyzerDiff.FOLLOWERS, G = AnalyzerDiff.FOLLOWING;

    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private AnalyzerStore store;

    @Before public void open() throws Exception { store = new AnalyzerStore(tmp.newFolder("a")); }
    @After public void close() { store.close(); }

    private static Map<String, AnalyzerDiff.Account> snap(String... ids) {
        Map<String, AnalyzerDiff.Account> m = new LinkedHashMap<>();
        for (String id : ids) m.put(id, new AnalyzerDiff.Account(id, "u" + id, "N" + id));
        return m;
    }

    private static AnalyzerSettings settings() {
        AnalyzerSettings s = new AnalyzerSettings();
        s.enabled = true;
        s.profileChanges = true;
        s.ownActions = true;
        return s;
    }

    @Test public void baselineRoundTripAndDiff() {
        AnalyzerDiff.Result first = store.applySnapshot(ME, F, snap("1", "2", "3"), true, AnalyzerStore.QUICK, settings(), T0);
        assertTrue(first.first);
        assertEquals(3, store.count(ME, F));
        assertEquals(0, store.count(ME, G));
        AnalyzerDiff.Baseline b = store.baseline(ME, F);
        assertTrue(b.complete);
        assertEquals(T0, b.capturedAt);
        assertEquals(Arrays.asList("1", "2", "3"), List.copyOf(b.accounts.keySet()));
        assertEquals("u2", b.accounts.get("2").username);

        AnalyzerDiff.Result r = store.applySnapshot(ME, F, snap("2", "3", "4"), true, AnalyzerStore.FULL, settings(), T0 + D);
        assertEquals(1, r.gained);
        assertEquals(1, r.lost);
        List<AnalyzerDiff.Event> ev = store.events(ME, null, 50, 0);
        assertEquals(2, ev.size());
        assertEquals(1, store.events(ME, AnalyzerViewer.types(AnalyzerViewer.F_LOST), 50, 0).size());
        assertEquals("1", store.events(ME, AnalyzerViewer.types(AnalyzerViewer.F_LOST), 50, 0).get(0).userId);
        assertEquals(T0 + D, store.lastSnapshot(ME));
        assertEquals(0, store.lastSnapshot("999"));
        assertEquals(Arrays.asList(ME), store.accounts());
    }

    @Test public void storeSurvivesReopen() throws Exception {
        java.io.File dir = tmp.newFolder("b");
        AnalyzerStore s1 = new AnalyzerStore(dir);
        s1.applySnapshot(ME, G, snap("7", "8"), false, AnalyzerStore.QUICK, settings(), T0);
        s1.keep(ME, "7", "u7", T0);
        s1.close();
        AnalyzerStore s2 = new AnalyzerStore(dir);
        try {
            assertEquals(2, s2.count(ME, G));
            assertFalse(s2.baseline(ME, G).complete);
            assertTrue(s2.keepIds(ME).contains("7"));
            assertEquals(ME, s2.get("last_self"));
        } finally {
            s2.close();
        }
    }

    @Test public void accountsAreSeparated() {
        store.applySnapshot(ME, F, snap("1"), true, AnalyzerStore.QUICK, settings(), T0);
        store.applySnapshot("200", F, snap("1", "2"), true, AnalyzerStore.QUICK, settings(), T0);
        assertEquals(1, store.count(ME, F));
        assertEquals(2, store.count("200", F));
        assertEquals("200", store.accounts().get(0)); // last used first
        assertEquals(2, store.accounts().size());
    }

    @Test public void keepListSkipsAccounts() {
        store.applySnapshot(ME, F, snap("1", "2"), true, AnalyzerStore.QUICK, settings(), T0);
        store.keep(ME, "1", "u1", T0);
        store.keep(ME, "1", "u1", T0 + 1); // no duplicate
        assertEquals(1, store.keepList(ME).size());
        assertEquals("u1", store.keepList(ME).get(0).username);
        AnalyzerDiff.Result r = store.applySnapshot(ME, F, snap("2"), true, AnalyzerStore.QUICK, settings(), T0 + D);
        assertEquals(0, r.lost);
        assertEquals(1, store.unkeep(ME, "1"));
        assertTrue(store.keepIds(ME).isEmpty());
        assertTrue(store.keepIds("200").isEmpty());
    }

    @Test public void ownUnfollowIsNotReportedAsLoss() {
        store.applySnapshot(ME, G, snap("1", "2"), true, AnalyzerStore.QUICK, settings(), T0);
        store.logOwnAction(ME, AnalyzerDiff.OWN_UNFOLLOW, "1", "u1", T0 + 10);
        AnalyzerDiff.Result r = store.applySnapshot(ME, G, snap("2"), true, AnalyzerStore.QUICK, settings(), T0 + D);
        assertEquals(0, r.lost);
        List<AnalyzerDiff.Event> own = store.events(ME, AnalyzerViewer.types(AnalyzerViewer.F_OWN), 10, 0);
        assertEquals(1, own.size());
        assertEquals(AnalyzerDiff.OWN_UNFOLLOW, own.get(0).type);
        // an unfollow before the baseline does not hide a later loss
        store.applySnapshot(ME, G, snap("2", "3"), true, AnalyzerStore.QUICK, settings(), T0 + 2 * D);
        store.logOwnAction(ME, AnalyzerDiff.OWN_UNFOLLOW, "3", "u3", T0 + D);
        assertEquals(1, store.applySnapshot(ME, G, snap("2"), true, AnalyzerStore.QUICK, settings(), T0 + 3 * D).lost);
    }

    @Test public void profileChangesFollowSetting() {
        store.applySnapshot(ME, F, snap("1"), true, AnalyzerStore.QUICK, settings(), T0);
        Map<String, AnalyzerDiff.Account> renamed = new LinkedHashMap<>();
        renamed.put("1", new AnalyzerDiff.Account("1", "new1", "N1"));
        AnalyzerSettings off = settings();
        off.profileChanges = false;
        assertEquals(0, store.applySnapshot(ME, F, renamed, true, AnalyzerStore.QUICK, off, T0 + 1).renamed);
        renamed.put("1", new AnalyzerDiff.Account("1", "newer1", "N1"));
        assertEquals(1, store.applySnapshot(ME, F, renamed, true, AnalyzerStore.QUICK, settings(), T0 + 2).renamed);
        assertEquals("new1", store.events(ME, AnalyzerViewer.types(AnalyzerViewer.F_PROFILE), 5, 0).get(0).oldValue);
    }

    @Test public void eventsPageNewestFirstAndPrune() {
        for (int i = 0; i < 5; i++) store.logOwnAction(ME, AnalyzerDiff.OWN_FOLLOW, String.valueOf(i), "u" + i, T0 + i * D);
        List<AnalyzerDiff.Event> page = store.events(ME, null, 2, 0);
        assertEquals("4", page.get(0).userId);
        assertEquals("3", page.get(1).userId);
        assertEquals("2", store.events(ME, null, 2, 2).get(0).userId);
        assertEquals(0, store.prune(0));
        assertEquals(2, store.prune(T0 + 2 * D));
        assertEquals(3, store.events(ME, null, 50, 0).size());
    }

    @Test public void updateLogRecordsRuns() {
        store.applySnapshot(ME, F, snap("1", "2"), false, AnalyzerStore.QUICK, settings(), T0);
        store.applySnapshot(ME, F, snap("1", "3"), true, AnalyzerStore.FULL, settings(), T0 + D);
        List<AnalyzerStore.Run> runs = store.runs(ME, 10);
        assertEquals(2, runs.size());
        AnalyzerStore.Run last = runs.get(0);
        assertEquals(AnalyzerStore.FULL, last.source);
        assertEquals(F, last.kind);
        assertEquals(2, last.count);
        assertTrue(last.complete);
        assertEquals(1, last.lost); // "2" left; gains unknown because the baseline was partial
        assertEquals(0, last.gained);
        assertFalse(runs.get(1).complete);
        assertEquals(1, store.runs(ME, 1).size());
    }

    @Test public void updateLogIsCapped() {
        for (int i = 0; i < AnalyzerStore.MAX_RUNS + 5; i++)
            store.applySnapshot(ME, F, snap("1"), false, AnalyzerStore.QUICK, settings(), T0 + i);
        assertEquals(AnalyzerStore.MAX_RUNS, store.runs(ME, 10_000).size());
    }

    @Test public void fullStartsFeedTheRateLimit() {
        assertEquals(0, store.fullStarts().length);
        store.markFullStart(ME, T0);
        store.markFullStart(ME, T0 + 1000);
        long[] starts = store.fullStarts();
        assertEquals(2, starts.length);
        assertEquals(T0 + 1000, starts[0]);
        AnalyzerSettings s = settings();
        s.fullUpdate = true;
        s.fullIntervalHours = 24;
        assertTrue(s.fullUpdateWait(starts, T0 + 2000) > 0);
        // starts older than a week are dropped
        store.markFullStart(ME, T0 + 8 * D);
        assertEquals(1, store.fullStarts().length);
    }

    @Test public void clearAccountKeepsOthersAndRateLimit() {
        store.applySnapshot(ME, F, snap("1", "2"), true, AnalyzerStore.QUICK, settings(), T0);
        store.applySnapshot(ME, F, snap("2"), true, AnalyzerStore.QUICK, settings(), T0 + 1);
        store.keep(ME, "9", "u9", T0);
        store.applySnapshot("200", F, snap("5"), true, AnalyzerStore.QUICK, settings(), T0);
        store.applySnapshot(ME, G, snap("3"), true, AnalyzerStore.QUICK, settings(), T0 + 2);
        store.markFullStart(ME, T0);
        assertTrue(store.clearAccount(ME) > 0);
        assertEquals(0, store.count(ME, F));
        assertEquals(0, store.count(ME, G));
        assertTrue(store.events(ME, null, 10, 0).isEmpty());
        assertTrue(store.runs(ME, 10).isEmpty());
        assertTrue(store.keepIds(ME).isEmpty());
        assertEquals(0, store.lastSnapshot(ME));
        assertNull(store.get("last_self"));
        assertEquals(1, store.count("200", F));
        assertEquals(1, store.fullStarts().length);
        assertEquals(Arrays.asList("200"), store.accounts());
    }

    @Test public void smallValues() {
        assertNull(store.get("x"));
        assertEquals(0, store.getLong("x"));
        store.put("x", "42");
        assertEquals(42, store.getLong("x"));
        store.put("x", "nope");
        assertEquals(0, store.getLong("x"));
    }

    @Test public void databaseLivesInGivenFolder() {
        assertTrue(new java.io.File(store.dir(), "analyzer.db").exists());
    }
}
