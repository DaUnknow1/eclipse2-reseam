package io.github.somilkhan.instaeclipse2.mods.alerts;

/** Pure logic of the ghost status icon (unit tested). */
public final class GhostStatus {
    private GhostStatus() {}

    /**
     * @param on       each ghost option's current state
     * @param inQuick  whether that option is part of the quick toggle (same order as {@code on})
     * @param quickOnly only count options that are part of the quick toggle
     * @return true if the icon shows ghost mode as on
     */
    public static boolean active(boolean[] on, boolean[] inQuick, boolean quickOnly) {
        for (int i = 0; i < on.length; i++) {
            if (!on[i]) continue;
            if (!quickOnly || (i < inQuick.length && inQuick[i])) return true;
        }
        return false;
    }
}
