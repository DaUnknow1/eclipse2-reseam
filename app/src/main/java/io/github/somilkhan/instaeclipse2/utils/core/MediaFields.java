package io.github.somilkhan.instaeclipse2.utils.core;

import androidx.annotation.Nullable;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Reads common fields of Instagram's {@code com.instagram.feed.media.Media} model.
 *
 * <p>457.0.0.55.73: Media has one generic accessor {@code Object x(int)} switching on the JSON key's
 * hash (see {@link IgModels}) for most keys ({@code user}, {@code caption}, {@code is_paid_partnership},
 * {@code has_gen_ai_sticker}, {@code ai_label_info}, {@code code}, {@code product_type}, ...). A few keys
 * are only reachable through a typed getter: a no-arg Media method that uses the key as a string
 * literal (e.g. {@code gen_ai_detection_method} = {@code Media.A1i()}). {@link #typed} finds those once
 * with DexKit and caches them.
 */
public final class MediaFields {
    private MediaFields() {}

    private static final Map<String, Method> TYPED = new ConcurrentHashMap<>();
    private static final String TAG = "(IE|MediaFields) ";

    /** Resolves the typed getters for {@code keys} (no-arg Media method using the key literal). */
    public static void resolveTyped(DexKitBridge bridge, ClassLoader cl, String... keys) {
        for (String key : keys) {
            if (TYPED.containsKey(key)) continue;
            try {
                List<MethodData> found = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .declaredClass(IgModels.MEDIA).paramCount(0).usingEqStrings(java.util.List.of(key))));
                for (MethodData md : found) {
                    if ("void".equals(md.getReturnTypeName())) continue;
                    Method m = md.getMethodInstance(cl);
                    m.setAccessible(true);
                    TYPED.put(key, m);
                    ModuleLog.line(TAG + "✅ " + key + " -> Media." + m.getName());
                    break;
                }
                if (!TYPED.containsKey(key)) ModuleLog.line(TAG + "⚠️ no typed getter for " + key);
            } catch (Throwable t) {
                ModuleLog.line(TAG + "⚠️ " + key + ": " + t);
            }
        }
    }

    /** Value of {@code key}: generic accessor first, then the typed getter. */
    @Nullable
    public static Object get(@Nullable Object media, String key) {
        if (media == null) return null;
        Object v = IgModels.read(media, key);
        if (v != null) return v;
        Method m = TYPED.get(key);
        if (m == null || !m.getDeclaringClass().isInstance(media)) return null;
        try { return m.invoke(media); } catch (Throwable t) { return null; }
    }

    @Nullable
    public static Object author(@Nullable Object media) {
        return get(media, "user");
    }

    /** Username of a User model: its {@code username} field, then {@code getUsername()}. */
    @Nullable
    public static String username(@Nullable Object user) {
        if (user == null) return null;
        String u = IgModels.readString(user, "username");
        if (u != null) return u;
        try {
            Object r = user.getClass().getMethod("getUsername").invoke(user);
            return r instanceof String ? (String) r : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** User id ({@code pk} / {@code id}) of a User model. */
    @Nullable
    public static String userId(@Nullable Object user) {
        if (user == null) return null;
        for (String k : new String[]{"pk", "id", "strong_id__"}) {
            Object v = IgModels.read(user, k);
            if (v != null) return String.valueOf(v);
        }
        try {
            Object r = user.getClass().getMethod("getId").invoke(user);
            return r == null ? null : String.valueOf(r);
        } catch (Throwable t) {
            return null;
        }
    }

    @Nullable
    public static String authorName(@Nullable Object media) {
        return username(author(media));
    }

    /** Caption text: the caption model's {@code text}, else its longest plausible String. */
    @Nullable
    public static String caption(@Nullable Object media) {
        Object c = get(media, "caption");
        if (c == null) return null;
        if (c instanceof String) return (String) c;
        String t = IgModels.readString(c, "text");
        return t != null ? t : longestString(c);
    }

    public static boolean paidPartnership(@Nullable Object media) {
        return Boolean.TRUE.equals(get(media, "is_paid_partnership"));
    }

    /** "AI info" label: gen-AI sticker, an AI label, or a gen-AI detection result. */
    public static boolean aiLabeled(@Nullable Object media) {
        if (media == null) return false;
        if (Boolean.TRUE.equals(get(media, "has_gen_ai_sticker"))) return true;
        if (get(media, "ai_label_info") != null) return true;
        return get(media, "gen_ai_detection_method") != null;
    }

    /** Media id ({@code pk} or {@code id}, without the "_owner" suffix). */
    @Nullable
    public static String mediaId(@Nullable Object media) {
        Object v = get(media, "pk");
        if (v == null) v = get(media, "id");
        if (v == null) return null;
        String s = String.valueOf(v);
        int u = s.indexOf('_');
        return u > 0 ? s.substring(0, u) : s;
    }

    /** Shortcode used in instagram.com/p/<code>/ links. */
    @Nullable
    public static String code(@Nullable Object media) {
        Object v = get(media, "code");
        return v instanceof String ? (String) v : null;
    }

    @Nullable
    static String longestString(Object o) {
        String best = null;
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() != String.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    String v = (String) f.get(o);
                    if (v == null || v.isEmpty() || v.matches("\\d+(_\\d+)?") || v.startsWith("http")) continue;
                    if (best == null || v.length() > best.length()) best = v;
                } catch (Throwable ignored) {}
            }
        }
        return best;
    }
}
