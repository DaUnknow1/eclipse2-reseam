package io.github.somilkhan.instaeclipse2.mods.history;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.core.MediaFields;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Stories and highlights: the story viewer's per-page bind (the method(s) logging
 * "ReelViewerFragment.onCurrentActiveItemBound"; FS2(ReelItem, ...) on 457.0.0.55.73, same anchor
 * as the story cache) fires once for every story page shown. A page is on screen from its bind
 * until the next page binds or the viewer pauses. The ReelItem holds the story Media (A08 on 457);
 * pages of a highlight carry their reel id ("highlight:<id>") in one of their String fields.
 */
final class HistoryStoryTracker {
    private HistoryStoryTracker() {}

    static final String ANCHOR = "ReelViewerFragment.onCurrentActiveItemBound";
    static final String REEL_ITEM = "com.instagram.model.reels.ReelItem";
    static final String HIGHLIGHT_PREFIX = "highlight:";

    private static final Object LOCK = new Object();
    private static Object curItem, curMedia;
    private static String curId, curHighlight;
    private static long curStart;

    static boolean install(DexKitBridge bridge, ClassLoader cl) {
        int n = 0;
        try {
            XC_MethodHook bound = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("history_enabled")) return;
                    try { onBound(param.args); } catch (Throwable ignored) {}
                }
            };
            for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create().usingStrings(ANCHOR)))) {
                try {
                    java.lang.reflect.Method m = md.getMethodInstance(cl);
                    boolean takesItem = false;
                    for (Class<?> p : m.getParameterTypes()) if (p.getName().equals(REEL_ITEM)) takesItem = true;
                    if (!takesItem) continue;
                    XposedBridge.hookMethod(m, bound);
                    n++;
                } catch (Throwable ignored) {}
            }
            ModuleLog.line(HistoryRecorder.TAG + (n > 0 ? "✅" : "❌") + " stories: " + n + " bind method(s)");
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "❌ stories: " + t);
        }
        return n > 0;
    }

    private static void onBound(Object[] args) {
        Object item = null;
        for (Object a : args) if (a != null && a.getClass().getName().equals(REEL_ITEM)) { item = a; break; }
        if (item == null) return;
        Object media = mediaOf(item);
        String id = MediaFields.mediaId(media);
        if (id == null) return;
        long now = android.os.SystemClock.elapsedRealtime();
        Object pItem, pMedia; String pHl; long dwell;
        synchronized (LOCK) {
            if (id.equals(curId)) return; // same page re-bound
            pItem = curItem; pMedia = curMedia; pHl = curHighlight; dwell = now - curStart;
            curItem = item; curMedia = media; curId = id; curStart = now;
            curHighlight = highlightOf(item, args);
        }
        if (pMedia != null) HistoryRecorder.story(pItem, pMedia, pHl, null, Math.max(0, dwell));
    }

    /** Story viewer paused / closed or app went to the background: the open page ends now. */
    static void flush() {
        Object pItem, pMedia; String pHl; long dwell;
        synchronized (LOCK) {
            if (curMedia == null) return;
            pItem = curItem; pMedia = curMedia; pHl = curHighlight;
            dwell = android.os.SystemClock.elapsedRealtime() - curStart;
            curItem = curMedia = null; curId = curHighlight = null;
        }
        HistoryRecorder.story(pItem, pMedia, pHl, null, Math.max(0, dwell));
    }

    static Object mediaOf(Object item) {
        try {
            for (Class<?> c = item.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) || !f.getType().getName().equals(IgModels.MEDIA)) continue;
                    f.setAccessible(true);
                    Object v = f.get(item);
                    if (v != null) return v;
                }
        } catch (Throwable ignored) {}
        return null;
    }

    /** "highlight:<id>" found in the ReelItem's (or the bind arguments') String fields, else null. */
    static String highlightOf(Object item, Object[] args) {
        String hl = highlightIn(item);
        if (hl != null) return hl;
        for (Object a : args) {
            if (a == null || a == item) continue;
            if (a instanceof String s) { if (isHighlight(s)) return s; continue; }
            hl = highlightIn(a);
            if (hl != null) return hl;
        }
        return null;
    }

    static boolean isHighlight(String s) {
        return s != null && s.startsWith(HIGHLIGHT_PREFIX) && s.length() > HIGHLIGHT_PREFIX.length();
    }

    private static String highlightIn(Object o) {
        try {
            for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) || f.getType() != String.class) continue;
                    f.setAccessible(true);
                    Object v = f.get(o);
                    if (v instanceof String s && isHighlight(s)) return s;
                }
        } catch (Throwable ignored) {}
        return null;
    }
}
