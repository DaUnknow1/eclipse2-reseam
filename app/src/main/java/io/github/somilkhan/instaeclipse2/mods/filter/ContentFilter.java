package io.github.somilkhan.instaeclipse2.mods.filter;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

import io.github.somilkhan.instaeclipse2.utils.core.MediaFields;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;

/**
 * Feed content filters: hide posts by account, by caption words, AI-labeled posts and paid
 * partnerships. Applied where {@code HideSuggestedFeedItemsHook} parses each feed unit, so a hidden
 * post never reaches the feed adapter (no blank gap, no impression).
 *
 * <p>Account entries match the username case-insensitively, with or without a leading "@". Word
 * entries match whole words of the caption, ignoring case and accents; an entry with a space is
 * matched as a phrase. A "#tag" entry matches that hashtag.
 */
public final class ContentFilter {
    private ContentFilter() {}

    public static final String K_ACCOUNTS_ON = "hide_chosen_accounts";
    public static final String K_ACCOUNTS = "content_filter_accounts";
    public static final String K_WORDS_ON = "hide_caption_words";
    public static final String K_WORDS = "content_filter_words";
    public static final String K_AI = "hide_ai_labeled";
    public static final String K_PAID = "hide_paid_partnerships";

    /** True when any filter is on (cheap check before reading the media). */
    public static boolean active() {
        return FeatureCatalog.on(K_ACCOUNTS_ON) || FeatureCatalog.on(K_WORDS_ON)
                || FeatureCatalog.on(K_AI) || FeatureCatalog.on(K_PAID);
    }

    /** Reads the media and decides. */
    public static boolean hides(Object media) {
        if (media == null || !active()) return false;
        boolean h = decide(
                FeatureCatalog.on(K_ACCOUNTS_ON) ? FeatureCatalog.lines(K_ACCOUNTS) : null,
                FeatureCatalog.on(K_WORDS_ON) ? FeatureCatalog.lines(K_WORDS) : null,
                FeatureCatalog.on(K_AI), FeatureCatalog.on(K_PAID),
                MediaFields.authorName(media),
                FeatureCatalog.on(K_WORDS_ON) ? MediaFields.caption(media) : null,
                FeatureCatalog.on(K_AI) && MediaFields.aiLabeled(media),
                FeatureCatalog.on(K_PAID) && MediaFields.paidPartnership(media));
        if (h) FeatureStatusTracker.setHooked("ContentFilter");
        return h;
    }

    /** Pure decision; {@code accounts}/{@code words} null when that filter is off. */
    public static boolean decide(List<String> accounts, List<String> words, boolean hideAi, boolean hidePaid,
                                 String username, String caption, boolean aiLabeled, boolean paid) {
        if (hideAi && aiLabeled) return true;
        if (hidePaid && paid) return true;
        if (accounts != null && username != null) {
            String u = normUser(username);
            for (String a : accounts) if (!a.isEmpty() && normUser(a).equals(u)) return true;
        }
        if (words != null && caption != null && !caption.isEmpty()) {
            String c = " " + normText(caption) + " ";
            for (String w : words) {
                String n = normText(w);
                if (n.isEmpty()) continue;
                if (c.contains(" " + n + " ")) return true;
            }
        }
        return false;
    }

    static String normUser(String s) {
        String t = s.trim().toLowerCase(Locale.ROOT);
        if (t.startsWith("@")) t = t.substring(1);
        if (t.startsWith("https://www.instagram.com/")) t = t.substring(26);
        if (t.endsWith("/")) t = t.substring(0, t.length() - 1);
        return t;
    }

    /** Lower-case, accents removed, every non letter/digit/'#' becomes a space, spaces collapsed. */
    static String normText(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        t = t.toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder(t.length());
        boolean space = true;
        for (int i = 0; i < t.length(); ) {
            int cp = t.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp) || cp == '#' || cp == '_') {
                b.appendCodePoint(cp);
                space = false;
            } else if (!space) {
                b.append(' ');
                space = true;
            }
        }
        int n = b.length();
        if (n > 0 && b.charAt(n - 1) == ' ') b.setLength(n - 1);
        return b.toString();
    }
}
