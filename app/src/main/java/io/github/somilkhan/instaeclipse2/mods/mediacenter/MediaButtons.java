package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Toast;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindClass;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.ClassMatcher;
import org.luckypray.dexkit.query.matchers.FieldMatcher;
import org.luckypray.dexkit.query.matchers.FieldsMatcher;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.ClassData;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.mods.ui.UIHookManager;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.core.MediaFields;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.toast.IeToast;
import io.github.somilkhan.instaeclipse2.utils.ui.ResIds;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * One-tap download buttons: in the feed post action row (next to Save), in the Reels action
 * column (above the like/comment/share stack) and in the story viewer (under the header).
 * Every button calls the same download path as Eclipse's menu "Download" entry
 * ({@code SelectedMediaDownloads.captureAndShowPost}), so quality, carousel choice, folders,
 * Media Center indexing and Keep-post-date all apply.
 */
final class MediaButtons {
    private MediaButtons() {}

    static final String TAG = "(IE|MediaButtons) ";
    static final String MEDIA = "com.instagram.feed.media.Media";
    private static final String UFI_BUTTON = "com.instagram.ui.widget.bouncyufibutton.IgBouncyUfiButtonImageView";
    private static final String BUTTON_TAG = "ie_mc_download_button";

    // ── Feed ─────────────────────────────────────────────────────────────────

    /**
     * Feed UFI view holder (X.03l1 on 457): the only class whose single-View constructor looks up
     * row_feed_button_save and keeps several IgBouncyUfiButtonImageView fields.
     */
    static void installFeed(DexKitBridge bridge, ClassLoader cl) {
        Set<Class<?>> holders = new LinkedHashSet<>();
        String cached = DexKitCache.isCacheValid() ? DexKitCache.loadString("MediaCenter_FeedUfiHolder") : null;
        if (cached != null) {
            try { holders.add(Class.forName(cached, false, cl)); } catch (Throwable ignored) { }
        }
        if (holders.isEmpty()) {
            Context app = AndroidAppHelper.currentApplication();
            int save = app == null ? 0 : ResIds.id(app, "row_feed_button_save");
            if (save != 0) {
                try {
                    for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                            .name("<init>").paramTypes("android.view.View").usingNumbers(save)))) {
                        Class<?> c = Class.forName(md.getClassName(), false, cl);
                        if (ufiButtonFields(c) >= 2) holders.add(c);
                    }
                } catch (Throwable t) { ModuleLog.line(TAG + "feed numbers lookup: " + t); }
            }
            if (holders.isEmpty()) {
                try {
                    for (ClassData cd : Dex.kit().findClass(FindClass.create().matcher(ClassMatcher.create()
                            .fields(FieldsMatcher.create().add(FieldMatcher.create().type(UFI_BUTTON)))))) {
                        Class<?> c = cd.getInstance(cl);
                        if (ufiButtonFields(c) >= 3 && viewCtor(c) != null) holders.add(c);
                    }
                } catch (Throwable t) { ModuleLog.line(TAG + "feed fields lookup: " + t); }
            }
        }
        int hooked = 0;
        for (Class<?> c : holders) {
            Constructor<?> ctor = viewCtor(c);
            if (ctor == null) continue;
            XposedBridge.hookMethod(ctor, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    JitGuard.tick(p.method);
                    if (!FeatureCatalog.on(MediaCenterSink.KEY_FEED_BUTTON)) { ModuleLog.line(TAG + "feed button switch is off"); return; }
                    if (p.args[0] instanceof View root) {
                        try { Object h = p.thisObject; attachFeed(() -> findMedia(h, 3), root); } catch (Throwable t) { ModuleLog.line(TAG + "feed attach: " + t); }
                    }
                }
            });
            hooked++;
            if (DexKitCache.isCacheValid() || cached == null) DexKitCache.saveString("MediaCenter_FeedUfiHolder", c.getName());
            ModuleLog.line(TAG + "✅ feed UFI holder " + c.getName());
        }
        registerScanner();
        if (hooked > 0) FeatureStatusTracker.setHooked("FeedDownloadButton");
        else ModuleLog.line(TAG + "❌ feed UFI holder not found");
    }

    private static final int TAG_DONE = 0x7f0e0002;
    private static volatile boolean scannerOn;

    /**
     * Fallback for views that were inflated before the hooks were installed (the install sweep takes
     * tens of seconds, so existing feed rows never pass through the constructor hook again): scans the
     * visible window after layout passes and adds the feed button where it is missing.
     */
    private static void registerScanner() {
        if (scannerOn) return;
        Context app = AndroidAppHelper.currentApplication();
        if (!(app instanceof android.app.Application a)) return;
        scannerOn = true;
        a.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(android.app.Activity act) {
                final View decor = act.getWindow().getDecorView();
                final long[] last = {0};
                decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                    long now = android.os.SystemClock.uptimeMillis();
                    if (now - last[0] < 500) return;
                    last[0] = now;
                    try { scanFeed(decor); } catch (Throwable t) { ModuleLog.line(TAG + "scan: " + t); }
                });
            }
            @Override public void onActivityCreated(android.app.Activity x, android.os.Bundle b) { }
            @Override public void onActivityStarted(android.app.Activity x) { }
            @Override public void onActivityPaused(android.app.Activity x) { }
            @Override public void onActivityStopped(android.app.Activity x) { }
            @Override public void onActivitySaveInstanceState(android.app.Activity x, android.os.Bundle b) { }
            @Override public void onActivityDestroyed(android.app.Activity x) { }
        });
        ModuleLog.line(TAG + "feed scanner registered");
    }

    private static boolean scanLogged;

    private static void scanFeed(View decor) {
        if (!FeatureCatalog.on(MediaCenterSink.KEY_FEED_BUTTON)) return;
        int saveId = ResIds.id(decor.getContext(), "row_feed_button_save");
        int ufiId = ResIds.id(decor.getContext(), "clips_ufi_component");
        if (saveId == 0 && ufiId == 0) return;
        Rect vis = new Rect();
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        q.add(decor);
        int n = 0;
        while (!q.isEmpty() && n++ < 5000) {
            View v = q.poll();
            if (v.getVisibility() != View.VISIBLE) continue;
            if (ufiId != 0 && v.getId() == ufiId && v.isShown() && v.getGlobalVisibleRect(vis)
                    && FeatureCatalog.on(MediaCenterSink.KEY_REELS_BUTTON)) {
                View sh = findByDesc(v, "share", "send");
                if ((sh != null ? sh : v).getTag(TAG_DONE) == null) {
                    final View u = v;
                    try { attachReelsTo(u, u); } catch (Throwable t) { ModuleLog.line(TAG + "scan reels: " + t); }
                }
            }
            if (saveId != 0 && v.getId() == saveId && v.isShown() && v.getParent() instanceof ViewGroup parent
                    && !isLithoHost(parent)
                    && v.getTag(TAG_DONE) == null && parent.findViewWithTag(BUTTON_TAG) == null) {
                if (!scanLogged) { scanLogged = true; ModuleLog.line(TAG + "scan: feed row found without button, attaching"); }
                final View saveView = v;
                attachFeed(() -> mediaFromViewTree(saveView), parent);
            }
            if (v instanceof ViewGroup g) for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
        }
        // Stories: the button goes away with its header between stories, so put it back here.
        if (currentStoryMedia != null && decor.getContext() instanceof Activity act
                && FeatureCatalog.on(MediaCenterSink.KEY_STORY_BUTTON)) {
            try { attachStory(act, true); } catch (Throwable t) { ModuleLog.line(TAG + "scan story: " + t); }
        }
    }

    /**
     * Litho hosts reject manual addView ("Adding Views manually within LithoViews is not supported"), so
     * the feed scanner must not try them. Feed rows are Litho on 457: the feed button stays off there
     * until it has a verified placement (Beta 1 ships without it).
     */
    static boolean isLithoHost(View v) {
        for (Class<?> c = v.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("com.facebook.litho.")) return true;
        }
        return false;
    }

    private static int ufiButtonFields(Class<?> c) {
        int n = 0;
        for (Field f : c.getDeclaredFields()) if (f.getType().getName().equals(UFI_BUTTON)) n++;
        return n;
    }

    private static Constructor<?> viewCtor(Class<?> c) {
        for (Constructor<?> k : c.getDeclaredConstructors()) {
            Class<?>[] p = k.getParameterTypes();
            if (p.length == 1 && p[0] == View.class) return k;
        }
        return null;
    }

    private static void attachFeed(java.util.function.Supplier<Object> media, View root) {
        Context ctx = root.getContext();
        int saveId = ResIds.id(ctx, "row_feed_button_save");
        View save = saveId == 0 ? null : root.findViewById(saveId);
        if (save == null || !(save.getParent() instanceof ViewGroup parent)) { ModuleLog.line(TAG + "feed attach: save view missing"); return; }
        if (parent.findViewWithTag(BUTTON_TAG) != null) return;
        ModuleLog.line(TAG + "feed attach: parent=" + parent.getClass().getName());
        int color = new io.github.somilkhan.instaeclipse2.utils.dialog.IeDialog(ctx).text;
        ImageView b = button(ctx, color, 24, false);
        b.setOnClickListener(v -> download(v.getContext(), media.get(), "post"));
        if (parent.getClass().getName().contains("litho")) {
            // Litho hosts reject addView: float the button in the activity content frame instead.
            if (save.getTag(TAG_DONE) != null) return;
            View content = save.getRootView().findViewById(android.R.id.content);
            if (!(content instanceof ViewGroup cg)) { ModuleLog.line(TAG + "feed attach: no content frame"); return; }
            save.setTag(TAG_DONE, Boolean.TRUE);
            overlay(cg, save, b, dp(ctx, 40), Place.LEFT_OF);
            ModuleLog.line(TAG + "feed button floated over Litho row");
            return;
        }
        if (parent instanceof LinearLayout ll && ll.getOrientation() == LinearLayout.HORIZONTAL) {
            ViewGroup.LayoutParams slp = save.getLayoutParams();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    slp != null && slp.width > 0 ? slp.width : dp(ctx, 44), slp != null && slp.height > 0 ? slp.height : dp(ctx, 44));
            lp.gravity = android.view.Gravity.CENTER_VERTICAL;
            parent.addView(b, parent.indexOfChild(save), lp);
        } else {
            overlay(parent, save, b, dp(ctx, 40), Place.LEFT_OF);
        }
    }

    // ── Reels ────────────────────────────────────────────────────────────────

    /** ClipsViewPagerImpl.getViewAtIndex(int) → View: runs for every Reels page bind. */
    static void installReels(DexKitBridge bridge, ClassLoader cl) {
        Method bind = DexKitCache.isCacheValid() ? DexKitCache.loadMethod("MediaCenter_ReelsPage", cl) : null;
        if (bind == null) {
            try {
                outer:
                for (String marker : new String[]{"ClipsViewPagerImpl_getViewAtIndex",
                        "android_purge_26_q3_ClipsViewPagerImpl_getViewAtIndex"}) {
                    for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                            .usingStrings(marker).returnType("android.view.View")))) {
                        if (md.isConstructor()) continue;
                        bind = md.getMethodInstance(cl);
                        break outer;
                    }
                }
            } catch (Throwable t) { ModuleLog.line(TAG + "reels lookup: " + t); }
            if (bind != null) DexKitCache.saveMethod("MediaCenter_ReelsPage", bind);
        }
        if (bind == null) { ModuleLog.line(TAG + "❌ reels page bind not found"); return; }
        XposedBridge.hookMethod(bind, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                JitGuard.tick(p.method);
                if (!FeatureCatalog.on(MediaCenterSink.KEY_REELS_BUTTON)) return;
                if (p.getResult() instanceof View page) {
                    page.post(() -> { try { attachReels(page); } catch (Throwable t) { ModuleLog.line(TAG + "reels attach: " + t); } });
                }
            }
        });
        FeatureStatusTracker.setHooked("ReelsDownloadButton");
        ModuleLog.line(TAG + "✅ reels page " + bind.getDeclaringClass().getName() + "." + bind.getName());
    }

    private static void attachReels(View page) {
        Context ctx = page.getContext();
        int ufiId = ResIds.id(ctx, "clips_ufi_component");
        View ufi = ufiId == 0 ? null : page.findViewById(ufiId);
        if (ufi == null) {
            // The column may inflate after the first bind; retry once on the next layout.
            page.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                    View u = ufiId == 0 ? null : page.findViewById(ufiId);
                    if (u == null) return;
                    page.removeOnLayoutChangeListener(this);
                    attachReelsTo(page, u);
                }
            });
            return;
        }
        attachReelsTo(page, ufi);
    }

    private static void attachReelsTo(View page, View ufi) {
        ViewGroup container = container(ufi, page);
        if (container == null) return;
        View share0 = findByDesc(ufi, "share", "send");
        View holder = share0 != null ? share0 : ufi;
        if (holder.getTag(TAG_DONE) != null) return;
        holder.setTag(TAG_DONE, Boolean.TRUE);
        Context ctx = page.getContext();
        ImageView b = button(ctx, 0xFFFFFFFF, 28, true);
        b.setOnClickListener(v -> {
            Object media = findMedia(page, 3);
            if (media == null) media = mediaFromAncestors(page);
            if (media == null) media = mediaFromViewTree(page);
            download(v.getContext(), media, "reel");
        });
        View share = share0;
        if (share != null && share.getHeight() > 0 && share.getParent() instanceof ViewGroup sp) {
            // MyInsta slot: right below Share. Share and everything above it move up one slot, so
            // the buttons underneath (hide, more) keep their place and nothing is pushed off screen.
            int size = dp(ctx, 44);
            final java.util.List<View> up = new java.util.ArrayList<>();
            for (int i = 0; i < sp.getChildCount(); i++) {
                View sib = sp.getChildAt(i);
                if (sib.getVisibility() == View.GONE || sib.getTop() > share.getTop() + 2) continue;
                if (sib.getTag(0x7f0e0001) == null) sib.setTag(0x7f0e0001, Float.valueOf(sib.getTranslationY() - size));
                up.add(sib);
            }
            Runnable keep = () -> {
                for (View sib : up) {
                    Object t = sib.getTag(0x7f0e0001);
                    if (t instanceof Float f && Math.abs(sib.getTranslationY() - f) > 0.5f) sib.setTranslationY(f);
                }
            };
            keep.run();
            overlay(container, share, b, size, Place.BELOW_CENTER, keep);
            ModuleLog.line(TAG + "reels button placed under share");
        } else {
            ModuleLog.line(TAG + "reels share anchor not found, using fallback");
            overlay(container, ufi, b, dp(ctx, 44), Place.ABOVE);
            final View tagHolder = holder;
            ufi.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { }
                @Override public void onViewDetachedFromWindow(View v) { tagHolder.setTag(TAG_DONE, null); v.removeOnAttachStateChangeListener(this); }
            });
        }
    }

    private static View findByDesc(View root, String... needles) {
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        q.add(root);
        int n = 0;
        while (!q.isEmpty() && n++ < 400) {
            View v = q.poll();
            CharSequence d = v.getContentDescription();
            if (d != null && v.isClickable()) {
                String s = d.toString().toLowerCase(java.util.Locale.ROOT);
                for (String k : needles) if (s.contains(k)) return v;
            }
            if (v instanceof ViewGroup g) for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
        }
        return null;
    }

    // ── Stories ──────────────────────────────────────────────────────────────

    private static volatile Object currentStoryMedia;

    /** ReelViewerFragment.onCurrentActiveItemBound: caches the active story's Media and adds the button. */
    static void installStories(DexKitBridge bridge, ClassLoader cl) {
        java.util.List<Method> binds = DexKitCache.isCacheValid() ? DexKitCache.loadMethods("MediaCenter_StoryBound", cl) : null;
        if (binds == null || binds.isEmpty()) {
            binds = new java.util.ArrayList<>();
            try {
                for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                        .usingStrings("ReelViewerFragment.onCurrentActiveItemBound")))) {
                    if (!md.isConstructor()) binds.add(md.getMethodInstance(cl));
                }
            } catch (Throwable t) { ModuleLog.line(TAG + "story lookup: " + t); }
            if (!binds.isEmpty()) DexKitCache.saveMethods("MediaCenter_StoryBound", binds);
        }
        if (binds.isEmpty()) { ModuleLog.line(TAG + "❌ story bind not found"); return; }
        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam p) {
                JitGuard.tick(p.method);
                if (!FeatureCatalog.on(MediaCenterSink.KEY_STORY_BUTTON)) { ModuleLog.line(TAG + "story button switch is off"); return; }
                Object media = null;
                for (Object a : p.args) {
                    if (a == null) continue;
                    if (a.getClass().getName().equals("com.instagram.model.reels.ReelItem")) { media = findMedia(a, 2); break; }
                    if (a.getClass().getName().equals(MEDIA)) { media = a; break; }
                }
                if (media == null) return;
                currentStoryMedia = media;
                Activity act = UIHookManager.getCurrentActivity();
                if (act != null) act.getWindow().getDecorView().post(() -> {
                    try { attachStory(act, false); } catch (Throwable t) { ModuleLog.line(TAG + "story attach: " + t); }
                });
            }
        };
        for (Method m : binds) XposedBridge.hookMethod(m, hook);
        FeatureStatusTracker.setHooked("StoryDownloadButton");
        ModuleLog.line(TAG + "✅ story bind x" + binds.size());
    }

    private static void attachStory(Activity act, boolean quiet) {
        View header = null;
        for (String name : new String[]{"reel_viewer_header", "reel_viewer_title_row", "reel_viewer_title", "reel_viewer_media_container"}) {
            int id = ResIds.id(act, name);
            if (id == 0) continue;
            header = visibleWithId(act.getWindow().getDecorView(), id);
            if (header != null) break;
        }
        if (header == null) { if (!quiet) ModuleLog.line(TAG + "story attach: no story anchor visible"); return; }
        ViewGroup container = container(header, null);
        if (container == null && act.findViewById(android.R.id.content) instanceof ViewGroup cg) container = cg;
        if (container == null || header.getTag(TAG_DONE) != null) return;
        header.setTag(TAG_DONE, Boolean.TRUE);
        ModuleLog.line(TAG + "story button added on " + header.getClass().getSimpleName());
        ImageView b = button(act, 0xFFFFFFFF, 26, true);
        b.setOnClickListener(v -> download(v.getContext(), currentStoryMedia, "story"));
        boolean mediaFrame = header.getId() == ResIds.id(act, "reel_viewer_media_container");
        overlay(container, header, b, dp(act, 44), mediaFrame ? Place.INSIDE_TOP_END : Place.BELOW_END);
    }

    /** The on-screen view with {@code id} (the story pager keeps neighbour pages alive). */
    private static View visibleWithId(View root, int id) {
        View best = null;
        int bestArea = 0;
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        q.add(root);
        Rect r = new Rect();
        int visited = 0;
        while (!q.isEmpty() && visited++ < 6000) {
            View v = q.poll();
            if (v.getVisibility() != View.VISIBLE) continue;
            if (v.getId() == id && v.isShown() && v.getGlobalVisibleRect(r)) {
                int area = r.width() * r.height();
                if (area > bestArea) { bestArea = area; best = v; }
            }
            if (v instanceof ViewGroup g) for (int i = 0; i < g.getChildCount(); i++) q.add(g.getChildAt(i));
        }
        return best;
    }

    // ── Download ─────────────────────────────────────────────────────────────

    static void download(Context ctx, Object media, String type) {
        if (media == null) {
            IeToast.makeText(ctx, I18n.t(ctx, R.string.mediacenter_button_no_media), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Object taken = MediaFields.get(media, "taken_at");
            long ms = taken instanceof Number n ? n.longValue() : 0;
            if (ms > 0 && ms < 100000000000L) ms *= 1000L;
            MediaCenterSink.hint(MediaFields.mediaId(media), ms, MediaFields.code(media));
        } catch (Throwable ignored) { }
        try {
            downloadEntry().invoke(null, ctx, media, type);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "download: " + t);
            IeToast.makeText(ctx, I18n.t(ctx, R.string.mediacenter_button_failed), Toast.LENGTH_SHORT).show();
        }
    }

    /** The menu "Download" entry point (package-private in mods.media). */
    static Method downloadEntry() throws ReflectiveOperationException {
        Class<?> c = Class.forName("io.github.somilkhan.instaeclipse2.mods.media.SelectedMediaDownloads");
        Method m = c.getDeclaredMethod("captureAndShowPost", Context.class, Object.class, String.class);
        m.setAccessible(true);
        return m;
    }

    // ── Media lookup ─────────────────────────────────────────────────────────

    /** Breadth-limited field scan for a Media object (holders keep it a couple of hops away). */
    static Object findMedia(Object root, int depth) {
        if (root == null) return null;
        return scan(root, depth, new IdentityHashMap<>(), new int[]{0});
    }

    private static Object scan(Object o, int depth, Map<Object, Boolean> seen, int[] budget) {
        if (o == null || seen.put(o, Boolean.TRUE) != null || budget[0]++ > 4000) return null;
        Class<?> c = o.getClass();
        if (c.getName().equals(MEDIA)) return o;
        if (depth <= 0 || c.isArray() || c.getName().startsWith("java.") || c.getName().startsWith("android.")
                || c.getName().startsWith("kotlin.")) return null;
        for (Class<?> k = c; k != null && k != Object.class && !k.getName().startsWith("android."); k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(o);
                    if (v == null) continue;
                    if (v.getClass().getName().equals(MEDIA)) return v;
                } catch (Throwable ignored) { }
            }
        }
        for (Class<?> k = c; k != null && k != Object.class && !k.getName().startsWith("android."); k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive() || f.getType() == String.class) continue;
                try {
                    Object v = f.get(o);
                    if (v == null || v instanceof View || v instanceof Context) continue;
                    Object r = scan(v, depth - 1, seen, budget);
                    if (r != null) return r;
                } catch (Throwable ignored) { }
            }
        }
        return null;
    }

    /** Reels: the RecyclerView holder behind a page is reachable from the page's LayoutParams. */
    /** Media of a feed row found by scanning: view tags and layout params up the tree. */
    private static Object mediaFromViewTree(View v) {
        View cur = v;
        for (int i = 0; i < 12 && cur != null; i++) {
            Object t = cur.getTag();
            Object m = t == null ? null : findMedia(t, 3);
            if (m != null) return m;
            Object lp = cur.getLayoutParams();
            m = lp == null ? null : findMedia(lp, 3);
            if (m != null) return m;
            ViewParent p = cur.getParent();
            cur = p instanceof View pv ? pv : null;
        }
        ModuleLog.line(TAG + "feed media not found from view tree");
        return null;
    }

    private static Object mediaFromAncestors(View v) {
        View cur = v;
        for (int i = 0; i < 10 && cur != null; i++) {
            Object lp = cur.getLayoutParams();
            if (lp != null) {
                Object m = findMedia(lp, 3);
                if (m != null) return m;
            }
            ViewParent p = cur.getParent();
            cur = p instanceof View pv ? pv : null;
        }
        return null;
    }

    // ── Views ────────────────────────────────────────────────────────────────

    enum Place { LEFT_OF, ABOVE, BELOW_END, BELOW_CENTER, INSIDE_TOP_END }

    /** Nearest ancestor that can host a freely positioned child (not a list, pager or scroller). */
    private static ViewGroup container(View anchor, View stopAt) {
        ViewParent p = anchor.getParent();
        for (int i = 0; i < 10 && p instanceof ViewGroup g; i++) {
            String n = g.getClass().getName();
            boolean scroller = g instanceof android.widget.ScrollView || g instanceof android.widget.HorizontalScrollView
                    || n.contains("RecyclerView") || n.contains("ViewPager") || n.contains("NestedScroll") || n.contains("litho") || n.contains("Litho") || n.contains("ComponentHost");
            if (!scroller && (g instanceof FrameLayout || g instanceof RelativeLayout || n.contains("ConstraintLayout")))
                return g;
            if (g == stopAt) break;
            p = g.getParent();
        }
        return null;
    }

    /** Adds {@code b} to {@code container} and keeps it next to {@code anchor} on every layout. */
    private static final String LAYER_TAG = "eclipse2_button_layer";

    /**
     * One transparent layer per activity, owned by Eclipse 2, on top of the content frame. Buttons live
     * here instead of inside Instagram's own containers: Instagram removes and recycles its views by
     * index, and an extra child of ours in those containers crashed it (NullPointerException in
     * ViewGroup.dispatchDetachedFromWindow). Touches outside our buttons fall through to Instagram.
     */
    private static ViewGroup layerFor(View anchor) {
        View content = anchor.getRootView().findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup cg)) return null;
        for (int i = cg.getChildCount() - 1; i >= 0; i--) {
            View c = cg.getChildAt(i);
            if (LAYER_TAG.equals(c.getTag()) && c instanceof ViewGroup g) return g;
        }
        FrameLayout layer = new FrameLayout(cg.getContext());
        layer.setTag(LAYER_TAG);
        layer.setClipChildren(false);
        layer.setClipToPadding(false);
        layer.setFocusable(false);
        cg.addView(layer, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return layer;
    }

    private static void overlay(ViewGroup requested, View anchor, ImageView b, int size, Place place) {
        overlay(requested, anchor, b, size, place, null);
    }

    private static void overlay(ViewGroup requested, View anchor, ImageView b, int size, Place place, Runnable each) {
        ViewGroup own = layerFor(anchor);
        final ViewGroup container = own != null ? own : requested;
        ViewGroup.LayoutParams lp = container instanceof FrameLayout
                ? new FrameLayout.LayoutParams(size, size, android.view.Gravity.TOP | android.view.Gravity.START)
                : container instanceof RelativeLayout ? new RelativeLayout.LayoutParams(size, size)
                : new ViewGroup.MarginLayoutParams(size, size);
        container.addView(b, lp);
        Runnable place0 = () -> { position(container, anchor, b, size, place); if (each != null) each.run(); };
        View.OnLayoutChangeListener l = (v, a, c, d, e, f, g, h, i) -> b.post(place0);
        anchor.addOnLayoutChangeListener(l);
        container.addOnLayoutChangeListener(l);
        // Scrolling moves the anchor without a layout pass, so follow it every frame.
        android.view.ViewTreeObserver.OnPreDrawListener pd = () -> { place0.run(); return true; };
        container.getViewTreeObserver().addOnPreDrawListener(pd);
        anchor.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { }
            @Override public void onViewDetachedFromWindow(View v) {
                try {
                    if (container.getViewTreeObserver().isAlive()) container.getViewTreeObserver().removeOnPreDrawListener(pd);
                    anchor.removeOnLayoutChangeListener(l);
                    container.removeOnLayoutChangeListener(l);
                    anchor.setTag(TAG_DONE, null);
                    v.removeOnAttachStateChangeListener(this);
                    // Never touch the child list from inside a detach pass (that crashed Instagram's
                    // story viewer): a container that holds the anchor goes away with it, any other
                    // container gets the button removed after the pass.
                    container.post(() -> { try { container.removeView(b); } catch (Throwable ignored) { } });
                } catch (Throwable ignored) { }
            }
        });
        b.post(place0);
    }

    private static void position(ViewGroup container, View anchor, ImageView b, int size, Place place) {
        if (!anchor.isAttachedToWindow()) { if (b.getVisibility() != View.INVISIBLE) b.setVisibility(View.INVISIBLE); return; }
        int[] a = new int[2], c = new int[2];
        anchor.getLocationInWindow(a);
        container.getLocationInWindow(c);
        float ax = a[0] - c[0] - b.getLeft(), ay = a[1] - c[1] - b.getTop();
        int gap = dp(b.getContext(), 6);
        float x, y;
        switch (place) {
            case LEFT_OF:
                x = ax - size - gap;
                y = ay + (anchor.getHeight() - size) / 2f;
                break;
            case INSIDE_TOP_END:
                x = ax + anchor.getWidth() - size - gap;
                y = ay + dp(b.getContext(), 112);
                break;
            case BELOW_CENTER:
                x = ax + (anchor.getWidth() - size) / 2f;
                y = ay + anchor.getHeight();
                break;
            case ABOVE:
                x = ax + (anchor.getWidth() - size) / 2f;
                y = ay - size - gap;
                break;
            default:
                x = ax + anchor.getWidth() - size - gap;
                y = ay + anchor.getHeight() + gap;
                break;
        }
        b.setTranslationX(x);
        b.setTranslationY(y);
        int vis = anchor.isShown() && anchor.getWidth() > 0 && anchor.getGlobalVisibleRect(new Rect()) ? View.VISIBLE : View.INVISIBLE;
        if (b.getVisibility() != vis) b.setVisibility(vis); // INVISIBLE keeps the layout stable
    }

    private static boolean isAncestor(View maybeParent, View child) {
        android.view.ViewParent p = child.getParent();
        for (int i = 0; i < 40 && p != null; i++) {
            if (p == maybeParent) return true;
            p = p.getParent();
        }
        return false;
    }

    private static ImageView button(Context ctx, int color, int iconDp, boolean shadow) {
        ImageView b = new ImageView(ctx);
        b.setTag(BUTTON_TAG);
        b.setImageDrawable(new DownloadGlyph(color, dp(ctx, iconDp), shadow));
        b.setScaleType(ImageView.ScaleType.CENTER);
        b.setContentDescription(I18n.t(ctx, R.string.mediacenter_button_download));
        b.setClickable(true);
        b.setFocusable(true);
        android.util.TypedValue tv = new android.util.TypedValue();
        if (ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true))
            b.setBackgroundResource(tv.resourceId);
        return b;
    }

    static int dp(Context ctx, float v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }

    /** Download arrow over a tray, drawn in code (no module resources needed in Instagram). */
    static final class DownloadGlyph extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;

        DownloadGlyph(int color, int size, boolean shadow) {
            this.size = size;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(Math.max(2f, size / 12f));
            if (shadow) paint.setShadowLayer(size / 8f, 0, size / 24f, 0x99000000);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }

        @Override
        public void draw(Canvas c) {
            Rect r = getBounds();
            float s = Math.min(r.width(), r.height());
            float l = r.exactCenterX() - s / 2f, t = r.exactCenterY() - s / 2f;
            float cx = l + s / 2f;
            Path p = new Path();
            p.moveTo(cx, t + s * 0.14f);
            p.lineTo(cx, t + s * 0.62f);
            p.moveTo(cx - s * 0.22f, t + s * 0.42f);
            p.lineTo(cx, t + s * 0.64f);
            p.lineTo(cx + s * 0.22f, t + s * 0.42f);
            p.moveTo(l + s * 0.16f, t + s * 0.70f);
            p.lineTo(l + s * 0.16f, t + s * 0.84f);
            p.lineTo(l + s * 0.84f, t + s * 0.84f);
            p.lineTo(l + s * 0.84f, t + s * 0.70f);
            c.drawPath(p, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static List<String> statusIds() {
        return java.util.Arrays.asList("FeedDownloadButton", "ReelsDownloadButton", "StoryDownloadButton");
    }
}
