package io.github.somilkhan.instaeclipse2.mods.history;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class HistoryStoreTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private HistoryStore st;
    private static final long T0 = 1_700_000_000_000L;
    private static final long DAY = HistorySettings.DAY_MS;

    @Before public void open() throws Exception { st = new HistoryStore(tmp.newFolder("h")); }
    @After public void close() { st.close(); }

    private HistoryStore.Item rec(String type, String id, String owner, long at, long dwell) {
        HistoryStore.Item it = new HistoryStore.Item(type, id);
        it.owner = owner;
        it.title = "caption of " + id;
        it.dwellMs = dwell;
        return st.record(it, at);
    }

    private File preview(HistoryStore.Item row, int bytes) throws Exception {
        File f = new File(st.previewDir(), row.rowId + ".jpg");
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[bytes]); }
        st.setPreview(row.rowId, f.getAbsolutePath(), bytes);
        return f;
    }

    private static HistorySettings settings() {
        HistorySettings s = new HistorySettings();
        s.enabled = true;
        for (String t : HistoryType.ALL) s.types.add(t);
        return s;
    }

    @Test public void recordInsertsThenMergesViews() {
        HistoryStore.Item a = rec(HistoryType.POST, "1", "alice", T0, 2000);
        assertTrue(a.rowId > 0);
        assertEquals(1, a.views);
        HistoryStore.Item b = rec(HistoryType.POST, "1", null, T0 + 10_000, 3000); // same view window
        assertEquals(a.rowId, b.rowId);
        assertEquals(1, b.views);
        assertEquals(5000, b.dwellMs);
        assertEquals("alice", b.owner); // null owner does not erase
        HistoryStore.Item c = rec(HistoryType.POST, "1", "alice", T0 + 10_000 + HistoryStore.SAME_VIEW_MS, 0);
        assertEquals(2, c.views);
        assertEquals(T0, c.firstSeen);
        assertEquals(T0 + 10_000 + HistoryStore.SAME_VIEW_MS, c.lastSeen);
        assertEquals(1, st.count(null));
    }

    @Test public void sameIdDifferentTypesAreSeparate() {
        rec(HistoryType.POST, "5", "a", T0, 0);
        rec(HistoryType.REEL, "5", "a", T0, 0);
        assertEquals(2, st.count(null));
        assertEquals(1, st.count(HistoryType.REEL));
    }

    @Test public void rejectsMissingId() {
        assertNull(st.record(new HistoryStore.Item(HistoryType.POST, ""), T0));
        assertNull(st.record(new HistoryStore.Item(HistoryType.POST, null), T0));
    }

    @Test public void queryNewestFirstWithTypeAndSearch() {
        rec(HistoryType.POST, "1", "alice", T0, 0);
        rec(HistoryType.REEL, "2", "bob", T0 + 1000, 0);
        rec(HistoryType.PROFILE, "3", "alice_b", T0 + 2000, 0);
        List<HistoryStore.Item> all = st.query(null, null, 10, 0);
        assertEquals("3", all.get(0).itemId);
        assertEquals("1", all.get(2).itemId);
        assertEquals(1, st.query(HistoryType.REEL, null, 10, 0).size());
        assertEquals(2, st.query(null, "ALICE", 10, 0).size());
        assertEquals(1, st.query(null, "alice_", 10, 0).size()); // _ is literal
        assertEquals(0, st.query(null, "%", 10, 0).size());       // % is literal
        assertEquals(1, st.query(null, "caption of 2", 10, 0).size());
        List<HistoryStore.Item> page2 = st.query(null, null, 2, 2);
        assertEquals(1, page2.size());
        assertEquals("1", page2.get(0).itemId);
    }

    @Test public void retentionDeletesOldEntriesAndPreviews() throws Exception {
        HistoryStore.Item old = rec(HistoryType.POST, "1", "a", T0, 0);
        File f = preview(old, 100);
        rec(HistoryType.POST, "2", "a", T0 + 6 * DAY, 0);
        HistorySettings s = settings();
        s.retentionDays = 7;
        HistoryStore.Pruned p = st.enforce(s, T0 + 8 * DAY);
        assertEquals(1, p.retention);
        assertNull(st.find(HistoryType.POST, "1"));
        assertNotNull(st.find(HistoryType.POST, "2"));
        assertFalse(f.exists());
    }

    @Test public void keepLimitKeepsNewest() {
        for (int i = 0; i < 5; i++) rec(HistoryType.POST, "" + i, "a", T0 + i * 1000, 0);
        HistorySettings s = settings();
        s.keepLimit = 3;
        assertEquals(2, st.enforce(s, T0 + 10_000).overLimit);
        assertEquals(3, st.count(null));
        assertNull(st.find(HistoryType.POST, "0"));
        assertNull(st.find(HistoryType.POST, "1"));
        assertNotNull(st.find(HistoryType.POST, "4"));
    }

    @Test public void expiredStoriesRemovedOnlyWhenOn() {
        HistoryStore.Item story = new HistoryStore.Item(HistoryType.STORY, "9");
        story.expiresAt = T0 + DAY;
        st.record(story, T0);
        HistoryStore.Item live = new HistoryStore.Item(HistoryType.STORY, "10");
        live.expiresAt = T0 + 3 * DAY;
        st.record(live, T0);
        HistorySettings s = settings();
        assertEquals(0, st.enforce(s, T0 + 2 * DAY).expiredStories);
        s.expireStories = true;
        assertEquals(1, st.enforce(s, T0 + 2 * DAY).expiredStories);
        assertNull(st.find(HistoryType.STORY, "9"));
        assertNotNull(st.find(HistoryType.STORY, "10"));
    }

    @Test public void previewCapsKeepEntries() throws Exception {
        File[] files = new File[4];
        for (int i = 0; i < 4; i++) files[i] = preview(rec(HistoryType.POST, "" + i, "a", T0 + i * DAY, 0), 400_000);
        assertEquals(4, st.previewCount());
        assertEquals(1_600_000, st.previewBytes());
        HistorySettings s = settings();
        s.previewKeepLimit = 3;
        assertEquals(1, st.enforce(s, T0 + 4 * DAY).previewsOverLimit);
        assertFalse(files[0].exists());
        assertEquals(4, st.count(null));
        s.previewKeepLimit = 0;
        s.previewSpaceMb = 1; // 1 MiB fits two 400 kB previews
        assertEquals(1, st.enforce(s, T0 + 4 * DAY).previewsOverSpace);
        assertFalse(files[1].exists());
        assertEquals(2, st.previewCount());
        s.previewSpaceMb = 0;
        s.previewRetentionDays = 1;
        assertEquals(1, st.enforce(s, T0 + 4 * DAY).previewsOld); // entry 2 last seen 2 days before
        assertTrue(files[3].exists());
        assertEquals(1, st.previewCount());
        assertEquals(4, st.count(null));
    }

    @Test public void clearOperations() throws Exception {
        HistoryStore.Item a = rec(HistoryType.POST, "1", "a", T0, 0);
        File fa = preview(a, 10);
        rec(HistoryType.REEL, "2", "a", T0 + 2 * DAY, 0);
        rec(HistoryType.PROFILE, "3", "a", T0 + 3 * DAY, 0);
        assertEquals(1, st.clearPreviews());
        assertFalse(fa.exists());
        assertEquals(0, st.previewCount());
        assertEquals(1, st.clearOlder(T0 + DAY));
        assertEquals(1, st.clearType(HistoryType.REEL));
        assertEquals(1, st.count(null));
        HistoryStore.Item p = st.find(HistoryType.PROFILE, "3");
        assertEquals(1, st.delete(p.rowId));
        rec(HistoryType.POST, "4", "a", T0, 0);
        assertEquals(1, st.clearAll());
        assertEquals(0, st.count(null));
        assertTrue(st.usedBytes() > 0); // the database file itself
    }
}
