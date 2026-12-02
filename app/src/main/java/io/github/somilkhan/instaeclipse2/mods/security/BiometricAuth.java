package io.github.somilkhan.instaeclipse2.mods.security;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * System authentication for every Eclipse lock: fingerprint / face, and with "Allow device screen
 * lock" (catalog {@code biometric_device_credential}) the device PIN, pattern or password through
 * BiometricPrompt's DEVICE_CREDENTIAL authenticator (API 30+; API 29 uses
 * setDeviceCredentialAllowed). Instagram holds USE_BIOMETRIC; the companion declares it.
 */
public final class BiometricAuth {
    private BiometricAuth() {}

    /** Device credential allowed by the user (Instagram process: catalog; companion: its prefs). */
    public static boolean deviceCredentialAllowed() {
        if (CompanionLock.inCompanion()) return CompanionLock.deviceCredentialAllowed();
        return FeatureCatalog.on("biometric_device_credential");
    }

    /** True when a system prompt should be offered at all (fingerprint switch or device credential). */
    public static boolean wanted() {
        return FeatureFlags.lockUseFingerprint || deviceCredentialAllowed();
    }

    /** True when the device can authenticate with the allowed authenticators right now. */
    @SuppressLint({"MissingPermission", "WrongConstant"})
    public static boolean available(Context c, boolean allowDeviceCredential) {
        try {
            int sdk = Build.VERSION.SDK_INT;
            if (sdk < Build.VERSION_CODES.Q) return false;
            BiometricManager bm = (BiometricManager) c.getSystemService(Context.BIOMETRIC_SERVICE);
            if (sdk >= Build.VERSION_CODES.R) {
                return bm != null && bm.canAuthenticate(LockPolicy.authenticators(allowDeviceCredential))
                        == BiometricManager.BIOMETRIC_SUCCESS;
            }
            boolean bio = bm != null && bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS;
            if (bio) return true;
            if (!allowDeviceCredential) return false;
            KeyguardManager km = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isDeviceSecure();
        } catch (Throwable t) {
            return false;
        }
    }

    /** {@link #available} with the user's current device-credential choice, gated on {@link #wanted}. */
    public static boolean usable(Context c) {
        boolean dc = deviceCredentialAllowed();
        if (!FeatureFlags.lockUseFingerprint && !dc) return false;
        return available(c, dc);
    }

    /**
     * Shows the system prompt. {@code onSuccess} runs on the UI thread after success;
     * {@code onCancel} (nullable) when the user dismisses it or it errors out.
     */
    @SuppressLint({"MissingPermission", "WrongConstant"})
    public static void prompt(Activity a, String title, Runnable onSuccess, Runnable onCancel) {
        try {
            boolean dc = deviceCredentialAllowed();
            int sdk = Build.VERSION.SDK_INT;
            String desc = s(a, dc ? R.string.security_prompt_desc_credential : R.string.security_prompt_desc,
                    dc ? "Use your fingerprint, face or screen lock" : "Use your fingerprint or face");
            BiometricPrompt.Builder b = new BiometricPrompt.Builder(a).setTitle(title).setDescription(desc);
            if (dc && sdk >= Build.VERSION_CODES.R) {
                b.setAllowedAuthenticators(LockPolicy.authenticators(true));
            } else if (dc && sdk == Build.VERSION_CODES.Q) {
                //noinspection deprecation
                b.setDeviceCredentialAllowed(true);
            }
            // The negative button and the error callback can both fire for one cancel: run onCancel once.
            java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
            Runnable cancel = () -> { if (onCancel != null && done.compareAndSet(false, true)) a.runOnUiThread(onCancel); };
            if (LockPolicy.needsNegativeButton(sdk, dc)) {
                b.setNegativeButton(s(a, R.string.security_use_passcode, "Use passcode"), a.getMainExecutor(),
                        (d, w) -> cancel.run());
            }
            b.build().authenticate(new CancellationSignal(), a.getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                            if (dc) FeatureStatusTracker.setHooked("LockDeviceCredential");
                            if (done.compareAndSet(false, true)) a.runOnUiThread(onSuccess);
                        }
                        @Override public void onAuthenticationError(int code, CharSequence msg) {
                            cancel.run();
                        }
                    });
        } catch (Throwable t) {
            ModuleLog.line("(IE|Biometric) ⚠️ prompt: " + t);
            if (deviceCredentialAllowed()) FeatureStatusTracker.setBroken("LockDeviceCredential", String.valueOf(t));
            if (onCancel != null) a.runOnUiThread(onCancel);
        }
    }

    /** Module string with an English fallback, so a lock screen is never blank. */
    static String s(Context c, int res, String fallback) {
        try {
            String v = I18n.t(c, res);
            return v == null || v.isEmpty() ? fallback : v;
        } catch (Throwable t) {
            return fallback;
        }
    }
}
