package io.github.somilkhan.instaeclipse2.mods.browse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Home toolbar editor rules. Pure, unit-tested. */
public final class ToolbarRules {
    private ToolbarRules() {}

    public enum Kind { CREATE, ACTIVITY, MESSAGES, OTHER }

    public static final String EXPLORE = "explore", REELS = "reels", PROFILE = "profile";

    /** Instagram's Home header button, from its id entry name and content description. */
    public static Kind classify(String entryName, String description) {
        String n = entryName == null ? "" : entryName.toLowerCase(Locale.ROOT);
        String d = description == null ? "" : description.toLowerCase(Locale.ROOT);
        if (n.contains("inbox") || n.contains("direct") || d.contains("messenger") || d.contains("direct") || d.contains("messages"))
            return Kind.MESSAGES;
        if (n.contains("news") || n.contains("activity") || n.contains("notification") || n.contains("heart")
                || d.contains("activity") || d.contains("notification") || d.equals("likes"))
            return Kind.ACTIVITY;
        if (n.contains("creation") || n.contains("create") || n.contains("new_post") || n.contains("camera")
                || d.equals("new post") || d.equals("create") || d.contains("new post"))
            return Kind.CREATE;
        return Kind.OTHER;
    }

    /**
     * Shortcut order from the "order" text (one name per line: explore, reels, profile), followed by
     * any enabled shortcut the text doesn't mention, in default order. Unknown names are ignored.
     */
    public static List<String> shortcuts(List<String> orderLines, boolean explore, boolean reels, boolean profile) {
        List<String> out = new ArrayList<>();
        if (orderLines != null) {
            for (String raw : orderLines) {
                String s = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
                if (enabled(s, explore, reels, profile) && !out.contains(s)) out.add(s);
            }
        }
        for (String s : new String[]{EXPLORE, REELS, PROFILE})
            if (enabled(s, explore, reels, profile) && !out.contains(s)) out.add(s);
        return out;
    }

    private static boolean enabled(String s, boolean explore, boolean reels, boolean profile) {
        switch (s) {
            case EXPLORE: return explore;
            case REELS: return reels;
            case PROFILE: return profile;
            default: return false;
        }
    }

    /** Bottom tab id each shortcut taps. */
    public static String tabFor(String shortcut) {
        switch (shortcut) {
            case EXPLORE: return "search_tab";
            case REELS: return "clips_tab";
            case PROFILE: return "profile_tab";
            default: return null;
        }
    }
}
