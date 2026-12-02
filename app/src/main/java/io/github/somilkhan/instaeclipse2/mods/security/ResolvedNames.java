package io.github.somilkhan.instaeclipse2.mods.security;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Developer export of the obfuscated Instagram names Eclipse resolved with DexKit (pure,
 * unit-tested in ResolvedNamesTest). Reads the raw DexKitCache preferences:
 * {@code m_<key>} / {@code m_<key>_<i>} = class NUL method NUL descriptor, {@code s_<key>} = a
 * string (usually a class name), {@code _v} = Instagram versionCode | module build.
 */
public final class ResolvedNames {
    private ResolvedNames() {}

    public static final class Row {
        public final String key, kind, owner, member, descriptor;
        Row(String key, String kind, String owner, String member, String descriptor) {
            this.key = key; this.kind = kind; this.owner = owner; this.member = member; this.descriptor = descriptor;
        }
        /** "a.b.C#m(I)V" for methods, the value for strings. */
        public String name() { return member == null ? owner : owner + "#" + member + descriptor; }
    }

    /** Rows sorted by lookup key; malformed entries are skipped. */
    public static List<Row> parse(Map<String, ?> prefs) {
        Map<String, Row> rows = new TreeMap<>();
        if (prefs == null) return new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (k == null || !(v instanceof String)) continue;
            String s = (String) v;
            if (k.startsWith("m_")) {
                String[] p = s.split("\u0000", -1);
                if (p.length != 3 || p[0].isEmpty() || p[1].isEmpty()) continue;
                rows.put(k.substring(2), new Row(k.substring(2), "method", p[0], p[1], p[2]));
            } else if (k.startsWith("s_") && !s.isEmpty()) {
                rows.put(k.substring(2), new Row(k.substring(2), "string", s, null, null));
            }
        }
        return new ArrayList<>(rows.values());
    }

    /** Full report: version, counts and every lookup with its resolved name and live check. */
    public static String fullJson(String version, List<Row> rows, Predicate<Row> live) {
        JsonObject root = new JsonObject();
        root.addProperty("format", "eclipse2-resolved-names/1");
        root.addProperty("build", version == null ? "" : version);
        root.addProperty("count", rows.size());
        JsonArray arr = new JsonArray();
        int alive = 0;
        for (Row r : rows) {
            JsonObject o = new JsonObject();
            o.addProperty("key", r.key);
            o.addProperty("kind", r.kind);
            o.addProperty("class", r.owner);
            if (r.member != null) { o.addProperty("method", r.member); o.addProperty("descriptor", r.descriptor); }
            boolean ok = live != null && live.test(r);
            if (ok) alive++;
            o.addProperty("resolves", ok);
            arr.add(o);
        }
        root.addProperty("resolving", alive);
        root.add("lookups", arr);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root);
    }

    /** Name list: distinct obfuscated class and method names, sorted. */
    public static String nameListJson(String version, List<Row> rows) {
        TreeSet<String> names = new TreeSet<>();
        for (Row r : rows) {
            if (r.member != null) { names.add(r.owner); names.add(r.name()); }
            else if (looksLikeClass(r.owner)) names.add(r.owner);
        }
        JsonObject root = new JsonObject();
        root.addProperty("format", "eclipse2-name-list/1");
        root.addProperty("build", version == null ? "" : version);
        JsonArray arr = new JsonArray();
        for (String n : names) arr.add(n);
        root.add("names", arr);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root);
    }

    static boolean looksLikeClass(String s) {
        return s != null && s.matches("[A-Za-z_$][\\w$]*(\\.[A-Za-z_$][\\w$]*)+");
    }
}
