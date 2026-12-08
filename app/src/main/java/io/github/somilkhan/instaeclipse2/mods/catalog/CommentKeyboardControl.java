package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.app.Activity;
import android.app.Application;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Open comments without the keyboard": Instagram focuses the comment field when the comment
 * sheet opens, which pops up the keyboard over the comments.
 *
 * <p>Eclipse remembers where the last finger-down landed (Activity.dispatchTouchEvent, a
 * framework method). When the comment field ({@code layout_comment_thread_edittext[_multiline]}
 * on 457) gains focus and that touch was not on the field, the focus came from Instagram, not
 * the user: focus is cleared and the keyboard hidden. Tapping the field works as usual.
 */
public final class CommentKeyboardControl {

    static final String KEY = "comments_without_keyboard";
    private static final String TAG = "(InstaEclipse | CommentKeyboard): ";
    /** A tap older than this does not count as "the user just tapped the field". */
    static final long TAP_WINDOW_MS = 1500;

    private static final Map<Activity, Boolean> WATCHED = new WeakHashMap<>();
    private static volatile float downX = -1, downY = -1;
    private static volatile long downAt;
    private static int fieldId = -1, multilineId = -1;
    private static boolean registered;

    private CommentKeyboardControl() { }

    public static synchronized void register(Application app) {
        if (registered || app == null) return;
        registered = true;
        try {
            XC_MethodHook track = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    MotionEvent e = (MotionEvent) param.args[0];
                    if (e != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        downX = e.getRawX();
                        downY = e.getRawY();
                        downAt = e.getEventTime();
                    }
                }
            };
            XposedHelpers.findAndHookMethod(Activity.class, "dispatchTouchEvent", MotionEvent.class, track);
            XposedHelpers.findAndHookMethod(android.app.Dialog.class, "dispatchTouchEvent", MotionEvent.class, track);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ touch tracking: " + t);
            return;
        }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity a) {
                if (a.getWindow() == null || WATCHED.put(a, Boolean.TRUE) != null) return;
                a.getWindow().getDecorView().getViewTreeObserver()
                        .addOnGlobalFocusChangeListener((oldFocus, newFocus) -> focused(newFocus));
            }
            @Override public void onActivityDestroyed(Activity a) { WATCHED.remove(a); }
            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityPaused(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
        });
        FeatureStatusTracker.setHooked("CommentsWithoutKeyboard");
        ModuleLog.line(TAG + "✅ watching comment field focus");
    }

    /** Pure decision, unit-tested: did the user's last finger-down land on the field just now? */
    static boolean userTapped(long now, long tapAt, float x, float y, Rect field) {
        return tapAt > 0 && now - tapAt <= TAP_WINDOW_MS && field != null && field.contains((int) x, (int) y);
    }

    private static void focused(View v) {
        if (v == null || !FeatureCatalog.on(KEY) || !isCommentField(v)) return;
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        Rect r = new Rect(loc[0], loc[1], loc[0] + v.getWidth(), loc[1] + v.getHeight());
        if (userTapped(SystemClock.uptimeMillis(), downAt, downX, downY, r)) return;
        v.post(() -> {
            v.clearFocus();
            InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        });
    }

    private static boolean isCommentField(View v) {
        if (fieldId == -1) {
            String pkg = v.getContext().getPackageName();
            fieldId = v.getResources().getIdentifier("layout_comment_thread_edittext", "id", pkg);
            multilineId = v.getResources().getIdentifier("layout_comment_thread_edittext_multiline", "id", pkg);
        }
        int id = v.getId();
        return id != View.NO_ID && (id == fieldId || id == multilineId);
    }
}
