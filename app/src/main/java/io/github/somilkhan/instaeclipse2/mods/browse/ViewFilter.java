package io.github.somilkhan.instaeclipse2.mods.browse;

import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * View-level part of "Hide account suggestions" per screen and of "Hide Save in Reels".
 * Hooks the framework ViewGroup#addView(View, int, LayoutParams), which every inflation and every
 * RecyclerView row attach goes through, and hides a child whose resource entry name marks it as a
 * suggestion unit (DiscoverRules) or as the Reels Save button (SaveRules), but only while the screen
 * it belongs to is open. Installed on demand (only when one of those switches is on), because the
 * method is hot. Entry names are cached per id.
 */
final class ViewFilter {
    private ViewFilter() {}

    private static final String TAG = "(InstaEclipse | Browse.Views): ";
    /** id -> entry name ("" when the id has none) */
    private static final SparseArray<String> NAMES = new SparseArray<>();

    static void install() {
        XposedHelpers.findAndHookMethod(ViewGroup.class, "addView", View.class, int.class, ViewGroup.LayoutParams.class,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                        View child = (View) param.args[0];
                        if (child == null || child.getId() == View.NO_ID) return;
                        Surface s = SurfaceTracker.current();
                        boolean discover = DiscoverRules.wantedNow();
                        boolean save = s == Surface.REELS && Keys.on(Keys.HIDE_SAVE_REELS);
                        if (!discover && !save) return;
                        String name = name(child);
                        if ((discover && DiscoverRules.isSuggestionView(name)) || (save && SaveRules.isReelsSaveView(name)))
                            keepHidden(child);
                    }
                });
        ModuleLog.line(TAG + "✅ Hooked ViewGroup.addView");
        FeatureStatusTracker.setHooked("HideDiscoverSurfaces");
        FeatureStatusTracker.setHooked("HideSaveReels");
    }

    static String name(View v) {
        int id = v.getId();
        synchronized (NAMES) {
            String n = NAMES.get(id);
            if (n != null) return n;
        }
        String n;
        try {
            n = (id >>> 24) == 0 ? "" : v.getResources().getResourceEntryName(id);
        } catch (Throwable t) {
            n = "";
        }
        synchronized (NAMES) { NAMES.put(id, n); }
        return n;
    }

    /** GONE now and again whenever Instagram re-shows it (rows are recycled and re-bound). */
    static void keepHidden(View v) {
        v.setVisibility(View.GONE);
        synchronized (WATCHED) { if (!WATCHED.add(v)) return; }
        v.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            if (view.getVisibility() != View.GONE && stillWanted(view)) view.setVisibility(View.GONE);
        });
    }

    private static boolean stillWanted(View v) {
        String n = name(v);
        if (DiscoverRules.wantedNow() && DiscoverRules.isSuggestionView(n)) return true;
        return SurfaceTracker.current() == Surface.REELS && Keys.on(Keys.HIDE_SAVE_REELS) && SaveRules.isReelsSaveView(n);
    }

    private static final java.util.Set<View> WATCHED =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
}
