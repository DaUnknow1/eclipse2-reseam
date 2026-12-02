package io.github.somilkhan.instaeclipse2.mods.history;

/** Instagram links that reopen a History entry inside Instagram. */
public final class HistoryLinks {
    private HistoryLinks() {}

    /** Primary link (Instagram deep link where one exists), or null when the entry has no id. */
    public static String primary(HistoryStore.Item it) {
        if (it == null) return null;
        switch (it.type) {
            case HistoryType.POST:
            case HistoryType.REEL:
                if (numeric(it.itemId)) return "instagram://media?id=" + it.itemId;
                return web(it);
            case HistoryType.PROFILE:
                if (notEmpty(it.owner)) return "instagram://user?username=" + it.owner;
                return null;
            default:
                return web(it);
        }
    }

    /** instagram.com link (Instagram opens these too when the intent targets its package). */
    public static String web(HistoryStore.Item it) {
        if (it == null) return null;
        switch (it.type) {
            case HistoryType.POST:
                return notEmpty(it.code) ? "https://www.instagram.com/p/" + it.code + "/" : null;
            case HistoryType.REEL:
                return notEmpty(it.code) ? "https://www.instagram.com/reel/" + it.code + "/" : null;
            case HistoryType.STORY:
                if (!notEmpty(it.owner)) return null;
                return "https://www.instagram.com/stories/" + it.owner + "/" + (numeric(it.itemId) ? it.itemId + "/" : "");
            case HistoryType.HIGHLIGHT: {
                String id = it.itemId != null && it.itemId.startsWith("highlight:") ? it.itemId.substring(10) : it.itemId;
                return numeric(id) ? "https://www.instagram.com/stories/highlights/" + id + "/" : null;
            }
            case HistoryType.PROFILE:
                return notEmpty(it.owner) ? "https://www.instagram.com/" + it.owner + "/" : null;
            default:
                return null;
        }
    }

    static boolean numeric(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }

    private static boolean notEmpty(String s) { return s != null && !s.isEmpty(); }
}
