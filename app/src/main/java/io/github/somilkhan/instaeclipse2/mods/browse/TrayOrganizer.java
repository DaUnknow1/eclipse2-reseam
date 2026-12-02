package io.github.somilkhan.instaeclipse2.mods.browse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Story organizer: orders and filters the story tray. Pure, unit-tested; the hook (StoryOrganizer)
 * maps each tray response item to an {@link Item}.
 */
public final class TrayOrganizer {
    private TrayOrganizer() {}

    /** Account order (story_organizer_order). */
    public static final int ORDER_INSTAGRAM = 0, ORDER_NEWEST = 1, ORDER_OLDEST = 2, ORDER_AZ = 3, ORDER_MOST = 4;
    /** Viewed / muted accounts (story_organizer_seen, story_organizer_muted). */
    public static final int KEEP = 0, LAST = 1, HIDE = 2;

    public static final class Item {
        public final Object ref;
        public final String user;
        /** newest story, epoch seconds (0 = unknown) */
        public final long latest;
        /** last seen story, epoch seconds (0 = none) */
        public final long seen;
        public final boolean muted, closeFriends;
        public final int count;
        public final String type;

        public Item(Object ref, String user, long latest, long seen, boolean muted, boolean closeFriends, int count, String type) {
            this.ref = ref;
            this.user = user;
            this.latest = latest;
            this.seen = seen;
            this.muted = muted;
            this.closeFriends = closeFriends;
            this.count = count;
            this.type = type;
        }

        public boolean unseen() { return latest > 0 && latest > seen; }
    }

    public static final class Options {
        public int order, seen, muted, hours;
        public boolean friendsFirst, continuous;

        public boolean isNoop() {
            return order == ORDER_INSTAGRAM && seen == KEEP && muted == KEEP && hours <= 0 && !friendsFirst && !continuous;
        }
    }

    /** Tray cards that interrupt playback between accounts (ads, suggestions, prompts). */
    public static boolean isInterruption(String type) {
        if (type == null) return false;
        String t = type.toLowerCase(Locale.ROOT);
        return t.contains("ad") && t.contains("reel") && t.startsWith("ad")
                || t.contains("netego") || t.contains("suggest") || t.contains("nux") || t.contains("promo");
    }

    public static List<Item> organize(List<Item> in, Options o, long nowSec) {
        List<Item> kept = new ArrayList<>(in.size());
        for (Item it : in) {
            if (o.continuous && isInterruption(it.type)) continue;
            if (o.seen == HIDE && !it.unseen() && it.latest > 0) continue;
            if (o.muted == HIDE && it.muted) continue;
            if (o.hours > 0 && it.latest > 0 && nowSec - it.latest > o.hours * 3600L) continue;
            kept.add(it);
        }
        final List<Item> original = in;
        Comparator<Item> byOrder;
        switch (o.order) {
            case ORDER_NEWEST: byOrder = (a, b) -> Long.compare(b.latest, a.latest); break;
            case ORDER_OLDEST: byOrder = (a, b) -> Long.compare(a.latest, b.latest); break;
            case ORDER_AZ: byOrder = (a, b) -> name(a).compareTo(name(b)); break;
            case ORDER_MOST: byOrder = (a, b) -> Integer.compare(b.count, a.count); break;
            default: byOrder = (a, b) -> 0;
        }
        Comparator<Item> c = Comparator.comparingInt((Item it) -> rank(it, o)).thenComparing(byOrder);
        // List.sort is stable: equal items keep Instagram's order.
        List<Item> out = new ArrayList<>(kept);
        Collections.sort(out, c);
        return out;
    }

    private static int rank(Item it, Options o) {
        int r = 0;
        if (o.muted == LAST && it.muted) r += 4;
        if (o.seen == LAST && !it.unseen() && it.latest > 0) r += 2;
        if (o.friendsFirst && !it.closeFriends) r += 1;
        return r;
    }

    private static String name(Item it) {
        return it.user == null ? "\uffff" : it.user.toLowerCase(Locale.ROOT);
    }

    /** Tray label with the story count: "name · 3". */
    public static String countLabel(String label, int count) {
        if (label == null || count <= 0) return label;
        return label + " \u00b7 " + count;
    }
}
