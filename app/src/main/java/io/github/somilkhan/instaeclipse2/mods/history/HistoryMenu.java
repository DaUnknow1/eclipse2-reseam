package io.github.somilkhan.instaeclipse2.mods.history;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;

/**
 * In-Instagram menu screen of the History batch: Open history, Space used (history_storage_used),
 * and the clear actions (history_clear_all / _older / _previews / _type) on top of the section's
 * catalog switches.
 */
public final class HistoryMenu {
    private HistoryMenu() {}

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    static final int[] CLEAR_OLDER_DAYS = {1, 7, 30, 90, 365};

    public static void open(Context context, String accent) {
        List<View> top = new ArrayList<>();
        if (!FeatureCatalog.on("history_enabled")) top.add(hint(context, I18n.t(context, R.string.history_off_hint)));
        top.add(DialogUtils.actionRow(context, R.drawable.ic_ui_timer, I18n.t(context, R.string.history_open), accent,
                () -> HistoryLock.open(context)));
        View used = DialogUtils.actionRow(context, R.drawable.ic_ui_timer, I18n.t(context, R.string.history_storage_used,
                "…", 0, 0), accent, () -> {});
        top.add(used);
        refreshUsed(context, used);
        top.add(DialogUtils.actionRow(context, R.drawable.ic_ui_timer, I18n.t(context, R.string.history_clear_older), accent,
                () -> clearOlder(context, used)));
        top.add(DialogUtils.actionRow(context, R.drawable.ic_ui_timer, I18n.t(context, R.string.history_clear_type), accent,
                () -> clearType(context, used)));
        top.add(DialogUtils.actionRow(context, R.drawable.ic_ui_timer, I18n.t(context, R.string.history_clear_previews), accent,
                () -> confirm(context, I18n.t(context, R.string.history_clear_previews_confirm),
                        () -> run(context, used, st -> st.clearPreviews()))));
        top.add(DialogUtils.actionRow(context, R.drawable.ic_ui_timer, I18n.t(context, R.string.history_clear_all), accent,
                () -> HistoryRecorder.io(() -> {
                    HistoryStore st = HistoryRecorder.store();
                    int n = st != null ? st.count(null) : 0;
                    MAIN.post(() -> confirm(context, I18n.t(context, R.string.history_clear_all_confirm, n),
                            () -> run(context, used, HistoryStore::clearAll)));
                })));
        DialogUtils.showCatalogSection(context, FeatureCatalog.S_HISTORY, accent, top.toArray(new View[0]));
    }

    private static View hint(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(new IeDialog(ctx).sub);
        int p = (int) (14 * ctx.getResources().getDisplayMetrics().density);
        tv.setPadding(p, p / 2, p, p / 2);
        tv.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    /** Fills the "Space used" row off the main thread. */
    static void refreshUsed(Context ctx, View row) {
        HistoryRecorder.io(() -> {
            HistoryStore st = HistoryRecorder.store();
            long bytes = st != null ? st.usedBytes() : 0;
            int n = st != null ? st.count(null) : 0;
            int previews = st != null ? st.previewCount() : 0;
            String label = I18n.t(ctx, R.string.history_storage_used, Formatter.formatShortFileSize(ctx, bytes), n, previews);
            MAIN.post(() -> setLabel(row, label));
        });
    }

    /** Replaces the label text of an action row (its first TextView). */
    static boolean setLabel(View v, String label) {
        if (v instanceof TextView tv) { tv.setText(label); return true; }
        if (v instanceof ViewGroup g)
            for (int i = 0; i < g.getChildCount(); i++) if (setLabel(g.getChildAt(i), label)) return true;
        return false;
    }

    interface Op { int apply(HistoryStore st); }

    private static void run(Context ctx, View used, Op op) {
        HistoryRecorder.io(() -> {
            HistoryStore st = HistoryRecorder.store();
            int n = st != null ? op.apply(st) : 0;
            MAIN.post(() -> Toast.makeText(ctx, I18n.t(ctx, R.string.history_deleted_n, n), Toast.LENGTH_SHORT).show());
            refreshUsed(ctx, used);
        });
    }

    private static void confirm(Context ctx, String message, Runnable onYes) {
        IeDialog d = new IeDialog(ctx).message(message);
        d.primary(I18n.t(ctx, R.string.history_delete), onYes);
        d.secondary(I18n.t(ctx, R.string.history_cancel), () -> {});
        d.show();
    }

    private static void clearOlder(Context ctx, View used) {
        int[] labels = {R.string.history_days_1, R.string.history_days_7, R.string.history_days_30, R.string.history_days_90, R.string.history_days_365};
        CharSequence[] names = new CharSequence[labels.length];
        for (int i = 0; i < labels.length; i++) names[i] = I18n.t(ctx, labels[i]);
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.history_clear_older));
        d.choices(names, -1, which -> {
            d.dismiss();
            long cutoff = olderCutoff(System.currentTimeMillis(), CLEAR_OLDER_DAYS[which]);
            run(ctx, used, st -> st.clearOlder(cutoff));
        });
        d.show();
    }

    static long olderCutoff(long now, int days) {
        return now - days * HistorySettings.DAY_MS;
    }

    private static void clearType(Context ctx, View used) {
        int[] labels = {R.string.history_tab_post, R.string.history_tab_reel, R.string.history_tab_story, R.string.history_tab_highlight, R.string.history_tab_profile};
        CharSequence[] names = new CharSequence[labels.length];
        for (int i = 0; i < labels.length; i++) names[i] = I18n.t(ctx, labels[i]);
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.history_clear_type));
        d.choices(names, -1, which -> {
            d.dismiss();
            String type = HistoryType.ALL[which];
            confirm(ctx, I18n.t(ctx, R.string.history_clear_type) + " " + names[which], () -> run(ctx, used, st -> st.clearType(type)));
        });
        d.show();
    }
}
