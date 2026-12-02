package io.github.somilkhan.instaeclipse2.mods.history;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * history_open: full-screen History viewer. Tabs per type, search (account, caption, id), entries
 * grouped by day (Today / Yesterday / date), newest first, 200 per page with "Load more". Tap opens
 * the entry inside Instagram via its deep link (instagram://media?id=, instagram://user?username=,
 * story / highlight web links that Instagram handles itself); long-press offers Copy link / Delete.
 */
public final class HistoryViewer {
    private HistoryViewer() {}

    static final int PAGE = 200;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> THUMBS = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    /** One list row: a day header (item == null) or an entry. */
    static final class Row {
        final String header; final HistoryStore.Item item;
        Row(String header, HistoryStore.Item item) { this.header = header; this.item = item; }
    }

    /** Day key (local calendar day) of an epoch-ms time. */
    static long dayStart(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Groups newest-first items under day headers; labels from {@code label(dayStart)}. */
    static List<Row> group(List<HistoryStore.Item> items, java.util.function.LongFunction<String> label) {
        List<Row> out = new ArrayList<>();
        long day = Long.MIN_VALUE;
        for (HistoryStore.Item it : items) {
            long d = dayStart(it.lastSeen);
            if (d != day) { day = d; out.add(new Row(label.apply(d), null)); }
            out.add(new Row(null, it));
        }
        return out;
    }

    /** "1h 2m", "3m 4s", "5s". */
    static String duration(long ms) {
        long s = Math.max(0, ms / 1000);
        if (s >= 3600) return (s / 3600) + "h " + (s % 3600 / 60) + "m";
        if (s >= 60) return (s / 60) + "m " + (s % 60) + "s";
        return s + "s";
    }

    public static void open(Context context) {
        new Screen(context).show();
    }

    private static final class Screen {
        final Context ctx;
        final IeDialog look;
        final Dialog dialog;
        final List<Row> rows = new ArrayList<>();
        final List<HistoryStore.Item> loaded = new ArrayList<>();
        final Adapter adapter = new Adapter();
        final TextView empty, more;
        final List<TextView> tabs = new ArrayList<>();
        String type; // null = all
        String search = "";
        boolean hasMore;
        int generation;

        Screen(Context c) {
            look = new IeDialog(c); // colors, dp, rounding shared with every Eclipse dialog
            ctx = look.ctx;
            dialog = new Dialog(ctx, android.R.style.Theme_DeviceDefault_NoActionBar);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout root = new LinearLayout(ctx);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(look.bg);
            root.setFitsSystemWindows(true);

            LinearLayout header = new LinearLayout(ctx);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(look.dp(18), look.dp(14), look.dp(10), look.dp(6));
            TextView title = new TextView(ctx);
            title.setText(t(R.string.history_title));
            title.setTextColor(look.text);
            title.setTextSize(20);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView close = new TextView(ctx);
            close.setText("✕");
            close.setTextSize(20);
            close.setTextColor(look.sub);
            close.setPadding(look.dp(12), look.dp(6), look.dp(8), look.dp(6));
            close.setOnClickListener(v -> dialog.dismiss());
            header.addView(close);
            root.addView(header);

            EditText q = new EditText(ctx);
            q.setHint(t(R.string.history_search));
            q.setSingleLine(true);
            q.setTextColor(look.text);
            q.setHintTextColor(look.sub);
            q.setTextSize(15);
            q.setBackground(look.round(look.field, 12));
            q.setPadding(look.dp(14), look.dp(10), look.dp(14), look.dp(10));
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            qlp.setMargins(look.dp(16), look.dp(4), look.dp(16), look.dp(8));
            root.addView(q, qlp);
            q.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable s) {
                    final String v = s.toString().trim();
                    MAIN.removeCallbacksAndMessages(Screen.this);
                    MAIN.postAtTime(() -> { search = v; reload(); }, Screen.this, android.os.SystemClock.uptimeMillis() + 250);
                }
            });

            HorizontalScrollView hs = new HorizontalScrollView(ctx);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout tabRow = new LinearLayout(ctx);
            tabRow.setPadding(look.dp(12), 0, look.dp(12), look.dp(6));
            addTab(tabRow, R.string.history_tab_all, null);
            addTab(tabRow, R.string.history_tab_post, HistoryType.POST);
            addTab(tabRow, R.string.history_tab_reel, HistoryType.REEL);
            addTab(tabRow, R.string.history_tab_story, HistoryType.STORY);
            addTab(tabRow, R.string.history_tab_highlight, HistoryType.HIGHLIGHT);
            addTab(tabRow, R.string.history_tab_profile, HistoryType.PROFILE);
            hs.addView(tabRow);
            root.addView(hs);

            empty = new TextView(ctx);
            empty.setText(t(R.string.history_empty));
            empty.setTextColor(look.sub);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, look.dp(40), 0, 0);
            empty.setVisibility(View.GONE);
            root.addView(empty);

            ListView list = new ListView(ctx);
            list.setDivider(new ColorDrawable(look.line));
            list.setDividerHeight(1);
            list.setCacheColorHint(0);
            list.setSelector(new ColorDrawable(0));
            more = new TextView(ctx);
            more.setText(t(R.string.history_load_more));
            more.setTextColor(look.accent);
            more.setGravity(Gravity.CENTER);
            more.setPadding(0, look.dp(14), 0, look.dp(20));
            more.setOnClickListener(v -> load(loaded.size(), generation));
            list.addFooterView(more, null, true);
            list.setAdapter(adapter);
            list.setOnItemClickListener((p, v, pos, id) -> {
                if (pos < rows.size() && rows.get(pos).item != null) openEntry(rows.get(pos).item);
            });
            list.setOnItemLongClickListener((p, v, pos, id) -> {
                if (pos >= rows.size() || rows.get(pos).item == null) return false;
                options(rows.get(pos).item);
                return true;
            });
            root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

            dialog.setContentView(root);
            Window w = dialog.getWindow();
            if (w != null) {
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                w.setBackgroundDrawable(new ColorDrawable(look.bg));
            }
            selectTab(null);
        }

        String t(int res, Object... args) { return I18n.t(ctx, res, args); }

        void addTab(LinearLayout row, int label, String tabType) {
            TextView tv = new TextView(ctx);
            tv.setText(t(label));
            tv.setTag(tabType == null ? "" : tabType);
            tv.setTextSize(14);
            tv.setPadding(look.dp(14), look.dp(7), look.dp(14), look.dp(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(look.dp(4), 0, look.dp(4), 0);
            tv.setOnClickListener(v -> selectTab(tabType));
            row.addView(tv, lp);
            tabs.add(tv);
        }

        void selectTab(String tabType) {
            type = tabType;
            for (TextView tv : tabs) {
                boolean on = tv.getTag().equals(tabType == null ? "" : tabType);
                tv.setTextColor(on ? 0xFFFFFFFF : look.text);
                tv.setBackground(look.round(on ? look.accent : look.field, 16));
            }
            reload();
        }

        void reload() {
            generation++;
            loaded.clear();
            rows.clear();
            adapter.notifyDataSetChanged();
            load(0, generation);
        }

        void load(int offset, int gen) {
            final String ty = type, s = search;
            HistoryRecorder.io(() -> {
                List<HistoryStore.Item> page;
                try { page = HistoryRecorder.store().query(ty, s, PAGE + 1, offset); }
                catch (Throwable t) { ModuleLog.line(HistoryRecorder.TAG + "⚠️ viewer: " + t); page = new ArrayList<>(); }
                final List<HistoryStore.Item> p = page;
                MAIN.post(() -> {
                    if (gen != generation) return;
                    hasMore = p.size() > PAGE;
                    loaded.addAll(hasMore ? p.subList(0, PAGE) : p);
                    rows.clear();
                    rows.addAll(group(loaded, this::dayLabel));
                    adapter.notifyDataSetChanged();
                    more.setVisibility(hasMore ? View.VISIBLE : View.GONE);
                    empty.setVisibility(loaded.isEmpty() ? View.VISIBLE : View.GONE);
                });
            });
        }

        String dayLabel(long day) {
            long today = dayStart(System.currentTimeMillis());
            if (day == today) return t(R.string.history_today);
            if (day == dayStart(today - 12 * 3600_000L)) return t(R.string.history_yesterday);
            return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(day));
        }

        String typeLabel(String ty) {
            switch (ty) {
                case HistoryType.REEL: return t(R.string.history_type_reel);
                case HistoryType.STORY: return t(R.string.history_type_story);
                case HistoryType.HIGHLIGHT: return t(R.string.history_type_highlight);
                case HistoryType.PROFILE: return t(R.string.history_type_profile);
                default: return t(R.string.history_type_post);
            }
        }

        void openEntry(HistoryStore.Item it) {
            String[] links = {HistoryLinks.primary(it), HistoryLinks.web(it)};
            for (String link : links) {
                if (link == null) continue;
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(ctx.getPackageName());
                    if (!(ctx instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(i);
                    dialog.dismiss();
                    return;
                } catch (Throwable ignored) {}
            }
            Toast.makeText(ctx, t(R.string.history_cannot_open), Toast.LENGTH_SHORT).show();
        }

        void options(HistoryStore.Item it) {
            IeDialog d = new IeDialog(ctx).title(t(R.string.history_item_options));
            CharSequence[] labels = {t(R.string.history_copy_link), t(R.string.history_delete)};
            d.choices(labels, -1, which -> {
                d.dismiss();
                if (which == 0) copy(it);
                else confirmDelete(it);
            });
            d.show();
        }

        void copy(HistoryStore.Item it) {
            String link = HistoryLinks.web(it);
            if (link == null) link = HistoryLinks.primary(it);
            if (link == null) return;
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("link", link));
            Toast.makeText(ctx, t(R.string.history_link_copied), Toast.LENGTH_SHORT).show();
        }

        void confirmDelete(HistoryStore.Item it) {
            IeDialog d = new IeDialog(ctx).message(t(R.string.history_delete_entry));
            d.primary(t(R.string.history_delete), () -> HistoryRecorder.io(() -> {
                        HistoryRecorder.store().delete(it.rowId);
                        MAIN.post(() -> {
                            loaded.remove(it);
                            rows.clear();
                            rows.addAll(group(loaded, this::dayLabel));
                            adapter.notifyDataSetChanged();
                            empty.setVisibility(loaded.isEmpty() ? View.VISIBLE : View.GONE);
                        });
                    }));
            d.secondary(t(R.string.history_cancel), () -> {});
            d.show();
        }

        void show() { dialog.show(); }

        final class Adapter extends BaseAdapter {
            @Override public int getCount() { return rows.size(); }
            @Override public Object getItem(int p) { return rows.get(p); }
            @Override public long getItemId(int p) { return p; }
            @Override public int getViewTypeCount() { return 2; }
            @Override public int getItemViewType(int p) { return rows.get(p).item == null ? 0 : 1; }
            @Override public boolean isEnabled(int p) { return rows.get(p).item != null; }

            @Override
            public View getView(int pos, View convert, ViewGroup parent) {
                Row r = rows.get(pos);
                if (r.item == null) {
                    TextView h = convert instanceof TextView tv ? tv : new TextView(ctx);
                    h.setTextColor(look.sub);
                    h.setTextSize(13);
                    h.setTypeface(Typeface.DEFAULT_BOLD);
                    h.setPadding(look.dp(18), look.dp(14), look.dp(18), look.dp(6));
                    h.setText(r.header);
                    return h;
                }
                Holder hd = convert != null && convert.getTag() instanceof Holder x ? x : new Holder();
                bind(hd, r.item);
                return hd.root;
            }
        }

        final class Holder {
            final LinearLayout root = new LinearLayout(ctx);
            final ImageView thumb = new ImageView(ctx);
            final TextView line1 = new TextView(ctx), line2 = new TextView(ctx), line3 = new TextView(ctx);
            String bound;

            Holder() {
                root.setTag(this);
                root.setGravity(Gravity.CENTER_VERTICAL);
                root.setPadding(look.dp(16), look.dp(10), look.dp(16), look.dp(10));
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                thumb.setBackground(look.round(look.field, 8));
                thumb.setClipToOutline(true);
                root.addView(thumb, new LinearLayout.LayoutParams(look.dp(52), look.dp(52)));
                LinearLayout col = new LinearLayout(ctx);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(look.dp(12), 0, 0, 0);
                line1.setTextColor(look.text); line1.setTextSize(15); line1.setTypeface(Typeface.DEFAULT_BOLD);
                line2.setTextColor(look.text); line2.setTextSize(13);
                line3.setTextColor(look.sub); line3.setTextSize(12);
                for (TextView tv : new TextView[]{line1, line2, line3}) { tv.setSingleLine(true); tv.setEllipsize(TextUtils.TruncateAt.END); col.addView(tv); }
                root.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            }
        }

        void bind(Holder h, HistoryStore.Item it) {
            h.line1.setText(it.owner != null ? "@" + it.owner : typeLabel(it.type));
            String second = it.title != null && !it.title.isEmpty() ? it.title : typeLabel(it.type);
            h.line2.setText(second);
            h.line2.setVisibility(View.VISIBLE);
            StringBuilder meta = new StringBuilder(typeLabel(it.type)).append(" · ")
                    .append(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(it.lastSeen)));
            if (it.views > 1) meta.append(" · ").append(t(R.string.history_views, it.views));
            if (it.dwellMs > 0) meta.append(" · ").append(t(R.string.history_on_screen, duration(it.dwellMs)));
            if (it.expiresAt > 0 && it.expiresAt < System.currentTimeMillis()) meta.append(" · ").append(t(R.string.history_expired));
            h.line3.setText(meta);
            h.bound = it.preview;
            h.thumb.setImageDrawable(null);
            if (it.preview == null) return;
            Bitmap cached = THUMBS.get(it.preview);
            if (cached != null) { h.thumb.setImageBitmap(cached); return; }
            final String path = it.preview;
            HistoryRecorder.io(() -> {
                Bitmap b = null;
                try { if (new File(path).isFile()) b = BitmapFactory.decodeFile(path); } catch (Throwable ignored) {}
                if (b == null) return;
                THUMBS.put(path, b);
                final Bitmap fb = b;
                MAIN.post(() -> { if (path.equals(h.bound)) h.thumb.setImageBitmap(fb); });
            });
        }
    }
}
