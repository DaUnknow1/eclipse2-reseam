package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Build;
import android.os.SystemClock;
import android.text.InputType;
import android.widget.EditText;

import java.lang.reflect.Method;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.mods.ui.LockDirectMessagesHook;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * biometric_unsent: the unsent-messages log opens only after unlocking. Uses the shared
 * security LockGate (mods.security.LockGate.require / isUnlocked, called by reflection so this
 * batch builds before it lands); without it, falls back to the Eclipse DM passcode
 * (LockDirectMessagesHook.checkPass) or the device lock / biometric prompt, unlocked for 60 s.
 */
public final class UnsentGate {
    static final String STATUS = "UnsentLock";
    public static final String KEY = "biometric_unsent";
    private static final String LOCK_GATE = "io.github.somilkhan.instaeclipse2.mods.security.LockGate";
    private static final UnlockWindow window = new UnlockWindow(UnlockWindow.DEFAULT_MS);
    private static volatile boolean observed;

    private UnsentGate() {}

    /**
     * True if the viewer may open now. Otherwise starts the unlock and returns false; after a
     * successful unlock {@code retry} runs on the UI thread.
     */
    public static boolean pass(Context ctx, Runnable retry) {
        if (!FeatureCatalog.on(KEY)) return true;
        if (!observed) { observed = true; FeatureStatusTracker.setRuntimeObserved(STATUS); }
        Boolean shared = sharedIsUnlocked();
        if (Boolean.TRUE.equals(shared)) return true;
        if (shared == null && window.isUnlocked(SystemClock.elapsedRealtime())) return true;
        if (shared != null && sharedRequire(ctx, retry)) return false;
        fallback(ctx, retry);
        return false;
    }

    static void markInstalled() {
        FeatureStatusTracker.setHooked(STATUS);
    }

    private static Boolean sharedIsUnlocked() {
        try {
            Class<?> c = Class.forName(LOCK_GATE, true, UnsentGate.class.getClassLoader());
            Method m = c.getMethod("isUnlocked", String.class);
            return (Boolean) m.invoke(null, KEY);
        } catch (Throwable t) { return null; }
    }

    private static boolean sharedRequire(Context ctx, Runnable ok) {
        try {
            Class<?> c = Class.forName(LOCK_GATE, true, UnsentGate.class.getClassLoader());
            c.getMethod("require", Context.class, String.class, Runnable.class).invoke(null, ctx, KEY, ok);
            return true;
        } catch (Throwable t) {
            ModuleLog.line("(IE|UnsentLock) shared lock unavailable, using fallback");
            return false;
        }
    }

    private static Activity activityOf(Context ctx) {
        for (Context c = ctx; c instanceof ContextWrapper; c = ((ContextWrapper) c).getBaseContext())
            if (c instanceof Activity) return (Activity) c;
        return UIHookManager.getCurrentActivity();
    }

    private static void unlocked(Activity a, Runnable retry) {
        window.unlock(SystemClock.elapsedRealtime());
        a.runOnUiThread(retry);
    }

    private static void fallback(Context ctx, Runnable retry) {
        Activity a = activityOf(ctx);
        if (a == null) return;
        boolean hasPass = FeatureFlags.lockDirectPasscode != null && !FeatureFlags.lockDirectPasscode.isEmpty();
        if (hasPass) { passcode(a, retry); return; }
        if (!deviceLock(a, retry)) {
            IeDialog d = new IeDialog(a).title(I18n.t(a, R.string.alerts_unsent_locked))
                    .message(I18n.t(a, R.string.alerts_unsent_no_lock));
            d.primary(I18n.t(a, R.string.alerts_close), null);
            d.show();
        }
    }

    private static void passcode(Activity a, Runnable retry) {
        IeDialog d = new IeDialog(a).title(I18n.t(a, R.string.alerts_unsent_locked))
                .message(I18n.t(a, R.string.alerts_unsent_enter_pass));
        EditText in = d.input(I18n.t(a, R.string.alerts_unsent_pass_hint));
        in.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        d.primaryKeepOpen(I18n.t(a, R.string.alerts_unlock), () -> {
            if (LockDirectMessagesHook.checkPass(in.getText().toString())) {
                d.dismiss();
                unlocked(a, retry);
            } else {
                in.setText("");
                in.setError(LockDirectMessagesHook.failureText(a));
            }
        });
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && FeatureFlags.lockUseFingerprint)
            d.secondary(I18n.t(a, R.string.alerts_unlock_device), () -> deviceLock(a, retry));
        else d.secondary(I18n.t(a, R.string.alerts_cancel), null);
        d.show();
    }

    /** Biometric or device PIN/pattern prompt (Android 11+). False if the device has no screen lock. */
    @android.annotation.SuppressLint("MissingPermission") // runs in Instagram, which holds USE_BIOMETRIC
    private static boolean deviceLock(Activity a, Runnable retry) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false;
        try {
            KeyguardManager km = a.getSystemService(KeyguardManager.class);
            if (km == null || !km.isDeviceSecure()) return false;
            android.hardware.biometrics.BiometricPrompt prompt = new android.hardware.biometrics.BiometricPrompt.Builder(a)
                    .setTitle(I18n.t(a, R.string.alerts_unsent_locked))
                    .setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
                            | android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                    .build();
            prompt.authenticate(new android.os.CancellationSignal(), a.getMainExecutor(),
                    new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r) {
                            unlocked(a, retry);
                        }
                    });
            return true;
        } catch (Throwable t) {
            ModuleLog.line("(IE|UnsentLock) device prompt failed: " + t.getClass().getSimpleName());
            return false;
        }
    }

    /** Lock again (e.g. when Instagram goes to the background). */
    static void relock() { window.relock(); }
}
