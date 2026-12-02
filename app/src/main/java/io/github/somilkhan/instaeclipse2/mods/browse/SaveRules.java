package io.github.somilkhan.instaeclipse2.mods.browse;

import java.util.Locale;

/**
 * Save buttons per screen. Home keeps the existing "Hide save buttons" (HideFeedSaveButton);
 * "Hide Save on other posts" covers every post outside Home (profile grids, Explore, the post
 * viewer); "Hide Save in Reels" covers the Reels action column. Pure, unit-tested.
 */
public final class SaveRules {
    private SaveRules() {}

    /**
     * Whether the feed UFI state built now must drop its Save button. {@code s} is the open screen,
     * or null when the screen tracker isn't running (then the old app-wide behaviour applies).
     */
    public static boolean hideUfiSave(Surface s, boolean homeSwitch, boolean otherPostsSwitch) {
        if (s == null) return homeSwitch;
        if (s == Surface.HOME) return homeSwitch;
        if (s == Surface.REELS) return false;
        return otherPostsSwitch;
    }

    /** Entry point for mods/feed/FeedUfiButtonsHook (shared file, one call). */
    public static boolean hideUfiSaveNow(boolean homeSwitch) {
        try {
            Surface s = SurfaceTracker.installed() ? SurfaceTracker.current() : null;
            return hideUfiSave(s, homeSwitch, Keys.on(Keys.HIDE_SAVE_POSTS));
        } catch (Throwable t) {
            return homeSwitch;
        }
    }

    public static boolean anyOn() {
        return Keys.on(Keys.HIDE_SAVE_POSTS);
    }

    /** Reels Save control: an id named like the Save/bookmark button in the clips UFI. */
    public static boolean isReelsSaveView(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String n = entryName.toLowerCase(Locale.ROOT);
        if (n.contains("saved_") || n.contains("save_draft") || n.contains("autosave")) return false;
        boolean save = n.contains("save_button") || n.contains("button_save") || n.contains("bookmark")
                || n.endsWith("_save") || n.contains("ufi_save");
        return save;
    }
}
