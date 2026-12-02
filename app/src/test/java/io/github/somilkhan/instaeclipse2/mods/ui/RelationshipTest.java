package io.github.somilkhan.instaeclipse2.mods.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import io.github.somilkhan.instaeclipse2.mods.ui.Relationship.State;

public class RelationshipTest {

    private static final List<String> LABELS = List.of("Mutual", "Follows you", "Doesn't follow back", "Doesn't follow you");

    private static String label(State s) {
        switch (s) {
            case MUTUAL: return "Mutual";
            case FOLLOWS_YOU: return "Follows you";
            case YOU_FOLLOW: return "Doesn't follow back";
            default: return "Doesn't follow you";
        }
    }

    @Test public void mutual() { assertEquals(State.MUTUAL, Relationship.of(true, true)); }
    @Test public void followsYou() { assertEquals(State.FOLLOWS_YOU, Relationship.of(false, true)); }
    @Test public void youFollow() { assertEquals(State.YOU_FOLLOW, Relationship.of(true, false)); }
    @Test public void neither() { assertEquals(State.NONE, Relationship.of(false, false)); }

    @Test public void unknownFollowedByMeansNoLabel() {
        assertNull(Relationship.of(true, null));
        assertNull(Relationship.of(null, null));
    }

    @Test public void unknownFollowingDegradesToTwoStates() {
        assertEquals(State.FOLLOWS_YOU, Relationship.of(null, true));
        assertEquals(State.NONE, Relationship.of(null, false));
    }

    @Test public void parsesFriendshipBody() {
        String body = "{\"following\": true,\"followed_by\":false,\"blocking\":false,\"is_following_you\":true}";
        assertEquals(Boolean.TRUE, Relationship.parseFollowing(body));
        assertEquals(Boolean.FALSE, Relationship.parseFollowedBy(body));
        assertNull(Relationship.parseFollowing("{\"followed_by\":true}"));
        assertNull(Relationship.parseFollowing(null));
    }

    @Test public void appendsOnce() {
        String once = Relationship.withLabel("Jane Doe", "Mutual", LABELS);
        assertEquals("Jane Doe · Mutual", once);
        assertEquals(once, Relationship.withLabel(once, "Mutual", LABELS));
    }

    /** Recycled / rebound header: every transition replaces the label, never stacks it. */
    @Test public void everyStateTransitionReplacesLabel() {
        for (State from : State.values()) {
            for (State to : State.values()) {
                String shown = Relationship.withLabel("Jane Doe", label(from), LABELS);
                String next = Relationship.withLabel(shown, label(to), LABELS);
                assertEquals(from + "->" + to, "Jane Doe · " + label(to), next);
            }
        }
    }

    /** Same view recycled for a different profile: new name from IG, then our label. */
    @Test public void recycledViewWithNewNameGetsOwnLabel() {
        Relationship.withLabel("Jane Doe", "Mutual", LABELS);
        assertEquals("John · Follows you", Relationship.withLabel("John", "Follows you", LABELS));
    }

    @Test public void separatorInsideRealNameIsKept() {
        assertEquals("A · B", Relationship.strip("A · B", LABELS));
        assertEquals("A · B · Mutual", Relationship.withLabel("A · B", "Mutual", LABELS));
    }

    @Test public void emptyNameShowsLabelAlone() {
        assertEquals("Mutual", Relationship.withLabel("", "Mutual", LABELS));
    }

    @Test public void coloursMeetWcagAaOnBothThemes() {
        int white = 0xFFFFFFFF, black = 0xFF000000, igDark = 0xFF0C1014;
        for (State s : State.values()) {
            assertTrue(s + " light", Relationship.contrast(Relationship.color(s, false), white) >= 4.5);
            assertTrue(s + " dark", Relationship.contrast(Relationship.color(s, true), black) >= 4.5);
            assertTrue(s + " ig dark", Relationship.contrast(Relationship.color(s, true), igDark) >= 4.5);
        }
    }

    @Test public void detectsThemeFromTextColour() {
        assertTrue(Relationship.isLight(0xFFF5F5F5));
        assertFalse(Relationship.isLight(0xFF000000));
    }
}
