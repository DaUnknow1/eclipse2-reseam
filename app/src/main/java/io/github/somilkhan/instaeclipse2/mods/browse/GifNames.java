package io.github.somilkhan.instaeclipse2.mods.browse;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.utils.core.IgModels;

/**
 * Comment GIF names. The comment long-press popup (mods/misc/CommentCopyHook) passes the resolved
 * comment model here; the GIF is the reachable Giphy schema object (the same walk
 * mods/media/CommentMedia uses for the GIF's URL), and its name is its title, or failing that its
 * slug ("happy-dance-l0HlBO7eyXzSZkJri" -> "happy dance").
 */
public final class GifNames {
    private GifNames() {}

    /** Name of the GIF attached to {@code comment}, or null (also null when the switch is off). */
    public static String find(Object comment) {
        if (comment == null || !Keys.on(Keys.COMMENT_GIF)) return null;
        try {
            Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            ArrayDeque<Object[]> q = new ArrayDeque<>();
            q.add(new Object[]{comment, 0});
            while (!q.isEmpty() && seen.size() < 300) {
                Object[] e = q.poll();
                Object o = e[0];
                int depth = (int) e[1];
                if (o == null || !seen.add(o)) continue;
                Class<?> c = o.getClass();
                String cn = c.getName();
                if (cn.toLowerCase(Locale.ROOT).contains("giphy")) {
                    String n = clean(stringOf(o, "title", "getTitle"), stringOf(o, "slug", "getSlug"));
                    if (n != null) return n;
                }
                if (depth >= 5 || !(cn.startsWith("X.") || cn.startsWith("com.instagram."))) continue;
                for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                    for (Field f : k.getDeclaredFields()) {
                        if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive() || f.getType() == String.class) continue;
                        try { f.setAccessible(true); q.add(new Object[]{f.get(o), depth + 1}); } catch (Throwable ignored) { }
                    }
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static String stringOf(Object o, String field, String getter) {
        try {
            Method m = o.getClass().getMethod(getter);
            if (m.getReturnType() == String.class && m.getParameterCount() == 0) {
                Object v = m.invoke(o);
                if (v instanceof String s && !s.isEmpty()) return s;
            }
        } catch (Throwable ignored) { }
        return IgModels.readString(o, field);
    }

    /** Readable GIF name from Giphy's title or slug. Pure, unit-tested. */
    public static String clean(String title, String slug) {
        if (title != null) {
            String t = title.trim();
            int by = t.toLowerCase(Locale.ROOT).lastIndexOf(" by ");
            if (by > 0) t = t.substring(0, by).trim();
            if (t.toLowerCase(Locale.ROOT).endsWith(" gif")) t = t.substring(0, t.length() - 4).trim();
            if (t.equalsIgnoreCase("gif")) t = "";
            if (!t.isEmpty()) return t;
        }
        if (slug != null) {
            String s = slug.trim();
            int dash = s.lastIndexOf('-');
            if (dash > 0 && s.length() - dash - 1 >= 8 && !s.substring(dash + 1).contains(" ")) s = s.substring(0, dash);
            s = s.replace('-', ' ').trim();
            if (s.toLowerCase(Locale.ROOT).endsWith(" gif")) s = s.substring(0, s.length() - 4).trim();
            if (!s.isEmpty()) return s;
        }
        return null;
    }
}
