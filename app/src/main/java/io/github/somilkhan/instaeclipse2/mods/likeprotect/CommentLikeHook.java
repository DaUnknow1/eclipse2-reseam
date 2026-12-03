package io.github.somilkhan.instaeclipse2.mods.likeprotect;

import android.app.Activity;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.core.StringTables;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Like Protection for comments: holds a comment like behind the UNDO bar, like LikeUndoHook does
 * for posts.
 *
 * 457 lookup (offline, Instagram 457.0.0.55.73 sibling build 386413691): one void method sends both
 * "media/%s/comment_like/" and "media/%s/comment_unlike/" (X.065F.FOO(Media, comment, commentTree)
 * there). It reads the comment's has_liked value from its GraphQL tree first: sub-tree
 * {@link #SUB_TREE_ID}, Boolean {@link #HAS_LIKED_ID}; TRUE sends the unlike. The two tree getters
 * are the first {@code (int) -> Tree} and {@code (int) -> Boolean} interface calls in the sender,
 * resolved here from DexKit's invoke list, so no obfuscated name is hard-coded. If anything can't be
 * read, the call goes out at once (never delayed or dropped by mistake).
 */
public final class CommentLikeHook {

    private static final String TAG = "(InstaEclipse | LikeProtectComments): ";
    private static final String CACHE_KEY = "LikeProtectCommentSender";
    private static final String CACHE_ACCESSORS = "LikeProtectCommentAccessors";
    static final String[] COMMENT_PATHS = {"media/%s/comment_like/", "media/%s/comment_unlike/"};
    /** Schema field hashes used by the 457 sender (sub-tree, then has_liked inside it). */
    static final int SUB_TREE_ID = 1558301791, HAS_LIKED_ID = 2143988456;

    private static final ThreadLocal<Boolean> REPLAYING = new ThreadLocal<>();
    private Method treeGetter, boolGetter;
    private Class<?> treeIface;

    public void install(DexKitBridge bridge, ClassLoader cl) {
        Method sender = DexKitCache.isCacheValid() ? DexKitCache.loadMethod(CACHE_KEY, cl) : null;
        if (sender != null) loadAccessors(cl);
        if (sender == null || treeGetter == null) {
            MethodData md = find(bridge);
            if (md == null) {
                ModuleLog.line(TAG + "❌ comment like sender not found");
                FeatureStatusTracker.setBroken("LikeProtectComments", "comment like sender not found");
                return;
            }
            try {
                sender = md.getMethodInstance(cl);
            } catch (Throwable t) {
                ModuleLog.line(TAG + "❌ " + t);
                FeatureStatusTracker.setBroken("LikeProtectComments", String.valueOf(t));
                return;
            }
            resolveAccessors(md, cl);
            DexKitCache.saveMethod(CACHE_KEY, sender);
            if (treeGetter != null) DexKitCache.saveString(CACHE_ACCESSORS,
                    treeIface.getName() + "#" + treeGetter.getName() + "#" + boolGetter.getName());
        }
        if (treeGetter == null) ModuleLog.line(TAG + "⚠️ has_liked getters not resolved; comment likes are sent at once");

        XposedBridge.hookMethod(sender, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                if (!FeatureFlags.likeUndo || !FeatureCatalog.on(LikeRules.K_COMMENTS)) return;
                if (REPLAYING.get() == Boolean.TRUE) return;
                boolean[] ok = {false};
                Boolean hasLiked = readHasLiked(param.args, ok);
                if (!LikeRules.isCommentLike(ok[0], hasLiked)) return; // unlike or unknown → send now
                Activity act = UIHookManager.getCurrentActivity();
                if (act == null) return;
                param.setResult(null);
                final Member method = param.method;
                final Object self = param.thisObject;
                final Object[] args = param.args.clone();
                LikeHold.hold(act, LikeRules.Area.COMMENTS, () -> {
                    try {
                        REPLAYING.set(Boolean.TRUE);
                        XposedBridge.invokeOriginalMethod(method, self, args);
                    } catch (Throwable t) {
                        throw new RuntimeException(t);
                    } finally {
                        REPLAYING.remove();
                    }
                });
            }
        });
        ModuleLog.line(TAG + "✅ Hooked " + sender.getDeclaringClass().getName() + "." + sender.getName());
        FeatureStatusTracker.setHooked("LikeProtectComments");
    }

    private static MethodData find(DexKitBridge bridge) {
        try {
            List<MethodData> found = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                    .usingStrings(COMMENT_PATHS).returnType("void")));
            if (found.isEmpty())
                found = StringTables.findMethodUsingStrings(bridge, m -> m.returnType("void"), COMMENT_PATHS);
            for (MethodData md : found)
                for (String p : md.getParamTypeNames())
                    if (p.equals("com.instagram.feed.media.Media")) return md;
        } catch (Throwable t) {
            ModuleLog.line(TAG + "lookup: " + t);
        }
        return null;
    }

    private void resolveAccessors(MethodData sender, ClassLoader cl) {
        Method tree = null, bool = null;
        try {
            for (MethodData inv : sender.getInvokes()) {
                if (inv.isConstructor()) continue;
                Method m;
                try { m = inv.getMethodInstance(cl); } catch (Throwable t) { continue; }
                Class<?> dc = m.getDeclaringClass();
                Class<?>[] p = m.getParameterTypes();
                if (!dc.isInterface() || p.length != 1 || p[0] != int.class) continue;
                if (tree == null && m.getReturnType() == dc) tree = m;
                else if (bool == null && m.getReturnType() == Boolean.class
                        && (tree == null || dc == tree.getDeclaringClass())) bool = m;
                if (tree != null && bool != null) break;
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "accessors: " + t);
        }
        if (tree != null && bool != null && bool.getDeclaringClass() == tree.getDeclaringClass()) {
            treeGetter = tree;
            boolGetter = bool;
            treeIface = tree.getDeclaringClass();
        }
    }

    private void loadAccessors(ClassLoader cl) {
        try {
            String s = DexKitCache.loadString(CACHE_ACCESSORS);
            if (s == null) return;
            String[] p = s.split("#");
            Class<?> iface = Class.forName(p[0], false, cl);
            treeGetter = iface.getMethod(p[1], int.class);
            boolGetter = iface.getMethod(p[2], int.class);
            treeIface = iface;
        } catch (Throwable t) {
            treeGetter = boolGetter = null;
            treeIface = null;
        }
    }

    /** Reads has_liked from the comment tree argument; {@code ok[0]} says whether it was readable. */
    private Boolean readHasLiked(Object[] args, boolean[] ok) {
        if (treeGetter == null) return null;
        for (Object a : args) {
            if (a == null) continue;
            Object tree = treeField(a);
            if (tree == null) continue;
            try {
                Object sub = treeGetter.invoke(tree, SUB_TREE_ID);
                if (sub == null) continue;
                Object v = boolGetter.invoke(sub, HAS_LIKED_ID);
                ok[0] = true;
                return (Boolean) v;
            } catch (Throwable ignored) { }
        }
        return null;
    }

    private Object treeField(Object o) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || !treeIface.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(o);
                    if (v != null) return v;
                } catch (Throwable ignored) { }
            }
        }
        return null;
    }
}
