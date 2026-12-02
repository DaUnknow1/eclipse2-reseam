package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * Full-screen Media Center inside Instagram: every file Eclipse downloaded, as a thumbnail grid
 * with type filter, search, account folders, collections, multi-select, and per-item open, share,
 * delete, open original post, and add/move to collection. Styled with the {@link IeDialog} palette.
 */
final class MediaCenterScreen {

    private static final int SCOPE_ALL = 0, SCOPE_ACCOUNTS = 1, SCOPE_COLLECTIONS = 2;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static volatile boolean scannedThisSession;

    private final Context ctx;
    private final IeDialog pal;
    private final Dialog dialog;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final TextView title, subtitle, empty, selBar;
    private final LinearLayout scopeRow, kindRow, selActions;
    private final GridView grid;
    private final EditText search;

    private int scope;
    private int kind;
    private String owner;          // drilled-in account, or null
    private long collection;       // drilled-in collection, or 0
    private List<MediaIndex.Item> all = new ArrayList<>();
    private List<Object> shown = new ArrayList<>();
    private final Set<Long> selected = new LinkedHashSet<>();
    private boolean selecting;

    static void show(Context ctx) { show(ctx, 0); }

    static void show(Context ctx, long collectionId) {
        if (!FeatureCatalog.on(MediaCenterSink.KEY_CENTER)) {
            IeToast.makeText(ctx, I18n.t(ctx, R.string.mediacenter_turn_on), Toast.LENGTH_LONG).show();
            return;
        }
        MediaCenterScreen s = new MediaCenterScreen(ctx);
        if (collectionId > 0) { s.scope = SCOPE_COLLECTIONS; s.collection = collectionId; }
        s.open();
    }

    private MediaCenterScreen(Context c) {
        pal = new IeDialog(c);
        ctx = pal.ctx;
        scope = FeatureCatalog.on(MediaCenterSink.KEY_BY_ACCOUNT) ? SCOPE_ACCOUNTS : SCOPE_ALL;
        dialog = new Dialog(ctx, android.R.style.Theme_DeviceDefault_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(pal.bg);
        root.setFitsSystemWindows(true);

        LinearLayout header = new LinearLayout(ctx);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(pal.dp(8), pal.dp(10), pal.dp(8), pal.dp(4));
        TextView back = iconButton("←", v -> onBack());
        header.addView(back);
        LinearLayout titles = new LinearLayout(ctx);
        titles.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(ctx);
        title.setTextColor(pal.text);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        subtitle = new TextView(ctx);
        subtitle.setTextColor(pal.sub);
        subtitle.setTextSize(13);
        subtitle.setSingleLine(true);
        titles.addView(title);
        titles.addView(subtitle);
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        header.addView(iconButton("⟳", v -> reload(true)));
        header.addView(iconButton("☰", v -> MediaCollections.manage(ctx, () -> reload(false))));
        header.addView(iconButton("✕", v -> dialog.dismiss()));
        root.addView(header);

        search = new EditText(ctx);
        search.setHint(I18n.t(ctx, R.string.mediacenter_search_hint));
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(pal.text);
        search.setHintTextColor(pal.sub);
        search.setBackground(pal.round(pal.field, 14));
        search.setPadding(pal.dp(14), pal.dp(10), pal.dp(14), pal.dp(10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(pal.dp(12), pal.dp(6), pal.dp(12), pal.dp(4));
        root.addView(search, slp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { render(); }
        });

        scopeRow = chipRow(root);
        kindRow = chipRow(root);

        FrameLayout body = new FrameLayout(ctx);
        grid = new GridView(ctx);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(pal.dp(2));
        grid.setVerticalSpacing(pal.dp(2));
        grid.setPadding(pal.dp(2), pal.dp(4), pal.dp(2), pal.dp(2));
        grid.setClipToPadding(false);
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        body.addView(grid, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        empty = new TextView(ctx);
        empty.setTextColor(pal.sub);
        empty.setTextSize(15);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(pal.dp(32), 0, pal.dp(32), 0);
        body.addView(empty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout bar = new LinearLayout(ctx);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(pal.dp(14), pal.dp(8), pal.dp(8), pal.dp(8));
        bar.setBackgroundColor(pal.field);
        selBar = new TextView(ctx);
        selBar.setTextColor(pal.text);
        selBar.setTextSize(15);
        selBar.setTypeface(Typeface.DEFAULT_BOLD);
        bar.addView(selBar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        selActions = bar;
        bar.addView(textButton(I18n.t(ctx, R.string.mediacenter_share), v -> shareSelected()));
        bar.addView(textButton(I18n.t(ctx, R.string.mediacenter_add_to_collection), v -> collectSelected()));
        bar.addView(textButton(I18n.t(ctx, R.string.mediacenter_delete), v -> deleteSelected()));
        bar.setVisibility(View.GONE);
        root.addView(bar);

        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, pos, id) -> onTap(shown.get(pos)));
        grid.setOnItemLongClickListener((p, v, pos, id) -> {
            Object o = shown.get(pos);
            if (o instanceof MediaIndex.Item i) { selecting = true; toggle(i); return true; }
            if (o instanceof MediaIndex.Collection col) { collectionActions(col); return true; }
            return false;
        });
        dialog.setContentView(root);
        dialog.setOnKeyListener((d, code, ev) -> {
            if (code == android.view.KeyEvent.KEYCODE_BACK && ev.getAction() == android.view.KeyEvent.ACTION_UP) {
                onBack();
                return true;
            }
            return code == android.view.KeyEvent.KEYCODE_BACK;
        });
    }

    private void open() {
        dialog.show();
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(pal.bg));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        reload(!scannedThisSession);
    }

    // ── Data ──────────────────────────────────────────────────────────────

    private void reload(boolean scan) {
        if (scan) subtitle.setText(I18n.t(ctx, R.string.mediacenter_scanning));
        IO.execute(() -> {
            if (scan) {
                try { MediaBackfill.run(ctx); } catch (Throwable ignored) { }
                MediaActions.syncCompanion(ctx, true);
                scannedThisSession = true;
            } else {
                MediaActions.syncCompanion(ctx, false);
            }
            List<MediaIndex.Item> items = MediaIndex.get(ctx).items(null);
            main.post(() -> { all = items; render(); });
        });
    }

    private void render() {
        String kindKey = MediaGroups.KINDS[kind];
        List<MediaIndex.Item> base = all;
        if (scope == SCOPE_COLLECTIONS && collection > 0) {
            MediaIndex.Filter f = new MediaIndex.Filter();
            f.collectionId = collection;
            base = MediaIndex.get(ctx).items(f);
        }
        List<MediaIndex.Item> filtered = MediaGroups.filter(base, kindKey, search.getText().toString());
        shown = new ArrayList<>();
        String heading;
        if (scope == SCOPE_ACCOUNTS && owner == null) {
            shown.addAll(MediaGroups.byAccount(filtered));
            heading = I18n.t(ctx, R.string.mediacenter_scope_accounts);
        } else if (scope == SCOPE_ACCOUNTS) {
            for (MediaIndex.Item i : filtered)
                if (owner.equalsIgnoreCase(i.owner == null ? "" : i.owner)) shown.add(i);
            heading = owner.isEmpty() ? I18n.t(ctx, R.string.mediacenter_unknown_account) : "@" + owner;
        } else if (scope == SCOPE_COLLECTIONS && collection == 0) {
            shown.addAll(MediaIndex.get(ctx).collections());
            heading = I18n.t(ctx, R.string.mediacenter_scope_collections);
        } else if (scope == SCOPE_COLLECTIONS) {
            shown.addAll(filtered);
            heading = MediaCollections.nameOf(MediaIndex.get(ctx), collection);
        } else {
            shown.addAll(filtered);
            heading = I18n.t(ctx, R.string.mediacenter_title);
        }
        title.setText(heading);
        int[] c = MediaGroups.counts(filtered);
        subtitle.setText(I18n.t(ctx, R.string.mediacenter_counts, filtered.size(), c[0], c[1], c[2]));
        if (shown.isEmpty()) {
            empty.setText(I18n.t(ctx, scope == SCOPE_COLLECTIONS && collection == 0
                    ? R.string.mediacenter_no_collections : R.string.mediacenter_empty));
            empty.setVisibility(View.VISIBLE);
        } else empty.setVisibility(View.GONE);
        renderChips();
        renderSelection();
        adapter.notifyDataSetChanged();
    }

    private void renderChips() {
        scopeRow.removeAllViews();
        String[] scopes = {I18n.t(ctx, R.string.mediacenter_scope_all), I18n.t(ctx, R.string.mediacenter_scope_accounts),
                I18n.t(ctx, R.string.mediacenter_scope_collections)};
        for (int i = 0; i < scopes.length; i++) {
            final int s = i;
            scopeRow.addView(chip(scopes[i], scope == i, v -> { scope = s; owner = null; collection = 0; render(); }));
        }
        kindRow.removeAllViews();
        String[] kinds = {I18n.t(ctx, R.string.mediacenter_kind_all), I18n.t(ctx, R.string.mediacenter_kind_photos),
                I18n.t(ctx, R.string.mediacenter_kind_videos), I18n.t(ctx, R.string.mediacenter_kind_audio)};
        for (int i = 0; i < kinds.length; i++) {
            final int k = i;
            kindRow.addView(chip(kinds[i], kind == i, v -> { kind = k; render(); }));
        }
    }

    private void renderSelection() {
        if (!selecting) { selActions.setVisibility(View.GONE); return; }
        selActions.setVisibility(View.VISIBLE);
        selBar.setText(I18n.t(ctx, R.string.mediacenter_selected, selected.size()));
    }

    private void onBack() {
        if (selecting) { selecting = false; selected.clear(); render(); return; }
        if (scope == SCOPE_ACCOUNTS && owner != null) { owner = null; render(); return; }
        if (scope == SCOPE_COLLECTIONS && collection > 0) { collection = 0; render(); return; }
        dialog.dismiss();
    }

    // ── Taps ──────────────────────────────────────────────────────────────

    private void onTap(Object o) {
        if (o instanceof MediaGroups.Account a) { owner = a.owner; render(); return; }
        if (o instanceof MediaIndex.Collection c) { collection = c.id; render(); return; }
        if (!(o instanceof MediaIndex.Item i)) return;
        if (selecting) { toggle(i); return; }
        itemActions(i);
    }

    private void toggle(MediaIndex.Item i) {
        if (!selected.remove(i.id)) selected.add(i.id);
        if (selected.isEmpty()) selecting = false;
        renderSelection();
        adapter.notifyDataSetChanged();
    }

    private void itemActions(MediaIndex.Item i) {
        List<CharSequence> labels = new ArrayList<>();
        List<Runnable> acts = new ArrayList<>();
        labels.add(I18n.t(ctx, R.string.mediacenter_open));
        acts.add(() -> { if (!MediaActions.open(ctx, i)) toast(R.string.mediacenter_open_failed); });
        labels.add(I18n.t(ctx, R.string.mediacenter_share));
        acts.add(() -> { if (!MediaActions.share(ctx, List.of(i))) toast(R.string.mediacenter_open_failed); });
        if (i.originalUrl() != null) {
            labels.add(I18n.t(ctx, R.string.mediacenter_open_original));
            acts.add(() -> { dialog.dismiss(); if (!MediaActions.openOriginal(ctx, i)) toast(R.string.mediacenter_open_failed); });
        }
        labels.add(I18n.t(ctx, R.string.mediacenter_add_to_collection));
        acts.add(() -> MediaCollections.pick(ctx, I18n.t(ctx, R.string.mediacenter_add_to_collection), 0, id -> {
            MediaIndex.get(ctx).addToCollection(id, i.id);
            render();
        }));
        if (scope == SCOPE_COLLECTIONS && collection > 0) {
            final long from = collection;
            labels.add(I18n.t(ctx, R.string.mediacenter_move_to_collection));
            acts.add(() -> MediaCollections.pick(ctx, I18n.t(ctx, R.string.mediacenter_move_to_collection), from, id -> {
                MediaIndex.get(ctx).move(List.of(i.id), from, id);
                render();
            }));
            labels.add(I18n.t(ctx, R.string.mediacenter_remove_from_collection));
            acts.add(() -> { MediaIndex.get(ctx).removeFromCollection(from, i.id); render(); });
        }
        labels.add(I18n.t(ctx, R.string.mediacenter_info));
        acts.add(() -> info(i));
        labels.add(I18n.t(ctx, R.string.mediacenter_delete));
        acts.add(() -> confirmDelete(List.of(i)));
        IeDialog d = new IeDialog(ctx).title(i.filename == null ? "" : i.filename);
        d.choices(labels.toArray(new CharSequence[0]), -1, which -> acts.get(which).run());
        d.show();
    }

    private void info(MediaIndex.Item i) {
        DateFormat f = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        String msg = I18n.t(ctx, R.string.mediacenter_info_body,
                i.owner == null ? "—" : "@" + i.owner,
                i.sourceType == null ? "—" : i.sourceType,
                i.takenAt > 0 ? f.format(new Date(i.takenAt)) : "—",
                f.format(new Date(i.savedAt)),
                android.text.format.Formatter.formatShortFileSize(ctx, i.size),
                i.location);
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.mediacenter_info)).message(msg).selectable();
        d.primary(I18n.t(ctx, R.string.mediacenter_close), null);
        d.show();
    }

    private void collectionActions(MediaIndex.Collection c) {
        CharSequence[] acts = {I18n.t(ctx, R.string.mediacenter_rename), I18n.t(ctx, R.string.mediacenter_delete_collection)};
        IeDialog d = new IeDialog(ctx).title(c.name);
        d.choices(acts, -1, which -> {
            if (which == 0) MediaCollections.rename(ctx, c, () -> render());
            else MediaCollections.delete(ctx, c, () -> render());
        });
        d.show();
    }

    private List<MediaIndex.Item> selectedItems() {
        List<MediaIndex.Item> out = new ArrayList<>();
        for (MediaIndex.Item i : all) if (selected.contains(i.id)) out.add(i);
        return out;
    }

    private void shareSelected() {
        if (!MediaActions.share(ctx, selectedItems())) toast(R.string.mediacenter_open_failed);
    }

    private void collectSelected() {
        List<Long> ids = new ArrayList<>(selected);
        long from = scope == SCOPE_COLLECTIONS ? collection : 0;
        MediaCollections.pick(ctx, I18n.t(ctx, from > 0 ? R.string.mediacenter_move_to_collection
                : R.string.mediacenter_add_to_collection), from, id -> {
            MediaIndex.get(ctx).move(ids, from, id);
            selecting = false;
            selected.clear();
            render();
        });
    }

    private void deleteSelected() { confirmDelete(selectedItems()); }

    private void confirmDelete(List<MediaIndex.Item> items) {
        if (items.isEmpty()) return;
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.mediacenter_delete))
                .message(I18n.t(ctx, R.string.mediacenter_delete_msg, items.size()));
        d.secondary(I18n.t(ctx, R.string.mediacenter_cancel), null);
        d.primary(I18n.t(ctx, R.string.mediacenter_delete), () -> IO.execute(() -> {
            int ok = 0;
            for (MediaIndex.Item i : items) {
                if (MediaActions.delete(ctx, i)) { ok++; Thumbs.forget(i); }
            }
            final int n = ok;
            List<MediaIndex.Item> fresh = MediaIndex.get(ctx).items(null);
            main.post(() -> {
                IeToast.makeText(ctx, I18n.t(ctx, R.string.mediacenter_deleted, n, items.size()), Toast.LENGTH_SHORT).show();
                selecting = false;
                selected.clear();
                all = fresh;
                render();
            });
        }));
        d.show();
    }

    private void toast(int res) { IeToast.makeText(ctx, I18n.t(ctx, res), Toast.LENGTH_SHORT).show(); }

    // ── Grid ──────────────────────────────────────────────────────────────

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int p) { return shown.get(p); }
        @Override public long getItemId(int p) { return p; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            Cell cell = convert instanceof Cell c ? c : new Cell(ctx);
            int px = Math.max(1, parent.getWidth() / 3);
            Object o = shown.get(pos);
            if (o instanceof MediaIndex.Item i) cell.bindItem(i, selecting && selected.contains(i.id), px);
            else if (o instanceof MediaGroups.Account a) cell.bindFolder(
                    a.owner.isEmpty() ? I18n.t(ctx, R.string.mediacenter_unknown_account) : "@" + a.owner,
                    a.items.size(), a.items.isEmpty() ? null : a.items.get(0), px);
            else if (o instanceof MediaIndex.Collection c) {
                MediaIndex.Filter f = new MediaIndex.Filter();
                f.collectionId = c.id;
                List<MediaIndex.Item> l = MediaIndex.get(ctx).items(f);
                cell.bindFolder(c.name, c.count, l.isEmpty() ? null : l.get(0), px);
            }
            return cell;
        }
    };

    /** Square grid cell: thumbnail, type badge, caption (folders) and selection mark. */
    private final class Cell extends FrameLayout {
        final ImageView image;
        final TextView badge, caption, check;

        Cell(Context c) {
            super(c);
            setBackgroundColor(pal.field);
            image = new ImageView(c);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            addView(image, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            badge = label(c, Gravity.TOP | Gravity.END);
            caption = label(c, Gravity.BOTTOM | Gravity.START);
            caption.setMaxLines(2);
            check = label(c, Gravity.TOP | Gravity.START);
        }

        private TextView label(Context c, int gravity) {
            TextView t = new TextView(c);
            t.setTextColor(Color.WHITE);
            t.setTextSize(12);
            t.setShadowLayer(4, 0, 1, 0xCC000000);
            t.setPadding(pal.dp(6), pal.dp(4), pal.dp(6), pal.dp(4));
            addView(t, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, gravity));
            return t;
        }

        void bindItem(MediaIndex.Item i, boolean sel, int px) {
            String b = MediaNames.KIND_VIDEO.equals(i.kind) ? "▶" : MediaNames.KIND_AUDIO.equals(i.kind) ? "♪" : "";
            if (i.slide > 0) b = (b.isEmpty() ? "" : b + " ") + i.slide;
            badge.setText(b);
            caption.setText(MediaNames.KIND_AUDIO.equals(i.kind) || scope != SCOPE_ACCOUNTS || owner == null
                    ? (i.owner == null ? "" : "@" + i.owner) : "");
            caption.setBackground(null);
            check.setText(selecting ? (sel ? "✔" : "○") : "");
            check.setBackground(sel ? pal.round(pal.accent, 12) : null);
            setForeground(sel ? new ColorDrawable(0x55000000) : null);
            Thumbs.load(ctx, i, image, px);
        }

        void bindFolder(String name, int count, MediaIndex.Item cover, int px) {
            badge.setText(String.valueOf(count));
            caption.setText(name);
            caption.setBackgroundColor(0x66000000);
            check.setText("");
            check.setBackground(null);
            setForeground(null);
            if (cover != null) Thumbs.load(ctx, cover, image, px);
            else { image.setTag(null); image.setImageDrawable(null); }
        }

        @Override
        protected void onMeasure(int w, int h) { super.onMeasure(w, w); }
    }

    // ── Small views ───────────────────────────────────────────────────────

    private LinearLayout chipRow(LinearLayout root) {
        HorizontalScrollView hs = new HorizontalScrollView(ctx);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setPadding(pal.dp(10), pal.dp(4), pal.dp(10), pal.dp(4));
        hs.addView(row);
        root.addView(hs);
        return row;
    }

    private TextView chip(CharSequence label, boolean on, View.OnClickListener l) {
        TextView t = new TextView(ctx);
        t.setText(label);
        t.setTextSize(14);
        t.setTextColor(on ? Color.WHITE : pal.text);
        t.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setBackground(on ? pal.round(pal.accent, 16) : pal.cardBg());
        t.setPadding(pal.dp(14), pal.dp(7), pal.dp(14), pal.dp(7));
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(pal.dp(8));
        t.setLayoutParams(lp);
        return t;
    }

    private TextView iconButton(String glyph, View.OnClickListener l) {
        TextView t = new TextView(ctx);
        t.setText(glyph);
        t.setTextSize(20);
        t.setTextColor(pal.text);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(pal.dp(44));
        t.setMinHeight(pal.dp(44));
        t.setOnClickListener(l);
        return t;
    }

    private TextView textButton(CharSequence label, View.OnClickListener l) {
        TextView t = new TextView(ctx);
        t.setText(label);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(pal.accent);
        t.setPadding(pal.dp(10), pal.dp(10), pal.dp(10), pal.dp(10));
        t.setOnClickListener(l);
        return t;
    }
}
