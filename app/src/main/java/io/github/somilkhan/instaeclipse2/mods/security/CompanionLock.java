package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;

/**
 * "Protect Eclipse settings" in the companion app: while the catalog switch
 * {@code biometric_settings} is on, the companion opens behind a lock screen that asks for
 * fingerprint / face or the device screen lock. The Eclipse passcode is not available here (its
 * hash never leaves Instagram), so the device screen lock is always allowed when no biometric is
 * enrolled. The unlock lasts for the foreground session, with the same grace period as Instagram.
 *
 * <p>Called once from {@code MainActivity.onCreate}.
 */
public final class CompanionLock {
    private CompanionLock() {}

    private static final String TAG = "ie_companion_lock";
    private static volatile boolean inCompanion;
    private static volatile boolean effectiveCredential;
    private static volatile SharedPreferences prefs;
    private static long unlockedEpoch = -1;
    private static boolean callbacks;

    static boolean inCompanion() { return inCompanion; }

    static boolean deviceCredentialAllowed() { return effectiveCredential; }

    static int graceSeconds() {
        SharedPreferences p = prefs;
        if (p == null) return 0;
        try {
            return LockPolicy.graceSeconds(p.getBoolean("biometric_app_grace", false),
                    p.getInt("biometric_app_grace_seconds", LockPolicy.GRACE_DEFAULT));
        } catch (ClassCastException e) { return 0; }
    }

    private static boolean enabled() {
        SharedPreferences p = prefs;
        try { return p != null && p.getBoolean("biometric_settings", false); }
        catch (ClassCastException e) { return false; }
    }

    /** Arms the companion lock for {@code a} and every later companion activity. */
    public static void attach(Activity a) {
        if (a == null) return;
        inCompanion = true;
        if (prefs == null) prefs = CommonUtils.companionCache(a);
        Application app = a.getApplication();
        LockSession.track(app, true);
        if (!callbacks && app != null) {
            callbacks = true;
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity act) { gate(act); }
                @Override public void onActivityCreated(Activity act, Bundle b) {}
                @Override public void onActivityStarted(Activity act) {}
                @Override public void onActivityPaused(Activity act) {}
                @Override public void onActivityStopped(Activity act) {}
                @Override public void onActivitySaveInstanceState(Activity act, Bundle b) {}
                @Override public void onActivityDestroyed(Activity act) {}
            });
        }
        // The first gate runs from onActivityResumed of this same activity.
    }

    private static void gate(Activity a) {
        ViewGroup content = a.findViewById(android.R.id.content);
        if (content == null) return;
        View existing = content.findViewWithTag(TAG);
        boolean locked = enabled() && unlockedEpoch != LockSession.epoch();
        if (!locked) { if (existing != null) content.removeView(existing); return; }
        boolean bio = BiometricAuth.available(a, false);
        effectiveCredential = LockPolicy.companionAllowsCredential(dcPref(), bio);
        if (!BiometricAuth.available(a, effectiveCredential)) {
            // No biometric and no screen lock on this device: nothing can verify the user.
            IeToast.makeText(a, BiometricAuth.s(a, R.string.security_companion_no_secret,
                    "Set a screen lock on this device to protect Eclipse settings"), Toast.LENGTH_LONG).show();
            return;
        }
        // Prompt only when the overlay goes up; after a cancel the user taps Unlock (no prompt loop
        // from the resume that follows the system dialog).
        if (existing == null) { content.addView(overlay(a)); prompt(a); }
    }

    private static boolean dcPref() {
        try { return prefs != null && prefs.getBoolean("biometric_device_credential", false); }
        catch (ClassCastException e) { return false; }
    }

    private static void prompt(Activity a) {
        BiometricAuth.prompt(a, BiometricAuth.s(a, R.string.security_companion_title, "Eclipse 2 is locked"), () -> {
            unlockedEpoch = LockSession.epoch();
            ViewGroup content = a.findViewById(android.R.id.content);
            View o = content == null ? null : content.findViewWithTag(TAG);
            if (o != null) content.removeView(o);
        }, null);
    }

    private static View overlay(Activity a) {
        float d = a.getResources().getDisplayMetrics().density;
        FrameLayout root = new FrameLayout(a);
        root.setTag(TAG);
        root.setClickable(true);
        root.setFocusable(true);
        root.setBackgroundColor(0xFF000000);
        root.setElevation(100 * d);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView icon = new ImageView(a);
        icon.setImageResource(R.drawable.ic_ui_lock);
        icon.setColorFilter(Color.WHITE);
        col.addView(icon, new LinearLayout.LayoutParams((int) (56 * d), (int) (56 * d)));
        TextView title = new TextView(a);
        title.setText(BiometricAuth.s(a, R.string.security_companion_title, "Eclipse 2 is locked"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, (int) (16 * d), 0, (int) (24 * d));
        col.addView(title);
        TextView unlock = new TextView(a);
        unlock.setText(BiometricAuth.s(a, R.string.security_unlock, "Unlock"));
        unlock.setTextColor(Color.WHITE);
        unlock.setTextSize(16);
        unlock.setGravity(Gravity.CENTER);
        unlock.setMinHeight((int) (48 * d));
        unlock.setPadding((int) (32 * d), (int) (12 * d), (int) (32 * d), (int) (12 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0A84FF);
        bg.setCornerRadius(24 * d);
        unlock.setBackground(bg);
        unlock.setOnClickListener(v -> prompt(a));
        col.addView(unlock);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        root.addView(col, lp);
        root.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        return root;
    }
}
