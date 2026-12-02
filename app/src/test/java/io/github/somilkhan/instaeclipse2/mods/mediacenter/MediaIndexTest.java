package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import static org.junit.Assert.*;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MediaIndexTest {
    private MediaIndex index;

    @Before public void open() {
        Context ctx = ApplicationProvider.getApplicationContext();
        ctx.deleteDatabase("mc_test.db");
        index = new MediaIndex(ctx, "mc_test.db");
    }

    @After public void close() { index.close(); }

    private static long pkAt(long ms) { return ((ms - MediaNames.IG_EPOCH_MS) << 23) | 77; }

    private MediaIndex.Item item(String loc, String name, long savedAt) {
        MediaIndex.Item i = new MediaIndex.Item();
        i.location = loc;
        i.filename = name;
        i.savedAt = savedAt;
        return i;
    }

    @Test public void recordParsesNameAndUpsertsByLocation() {
        long taken = 1700000000000L;
        long id = index.record(item("mediastore:1", "bob_post_" + pkAt(taken) + ".jpg", 10));
        assertTrue(id > 0);
        MediaIndex.Item got = index.item(id);
        assertEquals("bob", got.owner);
        assertEquals("post", got.sourceType);
        assertEquals(MediaNames.KIND_PHOTO, got.kind);
        assertEquals("image/jpeg", got.mime);
        assertEquals(taken, got.takenAt);
        assertEquals(taken, got.date());
        assertNotNull(got.token);
        String token = got.token;

        long again = index.record(item("mediastore:1", "bob_post_" + pkAt(taken) + ".jpg", 20));
        assertEquals(id, again);
        assertEquals(1, index.count());
        assertEquals(token, index.item(id).token);
        assertEquals(20, index.item(id).savedAt);
    }

    @Test public void filtersByKindOwnerOriginAndSince() {
        long a = index.record(item("l:a", "amy_post_123456789.jpg", 1));
        long b = index.record(item("l:b", "amy_reel_123456790.mp4", 3));
        MediaIndex.Item c = item("companion:9", "zed_story_123456791.jpg", 2);
        c.origin = MediaIndex.ORIGIN_COMPANION;
        long cid = index.record(c);

        assertEquals(Arrays.asList(b, cid, a), ids(index.items(new MediaIndex.Filter())));
        MediaIndex.Filter f = new MediaIndex.Filter();
        f.kind = MediaNames.KIND_VIDEO;
        assertEquals(Arrays.asList(b), ids(index.items(f)));
        f = new MediaIndex.Filter();
        f.owner = "amy";
        assertEquals(Arrays.asList(b, a), ids(index.items(f)));
        f = new MediaIndex.Filter();
        f.origin = MediaIndex.ORIGIN_COMPANION;
        assertEquals(Arrays.asList(cid), ids(index.items(f)));
        f = new MediaIndex.Filter();
        f.sinceId = a;
        assertEquals(2, index.items(f).size());
        assertEquals(2, index.locations(MediaIndex.ORIGIN_HOST).size());
    }

    @Test public void collectionsLifecycle() {
        long i1 = index.record(item("l:1", "a_post_123456789.jpg", 1));
        long i2 = index.record(item("l:2", "a_post_123456788.jpg", 2));
        long trips = index.createCollection("  Trips\n");
        assertTrue(trips > 0);
        assertEquals(trips, index.createCollection("TRIPS"));
        assertEquals(0, index.createCollection("   "));
        long food = index.createCollection("Food");
        assertFalse(index.renameCollection(food, "trips"));
        assertTrue(index.renameCollection(food, "Recipes"));

        assertTrue(index.addToCollection(trips, i1));
        index.addToCollection(trips, i1);
        index.addToCollection(trips, i2);
        MediaIndex.Filter f = new MediaIndex.Filter();
        f.collectionId = trips;
        assertEquals(2, index.items(f).size());
        List<MediaIndex.Collection> cs = index.collections();
        assertEquals("Recipes", cs.get(0).name);
        assertEquals(0, cs.get(0).count);
        assertEquals(2, cs.get(1).count);

        assertEquals(1, index.move(Arrays.asList(i1), trips, food));
        assertEquals(Arrays.asList(food), index.collectionsOf(i1));

        index.setDefaultCollection(food);
        assertEquals(food, index.defaultCollection());
        assertTrue(index.deleteCollection(food));
        assertEquals(0, index.defaultCollection());
        assertTrue(index.collectionsOf(i1).isEmpty());
        assertNotNull(index.item(i1));

        assertTrue(index.delete(i2));
        assertEquals(0, index.collections().get(0).count);
    }

    @Test public void tokensAreRandomAndUrlSafe() {
        String t1 = MediaIndex.newToken(), t2 = MediaIndex.newToken();
        assertNotEquals(t1, t2);
        assertTrue(t1.length() >= 16);
        assertTrue(t1.matches("[A-Za-z0-9_-]+"));
    }

    @Test public void groupsByAccountAndFilters() {
        index.record(item("l:1", "amy_post_123456789.jpg", 1));
        index.record(item("l:2", "bob_reel_123456790.mp4", 5));
        index.record(item("l:3", "IMG_1.jpg", 9));
        index.record(item("l:4", "Amy_post_123456791.jpg", 3));
        List<MediaIndex.Item> all = index.items(new MediaIndex.Filter());
        List<MediaGroups.Account> g = MediaGroups.byAccount(all);
        assertEquals(3, g.size());
        assertEquals("bob", g.get(0).owner);
        assertEquals(2, g.get(1).items.size());
        assertEquals("", g.get(2).owner);
        assertEquals(1, MediaGroups.filter(all, MediaNames.KIND_VIDEO, null).size());
        assertEquals(2, MediaGroups.filter(all, null, "AMY").size());
        assertArrayEquals(new int[]{3, 1, 0}, MediaGroups.counts(all));
    }

    @Test public void autoTargetModes() {
        assertEquals(0, MediaCollections.autoTarget(MediaCollections.MODE_ASK, 4, 5));
        assertEquals(4, MediaCollections.autoTarget(MediaCollections.MODE_DEFAULT, 4, 5));
        assertEquals(0, MediaCollections.autoTarget(MediaCollections.MODE_DEFAULT, 0, 5));
        assertEquals(5, MediaCollections.autoTarget(MediaCollections.MODE_LAST, 4, 5));
        assertEquals(0, MediaCollections.autoTarget(MediaCollections.MODE_LAST, 4, 0));
    }

    @Test public void downloadButtonsReuseSelectedMediaDownloads() throws Exception {
        assertEquals("captureAndShowPost", MediaButtons.downloadEntry().getName());
    }

    private static List<Long> ids(List<MediaIndex.Item> items) {
        Long[] out = new Long[items.size()];
        for (int i = 0; i < out.length; i++) out[i] = items.get(i).id;
        return Arrays.asList(out);
    }
}
