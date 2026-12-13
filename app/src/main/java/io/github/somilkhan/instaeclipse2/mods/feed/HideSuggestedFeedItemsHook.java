package io.github.somilkhan.instaeclipse2.mods.feed;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.core.StringTables;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

public class HideSuggestedFeedItemsHook {

    private static final String CACHE_KEY_PARSER = "FeedItemParserClass";
    private static final String CACHE_KEY_HAS_LIKED = "MediaHasLikedGetter";

    // Feed-item kind enum constant names that positively mark a suggestion
    // unit: a single suggested post ("EXPLORE_STORY", JSON "explore_story",
    // whose Media is nested one level down) and the suggested-account rows.
    // Every name was verified present in IG 457's feed-item kind enum (the
    // enum class's <clinit> pairs each JSON key with this constant name).
    // Threads kinds are deliberately absent — they keep their own flag and
    // slot check below — as are MEDIA / MIXED_UNCONNECTED and every other
    // kind, so a normal post can never match this set.
    private static final Set<String> SUGGESTION_KINDS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    "EXPLORE_STORY",
                    "SUGGESTED_USERS", "SUGGESTED_TOP_ACCOUNTS", "SUGGESTED_PRODUCERS",
                    "SUGGESTED_PRODUCERS_V2", "SUGGESTED_CLOSE_FRIENDS", "SUGGESTED_BUSINESSES",
                    "SUGGESTED_SHOPS", "SUGGESTED_HASHTAGS", "SUGGESTED_SHAREABLE_LISTS",
                    "FOLLOW_CHAIN_USERS", "TYA_SUGGESTIONS_IN_FEED_UNIT")));

    // "has_liked" getter: Media.()Boolean on IG 447+, LiveTreeMediaDict.()Boolean on <= 446 (436)
    // — reached through the Media field of that type. Resolved once at install (#249).
    private static volatile Method hasLikedGetter;
    /** IG 458+: no typed getter; read "has_liked" through the model's generic accessor. */
    private static volatile Class<?> hashedMediaClass;

    /**
     * Per-result-class reflection shape, resolved once per class (2.11 cache).
     * {@code verifiedUnion} is the type guard (2.6): only the FeedItem union
     * class declares both Media-typed slots and Threads/TextApp-typed slots.
     * On IG 457 the hooked parser returns variant wrapper objects for most
     * units (Media nested inside them), so any unverified result type must
     * pass through untouched — never null it. {@code allFields} caches every
     * accessible declared field for the one-level nested-Media search the
     * liked-post check uses on wrapper-form units (same one-level field
     * unwrap already used inside {@code isLiked}). {@code enumFields} caches
     * the instance enum-typed slots (the item's kind lives in one of them);
     * only a value whose constant name is in {@link #SUGGESTION_KINDS}
     * positively identifies a suggestion — any other value, a null slot or
     * a reflection failure falls through to the checks below untouched.
     */
    private static final class FeedItemShape {
        final boolean verifiedUnion;
        final Field[] mediaFields;
        final Field[] threadsFields;
        final Field[] allFields;
        final Field[] enumFields;

        FeedItemShape(boolean verifiedUnion, Field[] mediaFields, Field[] threadsFields,
                      Field[] allFields, Field[] enumFields) {
            this.verifiedUnion = verifiedUnion;
            this.mediaFields = mediaFields;
            this.threadsFields = threadsFields;
            this.allFields = allFields;
            this.enumFields = enumFields;
        }
    }

    private static final ConcurrentHashMap<Class<?>, FeedItemShape> SHAPES = new ConcurrentHashMap<>();

    private static FeedItemShape shapeFor(Class<?> clazz) {
        FeedItemShape shape = SHAPES.get(clazz);
        if (shape != null) return shape;
        shape = resolveShape(clazz);
        FeedItemShape prev = SHAPES.putIfAbsent(clazz, shape);
        return prev != null ? prev : shape;
    }

    private static FeedItemShape resolveShape(Class<?> clazz) {
        List<Field> mediaFields = new ArrayList<>();
        List<Field> threadsFields = new ArrayList<>();
        List<Field> allFields = new ArrayList<>();
        List<Field> enumFields = new ArrayList<>();
        for (Field f : clazz.getDeclaredFields()) {
            String typeName = f.getType().getSimpleName();
            boolean isMedia = typeName.equals("Media");
            // Instance enum slots only: the kind fields. Static enum slots
            // would be the constants of some other enum, never this item's kind.
            boolean isEnumKind = !Modifier.isStatic(f.getModifiers())
                    && Enum.class.isAssignableFrom(f.getType());
            // Threads-in-feed cross-promo unit types (ThreadsInFeedUnit...,
            // TextApp...UnitDictImpl, XDTTextApp...UnitDictImpl) — matched by
            // simple name since these are stable, unobfuscated GraphQL-generated
            // class names, unlike the surrounding obfuscated field names.
            boolean isThreadsUnit = typeName.contains("Threads")
                    || typeName.startsWith("TextApp") || typeName.startsWith("XDTTextApp");
            try {
                f.setAccessible(true);
            } catch (Throwable ignored) {
                continue;
            }
            allFields.add(f);
            if (isMedia) mediaFields.add(f);
            else if (isThreadsUnit) threadsFields.add(f);
            if (isEnumKind) enumFields.add(f);
        }
        boolean verifiedUnion = !mediaFields.isEmpty() && !threadsFields.isEmpty();
        return new FeedItemShape(verifiedUnion,
                mediaFields.toArray(new Field[0]), threadsFields.toArray(new Field[0]),
                allFields.toArray(new Field[0]), enumFields.toArray(new Field[0]));
    }

    /**
     * True only when one of the item's enum slots positively names a
     * suggestion kind ({@link #SUGGESTION_KINDS}). Null values, non-matching
     * kinds (MEDIA and the union's other enum slots included) and reflection
     * failures all answer false — the caller then falls through untouched.
     */
    private static boolean isSuggestionKind(Object result, FeedItemShape shape) {
        for (Field f : shape.enumFields) {
            try {
                Object value = f.get(result);
                if (value instanceof Enum<?> kind && SUGGESTION_KINDS.contains(kind.name())) {
                    return true;
                }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    /** First non-null value among {@code target}'s Media-typed slots, or null. */
    private static Object firstMediaValue(Object target, Field[] mediaFields) {
        for (Field f : mediaFields) {
            try {
                Object value = f.get(target);
                if (value != null) return value;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * One-level nested Media search for wrapper-form units: the first field
     * value whose own class declares a Media-typed slot holding a non-null
     * Media. Same slot criterion as the direct scan; depth is exactly one
     * level (the unwrap {@code isLiked} already performs).
     */
    private static Object findNestedMedia(Object result, FeedItemShape shape) {
        for (Field f : shape.allFields) {
            Object nested;
            try {
                nested = f.get(result);
            } catch (Throwable ignored) {
                continue;
            }
            if (nested == null) continue;
            Object media = firstMediaValue(nested, shapeFor(nested.getClass()).mediaFields);
            if (media != null) return media;
        }
        return null;
    }

    public void install(DexKitBridge bridge, ClassLoader classLoader) {
        XC_MethodHook filterHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                if (!FeatureFlags.hideSuggestionsInFeed && !FeatureFlags.hideThreadsSuggestions
                        && !FeatureFlags.hideLikedPosts) return;

                Object result = param.getResult();
                if (result == null) return;

                // Type guard (2.6): only ever null results of the verified
                // FeedItem union class. Unverified result types (e.g. the
                // variant wrappers IG 457 returns instead of the union) are
                // passed through untouched — nulling them removed every real
                // post from the cold-parsed feed. Field handles come from the
                // per-class cache (2.11); no per-item reflection scan.
                FeedItemShape shape = shapeFor(result.getClass());
                if (!shape.verifiedUnion) return;

                // Positive identification only (B10b DEV-1 retest): never null
                // an item merely because its direct Media slot is empty. On
                // IG 457 most units arrive as variant wrappers whose Media is
                // nested one level down inside a payload field, so "direct
                // Media == null" also matches ordinary posts — that reading
                // emptied the whole cold feed. An item is nulled only when
                // positively identified, in this precedence:
                //  (s) the item's kind enum positively names a suggestion
                //      kind (SUGGESTION_KINDS — EXPLORE_STORY posts carry
                //      their Media nested in the unit that kind names, and
                //      the suggested-account rows carry no Media at all);
                //      hidden only when hideSuggestionsInFeed is on.
                //  (a) direct Media slot populated -> a post; hidden only by
                //      the liked-post rule below.
                //  (b) a Threads/TextApp unit slot populated -> positively a
                //      Threads cross-promo unit (the slot's type names it);
                //      hidden only when hideThreadsSuggestions is on.
                //  (c) liked post: a Media found direct (a) or nested one
                //      level in a wrapper field AND has_liked true; hidden
                //      only when hideLikedPosts is on.
                // No positive marker (kind enum null or naming any other
                // kind, no direct/nested liked Media, no Threads slot):
                // pass untouched (fail-safe) instead of risking an empty feed.
                if (FeatureFlags.hideSuggestionsInFeed && isSuggestionKind(result, shape)) {
                    param.setResult(null);
                    return;
                }

                Object media = firstMediaValue(result, shape.mediaFields);
                if (media != null) {
                    // Real post: only hidden when "Hide liked posts" is on and you already liked it.
                    // Applied at parse time, so a post liked now disappears on the next refresh.
                    if (FeatureFlags.hideLikedPosts && isLiked(media)) param.setResult(null);
                    return;
                }

                boolean isThreadsUnit = false;
                for (Field f : shape.threadsFields) {
                    try {
                        if (f.get(result) != null) { isThreadsUnit = true; break; }
                    } catch (Throwable ignored) {}
                }
                if (isThreadsUnit) {
                    if (FeatureFlags.hideThreadsSuggestions) param.setResult(null);
                    return;
                }

                if (!FeatureFlags.hideLikedPosts) return;
                // Wrapper form with no direct Media: a nested Media proves a
                // post (pass), unless that Media is positively liked (has_liked).
                Object nestedMedia = findNestedMedia(result, shape);
                if (nestedMedia != null && isLiked(nestedMedia)) param.setResult(null);
                // No Media direct or nested, no Threads slot: unidentified
                // unit — pass untouched.
            }
        };

        resolveHasLikedGetter(bridge, classLoader);

        if (DexKitCache.isCacheValid()) {
            String cached = DexKitCache.loadString(CACHE_KEY_PARSER);
            if (cached != null) {
                try {
                    hookBridgeMethod(cached, classLoader, filterHook);
                    markHookedForEnabledFlags();
                    return;
                } catch (Throwable t) {
                    ModuleLog.line("(InstaEclipse | HideSuggested): ⚠️ Cache hook failed: " + t.getMessage());
                }
            }
        }

        try {
            // StringTables: on 458 these literals live in the shared X.0000 string table, and a
            // plain usingStrings() query would match the table itself (and hook nothing useful).
            List<MethodData> methods = StringTables.findMethodUsingStrings(bridge, null,
                    "clips_netego", "suggested_users", "Unknown FeedItem Type");
            // 458 dropped "Unknown FeedItem Type"; the FeedItem parser is the JSON parser that
            // reads the "clips_netego" key. Enum initialisers use that string too, so require
            // the parser method name.
            if (methods.isEmpty()) {
                methods = StringTables.findMethodUsingStrings(bridge,
                        m -> m.name("unsafeParseFromJson"), "clips_netego");
            }
            if (methods.isEmpty()) {
                methods = StringTables.findMethodUsingStrings(bridge, null, "clips_netego", "media_or_ad");
            }
            if (methods.isEmpty()) {
                methods = StringTables.findMethodUsingStrings(bridge, null,
                        "clips_netego", "stories_netego", "bloks_netego");
            }

            if (methods.isEmpty()) {
                ModuleLog.line("(InstaEclipse | HideSuggested): ❌ FeedItem parser not found.");
                return;
            }

            String targetClass = null;
            for (MethodData md : methods) {
                if (hasParserBridge(md.getClassName(), classLoader)) {
                    targetClass = md.getClassName();
                    break;
                }
            }
            if (targetClass == null) {
                ModuleLog.line("(InstaEclipse | HideSuggested): ❌ FeedItem parser not found ("
                        + methods.size() + " candidates without a parser bridge).");
                return;
            }
            DexKitCache.saveString(CACHE_KEY_PARSER, targetClass);
            hookBridgeMethod(targetClass, classLoader, filterHook);
            markHookedForEnabledFlags();
            ModuleLog.line("(InstaEclipse | HideSuggested): ✅ Hooked: " + targetClass);

        } catch (Throwable t) {
            ModuleLog.line("(InstaEclipse | HideSuggested): ❌ Exception: " + t.getMessage());
        }
    }

    private static void resolveHasLikedGetter(DexKitBridge bridge, ClassLoader classLoader) {
        try {
            if (DexKitCache.isCacheValid()) {
                Method cached = DexKitCache.loadMethod(CACHE_KEY_HAS_LIKED, classLoader);
                if (cached != null) { hasLikedGetter = cached; return; }
            }
            for (String owner : new String[]{"com.instagram.feed.media.Media",
                    "com.instagram.feed.media.LiveTreeMediaDict"}) {
                List<MethodData> found;
                try {
                    found = bridge.findMethod(FindMethod.create().matcher(MethodMatcher.create()
                            .declaredClass(owner)
                            .usingEqStrings(java.util.List.of("has_liked"))
                            .returnType("java.lang.Boolean")
                            .paramCount(0)));
                } catch (Throwable t) { continue; }
                if (found.size() != 1) continue;
                Method m = found.get(0).getMethodInstance(classLoader);
                m.setAccessible(true);
                hasLikedGetter = m;
                DexKitCache.saveMethod(CACHE_KEY_HAS_LIKED, m);
                ModuleLog.line("(InstaEclipse | HideLiked): ✅ has_liked getter " + owner + "." + m.getName());
                return;
            }
            try {
                Class<?> media = Class.forName(IgModels.MEDIA, false, classLoader);
                if (IgModels.accessor(media) != null) {
                    hashedMediaClass = media;
                    ModuleLog.line("(InstaEclipse | HideLiked): ✅ has_liked via " + IgModels.accessor(media).getName() + "(hash)");
                    return;
                }
            } catch (Throwable ignored) {
            }
            ModuleLog.line("(InstaEclipse | HideLiked): ❌ has_liked getter not found");
        } catch (Throwable t) {
            ModuleLog.line("(InstaEclipse | HideLiked): ❌ " + t.getMessage());
        }
    }

    public static boolean isLiked(Object media) {
        Method getter = hasLikedGetter;
        if (media == null) return false;
        if (getter == null) return isLikedHashed(media);
        try {
            Object target = media;
            Class<?> owner = getter.getDeclaringClass();
            if (!owner.isInstance(media)) {
                target = null;
                for (Field f : media.getClass().getDeclaredFields()) {
                    if (!owner.isAssignableFrom(f.getType())) continue;
                    f.setAccessible(true);
                    target = f.get(media);
                    break;
                }
                if (target == null) return false;
            }
            return Boolean.TRUE.equals(getter.invoke(target));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isLikedHashed(Object media) {
        Class<?> owner = hashedMediaClass;
        if (owner == null) return false;
        try {
            Object target = media;
            if (!owner.isInstance(media)) {
                target = null;
                for (Field f : media.getClass().getDeclaredFields()) {
                    if (!owner.isAssignableFrom(f.getType())) continue;
                    f.setAccessible(true);
                    target = f.get(media);
                    break;
                }
                if (target == null) return false;
            }
            return Boolean.TRUE.equals(IgModels.readBoolean(target, "has_liked"));
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** True when the class has the bridge parse methods this hook attaches to. */
    private static boolean hasParserBridge(String className, ClassLoader classLoader) {
        try {
            for (Method m : Class.forName(className, false, classLoader).getDeclaredMethods()) {
                if (m.isBridge() && m.getName().equals("unsafeParseFromJson")) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void hookBridgeMethod(String className, ClassLoader classLoader, XC_MethodHook hook)
            throws ClassNotFoundException {
        Class<?> clazz = Class.forName(className, false, classLoader);
        for (Method m : clazz.getDeclaredMethods()) {
            if (m.isBridge()) {
                XposedBridge.hookMethod(m, hook);
            }
        }
    }

    // Mark the feature(s) as hooked as soon as the filter is successfully attached, rather
    // than waiting for a matching feed item to actually be filtered at runtime. The status
    // toast is built ~1.5s after the main activity's onCreate — whether a suggestion/Threads
    // unit has scrolled into the feed by then is essentially random, so gating the status on
    // that produced a false ❌ even when the hook was installed and working correctly.
    private void markHookedForEnabledFlags() {
        if (FeatureFlags.hideSuggestionsInFeed) FeatureStatusTracker.setHooked("HideSuggestionsInFeed");
        if (FeatureFlags.hideThreadsSuggestions) FeatureStatusTracker.setHooked("HideThreadsSuggestions");
        if (FeatureFlags.hideLikedPosts && (hasLikedGetter != null || hashedMediaClass != null)) FeatureStatusTracker.setHooked("HideLikedPosts");
    }
}
