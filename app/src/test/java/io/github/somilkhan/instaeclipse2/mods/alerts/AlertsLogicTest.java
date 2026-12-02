package io.github.somilkhan.instaeclipse2.mods.alerts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class AlertsLogicTest {
    private static List<String> l(String... s) { return Arrays.asList(s); }
    private static final Function<String, String> ID = s -> s.startsWith("?") ? null : s;

    // ---- pinned chats ----
    @Test public void parseDropsBlanksAndDuplicates() {
        assertEquals(l("a", "b"), PinnedOrder.parse(" a \n\nb\na\n"));
        assertEquals(Collections.emptyList(), PinnedOrder.parse(null));
    }

    @Test public void formatRoundTrips() {
        List<String> ids = l("111", "222", "333");
        assertEquals(ids, PinnedOrder.parse(PinnedOrder.format(ids)));
    }

    @Test public void togglePinsToFrontAndUnpins() {
        List<String> p = PinnedOrder.toggle(l("a", "b"), "c", true);
        assertEquals(l("c", "a", "b"), p);
        assertEquals(l("a", "c", "b"), PinnedOrder.toggle(l("c", "a", "b"), "a", true));
        assertEquals(l("c", "b"), PinnedOrder.toggle(l("c", "a", "b"), "a", false));
    }

    @Test public void reorderMovesPinnedFirstInPinOrderAndKeepsTheRest() {
        List<String> rows = l("r1", "p2", "r2", "p1", "r3");
        assertEquals(l("p1", "p2", "r1", "r2", "r3"), PinnedOrder.reorder(rows, l("p1", "p2"), ID));
    }

    @Test public void reorderReturnsSameListWhenNothingMoves() {
        List<String> rows = l("p1", "r1", "r2");
        assertSame(rows, PinnedOrder.reorder(rows, l("p1"), ID));
        assertSame(rows, PinnedOrder.reorder(rows, l("x"), ID));
        assertSame(rows, PinnedOrder.reorder(rows, Collections.emptyList(), ID));
    }

    @Test public void reorderNeverMovesUnknownRows() {
        List<String> rows = l("?a", "r1", "p1");
        assertEquals(l("p1", "?a", "r1"), PinnedOrder.reorder(rows, l("p1"), ID));
    }

    // ---- chat sounds ----
    @Test public void directChannels() {
        assertTrue(ChatSoundRules.isDirectChannel("ig_direct"));
        assertTrue(ChatSoundRules.isDirectChannel("ig_direct_requests"));
        assertFalse(ChatSoundRules.isDirectChannel("ig_direct_video_chat"));
        assertFalse(ChatSoundRules.isDirectChannel("ig_likes"));
        assertFalse(ChatSoundRules.isDirectChannel(null));
    }

    @Test public void matchByIdNeedsAWholeToken() {
        List<String> threads = l("340282366841710300949128123456789");
        assertEquals(threads.get(0), ChatSoundRules.matchById(threads, l(null, "direct_v2_message|340282366841710300949128123456789")));
        assertNull(ChatSoundRules.matchById(threads, l("3402823668417103009491281234567890")));
        assertNull(ChatSoundRules.matchById(l("12345"), l("12345"))); // too short to trust
    }

    @Test public void matchByNameIgnoresCaseAndSpace() {
        Map<String, String> names = new HashMap<>();
        names.put("t1", "Best Friend");
        names.put("t2", "");
        assertEquals("t1", ChatSoundRules.matchByName(names, l(null, " best friend ")));
        assertNull(ChatSoundRules.matchByName(names, l("Someone else")));
    }

    @Test public void channelIdChangesWithSound() {
        String a = ChatSoundRules.channelId("t1", "content://a");
        String b = ChatSoundRules.channelId("t1", "content://b");
        assertNotEquals(a, b);
        assertEquals(a, ChatSoundRules.channelId("t1", "content://a"));
        assertTrue(ChatSoundRules.isChannelOf(a, "t1"));
        assertFalse(ChatSoundRules.isChannelOf(a, "t"));
        assertTrue(ChatSoundRules.channelId("t1", "").startsWith(ChatSoundRules.CHANNEL_PREFIX + "t1_"));
    }

    // ---- calls ----
    @Test public void incomingCallClassifier() {
        assertTrue(CallRules.isIncomingCall("ig_direct_video_chat", "call", true, true));
        assertTrue(CallRules.isIncomingCall("other", "call", false, true));
        assertFalse(CallRules.isIncomingCall("ig_direct_video_chat", "call", false, false)); // ongoing call
        assertFalse(CallRules.isIncomingCall("ig_direct", "msg", true, false));
    }

    @Test public void incomingCallScreen() {
        assertTrue(CallRules.isIncomingCallScreen("com.instagram.android.RtcCallActivity", CallRules.INCOMING_ACTION));
        assertFalse(CallRules.isIncomingCallScreen("com.instagram.android.RtcCallActivity", "other"));
        assertFalse(CallRules.isIncomingCallScreen("X.Main", CallRules.INCOMING_ACTION));
    }

    // ---- ghost status ----
    @Test public void ghostStatus() {
        boolean[] on = {false, true, false};
        assertTrue(GhostStatus.active(on, new boolean[]{true, false, false}, false));
        assertFalse(GhostStatus.active(on, new boolean[]{true, false, false}, true));
        assertTrue(GhostStatus.active(on, new boolean[]{false, true, false}, true));
        assertFalse(GhostStatus.active(new boolean[3], new boolean[]{true, true, true}, false));
    }

    // ---- unsent notification ----
    @Test public void unsentNoticeText() {
        assertEquals("Ann", UnsentNotice.title(" Ann ", "Someone"));
        assertEquals("Someone", UnsentNotice.title("", "Someone"));
        assertEquals("hidden", UnsentNotice.body("secret", false, "hidden"));
        assertEquals("a b", UnsentNotice.body("a\n\n b", true, "hidden"));
        assertEquals("hidden", UnsentNotice.body("  ", true, "hidden"));
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 300; i++) big.append('x');
        String cut = UnsentNotice.body(big.toString(), true, "h");
        assertEquals(UnsentNotice.MAX_PREVIEW, cut.length());
        assertTrue(cut.endsWith("\u2026"));
        assertEquals(UnsentNotice.id("t1"), UnsentNotice.id("t1"));
    }

    // ---- unlock window ----
    @Test public void unlockWindowExpiresAndRelocks() {
        UnlockWindow w = new UnlockWindow(1000);
        assertFalse(w.isUnlocked(0));
        w.unlock(5000);
        assertTrue(w.isUnlocked(5500));
        assertFalse(w.isUnlocked(6000));
        assertFalse(w.isUnlocked(4000));
        w.unlock(7000);
        w.relock();
        assertFalse(w.isUnlocked(7001));
    }
}
