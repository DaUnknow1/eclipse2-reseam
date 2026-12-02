package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SystemClock;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * disable_calls: incoming Instagram calls stop ringing and no longer take over the screen. The
 * ringing call notification (457: RtcCallNotificationFactory, CallStyle.forIncomingCall on channel
 * "ig_direct_video_chat" with a full-screen intent) is replaced by a quiet notification on an
 * Eclipse "Silenced calls" channel that keeps Answer / Decline, and the incoming-call screen
 * (RtcCallActivity, action "rtc_call_activity_intent_action_incoming_call") is closed when it opens.
 */
final class CallSilencer {
    static final String STATUS = "DisableCalls";
    static final String KEY = "disable_calls";
    static final String CHANNEL = "eclipse_calls_silenced";
    private static volatile long lastSilenced;
    private static volatile boolean observed;

    private CallSilencer() {}

    static boolean recentlySilenced() {
        return lastSilenced != 0 && SystemClock.elapsedRealtime() - lastSilenced < 90_000;
    }

    static Notification route(Context ctx, Notification n) {
        if (!FeatureCatalog.on(KEY) || n == null) return null;
        Bundle x = n.extras;
        Parcelable answer = x == null ? null : x.getParcelable(Notification.EXTRA_ANSWER_INTENT);
        if (!CallRules.isIncomingCall(n.getChannelId(), n.category, n.fullScreenIntent != null, answer != null)) return null;
        try {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, I18n.t(ctx, R.string.alerts_channel_calls), NotificationManager.IMPORTANCE_LOW);
                ch.setSound(null, null);
                ch.enableVibration(false);
                nm.createNotificationChannel(ch);
            }
            CharSequence title = x == null ? null : x.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence text = x == null ? null : x.getCharSequence(Notification.EXTRA_TEXT);
            Notification.Builder b = new Notification.Builder(ctx, CHANNEL)
                    .setSmallIcon(n.getSmallIcon() != null ? n.getSmallIcon() : android.graphics.drawable.Icon.createWithResource("android", android.R.drawable.sym_call_incoming))
                    .setContentTitle(title == null ? I18n.t(ctx, R.string.alerts_call_silenced_title) : title)
                    .setContentText(I18n.t(ctx, R.string.alerts_call_silenced_text, text == null ? "" : text))
                    .setCategory(Notification.CATEGORY_MISSED_CALL)
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(true);
            if (n.contentIntent != null) b.setContentIntent(n.contentIntent);
            if (n.deleteIntent != null) b.setDeleteIntent(n.deleteIntent);
            if (n.getTimeoutAfter() > 0) b.setTimeoutAfter(n.getTimeoutAfter());
            Parcelable decline = x == null ? null : x.getParcelable(Notification.EXTRA_DECLINE_INTENT);
            if (decline == null && x != null) decline = x.getParcelable(Notification.EXTRA_HANG_UP_INTENT);
            if (decline instanceof PendingIntent) b.addAction(new Notification.Action.Builder(null, I18n.t(ctx, R.string.alerts_call_decline), (PendingIntent) decline).build());
            if (answer instanceof PendingIntent) b.addAction(new Notification.Action.Builder(null, I18n.t(ctx, R.string.alerts_call_answer), (PendingIntent) answer).build());
            else if (n.actions != null) for (Notification.Action a : n.actions) b.addAction(a);
            lastSilenced = SystemClock.elapsedRealtime();
            if (!observed) {
                observed = true;
                FeatureStatusTracker.setRuntimeObserved(STATUS);
                ModuleLog.line("(IE|Calls) incoming call notification silenced");
            }
            return b.build();
        } catch (Throwable t) {
            ModuleLog.line("(IE|Calls) silence failed: " + t.getClass().getSimpleName());
            return null;
        }
    }

    /** Close the incoming-call screen right after it is created. */
    static void onActivityCreated(Activity a) {
        if (!FeatureCatalog.on(KEY)) return;
        Intent i = a.getIntent();
        if (i == null || !CallRules.isIncomingCallScreen(a.getClass().getName(), i.getAction())) return;
        lastSilenced = SystemClock.elapsedRealtime();
        a.finish();
        ModuleLog.line("(IE|Calls) incoming call screen closed");
    }
}
