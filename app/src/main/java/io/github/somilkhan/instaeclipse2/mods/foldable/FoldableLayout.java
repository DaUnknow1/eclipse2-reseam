package io.github.somilkhan.instaeclipse2.mods.foldable;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Applies the foldable layout rules to every Instagram activity window.
 *
 * <p>Runs after the activity resumes, after every configuration change (fold / unfold / rotate),
 * after a posture change from {@link WindowWatcher}, and (throttled) after layout passes while a
 * rule is active, so fragments, sheets and viewers that appear later are picked up. Each rule is
 * idempotent and restores Instagram's own values through {@link ViewEdits} when it stops applying.
 * On a normal phone {@link FoldState#special()} is false and nothing is touched.
 */
public final class FoldableLayout {
    private FoldableLayout() {}

    private static final String TAG = "(InstaEclipse | Foldable): ";

    static final String[] KEYS = {
            "foldable_navigation", "foldable_glass", "foldable_feed_width", "foldable_fit_tall_media",
            "foldable_direct_list_width", "foldable_direct_split", "foldable_side_comments",
            "foldable_media_backdrop", "foldable_story_neighbours", "foldable_gestures",
            "foldable_inner_rotation", "foldable_keep_place", "foldable_flex_avoid_fold",
            "foldable_flex_video", "foldable_cover_compact_bar", "foldable_cover_reels_fit",
            "foldable_flip_avoid_cameras"};

    static final class Host {
        final ViewEdits edits = new ViewEdits();
        boolean pending, special, everSpecial;
        Boolean wasCover;
        int lastWDp, lastHDp;
        Backdrop backdrop;
        ViewTreeObserver.OnGlobalLayoutListener layoutListener;
        String lastLog;
    }

    private static final Map<Activity, Host> HOSTS = new WeakHashMap<>();

    static boolean anyOn() {
        for (String k : KEYS) if (FeatureCatalog.on(k)) return true;
        return FeatureCatalog.num("foldable_flip_start_tab") > 0;
    }

    static synchronized Host host(Activity a) {
        return HOSTS.get(a);
    }

    static void attach(Activity a) {
        if (a == null || a.getWindow() == null) return;
        Host h;
        synchronized (FoldableLayout.class) {
            h = HOSTS.get(a);
            if (h == null) {
                h = new Host();
                HOSTS.put(a, h);
            }
        }
        if (h.layoutListener == null) {
            WindowWatcher.register(a, FoldableLayout::refresh);
            View decor = a.getWindow().getDecorView();
            final Host host = h;
            h.layoutListener = () -> {
                if (host.special || host.everSpecial) schedule(a, 180);
            };
            decor.getViewTreeObserver().addOnGlobalLayoutListener(h.layoutListener);
        }
        refresh(a);
    }

    static void detach(Activity a) {
        Host h;
        synchronized (FoldableLayout.class) {
            h = HOSTS.remove(a);
        }
        WindowWatcher.unregister(a);
        if (h == null) return;
        if (h.backdrop != null) h.backdrop.stop();
        try {
            if (h.layoutListener != null) a.getWindow().getDecorView().getViewTreeObserver().removeOnGlobalLayoutListener(h.layoutListener);
        } catch (Throwable ignored) {}
    }

    /** Re-applies the rules right away (next frame). */
    static void refresh(Activity a) {
        schedule(a, 0);
    }

    static void schedule(Activity a, long delayMs) {
        Host h = host(a);
        if (h == null || h.pending || a.getWindow() == null) return;
        h.pending = true;
        a.getWindow().getDecorView().postDelayed(() -> {
            h.pending = false;
            run(a, h);
        }, delayMs);
    }

    private static void run(Activity a, Host h) {
        if (a.isFinishing() || a.isDestroyed()) return;
        FoldState st = WindowWatcher.state(a);
        boolean active = anyOn() && st.special();
        h.special = active;
        if (!active && !h.everSpecial) {
            h.wasCover = st.cover();
            return;
        }
        if (active) h.everSpecial = true;
        String log = st.toString();
        if (!log.equals(h.lastLog)) {
            h.lastLog = log;
            ModuleLog.line(TAG + a.getClass().getSimpleName() + " " + log);
        }
        View decor = a.getWindow().getDecorView();
        FoldState s = active ? st : null; // null = restore everything
        safe("insets", () -> insets(a, decor, s, h.edits));
        safe("bars", () -> chrome(a, decor, s, h));
        safe("comments", () -> comments(decor, s, h.edits));
        safe("media", () -> media(a, decor, s, h));
        safe("rotation", () -> Rotation.onState(a, s));
        safe("covertab", () -> CoverTab.onState(a, st, h));
        if (!active) h.everSpecial = false;
    }

    private static void safe(String what, Runnable r) {
        try { r.run(); } catch (Throwable t) { ModuleLog.line(TAG + what + " rule failed: " + t); }
    }

    // ---------------------------------------------------------------- insets: fold + cameras

    private static void insets(Activity a, View decor, FoldState st, ViewEdits e) {
        e.begin("insets");
        try {
            if (st == null) return;
            View content = decor.findViewById(android.R.id.content);
            if (content == null || content.getWidth() <= 0) return;
            int[] in = new int[4];
            if (FeatureCatalog.on("foldable_flex_avoid_fold") && st.fold != null) {
                int[] loc = new int[2];
                content.getLocationInWindow(loc);
                int[] f = {st.fold[0] - loc[0], st.fold[1] - loc[1], st.fold[2] - loc[0], st.fold[3] - loc[1]};
                int[] avoid = FoldMath.avoidFoldInsets(content.getWidth(), content.getHeight(), f, st.halfOpened, st.separating);
                if (avoid != null) max(in, avoid);
            }
            if (st.cover() && FeatureCatalog.on("foldable_flip_avoid_cameras")) {
                int[] cam = FoldMath.cutoutInsets(decor.getWidth(), decor.getHeight(), cutouts(decor));
                cam[1] = 0; // the top cut-out is inside the status bar inset Instagram already pads for
                max(in, cam);
            }
            if (in[0] == 0 && in[1] == 0 && in[2] == 0 && in[3] == 0) return;
            int[] o = e.originalPadding(content);
            e.padding(content, o[0] + in[0], o[1] + in[1], o[2] + in[2], o[3] + in[3]);
        } finally {
            e.end();
        }
    }

    private static void max(int[] acc, int[] add) {
        for (int i = 0; i < 4; i++) acc[i] = Math.max(acc[i], add[i]);
    }

    static List<int[]> cutouts(View decor) {
        List<int[]> out = new ArrayList<>();
        WindowInsets wi = decor.getRootWindowInsets();
        DisplayCutout dc = wi != null ? wi.getDisplayCutout() : null;
        if (dc == null) return out;
        for (Rect r : dc.getBoundingRects()) out.add(new int[]{r.left, r.top, r.right, r.bottom});
        return out;
    }

    // ---------------------------------------------------------------- bars, containers, columns, split

    private static void chrome(Activity a, View decor, FoldState st, Host h) {
        ViewEdits e = h.edits;
        View tabBar = Ids.find(decor, Ids.TAB_BAR);
        View main = Ids.find(decor, Ids.MAIN);
        View pager = Ids.find(decor, Ids.TAB_PAGER);
        View shadow = Ids.find(decor, Ids.TAB_BAR_SHADOW);
        boolean barShown = tabBar != null && tabBar.getVisibility() == View.VISIBLE;

        boolean rail = st != null && st.wide() && FeatureCatalog.on("foldable_navigation") && barShown
                && tabBar instanceof LinearLayout && tabBar.getParent() instanceof FrameLayout;
        boolean compact = st != null && st.cover() && FeatureCatalog.on("foldable_cover_compact_bar") && barShown;
        boolean glass = st != null && (st.wide() || st.cover()) && FeatureCatalog.on("foldable_glass") && barShown;
        int railPx = rail ? st.dp(FoldMath.railWidthDp(st.widthDp)) : 0;

        // -- the bar itself
        e.begin("bar");
        int compactPx = 0;
        try {
            if (rail) {
                e.size(tabBar, railPx, ViewGroup.LayoutParams.MATCH_PARENT);
                e.frameGravity(tabBar, Gravity.LEFT | Gravity.TOP);
                e.orientation((LinearLayout) tabBar, LinearLayout.VERTICAL);
                ViewGroup bar = (ViewGroup) tabBar;
                for (int i = 0; i < bar.getChildCount(); i++) {
                    View c = bar.getChildAt(i);
                    e.size(c, ViewGroup.LayoutParams.MATCH_PARENT, st.dp(64));
                    e.weight(c, 0f);
                }
                if (shadow != null) e.visibility(shadow, View.INVISIBLE);
            } else if (compact) {
                int h0 = e.originalHeight(tabBar);
                if (h0 <= 0) h0 = tabBar.getHeight();
                if (h0 > 0) {
                    compactPx = FoldMath.compactBarHeight(h0, st.density);
                    ViewGroup.LayoutParams lp = tabBar.getLayoutParams();
                    e.size(tabBar, lp.width, compactPx);
                    hideLabels(tabBar, e);
                }
            }
            if (glass) {
                if (tabBar.getBackground() != null) e.backgroundAlpha(tabBar, 184);
                else e.background(tabBar, new ColorDrawable(night(a) ? 0xB8000000 : 0xB8FFFFFF));
                if (shadow != null && !rail) e.alpha(shadow, 0.5f);
            }
        } finally {
            e.end();
        }

        // -- columns and Messages side by side
        boolean wide = st != null && st.wide();
        int pos = FeatureCatalog.num("foldable_inner_layout");
        View threadChild = null, inboxView = null, inboxChild = null;
        if (wide && FeatureCatalog.on("foldable_direct_split") && main instanceof ViewGroup) {
            View header = Ids.find(main, Ids.THREAD_HEADER);
            if (header == null) header = Ids.find(main, Ids.THREAD_HOST);
            if (header != null && header.isShown()) {
                threadChild = childOf((ViewGroup) main, header);
                // inbox as the Messages tab page behind the pushed thread
                inboxView = pager != null ? Ids.find(pager, Ids.INBOX_LIST) : null;
                if (inboxView == null) {
                    // inbox pushed into the same container and kept under the thread
                    ViewGroup mg = (ViewGroup) main;
                    for (int i = 0; i < mg.getChildCount(); i++) {
                        View c = mg.getChildAt(i);
                        if (c == threadChild) continue;
                        View list = Ids.find(c, Ids.INBOX_LIST);
                        if (list != null) { inboxView = list; inboxChild = c; break; }
                    }
                }
            }
        }
        boolean split = threadChild != null && inboxView != null;
        int listPx = 0;
        if (split) {
            int dpList = FeatureCatalog.on("foldable_direct_list_width") ? st.dp(FeatureCatalog.num("foldable_direct_list_width_dp")) : 0;
            listPx = FoldMath.splitListWidth(decor.getWidth() - railPx, dpList);
        }

        e.begin("containers");
        try {
            int compactBottom = compactPx;
            if (main != null && (rail || compact || (split && inboxChild == null))) {
                int[] o = e.originalMargins(main);
                int left = railPx + (split && inboxChild == null ? listPx : 0);
                int bottom = rail ? 0 : (compact && o[3] > 0 ? compactBottom : o[3]);
                e.margins(main, left, o[1], o[2], bottom);
            }
            if (pager != null && rail) {
                int[] o = e.originalMargins(pager);
                e.margins(pager, railPx, o[1], o[2], o[3]);
            }
            if (split && inboxChild == null && pager != null && pager.getVisibility() != View.VISIBLE) {
                e.visibility(pager, View.VISIBLE);
            }
            if (split && inboxChild != null) {
                int[] t = e.originalMargins(threadChild);
                e.margins(threadChild, listPx, t[1], t[2], t[3]);
                if (inboxChild.getVisibility() != View.VISIBLE) e.visibility(inboxChild, View.VISIBLE);
            }
        } finally {
            e.end();
        }

        e.begin("columns");
        List<View> taps = new ArrayList<>();
        try {
            if (!wide) return;
            View feed = pageRoot(Ids.find(decor, Ids.FEED_MARKER), main, pager);
            if (feed != null && feed.isShown() && feed.getWidth() > 0
                    && (FeatureCatalog.on("foldable_feed_width") || FeatureCatalog.on("foldable_fit_tall_media"))) {
                int cap = FeatureCatalog.on("foldable_feed_width") ? st.dp(FeatureCatalog.num("foldable_feed_width_dp")) : 0;
                int tall = FeatureCatalog.on("foldable_fit_tall_media")
                        ? FoldMath.fitTallWidth(feed.getHeight() - st.dp(56), st.dp(170), 4, 5) : 0;
                int width = FoldMath.capWidth(cap, tall);
                int[] pad = FoldMath.columnPadding(feed.getWidth(), width, pos);
                int[] o = e.originalPadding(feed);
                e.sidePadding(feed, o[0] + pad[0], o[2] + pad[1]);
                if (pad[0] + pad[1] > 0) taps.add(feed);
            }
            View inbox = split ? (inboxChild != null ? inboxChild : pageRoot(inboxView, main, pager))
                    : pageRoot(Ids.find(decor, Ids.INBOX_LIST), main, pager);
            if (inbox != null && inbox.getWidth() > 0 && (split || (inbox.isShown() && FeatureCatalog.on("foldable_direct_list_width")))) {
                int[] o = e.originalPadding(inbox);
                if (split && inboxChild != null) {
                    int[] m = e.originalMargins(inbox);
                    e.margins(inbox, m[0], m[1], Math.max(0, decor.getWidth() - railPx - listPx), m[3]);
                } else if (split) {
                    e.sidePadding(inbox, o[0], o[2] + Math.max(0, inbox.getWidth() - listPx));
                } else {
                    int[] pad = FoldMath.columnPadding(inbox.getWidth(), st.dp(FeatureCatalog.num("foldable_direct_list_width_dp")), pos);
                    e.sidePadding(inbox, o[0] + pad[0], o[2] + pad[1]);
                    if (pad[0] + pad[1] > 0) taps.add(inbox);
                }
            }
        } finally {
            e.end();
            e.begin("taps-columns");
            try {
                if (wide && FeatureCatalog.on("foldable_gestures")) {
                    for (View v : taps) e.touchListener(v, SideTaps.forList(v));
                }
            } finally {
                e.end();
            }
        }
    }

    private static boolean night(Activity a) {
        return (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static void hideLabels(View v, ViewEdits e) {
        int label = Ids.id(v.getContext(), Ids.TAB_LABEL);
        if (label == 0 || !(v instanceof ViewGroup)) return;
        List<View> found = new ArrayList<>();
        collectById((ViewGroup) v, label, found, 0);
        for (View l : found) e.visibility(l, View.GONE);
    }

    private static void collectById(ViewGroup g, int id, List<View> out, int depth) {
        if (depth > 8) return;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c.getId() == id) out.add(c);
            if (c instanceof ViewGroup) collectById((ViewGroup) c, id, out, depth + 1);
        }
    }

    /** Direct child of {@code parent} that contains {@code v}. */
    static View childOf(ViewGroup parent, View v) {
        View cur = v;
        ViewParent p = v.getParent();
        while (p instanceof View && p != parent) {
            cur = (View) p;
            p = p.getParent();
        }
        return p == parent ? cur : null;
    }

    /**
     * The page view of the fragment showing {@code marker}: the direct child of the main fragment
     * container, or the ViewPager2 page item of the bottom-tab pager.
     */
    static View pageRoot(View marker, View main, View pager) {
        if (marker == null) return null;
        View cur = marker;
        ViewParent p = marker.getParent();
        while (p instanceof View) {
            View pv = (View) p;
            if (pv == main) return cur;
            ViewParent gp = pv.getParent();
            if (pager != null && gp == pager) return cur; // pv = ViewPager2's RecyclerView, cur = page
            cur = pv;
            p = gp;
        }
        return null;
    }

    // ---------------------------------------------------------------- comments side pane

    private static void comments(View decor, FoldState st, ViewEdits e) {
        e.begin("comments");
        try {
            if (st == null || !st.wide() || !FeatureCatalog.on("foldable_side_comments")) return;
            View twoPane = Ids.find(decor, Ids.REELS_TWO_PANE);
            if (twoPane != null && twoPane.isShown()) return; // Instagram's own large-screen comments
            View composer = null;
            for (String n : Ids.COMMENT_MARKERS) {
                View v = Ids.find(decor, n);
                if (v != null && v.isShown()) { composer = v; break; }
            }
            if (composer == null) return;
            View host = sheetHost(decor, composer);
            if (host == null || host.getWidth() <= 0) return;
            int pane = FoldMath.sidePaneWidth(decor.getWidth(), st.density);
            int[] o = e.originalMargins(host);
            e.margins(host, Math.max(o[0], decor.getWidth() - pane), o[1], o[2], o[3]);
        } finally {
            e.end();
        }
    }

    /** The bottom-sheet container holding {@code composer}, or the full-width sheet panel. */
    private static View sheetHost(View decor, View composer) {
        int[] ids = new int[Ids.SHEET_CONTAINERS.length];
        for (int i = 0; i < ids.length; i++) ids[i] = Ids.id(decor.getContext(), Ids.SHEET_CONTAINERS[i]);
        View panel = null;
        int w = decor.getWidth();
        View cur = composer;
        while (cur != null && cur != decor) {
            for (int id : ids) if (id != 0 && cur.getId() == id) return cur;
            int[] loc = new int[2];
            cur.getLocationInWindow(loc);
            if (cur.getWidth() >= w * 0.95f && loc[1] > decor.getHeight() * 0.05f) panel = cur;
            ViewParent p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return panel;
    }

    // ---------------------------------------------------------------- Reels / Stories column

    private static void media(Activity a, View decor, FoldState st, Host h) {
        ViewEdits e = h.edits;
        View story = Ids.find(decor, Ids.STORY_ROOT);
        View media = null;
        boolean isStory = false;
        if (story != null && story.isShown()) {
            media = findByClassSuffix(story, "ReboundViewPager", 0);
            isStory = media != null;
        }
        if (media == null) {
            View reels = Ids.find(decor, Ids.REELS_PAGER);
            if (reels != null && reels.isShown()) media = reels;
        }
        View parent = media != null && media.getParent() instanceof ViewGroup ? (View) media.getParent() : null;
        int side = 0, flexBottom = 0;
        if (st != null && parent != null && parent.getWidth() > 0 && parent.getHeight() > 0) {
            int pw = parent.getWidth(), ph = parent.getHeight();
            if (FeatureCatalog.on("foldable_flex_video") && st.fold != null) {
                int[] loc = new int[2];
                parent.getLocationInWindow(loc);
                int[] f = {st.fold[0] - loc[0], st.fold[1] - loc[1], st.fold[2] - loc[0], st.fold[3] - loc[1]};
                flexBottom = FoldMath.flexVideoBottom(ph, pw, f, st.halfOpened);
            }
            boolean column = (st.wide() && (FeatureCatalog.on("foldable_media_backdrop")
                    || (isStory && FeatureCatalog.on("foldable_story_neighbours"))))
                    || (st.cover() && !isStory && FeatureCatalog.on("foldable_cover_reels_fit"))
                    || flexBottom > 0;
            if (column) side = FoldMath.portraitColumnMargin(pw, ph - flexBottom);
        }
        boolean on = side > 0 || flexBottom > 0;

        e.begin("media");
        try {
            if (on) {
                int[] o = e.originalMargins(media);
                e.margins(media, o[0] + side, o[1], o[2] + side, o[3] + flexBottom);
            }
        } finally {
            e.end();
        }

        // blurred backdrop in the side bars
        boolean backdrop = on && side > 0 && (st.wide() || st.cover() || flexBottom > 0)
                && FeatureCatalog.on("foldable_media_backdrop");
        e.begin("backdrop");
        try {
            if (backdrop) {
                if (h.backdrop == null) h.backdrop = new Backdrop();
                e.background(parent, h.backdrop.drawable());
                h.backdrop.start(a, media);
            } else if (h.backdrop != null) {
                h.backdrop.stop();
            }
        } finally {
            e.end();
        }

        // neighbouring stories peeking in beside the column
        boolean neighbours = on && isStory && side > 0 && st.wide() && FeatureCatalog.on("foldable_story_neighbours");
        if (!neighbours) {
            e.begin("neighbours");
            e.end();
        } else if (Neighbours.settled((ViewGroup) media)) {
            e.begin("neighbours");
            try {
                e.clip((ViewGroup) parent, false, false);
                e.clip((ViewGroup) media, false, false);
                Neighbours.apply((ViewGroup) media, side, e);
            } finally {
                e.end();
            }
        }

        e.begin("taps-media");
        try {
            if (on && side > 0 && FeatureCatalog.on("foldable_gestures") && st.wide()) {
                e.touchListener(parent, SideTaps.forMedia(media, isStory));
            }
        } finally {
            e.end();
        }
    }

    static View findByClassSuffix(View v, String suffix, int depth) {
        if (v == null || depth > 12) return null;
        for (Class<?> c = v.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
            if (c.getName().endsWith(suffix)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = findByClassSuffix(g.getChildAt(i), suffix, depth + 1);
                if (f != null) return f;
            }
        }
        return null;
    }

    /** Called before a configuration change reaches the activity. */
    static void beforeConfigChange(Activity a, Configuration next) {
        Host h = host(a);
        if (h == null || next == null) return;
        Configuration cur = a.getResources().getConfiguration();
        int ow = h.lastWDp > 0 ? h.lastWDp : cur.screenWidthDp, oh = h.lastHDp > 0 ? h.lastHDp : cur.screenHeightDp;
        if (FeatureCatalog.on("foldable_keep_place") && FoldMath.isFoldChange(ow, oh, next.screenWidthDp, next.screenHeightDp)) {
            KeepPlace.capture(a);
        }
        h.lastWDp = next.screenWidthDp;
        h.lastHDp = next.screenHeightDp;
    }

    static void afterConfigChange(Activity a) {
        KeepPlace.restore(a);
        refresh(a);
    }
}
