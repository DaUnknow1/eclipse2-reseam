package io.github.somilkhan.instaeclipse2.mods.browse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * One hook on the framework Activity#dispatchTouchEvent (resolved on 457; CommentKeyboardControl
 * uses it too) for the Browse gestures:
 * <ul>
 *   <li>Pinch to zoom on Reels / in Instants: two fingers scale the video (TextureView) or photo
 *       under them; Instagram gets ACTION_CANCEL so it doesn't swipe; lifting resets.</li>
 *   <li>Swipe to advance in Instants: a horizontal fling becomes a tap on the right (next) or
 *       left (previous) edge, the viewer's own navigation.</li>
 *   <li>Long-press routes: the DM gallery button opens the Eclipse chat options; a story highlight
 *       on a profile opens the cover viewer.</li>
 *   <li>Tap a feed video to pause: Instagram pauses a video while it is pressed, so a tap on a Home
 *       feed video keeps that press held until the next touch.</li>
 * </ul>
 * Installed on demand, only when one of those switches is on.
 */
final class TouchRouter {
    private TouchRouter() {}

    private static final String TAG = "(InstaEclipse | Browse.Touch): ";
    private static Method dispatch;

    // pinch
    private static View zoomTarget;
    private static float startSpan, startScale, lastFx, lastFy;
    private static boolean zooming;
    // single pointer
    private static float downX, downY;
    private static long downAt;
    private static boolean synthetic;
    private static Runnable pendingLong;
    private static boolean swallowUntilUp;
    // feed pause: the held press
    private static MotionEvent held;
    private static Activity heldIn;

    static void install() throws Throwable {
        dispatch = Activity.class.getMethod("dispatchTouchEvent", MotionEvent.class);
        XposedHelpers.findAndHookMethod(Activity.class, "dispatchTouchEvent", MotionEvent.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (synthetic) return;
                try {
                    if (handle((Activity) param.thisObject, (MotionEvent) param.args[0])) param.setResult(true);
                } catch (Throwable t) {
                    ModuleLog.line(TAG + "⚠️ " + t);
                }
            }
        });
        ModuleLog.line(TAG + "✅ Hooked Activity.dispatchTouchEvent");
        FeatureStatusTracker.setHooked("ReelsPinchZoom");
        FeatureStatusTracker.setHooked("InstantsGestures");
        FeatureStatusTracker.setHooked("FeedTapPause");
        FeatureStatusTracker.setHooked("ChatGalleryOptions");
        FeatureStatusTracker.setHooked("HighlightCoverViewer");
    }

    /** Sends {@code e} to Instagram's own dispatch, bypassing this hook. */
    private static void send(Activity a, MotionEvent e) {
        synthetic = true;
        try {
            XposedBridge.invokeOriginalMethod(dispatch, a, new Object[]{e});
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ send: " + t);
        } finally {
            synthetic = false;
        }
    }

    private static void cancelInstagram(Activity a, MotionEvent like) {
        MotionEvent c = MotionEvent.obtain(like);
        c.setAction(MotionEvent.ACTION_CANCEL);
        send(a, c);
        c.recycle();
    }

    private static boolean handle(Activity a, MotionEvent e) {
        Surface s = SurfaceTracker.current();
        int action = e.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX(); downY = e.getRawY(); downAt = SystemClock.uptimeMillis();
            swallowUntilUp = false;
            if (held != null) {
                // The touch after a tap-pause resumes the video. On the video itself that whole
                // gesture is the "play" tap and is not passed on (it would toggle the sound).
                boolean onVideo = heldIn == a && feedVideoAt(a, e.getRawX(), e.getRawY());
                releaseHeld(e);
                if (onVideo) { swallowUntilUp = true; return true; }
            }
            armLongPress(a, s, e);
        } else if (action == MotionEvent.ACTION_MOVE && pendingLong != null) {
            float slop = ViewConfiguration.get(a).getScaledTouchSlop();
            if (Math.abs(e.getRawX() - downX) > slop || Math.abs(e.getRawY() - downY) > slop) disarm();
        }

        boolean zoomHere = (s == Surface.REELS && Keys.on(Keys.REELS_ZOOM)) || (s == Surface.INSTANTS && Keys.on(Keys.INSTANTS_ZOOM));
        if (zoomHere && pinch(a, e, s)) return true;

        if (swallowUntilUp) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) swallowUntilUp = false;
            return true;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            disarm();
            if (action == MotionEvent.ACTION_UP) {
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                long dur = SystemClock.uptimeMillis() - downAt;
                if (s == Surface.INSTANTS && Keys.on(Keys.INSTANTS_SWIPE)) {
                    int dir = ZoomMath.swipe(dx, dy, dur, a.getWindow().getDecorView().getWidth());
                    if (dir != 0) {
                        send(a, e);
                        tapEdge(a, dir > 0);
                        return true;
                    }
                }
                if (s == Surface.HOME && Keys.on(Keys.FEED_TAP_PAUSE)
                        && ZoomMath.tap(dx, dy, dur, ViewConfiguration.get(a).getScaledTouchSlop())
                        && feedVideoAt(a, e.getRawX(), e.getRawY())) {
                    // Keep Instagram's press down: the video stays paused until the next touch.
                    held = MotionEvent.obtain(e);
                    heldIn = a;
                    return true;
                }
            }
        }
        return false;
    }

    private static void releaseHeld(MotionEvent next) {
        MotionEvent up = held;
        Activity a = heldIn;
        held = null;
        heldIn = null;
        if (up == null || a == null) return;
        // The next touch resumes playback: release the held press as a cancel (no mute toggle).
        MotionEvent c = MotionEvent.obtain(up.getDownTime(), next.getEventTime(), MotionEvent.ACTION_CANCEL,
                up.getX(), up.getY(), 0);
        send(a, c);
        c.recycle();
        up.recycle();
    }

    // ---- pinch zoom ----

    private static boolean pinch(Activity a, MotionEvent e, Surface s) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_POINTER_DOWN && e.getPointerCount() == 2 && !zooming) {
            float fx = (e.getX(0) + e.getX(1)) / 2f, fy = (e.getY(0) + e.getY(1)) / 2f;
            // getRawX(int) is API 29+; minSdk is 28. Raw origin = getRawX() minus pointer 0's local X.
            float ox = e.getRawX() - e.getX(0), oy = e.getRawY() - e.getY(0);
            View t = findZoomTarget(a.getWindow().getDecorView(), (int) (ox + fx),
                    (int) (oy + fy), s == Surface.INSTANTS);
            if (t == null) return false;
            disarm();
            zoomTarget = t;
            zooming = true;
            startSpan = ZoomMath.distance(e.getX(0), e.getY(0), e.getX(1), e.getY(1));
            startScale = t.getScaleX();
            lastFx = fx; lastFy = fy;
            cancelInstagram(a, e);
            return true;
        }
        if (!zooming) return false;
        if (action == MotionEvent.ACTION_MOVE && e.getPointerCount() >= 2 && zoomTarget != null) {
            float span = ZoomMath.distance(e.getX(0), e.getY(0), e.getX(1), e.getY(1));
            float sc = ZoomMath.scale(startScale, startSpan, span);
            float fx = (e.getX(0) + e.getX(1)) / 2f, fy = (e.getY(0) + e.getY(1)) / 2f;
            View t = zoomTarget;
            t.setScaleX(sc);
            t.setScaleY(sc);
            t.setTranslationX(ZoomMath.clampShift(t.getTranslationX() + fx - lastFx, t.getWidth(), sc));
            t.setTranslationY(ZoomMath.clampShift(t.getTranslationY() + fy - lastFy, t.getHeight(), sc));
            lastFx = fx; lastFy = fy;
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            zooming = false;
            View t = zoomTarget;
            zoomTarget = null;
            if (t != null) t.animate().scaleX(1f).scaleY(1f).translationX(0f).translationY(0f).setDuration(180).start();
        }
        return true;
    }

    /** Largest TextureView (or, in Instants, ImageView) under the point. */
    static View findZoomTarget(View root, int x, int y, boolean images) {
        View[] best = {null};
        long[] area = {0};
        walk(root, x, y, images, best, area);
        return best[0];
    }

    private static void walk(View v, int x, int y, boolean images, View[] best, long[] area) {
        if (v.getVisibility() != View.VISIBLE || !hit(v, x, y)) return;
        boolean candidate = v instanceof TextureView || (images && v instanceof ImageView && ((ImageView) v).getDrawable() != null);
        if (candidate) {
            long a = (long) v.getWidth() * v.getHeight();
            if (a > area[0]) { area[0] = a; best[0] = v; }
        }
        if (v instanceof ViewGroup g) for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), x, y, images, best, area);
    }

    static boolean hit(View v, int x, int y) {
        Rect r = new Rect();
        if (!v.getGlobalVisibleRect(r)) return false;
        return r.contains(x, y);
    }

    // ---- instants swipe ----

    private static void tapEdge(Activity a, boolean next) {
        View d = a.getWindow().getDecorView();
        float x = d.getWidth() * (next ? 0.9f : 0.1f), y = d.getHeight() * 0.5f;
        long t = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, x, y, 0);
        send(a, down);
        send(a, up);
        down.recycle();
        up.recycle();
    }

    // ---- feed video under a tap ----

    private static boolean feedVideoAt(Activity a, float x, float y) {
        View d = a.getWindow().getDecorView();
        View t = findZoomTarget(d, (int) x, (int) y, false);
        return t != null && t.getWidth() >= d.getWidth() * 0.6f;
    }

    // ---- long press ----

    private static void armLongPress(Activity a, Surface s, MotionEvent e) {
        disarm();
        boolean gallery = s == Surface.THREAD && Keys.on(Keys.CHAT_GALLERY);
        boolean cover = s == Surface.PROFILE && Keys.on(Keys.HIGHLIGHT_COVER);
        if (!gallery && !cover) return;
        final int x = (int) e.getRawX(), y = (int) e.getRawY();
        final MotionEvent like = MotionEvent.obtain(e);
        long delay = Math.max(250, ViewConfiguration.getLongPressTimeout() - 80);
        pendingLong = () -> {
            pendingLong = null;
            try {
                boolean done = false;
                if (gallery) done = galleryLongPress(a, x, y);
                if (!done && cover) done = HighlightCover.open(a, x, y);
                if (done) {
                    cancelInstagram(a, like);
                    swallowUntilUp = true;
                }
            } catch (Throwable t) {
                ModuleLog.line(TAG + "⚠️ long press: " + t);
            } finally {
                like.recycle();
            }
        };
        SurfaceTracker.MAIN.postDelayed(pendingLong, delay);
    }

    private static void disarm() {
        if (pendingLong != null) SurfaceTracker.MAIN.removeCallbacks(pendingLong);
        pendingLong = null;
    }

    @SuppressLint("DiscouragedApi")
    private static boolean galleryLongPress(Activity a, int x, int y) {
        int composer = a.getResources().getIdentifier("row_thread_composer_container", "id", a.getPackageName());
        View root = composer != 0 ? a.findViewById(composer) : null;
        if (root == null || !hit(root, x, y)) return false;
        View btn = deepest(root, x, y);
        for (View v = btn; v != null && v != root; v = v.getParent() instanceof View p ? p : null) {
            if (GalleryRules.isGalleryButton(ViewFilter.name(v), describe(v))) {
                View menu = a.getWindow().getDecorView().findViewWithTag("ie_thread_menu");
                v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                if (menu != null) menu.performClick();
                else Toast.makeText(a, io.github.somilkhan.instaeclipse2.utils.i18n.I18n.t(a,
                        io.github.somilkhan.instaeclipse2.R.string.browse_no_chat_options), Toast.LENGTH_SHORT).show();
                return true;
            }
        }
        return false;
    }

    private static String describe(View v) {
        CharSequence d = v.getContentDescription();
        if (d == null && v instanceof TextView tv) d = tv.getText();
        return d == null ? null : d.toString();
    }

    static View deepest(View v, int x, int y) {
        if (v instanceof ViewGroup g) {
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View c = g.getChildAt(i);
                if (c.getVisibility() == View.VISIBLE && hit(c, x, y)) return deepest(c, x, y);
            }
        }
        return v;
    }
}
