package io.github.somilkhan.instaeclipse2.utils.core;

import java.util.List;
import java.util.function.Supplier;

/**
 * Generic cold/warm cache for DexKit query results.
 *
 * <p>Split out from {@link DexQuery} so the cold, warm and seeded paths can be regression-tested
 * on the JVM without an Android {@code SharedPreferences} or a real {@link org.luckypray.dexkit.DexKitBridge}.
 * The cache key always includes {@link DexQueryKey}'s runtime fingerprint, never the caller's
 * source-derived key alone.
 */
final class QueryResultCache {

    interface Store {
        boolean isValid();

        /** @return the stored value, or {@code null} when this key has no entry. */
        String load(String key);

        void save(String key, String value);
    }

    interface Codec<T> {
        String encode(List<T> values) throws Exception;

        /** @return the restored list, or {@code null} when an entry can no longer be resolved. */
        List<T> decode(String json) throws Exception;
    }

    static final class Outcome<T> {
        final List<T> values;
        final boolean hit;
        /** Full key (base + runtime fingerprint), for diagnostics. */
        final String key;

        Outcome(List<T> values, boolean hit, String key) {
            this.values = values;
            this.hit = hit;
            this.key = key;
        }
    }

    private QueryResultCache() {}

    /**
     * Returns the cached result when a valid, complete entry exists; otherwise runs {@code scan}
     * and stores its result. An empty list is a cacheable negative result.
     */
    static <T> Outcome<T> get(
            String baseKey,
            Object query,
            Store store,
            Codec<T> codec,
            Supplier<List<T>> scan,
            int maxCached) {
        String key = DexQueryKey.of(baseKey, query);
        if (key != null && store.isValid()) {
            String json = store.load(key);
            if (json != null) {
                try {
                    List<T> restored = codec.decode(json);
                    if (restored != null) return new Outcome<>(restored, true, key);
                } catch (Throwable ignored) {
                    // Corrupt or stale entry: re-run the query instead of failing the hook.
                }
            }
        }

        List<T> result = scan.get();
        if (key != null && result != null && result.size() <= maxCached) {
            try {
                String json = codec.encode(result);
                if (json != null) store.save(key, json);
            } catch (Throwable ignored) {
                // A cache write must never break a hook; the next launch simply scans again.
            }
        }
        return new Outcome<>(result, false, key != null ? key : baseKey);
    }
}
