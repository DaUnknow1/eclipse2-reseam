package io.github.somilkhan.instaeclipse2.mods.analyzer;

import static org.junit.Assert.*;

import android.os.Bundle;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.Serializable;

import io.github.somilkhan.instaeclipse2.R;

/** Pure parts of the hooks: request parsing, own-list detection, change-log filters and texts. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class AnalyzerHooksLogicTest {

    enum Tab { FOLLOWERS, FOLLOWING, MUTUAL }

    static final class Data implements Serializable {
        final Tab tab;
        final String userId;
        Data(Tab tab, String userId) { this.tab = tab; this.userId = userId; }
    }

    public static final class FakeFragment {
        private final Bundle args;
        FakeFragment(Bundle args) { this.args = args; }
        public Bundle getArguments() { return args; }
    }

    private static FakeFragment frag(String token, Data d) {
        Bundle b = new Bundle();
        if (token != null) b.putString("IgSessionManager.SESSION_TOKEN_KEY", token);
        if (d != null) b.putSerializable("FollowListFragment.FollowListData", d);
        return new FakeFragment(b);
    }

    @Test public void parsesOwnFriendshipRequests() {
        assertArrayEquals(new String[]{AnalyzerDiff.OWN_FOLLOW, "123"}, AnalyzerOwnActions.parse("/api/v1/friendships/create/123/"));
        assertArrayEquals(new String[]{AnalyzerDiff.OWN_UNFOLLOW, "9"}, AnalyzerOwnActions.parse("/api/v2/friendships/destroy/9/"));
        assertArrayEquals(new String[]{AnalyzerDiff.OWN_REMOVE, "77"}, AnalyzerOwnActions.parse("/api/v1/friendships/remove_follower/77/"));
        assertNull(AnalyzerOwnActions.parse("/api/v1/friendships/show/123/"));
        assertNull(AnalyzerOwnActions.parse("/api/v1/friendships/create/abc/"));
        assertNull(AnalyzerOwnActions.parse("/api/v1/friendships/123/followers/"));
        assertNull(AnalyzerOwnActions.parse("/api/vx/friendships/create/1/"));
        assertNull(AnalyzerOwnActions.parse("/graphql/query"));
        assertNull(AnalyzerOwnActions.parse(null));
    }

    @Test public void selfFromToken() {
        assertEquals("4242", AnalyzerLists.selfFromToken("UserSession:4242"));
        assertEquals("4242", AnalyzerLists.selfFromToken("4242"));
        assertNull(AnalyzerLists.selfFromToken("UserSession:abc"));
        assertNull(AnalyzerLists.selfFromToken(null));
    }

    @Test public void detectsOnlyYourOwnFollowerAndFollowingLists() {
        assertArrayEquals(new String[]{"42", AnalyzerDiff.FOLLOWERS},
                AnalyzerLists.ownListOf(frag("s:42", new Data(Tab.FOLLOWERS, "42"))));
        assertArrayEquals(new String[]{"42", AnalyzerDiff.FOLLOWING},
                AnalyzerLists.ownListOf(frag("s:42", new Data(Tab.FOLLOWING, "42"))));
        assertNull("someone else's list", AnalyzerLists.ownListOf(frag("s:42", new Data(Tab.FOLLOWERS, "7"))));
        assertNull("other tab", AnalyzerLists.ownListOf(frag("s:42", new Data(Tab.MUTUAL, "42"))));
        assertNull(AnalyzerLists.ownListOf(frag(null, new Data(Tab.FOLLOWERS, "42"))));
        assertNull(AnalyzerLists.ownListOf(frag("s:42", null)));
        assertNull(AnalyzerLists.ownListOf(new Object()));
    }

    @Test public void filtersAndTexts() {
        assertNull(AnalyzerViewer.types(AnalyzerViewer.F_ALL));
        assertTrue(AnalyzerViewer.types(AnalyzerViewer.F_NEW).contains(AnalyzerDiff.GAINED));
        assertEquals(2, AnalyzerViewer.types(AnalyzerViewer.F_PROFILE).size());
        assertEquals(3, AnalyzerViewer.types(AnalyzerViewer.F_OWN).size());
        assertEquals(R.string.analyzer_ev_follower_lost, AnalyzerViewer.textRes(ev(AnalyzerDiff.FOLLOWERS, AnalyzerDiff.LOST)));
        assertEquals(R.string.analyzer_ev_following_lost, AnalyzerViewer.textRes(ev(AnalyzerDiff.FOLLOWING, AnalyzerDiff.LOST)));
        assertEquals(R.string.analyzer_ev_follower_gained, AnalyzerViewer.textRes(ev(AnalyzerDiff.FOLLOWERS, AnalyzerDiff.GAINED)));
        assertEquals(R.string.analyzer_ev_own_remove, AnalyzerViewer.textRes(ev(null, AnalyzerDiff.OWN_REMOVE)));
        assertEquals(R.string.analyzer_ev_other, AnalyzerViewer.textRes(ev(null, "x")));
        assertEquals("@bob", AnalyzerViewer.handle("bob", "1"));
        assertEquals("@1", AnalyzerViewer.handle("", "1"));
    }

    private static AnalyzerDiff.Event ev(String kind, String type) {
        return new AnalyzerDiff.Event(kind, type, "1", "u", null, null, 0);
    }
}
