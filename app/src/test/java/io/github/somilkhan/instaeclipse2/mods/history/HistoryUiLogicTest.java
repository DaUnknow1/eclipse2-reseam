package io.github.somilkhan.instaeclipse2.mods.history;

import static org.junit.Assert.*;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

/** Viewer / menu helpers (their classes hold a main-thread Handler, so they need Robolectric). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class HistoryUiLogicTest {
    private static final long DAY = HistorySettings.DAY_MS;

    @Test public void olderCutoff() {
        assertEquals(1000 - DAY, HistoryMenu.olderCutoff(1000, 1));
        assertEquals(1000 - 7 * DAY, HistoryMenu.olderCutoff(1000, 7));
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
