package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.Ringtone;

import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * One owner for the framework hooks of this batch: every notification Instagram posts
 * (NotificationManager.notify, Service.startForeground) passes through the call silencer and the
 * per-chat sound router; the incoming-call activity and in-app ringtone are checked for disable_calls.
 * Framework classes are stable, so no DexKit lookup is needed here.
 */
final class NotificationRouter {
    private NotificationRouter() {}

    static void install() {
        boolean notifyOk = false, fgsOk = false;
        try {
            XposedHelpers.findAndHookMethod(NotificationManager.class, "notify", String.class, int.class, Notification.class,
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam p) {
                            Notification out = route((Notification) p.args[2], (String) p.args[0]);
                            if (out != null) p.args[2] = out;
                        }
                    });
            notifyOk = true;
        } catch (Throwable t) { ModuleLog.line("(IE|Alerts) notify hook failed"); }
        try {
            XposedBridge.hookAllMethods(Service.class, "startForeground", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (p.args.length < 2 || !(p.args[1] instanceof Notification)) return;
                    if (!FeatureCatalog.on(CallSilencer.KEY)) return;
                    Notification out = CallSilencer.route(ctx(), (Notification) p.args[1]);
                    if (out != null) p.args[1] = out;
                }
            });
            fgsOk = true;
        } catch (Throwable t) { ModuleLog.line("(IE|Alerts) startForeground hook failed"); }
        try {
            XposedBridge.hookAllMethods(Activity.class, "onCreate", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.thisObject.getClass().getName().endsWith("RtcCallActivity"))
                        CallSilencer.onActivityCreated((Activity) p.thisObject);
                }
            });
            XposedBridge.hookAllMethods(Ringtone.class, "play", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    if (!FeatureCatalog.on(CallSilencer.KEY) || !CallSilencer.recentlySilenced()) return;
                    AudioAttributes aa = ((Ringtone) p.thisObject).getAudioAttributes();
                    if (aa != null && aa.getUsage() == AudioAttributes.USAGE_NOTIFICATION_RINGTONE) p.setResult(null);
                }
            });
        } catch (Throwable t) { ModuleLog.line("(IE|Alerts) call screen hook failed"); }
        if (notifyOk) FeatureStatusTracker.setHooked(ChatSounds.STATUS);
        else FeatureStatusTracker.setBroken(ChatSounds.STATUS, "notify hook failed");
        if (notifyOk || fgsOk) FeatureStatusTracker.setHooked(CallSilencer.STATUS);
        else FeatureStatusTracker.setBroken(CallSilencer.STATUS, "notification hooks failed");
    }

    static Context ctx() { return AndroidAppHelper.currentApplication(); }

    private static Notification route(Notification n, String tag) {
        if (n == null || UnsentAlerts.isOurs(n)) return null;
        Context c = ctx();
        if (c == null) return null;
        try {
            Notification out = CallSilencer.route(c, n);
            if (out != null) return out;
            return ChatSounds.route(c, n, tag);
        } catch (Throwable t) { return null; }
    }

}
