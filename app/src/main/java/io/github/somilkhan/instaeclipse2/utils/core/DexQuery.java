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
 * <p>If any descriptor no longer resolves, the wrapper falls back to the real query, so a stale
 * cache cannot break a hook.
 */
public final class DexQuery {

    /** Results larger than this are not cached: they are rare and would bloat the seed. */
    private static final int MAX_CACHED = 256;
    /** Diagnostics for the sweep summary. */
    public static volatile int hits, misses;
    private static volatile Boolean probe;

    private DexQuery() {}

    public static MethodDataList findMethod(DexKitBridge bridge, String key, FindMethod query) {
        if (DexKitCache.isCacheValid()) {
            String json = DexKitCache.loadString(key);
            if (json != null) {
                MethodDataList restored = restore(bridge, json);
                if (restored != null) {
                    hits++;
                    ModuleLog.probe("(DexQuery) " + key + " restored " + restored.size());
                    return restored;
                }
            }
        }
        misses++;
        MethodDataList result = bridge.findMethod(query);
        save(key, result);
        return result;
    }

    private static MethodDataList restore(DexKitBridge bridge, String json) {
        try {
            JSONArray array = new JSONArray(json);
            List<MethodData> out = new ArrayList<>(array.length());
            for (int i = 0; i < array.length(); i++) {
                MethodData data = bridge.getMethodData(array.getString(i));
                if (probe == null) {
                    probe = data != null;
                    ModuleLog.line("(DexQuery) restore probe -> " + (data != null)
                            + " (" + array.getString(i) + ")");
                }
                if (data == null) return null;
                out.add(data);
            }
            return new MethodDataList(out);
        } catch (Throwable t) {
            ModuleLog.probe("(DexQuery) restore failed: " + t);
            return null;
        }
    }

    private static void save(String key, MethodDataList result) {
        try {
            if (result == null || result.size() > MAX_CACHED) return;
            JSONArray array = new JSONArray();
            for (MethodData data : result) array.put(data.getDescriptor());
            DexKitCache.saveString(key, array.toString());
        } catch (Throwable t) {
            ModuleLog.probe("(DexQuery) save failed " + key + ": " + t);
        }
    }
}
