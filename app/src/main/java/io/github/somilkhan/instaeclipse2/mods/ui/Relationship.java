package io.github.somilkhan.instaeclipse2.mods.ui;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Profile relationship state and its inline label: pure logic, no Android types, so every state
 * and the recycled-view replacement are unit-tested (RelationshipTest).
 *
 * <p>Four states from Instagram's friendship data ({@code following} = you follow them,
 * {@code followed_by} = they follow you):
 * <ul>
 *   <li>{@link State#MUTUAL}: both</li>
 *   <li>{@link State#FOLLOWS_YOU}: they follow you, you don't follow them</li>
 *   <li>{@link State#YOU_FOLLOW}: you follow them, they don't follow back</li>
 *   <li>{@link State#NONE}: neither</li>
 * </ul>
 * {@code followed_by} unknown (own profile, data not loaded) means no label. {@code following}
 * unknown is treated as "not following", which degrades to the previous two-state behaviour.
 */
public final class Relationship {

    public enum State { NONE, YOU_FOLLOW, FOLLOWS_YOU, MUTUAL }

    /** Separator our label starts with; everything from the last one on is ours. */
    public static final String MARK = " · ";

    private Relationship() {}

    public static State of(Boolean following, Boolean followedBy) {
        if (followedBy == null) return null;
        boolean f = following != null && following;
        if (followedBy) return f ? State.MUTUAL : State.FOLLOWS_YOU;
        return f ? State.YOU_FOLLOW : State.NONE;
    }

    private static final Pattern FOLLOWING = Pattern.compile("\"following\"\\s*:\\s*(true|false)");
    private static final Pattern FOLLOWED_BY = Pattern.compile("\"followed_by\"\\s*:\\s*(true|false)");

    /** {@code following} from a friendship JSON body, or null when absent. */
    public static Boolean parseFollowing(String json) { return bool(FOLLOWING, json); }

    /** {@code followed_by} from a friendship JSON body, or null when absent. */
    public static Boolean parseFollowedBy(String json) { return bool(FOLLOWED_BY, json); }

    private static Boolean bool(Pattern p, String json) {
        if (json == null) return null;
        Matcher m = p.matcher(json);
        return m.find() ? Boolean.valueOf(m.group(1)) : null;
    }

    /**
     * {@code text} without a trailing label we added earlier (any state, including labels from
     * older builds listed in {@code knownLabels}). Leaves text that merely contains the
     * separator untouched.
     */
    public static String strip(String text, Iterable<String> knownLabels) {
        if (text == null) return null;
        for (String l : knownLabels) {
            if (l != null && !l.isEmpty() && text.endsWith(MARK + l)) {
                return text.substring(0, text.length() - MARK.length() - l.length());
            }
        }
        return text;
    }

    /** Replace any previous label on {@code text} with {@code label}; idempotent. */
    public static String withLabel(String text, String label, Iterable<String> knownLabels) {
        String base = strip(text, knownLabels);
        return base == null || base.isEmpty() ? label : base + MARK + label;
    }

    /**
     * Label colour with at least 4.5:1 contrast on the profile background. {@code darkBackground}
     * comes from the name view's own text colour (light text = dark background).
     */
    public static int color(State s, boolean darkBackground) {
        switch (s) {
            case MUTUAL: return darkBackground ? 0xFF64D2FF : 0xFF0A58CA;
            case FOLLOWS_YOU: return darkBackground ? 0xFF30D158 : 0xFF1A7F37;
            case YOU_FOLLOW: return darkBackground ? 0xFFFF9F0A : 0xFFA14A00;
            case NONE:
            default: return darkBackground ? 0xFFAEAEB2 : 0xFF636366;
        }
    }

    /** True when an ARGB text colour is light, i.e. drawn on a dark background. */
    public static boolean isLight(int argb) { return luminance(argb) > 0.5; }

    /** WCAG 2.x relative luminance of an opaque ARGB colour. */
    public static double luminance(int argb) {
        double r = channel((argb >> 16) & 0xFF), g = channel((argb >> 8) & 0xFF), b = channel(argb & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /** WCAG 2.x contrast ratio between two opaque colours. */
    public static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double channel(int c) {
        double s = c / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
