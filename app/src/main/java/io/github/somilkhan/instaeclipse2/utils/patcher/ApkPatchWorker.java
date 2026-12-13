package io.github.somilkhan.instaeclipse2.utils.patcher;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Enumeration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.lsposed.lspatch.share.Constants;
import org.lsposed.patch.ApkPatcher;
import org.lsposed.patch.KeystoreSpec;
import org.lsposed.patch.PatchSpec;
import org.lsposed.patch.util.Logger;

/**
 * Runs one embedded (non-manager) patch job on a background thread: copies the picked
 * base apk into cache, embeds this app's own apk as the module, patches and signs with
 * the library's built-in keystore, verifies the result, and optionally copies it to the
 * folder the user picked. Every user-visible message goes through the listener as a
 * string-resource id or a stage, never as raw exception text.
 */
public final class ApkPatchWorker {

    public interface Listener {
        /** Progress fraction 0..1 (or negative for indeterminate) with a status string id. */
        void onProgress(int statusRes, float fraction);

        void onSuccess(File patchedApk, String packageName, String versionName);

        void onFailure(int statusRes);

        void onCancelled();
    }

    private static final int COPY_BUFFER = 256 * 1024;

    private final Context context;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean cancelled = new AtomicBoolean(false);

    public ApkPatchWorker(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    public void start(Uri sourceUri, String sourceName, Uri outputFolder) {
        executor.execute(() -> run(sourceUri, sourceName, outputFolder));
    }

    public void cancel() {
        cancelled.set(true);
    }

    public void shutdown() {
        cancelled.set(true);
        executor.shutdownNow();
    }

    private void run(Uri sourceUri, String sourceName, Uri outputFolder) {
        try {
            if (cancelled.get()) { postCancelled(); return; }
            File workDir = new File(context.getCacheDir(), "patcher");
            //noinspection ResultOfMethodCallIgnored
            workDir.mkdirs();
            File input = new File(workDir, "patch-input.apk");

            postProgress(io.github.somilkhan.instaeclipse2.R.string.patcher_status_copying, -1f);
            copyUriToFile(sourceUri, input);
            if (cancelled.get()) { postCancelled(); return; }

            PackageInfo parsed = parseApk(input);
            String pkg = parsed == null ? null : parsed.packageName;
            PatchTargetValidator.Verdict verdict = PatchTargetValidator.validate(sourceName, pkg);
            if (!verdict.ok()) {
                postFailure(rejectionRes(verdict.rejection));
                return;
            }

            File module = ownApkFile();
            if (module == null || !module.isFile()) {
                postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_module_missing);
                return;
            }

            postProgress(io.github.somilkhan.instaeclipse2.R.string.patcher_status_patching, 0.15f);
            PatchSpec spec = PatchSpec.builder()
                    .apk(input)
                    .outputDir(workDir)
                    .useManager(false)
                    .modules(Collections.singletonList(module))
                    .keystore(KeystoreSpec.builtIn())
                    .sigBypassLevel(Constants.SIGBYPASS_LV_DISABLE)
                    .forceOverwrite(true)
                    .verbose(false)
                    .build();
            Logger logger = new Logger() {
                @Override public void d(String message) { }
                @Override public void i(String message) { }
                @Override public void e(String message) { }
                @Override public void stage(Stage stage, int index, int total) {
                    if (cancelled.get()) return;
                    int res = stageRes(stage);
                    float fraction = 0.15f + 0.7f * (total <= 0 ? 0f
                            : (float) index / (float) total);
                    postProgress(res, fraction);
                }
            };
            java.util.List<File> outputs = new ApkPatcher(logger, spec).patch();
            if (cancelled.get()) { postCancelled(); return; }
            if (outputs == null || outputs.isEmpty() || !outputs.get(0).isFile()) {
                postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_failed);
                return;
            }
            File patched = outputs.get(0);

            postProgress(io.github.somilkhan.instaeclipse2.R.string.patcher_status_verifying, 0.9f);
            if (!verifyPatched(patched, pkg)) {
                postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_verify_failed);
                return;
            }

            if (outputFolder != null && !cancelled.get()) {
                copyToFolder(patched, outputFolder);
            }
            if (cancelled.get()) { postCancelled(); return; }
            String version = parsed.versionName == null ? "" : parsed.versionName;
            main.post(() -> listener.onSuccess(patched, pkg, version));
        } catch (PatchCancelled e) {
            postCancelled();
        } catch (Exception e) {
            if (cancelled.get()) postCancelled();
            else postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_failed);
        }
    }

    private File ownApkFile() {
        try {
            PackageInfo pi = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), 0);
            return pi.applicationInfo == null ? null : new File(pi.applicationInfo.sourceDir);
        } catch (Exception e) {
            return null;
        }
    }

    private PackageInfo parseApk(File apk) {
        try {
            return context.getPackageManager().getPackageArchiveInfo(
                    apk.getAbsolutePath(), 0);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Reopens the patched apk: same package, carries the embedded loader payload. */
    private boolean verifyPatched(File patched, String expectedPackage) {
        PackageInfo pi = parseApk(patched);
        if (pi == null || !expectedPackage.equals(pi.packageName)) return false;
        try (ZipFile zip = new ZipFile(patched)) {
            boolean origin = false;
            boolean loader = false;
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (Constants.ORIGINAL_APK_ASSET_PATH.equals(name)) origin = true;
                if (Constants.LOADER_DEX_ASSET_PATH.equals(name)) loader = true;
            }
            return origin && loader;
        } catch (IOException e) {
            return false;
        }
    }

    private void copyUriToFile(Uri uri, File dest) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("openInputStream returned null");
        try (InputStream src = in; OutputStream out = new java.io.FileOutputStream(dest)) {
            byte[] buffer = new byte[COPY_BUFFER];
            int read;
            while ((read = src.read(buffer)) != -1) {
                if (cancelled.get()) throw new PatchCancelled();
                out.write(buffer, 0, read);
            }
        }
    }

    private void copyToFolder(File patched, Uri folderUri) {
        try {
            DocumentFile folder = DocumentFile.fromTreeUri(context, folderUri);
            if (folder == null || !folder.canWrite()) return;
            String name = PatchTargetValidator.patchedFileName(
                    patched.getName(), org.lsposed.lspatch.share.LSPConfig.instance.VERSION_CODE);
            DocumentFile target = folder.createFile("application/vnd.android.package-archive", name);
            if (target == null) return;
            try (InputStream in = new java.io.FileInputStream(patched);
                 OutputStream out = context.getContentResolver().openOutputStream(target.getUri())) {
                if (out == null) return;
                byte[] buffer = new byte[COPY_BUFFER];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    if (cancelled.get()) throw new PatchCancelled();
                    out.write(buffer, 0, read);
                }
            }
        } catch (PatchCancelled e) {
            throw e;
        } catch (Exception ignored) {
            // The cache copy is still installable; a failed folder copy must not fail the patch.
        }
    }

    private int rejectionRes(PatchTargetValidator.Rejection rejection) {
        switch (rejection) {
            case SPLIT_BUNDLE:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_err_split;
            case UNSUPPORTED_PACKAGE:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_err_package;
            case MISSING_PACKAGE:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_err_unreadable;
            case NOT_AN_APK:
            default:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_err_not_apk;
        }
    }

    private int stageRes(Logger.Stage stage) {
        switch (stage) {
            case READING:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_reading;
            case SIGNING:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_signing;
            case REWRITING:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_rewriting;
            case INJECTING:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_injecting;
            case EMBEDDING:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_embedding;
            case WRITING:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_writing;
            case PACKING_SPLIT:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_packing;
            case DONE:
            default:
                return io.github.somilkhan.instaeclipse2.R.string.patcher_stage_done;
        }
    }

    private void postProgress(int statusRes, float fraction) {
        main.post(() -> listener.onProgress(statusRes, fraction));
    }

    private void postFailure(int statusRes) {
        main.post(() -> listener.onFailure(statusRes));
    }

    private void postCancelled() {
        main.post(listener::onCancelled);
    }

    private static final class PatchCancelled extends RuntimeException { }
}
