package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.*;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The cached-lookup helpers exist so a launch whose lookups are cached never calls DexKit (and so
 * never opens the bridge, see {@link Dex}). What matters here is exactly that: on a hit the lookup
 * body must not run.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DexKitCacheLookupTest {

    /** Stand-in for an Instagram method: any method this test's class loader can resolve. */
    public static String target(int i) { return String.valueOf(i); }
    public static void other() { }

    private static Method target() throws Exception {
        return DexKitCacheLookupTest.class.getDeclaredMethod("target", int.class);
    }

    private ClassLoader cl;

    @Before public void init() {
        Context c = RuntimeEnvironment.getApplication();
        cl = DexKitCacheLookupTest.class.getClassLoader();
        DexKitCache.init(c, "first-version");   // invalid: nothing stored yet
        DexKitCache.init(c, "first-version");   // same version: valid cache
        assertTrue(DexKitCache.isCacheValid());
    }

    @Test public void methodRunsTheLookupOnceAndThenReadsTheCache() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        Method first = DexKitCache.method("k_one", cl, () -> { calls.incrementAndGet(); return target(); });
        assertEquals(target(), first);
        assertEquals(1, calls.get());

        Method second = DexKitCache.method("k_one", cl, () -> { calls.incrementAndGet(); return target(); });
        assertEquals(target(), second);
        assertEquals("cached hit must not call DexKit", 1, calls.get());
    }

    @Test public void methodsCachesEveryHitAndKeepsOrder() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        DexKitCache.Lookup<List<Method>> find = () -> {
            calls.incrementAndGet();
            return List.of(target(), DexKitCacheLookupTest.class.getDeclaredMethod("other"));
        };
        assertEquals(2, DexKitCache.methods("k_many", cl, find).size());
        List<Method> cached = DexKitCache.methods("k_many", cl, find);
        assertEquals(1, calls.get());
        assertEquals("target", cached.get(0).getName());
        assertEquals("other", cached.get(1).getName());
    }

    @Test public void typeCachesByNameAndFallsBackWhenTheNameIsStale() {
        AtomicInteger calls = new AtomicInteger();
        DexKitCache.Lookup<Class<?>> find = () -> { calls.incrementAndGet(); return String.class; };
        assertEquals(String.class, DexKitCache.type("k_type", cl, find));
        assertEquals(String.class, DexKitCache.type("k_type", cl, find));
        assertEquals(1, calls.get());

        // A name Instagram no longer has: the stale entry must not win over a fresh lookup.
        DexKitCache.saveString("k_stale", "com.instagram.gone.Class");
        assertEquals(String.class, DexKitCache.type("k_stale", cl, find));
        assertEquals(2, calls.get());
    }

    @Test public void nothingFoundIsNotCachedAsAResult() {
        AtomicInteger calls = new AtomicInteger();
        DexKitCache.Lookup<Method> find = () -> { calls.incrementAndGet(); return null; };
        assertNull(DexKitCache.method("k_missing", cl, find));
        assertNull(DexKitCache.method("k_missing", cl, find));
        assertEquals("a failed lookup must be retried, not remembered", 2, calls.get());
    }

    @Test public void aThrowingLookupReachesTheCaller() {
        try {
            DexKitCache.method("k_throws", cl, () -> {
                throw new NoSuchMethodException("boom");
            });
            fail("expected the lookup's own exception");
        } catch (Throwable t) {
            assertTrue(t.toString(), t instanceof NoSuchMethodException);
        }
    }
}
