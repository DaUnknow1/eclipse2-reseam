package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * In-Instagram menu screen of the Analyzer batch: Open Analyzer (behind its lock) and Clear this
 * account's data (analyzer_clear_account) on top of the section's catalog switches.
 */
public final class AnalyzerMenu {
    private AnalyzerMenu() {}

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void open(Context context, String accent) {
        android.view.View openRow = DialogUtils.actionRow(context, R.drawable.ic_ui_search, I18n.t(context, R.string.analyzer_open), accent,
                () -> AnalyzerLock.open(context));
        android.view.View clearRow = DialogUtils.actionRow(context, R.drawable.ic_ui_delete, I18n.t(context, R.string.analyzer_clear_account), accent,
                () -> LockGateClear.run(context));
        DialogUtils.showCatalogSection(context, FeatureCatalog.S_ANALYZER, accent, openRow, clearRow);
    }

    /** Clearing is behind the same lock as viewing, so a locked Analyzer can't be wiped by someone else either. */
    static final class LockGateClear {
        private LockGateClear() {}

        static void run(Context ctx) {
            io.github.somilkhan.instaeclipse2.mods.security.LockGate.require(ctx, AnalyzerLock.AREA, () -> pick(ctx));
        }

        private static void pick(Context ctx) {
            AnalyzerRecorder.io(() -> {
                AnalyzerStore st = AnalyzerRecorder.store();
                List<String> accounts = st != null ? st.accounts() : new ArrayList<>();
                MAIN.post(() -> {
                    if (accounts.isEmpty()) {
                        IeToast.makeText(ctx, I18n.t(ctx, R.string.analyzer_empty_short), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (accounts.size() == 1) { confirm(ctx, accounts.get(0)); return; }
                    CharSequence[] names = new CharSequence[accounts.size()];
                    for (int i = 0; i < names.length; i++) names[i] = I18n.t(ctx, R.string.analyzer_account, accounts.get(i));
                    IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_clear_account));
                    d.choices(names, -1, i -> confirm(ctx, accounts.get(i)));
                    d.show();
                });
            });
        }

        private static void confirm(Context ctx, String self) {
            IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.analyzer_clear_account))
                    .message(I18n.t(ctx, R.string.analyzer_clear_confirm, self));
            d.primary(I18n.t(ctx, R.string.analyzer_delete), () -> AnalyzerRecorder.io(() -> {
                AnalyzerStore st = AnalyzerRecorder.store();
                int n = st != null ? st.clearAccount(self) : 0;
                MAIN.post(() -> IeToast.makeText(ctx, I18n.t(ctx, R.string.analyzer_cleared, n), Toast.LENGTH_SHORT).show());
            }));
            d.secondary(I18n.t(ctx, R.string.analyzer_cancel), () -> {});
            d.show();
        }
    }
}
