package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Foreground session of the hosting process, shared by every Eclipse lock (whole-app lock, Lock
 * DMs, {@link LockGate} areas, the companion lock).
 *
 * <p>A session ends ({@link #epoch()} increments) when the app leaves the foreground, or, with the
 * "Ask again after" grace period on, when it comes back later than the grace allows. A lock is
 * open while the epoch it was unlocked in is still the current one.
 *
 * <p>The counting is done by {@link Tracker} (pure, unit-tested); this class only feeds it from
 * {@link Application.ActivityLifecycleCallbacks}. {@link #track} is idempotent and must run before
 * any lock registers its own callbacks, so the epoch is already updated when they run.
 */
public final class LockSession {
    private LockSession() {}

    /** Pure state machine: started-activity count, time sent to background, epoch. */
    public static final class Tracker {
        private int started;
        private long backgroundAt;
        private long epoch;

        public synchronized void onStarted(long now, int graceSec) {
            if (started++ == 0 && backgroundAt > 0) {
                if (!LockPolicy.withinGrace(backgroundAt, now, graceSec)) epoch++;
                backgroundAt = 0;
            }
        }

        public synchronized void onStopped(long now, int graceSec) { onStopped(now, graceSec, false); }

        /** {@code changingConfig}: the activity is only being recreated (rotation), not left. */
        public synchronized void onStopped(long now, int graceSec, boolean changingConfig) {
            if (--started > 0) return;
            started = 0;
            if (changingConfig) { backgroundAt = 0; return; }
            if (graceSec <= 0) { epoch++; backgroundAt = 0; }
            else backgroundAt = now;
        }

        public synchronized long epoch() { return epoch; }

        public synchronized boolean inForeground() { return started > 0; }
    }

    private static final Tracker tracker = new Tracker();
    private static volatile Application tracked;
    private static boolean companion;

    /** Current grace period in seconds from the catalog switches (Instagram process). */
    public static int graceSeconds() {
        if (companion) return CompanionLock.graceSeconds();
        return LockPolicy.graceSeconds(FeatureCatalog.on("biometric_app_grace"),
                FeatureCatalog.num("biometric_app_grace_seconds"));
    }

    public static long epoch() { return tracker.epoch(); }

    /** Registers the lifecycle feed once per process. Safe to call from any lock. */
    public static synchronized void track(Application app) { track(app, false); }

    static synchronized void track(Application app, boolean inCompanion) {
        if (app == null || tracked != null) return;
        companion = inCompanion;
        try {
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityStarted(Activity a) { tracker.onStarted(SystemClock.elapsedRealtime(), graceSeconds()); }
                @Override public void onActivityStopped(Activity a) {
                    // A configuration change (rotation) recreates the activity: not a trip away.
                    tracker.onStopped(SystemClock.elapsedRealtime(), graceSeconds(), a.isChangingConfigurations());
                }
                @Override public void onActivityCreated(Activity a, Bundle b) {}
                @Override public void onActivityResumed(Activity a) {}
                @Override public void onActivityPaused(Activity a) {}
                @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
                @Override public void onActivityDestroyed(Activity a) {}
            });
            tracked = app;
        } catch (Throwable t) {
            ModuleLog.line("(IE|LockSession) ❌ lifecycle not registered: " + t);
        }
    }
}
