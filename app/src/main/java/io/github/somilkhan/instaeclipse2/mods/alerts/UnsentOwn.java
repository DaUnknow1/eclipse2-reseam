package io.github.somilkhan.instaeclipse2.mods.alerts;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;

/**
 * unsent_own: messages you unsend yourself are also saved to the unsent log, labelled "You".
 * Called from KeepUnsentMessagesHook's removal hook where it already knows the message is your own
 * (UnsentMessageResolver ownership). Bulk unsends started from Eclipse stay excluded.
 */
public final class UnsentOwn {
    static final String STATUS = "UnsentOwn";
    public static final String KEY = "unsent_own";
    private static final ThreadLocal<Boolean> recording = new ThreadLocal<>();
    private static volatile boolean observed;

    private UnsentOwn() {}

    public static boolean enabled() { return FeatureCatalog.on(KEY); }

    public static String label() {
        try { return I18n.t(AndroidAppHelper.currentApplication(), R.string.alerts_unsent_you); }
        catch (Throwable t) { return "You"; }
    }

    /** Runs {@code log} marked as an own-message entry (the unsent notification skips these). */
    public static void record(Runnable log) {
        recording.set(Boolean.TRUE);
        try { log.run(); } finally { recording.remove(); }
        if (!observed) { observed = true; FeatureStatusTracker.setRuntimeObserved(STATUS); }
    }

    static boolean isRecording() { return Boolean.TRUE.equals(recording.get()); }
}
