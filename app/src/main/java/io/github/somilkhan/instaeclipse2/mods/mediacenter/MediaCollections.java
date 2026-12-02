package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.EditText;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongConsumer;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * "Save downloads into collections": after each save Instagram files the new item into a
 * collection — asking (one prompt per burst of saves, e.g. a whole carousel), into the default
 * collection, or into the last one used. Also hosts the create/rename/delete/move dialogs.
 */
final class MediaCollections {
    private MediaCollections() {}

    static final int MODE_ASK = 0, MODE_DEFAULT = 1, MODE_LAST = 2;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<Long> PENDING = new ArrayList<>();
    private static boolean scheduled;

    /** Pure: which collection a save goes to without asking, or 0 to ask. */
    static long autoTarget(int mode, long defaultId, long lastId) {
        if (mode == MODE_DEFAULT && defaultId > 0) return defaultId;
        if (mode == MODE_LAST && lastId > 0) return lastId;
        return 0;
    }

    static long lastUsed(MediaIndex index) {
        try { String v = index.meta("last_collection"); return v == null ? 0 : Long.parseLong(v); }
        catch (NumberFormatException e) { return 0; }
    }

    static void onSaved(Context ctx, long itemId) {
        if (itemId <= 0 || !FeatureCatalog.on(MediaCenterSink.KEY_COLLECTIONS)) return;
        MediaIndex index = MediaIndex.get(ctx);
        long target = autoTarget(FeatureCatalog.num(MediaCenterSink.KEY_COLLECTION_MODE),
                index.defaultCollection(), lastUsed(index));
        if (target > 0 && exists(index, target)) { index.addToCollection(target, itemId); return; }
        synchronized (PENDING) {
            PENDING.add(itemId);
            if (scheduled) return;
            scheduled = true;
        }
        // Collect a burst (carousel "download all") into one prompt.
        MAIN.postDelayed(MediaCollections::promptPending, 900);
    }

    private static boolean exists(MediaIndex index, long id) {
        for (MediaIndex.Collection c : index.collections()) if (c.id == id) return true;
        return false;
    }

    private static void promptPending() {
        List<Long> ids;
        synchronized (PENDING) { ids = new ArrayList<>(PENDING); PENDING.clear(); scheduled = false; }
        Activity a = UIHookManager.getCurrentActivity();
        if (a == null || a.isFinishing() || ids.isEmpty()) return;
        pick(a, I18n.t(a, R.string.mediacenter_save_to_title, ids.size()), 0, id -> {
            MediaIndex index = MediaIndex.get(a);
            index.move(ids, 0, id);
            index.setMeta("last_collection", String.valueOf(id));
            IeToast.makeText(a, I18n.t(a, R.string.mediacenter_saved_to, nameOf(index, id)), Toast.LENGTH_SHORT).show();
        });
    }

    static String nameOf(MediaIndex index, long id) {
        for (MediaIndex.Collection c : index.collections()) if (c.id == id) return c.name;
        return "";
    }

    /** Collection chooser with a "New collection" row; {@code exclude} is hidden (move source). */
    static void pick(Context ctx, CharSequence title, long exclude, LongConsumer onPick) {
        MediaIndex index = MediaIndex.get(ctx);
        List<MediaIndex.Collection> all = new ArrayList<>();
        for (MediaIndex.Collection c : index.collections()) if (c.id != exclude) all.add(c);
        CharSequence[] labels = new CharSequence[all.size() + 1];
        for (int i = 0; i < all.size(); i++)
            labels[i] = all.get(i).name + "  ·  " + all.get(i).count;
        labels[all.size()] = I18n.t(ctx, R.string.mediacenter_new_collection);
        IeDialog d = new IeDialog(ctx).title(title);
        d.choices(labels, -1, which -> {
            d.dismiss();
            if (which < all.size()) onPick.accept(all.get(which).id);
            else create(ctx, onPick);
        });
        d.secondary(I18n.t(ctx, R.string.mediacenter_skip), null);
        d.show();
    }

    static void create(Context ctx, LongConsumer onCreated) {
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.mediacenter_new_collection));
        EditText name = d.input(I18n.t(ctx, R.string.mediacenter_collection_name));
        d.secondary(I18n.t(ctx, R.string.mediacenter_cancel), null);
        d.primary(I18n.t(ctx, R.string.mediacenter_create), () -> {
            long id = MediaIndex.get(ctx).createCollection(name.getText().toString());
            if (id <= 0) { IeToast.makeText(ctx, I18n.t(ctx, R.string.mediacenter_name_invalid), Toast.LENGTH_SHORT).show(); return; }
            if (onCreated != null) onCreated.accept(id);
        });
        d.show();
    }

    static void rename(Context ctx, MediaIndex.Collection c, Runnable done) {
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.mediacenter_rename));
        EditText name = d.input(I18n.t(ctx, R.string.mediacenter_collection_name));
        name.setText(c.name);
        d.secondary(I18n.t(ctx, R.string.mediacenter_cancel), null);
        d.primary(I18n.t(ctx, R.string.mediacenter_rename), () -> {
            if (!MediaIndex.get(ctx).renameCollection(c.id, name.getText().toString()))
                IeToast.makeText(ctx, I18n.t(ctx, R.string.mediacenter_name_invalid), Toast.LENGTH_SHORT).show();
            if (done != null) done.run();
        });
        d.show();
    }

    static void delete(Context ctx, MediaIndex.Collection c, Runnable done) {
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.mediacenter_delete_collection))
                .message(I18n.t(ctx, R.string.mediacenter_delete_collection_msg, c.name));
        d.secondary(I18n.t(ctx, R.string.mediacenter_cancel), null);
        d.primary(I18n.t(ctx, R.string.mediacenter_delete), () -> {
            MediaIndex.get(ctx).deleteCollection(c.id);
            if (done != null) done.run();
        });
        d.show();
    }

    /** Collections manager: create, rename, delete, set default, open. */
    static void manage(Context ctx, Runnable changed) {
        MediaIndex index = MediaIndex.get(ctx);
        List<MediaIndex.Collection> all = index.collections();
        long def = index.defaultCollection();
        CharSequence[] labels = new CharSequence[all.size() + 1];
        for (int i = 0; i < all.size(); i++) {
            MediaIndex.Collection c = all.get(i);
            labels[i] = c.name + "  ·  " + c.count + (c.id == def ? "  ★" : "");
        }
        labels[all.size()] = I18n.t(ctx, R.string.mediacenter_new_collection);
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.mediacenter_manage_collections));
        if (all.isEmpty()) d.message(I18n.t(ctx, R.string.mediacenter_no_collections));
        Runnable again = () -> { if (changed != null) changed.run(); manage(ctx, changed); };
        d.choices(labels, -1, which -> {
            d.dismiss();
            if (which == all.size()) { create(ctx, id -> again.run()); return; }
            MediaIndex.Collection c = all.get(which);
            CharSequence[] acts = {
                    I18n.t(ctx, R.string.mediacenter_open_collection),
                    I18n.t(ctx, R.string.mediacenter_rename),
                    I18n.t(ctx, c.id == def ? R.string.mediacenter_unset_default : R.string.mediacenter_set_default),
                    I18n.t(ctx, R.string.mediacenter_delete_collection)};
            IeDialog a = new IeDialog(ctx).title(c.name);
            a.choices(acts, -1, act -> {
                a.dismiss();
                switch (act) {
                    case 0: MediaCenterScreen.show(ctx, c.id); break;
                    case 1: rename(ctx, c, again); break;
                    case 2: index.setDefaultCollection(c.id == def ? 0 : c.id); again.run(); break;
                    default: delete(ctx, c, again); break;
                }
            });
            a.show();
        });
        d.show();
    }
}
