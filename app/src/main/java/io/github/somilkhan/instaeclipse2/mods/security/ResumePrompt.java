package io.github.somilkhan.instaeclipse2.mods.security;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.util.Map;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Resume Eclipse 2" after a crash loop. Installed as a core part of the crash reporter
 * ({@code CrashReporter.resume}), so it also runs in safe mode. On the first Instagram screen of a
 * process where HookLoader is in safe mode, or has paused (quarantined) hooks the user hasn't
 * answered yet, it asks whether to resume them; Resume clears the state and restarts Instagram.
 */
public final class ResumePrompt {
    private ResumePrompt() {}

    private static final String PREFS = "eclipse2_security";
    private static final String KEY_SEEN = "resume_seen";
    private static volatile boolean registered, shown;

    public static void install() {
        tryRegister(0);
        FeatureStatusTracker.setHooked("ResumePrompt");
    }

    private static void tryRegister(int attempt) {
        if (registered) return;
        Application app = SecurityHooks.application();
        if (app == null) {
            if (attempt < 30) new Handler(Looper.getMainLooper()).postDelayed(() -> tryRegister(attempt + 1), 1000);
            return;
        }
        registered = true;
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity a) {
                if (shown) return;
                shown = true;
                new Handler(Looper.getMainLooper()).postDelayed(() -> maybeShow(a), 1200);
            }
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }

    static void maybeShow(Activity a) {
        try {
            if (a.isFinishing() || a.isDestroyed()) { shown = false; return; }
            SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            boolean safe = HookLoader.isSafeMode();
            Map<String, String> q = HookLoader.quarantined();
            ResumePolicy.Kind kind = ResumePolicy.decide(FeatureCatalog.on("myinsta_resume"), safe, q.keySet(),
                    p.getString(KEY_SEEN, ""));
            if (kind == ResumePolicy.Kind.NONE) return;
            String sig = ResumePolicy.signature(safe, q.keySet());
            String msg = kind == ResumePolicy.Kind.SAFE_MODE
                    ? BiometricAuth.s(a, R.string.security_resume_safe_msg,
                        "Instagram crashed several times in a row right after starting, so Eclipse 2 paused its features (safe mode). Resume them?")
                    : BiometricAuth.s(a, R.string.security_resume_hooks_msg,
                        "These Eclipse 2 features were paused after they crashed. Retry them?") + "\n\n" + String.join("\n", q.keySet());
            IeDialog d = new IeDialog(a)
                    .title(BiometricAuth.s(a, R.string.security_resume_title, "Resume Eclipse 2"))
                    .message(msg);
            d.secondary(BiometricAuth.s(a, R.string.security_resume_keep, "Keep paused"),
                    () -> p.edit().putString(KEY_SEEN, sig).apply());
            d.primary(BiometricAuth.s(a, R.string.security_resume_now, "Resume and restart"), () -> {
                p.edit().remove(KEY_SEEN).apply();
                if (kind == ResumePolicy.Kind.SAFE_MODE) HookLoader.exitSafeMode();
                HookLoader.resetQuarantine();
                restart(a);
            });
            d.show();
        } catch (Throwable t) {
            ModuleLog.line("(IE|Resume) ⚠️ " + t);
        }
    }

    static void restart(Activity a) {
        try {
            Intent i = a.getPackageManager().getLaunchIntentForPackage(a.getPackageName());
            if (i == null) return;
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
            Runtime.getRuntime().exit(0);
        } catch (Throwable t) {
            ModuleLog.line("(IE|Resume) restart failed: " + t);
        }
    }
}
