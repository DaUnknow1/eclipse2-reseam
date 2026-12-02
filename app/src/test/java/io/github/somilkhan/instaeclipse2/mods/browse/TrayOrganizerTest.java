package io.github.somilkhan.instaeclipse2.mods.browse;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TrayOrganizerTest {
    private static TrayOrganizer.Item it(String user, long latest, long seen, boolean muted, boolean cf, int count, String type) {
        return new TrayOrganizer.Item(user, user, latest, seen, muted, cf, count, type);
    }

    private static List<String> users(List<TrayOrganizer.Item> l) {
        List<String> out = new ArrayList<>();
        for (TrayOrganizer.Item i : l) out.add(i.user);
        return out;
    }

    private final List<TrayOrganizer.Item> tray = Arrays.asList(
            it("carol", 300, 0, false, false, 2, "user"),
            it("alice", 100, 100, false, true, 5, "user"),
            it("bob", 200, 0, true, false, 1, "user"),
            it("ad", 400, 0, false, false, 1, "ad_reel"),
            it("dave", 50, 0, false, false, 3, "user"));

    @Test public void defaultKeepsOrder() {
        TrayOrganizer.Options o = new TrayOrganizer.Options();
        assertTrue(o.isNoop());
        assertEquals(Arrays.asList("carol", "alice", "bob", "ad", "dave"), users(TrayOrganizer.organize(tray, o, 1000)));
    }

    @Test public void orders() {
        TrayOrganizer.Options o = new TrayOrganizer.Options();
        o.order = TrayOrganizer.ORDER_NEWEST;
        assertEquals(Arrays.asList("ad", "carol", "bob", "alice", "dave"), users(TrayOrganizer.organize(tray, o, 1000)));
        o.order = TrayOrganizer.ORDER_OLDEST;
        assertEquals(Arrays.asList("dave", "alice", "bob", "carol", "ad"), users(TrayOrganizer.organize(tray, o, 1000)));
        o.order = TrayOrganizer.ORDER_AZ;
        assertEquals(Arrays.asList("ad", "alice", "bob", "carol", "dave"), users(TrayOrganizer.organize(tray, o, 1000)));
        o.order = TrayOrganizer.ORDER_MOST;
        assertEquals(Arrays.asList("alice", "dave", "carol", "bob", "ad"), users(TrayOrganizer.organize(tray, o, 1000)));
    }

    @Test public void seenMutedFriends() {
        TrayOrganizer.Options o = new TrayOrganizer.Options();
        o.seen = TrayOrganizer.LAST;
        assertEquals("alice", users(TrayOrganizer.organize(tray, o, 1000)).get(4));
        o.seen = TrayOrganizer.HIDE;
        assertFalse(users(TrayOrganizer.organize(tray, o, 1000)).contains("alice"));
        o = new TrayOrganizer.Options();
        o.muted = TrayOrganizer.LAST;
        assertEquals("bob", users(TrayOrganizer.organize(tray, o, 1000)).get(4));
        o.muted = TrayOrganizer.HIDE;
        assertFalse(users(TrayOrganizer.organize(tray, o, 1000)).contains("bob"));
        o = new TrayOrganizer.Options();
        o.friendsFirst = true;
        assertEquals("alice", users(TrayOrganizer.organize(tray, o, 1000)).get(0));
    }

    @Test public void hoursAndContinuous() {
        TrayOrganizer.Options o = new TrayOrganizer.Options();
        o.hours = 1;
        long now = 3600 + 150;
        assertEquals(Arrays.asList("carol", "bob", "ad"), users(TrayOrganizer.organize(tray, o, now)));
        o = new TrayOrganizer.Options();
        o.continuous = true;
        assertFalse(users(TrayOrganizer.organize(tray, o, 1000)).contains("ad"));
        assertTrue(TrayOrganizer.isInterruption("netego_suggested_users"));
        assertFalse(TrayOrganizer.isInterruption("user"));
        assertFalse(TrayOrganizer.isInterruption(null));
    }

    @Test public void countLabel() {
        assertEquals("alice \u00b7 3", TrayOrganizer.countLabel("alice", 3));
        assertEquals("alice", TrayOrganizer.countLabel("alice", 0));
        assertNull(TrayOrganizer.countLabel(null, 3));
    }
}
