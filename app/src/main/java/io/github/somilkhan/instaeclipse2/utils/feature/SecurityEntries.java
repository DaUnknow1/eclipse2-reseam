package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/** Catalog entries of the Security parity batch. Wrap account-risky entries in {@code risky(...)}. */
final class SecurityEntries {
    private SecurityEntries() {}

    static Entry[] build() {
        return flatten(
                // ---- Locks (mods/security: LockSession, BiometricAuth, LockGate, CompanionLock) ----
                hook("LockGrace",
                bool("biometric_app_grace", S_SECURITY, R.string.cat_biometric_app_grace, R.string.cat_biometric_app_grace_s, R.drawable.ic_ui_timer),
                number("biometric_app_grace_seconds", "biometric_app_grace", S_SECURITY, R.string.cat_biometric_app_grace_seconds, R.string.cat_biometric_app_grace_seconds_s, R.drawable.ic_ui_timer, 30, 15, 900, 15)),
                hook("LockDeviceCredential", bool("biometric_device_credential", S_SECURITY, R.string.cat_biometric_device_credential, R.string.cat_biometric_device_credential_s, R.drawable.ic_ui_shield)),
                hook("SettingsLock", bool("biometric_settings", S_SECURITY, R.string.cat_biometric_settings, R.string.cat_biometric_settings_s, R.drawable.ic_ui_lock)),

                // ---- App: Glass dialogs, experiment restore mode, resume after crashes ----
                hook("GlassDialogs",
                bool("myinsta_glass", S_APP, R.string.cat_myinsta_glass, R.string.cat_myinsta_glass_s, R.drawable.ic_ui_sparkle),
                number("glass_opacity", "myinsta_glass", S_APP, R.string.cat_glass_opacity, R.string.cat_glass_opacity_s, R.drawable.ic_ui_tune, 72, 40, 95, 1),
                number("glass_blur_radius", "myinsta_glass", S_APP, R.string.cat_glass_blur_radius, R.string.cat_glass_blur_radius_s, R.drawable.ic_ui_tune, 18, 4, 40, 1)),
                new Entry[]{choice("restore_experiments_mode", S_APP, R.string.cat_restore_experiments_mode, R.string.cat_restore_experiments_mode_s, R.drawable.ic_ui_restart, 0,
                        R.string.security_restore_full, R.string.security_restore_merge, R.string.security_restore_merge_overwrite)},
                hook("ResumePrompt", new Entry[]{boolOn("myinsta_resume", S_APP, R.string.cat_myinsta_resume, R.string.cat_myinsta_resume_s, R.drawable.ic_ui_refresh)}));
    }

    /** A top-level switch that is on by default. */
    private static Entry boolOn(String key, String section, int label, int summary, int icon) {
        return new Entry(key, section, Type.BOOL, label, summary, icon, 1, null, null, null, CURRENT_RELEASE, false);
    }
}
