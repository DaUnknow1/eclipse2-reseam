package io.github.somilkhan.instaeclipse2.mods.piko;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.mods.ghost.GhostStorySeenHook;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * "Seen after reacting" and "Story seen after interaction".
 *
 * <p>With Ghost seen on, a reaction you send in a chat releases that chat's held read receipt (the
 * same receipt store as {@link MarkReadAfterReplyHook}). With Hide story views on, liking or
 * replying to a story reports only that story as seen ({@link GhostStorySeenHook#markSeen}).
 *
 * <p>Instagram 457: DM reactions are a Direct mutation (base of the send mutations, the
 * "Mutation Successfully Sent" callback's 2nd param) handled by the method that writes
 * "reaction_status" / "super_react_type" / "reaction_action_source"; that handler calls the
 * reaction mutation's only DirectThreadKey getter, which identifies the class. Story likes go through
 * the sender that uses "send_story_like" (X.02ps.A0S, string args include the media id); story
 * replies are the send mutation whose type name is "send_story_interaction_reply_text".
 */
public final class InteractionReceiptsHook {

    public static final String KEY_SEEN_AFTER_REACTING = "seen_after_reacting";
    public static final String KEY_STORY_SEEN_AFTER_INTERACTION = "story_seen_after_interaction";
    private static final String TAG = "(InstaEclipse | InteractionReceipts): ";
    private static final Pattern MEDIA_ID = Pattern.compile("(?<![0-9])([0-9]{10,25})(?:_[0-9]+)?(?![0-9])");

    private static volatile Class<?> reactionClass;
    private static volatile Method reactionThread;

    public void install(DexKitBridge bridge) {
        ClassLoader cl = Module.hostClassLoader;
        boolean any = false;
        try { any |= hookReactions(bridge, cl); } catch (Throwable t) { ModuleLog.line(TAG + "❌ reactions: " + t); }
        try { any |= hookStoryLike(bridge, cl); } catch (Throwable t) { ModuleLog.line(TAG + "❌ story like: " + t); }
        try { any |= hookStoryReply(bridge, cl); } catch (Throwable t) { ModuleLog.line(TAG + "❌ story reply: " + t); }
        if (any) FeatureStatusTracker.setHooked("InteractionReceipts");
    }

    static boolean reactingOn() {
        return FeatureFlags.isGhostSeen && FeatureCatalog.on(KEY_SEEN_AFTER_REACTING);
    }

    static boolean storyOn() {
        return FeatureFlags.isGhostStory && FeatureCatalog.on(KEY_STORY_SEEN_AFTER_INTERACTION);
    }

    // ---- DM reactions ----

    private boolean hookReactions(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        List<MethodData> handlers = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .usingStrings("reaction_status", "super_react_type", "reaction_action_source")
                .returnType("void")));
        for (MethodData h : handlers) {
            for (MethodData inv : h.getInvokes()) {
                if (!"com.instagram.model.direct.DirectThreadKey".equals(inv.getReturnTypeName())) continue;
                if (inv.getParamCount() != 0) continue;
                try {
                    Method m = (Method) inv.getMethodInstance(cl);
                    if (Modifier.isStatic(m.getModifiers())) continue;
                    m.setAccessible(true);
                    reactionClass = m.getDeclaringClass();
                    reactionThread = m;
                    break;
                } catch (Throwable ignored) { }
            }
            if (reactionClass != null) break;
        }
        if (reactionClass == null) { ModuleLog.line(TAG + "❌ reaction mutation not found"); return false; }
        Method callback = successCallback(bridge, cl);
        if (callback == null) return false;
        XposedBridge.hookMethod(callback, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!reactingOn()) return;
                Object mutation = param.args.length > 1 ? param.args[1] : null;
                if (mutation == null || !reactionClass.isInstance(mutation)) return;
                try {
                    Object key = reactionThread.invoke(mutation);
                    if (key == null) return;
                    int n = MarkReadAfterReplyHook.releaseFor(String.valueOf(key));
                    ModuleLog.line(TAG + "reaction sent -> released " + n + " receipt(s)");
                } catch (Throwable t) {
                    ModuleLog.line(TAG + "⚠️ " + t);
                }
            }
        });
        ModuleLog.line(TAG + "✅ reactions via " + reactionClass.getName());
        return true;
    }

    private static Method successCallback(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        List<MethodData> ok = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .usingStrings("Mutation Successfully Sent").paramCount(2).returnType("void")));
        if (ok.size() != 1) { ModuleLog.line(TAG + "❌ " + ok.size() + " send callbacks"); return null; }
        return (Method) ok.get(0).getMethodInstance(cl);
    }

    // ---- stories ----

    private boolean hookStoryLike(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        List<MethodData> found = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .usingStrings("send_story_like")));
        int hooked = 0;
        for (MethodData md : found) {
            if (md.getParamCount() < 4 || "void".equals(md.getReturnTypeName()) || "boolean".equals(md.getReturnTypeName())) continue;
            Method m = (Method) md.getMethodInstance(cl);
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!storyOn()) return;
                    markSeenFrom(param.args, "story like");
                }
            });
            hooked++;
        }
        if (hooked == 0) ModuleLog.line(TAG + "❌ story like sender not found");
        else ModuleLog.line(TAG + "✅ story like sender x" + hooked);
        return hooked > 0;
    }

    private boolean hookStoryReply(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        List<MethodData> type = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .usingStrings("send_story_interaction_reply_text").paramCount(0).returnType(String.class.getName())));
        if (type.isEmpty()) { ModuleLog.line(TAG + "❌ story reply mutation not found"); return false; }
        final Class<?> replyClass = type.get(0).getMethodInstance(cl).getDeclaringClass();
        Method callback = successCallback(bridge, cl);
        if (callback == null) return false;
        XposedBridge.hookMethod(callback, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (!storyOn()) return;
                Object mutation = param.args.length > 1 ? param.args[1] : null;
                if (mutation == null || !replyClass.isInstance(mutation)) return;
                markSeenFrom(new Object[]{mutation}, "story reply");
            }
        });
        ModuleLog.line(TAG + "✅ story reply via " + replyClass.getName());
        return true;
    }

    private static void markSeenFrom(Object[] args, String why) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Object a : args) StringCollector.collect(a, sb);
            int n = 0;
            for (String id : mediaIds(sb.toString())) n += GhostStorySeenHook.markSeen(id);
            ModuleLog.line(TAG + why + " -> marked " + n + " story view(s)");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ " + why + ": " + t);
        }
    }

    /** Candidate media pks (10-25 digits, optional _owner suffix dropped) found in {@code text}. */
    static Set<String> mediaIds(String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text == null) return out;
        Matcher m = MEDIA_ID.matcher(text);
        while (m.find() && out.size() < 16) out.add(m.group(1));
        return out;
    }
}
