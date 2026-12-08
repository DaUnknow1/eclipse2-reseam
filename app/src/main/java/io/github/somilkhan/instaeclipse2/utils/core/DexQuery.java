package io.github.somilkhan.instaeclipse2.utils.core;

import org.json.JSONArray;
import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.result.MethodData;
import org.luckypray.dexkit.result.MethodDataList;

import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Transparent cache for {@link DexKitBridge#findMethod(FindMethod)}.
 *
 * <p>Hooks keep calling {@code bridge.findMethod(...)} as before — the maintainer tool rewrites
 * those calls to {@code DexQuery.findMethod(bridge, key, ...)}. The first launch stores the
 * result's method descriptors (an empty list is a cached miss); later launches rebuild a
 * {@link MethodDataList} with {@link DexKitBridge#getMethodData(String)} instead of scanning the
 * dex. Filters that inspect {@code MethodData} still receive real objects.
 *
 * <p>The caller's key is only a namespace derived from the query's source text. The real cache
 * key adds {@link DexQueryKey}'s runtime fingerprint, because several hooks use the same query
 * expression with different values (for example {@code declaredClass(className)}). Without the
 * fingerprint those calls shared one entry and a warm/seeded cache could return methods for the
 * wrong class.
 *
 * <p>If any descriptor no longer resolves, the wrapper falls back to the real query, so a stale
 * cache cannot break a hook. If the query cannot be fingerprinted, it is not cached at all.
 */
public final class DexQuery {

    /** Results larger than this are not cached: they are rare and would bloat the seed. */
    private static final int MAX_CACHED = 256;
    /** Diagnostics for the sweep summary. */
    public static volatile int hits, misses;
    private static volatile Boolean probe;

    private static final QueryResultCache.Store CACHE = new QueryResultCache.Store() {
        @Override public boolean isValid() { return DexKitCache.isCacheValid(); }

        @Override public String load(String key) { return DexKitCache.loadString(key); }

        @Override public void save(String key, String value) { DexKitCache.saveString(key, value); }
    };

    private DexQuery() {}

    public static MethodDataList findMethod(DexKitBridge bridge, String key, FindMethod query) {
        MethodCodec codec = new MethodCodec(bridge);
        QueryResultCache.Outcome<MethodData> outcome =
                QueryResultCache.get(key, query, CACHE, codec, () -> bridge.findMethod(query), MAX_CACHED);
        if (outcome.hit) {
            hits++;
            ModuleLog.probe("(DexQuery) " + outcome.key + " restored " + outcome.values.size());
        } else {
            misses++;
        }
        return outcome.values instanceof MethodDataList
                ? (MethodDataList) outcome.values
                : new MethodDataList(outcome.values);
    }

    /** Converts between a query result and the descriptor JSON stored in {@link DexKitCache}. */
    private static final class MethodCodec implements QueryResultCache.Codec<MethodData> {
        private final DexKitBridge bridge;

        MethodCodec(DexKitBridge bridge) {
            this.bridge = bridge;
        }

        @Override public String encode(List<MethodData> values) {
            JSONArray array = new JSONArray();
            for (MethodData data : values) array.put(data.getDescriptor());
            return array.toString();
        }

        @Override public List<MethodData> decode(String json) throws Exception {
            JSONArray array = new JSONArray(json);
            List<MethodData> out = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                String descriptor = array.getString(i);
                MethodData data = bridge.getMethodData(descriptor);
                if (probe == null) {
                    probe = data != null;
                    ModuleLog.line("(DexQuery) restore probe -> " + (data != null)
                            + " (" + descriptor + ")");
                }
                if (data == null) return null;
                out.add(data);
            }
            return out;
        }
    }
}
