package io.github.somilkhan.instaeclipse2.mods.security;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Map;

/**
 * Restore modes for Instagram experiment / developer overrides ({@code mobileconfig/mc_overrides.json}),
 * pure and unit-tested (ExperimentMergeTest):
 *
 * <ul>
 *   <li>{@link Mode#REPLACE} (full restore, the old behaviour): the imported file replaces the current one.</li>
 *   <li>{@link Mode#MERGE}: "merge without overwrite": keys only in the import are added; every
 *       override already set on this device keeps its current value.</li>
 *   <li>{@link Mode#MERGE_OVERWRITE}: "merge with overwrite": the import wins on conflicts; keys
 *       only on this device are kept.</li>
 * </ul>
 * Objects merge recursively (the file nests config -> param -> value); arrays and values are leaves.
 */
public final class ExperimentMerge {
    private ExperimentMerge() {}

    public enum Mode { REPLACE, MERGE, MERGE_OVERWRITE }

    /** Mode for a catalog CHOICE index (0 full restore, 1 merge, 2 merge with overwrite). */
    public static Mode fromIndex(int i) {
        return i == 1 ? Mode.MERGE : i == 2 ? Mode.MERGE_OVERWRITE : Mode.REPLACE;
    }

    /**
     * @param current  the overrides on the device ("" / null / unreadable = none)
     * @param incoming the imported overrides (must be a JSON object)
     * @return the JSON to write
     * @throws IllegalArgumentException when {@code incoming} is not a JSON object
     */
    public static String merge(String current, String incoming, Mode mode) {
        JsonObject in = object(incoming);
        if (in == null) throw new IllegalArgumentException("Import is not a JSON object");
        if (mode == null || mode == Mode.REPLACE) return incoming;
        JsonObject cur = object(current);
        if (cur == null) return incoming;
        JsonObject out = cur.deepCopy();
        mergeInto(out, in, mode == Mode.MERGE_OVERWRITE);
        return GSON.toJson(out);
    }

    /** Counts of what a merge would do: {added, replaced, kept}. */
    public static int[] stats(String current, String incoming, Mode mode) {
        int[] s = new int[3];
        JsonObject in = object(incoming), cur = object(current);
        if (in == null) return s;
        count(cur == null ? new JsonObject() : cur, in, mode == Mode.MERGE_OVERWRITE || mode == Mode.REPLACE, s);
        return s;
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private static void mergeInto(JsonObject dst, JsonObject src, boolean overwrite) {
        for (Map.Entry<String, JsonElement> e : src.entrySet()) {
            JsonElement have = dst.get(e.getKey());
            JsonElement want = e.getValue();
            if (have == null) dst.add(e.getKey(), want.deepCopy());
            else if (have.isJsonObject() && want.isJsonObject()) mergeInto(have.getAsJsonObject(), want.getAsJsonObject(), overwrite);
            else if (overwrite) dst.add(e.getKey(), want.deepCopy());
        }
    }

    private static void count(JsonObject dst, JsonObject src, boolean overwrite, int[] s) {
        for (Map.Entry<String, JsonElement> e : src.entrySet()) {
            JsonElement have = dst.get(e.getKey());
            JsonElement want = e.getValue();
            if (have == null) s[0]++;
            else if (have.isJsonObject() && want.isJsonObject()) count(have.getAsJsonObject(), want.getAsJsonObject(), overwrite, s);
            else if (have.equals(want)) s[2]++;
            else if (overwrite) s[1]++;
            else s[2]++;
        }
    }

    private static JsonObject object(String json) {
        if (json == null || json.trim().isEmpty()) return null;
        try {
            JsonElement e = JsonParser.parseString(json);
            return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (RuntimeException malformed) {
            return null;
        }
    }
}
