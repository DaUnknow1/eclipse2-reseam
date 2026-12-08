package io.github.somilkhan.instaeclipse2.utils.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Regression coverage for the cache-key collision reported on the DexKit query cache.
 *
 * <p>The bug was that two call sites with the same source expression but different runtime
 * inputs (for example {@code declaredClass(className)} in the developer-options and
 * screenshot hooks) shared one {@code q_…} key. A warm or seeded cache then returned the first
 * call's methods to the second call.
 */
public class DexQueryCacheTest {

    private static final String BASE = "q_d8da26b171ba5671";
    private static final int MAX = 256;

    /** Simple, JSON-free codec so these tests stay plain JVM tests. */
    private static final QueryResultCache.Codec<String> CODEC = new QueryResultCache.Codec<String>() {
        @Override public String encode(List<String> values) {
            return String.join("\u0001", values);
        }

        @Override public List<String> decode(String json) {
            if (json.isEmpty()) return new ArrayList<>();
            return new ArrayList<>(Arrays.asList(json.split("\u0001", -1)));
        }
    };

    /**
     * Locks the serialised-key format across builds and JVMs. If DexKit changes its FlatBuffer
     * layout, this fails and a maintainer must review whether the cache schema needs a bump
     * (entries from the old layout would simply miss, but the format should be a conscious change).
     */
    @Test public void keyFormatIsStable() {
        assertEquals("q_d8da26b171ba5671#2f0b1330ad3b190c",
                DexQueryKey.of("q_d8da26b171ba5671", declaredClass("Lcom/example/A;")));
    }

    @Test public void keyIncludesRuntimeValuesNotJustTheCallSiteExpression() {
        FindMethod a = declaredClass("Lcom/example/A;");
        FindMethod b = declaredClass("Lcom/example/B;");
        FindMethod aAgain = declaredClass("Lcom/example/A;");

        String keyA = DexQueryKey.of(BASE, a);
        String keyB = DexQueryKey.of(BASE, b);
        String keyAAgain = DexQueryKey.of(BASE, aAgain);

        assertNotNull(keyA);
        assertTrue(keyA.startsWith(BASE + "#"));
        assertNotEquals("different declaredClass values must not share a key", keyA, keyB);
        assertEquals("the same query must be stable across launches", keyA, keyAAgain);
    }

    @Test public void unhashableQueryIsNeverCached() {
        assertNull(DexQueryKey.of(BASE, new Object()));

        FakeStore store = new FakeStore();
        AtomicInteger scans = new AtomicInteger();
        QueryResultCache.Outcome<String> first = QueryResultCache.get(
                BASE, new Object(), store, CODEC, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("A");
                }, MAX);

        assertFalse(first.hit);
        assertEquals(1, scans.get());
        assertTrue("an unfingerprintable query must not write a cache entry", store.entries.isEmpty());
    }

    @Test public void coldCacheRunsTheQueryAndStoresTheResult() {
        FakeStore store = new FakeStore();
        AtomicInteger scans = new AtomicInteger();

        QueryResultCache.Outcome<String> outcome = QueryResultCache.get(
                BASE, declaredClass("Lcom/example/A;"), store, CODEC, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("A.one", "A.two");
                }, MAX);

        assertFalse(outcome.hit);
        assertEquals(1, scans.get());
        assertEquals(Arrays.asList("A.one", "A.two"), outcome.values);
        assertEquals(1, store.entries.size());
        assertTrue(store.entries.containsKey(DexQueryKey.of(BASE, declaredClass("Lcom/example/A;"))));
    }

    @Test public void warmCacheRestoresWithoutRunningTheQueryAgain() {
        FakeStore store = new FakeStore();
        FindMethod query = declaredClass("Lcom/example/A;");
        AtomicInteger scans = new AtomicInteger();

        QueryResultCache.get(BASE, query, store, CODEC, () -> {
            scans.incrementAndGet();
            return Arrays.asList("A.one");
        }, MAX);

        store.valid = true;
        QueryResultCache.Outcome<String> warm = QueryResultCache.get(
                BASE, query, store, CODEC, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("wrong");
                }, MAX);

        assertTrue(warm.hit);
        assertEquals("warm cache must not scan", 1, scans.get());
        assertEquals(Arrays.asList("A.one"), warm.values);
    }

    @Test public void warmCacheWithDifferentDynamicInputMissesInsteadOfReturningTheWrongResult() {
        FakeStore store = new FakeStore();
        FindMethod classA = declaredClass("Lcom/example/A;");
        FindMethod classB = declaredClass("Lcom/example/B;");
        AtomicInteger scans = new AtomicInteger();

        QueryResultCache.get(BASE, classA, store, CODEC, () -> {
            scans.incrementAndGet();
            return Arrays.asList("A.one");
        }, MAX);

        store.valid = true;
        QueryResultCache.Outcome<String> b = QueryResultCache.get(BASE, classB, store, CODEC, () -> {
            scans.incrementAndGet();
            return Arrays.asList("B.one");
        }, MAX);

        assertFalse("a shared source key must not serve another class's result", b.hit);
        assertEquals(2, scans.get());
        assertEquals(Arrays.asList("B.one"), b.values);

        // Both variants are now cached independently.
        store.valid = true;
        assertEquals(Arrays.asList("A.one"), QueryResultCache.get(
                BASE, classA, store, CODEC, () -> Arrays.asList("wrong"), MAX).values);
        assertEquals(Arrays.asList("B.one"), QueryResultCache.get(
                BASE, classB, store, CODEC, () -> Arrays.asList("wrong"), MAX).values);
    }

    @Test public void seededCacheServesTheMatchingQueryOnly() {
        FakeStore store = new FakeStore();
        store.valid = true;
        FindMethod classA = declaredClass("Lcom/example/A;");
        FindMethod classB = declaredClass("Lcom/example/B;");
        // Mirrors one entry baked into assets/eclipse2_dexkit_seed.json for a fresh install.
        store.entries.put(DexQueryKey.of(BASE, classA), "seeded-A");
        AtomicInteger scans = new AtomicInteger();

        QueryResultCache.Outcome<String> a = QueryResultCache.get(
                BASE, classA, store, CODEC, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("wrong");
                }, MAX);

        assertTrue("the seeded variant must be a hit", a.hit);
        assertEquals(Arrays.asList("seeded-A"), a.values);
        assertEquals(0, scans.get());

        QueryResultCache.Outcome<String> b = QueryResultCache.get(
                BASE, classB, store, CODEC, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("B.one");
                }, MAX);

        assertFalse("the other variant must not read the seeded entry", b.hit);
        assertEquals(1, scans.get());
        assertEquals(Arrays.asList("B.one"), b.values);
    }

    @Test public void seededNegativeResultIsAHit() {
        FakeStore store = new FakeStore();
        store.valid = true;
        FindMethod query = declaredClass("Lcom/example/A;");
        store.entries.put(DexQueryKey.of(BASE, query), "");
        AtomicInteger scans = new AtomicInteger();

        QueryResultCache.Outcome<String> outcome = QueryResultCache.get(
                BASE, query, store, CODEC, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("wrong");
                }, MAX);

        assertTrue(outcome.hit);
        assertTrue(outcome.values.isEmpty());
        assertEquals(0, scans.get());
    }

    @Test public void unresolvableEntryFallsBackToTheQueryAndRepairsTheCache() {
        FakeStore store = new FakeStore();
        store.valid = true;
        FindMethod query = declaredClass("Lcom/example/A;");
        String key = DexQueryKey.of(BASE, query);
        store.entries.put(key, "stale");
        AtomicInteger scans = new AtomicInteger();
        QueryResultCache.Codec<String> strict = new QueryResultCache.Codec<String>() {
            @Override public String encode(List<String> values) { return String.join("\u0001", values); }

            @Override public List<String> decode(String json) {
                return "stale".equals(json) ? null : Arrays.asList(json.split("\u0001", -1));
            }
        };

        QueryResultCache.Outcome<String> outcome = QueryResultCache.get(
                BASE, query, store, strict, () -> {
                    scans.incrementAndGet();
                    return Arrays.asList("fresh");
                }, MAX);

        assertFalse(outcome.hit);
        assertEquals(1, scans.get());
        assertEquals("fresh", store.entries.get(key));
    }

    @Test public void oversizedResultIsNotCached() {
        FakeStore store = new FakeStore();
        List<String> big = new ArrayList<>();
        for (int i = 0; i < MAX + 1; i++) big.add("m" + i);

        QueryResultCache.get(BASE, declaredClass("Lcom/example/A;"), store, CODEC,
                () -> big, MAX);
        assertTrue(store.entries.isEmpty());
    }

    private static FindMethod declaredClass(String name) {
        return FindMethod.create()
                .matcher(MethodMatcher.create().declaredClass(name));
    }

    private static final class FakeStore implements QueryResultCache.Store {
        final Map<String, String> entries = new HashMap<>();
        boolean valid;

        @Override public boolean isValid() { return valid; }

        @Override public String load(String key) { return entries.get(key); }

        @Override public void save(String key, String value) { entries.put(key, value); }
    }
}
