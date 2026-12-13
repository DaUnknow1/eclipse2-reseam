package io.github.somilkhan.instaeclipse2.utils.patcher;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.documentfile.provider.DocumentFile;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.io.File;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.ui.glass.Appearance;
import io.github.somilkhan.instaeclipse2.ui.glass.GlassDialogs;
import io.github.somilkhan.instaeclipse2.utils.ipc.CloneTrust;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Non-root patcher: pick a stock Instagram/clone apk, embed Eclipse 2 into it inside
 * this app (no manager app needed afterwards), verify the result, then install it with
 * the system installer. After the patched app is installed it can be approved here so
 * settings sync trusts its signer ({@link CloneTrust}).
 */
public class PatcherActivity extends AppCompatActivity {

    private static final String STATE_SOURCE_URI = "patcher_source_uri";
    private static final String STATE_SOURCE_NAME = "patcher_source_name";
    private static final String STATE_OUTPUT_URI = "patcher_output_uri";
    private static final String STATE_PATCHED_PATH = "patcher_patched_path";
    private static final String STATE_PATCHED_PKG = "patcher_patched_pkg";

    private TextView sourceSummary, outputSummary, status;
    private MaterialButton pickSource, pickOutput, patchButton, installButton, trustButton;
    private LinearProgressIndicator progress;

    private Uri sourceUri;
    private String sourceName;
    private Uri outputFolder;
    private File patchedApk;
    private String patchedPackage;

    private ApkPatchWorker worker;
    private boolean awaitingInstallPermission;

    private final ApkPatchWorker.Listener listener = new ApkPatchWorker.Listener() {
        @Override public void onProgress(int statusRes, float fraction) {
            if (fraction < 0) {
                progress.setIndeterminate(true);
            } else {
                progress.setIndeterminate(false);
                progress.setProgressCompat(Math.round(Math.max(0f, Math.min(1f, fraction)) * 100), true);
            }
            status.setText(statusRes);
        }

        @Override public void onSuccess(File apk, String packageName, String versionName) {
            patchedApk = apk;
            patchedPackage = packageName;
            progress.setVisibility(View.GONE);
            worker = null;
            boolean bundle = PatchTargetValidator.isBundleFileName(apk.getName());
            status.setText(getString(
                    bundle ? R.string.patcher_status_ready_bundle : R.string.patcher_status_ready,
                    versionName));
            refreshButtons();
        }

        @Override public void onFailure(int statusRes, String detail) {
            progress.setVisibility(View.GONE);
            worker = null;
            if (detail == null || detail.isEmpty()) {
                status.setText(statusRes);
            } else {
                status.setText(getString(R.string.patcher_status_failed_detail,
                        getString(statusRes), detail));
            }
            refreshButtons();
        }

        @Override public void onCancelled() {
            progress.setVisibility(View.GONE);
            worker = null;
            status.setText(R.string.patcher_status_cancelled);
            refreshButtons();
        }
    };

    private final androidx.activity.result.ActivityResultLauncher<String[]> sourcePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                sourceUri = uri;
                sourceName = queryName(uri);
                patchedApk = null;
                patchedPackage = null;
                refreshSummaries();
                refreshButtons();
            });

    private final androidx.activity.result.ActivityResultLauncher<Uri> outputPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(), uri -> {
                if (uri == null) return;
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (RuntimeException ignored) { }
                outputFolder = uri;
                refreshSummaries();
            });

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Appearance.wrapBase(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Appearance.applyNightMode(this);
        Appearance.applyTheme(this);
        super.onCreate(savedInstanceState);
        Appearance.apply(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_patcher);
        Appearance.applySystemBars(this);

        sourceSummary = findViewById(R.id.patcher_source_summary);
        outputSummary = findViewById(R.id.patcher_output_summary);
        status = findViewById(R.id.patcher_status);
        pickSource = findViewById(R.id.patcher_pick_source);
        pickOutput = findViewById(R.id.patcher_pick_output);
        patchButton = findViewById(R.id.patcher_patch);
        installButton = findViewById(R.id.patcher_install);
        trustButton = findViewById(R.id.patcher_trust);
        progress = findViewById(R.id.patcher_progress);

        findViewById(R.id.patcher_back).setOnClickListener(v -> finish());

        // Same edge-to-edge chrome as the update manager: the XML top padding
        // (space_64) is the clearance below the status-bar inset for the
        // floating back button, and the inset is added exactly once here.
        // Without this listener the back button sat under the status bar and
        // the title kept a fixed 64dp from the screen top on every device.
        View content = findViewById(R.id.patcher_content);
        View back = findViewById(R.id.patcher_back);
        int baseTop = content.getPaddingTop(), baseBottom = content.getPaddingBottom();
        int backTopGap = getResources().getDimensionPixelSize(R.dimen.space_8);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.patcher_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            content.setPadding(content.getPaddingLeft(), baseTop + bars.top, content.getPaddingRight(), baseBottom + bars.bottom);
            v.setPadding(bars.left, 0, bars.right, 0);
            ((android.view.ViewGroup.MarginLayoutParams) back.getLayoutParams()).topMargin = bars.top + backTopGap;
            back.requestLayout();
            return insets;
        });
        pickSource.setOnClickListener(v -> sourcePicker.launch(new String[]{
                "application/vnd.android.package-archive", "application/octet-stream", "*/*"}));
        pickOutput.setOnClickListener(v -> outputPicker.launch(null));
        patchButton.setOnClickListener(v -> {
            if (worker != null) {
                worker.cancel();
                status.setText(R.string.patcher_status_cancelling);
                patchButton.setEnabled(false);
            } else if (sourceUri != null) {
                startPatch();
            }
        });
        installButton.setOnClickListener(v -> installPatched());
        trustButton.setOnClickListener(v -> trustPatched());

        if (savedInstanceState != null) {
            String uri = savedInstanceState.getString(STATE_SOURCE_URI);
            sourceUri = uri == null ? null : Uri.parse(uri);
            sourceName = savedInstanceState.getString(STATE_SOURCE_NAME);
            String out = savedInstanceState.getString(STATE_OUTPUT_URI);
            outputFolder = out == null ? null : Uri.parse(out);
            String path = savedInstanceState.getString(STATE_PATCHED_PATH);
            patchedApk = path == null ? null : new File(path);
            if (patchedApk != null && !patchedApk.isFile()) patchedApk = null;
            patchedPackage = savedInstanceState.getString(STATE_PATCHED_PKG);
        }
        refreshSummaries();
        refreshButtons();
        if (patchedApk != null) status.setText(R.string.patcher_status_ready_hint);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SOURCE_URI, sourceUri == null ? null : sourceUri.toString());
        outState.putString(STATE_SOURCE_NAME, sourceName);
        outState.putString(STATE_OUTPUT_URI, outputFolder == null ? null : outputFolder.toString());
        outState.putString(STATE_PATCHED_PATH, patchedApk == null ? null : patchedApk.getAbsolutePath());
        outState.putString(STATE_PATCHED_PKG, patchedPackage);
    }

    @Override
    protected void onDestroy() {
        if (worker != null) worker.shutdown();
        worker = null;
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (awaitingInstallPermission) {
            awaitingInstallPermission = false;
            if (getPackageManager().canRequestPackageInstalls()) installPatched();
        }
        refreshTrustButton();
    }

    private void startPatch() {
        patchedApk = null;
        patchedPackage = null;
        progress.setVisibility(View.VISIBLE);
        progress.setIndeterminate(true);
        status.setText(R.string.patcher_status_copying);
        worker = new ApkPatchWorker(this, listener);
        refreshButtons();
        worker.start(sourceUri, sourceName, outputFolder);
    }

    private void installPatched() {
        if (patchedApk == null || !patchedApk.isFile()) {
            status.setText(R.string.patcher_err_no_output);
            return;
        }
        if (PatchTargetValidator.isBundleFileName(patchedApk.getName())) {
            // A split bundle cannot go through the single-apk system installer;
            // the user installs the .apks with a split-bundle installer app.
            status.setText(R.string.patcher_bundle_install_hint);
            return;
        }
        if (!getPackageManager().canRequestPackageInstalls()) {
            GlassDialogs.builder(this)
                    .setTitle(R.string.update_perm_title)
                    .setMessage(R.string.update_perm_message)
                    .setPositiveButton(R.string.update_perm_open, (d, w) -> {
                        awaitingInstallPermission = true;
                        try {
                            startActivity(new Intent(
                                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (ActivityNotFoundException e) {
                            awaitingInstallPermission = false;
                            status.setText(R.string.update_err_no_installer);
                        }
                    })
                    .setNegativeButton(R.string.ig_update_later, null)
                    .show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".patched", patchedApk);
            Intent intent = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            ModuleLog.line("[patcher] no installer activity for patched apk", e);
            status.setText(R.string.update_err_no_installer);
        } catch (RuntimeException e) {
            ModuleLog.line("[patcher] could not open installer for patched apk", e);
            status.setText(R.string.patcher_err_install_failed);
        }
    }

    private void trustPatched() {
        if (patchedPackage == null) return;
        boolean ok = CloneTrust.trust(this, patchedPackage);
        status.setText(ok ? R.string.patcher_trust_done : R.string.patcher_trust_failed);
        refreshTrustButton();
    }

    private void refreshSummaries() {
        sourceSummary.setText(sourceUri == null
                ? getString(R.string.patcher_source_none)
                : getString(R.string.patcher_source_picked,
                        sourceName == null ? sourceUri.toString() : sourceName));
        String out = null;
        if (outputFolder != null) {
            try {
                DocumentFile doc = DocumentFile.fromTreeUri(this, outputFolder);
                out = doc == null ? null : doc.getName();
            } catch (RuntimeException ignored) { }
        }
        outputSummary.setText(out == null
                ? getString(R.string.patcher_output_default)
                : getString(R.string.patcher_output_picked, out));
    }

    private void refreshButtons() {
        boolean running = worker != null;
        pickSource.setEnabled(!running);
        pickOutput.setEnabled(!running);
        patchButton.setEnabled(running || sourceUri != null);
        patchButton.setText(running ? R.string.patcher_cancel : R.string.patcher_patch);
        installButton.setVisibility(patchedApk != null ? View.VISIBLE : View.GONE);
        refreshTrustButton();
    }

    private void refreshTrustButton() {
        if (patchedPackage == null || worker != null) {
            trustButton.setVisibility(View.GONE);
            return;
        }
        boolean installed = false;
        boolean pinnable = false;
        boolean trusted = false;
        try {
            getPackageManager().getPackageInfo(patchedPackage, 0);
            installed = true;
        } catch (PackageManager.NameNotFoundException ignored) { }
        if (installed) {
            pinnable = CloneTrust.installedClones(this).contains(patchedPackage);
            trusted = CloneTrust.isTrusted(this, patchedPackage);
        }
        if (trusted) {
            trustButton.setVisibility(View.VISIBLE);
            trustButton.setEnabled(false);
            trustButton.setText(R.string.patcher_trust_done);
        } else if (pinnable) {
            trustButton.setVisibility(View.VISIBLE);
            trustButton.setEnabled(true);
            trustButton.setText(R.string.patcher_trust);
        } else {
            trustButton.setVisibility(View.GONE);
        }
    }

    private String queryName(Uri uri) {
        try (android.database.Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.isEmpty()) return name;
            }
        } catch (RuntimeException ignored) { }
        String path = uri.getLastPathSegment();
        return path == null ? null : path;
    }
}
