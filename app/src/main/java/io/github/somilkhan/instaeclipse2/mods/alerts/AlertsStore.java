package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;

/**
 * Local data of the alerts batch, stored inside Instagram's process (never sent anywhere):
 * pinned chats per account and the chosen notification sound per chat.
 */
public final class AlertsStore {
    private AlertsStore() {}

    private static final String FILE = "eclipse_alerts";
    private static final String PINS = "pins_";          // + account -> newline ids
    private static final String SOUND = "sound_";        // + thread -> uri ("" = silent)
    private static final String SOUND_LABEL = "soundl_"; // + thread -> ringtone title
    private static final String NAME = "name_";          // + thread -> chat name
    private static final Map<String, List<String>> pinCache = new HashMap<>();

    static SharedPreferences prefs() {
        Context ctx = AndroidAppHelper.currentApplication();
        return ctx == null ? null : ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static synchronized List<String> pins(String account) {
        String key = account == null ? "" : account;
        List<String> cached = pinCache.get(key);
        if (cached != null) return cached;
        SharedPreferences p = prefs();
        List<String> out = PinnedOrder.unmodifiable(PinnedOrder.parse(p == null ? null : p.getString(PINS + key, null)));
        if (p != null) pinCache.put(key, out);
        return out;
    }

    public static synchronized boolean isPinned(String account, String thread) {
        return thread != null && pins(account).contains(thread);
    }

    public static synchronized boolean setPinned(String account, String thread, String name, boolean pin) {
        SharedPreferences p = prefs();
        if (p == null || thread == null) return false;
        String key = account == null ? "" : account;
        List<String> next = PinnedOrder.toggle(pins(account), thread, pin);
        SharedPreferences.Editor e = p.edit().putString(PINS + key, PinnedOrder.format(next));
        if (name != null && !name.isEmpty()) e.putString(NAME + thread, name);
        boolean ok = e.commit();
        if (ok) pinCache.put(key, PinnedOrder.unmodifiable(next));
        return ok;
    }

    /** Chosen sound uri for a chat; null = Instagram default, "" = silent. */
    public static String sound(String thread) {
        SharedPreferences p = prefs();
        return p == null || thread == null ? null : p.getString(SOUND + thread, null);
    }

    public static String soundLabel(String thread) {
        SharedPreferences p = prefs();
        return p == null || thread == null ? null : p.getString(SOUND_LABEL + thread, null);
    }

    public static String name(String thread) {
        SharedPreferences p = prefs();
        return p == null || thread == null ? null : p.getString(NAME + thread, null);
    }

    public static boolean setSound(String thread, String name, String uri, String label) {
        SharedPreferences p = prefs();
        if (p == null || thread == null) return false;
        SharedPreferences.Editor e = p.edit();
        if (uri == null) e.remove(SOUND + thread).remove(SOUND_LABEL + thread);
        else e.putString(SOUND + thread, uri).putString(SOUND_LABEL + thread, label == null ? "" : label);
        if (name != null && !name.isEmpty()) e.putString(NAME + thread, name);
        return e.commit();
    }

    /** thread id -> chat name for every chat with a custom sound. */
    public static Map<String, String> soundChats() {
        Map<String, String> out = new HashMap<>();
        SharedPreferences p = prefs();
        if (p == null) return out;
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (!e.getKey().startsWith(SOUND)) continue;
            String thread = e.getKey().substring(SOUND.length());
            String n = p.getString(NAME + thread, null);
            out.put(thread, n == null ? "" : n);
        }
        return out;
    }
}
