package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.ghost.UnsentLog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * unsent_notifications / unsent_preview: a local notification when the unsent log gets a new entry
 * from someone else ("<chat>: unsent a message", plus the text when previews are on). Posted on an
 * Eclipse channel; nothing leaves the device. Listens to UnsentLog.listener.
 */
final class UnsentAlerts {
    static final String STATUS = "UnsentNotifications";
    static final String KEY = "unsent_notifications";
    static final String PREVIEW = "unsent_preview";
    static final String CHANNEL = "eclipse_unsent";
    private static final String MARK = "eclipse.unsent";
    private static volatile boolean observed;

    private UnsentAlerts() {}

    static void install() {
        UnsentLog.listener = entry -> {
            if (!FeatureCatalog.on(KEY) || UnsentOwn.isRecording()) return;
            new Handler(Looper.getMainLooper()).post(() -> post(entry));
        };
        FeatureStatusTracker.setHooked("UnsentNotifications");
    }

    static boolean isOurs(Notification n) {
        return n != null && n.extras != null && n.extras.getBoolean(MARK, false);
    }

    private static void post(UnsentLog.Entry e) {
        Context ctx = AndroidAppHelper.currentApplication();
        if (ctx == null) return;
        try {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm == null) return;
            if (nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, I18n.t(ctx, R.string.alerts_channel_unsent), NotificationManager.IMPORTANCE_DEFAULT);
                ch.setDescription(I18n.t(ctx, R.string.alerts_channel_unsent_desc));
                nm.createNotificationChannel(ch);
            }
            String who = UnsentNotice.title(e.sender, I18n.t(ctx, R.string.alerts_unsent_someone));
            String body = UnsentNotice.body(e.text, FeatureCatalog.on(PREVIEW), I18n.t(ctx, R.string.alerts_unsent_hidden));
            android.os.Bundle extra = new android.os.Bundle();
            extra.putBoolean(MARK, true);
            Notification.Builder b = new Notification.Builder(ctx, CHANNEL)
                    .setSmallIcon(android.R.drawable.stat_notify_chat)
                    .setContentTitle(I18n.t(ctx, R.string.alerts_unsent_notice_title, who))
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .addExtras(extra);
            Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
            if (launch != null) b.setContentIntent(PendingIntent.getActivity(ctx, 0x45A1, launch,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            nm.notify(MARK, UnsentNotice.id(e.thread), b.build());
            if (!observed) { observed = true; FeatureStatusTracker.setRuntimeObserved(STATUS); }
        } catch (Throwable t) {
            ModuleLog.line("(IE|UnsentAlerts) post failed: " + t.getClass().getSimpleName());
        }
    }
}
