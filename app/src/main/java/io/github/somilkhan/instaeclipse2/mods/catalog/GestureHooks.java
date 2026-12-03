package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindClass;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.ClassMatcher;
import org.luckypray.dexkit.query.matchers.FieldMatcher;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.ClassData;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;

/**
 * Gesture switches. Each install is independent and reports its own status key.
 *
 * <p>Targets on 457.0.0.55.73:
 * <ul>
 *   <li>Pull to refresh: {@code RefreshableNestedScrollingParent.onStartNestedScroll} (Home, tagged by
 *   {@code setSourceIdentifier("main_feed_fragment_pull_to_refresh")}, and Explore) and the androidx
 *   SwipeRefreshLayout behind {@code IgSwipeRefreshLayout} (Reels: {@code ClipsSwipeRefreshLayout}).</li>
 *   <li>Swipe between tabs: {@code RecyclerView.onInterceptTouchEvent/onTouchEvent} of the
 *   {@code swipeable_nav_view_pager_inner_recycler_view} pager.</li>
 *   <li>Home re-tap and Back: the main feed fragment (X.06HA) takes a reason enum (X.0WzR: HOME_PRESS,
 *   LOGO_PRESS, BACK_BUTTON_PRESS, ...) for scroll-to-top-and-refresh, and owns onBackPressed.</li>
 *   <li>Pinch zoom: the ScaleGestureDetector listener that fans out to zoomable media (X.02p2 shape:
 *   fields ScaleGestureDetector + Set).</li>
 *   <li>Long-press preview: grid peek controllers' {@code (MotionEvent, View, ?, String, int)Z} touch
 *   handler.</li>
 * </ul>
 */
public class GestureHooks {

    private static final String TAG = "(InstaEclipse | Gestures): ";
    private static final String FEED_SOURCE = "main_feed_fragment_pull_to_refresh";
    private static final String CLIPS_REFRESH = "instagram.features.clips.viewer.ui.ClipsSwipeRefreshLayout";
    private static final Map<View, Boolean> FEED_REFRESH = new WeakHashMap<>();
    private static int navPagerId = -1, exploreParentId = -1, exploreBarId = -1;

    // ---------------- pull to refresh ----------------

    public void installPullToRefresh() {
        try {
            ClassLoader cl = Module.hostClassLoader;
            Class<?> rnsp = XposedHelpers.findClass("com.instagram.ui.widget.refresh.RefreshableNestedScrollingParent", cl);
            XposedHelpers.findAndHookMethod(rnsp, "setSourceIdentifier", String.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    synchronized (FEED_REFRESH) {
                        if (FEED_SOURCE.equals(param.args[0])) FEED_REFRESH.put((View) param.thisObject, true);
                        else FEED_REFRESH.remove((View) param.thisObject);
                    }
                }
            });
            XC_MethodHook block = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("disable_pull_to_refresh")) return;
                    if (refreshScreen((View) param.thisObject)) param.setResult(false);
                }
            };
            XposedHelpers.findAndHookMethod(rnsp, "onStartNestedScroll", View.class, View.class, int.class, block);
            Class<?> swipe = XposedHelpers.findClass("com.instagram.ui.widget.refresh.IgSwipeRefreshLayout", cl).getSuperclass();
            XposedHelpers.findAndHookMethod(swipe, "onStartNestedScroll", View.class, View.class, int.class, block);
            ModuleLog.line(TAG + "✅ Hooked pull to refresh (" + swipe.getName() + ")");
            FeatureStatusTracker.setHooked("DisablePullToRefresh");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ pull to refresh: " + t);
        }
    }

    static boolean refreshScreen(View v) {
        synchronized (FEED_REFRESH) {
            if (FEED_REFRESH.containsKey(v)) return true;
        }
        for (Class<?> c = v.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
            if (CLIPS_REFRESH.equals(c.getName())) return true;
        }
        return explore(v);
    }

    private static boolean explore(View v) {
        if (exploreParentId == -1) {
            exploreParentId = id(v, "layout_recyclerview_parent_container");
            exploreBarId = id(v, "explore_action_bar");
        }
        if (exploreParentId == 0 || exploreBarId == 0) return false;
        for (View cur = v; cur != null; ) {
            if (cur.getId() == exploreParentId) return cur.findViewById(exploreBarId) != null;
            ViewParent p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return false;
    }

    private static int id(View v, String name) {
        return v.getResources().getIdentifier(name, "id", v.getContext().getPackageName());
    }

    // ---------------- confirm before pull to refresh ----------------

    private static final ThreadLocal<Boolean> IN_RELEASE = new ThreadLocal<>();
    private static volatile boolean confirmed;

    /**
     * 457: {@code RefreshableNestedScrollingParent.A01()} runs on release and calls
     * {@code setRefreshing(true)} past the threshold; the Reels {@code IgSwipeRefreshLayout} base
     * ({@code X.044K}, androidx SwipeRefreshLayout shape) does it in {@code finishSpinner(float)}
     * (the only {@code (F)V} there that starts an Animation). Past the threshold the pull springs
     * back instead and a dialog asks; Refresh replays the call.
     */
    public void installConfirmRefresh(DexKitBridge bridge) {
        int hooks = 0;
        ClassLoader cl = Module.hostClassLoader;
        try {
            Class<?> rnsp = XposedHelpers.findClass("com.instagram.ui.widget.refresh.RefreshableNestedScrollingParent", cl);
            XposedHelpers.findAndHookMethod(rnsp, "A01", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) { IN_RELEASE.set(Boolean.TRUE); }
                @Override protected void afterHookedMethod(MethodHookParam param) { IN_RELEASE.remove(); }
            });
            XposedHelpers.findAndHookMethod(rnsp, "setRefreshing", boolean.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (IN_RELEASE.get() == null || !(Boolean) param.args[0]) return;
                    View v = (View) param.thisObject;
                    if (!askFirst(FeatureCatalog.on("confirm_refresh"), confirmed, refreshScreen(v))) return;
                    param.args[0] = false;
                    ask(v, () -> XposedHelpers.callMethod(v, "setRefreshing", true));
                }
            });
            hooks += 2;
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ confirm refresh (feed): " + t);
        }
        try {
            final Method finish = DexKitCache.method("Gestures_FinishSpinner", cl, () -> {
                Class<?> swipe = XposedHelpers.findClass("com.instagram.ui.widget.refresh.IgSwipeRefreshLayout", cl).getSuperclass();
                for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .declaredClass(swipe.getName()).paramTypes("float").returnType("void")
                        .addInvoke(MethodMatcher.create().declaredClass("android.view.animation.Animation").name("setDuration"))))) {
                    return md.getMethodInstance(cl);
                }
                return null;
            });
            if (finish != null) {
                finish.setAccessible(true);
                XposedBridge.hookMethod(finish, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                        View v = (View) param.thisObject;
                        if (!askFirst(FeatureCatalog.on("confirm_refresh"), confirmed, refreshScreen(v))) return;
                        float pulled = (Float) param.args[0];
                        param.args[0] = 0f; // below any threshold: springs back, no refresh
                        ask(v, () -> {
                            try { finish.invoke(v, pulled); } catch (Throwable t) { ModuleLog.line(TAG + "⚠️ replay: " + t); }
                        });
                    }
                });
                hooks++;
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ confirm refresh (reels): " + t);
        }
        ModuleLog.line(TAG + (hooks > 0 ? "✅ " : "❌ ") + "confirm refresh: " + hooks + " hook(s)");
        if (hooks > 0) FeatureStatusTracker.setHooked("ConfirmRefresh");
    }

    /** Pure decision, unit-tested: ask only on Feed/Explore/Reels and not while replaying a yes. */
    static boolean askFirst(boolean on, boolean replaying, boolean refreshScreen) {
        return on && !replaying && refreshScreen;
    }

    private static void ask(View v, Runnable refresh) {
        v.post(() -> {
            try {
                android.content.Context c = v.getContext();
                new android.app.AlertDialog.Builder(c)
                        .setMessage(io.github.somilkhan.instaeclipse2.utils.i18n.I18n.t(c, io.github.somilkhan.instaeclipse2.R.string.cat_confirm_refresh_q))
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(io.github.somilkhan.instaeclipse2.utils.i18n.I18n.t(c, io.github.somilkhan.instaeclipse2.R.string.cat_confirm_refresh_yes), (d, w) -> {
                            confirmed = true;
                            try { refresh.run(); } finally { confirmed = false; }
                        })
                        .show();
            } catch (Throwable t) {
                ModuleLog.line(TAG + "⚠️ confirm dialog: " + t);
            }
        });
    }

    // ---------------- swipe between tabs ----------------

    public void installSwipeNavigation() {
        try {
            Class<?> rv = XposedHelpers.findClass("androidx.recyclerview.widget.RecyclerView", Module.hostClassLoader);
            XC_MethodHook block = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("disable_swipe_to_navigate")) return;
                    View v = (View) param.thisObject;
                    if (navPagerId == -1) navPagerId = id(v, "swipeable_nav_view_pager_inner_recycler_view");
                    if (navPagerId > 0 && v.getId() == navPagerId) param.setResult(false);
                }
            };
            XposedHelpers.findAndHookMethod(rv, "onInterceptTouchEvent", MotionEvent.class, block);
            XposedHelpers.findAndHookMethod(rv, "onTouchEvent", MotionEvent.class, block);
            ModuleLog.line(TAG + "✅ Hooked swipe navigation");
            FeatureStatusTracker.setHooked("DisableSwipeNavigation");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ swipe navigation: " + t);
        }
    }

    // ---------------- Home re-tap and Back ----------------

    public void installHomeTab(DexKitBridge bridge) {
        try {
            ClassLoader cl = Module.hostClassLoader;
            Method retap = DexKitCache.method("Gestures_HomeRetap", cl, () -> {
                List<ClassData> enums = Dex.kit().findClass(FindClass.create().matcher(ClassMatcher.create()
                        .superClass("java.lang.Enum").usingStrings("HOME_PRESS", "LOGO_PRESS", "BACK_BUTTON_PRESS_AT_TOP")));
                if (enums.size() != 1) {
                    ModuleLog.line(TAG + "❌ expected 1 home scroll reason enum, found " + enums.size());
                    return null;
                }
                Class<?> reason = enums.get(0).getInstance(cl);
                Method hit = null;
                int n = 0;
                for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .returnType("void").paramTypes(reason.getName())
                        .declaredClass(ClassMatcher.create().usingStrings("MAIN_FEED_FRAGMENT_CREATED"))))) {
                    Method m = md.getMethodInstance(cl);
                    if (Modifier.isStatic(m.getModifiers())) continue;
                    hit = m;
                    n++;
                }
                if (n != 1) {
                    ModuleLog.line(TAG + "❌ expected 1 home scroll-to-top handler, found " + n);
                    return null;
                }
                return hit;
            });
            if (retap == null) return;
            XposedBridge.hookMethod(retap, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (FeatureCatalog.on("disable_home_retap_refresh") && param.args[0] instanceof Enum
                            && "HOME_PRESS".equals(((Enum<?>) param.args[0]).name())) param.setResult(null);
                }
            });
            ModuleLog.line(TAG + "✅ Hooked home re-tap " + retap.getDeclaringClass().getName() + "." + retap.getName());
            FeatureStatusTracker.setHooked("KeepHomeOnRetap");

            Method back = retap.getDeclaringClass().getDeclaredMethod("onBackPressed");
            final java.lang.reflect.Field child = childBackHandler(retap.getDeclaringClass());
            XposedBridge.hookMethod(back, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    // Same order as Instagram: an open child (sheet, nested screen) handles Back first;
                    // only then do we leave instead of scrolling the feed to the top.
                    if (!FeatureCatalog.on("back_leaves_home")) return;
                    try {
                        Object c = child == null ? null : child.get(param.thisObject);
                        if (c != null && Boolean.TRUE.equals(XposedHelpers.callMethod(c, "onBackPressed"))) {
                            param.setResult(true);
                            return;
                        }
                        Object a = XposedHelpers.callMethod(param.thisObject, "getActivity");
                        if (a instanceof Activity && !((Activity) a).isFinishing() && ((Activity) a).moveTaskToBack(true)) {
                            param.setResult(true);
                        }
                    } catch (Throwable t) {
                        ModuleLog.line(TAG + "⚠️ back: " + t);
                    }
                }
            });
            ModuleLog.line(TAG + "✅ Hooked home back");
            FeatureStatusTracker.setHooked("BackLeavesHome");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ home tab: " + t);
        }
    }

    /** The fragment's own delegate field whose type declares onBackPressed()Z (X.06HA.A00 on 457). */
    private static java.lang.reflect.Field childBackHandler(Class<?> fragment) {
        for (java.lang.reflect.Field f : fragment.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
            try {
                if (f.getType().getMethod("onBackPressed").getReturnType() == boolean.class) {
                    f.setAccessible(true);
                    return f;
                }
            } catch (NoSuchMethodException ignored) {
            }
        }
        return null;
    }

    // ---------------- pinch zoom ----------------

    public void installPinchZoom(DexKitBridge bridge) {
        try {
            ClassLoader cl = Module.hostClassLoader;
            Class<?> c = DexKitCache.type("Gestures_ZoomDispatcher", cl, () -> {
                List<ClassData> found = Dex.kit().findClass(FindClass.create().matcher(ClassMatcher.create()
                        .addInterface("android.view.ScaleGestureDetector$OnScaleGestureListener")
                        .addField(FieldMatcher.create().type("android.view.ScaleGestureDetector"))
                        .addField(FieldMatcher.create().type("java.util.Set"))));
                // Exactly {ScaleGestureDetector, Set} on a plain Object: the shared dispatcher (X.03e2 on 457).
                // Excludes views that also listen for scale, e.g. the story sticker editor
                // (InteractiveDrawableContainer), which must keep pinch-to-resize.
                Class<?> hit = null;
                int n = 0;
                for (ClassData cd : found) {
                    Class<?> k = cd.getInstance(cl);
                    if (k.getSuperclass() != Object.class) continue;
                    int fields = 0;
                    for (java.lang.reflect.Field f : k.getDeclaredFields()) if (!Modifier.isStatic(f.getModifiers())) fields++;
                    if (fields != 2) continue;
                    hit = k;
                    n++;
                }
                if (n != 1) {
                    ModuleLog.line(TAG + "❌ expected 1 zoom gesture dispatcher, found " + n + " of " + found.size());
                    return null;
                }
                return hit;
            });
            if (c == null) return;
            XposedHelpers.findAndHookMethod(c, "onScaleBegin", android.view.ScaleGestureDetector.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (FeatureCatalog.on("disable_pinch_zoom")) param.setResult(false);
                }
            });
            ModuleLog.line(TAG + "✅ Hooked pinch zoom " + c.getName());
            FeatureStatusTracker.setHooked("DisablePinchZoom");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ pinch zoom: " + t);
        }
    }

    // ---------------- long-press preview ----------------

    private static long peekDown;

    public void installLongPressPreview(DexKitBridge bridge) {
        try {
            ClassLoader cl = Module.hostClassLoader;
            int n = 0;
            XC_MethodHook hook = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("disable_long_press_preview") || !(param.args[0] instanceof MotionEvent)) return;
                    MotionEvent e = (MotionEvent) param.args[0];
                    param.setResult(consumeAfterLongPress(e.getActionMasked(), e.getEventTime()));
                }
            };
            for (Method m : DexKitCache.methods("Gestures_GridPeek", cl, () -> {
                List<Method> hits = new java.util.ArrayList<>();
                for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .returnType("boolean").paramCount(5)
                        .declaredClass(ClassMatcher.create().addInterface("android.view.View$OnTouchListener"))))) {
                    Method found = md.getMethodInstance(cl);
                    Class<?>[] p = found.getParameterTypes();
                    if (Modifier.isStatic(found.getModifiers()) || p[0] != MotionEvent.class || p[1] != View.class
                            || p[3] != String.class || p[4] != int.class) continue;
                    hits.add(found);
                }
                return hits;
            })) {
                XposedBridge.hookMethod(m, hook);
                n++;
            }
            if (n == 0) {
                ModuleLog.line(TAG + "❌ no grid peek touch handlers found");
                return;
            }
            ModuleLog.line(TAG + "✅ Hooked " + n + " long-press preview handlers");
            FeatureStatusTracker.setHooked("DisableLongPressPreview");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ long-press preview: " + t);
        }
    }

    // ---------------- story swipe-up reply ----------------

    private static final ThreadLocal<Boolean> IN_STORY_FLING = new ThreadLocal<>();

    /**
     * Story viewer fling handler (X.067p.GX0 on 457: (MotionEvent, MotionEvent, Object, float,
     * float, boolean)Z, reads ReelViewerFragment.mViewPager) opens the reply composer by calling
     * its own (Integer)V method (X.067p.Gmb) once. While the switch is on, that call is skipped
     * only inside the fling; the gesture is still consumed, so nothing else opens.
     */
    public void installStorySwipeReply(DexKitBridge bridge) {
        try {
            ClassLoader cl = Module.hostClassLoader;
            // [fling handler, (Integer)V reply call]; cached together, so a warm launch does no lookup.
            List<Method> pair = DexKitCache.methods("Gestures_StorySwipeReply", cl, () -> {
                List<MethodData> flings = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .returnType("boolean")
                        .paramTypes("android.view.MotionEvent", "android.view.MotionEvent", "java.lang.Object", "float", "float", "boolean")
                        .addUsingField(FieldMatcher.create()
                                .declaredClass("instagram.features.stories.fragment.ReelViewerFragment")
                                .name("mViewPager"))));
                if (flings.size() != 1) {
                    ModuleLog.line(TAG + "❌ story swipe reply: " + flings.size() + " fling handlers");
                    return List.of();
                }
                MethodData fling = flings.get(0);
                Method openReply = null;
                for (MethodData inv : fling.getInvokes()) {
                    if (!inv.getClassName().equals(fling.getClassName()) || !"void".equals(String.valueOf(inv.getReturnTypeName()))) continue;
                    List<String> pt = inv.getParamTypeNames();
                    if (pt.size() != 1 || !"java.lang.Integer".equals(pt.get(0))) continue;
                    if (openReply != null) {
                        ModuleLog.line(TAG + "❌ story swipe reply: several (Integer)V calls in " + fling.getClassName());
                        return List.of();
                    }
                    openReply = inv.getMethodInstance(cl);
                }
                if (openReply == null) {
                    ModuleLog.line(TAG + "❌ story swipe reply: no reply call in " + fling.getClassName());
                    return List.of();
                }
                return List.of(fling.getMethodInstance(cl), openReply);
            });
            if (pair.size() != 2) return;
            Method fling = pair.get(0);
            Method openReply = pair.get(1);
            XposedBridge.hookMethod(fling, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (FeatureCatalog.on("disable_story_swipe_reply")) IN_STORY_FLING.set(Boolean.TRUE);
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) { IN_STORY_FLING.remove(); }
            });
            XposedBridge.hookMethod(openReply, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (IN_STORY_FLING.get() == Boolean.TRUE) param.setResult(null);
                }
            });
            ModuleLog.line(TAG + "✅ Hooked story swipe reply (" + fling.getDeclaringClass().getName() + "." + fling.getName()
                    + " → " + openReply.getName() + ")");
            FeatureStatusTracker.setHooked("DisableStorySwipeReply");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ story swipe reply: " + t);
        }
    }

    /** Swallow the release of a long press (so no preview opens); let short taps through as clicks. */
    static synchronized boolean consumeAfterLongPress(int action, long time) {
        if (action == MotionEvent.ACTION_DOWN) peekDown = time;
        return (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
                && time - peekDown >= ViewConfiguration.getLongPressTimeout();
    }
}
