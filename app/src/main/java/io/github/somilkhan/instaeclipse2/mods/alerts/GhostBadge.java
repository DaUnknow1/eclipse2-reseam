package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.ghost.GhostModeUtils;

/**
 * ghostmod_status_navbar / ghostmod_status_quick_only: a small ghost badge beside the home top bar
 * inbox button ("action_bar_inbox_button"). Bright while ghost mode is on, faded while off; tapping
 * it runs the existing quick toggle (GhostModeUtils.toggleSelectedGhostOptions).
 */
final class GhostBadge {
    static final String STATUS = "GhostStatusIcon";
    static final String KEY = "ghostmod_status_navbar";
    static final String QUICK_ONLY = "ghostmod_status_quick_only";
    private static volatile boolean observed;

    private GhostBadge() {}

    /** Ghost option flag and its quick-toggle flag, by FeatureFlags field name (read only). */
    private static final String[][] OPTIONS = {
            {"isGhostSeen", "quickToggleSeen"}, {"isGhostTyping", "quickToggleTyping"},
            {"isGhostScreenshot", "quickToggleScreenshot"}, {"isGhostViewOnce", "quickToggleViewOnce"},
            {"isGhostStory", "quickToggleStory"}, {"isGhostLive", "quickToggleLive"},
            {"keepEphemeralMessages", "quickToggleEphemeral"}, {"permanentViewMode", "quickTogglePermanentView"},
            {"allowScreenshots", "quickToggleAllowScreenshots"}};

    static boolean active() {
        boolean[] on = new boolean[OPTIONS.length], quick = new boolean[OPTIONS.length];
        for (int i = 0; i < OPTIONS.length; i++) {
            on[i] = flag(OPTIONS[i][0]);
            quick[i] = flag(OPTIONS[i][1]);
        }
        return GhostStatus.active(on, quick, FeatureCatalog.on(QUICK_ONLY));
    }

    // Read by name so this status display isn't listed as a hook of every ghost feature.
    private static boolean flag(String name) {
        try { return FeatureFlags.class.getField(name).getBoolean(null); } catch (Throwable t) { return false; }
    }

    static void update(Activity a, View root) {
        View inbox = FeatureCatalog.on(KEY) ? AlertsScreens.find(a, null, "action_bar_inbox_button") : null;
        if (inbox == null || !inbox.isShown() || !(inbox.getParent() instanceof android.widget.LinearLayout parent)) {
            AlertsScreens.remove(root, AlertsScreens.GHOST_TAG);
            return;
        }
        boolean on = active();
        View existing = root.findViewWithTag(AlertsScreens.GHOST_TAG);
        if (existing == null) {
            ImageView b = AlertsScreens.iconButton(a, AlertsScreens.GHOST_TAG, R.drawable.ic_ui_eye_off,
                    AlertsScreens.iconColor(a), R.string.alerts_ghost_badge, 32, 7);
            if (b == null) return;
            b.setOnClickListener(v -> {
                GhostModeUtils.toggleSelectedGhostOptions(a);
                AlertsScreens.refreshAll();
            });
            int at = parent.indexOfChild(inbox);
            parent.addView(b, Math.max(0, at));
            existing = b;
            if (!observed) { observed = true; FeatureStatusTracker.setRuntimeObserved(STATUS); }
        }
        float alpha = on ? 1f : 0.35f;
        if (existing.getAlpha() != alpha) existing.setAlpha(alpha);
    }
}
