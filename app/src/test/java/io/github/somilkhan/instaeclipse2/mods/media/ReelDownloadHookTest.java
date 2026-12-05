package io.github.somilkhan.instaeclipse2.mods.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertSame;

import com.instagram.feed.media.Media;

import android.content.Context;
import android.view.View;

import org.junit.Test;

import java.lang.reflect.Method;

public class ReelDownloadHookTest {

    /** 457 clips item (X.075A): Media sits in an obfuscated field. */
    static class ClipsItem { Object other = "x"; Media media; }
    static class SubItem extends ClipsItem { }

    @Test public void mediaItselfIsReturned() {
        Media m = new Media();
        assertSame(m, ReelDownloadHook.findMedia(m));
    }

    @Test public void mediaFieldOfModelIsFound() {
        ClipsItem item = new ClipsItem();
        item.media = new Media();
        assertSame(item.media, ReelDownloadHook.findMedia(item));
    }

    @Test public void inheritedMediaFieldIsFound() {
        SubItem item = new SubItem();
        item.media = new Media();
        assertSame(item.media, ReelDownloadHook.findMedia(item));
    }

    @Test public void nullOrNoMedia() {
        assertNull(ReelDownloadHook.findMedia(null));
        assertNull(ReelDownloadHook.findMedia(new ClipsItem()));
        assertNull(ReelDownloadHook.findMedia("not a model"));
    }

    /** 457 row holder (X.0Zwh): several same-shaped adders plus unrelated ones. */
    static class Holder {
        public final void A04(Context c, View.OnClickListener l, String t, int i) { }
        public final void A02(Context c, View.OnClickListener l, String t, int i) { }
        public final void A03(Context c, View.OnClickListener l, String t, int i) { }
        public final void A05(Context c, View.OnClickListener l, String t, String u, int i, boolean a, boolean b) { }
        public final void A09(boolean z) { }
        public static void A0A(Context c, View.OnClickListener l, String t, int i) { }
    }

    @Test public void contextRowAdderIsPickedDeterministically() {
        Method m = ReelDownloadHook.findContextRowAdder(Holder.class);
        assertEquals("A02", m.getName());
        assertTrue(ReelDownloadHook.isContextRowAdder(m));
    }

    @Test public void oldShapeAdderIsNotContextStyle() throws Exception {
        Method old = Old.class.getDeclaredMethod("add", String.class, int.class, View.OnClickListener.class);
        assertFalse(ReelDownloadHook.isContextRowAdder(old));
        assertNull(ReelDownloadHook.findContextRowAdder(Old.class));
    }

    static class Old { void add(String t, int i, View.OnClickListener l) { } }
}
