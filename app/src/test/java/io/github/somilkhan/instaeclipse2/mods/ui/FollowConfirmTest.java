package io.github.somilkhan.instaeclipse2.mods.ui;

import static org.junit.Assert.*;
import org.junit.Test;
import io.github.somilkhan.instaeclipse2.mods.ui.FollowConfirm.Action;

public class FollowConfirmTest {
    @Test public void mapsFollowTypes() {
        assertEquals(Action.FOLLOW, FollowConfirm.actionFor("FOLLOW"));
        assertEquals(Action.FOLLOW, FollowConfirm.actionFor("FOLLOW_BACK"));
    }
    @Test public void mapsUnfollowTypes() {
        assertEquals(Action.UNFOLLOW, FollowConfirm.actionFor("FOLLOWING"));
        assertEquals(Action.UNFOLLOW, FollowConfirm.actionFor("UNFOLLOW"));
        assertEquals(Action.CANCEL_REQUEST, FollowConfirm.actionFor("REQUESTED"));
    }
    @Test public void unknownNeverPrompts() {
        for (String s : new String[]{null, "", "MESSAGE", "LOADING", "UNBLOCK", "CONFIRM", "follow"})
            assertEquals(Action.NONE, FollowConfirm.actionFor(s));
        assertFalse(FollowConfirm.shouldConfirm(Action.NONE, true, true));
    }
    @Test public void switchesAreIndependent() {
        assertTrue(FollowConfirm.shouldConfirm(Action.FOLLOW, true, false));
        assertFalse(FollowConfirm.shouldConfirm(Action.FOLLOW, false, true));
        assertTrue(FollowConfirm.shouldConfirm(Action.UNFOLLOW, false, true));
        assertTrue(FollowConfirm.shouldConfirm(Action.CANCEL_REQUEST, false, true));
        assertFalse(FollowConfirm.shouldConfirm(Action.CANCEL_REQUEST, true, false));
    }
}
