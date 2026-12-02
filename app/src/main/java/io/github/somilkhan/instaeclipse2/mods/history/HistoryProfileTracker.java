package io.github.somilkhan.instaeclipse2.mods.history;

import android.app.Activity;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Profiles plus the screen lifecycle the other trackers need. Hooks the stable (kept by R8) AndroidX
 * {@code Fragment.onResume/onPause} and {@code Activity.onPause}:
 * <ul>
 *   <li>UserDetailFragment resumed: the visit starts (and the History shortcut is added on your
 *       own profile); paused: the viewed User is read from its UserDetailViewModel (the same source
 *       ProfileFollowsYouHook uses) and recorded with the time spent. Your own profile (the one
 *       with the create button) is never recorded.</li>
 *   <li>ReelViewerFragment paused: the open story page ends.</li>
 *   <li>Any activity paused (app to background, new screen): open feed posts, reels and story
 *       pages end their visit so nothing is lost if Instagram gets killed.</li>
 * </ul>
 */
final class HistoryProfileTracker {
    private HistoryProfileTracker() {}

    static final String PROFILE_FRAGMENT = "com.instagram.profile.fragment.UserDetailFragment";
    static final String VIEW_MODEL = "com.instagram.profile.fragment.UserDetailViewModel";
    static final String REEL_VIEWER = "ReelViewerFragment";

    private static final Map<Object, Long> OPEN = new WeakHashMap<>();

    static boolean install(ClassLoader cl) {
        boolean ok = false;
        try {
            Class<?> fragment = cl.loadClass("androidx.fragment.app.Fragment");
            XposedHelpers.findAndHookMethod(fragment, "onResume", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    Object f = param.thisObject;
                    if (!isA(f, PROFILE_FRAGMENT)) return;
                    if (FeatureCatalog.on("history_enabled"))
                        synchronized (OPEN) { OPEN.put(f, android.os.SystemClock.elapsedRealtime()); }
                    HistoryShortcut.onProfileResumed(f);
                }
            });
            XposedHelpers.findAndHookMethod(fragment, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    Object f = param.thisObject;
                    if (f.getClass().getName().contains(REEL_VIEWER)) { HistoryStoryTracker.flush(); return; }
                    if (!isA(f, PROFILE_FRAGMENT)) return;
                    Long start;
                    synchronized (OPEN) { start = OPEN.remove(f); }
                    if (start == null || !FeatureCatalog.on("history_enabled")) return;
                    try {
                        if (isOwnProfile(f)) return;
                        Object user = viewedUser(f);
                        if (user != null) HistoryRecorder.profile(user, android.os.SystemClock.elapsedRealtime() - start);
                    } catch (Throwable t) {
                        ModuleLog.line(HistoryRecorder.TAG + "⚠️ profile: " + t);
                    }
                }
            });
            ok = true;
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "❌ profile lifecycle: " + t);
        }
        try {
            XposedHelpers.findAndHookMethod(Activity.class, "onPause", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("history_enabled")) return;
                    try { HistoryFeedTracker.flush(); } catch (Throwable ignored) {}
                    try { HistoryReelsTracker.flush(); } catch (Throwable ignored) {}
                    try { HistoryStoryTracker.flush(); } catch (Throwable ignored) {}
                }
            });
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "⚠️ activity lifecycle: " + t);
        }
        return ok;
    }

    static boolean isA(Object o, String className) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            if (c.getName().equals(className)) return true;
        return false;
    }

    static boolean isOwnProfile(Object frag) {
        try {
            View root = (View) frag.getClass().getMethod("getView").invoke(frag);
            if (root == null) return false;
            int id = root.getResources().getIdentifier("profile_header_create_button", "id", root.getContext().getPackageName());
            return id != 0 && root.findViewById(id) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** The User shown by the profile fragment: from its view model, else a User field of its own. */
    static Object viewedUser(Object frag) throws IllegalAccessException {
        Object vm = fieldOfType(frag, VIEW_MODEL);
        Object user = vm != null ? userIn(vm) : null;
        return user != null ? user : userIn(frag);
    }

    private static Object userIn(Object o) throws IllegalAccessException {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                f.setAccessible(true);
                Object v = f.get(o);
                if (v != null && IgModels.isUser(v)) return v;
            }
        return null;
    }

    private static Object fieldOfType(Object o, String type) throws IllegalAccessException {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (!f.getType().getName().equals(type)) continue;
                f.setAccessible(true);
                Object v = f.get(o);
                if (v != null) return v;
            }
        return null;
    }
}
