package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.content.pm.ActivityInfo;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;

/**
 * foldable_inner_rotation: Instagram pins most screens to portrait (manifest screenOrientation
 * "locked" / "portrait" plus setRequestedOrientation calls). On the unfolded inner screen those
 * portrait locks are replaced with "follow the user's rotation setting"; when the device folds
 * back to a phone-sized screen Instagram's own lock is put back.
 */
final class Rotation {
    private Rotation() {}

    /** Instagram's own requested orientation per activity while we override it. */
    private static final Map<Activity, Integer> ORIGINAL = new WeakHashMap<>();
    private static final ThreadLocal<Boolean> OURS = new ThreadLocal<>();

    static boolean wantsFree(Activity a) {
        if (!FeatureCatalog.on("foldable_inner_rotation")) return false;
        FoldState s = WindowWatcher.state(a);
        return s.wide() && !s.multiWindow;
    }

    /**
     * Before-hook of Activity.setRequestedOrientation. Returns the orientation to request instead,
     * or {@code requested} unchanged.
     */
    static synchronized int filter(Activity a, int requested) {
        if (OURS.get() != null) return requested;
        if (!wantsFree(a)) {
            ORIGINAL.remove(a);
            return requested;
        }
        if (!FoldMath.isPortraitLock(requested)) {
            ORIGINAL.remove(a);
            return requested;
        }
        ORIGINAL.put(a, requested);
        return ActivityInfo.SCREEN_ORIENTATION_FULL_USER;
    }

    /** Applies / undoes the override for the current window state (null = not special). */
    static synchronized void onState(Activity a, FoldState s) {
        boolean free = s != null && s.wide() && !s.multiWindow && FeatureCatalog.on("foldable_inner_rotation");
        int cur = a.getRequestedOrientation();
        if (free) {
            if (FoldMath.isPortraitLock(cur)) {
                ORIGINAL.put(a, cur);
                set(a, ActivityInfo.SCREEN_ORIENTATION_FULL_USER);
            }
        } else {
            Integer orig = ORIGINAL.remove(a);
            if (orig != null && cur == ActivityInfo.SCREEN_ORIENTATION_FULL_USER) {
                // "locked" would freeze whatever orientation the inner screen was in; use portrait
                set(a, orig == ActivityInfo.SCREEN_ORIENTATION_LOCKED ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT : orig);
            }
        }
    }

    private static void set(Activity a, int o) {
        OURS.set(Boolean.TRUE);
        try {
            a.setRequestedOrientation(o);
        } catch (Throwable ignored) {
        } finally {
            OURS.remove();
        }
    }
}
