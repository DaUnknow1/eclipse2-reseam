package io.github.somilkhan.instaeclipse2.utils.patcher;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.KeyStore;
import java.security.Security;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import org.lsposed.lspatch.share.Constants;
import org.lsposed.patch.ApkPatcher;
import org.lsposed.patch.KeystoreSpec;
import org.lsposed.patch.PatchSpec;
import org.lsposed.patch.util.Logger;

/**
 * Runs one embedded (non-manager) patch job on a background thread: copies the picked
 * base apk into cache, embeds this app's own apk as the module, patches and signs with
 * the library's built-in keystore, verifies the result, and optionally copies it to the
 * folder the user picked. Every failure is written to the companion log with its
 * stack trace, and the listener also receives a short technical reason that the
 * screen shows under the localised status line.
 */
public final class ApkPatchWorker {

    public interface Listener {
        /** Progress fraction 0..1 (or negative for indeterminate) with a status string id. */
        void onProgress(int statusRes, float fraction);

        void onSuccess(File patchedApk, String packageName, String versionName);

        /** Failure with a short technical reason (may be null for plain rejections). */
        void onFailure(int statusRes, String detail);

        void onCancelled();
    }

    private static final int COPY_BUFFER = 256 * 1024;

    private static final String ASSETS_DIR_NAME = "patcher-assets";
    // One built-in signing key (same key material, alias and password in every
    // form), converted off-device into each format the patch library's loader
    // can ask for at runtime (see prepareKeystoreFile).
    private static final String KEYSTORE_P12_RESOURCE = "assets/lspatch/keystore.p12";
    private static final String KEYSTORE_BKS_RESOURCE = "assets/lspatch/keystore.bks";
    private static final String KEYSTORE_UBER_RESOURCE = "assets/lspatch/keystore.uber";
    private static final String PUBLIC_XML_RESOURCE = "assets/public.xml";
    // The patch library writes the metaloader dex into the output apk under
    // this root entry name, not under its asset path. Accepted in verify only
    // when its size equals the staged metaloader asset size (see
    // verifyFailure) — a root dex of any other size is not the metaloader.
    private static final String META_LOADER_OUTPUT_ENTRY = "classes.dex";
    // The library reads these through its own classloader (getResourceAsStream);
    // they are also staged into cache by extractAsset() for the pre-flight probe.
    private static final String[] LOADER_RESOURCE_PATHS = {
            Constants.LOADER_DEX_ASSET_PATH,
            Constants.META_LOADER_DEX_ASSET_PATH,
            "assets/lspatch/so/armeabi-v7a/liblspatch.so",
            "assets/lspatch/so/arm64-v8a/liblspatch.so",
            "assets/lspatch/so/x86/liblspatch.so",
            "assets/lspatch/so/x86_64/liblspatch.so"
    };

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
                ModuleLog.line("[patcher] target rejected: " + verdict.rejection + " pkg=" + pkg);
                postFailure(rejectionRes(verdict.rejection));
                return;
            }

            File module = ownApkFile();
            if (module == null || !module.isFile()) {
                ModuleLog.line("[patcher] own apk to embed was not found");
                postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_module_missing);
                return;
            }

            postProgress(io.github.somilkhan.instaeclipse2.R.string.patcher_status_patching, 0.15f);
            ModuleLog.line("[patcher] patch start inputBytes=" + input.length() + " pkg=" + pkg);
            File assetsDir = new File(workDir, ASSETS_DIR_NAME);
            //noinspection ResultOfMethodCallIgnored
            assetsDir.mkdirs();
            ensureBouncyCastleProvider();
            File keystore = prepareKeystoreFile(assetsDir);
            long metaLoaderBytes = -1;
            for (String resource : LOADER_RESOURCE_PATHS) {
                File staged = extractAsset(assetsDir, resource);
                if (Constants.META_LOADER_DEX_ASSET_PATH.equals(resource)) {
                    metaLoaderBytes = staged.length();
                }
            }
            try {
                extractAsset(assetsDir, PUBLIC_XML_RESOURCE);
            } catch (IOException e) {
                ModuleLog.line("[patcher] public.xml staging failed (probe-only resource)", e);
            }
            probeClasspathResources();

            PatchSpec spec = PatchSpec.builder()
                    .apk(input)
                    .outputDir(workDir)
                    .useManager(false)
                    .modules(Collections.singletonList(module))
                    // Built-in defaults of the patch library (see prepareKeystoreFile).
                    .keystore(KeystoreSpec.of(keystore, "123456", "key0", "123456"))
                    .sigBypassLevel(Constants.SIGBYPASS_LV_DISABLE)
                    .forceOverwrite(true)
                    .verbose(false)
                    .build();
            Logger logger = new Logger() {
                @Override public void d(String message) { ModuleLog.probe("[patcher] " + message); }
                @Override public void i(String message) { ModuleLog.line("[patcher] " + message); }
                @Override public void e(String message) { ModuleLog.line("[patcher] error: " + message); }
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
                ModuleLog.line("[patcher] patcher returned no output file");
                postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_failed,
                        "patcher returned no output");
                return;
            }
            File patched = outputs.get(0);

            postProgress(io.github.somilkhan.instaeclipse2.R.string.patcher_status_verifying, 0.9f);
            String verifyDetail = verifyFailure(patched, pkg, metaLoaderBytes);
            if (verifyDetail != null) {
                ModuleLog.line("[patcher] verify failed: " + verifyDetail
                        + " file=" + patched.getAbsolutePath());
                postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_verify_failed,
                        verifyDetail);
                return;
            }
            ModuleLog.line("[patcher] patch ok output=" + patched.getAbsolutePath()
                    + " bytes=" + patched.length());

            if (outputFolder != null && !cancelled.get()) {
                copyToFolder(patched, outputFolder);
            }
            if (cancelled.get()) { postCancelled(); return; }
            String version = parsed.versionName == null ? "" : parsed.versionName;
            main.post(() -> listener.onSuccess(patched, pkg, version));
        } catch (PatchCancelled e) {
            postCancelled();
        } catch (Throwable e) {
            ModuleLog.line("[patcher] patch failed", e);
            if (cancelled.get()) postCancelled();
            else postFailure(io.github.somilkhan.instaeclipse2.R.string.patcher_status_failed,
                    shortReason(e));
        }
    }

    private static String shortReason(Throwable e) {
        StringBuilder sb = new StringBuilder(e.getClass().getSimpleName());
        String msg = firstLine(e.getMessage());
        if (!msg.isEmpty()) sb.append(": ").append(msg);
        Throwable cause = e.getCause();
        if (cause != null && cause != e) {
            String causeMsg = firstLine(cause.getMessage());
            sb.append(" (").append(cause.getClass().getSimpleName());
            if (!causeMsg.isEmpty()) sb.append(": ").append(causeMsg);
            sb.append(')');
        }
        String detail = sb.toString();
        return detail.length() > 160 ? detail.substring(0, 160) : detail;
    }

    private static String firstLine(String s) {
        if (s == null) return "";
        int nl = s.indexOf('\n');
        return (nl >= 0 ? s.substring(0, nl) : s).trim();
    }

    private File ownApkFile() {
        try {
            PackageInfo pi = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), 0);
            return pi.applicationInfo == null ? null : new File(pi.applicationInfo.sourceDir);
        } catch (Exception e) {
            ModuleLog.line("[patcher] could not locate own apk", e);
            return null;
        }
    }

    private PackageInfo parseApk(File apk) {
        try {
            return context.getPackageManager().getPackageArchiveInfo(
                    apk.getAbsolutePath(), 0);
        } catch (RuntimeException e) {
            ModuleLog.line("[patcher] could not parse apk " + apk.getName(), e);
            return null;
        }
    }

    /**
     * Reopens the patched apk. Returns null when it carries the full embedded
     * payload (manifest, origin, loader dexes and config, at least 3 entries),
     * otherwise a short technical reason naming what is missing. The metaloader
     * counts as present either under its asset path, or as the root entry the
     * library actually writes it under — but only at exactly the staged
     * metaloader asset size; a root dex of any other size still fails.
     */
    private String verifyFailure(File patched, String expectedPackage, long metaLoaderBytes) {
        PackageInfo pi = parseApk(patched);
        if (pi == null) return "output apk unreadable";
        if (!expectedPackage.equals(pi.packageName)) {
            return "package mismatch: " + pi.packageName;
        }
        List<String> missing = new ArrayList<>();
        int count = 0;
        try (ZipFile zip = new ZipFile(patched)) {
            ZipEntry origin = zip.getEntry(Constants.ORIGINAL_APK_ASSET_PATH);
            if (origin == null || origin.getSize() <= 0) {
                missing.add(Constants.ORIGINAL_APK_ASSET_PATH);
            }
            ZipEntry loader = zip.getEntry(Constants.LOADER_DEX_ASSET_PATH);
            if (loader == null || loader.getSize() <= 0) {
                missing.add(Constants.LOADER_DEX_ASSET_PATH);
            }
            ZipEntry metaLoader = zip.getEntry(Constants.META_LOADER_DEX_ASSET_PATH);
            boolean namedMetaLoaderOk = metaLoader != null && metaLoader.getSize() > 0;
            ZipEntry rootDex = zip.getEntry(META_LOADER_OUTPUT_ENTRY);
            boolean rootMetaLoaderOk = rootDex != null && metaLoaderBytes > 0
                    && rootDex.getSize() == metaLoaderBytes;
            ModuleLog.line("[patcher] verify metaloader namedBytes="
                    + (metaLoader == null ? -1 : metaLoader.getSize())
                    + " rootClassesDexBytes=" + (rootDex == null ? -1 : rootDex.getSize())
                    + " expectedBytes=" + metaLoaderBytes
                    + " accepted=" + (namedMetaLoaderOk || rootMetaLoaderOk));
            if (!namedMetaLoaderOk && !rootMetaLoaderOk) {
                if (rootDex != null && metaLoaderBytes > 0) {
                    missing.add(META_LOADER_OUTPUT_ENTRY + "(size=" + rootDex.getSize()
                            + "!=" + metaLoaderBytes + ")");
                } else {
                    missing.add(Constants.META_LOADER_DEX_ASSET_PATH);
                }
            }
            if (zip.getEntry(Constants.CONFIG_ASSET_PATH) == null) {
                missing.add(Constants.CONFIG_ASSET_PATH);
            }
            if (zip.getEntry("AndroidManifest.xml") == null) {
                missing.add("AndroidManifest.xml");
            }
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                entries.nextElement();
                count++;
            }
        } catch (IOException e) {
            ModuleLog.line("[patcher] verify could not open output zip", e);
            return "output zip unreadable: " + firstLine(e.getMessage());
        }
        ModuleLog.line("[patcher] verify entries=" + count + " missing=" + missing);
        if (count < 3) missing.add("entries=" + count);
        if (missing.isEmpty()) return null;
        return "missing " + missing + " entries=" + count;
    }

    /**
     * Stages one bundled resource from this app's assets into the cache folder
     * (via a .tmp file + rename, so a half-written file is never used). Skips the
     * copy when a same-size file is already staged.
     */
    private File extractAsset(File assetsDir, String resourcePath) throws IOException {
        String assetPath = resourcePath.substring("assets/".length());
        File dest = new File(assetsDir, assetPath);
        long expected = -1;
        try (AssetFileDescriptor afd = context.getAssets().openFd(assetPath)) {
            expected = afd.getLength();
        } catch (IOException ignored) {
            // Compressed assets have no fd; the copy below still verifies by size.
        }
        if (dest.isFile() && expected >= 0 && dest.length() == expected) return dest;
        File parent = dest.getParentFile();
        if (parent != null) {
            //noinspection ResultOfMethodCallIgnored
            parent.mkdirs();
        }
        File tmp = new File(parent, dest.getName() + ".tmp");
        try (InputStream in = context.getAssets().open(assetPath);
             OutputStream out = new FileOutputStream(tmp)) {
            byte[] buffer = new byte[COPY_BUFFER];
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (cancelled.get()) throw new PatchCancelled();
                out.write(buffer, 0, read);
            }
        }
        if (!tmp.renameTo(dest)) {
            throw new IOException("could not stage asset " + resourcePath);
        }
        ModuleLog.line("[patcher] staged " + resourcePath + " bytes=" + dest.length());
        return dest;
    }

    /**
     * Ensures a BouncyCastle provider is registered before the library loads
     * the signing key. The library never registers one itself, and some
     * platforms have no BKS/UBER engine until this provider is present.
     * Where the platform already ships a provider of the same name this is
     * a no-op (insert returns -1); the pre-flight load in
     * {@link #prepareKeystoreFile} is the real gate either way.
     */
    private void ensureBouncyCastleProvider() {
        try {
            int at = Security.insertProviderAt(new BouncyCastleProvider(), 1);
            ModuleLog.line("[patcher] BouncyCastle provider insertAt1 result=" + at);
        } catch (Throwable e) {
            ModuleLog.line("[patcher] BouncyCastle provider registration skipped", e);
        }
    }

    /**
     * Picks the bundled form of the built-in signing key whose format matches
     * the keystore type the library will ask for: its loader opens the file
     * with {@code KeyStore.getInstance(KeyStore.getDefaultType())} and has no
     * type or provider parameter (verified in the patcher jar bytecode).
     * That default differs by platform (PKCS12 on a desktop JDK, a
     * BouncyCastle family type on Android), and a BouncyCastle BKS engine
     * rejects a PKCS12 file with "Wrong version of key store" — so the
     * staged file must be in the runtime default type's format. All forms
     * carry the same key material, converted off-device. The key is the
     * patch library's public built-in key, shipped by design so anyone can
     * patch; it is not a private release key. Defaults (password/alias) are
     * the library's own built-in ones.
     */
    private static String keystoreResourceFor(String defaultType) {
        if ("PKCS12".equalsIgnoreCase(defaultType)) return KEYSTORE_P12_RESOURCE;
        if ("BouncyCastle".equalsIgnoreCase(defaultType)
                || "UBER".equalsIgnoreCase(defaultType)) return KEYSTORE_UBER_RESOURCE;
        return KEYSTORE_BKS_RESOURCE;
    }

    /**
     * Stages the signing key in the format the library's own load will use
     * on this platform, then verifies it with that exact call
     * ({@code KeyStore.getInstance(KeyStore.getDefaultType())}), so a file
     * the signer registration would reject fails here first, with the same
     * stack surfaced through the normal failure path.
     */
    private File prepareKeystoreFile(File assetsDir) throws IOException {
        String defaultType = KeyStore.getDefaultType();
        String resource = keystoreResourceFor(defaultType);
        File staged = extractAsset(assetsDir, resource);
        char[] password = "123456".toCharArray();
        try {
            KeyStore check = KeyStore.getInstance(defaultType);
            try (InputStream in = new java.io.FileInputStream(staged)) {
                check.load(in, password);
            }
            if (!check.containsAlias("key0")) {
                throw new IOException("built-in keystore (type=" + defaultType
                        + ") has no key0 entry");
            }
            ModuleLog.line("[patcher] keystore staged type=" + defaultType
                    + " provider=" + check.getProvider().getName()
                    + " providerClass=" + check.getProvider().getClass().getName()
                    + " resource=" + resource + " bytes=" + staged.length()
                    + " aliasPresent=true");
        } catch (IOException e) {
            ModuleLog.line("[patcher] staged keystore failed to load type="
                    + defaultType + " resource=" + resource, e);
            throw e;
        } catch (Exception e) {
            ModuleLog.line("[patcher] staged keystore failed to load type="
                    + defaultType + " resource=" + resource, e);
            throw new IOException("staged keystore failed to load (type="
                    + defaultType + ")", e);
        }
        return staged;
    }

    /**
     * The library loads the loader dexes and native libs from its own
     * classloader, with no file-based alternative. Probe each resource here so a
     * missing one fails fast (before any corrupt output exists) and is named in
     * the log and the UI detail. public.xml is probe-only: the library treats a
     * missing one as "no attribute ids", so it must not block the patch.
     */
    private void probeClasspathResources() throws IOException {
        ClassLoader classLoader = ApkPatcher.class.getClassLoader();
        for (String resource : LOADER_RESOURCE_PATHS) {
            boolean found = false;
            if (classLoader != null) {
                try (InputStream in = classLoader.getResourceAsStream(resource)) {
                    found = in != null;
                } catch (IOException ignored) {
                    found = false;
                }
            }
            ModuleLog.line("[patcher] classpath " + resource + ": " + (found ? "found" : "MISSING"));
            if (!found) throw new IOException("missing classpath resource " + resource);
        }
        boolean publicXml = false;
        if (classLoader != null) {
            try (InputStream in = classLoader.getResourceAsStream(PUBLIC_XML_RESOURCE)) {
                publicXml = in != null;
            } catch (IOException ignored) {
                publicXml = false;
            }
        }
        ModuleLog.line("[patcher] classpath " + PUBLIC_XML_RESOURCE + ": "
                + (publicXml ? "found" : "MISSING"));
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
        } catch (Exception e) {
            // The cache copy is still installable; a failed folder copy must not fail the patch.
            ModuleLog.line("[patcher] folder copy failed (cache copy kept)", e);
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
        postFailure(statusRes, null);
    }

    private void postFailure(int statusRes, String detail) {
        main.post(() -> listener.onFailure(statusRes, detail));
    }

    private void postCancelled() {
        main.post(listener::onCancelled);
    }

    private static final class PatchCancelled extends RuntimeException { }
}
