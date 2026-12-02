package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * conversation_sounds: a chosen sound per chat. Each chat with a custom sound gets its own Android
 * notification channel ("Eclipse chat sounds" group); DM notifications of that chat are moved onto
 * it just before Instagram posts them (NotificationManager.notify, see {@link NotificationRouter}).
 */
final class ChatSounds {
    static final String STATUS = "ConversationSounds";
    static final String KEY = "conversation_sounds";
    private static final String GROUP = "eclipse_chat_sounds";
    private static volatile boolean observed;

    private ChatSounds() {}

    /** The notification with its channel switched to the chat's channel, or null to keep it. */
    static Notification route(Context ctx, Notification n, String tag) {
        if (!FeatureCatalog.on(KEY) || n == null) return null;
        String channel = n.getChannelId();
        Map<String, String> chats = AlertsStore.soundChats();
        if (chats.isEmpty()) return null;
        boolean direct = ChatSoundRules.isDirectChannel(channel);
        List<String> ids = new ArrayList<>();
        ids.add(tag);
        ids.add(n.getShortcutId());
        ids.add(n.getGroup());
        ids.add(n.getSortKey());
        Bundle extras = n.extras;
        List<String> titles = new ArrayList<>();
        if (extras != null) {
            for (String k : extras.keySet()) {
                Object v = extras.get(k);
                if (v instanceof CharSequence || v instanceof Number) ids.add(String.valueOf(v));
            }
            titles.add(str(extras.getCharSequence(Notification.EXTRA_TITLE)));
            titles.add(str(extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)));
        }
        String thread = ChatSoundRules.matchById(chats.keySet(), ids);
        if (thread == null && direct) thread = ChatSoundRules.matchByName(chats, titles);
        if (thread == null || (!direct && !ChatSoundRules.isChannelOf(channel, thread) && !hasThreadTag(tag, thread))) return null;
        String uri = AlertsStore.sound(thread);
        if (uri == null) return null;
        String target = ensureChannel(ctx, thread, chats.get(thread), uri, channel);
        if (target == null || target.equals(channel)) return null;
        Notification out = withChannel(ctx, n, target);
        if (out != null && !observed) {
            observed = true;
            FeatureStatusTracker.setRuntimeObserved(STATUS);
            ModuleLog.line("(IE|ChatSounds) DM notification moved to its chat channel");
        }
        return out;
    }

    private static boolean hasThreadTag(String tag, String thread) {
        return tag != null && ChatSoundRules.containsToken(tag, thread);
    }

    static String ensureChannel(Context ctx, String thread, String name, String uri, String copyFrom) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return null;
        String id = ChatSoundRules.channelId(thread, uri);
        if (nm.getNotificationChannel(id) != null) return id;
        try {
            nm.createNotificationChannelGroup(new NotificationChannelGroup(GROUP, I18n.t(ctx, R.string.alerts_channel_group)));
            String label = name == null || name.isEmpty() ? thread : name;
            NotificationChannel base = copyFrom == null ? null : nm.getNotificationChannel(copyFrom);
            NotificationChannel ch = new NotificationChannel(id, label, NotificationManager.IMPORTANCE_HIGH);
            ch.setGroup(GROUP);
            ch.setDescription(I18n.t(ctx, R.string.alerts_channel_chat_desc));
            if (uri.isEmpty()) {
                ch.setSound(null, null);
                ch.enableVibration(false);
            } else {
                ch.setSound(Uri.parse(uri), new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                ch.enableVibration(base == null || base.shouldVibrate());
            }
            if (base != null) {
                ch.setShowBadge(base.canShowBadge());
                ch.enableLights(base.shouldShowLights());
                ch.setLockscreenVisibility(base.getLockscreenVisibility());
            }
            nm.createNotificationChannel(ch);
            return id;
        } catch (Throwable t) {
            ModuleLog.line("(IE|ChatSounds) channel create failed: " + t.getClass().getSimpleName());
            return null;
        }
    }

    /** Drops this chat's channels that no longer match its sound (Android keeps a channel's sound). */
    static void forgetOldChannels(Context ctx, String thread, String uri) {
        try {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm == null) return;
            String keep = uri == null ? null : ChatSoundRules.channelId(thread, uri);
            for (NotificationChannel ch : nm.getNotificationChannels()) {
                if (ChatSoundRules.isChannelOf(ch.getId(), thread) && !ch.getId().equals(keep))
                    nm.deleteNotificationChannel(ch.getId());
            }
        } catch (Throwable ignored) {}
    }

    static Notification withChannel(Context ctx, Notification n, String channel) {
        try {
            return Notification.Builder.recoverBuilder(ctx, n).setChannelId(channel).build();
        } catch (Throwable t) {
            try {
                java.lang.reflect.Field f = Notification.class.getDeclaredField("mChannelId");
                f.setAccessible(true);
                f.set(n, channel);
                return n;
            } catch (Throwable ignored) { return null; }
        }
    }

    private static String str(CharSequence c) { return c == null ? null : c.toString(); }
}
