package io.github.somilkhan.instaeclipse2.mods.alerts;

/** Pure logic of the "new unsent message" notification text (unit tested). */
public final class UnsentNotice {
    private UnsentNotice() {}

    public static final int MAX_PREVIEW = 120;

    /** Notification title: the chat name, or {@code fallback} when it is unknown. */
    public static String title(String chat, String fallback) {
        return chat == null || chat.trim().isEmpty() ? fallback : chat.trim();
    }

    /** Body: the message (one line, capped) when previews are on, else {@code hidden}. */
    public static String body(String text, boolean preview, String hidden) {
        if (!preview || text == null || text.trim().isEmpty()) return hidden;
        String one = text.replaceAll("\\s+", " ").trim();
        return one.length() <= MAX_PREVIEW ? one : one.substring(0, MAX_PREVIEW - 1) + "\u2026";
    }

    /** Stable per-chat notification id, so new entries of one chat replace each other. */
    public static int id(String thread) {
        return 0x45A10000 ^ (thread == null ? 0 : thread.hashCode() & 0xFFFF);
    }
}
