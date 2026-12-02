package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * analyzer_open: the Analyzer screen. Summary of both lists, then the change log (all, new
 * followers, unfollowers, profile changes, your own actions), the keep list and the update log.
 * Tapping an account in the change log adds it to, or removes it from, the keep list. Read-only
 * otherwise; everything comes from the local store.
 */
final class AnalyzerViewer {
    private AnalyzerViewer() {}

    static final int MAX_ROWS = 300;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Change-log filters, in menu order. */
    static final int F_ALL = 0, F_NEW = 1, F_LOST = 2, F_PROFILE = 3, F_OWN = 4;

    /** Event types shown by a filter (null = every type). */
    static Set<String> types(int filter) {
        switch (filter) {
            case F_NEW: return new HashSet<>(Arrays.asList(AnalyzerDiff.GAINED));
            case F_LOST: return new HashSet<>(Arrays.asList(AnalyzerDiff.LOST));
            case F_PROFILE: return new HashSet<>(Arrays.asList(AnalyzerDiff.USERNAME, AnalyzerDiff.NAME));
            case F_OWN: return new HashSet<>(Arrays.asList(AnalyzerDiff.OWN_FOLLOW, AnalyzerDiff.OWN_UNFOLLOW, AnalyzerDiff.OWN_REMOVE));
            default: return null;
        }
    }

    /** String resource describing an event; args are {account, old value}. */
    static int textRes(AnalyzerDiff.Event e) {
        boolean following = AnalyzerDiff.FOLLOWING.equals(e.kind);
        switch (e.type) {
            case AnalyzerDiff.GAINED: return following ? R.string.analyzer_ev_following_gained : R.string.analyzer_ev_follower_gained;
            case AnalyzerDiff.LOST: return following ? R.string.analyzer_ev_following_lost : R.string.analyzer_ev_follower_lost;
            case AnalyzerDiff.USERNAME: return R.string.analyzer_ev_username;
            case AnalyzerDiff.NAME: return R.string.analyzer_ev_name;
            case AnalyzerDiff.OWN_FOLLOW: return R.string.analyzer_ev_own_follow;
            case AnalyzerDiff.OWN_UNFOLLOW: return R.string.analyzer_ev_own_unfollow;
            case AnalyzerDiff.OWN_REMOVE: return R.string.analyzer_ev_own_remove;
            default: return R.string.analyzer_ev_other;
        }
    }

    static String handle(String username, String id) {
        return "@" + (username != null && !username.isEmpty() ? username : id);
    }

    static void open(Context ctx) {
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            List<String> accounts = st != null ? st.accounts() : java.util.Collections.emptyList();
            MAIN.post(() -> {
                if (accounts.isEmpty()) {
                    new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_title)).message(I18n.t(ctx, R.string.analyzer_empty)).show();
                } else if (accounts.size() == 1) {
                    summary(ctx, accounts.get(0));
                } else {
                    CharSequence[] names = new CharSequence[accounts.size()];
                    for (int i = 0; i < names.length; i++) names[i] = I18n.t(ctx, R.string.analyzer_account, accounts.get(i));
                    IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_title));
                    d.choices(names, 0, i -> summary(ctx, accounts.get(i)));
                    d.show();
                }
            });
        });
    }

    private static String listLine(Context ctx, AnalyzerStore st, String self, String kind, int label, DateFormat df) {
        AnalyzerDiff.Baseline b = st.baseline(self, kind);
        if (b.capturedAt == 0) return I18n.t(ctx, label) + ": " + I18n.t(ctx, R.string.analyzer_never);
        return I18n.t(ctx, label) + ": " + I18n.t(ctx, b.complete ? R.string.analyzer_list_complete : R.string.analyzer_list_partial,
                b.accounts.size(), df.format(new Date(b.capturedAt)));
    }

    private static void summary(Context ctx, String self) {
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            String head = I18n.t(ctx, R.string.risk_warning) + "\n\n"
                    + I18n.t(ctx, R.string.analyzer_account, self) + "\n"
                    + listLine(ctx, st, self, AnalyzerDiff.FOLLOWERS, R.string.analyzer_followers, df) + "\n"
                    + listLine(ctx, st, self, AnalyzerDiff.FOLLOWING, R.string.analyzer_following, df) + "\n\n"
                    + I18n.t(ctx, R.string.analyzer_local_note);
            int keep = st.keepIds(self).size();
            MAIN.post(() -> {
                IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_title)).message(head);
                CharSequence[] rows = {
                        I18n.t(ctx, R.string.analyzer_tab_all), I18n.t(ctx, R.string.analyzer_tab_new),
                        I18n.t(ctx, R.string.analyzer_tab_lost), I18n.t(ctx, R.string.analyzer_tab_profile),
                        I18n.t(ctx, R.string.analyzer_tab_own), I18n.t(ctx, R.string.analyzer_tab_keep, keep) + " · " + I18n.t(ctx, R.string.badge_risk),
                        I18n.t(ctx, R.string.analyzer_tab_log) + " · " + I18n.t(ctx, R.string.badge_risk)};
                d.choices(rows, -1, i -> {
                    if (i <= F_OWN) changes(ctx, self, i);
                    else if (i == 5) keepList(ctx, self);
                    else updateLog(ctx, self);
                });
                d.secondary(I18n.t(ctx, R.string.analyzer_close), () -> {});
                d.show();
            });
        });
    }

    private static void changes(Context ctx, String self, int filter) {
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            List<AnalyzerDiff.Event> ev = st.events(self, types(filter), MAX_ROWS, 0);
            Set<String> keep = st.keepIds(self);
            MAIN.post(() -> {
                IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_title));
                if (ev.isEmpty()) d.message(I18n.t(ctx, R.string.analyzer_no_changes));
                else {
                    CharSequence[] rows = new CharSequence[ev.size()];
                    for (int i = 0; i < rows.length; i++) {
                        AnalyzerDiff.Event e = ev.get(i);
                        String who = handle(e.username, e.userId);
                        String old = AnalyzerDiff.USERNAME.equals(e.type) ? handle(e.oldValue, e.userId) : e.oldValue;
                        rows[i] = I18n.t(ctx, textRes(e), who, old) + (keep.contains(e.userId) ? " · " + I18n.t(ctx, R.string.analyzer_kept) : "")
                                + "\n" + df.format(new Date(e.ts));
                    }
                    d.choices(rows, -1, i -> account(ctx, self, ev.get(i), keep.contains(ev.get(i).userId), filter));
                }
                d.secondary(I18n.t(ctx, R.string.analyzer_back), () -> summary(ctx, self));
                d.show();
            });
        });
    }

    private static void account(Context ctx, String self, AnalyzerDiff.Event e, boolean kept, int filter) {
        if (e.userId == null) return;
        String who = handle(e.username, e.userId);
        IeDialog d = new IeDialog(ctx).title(who)
                .message(I18n.t(ctx, kept ? R.string.analyzer_keep_remove_q : R.string.analyzer_keep_add_q, who));
        d.primary(I18n.t(ctx, kept ? R.string.analyzer_keep_remove : R.string.analyzer_keep_add), () -> AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            if (kept) st.unkeep(self, e.userId);
            else st.keep(self, e.userId, e.username, System.currentTimeMillis());
            MAIN.post(() -> changes(ctx, self, filter));
        }));
        d.secondary(I18n.t(ctx, R.string.analyzer_back), () -> changes(ctx, self, filter));
        d.show();
    }

    private static void keepList(Context ctx, String self) {
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            List<AnalyzerStore.Kept> list = st.keepList(self);
            MAIN.post(() -> {
                IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_tab_keep, list.size()));
                if (list.isEmpty()) d.message(I18n.t(ctx, R.string.analyzer_keep_empty));
                else {
                    d.message(I18n.t(ctx, R.string.analyzer_keep_hint));
                    CharSequence[] rows = new CharSequence[list.size()];
                    for (int i = 0; i < rows.length; i++) rows[i] = handle(list.get(i).username, list.get(i).userId);
                    d.choices(rows, -1, i -> AnalyzerRecorder.io(() -> {
                        st.unkeep(self, list.get(i).userId);
                        MAIN.post(() -> {
                            IeToast.makeText(ctx, I18n.t(ctx, R.string.analyzer_keep_removed, rows[i]), Toast.LENGTH_SHORT).show();
                            keepList(ctx, self);
                        });
                    }));
                }
                d.secondary(I18n.t(ctx, R.string.analyzer_back), () -> summary(ctx, self));
                d.show();
            });
        });
    }

    private static void updateLog(Context ctx, String self) {
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        AnalyzerRecorder.io(() -> {
            AnalyzerStore st = AnalyzerRecorder.store();
            if (st == null) return;
            List<AnalyzerStore.Run> runs = st.runs(self, 100);
            MAIN.post(() -> {
                IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_tab_log));
                if (runs.isEmpty()) d.message(I18n.t(ctx, R.string.analyzer_no_changes));
                else {
                    StringBuilder sb = new StringBuilder();
                    for (AnalyzerStore.Run r : runs) {
                        if (sb.length() > 0) sb.append("\n\n");
                        sb.append(df.format(new Date(r.ts))).append("\n").append(I18n.t(ctx, R.string.analyzer_run_line,
                                I18n.t(ctx, AnalyzerDiff.FOLLOWING.equals(r.kind) ? R.string.analyzer_following : R.string.analyzer_followers),
                                I18n.t(ctx, AnalyzerStore.FULL.equals(r.source) ? R.string.analyzer_source_full : R.string.analyzer_source_quick),
                                r.count, I18n.t(ctx, r.complete ? R.string.analyzer_complete : R.string.analyzer_partial),
                                r.gained, r.lost, r.renamed));
                    }
                    d.message(sb.toString()).selectable();
                }
                d.secondary(I18n.t(ctx, R.string.analyzer_back), () -> summary(ctx, self));
                d.show();
            });
        });
    }
}
