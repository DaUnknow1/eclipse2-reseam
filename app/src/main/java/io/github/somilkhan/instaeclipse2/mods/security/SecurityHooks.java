package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Application;
import android.os.Build;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the Security parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once
 * from BatchHooks after the core hooks. Nothing here needs an obfuscated Instagram lookup: the
 * locks run on Android's activity lifecycle and BiometricPrompt, Glass on Eclipse's own dialogs,
 * the restore modes on ConfigManager's import and the name export on the DexKit cache.
 */
public final class SecurityHooks {
    private SecurityHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        HookLoader.run("SecurityLocks", SecurityHooks::installLocks);
    }

    /** Core part (runs in safe mode too): the resume-after-crash prompt. */
    public static void installResumePrompt() {
        ResumePrompt.install();
    }

    static void installLocks() {
        Application app = application();
        if (app != null) LockSession.track(app);
        // Otherwise LockDirectMessagesHook.watch tracks the session on the first activity.
        if (FeatureCatalog.on("biometric_app_grace")) FeatureStatusTracker.setHooked("LockGrace");
        if (FeatureCatalog.on("biometric_device_credential")) {
            if (LockPolicy.deviceCredentialSupported(Build.VERSION.SDK_INT)) FeatureStatusTracker.setHooked("LockDeviceCredential");
            else FeatureStatusTracker.setBroken("LockDeviceCredential", "needs Android 10 or newer");
        }
        ModuleLog.line("(IE|Security) ✅ locks ready (session tracked=" + (app != null) + ")");
    }

    /** The host Application, or null this early. */
    static Application application() {
        try {
            Object a = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
            return a instanceof Application ? (Application) a : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
