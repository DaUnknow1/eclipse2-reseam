package io.github.somilkhan.instaeclipse2.mods.browse;

import java.util.Locale;

/**
 * Account suggestions per screen (hide_discover_*). Pure rules, unit-tested:
 * <ul>
 *   <li>{@link #isSuggestionPath}: the people-suggestion endpoints (the same family the existing
 *       "Disable discover people" drops everywhere: discover/ayml, discover/chaining, plus the
 *       suggested-user and account-recommendation endpoints);</li>
 *   <li>{@link #isSuggestionView}: resource entry names of suggestion units (netego carousels,
 *       "suggested for you" rows, similar-accounts containers);</li>
 *   <li>{@link #wanted}: whether the user hid suggestions on that screen.</li>
 * </ul>
 */
public final class DiscoverRules {
    private DiscoverRules() {}

    static final String[] PATHS = {
            "/discover/ayml/", "discover/chaining/", "/discover/aysf/", "/discover/dismiss_suggestion",
            "/fbsearch/accounts_recs/", "/fbsearch/suggested_users", "/friendships/suggested",
            "suggested_users/", "/discover/suggested_", "/direct_v2/suggested", "recommended_accounts"
    };

    static final String[] VIEW_WORDS = {
            "netego", "suggested_user", "suggested_account", "suggested_follow", "suggestion_carousel",
            "suggestions_header", "ayml", "aymf", "aysf", "recommended_user", "recommended_account",
            "follow_suggestion", "people_suggestion", "similar_accounts", "discover_people", "su_carousel"
    };

    public static boolean isSuggestionPath(String path) {
        if (path == null || path.isEmpty()) return false;
        String p = path.toLowerCase(Locale.ROOT);
        for (String s : PATHS) if (p.contains(s)) return true;
        return false;
    }

    public static boolean isSuggestionView(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String n = entryName.toLowerCase(Locale.ROOT);
        for (String w : VIEW_WORDS) if (n.contains(w)) return true;
        return false;
    }

    /** True when the user hid account suggestions on {@code s}. */
    public static boolean wanted(Surface s, boolean inbox, boolean news, boolean reels, boolean search, boolean stories) {
        if (s == null) return false;
        switch (s) {
            case INBOX: return inbox;
            case NEWS: return news;
            case REELS: return reels;
            case SEARCH: return search;
            case STORIES: return stories;
            default: return false;
        }
    }

    static boolean wantedNow() {
        return wanted(SurfaceTracker.current(), Keys.on(Keys.DISCOVER_INBOX), Keys.on(Keys.DISCOVER_NEWS),
                Keys.on(Keys.DISCOVER_REELS), Keys.on(Keys.DISCOVER_SEARCH), Keys.on(Keys.DISCOVER_STORIES));
    }

    /**
     * Called by the shared network interceptor (mods/network/IGNetworkInterceptor) for every request:
     * true drops a suggestion request made while a screen with hidden suggestions is open.
     */
    public static boolean dropNow(String path) {
        try {
            if (!isSuggestionPath(path) || !wantedNow()) return false;
            io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker.setRuntimeObserved("HideDiscoverSurfaces");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
