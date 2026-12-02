package io.github.somilkhan.instaeclipse2.mods.piko;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Collects the strings an Instagram model object carries (fields up to depth 2), '|'-separated. */
final class StringCollector {
    private StringCollector() {}

    static void collect(Object o, StringBuilder out) {
        collect(o, out, 0, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static void collect(Object o, StringBuilder out, int depth, Set<Object> seen) {
        if (o == null || depth > 2 || out.length() > 6000 || !seen.add(o)) return;
        if (o instanceof CharSequence cs) { out.append(cs).append('|'); return; }
        if (o instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet()) { collect(e.getKey(), out, depth + 1, seen); collect(e.getValue(), out, depth + 1, seen); }
            return;
        }
        if (o instanceof Iterable<?> it) { int i = 0; for (Object x : it) { if (i++ > 20) break; collect(x, out, depth + 1, seen); } return; }
        String cn = o.getClass().getName();
        if (!cn.startsWith("X.") && !cn.startsWith("com.instagram.")) return;
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                try { f.setAccessible(true); collect(f.get(o), out, depth + 1, seen); } catch (Throwable ignored) { }
            }
        }
    }
}
