package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;
import android.database.Cursor;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.ghost.CurrentConversation;
import io.github.somilkhan.instaeclipse2.utils.ghost.ThreadNames;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;

/** The chat-options sheet opened from the thread header: pin / unpin and notification sound. */
final class ChatActions {
    private ChatActions() {}

    static void show(Activity a) {
        if (a == null || a.isFinishing()) return;
        CurrentConversation.Snapshot s = CurrentConversation.resolve(a);
        if (s == null) { toast(a, I18n.t(a, R.string.alerts_no_chat)); return; }
        String name = chatName(a, s.threadId);
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (FeatureCatalog.on(PinnedInboxSort.KEY)) {
            boolean pinned = AlertsStore.isPinned(s.accountId, s.threadId);
            labels.add(I18n.t(a, pinned ? R.string.alerts_unpin_chat : R.string.alerts_pin_chat));
            actions.add(() -> {
                if (!CurrentConversation.revalidate(a, s)) { toast(a, I18n.t(a, R.string.alerts_no_chat)); return; }
                if (!AlertsStore.setPinned(s.accountId, s.threadId, name, !pinned)) { toast(a, I18n.t(a, R.string.alerts_save_failed)); return; }
                PinnedInboxSort.refresh(s.accountId);
                toast(a, I18n.t(a, pinned ? R.string.alerts_unpinned : R.string.alerts_pinned));
            });
        }
        if (FeatureCatalog.on(ChatSounds.KEY)) {
            String current = AlertsStore.soundLabel(s.threadId);
            String uri = AlertsStore.sound(s.threadId);
            String label = I18n.t(a, R.string.alerts_sound_row,
                    uri == null ? I18n.t(a, R.string.alerts_sound_default)
                            : uri.isEmpty() ? I18n.t(a, R.string.alerts_sound_silent) : (current == null ? "" : current));
            labels.add(label);
            actions.add(() -> pickSound(a, s.threadId, name));
        }
        if (labels.isEmpty()) return;
        IeDialog d = new IeDialog(a).title(name.isEmpty() ? I18n.t(a, R.string.alerts_chat_options) : name)
                .choices(labels.toArray(new CharSequence[0]), -1, i -> actions.get(i).run());
        d.secondary(I18n.t(a, R.string.alerts_close), null);
        d.show();
    }

    static String chatName(Activity a, String thread) {
        View t = AlertsScreens.find(a, null, "header_title");
        if (t == null) t = AlertsScreens.find(a, null, "thread_title");
        String name = t instanceof TextView ? String.valueOf(((TextView) t).getText()).trim() : "";
        if (name.isEmpty()) {
            String known = ThreadNames.get(thread);
            name = known == null ? "" : known;
        }
        return name;
    }

    /** Ringtone list: Instagram default, Silent, then the device's notification sounds. */
    static void pickSound(Activity a, String thread, String name) {
        List<String> labels = new ArrayList<>();
        List<String> uris = new ArrayList<>();
        labels.add(I18n.t(a, R.string.alerts_sound_default)); uris.add(null);
        labels.add(I18n.t(a, R.string.alerts_sound_silent)); uris.add("");
        try {
            RingtoneManager rm = new RingtoneManager(a);
            rm.setType(RingtoneManager.TYPE_NOTIFICATION);
            Cursor c = rm.getCursor();
            while (c != null && c.moveToNext() && labels.size() < 200) {
                labels.add(c.getString(RingtoneManager.TITLE_COLUMN_INDEX));
                uris.add(rm.getRingtoneUri(c.getPosition()).toString());
            }
        } catch (Throwable ignored) {}
        String current = AlertsStore.sound(thread);
        int checked = 0;
        for (int i = 0; i < uris.size(); i++) {
            String u = uris.get(i);
            if (u == null ? current == null : u.equals(current)) { checked = i; break; }
        }
        IeDialog d = new IeDialog(a).title(I18n.t(a, R.string.alerts_sound_title));
        d.choices(labels.toArray(new CharSequence[0]), checked, i -> {
            String uri = uris.get(i);
            if (!AlertsStore.setSound(thread, name, uri, labels.get(i))) { toast(a, I18n.t(a, R.string.alerts_save_failed)); return; }
            ChatSounds.forgetOldChannels(a, thread, uri);
            if (uri != null && !uri.isEmpty()) preview(a, uri);
            toast(a, I18n.t(a, R.string.alerts_sound_saved, labels.get(i)));
        });
        d.secondary(I18n.t(a, R.string.alerts_close), null);
        d.show();
    }

    private static void preview(Activity a, String uri) {
        try {
            Ringtone r = RingtoneManager.getRingtone(a, Uri.parse(uri));
            if (r == null) return;
            r.play();
            new Handler(Looper.getMainLooper()).postDelayed(r::stop, 2500);
        } catch (Throwable ignored) {}
    }

    static void toast(Activity a, String text) {
        try { Toast.makeText(a, text, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
    }
}
