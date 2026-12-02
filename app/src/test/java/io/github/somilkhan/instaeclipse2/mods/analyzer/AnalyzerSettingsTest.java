package io.github.somilkhan.instaeclipse2.mods.analyzer;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class AnalyzerSettingsTest {
    private static final long H = AnalyzerSettings.HOUR_MS, D = AnalyzerSettings.DAY_MS;
    private static final long NOW = 1_700_000_000_000L;

    private static AnalyzerSettings full(int hours) {
        AnalyzerSettings s = new AnalyzerSettings();
        s.enabled = true;
        s.fullUpdate = true;
        s.fullIntervalHours = hours;
        return s;
    }

    @After public void reset() {
        for (FeatureCatalog.Entry e : FeatureCatalog.ALL)
            if (e.key.contains("analyzer"))
                FeatureCatalog.set(e.key, e.type == FeatureCatalog.Type.BOOL ? (Object) (e.def == 1) : (Object) e.def);
    }

    @Test public void choiceIndexesMapToDays() {
        assertEquals(0, AnalyzerSettings.keepDays(0));
        assertEquals(90, AnalyzerSettings.keepDays(3));
        assertEquals(0, AnalyzerSettings.keepDays(99));
        assertEquals(0, AnalyzerSettings.reminderDays(0));
        assertEquals(7, AnalyzerSettings.reminderDays(3));
        assertEquals(0, AnalyzerSettings.reminderDays(-1));
    }

    @Test public void defaultsAreSafe() {
        AnalyzerSettings s = AnalyzerSettings.fromCatalog();
        assertFalse("quick check is opt-in", s.enabled);
        assertFalse("full update is off by default", s.fullUpdate);
        assertFalse(s.fullReadyNotify);
        assertFalse(s.profileButton);
        assertEquals(0, s.reminderDays);
        assertEquals(90, s.keepDays);
        assertEquals(24, s.fullIntervalHours);
        assertEquals(40, s.fullMaxPages);
        assertTrue(FeatureCatalog.entry("analyzer_full_update").risk);
        assertTrue(FeatureCatalog.entry("analyzer_safety").risk);
        assertTrue(FeatureCatalog.entry("analyzer_full_max_pages").risk);
        assertTrue(FeatureCatalog.entry("analyzer_full_ready_notify").risk);
        // Owner decision: every Analyzer option shows the Risk label (see FeatureCatalogTest).
        assertTrue(FeatureCatalog.entry("analyzer_quick_check").risk);
        assertFalse(FeatureCatalog.entry("biometric_analyzer").risk);
    }

    @Test public void fullUpdateNeedsQuickCheck() {
        FeatureCatalog.set("analyzer_full_update", true);
        assertFalse(AnalyzerSettings.fromCatalog().fullUpdate);
        FeatureCatalog.set("analyzer_quick_check", true);
        AnalyzerSettings s = AnalyzerSettings.fromCatalog();
        assertTrue(s.enabled);
        assertTrue(s.fullUpdate);
        assertTrue("sub switches on by default", s.profileChanges && s.ownActions);
    }

    @Test public void eventCutoff() {
        AnalyzerSettings s = new AnalyzerSettings();
        assertEquals(0, s.eventCutoff(NOW));
        s.keepDays = 30;
        assertEquals(NOW - 30 * D, s.eventCutoff(NOW));
    }

    @Test public void fullUpdateOffMeansNever() {
        AnalyzerSettings s = full(24);
        s.fullUpdate = false;
        assertEquals(-1, s.fullUpdateWait(new long[0], NOW));
    }

    @Test public void fullUpdateIntervalAndFloor() {
        assertEquals(0, full(24).fullUpdateWait(new long[0], NOW));
        assertEquals(0, full(24).fullUpdateWait(null, NOW));
        assertEquals(20 * H, full(24).fullUpdateWait(new long[]{NOW - 4 * H}, NOW));
        assertEquals(0, full(24).fullUpdateWait(new long[]{NOW - 24 * H}, NOW));
        // stored value below the floor is raised to 6 h
        assertEquals(5 * H, full(1).fullUpdateWait(new long[]{NOW - H}, NOW));
        assertEquals(6 * H, full(0).fullIntervalMs());
    }

    @Test public void fullUpdateDailyCap() {
        // two runs in the last day, interval already passed: wait for the older one to leave the window
        long[] starts = {NOW - 7 * H, NOW - 20 * H};
        assertEquals(4 * H, full(6).fullUpdateWait(starts, NOW));
    }

    @Test public void clockMovedBackStillWaits() {
        assertEquals(6 * H, full(6).fullUpdateWait(new long[]{NOW + 5 * D}, NOW));
    }

    @Test public void pageCapIsBounded() {
        AnalyzerSettings s = new AnalyzerSettings();
        s.fullMaxPages = 0;
        assertEquals(1, s.pageCap());
        s.fullMaxPages = 5000;
        assertEquals(AnalyzerSettings.MAX_FULL_PAGES, s.pageCap());
        s.fullMaxPages = 40;
        assertEquals(40, s.pageCap());
    }

    @Test public void fullReadyNoticeOncePerRun() {
        AnalyzerSettings s = full(6);
        s.fullReadyNotify = true;
        long last = NOW - 7 * H;
        assertTrue(s.fullReadyNotice(new long[]{last}, 0, NOW));
        assertFalse("already told for this run", s.fullReadyNotice(new long[]{last}, last, NOW));
        assertFalse("still waiting", s.fullReadyNotice(new long[]{NOW - H}, 0, NOW));
        assertFalse("never ran: nothing to announce", s.fullReadyNotice(new long[0], 0, NOW));
        s.fullReadyNotify = false;
        assertFalse(s.fullReadyNotice(new long[]{last}, 0, NOW));
    }

    @Test public void reminderDue() {
        AnalyzerSettings s = new AnalyzerSettings();
        s.enabled = true;
        s.reminderDays = 3;
        assertTrue("no snapshot yet", s.reminderDue(0, 0, NOW));
        assertFalse("fresh snapshot", s.reminderDue(NOW - D, 0, NOW));
        assertTrue("old snapshot", s.reminderDue(NOW - 4 * D, 0, NOW));
        assertFalse("reminded recently", s.reminderDue(NOW - 4 * D, NOW - D, NOW));
        assertTrue("reminded long ago", s.reminderDue(NOW - 10 * D, NOW - 4 * D, NOW));
        s.reminderDays = 0;
        assertFalse(s.reminderDue(0, 0, NOW));
        s.reminderDays = 3;
        s.enabled = false;
        assertFalse(s.reminderDue(0, 0, NOW));
    }

    @Test public void waitText() {
        assertEquals("1 min", AnalyzerFullUpdate.waitText(1));
        assertEquals("2 h 0 min", AnalyzerFullUpdate.waitText(2 * H));
        assertEquals("3 h 20 min", AnalyzerFullUpdate.waitText(3 * H + 19 * 60_000 + 1));
    }
}
