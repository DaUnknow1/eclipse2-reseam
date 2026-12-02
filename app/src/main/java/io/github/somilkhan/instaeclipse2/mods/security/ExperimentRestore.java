package io.github.somilkhan.instaeclipse2.mods.security;

import android.content.Context;
import android.os.SystemClock;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Applies the experiment restore mode (catalog {@code restore_experiments_mode}, or a one-shot mode
 * picked from the Security menu's "Merge without / with overwrite" rows) to an imported
 * {@code mc_overrides.json} before ConfigManager writes it.
 */
public final class ExperimentRestore {
    private ExperimentRestore() {}

    /** One-shot mode from a Security menu row; valid for 10 minutes (the file picker round trip). */
    private static volatile ExperimentMerge.Mode pending;
    private static volatile long pendingAt;
    private static final long PENDING_MS = 10 * 60_000L;
    private static volatile String lastSummary = "";

    public static void armOnce(ExperimentMerge.Mode mode) {
        pending = mode;
        pendingAt = SystemClock.elapsedRealtime();
    }

    /** The mode for the import arriving now (consumes a one-shot mode). */
    static ExperimentMerge.Mode modeNow() {
        ExperimentMerge.Mode p = pending;
        pending = null;
        if (p != null && SystemClock.elapsedRealtime() - pendingAt <= PENDING_MS) return p;
        return ExperimentMerge.fromIndex(FeatureCatalog.num("restore_experiments_mode"));
    }

    /**
     * Returns the JSON to write for {@code incoming}: unchanged for a full restore, else merged with
     * the overrides currently on the device. Never throws (falls back to {@code incoming}).
     */
    public static String apply(Context context, String incoming) {
        ExperimentMerge.Mode mode = modeNow();
        if (mode == ExperimentMerge.Mode.REPLACE) return incoming;
        try {
            String current = read(new File(context.getFilesDir(), "mobileconfig/mc_overrides.json"));
            int[] st = ExperimentMerge.stats(current, incoming, mode);
            String out = ExperimentMerge.merge(current, incoming, mode);
            lastSummary = mode + ": +" + st[0] + " added, " + st[1] + " replaced, " + st[2] + " kept";
            ModuleLog.line("(IE|ExperimentRestore) " + lastSummary);
            FeatureStatusTracker.setHooked("ExperimentRestore");
            return out;
        } catch (Throwable t) {
            ModuleLog.line("(IE|ExperimentRestore) ❌ merge failed, full restore used: " + t);
            return incoming;
        }
    }

    public static String lastSummary() { return lastSummary; }

    static String read(File f) {
        if (!f.isFile()) return "";
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[(int) Math.min(f.length(), 8L * 1024 * 1024)];
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            return new String(b, 0, n, StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "";
        }
    }
}
