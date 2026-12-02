package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.content.Context;

import io.github.somilkhan.instaeclipse2.mods.security.LockGate;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;

/**
 * biometric_unsent: the unsent-messages log opens only after unlocking through the shared Eclipse
 * lock (mods.security.LockGate: passcode, fingerprint / face or device lock; stays unlocked for the
 * foreground session). Called at the top of both unsent-log viewers in DialogUtils.
 */
public final class UnsentGate {
    static final String STATUS = "UnsentLock";
    public static final String KEY = "biometric_unsent";
    private static volatile boolean granted, observed;

    private UnsentGate() {}

    /**
     * True if the viewer may open now. Otherwise asks LockGate and returns false; after a
     * successful unlock {@code retry} runs on the UI thread and this then returns true once.
     */
    public static boolean pass(Context ctx, Runnable retry) {
        if (!FeatureCatalog.on(KEY)) return true;
        if (granted) { granted = false; return true; }
        if (!observed) { observed = true; FeatureStatusTracker.setRuntimeObserved(STATUS); }
        if (LockGate.isUnlocked(KEY)) return true;
        LockGate.require(ctx, KEY, () -> { granted = true; retry.run(); });
        return false;
    }

    static void markInstalled() { FeatureStatusTracker.setHooked("UnsentLock"); }
}
