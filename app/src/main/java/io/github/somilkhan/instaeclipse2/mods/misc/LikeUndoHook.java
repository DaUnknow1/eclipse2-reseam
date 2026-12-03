package io.github.somilkhan.instaeclipse2.mods.misc;

import android.app.Activity;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.mods.feed.HideSuggestedFeedItemsHook;
import io.github.somilkhan.instaeclipse2.mods.likeprotect.LikeHold;
import io.github.somilkhan.instaeclipse2.mods.likeprotect.LikeRules;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.core.StringTables;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Like undo window (#235): a like is held for the Like Protection delay (2–10 s, default 4) behind a
 * small "Liked · UNDO" bar and only then sent; tapping UNDO drops it. Hold/bar live in
 * mods/likeprotect/LikeHold; per-area switches (feed/reels/posts/other) in LikeRules.
 *
 * Every post/reel like and unlike request goes through one builder (X.0E0b.A05 on 452,
 * X.0A0e.A05 on 451) — the feed double-tap/heart, reels and the other surfaces call it. Instagram
 * flips the media's local has_liked state BEFORE calling it, so "media reads as liked" means this
 * call is a like (unlikes are sent immediately). Anchor: "source_of_like" + "fetchLikeCount".
 *
 * Undo only cancels the request; the heart may stay filled until the post is refreshed.
 */
public class LikeUndoHook {

    private static final String TAG = "(InstaEclipse | LikeUndo): ";
    private static final String CACHE_KEY = "LikeUndoSender";
    private static final ThreadLocal<Boolean> REPLAYING = new ThreadLocal<>();

    static final String[] LIKE_PATH_STRINGS = {"media/%s/%s/", "like", "unlike"};

    private static Method firstTakingMedia(List<MethodData> found) {
        for (MethodData md : found) {
            try {
                Method m = md.getMethodInstance(Module.hostClassLoader);
                for (Class<?> p : m.getParameterTypes())
                    if (p.getName().equals("com.instagram.feed.media.Media")) return m;
            } catch (Throwable ignored) { }
        }
        return null;
    }

    public void install(DexKitBridge bridge) {
        Method target = DexKitCache.isCacheValid() ? DexKitCache.loadMethod(CACHE_KEY, Module.hostClassLoader) : null;
        if (target == null) {
            try {
                // 452 and older: the builder itself logs "source_of_like" + "fetchLikeCount".
                List<MethodData> found = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .usingStrings("source_of_like", "fetchLikeCount")
                        .returnType("void")));
                target = firstTakingMedia(found);
                if (target == null) {
                    // 457+: "source_of_like" moved into a params helper and "fetchLikeCount" into a
                    // GraphQL builder; the sender still formats "media/%s/%s/" with "like"/"unlike".
                    List<MethodData> alt = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                            .usingStrings(LIKE_PATH_STRINGS)
                            .returnType("void")));
                    found = alt;
                    target = firstTakingMedia(found);
                }
                if (target == null) {
                    // Builds that moved the path/verb literals into a shared string table
                    // (String A00(int) packed-switch): match the sender by table index + invoke.
                    List<MethodData> viaTable = StringTables.findMethodUsingStrings(bridge,
                            m -> m.returnType("void"), LIKE_PATH_STRINGS);
                    if (!viaTable.isEmpty()) found = viaTable;
                    target = firstTakingMedia(viaTable);
                }
                if (target == null) {
                    // Last resort: every user of the path format (inline or via a table) that
                    // returns void and takes a Media.
                    List<MethodData> users = new java.util.ArrayList<>();
                    for (MethodData md : StringTables.findUsers(bridge, LIKE_PATH_STRINGS[0]))
                        if ("void".equals(md.getReturnTypeName())) users.add(md);
                    if (!users.isEmpty()) found = users;
                    target = firstTakingMedia(users);
                }
                if (target == null) {
                    ModuleLog.line(TAG + "❌ like sender not found (" + found.size() + " candidates)");
                    return;
                }
                DexKitCache.saveMethod(CACHE_KEY, target);
            } catch (Throwable t) {
                ModuleLog.line(TAG + "❌ " + t);
                return;
            }
        }
        final Method sender = target;
        XposedBridge.hookMethod(sender, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
                if (!FeatureFlags.likeUndo || REPLAYING.get() == Boolean.TRUE) return;
                Object media = null;
                for (Object a : param.args) {
                    if (a != null && a.getClass().getName().equals("com.instagram.feed.media.Media")) { media = a; break; }
                }
                if (media == null || !HideSuggestedFeedItemsHook.isLiked(media)) return; // unlike → send now
                // Like Protection (batch likeprotect): per-area switches; unknown module = "other".
                LikeRules.Area area = LikeRules.areaOf(LikeHold.moduleName(param.args));
                if (!FeatureCatalog.on(LikeRules.keyFor(area))) return;
                Activity act = UIHookManager.getCurrentActivity();
                if (act == null) return;
                param.setResult(null);
                final Member method = param.method;
                final Object self = param.thisObject;
                final Object[] args = param.args.clone();
                LikeHold.hold(act, area, () -> {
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
        FeatureStatusTracker.setHooked("LikeUndo");
    }
}
