package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.mods.ui.LockDirectMessagesHook;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * Reusable area lock for Eclipse screens inside Instagram (History, Analyzer, Unsent log, the
 * Eclipse menu itself, ...).
 *
 * <pre>
 *   LockGate.require(ctx, "biometric_history", () -> HistoryViewer.open(ctx));
 * </pre>
 *
 * {@code areaKey} is the catalog BOOL that turns protection of the area on; while it is off the
 * action runs at once. Otherwise the user unlocks with the Eclipse passcode (shared with Lock DMs,
 * same 5-tries / 30 s lockout) or with fingerprint / face / device screen lock. An unlocked area
 * stays open for the current foreground session ({@link LockSession}), i.e. until the app leaves
 * the foreground for longer than the "Ask again after" grace period.
 */
public final class LockGate {
    private LockGate() {}

    private static final Map<String, Long> unlockedIn = new ConcurrentHashMap<>();
    private static volatile IeDialog showing;

    /** Runs {@code onOk} (UI thread) once the area {@code areaKey} is unlocked. */
    public static void require(Context context, String areaKey, Runnable onOk) {
        if (onOk == null) return;
        boolean on = areaKey != null && FeatureCatalog.on(areaKey);
        if (!on) { onOk.run(); return; }
        Activity a = activity(context);
        if (a == null) {
            // No window to ask in: fail closed (the protected screen needs a window anyway).
            ModuleLog.line("(IE|LockGate) no activity for " + areaKey + ", not opened");
            return;
        }
        if ("biometric_settings".equals(areaKey)) FeatureStatusTracker.setHooked("SettingsLock");
        LockSession.track(a.getApplication());
        boolean hasPass = FeatureFlags.lockDirectPasscode != null && !FeatureFlags.lockDirectPasscode.isEmpty();
        boolean sys = BiometricAuth.available(a, BiometricAuth.deviceCredentialAllowed());
        switch (LockPolicy.gate(true, isUnlocked(areaKey), hasPass, sys)) {
            case OPEN:
                onOk.run();
                return;
            case NO_SECRET:
                IeToast.makeText(a, BiometricAuth.s(a, R.string.security_gate_no_secret,
                        "Set a passcode in Lock settings to protect this area"), Toast.LENGTH_LONG).show();
                onOk.run();
                return;
            case SYSTEM_ONLY:
                BiometricAuth.prompt(a, title(a), () -> { markUnlocked(areaKey); onOk.run(); }, null);
                return;
            default:
                showPasscode(a, areaKey, onOk);
        }
    }

    public static boolean isUnlocked(String areaKey) {
        Long e = areaKey == null ? null : unlockedIn.get(areaKey);
        return e != null && e == LockSession.epoch();
    }

    /** Forget every area unlock (e.g. after the passcode changed). */
    public static void relock() { unlockedIn.clear(); }

    static void markUnlocked(String areaKey) { unlockedIn.put(areaKey, LockSession.epoch()); }

    private static String title(Context c) {
        return BiometricAuth.s(c, R.string.security_gate_title, "Unlock to continue");
    }

    private static void showPasscode(Activity a, String areaKey, Runnable onOk) {
        IeDialog prev = showing;
        if (prev != null && prev.isShowing()) prev.dismiss();
        IeDialog dlg = new IeDialog(a).title(title(a))
                .message(BiometricAuth.s(a, R.string.security_gate_message, "This area is protected. Enter your Eclipse passcode."));
        EditText code = dlg.input(BiometricAuth.s(a, R.string.security_gate_hint, "Passcode"));
        code.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        code.setImeOptions(EditorInfo.IME_ACTION_DONE);
        TextView error = dlg.quote("", 2);
        error.setTextColor(0xFFFF6B6B);
        error.setBackground(null);
        error.setVisibility(View.GONE);
        Runnable success = () -> {
            markUnlocked(areaKey);
            try {
                ((android.view.inputmethod.InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(code.getWindowToken(), 0);
            } catch (Throwable ignored) {}
            dlg.dismiss();
            showing = null;
            onOk.run();
        };
        Runnable attempt = () -> {
            if (LockDirectMessagesHook.checkPass(code.getText().toString())) success.run();
            else {
                code.setText("");
                error.setText(LockDirectMessagesHook.failureText(a));
                error.setVisibility(View.VISIBLE);
            }
        };
        code.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_DONE) { attempt.run(); return true; }
            return false;
        });
        dlg.secondary(BiometricAuth.s(a, R.string.security_cancel, "Cancel"), () -> showing = null);
        boolean sys = BiometricAuth.usable(a);
        if (sys) dlg.secondary(BiometricAuth.s(a, R.string.security_use_biometric, "Biometric"),
                () -> BiometricAuth.prompt(a, title(a), success, () -> showPasscode(a, areaKey, onOk)));
        dlg.primaryKeepOpen(BiometricAuth.s(a, R.string.security_unlock, "Unlock"), attempt);
        dlg.onClose(() -> showing = null);
        showing = dlg;
        dlg.show();
        if (sys) BiometricAuth.prompt(a, title(a), success, null);
    }

    static Activity activity(Context c) {
        Context x = c;
        while (x instanceof ContextWrapper && !(x instanceof Activity)) {
            Context base = ((ContextWrapper) x).getBaseContext();
            if (base == null || base == x) break;
            x = base;
        }
        if (x instanceof Activity && !((Activity) x).isFinishing()) return (Activity) x;
        try { return UIHookManager.getCurrentActivity(); } catch (Throwable t) { return null; }
    }
}
