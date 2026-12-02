package io.github.somilkhan.instaeclipse2.mods.history;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class HistoryLogicTest {
    private static final long DAY = HistorySettings.DAY_MS;

    private static HistorySettings on(String... types) {
        HistorySettings s = new HistorySettings();
        s.enabled = true;
        s.types.addAll(Arrays.asList(types));
        return s;
    }

    @Test public void acceptsHonoursSwitchesTypesAndMinTime() {
        HistorySettings s = on(HistoryType.POST, HistoryType.STORY);
        assertTrue(s.accepts(HistoryType.POST, 0));
        assertFalse(s.accepts(HistoryType.REEL, 10_000));
        assertFalse(s.accepts(null, 10_000));
        s.minSeconds = 3;
        assertFalse(s.accepts(HistoryType.POST, 2_999));
        assertTrue(s.accepts(HistoryType.STORY, 3_000));
        s.enabled = false;
        assertFalse(s.accepts(HistoryType.POST, 10_000));
    }

    @Test public void cutoffsAndCaps() {
        HistorySettings s = on();
        assertEquals(0, s.entryCutoff(10 * DAY));
        assertEquals(0, s.previewCutoff(10 * DAY));
        assertEquals(0, s.previewSpaceBytes());
        s.retentionDays = HistorySettings.retentionDays(2); // 7
        s.previewRetentionDays = HistorySettings.retentionDays(1); // 1
        s.previewSpaceMb = 200;
        assertEquals(3 * DAY, s.entryCutoff(10 * DAY));
        assertEquals(9 * DAY, s.previewCutoff(10 * DAY));
        assertEquals(200L * 1024 * 1024, s.previewSpaceBytes());
        assertEquals(0, HistorySettings.retentionDays(-1));
        assertEquals(0, HistorySettings.retentionDays(99));
        assertEquals(365, HistorySettings.retentionDays(5));
    }

    @Test public void storyExpiryAndEpochs() {
        assertEquals(500, HistorySettings.storyExpiry(500, 100, 50));
        assertEquals(100 + DAY, HistorySettings.storyExpiry(0, 100, 50));
        assertEquals(50 + DAY, HistorySettings.storyExpiry(0, 0, 50));
        assertEquals(1_700_000_000_000L, HistorySettings.toMillis(1_700_000_000L));
        assertEquals(1_700_000_000_000L, HistorySettings.toMillis(1_700_000_000_000L));
        assertEquals(0, HistorySettings.toMillis(-5));
    }

    @Test public void typeKeys() {
        assertEquals("history_posts", HistoryType.key(HistoryType.POST));
        assertEquals("history_profiles", HistoryType.key(HistoryType.PROFILE));
        assertTrue(HistoryType.known(HistoryType.HIGHLIGHT));
        assertFalse(HistoryType.known("dm"));
    }

    @Test public void dwellTrackerMeasuresVisits() {
        DwellTracker<String> d = new DwellTracker<>(2);
        assertTrue(d.enter("a", "A", 100));
        assertFalse(d.enter("a", "A", 150));
        DwellTracker.Visit<String> v = d.exit("a", 400);
        assertEquals(300, v.dwellMs);
        assertEquals("A", v.model);
        assertNull(d.exit("a", 500));
        assertNull(d.exit(null, 500));
    }

    @Test public void dwellTrackerPartsEndWithLastPart() {
        DwellTracker<String> d = new DwellTracker<>(8);
        d.enter("post", "header", "M", 0);
        d.enter("post", "media", "M", 50);
        assertNull(d.exit("post", "header", 100));
        DwellTracker.Visit<String> v = d.exit("post", "media", 900);
        assertEquals(900, v.dwellMs);
    }

    @Test public void dwellTrackerBoundedAndFlush() {
        DwellTracker<String> d = new DwellTracker<>(2);
        d.enter("a", "A", 0);
        d.enter("b", "B", 0);
        d.enter("c", "C", 0); // evicts a
        assertNull(d.exit("a", 10));
        List<DwellTracker.Visit<String>> all = d.exitAll(20);
        assertEquals(2, all.size());
        assertTrue(d.exitAll(30).isEmpty());
    }

    @Test public void links() {
        HistoryStore.Item post = new HistoryStore.Item(HistoryType.POST, "123");
        post.code = "AbC";
        assertEquals("instagram://media?id=123", HistoryLinks.primary(post));
        assertEquals("https://www.instagram.com/p/AbC/", HistoryLinks.web(post));
        HistoryStore.Item reel = new HistoryStore.Item(HistoryType.REEL, "x");
        reel.code = "R1";
        assertEquals("https://www.instagram.com/reel/R1/", HistoryLinks.primary(reel));
        HistoryStore.Item story = new HistoryStore.Item(HistoryType.STORY, "77");
        story.owner = "bob";
        assertEquals("https://www.instagram.com/stories/bob/77/", HistoryLinks.primary(story));
        HistoryStore.Item hl = new HistoryStore.Item(HistoryType.HIGHLIGHT, "highlight:1789");
        assertEquals("https://www.instagram.com/stories/highlights/1789/", HistoryLinks.web(hl));
        HistoryStore.Item prof = new HistoryStore.Item(HistoryType.PROFILE, "42");
        prof.owner = "carol";
        assertEquals("instagram://user?username=carol", HistoryLinks.primary(prof));
        assertEquals("https://www.instagram.com/carol/", HistoryLinks.web(prof));
        assertNull(HistoryLinks.primary(new HistoryStore.Item(HistoryType.PROFILE, "42")));
        assertNull(HistoryLinks.primary(null));
    }

    @Test public void trackersRules() {
        assertTrue(HistoryFeedTracker.onScreen("ENTER", 0.5f));
        assertTrue(HistoryFeedTracker.onScreen(null, 0.9f));
        assertFalse(HistoryFeedTracker.onScreen("UPDATE", 0.49f));
        assertFalse(HistoryFeedTracker.onScreen("EXIT", 1f));
        assertEquals(-1, HistoryReelsTracker.onScreen(-1, 100, 0));
        assertEquals(5000, HistoryReelsTracker.onScreen(5000, 10_000, 0));
        assertEquals(3000, HistoryReelsTracker.onScreen(9000, 10_000, 7000)); // preloaded early
        assertTrue(HistoryStoryTracker.isHighlight("highlight:123"));
        assertFalse(HistoryStoryTracker.isHighlight("highlight:"));
        assertFalse(HistoryStoryTracker.isHighlight("12345"));
    }

    @Test public void lockAreaKey() {
        assertNull(HistoryLock.areaKey(false, true));
        assertEquals("security_history", HistoryLock.areaKey(true, false));
        assertEquals("biometric_history", HistoryLock.areaKey(true, true));
    }

    @Test public void recorderHelpers() {
        assertEquals(1, HistoryRecorder.sampleSize(240, 240, 240));
        assertEquals(4, HistoryRecorder.sampleSize(1080, 1350, 240));
        assertEquals(1, HistoryRecorder.sampleSize(100, 50, 240));
        assertEquals(1_000L * 60 * 60 * 24 * 7, 7 * DAY);
        assertEquals(1000 - DAY, HistoryMenu.olderCutoff(1000, 1));
    }

    @Test public void viewerGroupingAndDuration() {
        long now = System.currentTimeMillis();
        HistoryStore.Item a = new HistoryStore.Item(HistoryType.POST, "1"); a.lastSeen = now;
        HistoryStore.Item b = new HistoryStore.Item(HistoryType.POST, "2"); b.lastSeen = now;
        HistoryStore.Item c = new HistoryStore.Item(HistoryType.POST, "3"); c.lastSeen = now - 3 * DAY;
        List<HistoryViewer.Row> rows = HistoryViewer.group(Arrays.asList(a, b, c), d -> "d" + d);
        assertEquals(5, rows.size());
        assertNull(rows.get(0).item);
        assertSame(a, rows.get(1).item);
        assertNull(rows.get(3).item);
        assertEquals("5s", HistoryViewer.duration(5_400));
        assertEquals("2m 5s", HistoryViewer.duration(125_000));
        assertEquals("1h 1m", HistoryViewer.duration(3_660_000));
    }
}
