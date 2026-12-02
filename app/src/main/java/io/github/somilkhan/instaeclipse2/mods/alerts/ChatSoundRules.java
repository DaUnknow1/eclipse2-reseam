package io.github.somilkhan.instaeclipse2.mods.alerts;

import java.util.Locale;
import java.util.Map;

/**
 * Pure logic of per-chat notification sounds (unit tested): which chat a direct-message
 * notification belongs to, and the notification channel id for a chat + sound.
 *
 * <p>A notification is matched to a chat first by id (the thread id appears in the notification
 * tag, shortcut id, group key or an extras value), then, only for Instagram's DM channel, by the
 * chat name shown as the notification title. Ids are never guessed from partial numbers.
 */
public final class ChatSoundRules {
    private ChatSoundRules() {}

    public static final String CHANNEL_PREFIX = "eclipse_chat_";
    public static final String SILENT = "silent";

    /** Instagram's direct-message notification channels ("ig_direct", "ig_direct_*"). */
    public static boolean isDirectChannel(String channelId) {
        return channelId != null && (channelId.equals("ig_direct") || channelId.startsWith("ig_direct_"))
                && !channelId.equals("ig_direct_video_chat");
    }

    /** Thread id whose id occurs as a token in {@code haystacks}, else null. */
    public static String matchById(Iterable<String> threadIds, Iterable<String> haystacks) {
        for (String id : threadIds) {
            if (id == null || id.length() < 6) continue;
            for (String h : haystacks) if (containsToken(h, id)) return id;
        }
        return null;
    }

    /** Thread id whose stored chat name equals one of {@code titles} (case-insensitive), else null. */
    public static String matchByName(Map<String, String> namesById, Iterable<String> titles) {
        for (Map.Entry<String, String> e : namesById.entrySet()) {
            String name = norm(e.getValue());
            if (name.isEmpty()) continue;
            for (String t : titles) if (name.equals(norm(t))) return e.getKey();
        }
        return null;
    }

    /** {@code id} occurs in {@code h} not glued to other letters or digits. */
    static boolean containsToken(String h, String id) {
        if (h == null) return false;
        int from = 0;
        while (true) {
            int i = h.indexOf(id, from);
            if (i < 0) return false;
            int end = i + id.length();
            boolean leftOk = i == 0 || !Character.isLetterOrDigit(h.charAt(i - 1));
            boolean rightOk = end == h.length() || !Character.isLetterOrDigit(h.charAt(end));
            if (leftOk && rightOk) return true;
            from = i + 1;
        }
    }

    static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    /** Channel id for a chat and sound; a new sound gets a new id because Android channels keep their sound. */
    public static String channelId(String threadId, String soundUri) {
        String sound = soundUri == null || soundUri.isEmpty() ? SILENT : soundUri;
        return CHANNEL_PREFIX + threadId + "_" + Integer.toHexString(sound.hashCode());
    }

    /** True if {@code channelId} is one of this chat's channels (any sound). */
    public static boolean isChannelOf(String channelId, String threadId) {
        return channelId != null && channelId.startsWith(CHANNEL_PREFIX + threadId + "_");
    }
}
