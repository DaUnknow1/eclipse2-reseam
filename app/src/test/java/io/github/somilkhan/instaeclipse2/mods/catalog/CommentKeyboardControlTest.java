package io.github.somilkhan.instaeclipse2.mods.catalog;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Rect;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = android.app.Application.class)
public class CommentKeyboardControlTest {
    private final Rect field = new Rect(0, 1000, 1080, 1100);

    @Test public void tapOnFieldJustNowIsTheUser() {
        assertTrue(CommentKeyboardControl.userTapped(5000, 4800, 500, 1050, field));
    }

    @Test public void tapElsewhereOrTooOldIsInstagram() {
        assertFalse(CommentKeyboardControl.userTapped(5000, 4800, 500, 300, field)); // comment icon
        assertFalse(CommentKeyboardControl.userTapped(9000, 4800, 500, 1050, field)); // stale tap
        assertFalse(CommentKeyboardControl.userTapped(5000, 0, 500, 1050, field)); // no tap yet
    }
}
