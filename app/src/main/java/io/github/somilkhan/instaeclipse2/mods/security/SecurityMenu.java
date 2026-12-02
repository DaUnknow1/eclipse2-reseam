package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.ipc.CompanionBridge;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * In-Instagram menu screen of the Security parity batch, opened from the Eclipse main menu: the
 * catalog switches plus the developer tools (experiment import with merge modes, resolved-name
 * export).
 */
public final class SecurityMenu {
    private SecurityMenu() {}

    static final String COMPANION = "io.github.somilkhan.instaeclipse2";

    public static void open(Context context, String accent) {
        View merge = DialogUtils.actionRow(context, R.drawable.ic_ui_download,
                BiometricAuth.s(context, R.string.security_import_merge, "Import experiments: merge without overwrite"), accent,
                () -> importExperiments(context, ExperimentMerge.Mode.MERGE));
        View mergeOver = DialogUtils.actionRow(context, R.drawable.ic_ui_download,
                BiometricAuth.s(context, R.string.security_import_merge_overwrite, "Import experiments: merge with overwrite"), accent,
                () -> importExperiments(context, ExperimentMerge.Mode.MERGE_OVERWRITE));
        View full = DialogUtils.actionRow(context, R.drawable.ic_ui_upload,
                BiometricAuth.s(context, R.string.security_extract_full, "Extract all resolved names"), accent,
                () -> ResolvedNamesExport.export(context, true));
        View list = DialogUtils.actionRow(context, R.drawable.ic_ui_upload,
                BiometricAuth.s(context, R.string.security_extract_names, "Extract name list"), accent,
                () -> ResolvedNamesExport.export(context, false));
        DialogUtils.showCatalogSection(context, FeatureCatalog.S_SECURITY, accent, merge, mergeOver, full, list);
    }

    /** Arms the one-shot merge mode, then opens the companion's JSON picker (ConfigManager imports). */
    static void importExperiments(Context context, ExperimentMerge.Mode mode) {
        Activity a = UIHookManager.getCurrentActivity();
        if (a == null || a.isFinishing()) a = LockGate.activity(context);
        if (a == null) {
            Toast.makeText(context, BiometricAuth.s(context, R.string.ig_dialog_instagram_not_ready, "Instagram is not ready"), Toast.LENGTH_SHORT).show();
            return;
        }
        ExperimentRestore.armOnce(mode);
        Intent i = new Intent();
        i.setComponent(new ComponentName(COMPANION, COMPANION + ".mods.devops.config.JsonImportActivity"));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("target_package", context.getPackageName());
        try {
            CompanionBridge.launchActivity(a, i);
        } catch (Throwable t) {
            ModuleLog.line("(IE|Security) ❌ import picker: " + t);
        }
    }
}
