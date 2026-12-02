package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.content.Context;

import io.github.somilkhan.instaeclipse2.mods.security.LockGate;

/**
 * biometric_analyzer / security_analyzer ("Protect Analyzer"): the Analyzer screen opens only after
 * unlocking, through the Security batch's shared {@link LockGate} (Eclipse passcode, biometrics or
 * device screen lock; unlocked for the foreground session and the "Ask again after" grace period).
 */
public final class AnalyzerLock {
    private AnalyzerLock() {}

    /** Catalog switch that protects the Analyzer (MyInsta lists it as both biometric_ and security_analyzer). */
    static final String AREA = "biometric_analyzer";

    public static void open(Context ctx) {
        LockGate.require(ctx, AREA, () -> AnalyzerViewer.open(ctx));
    }
}
