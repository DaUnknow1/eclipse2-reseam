package io.github.somilkhan.instaeclipse2.mods.history;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import java.lang.reflect.Method;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.mods.ui.LockDirectMessagesHook;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * security_history / biometric_history: the History viewer opens only after unlocking.
 *
 * <p>Delegates to the Security batch's shared gate ({@code mods.security.LockGate.require(ctx,
 * areaKey, onOk)}: passcode sheet + biometric / device PIN, unlocked until the app goes to the
 * background) by reflection, so this batch compiles before that class lands. Without it, a local
 * gate does the same with the Eclipse passcode (LockDirectMessagesHook.checkPass, salted PBKDF2 with
 * lockout) and the platform BiometricPrompt, staying unlocked until Instagram is backgrounded.
 */
public final class HistoryLock {
    private HistoryLock() {}

    static final String GATE = "io.github.somilkhan.instaeclipse2.mods.security.LockGate";
    private static volatile boolean unlocked;
    private static volatile boolean watching;

    /** Opens the History viewer, behind the lock when it is on. */
    public static void open(Context ctx) {
        require(ctx, () -> HistoryViewer.open(ctx));
    }

    /** Area key handed to the shared gate: the biometric key when biometrics are allowed. */
    static String areaKey(boolean security, boolean biometric) {
        if (!security) return null;
        return biometric ? "biometric_history" : "security_history";
    }

    static void require(Context ctx, Runnable onOk) {
        boolean security = FeatureCatalog.on("security_history");
        String key = areaKey(security, FeatureCatalog.on("biometric_history"));
        if (key == null) { onOk.run(); return; }
        if (viaGate(ctx, key, onOk)) return;
        localGate(ctx, key.equals("biometric_history"), onOk);
    }

    private static boolean viaGate(Context ctx, String key, Runnable onOk) {
        try {
            Class<?> g = Class.forName(GATE, false, HistoryLock.class.getClassLoader());
            Method m = g.getMethod("require", Context.class, String.class, Runnable.class);
            m.invoke(null, ctx, key, onOk);
            return true;
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            return false;
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "⚠️ LockGate: " + t);
            return false;
        }
    }

    private static void localGate(Context ctx, boolean biometric, Runnable onOk) {
        Activity act = activity(ctx);
        watchBackground(act);
        if (unlocked) { onOk.run(); return; }
        boolean hasPass = FeatureFlags.lockDirectPasscode != null && !FeatureFlags.lockDirectPasscode.isEmpty();
        boolean canBio = biometric && act != null && canBiometric(act);
        Runnable ok = () -> { unlocked = true; onOk.run(); };
        if (!hasPass && !canBio) {
            Toast.makeText(ctx, I18n.t(ctx, R.string.history_lock_no_passcode), Toast.LENGTH_LONG).show();
            onOk.run();
            return;
        }
        if (!hasPass) { promptBiometric(act, ok); return; }
        IeDialog d = new IeDialog(ctx).title(I18n.t(ctx, R.string.history_lock_title));
        EditText code = d.input(I18n.t(ctx, R.string.history_lock_hint));
        code.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        d.primaryKeepOpen(I18n.t(ctx, R.string.history_lock_unlock), () -> {
            if (LockDirectMessagesHook.checkPass(code.getText().toString())) { d.dismiss(); ok.run(); }
            else {
                code.setText("");
                code.setError(LockDirectMessagesHook.lockoutSecondsLeft() > 0
                        ? LockDirectMessagesHook.failureText(ctx) : I18n.t(ctx, R.string.history_lock_wrong));
            }
        });
        if (canBio) d.secondary(I18n.t(ctx, R.string.history_lock_fingerprint),
                () -> promptBiometric(act, ok));
        else d.secondary(I18n.t(ctx, R.string.history_cancel), () -> {});
        d.show();
        if (canBio) promptBiometric(act, () -> { d.dismiss(); ok.run(); });
    }

    /** Relock when Instagram goes to the background (no activity started any more). */
    private static void watchBackground(Activity act) {
        if (watching || act == null) return;
        watching = true;
        act.getApplication().registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            int started = 1;
            @Override public void onActivityStarted(Activity a) { started++; }
            @Override public void onActivityStopped(Activity a) { if (--started <= 0) { started = 0; unlocked = false; } }
            @Override public void onActivityCreated(Activity a, android.os.Bundle b) {}
            @Override public void onActivityResumed(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, android.os.Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }

    static boolean canBiometric(Activity a) {
        try {
            android.hardware.biometrics.BiometricManager bm = a.getSystemService(android.hardware.biometrics.BiometricManager.class);
            if (bm == null) return false;
            int res = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R
                    ? bm.canAuthenticate(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    : bm.canAuthenticate();
            return res == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Throwable t) {
            return false;
        }
    }

    @android.annotation.SuppressLint("MissingPermission") // runs in Instagram, which holds USE_BIOMETRIC
    static void promptBiometric(Activity a, Runnable onSuccess) {
        try {
            android.hardware.biometrics.BiometricPrompt prompt = new android.hardware.biometrics.BiometricPrompt.Builder(a)
                    .setTitle(I18n.t(a, R.string.history_lock_title))
                    .setNegativeButton(I18n.t(a, R.string.history_cancel), a.getMainExecutor(), (d, w) -> {})
                    .build();
            prompt.authenticate(new android.os.CancellationSignal(), a.getMainExecutor(),
                    new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult r) {
                            a.runOnUiThread(onSuccess);
                        }
                    });
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "⚠️ biometric: " + t);
        }
    }

    static Activity activity(Context c) {
        for (Context k = c; k != null; k = k instanceof ContextWrapper w ? w.getBaseContext() : null)
            if (k instanceof Activity a) return a;
        return null;
    }
}
