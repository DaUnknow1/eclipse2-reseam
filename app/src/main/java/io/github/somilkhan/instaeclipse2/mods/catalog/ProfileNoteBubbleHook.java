package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hides the note bubble above the profile picture ("pog" = profile-on-grid note,
 * {@code id/pog_note_bubble_view} on 457).
 *
 * <p>{@code com.instagram.profile.fragment.UserDetailFragment} keeps its name across builds. After
 * {@code onViewCreated} the header re-binds asynchronously, so the bubble is re-checked on each
 * layout of the fragment view. Only views Eclipse hid are shown again when the switch is off.
 */
public class ProfileNoteBubbleHook {

    static final String KEY = "hide_profile_note_bubble";
    private static final String TAG = "(InstaEclipse | ProfileNote): ";
    private static final String FRAGMENT = "com.instagram.profile.fragment.UserDetailFragment";
    private static final Map<View, Boolean> WATCHED = new WeakHashMap<>();
    private static final Map<View, Boolean> HIDDEN = new WeakHashMap<>();
    private static int bubbleId = -1;

    public void install() {
        try {
            Class<?> fragment = XposedHelpers.findClass(FRAGMENT, Module.hostClassLoader);
            XposedHelpers.findAndHookMethod(fragment, "onViewCreated", View.class, Bundle.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (param.args[0] instanceof View root) watch(root);
                }
            });
            ModuleLog.line(TAG + "✅ Hooked " + FRAGMENT + ".onViewCreated");
            FeatureStatusTracker.setHooked("HideProfileNoteBubble");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }

    private static void watch(View root) {
        synchronized (WATCHED) {
            if (WATCHED.put(root, Boolean.TRUE) != null) {
                apply(root);
                return;
            }
        }
        ViewTreeObserver.OnGlobalLayoutListener l = () -> apply(root);
        root.getViewTreeObserver().addOnGlobalLayoutListener(l);
        apply(root);
    }

    static void apply(View root) {
        if (bubbleId == -1) {
            bubbleId = root.getResources().getIdentifier("pog_note_bubble_view", "id", root.getContext().getPackageName());
        }
        if (bubbleId == 0) return;
        View bubble = root.findViewById(bubbleId);
        if (bubble == null) return;
        boolean hide = FeatureCatalog.on(KEY);
        synchronized (HIDDEN) {
            if (hide) {
                if (bubble.getVisibility() != View.GONE) {
                    HIDDEN.put(bubble, Boolean.TRUE);
                    bubble.setVisibility(View.GONE);
                }
            } else if (HIDDEN.remove(bubble) != null) {
                bubble.setVisibility(View.VISIBLE);
            }
        }
    }
}
