package io.github.somilkhan.instaeclipse2.mods.browse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Home toolbar editor. On Home, the header's button row ({@code action_bar_end_action_buttons}, the
 * container the Eclipse search long-press already uses) gets: Instagram's Create / Activity /
 * Messages buttons hidden as chosen, and Explore / Reels / Profile shortcuts added in the chosen order
 * (each taps the matching bottom tab: search_tab, clips_tab, profile_tab). A pre-draw listener
 * re-applies it when Instagram rebuilds the header.
 */
final class HomeToolbar {
    private HomeToolbar() {}

    private static final String TAG = "(InstaEclipse | Browse.HomeToolbar): ";
    private static final String SHORTCUT = "ie_home_shortcut_";
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());
    private static int barId = -1;

    static void install() {
        SurfaceTracker.listen((a, now, before) -> {
            if (now == Surface.HOME && a != null && Keys.on(Keys.TOOLBAR)) watch(a);
        });
        FeatureStatusTracker.setHooked("HomeToolbar");
    }

    @SuppressLint("DiscouragedApi")
    private static void watch(Activity a) {
        if (barId == -1) barId = a.getResources().getIdentifier("action_bar_end_action_buttons", "id", a.getPackageName());
        if (barId == 0) return;
        View bar = a.findViewById(barId);
        if (!(bar instanceof ViewGroup g)) return;
        apply(a, g);
        if (!WATCHED.add(g)) return;
        g.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                if (SurfaceTracker.current() == Surface.HOME) apply(a, g);
                return true;
            }
        });
    }

    private static void apply(Activity a, ViewGroup bar) {
        try {
            boolean on = Keys.on(Keys.TOOLBAR);
            for (int i = 0; i < bar.getChildCount(); i++) {
                View c = bar.getChildAt(i);
                Object tag = c.getTag();
                if (tag instanceof String s && s.startsWith(SHORTCUT)) continue;
                CharSequence d = c.getContentDescription();
                ToolbarRules.Kind k = ToolbarRules.classify(ViewFilter.name(c), d == null ? null : d.toString());
                boolean hide = on && ((k == ToolbarRules.Kind.CREATE && Keys.on(Keys.TOOLBAR_HIDE_CREATE))
                        || (k == ToolbarRules.Kind.ACTIVITY && Keys.on(Keys.TOOLBAR_HIDE_ACTIVITY))
                        || (k == ToolbarRules.Kind.MESSAGES && Keys.on(Keys.TOOLBAR_HIDE_MESSAGES)));
                if (hide && c.getVisibility() != View.GONE) c.setVisibility(View.GONE);
            }
            List<String> want = on ? ToolbarRules.shortcuts(FeatureCatalog.lines(Keys.TOOLBAR_ORDER),
                    Keys.on(Keys.TOOLBAR_EXPLORE), Keys.on(Keys.TOOLBAR_REELS), Keys.on(Keys.TOOLBAR_PROFILE))
                    : Collections.emptyList();
            // Rebuild only when the shortcut set or order changed.
            StringBuilder have = new StringBuilder(), need = new StringBuilder();
            for (int i = 0; i < bar.getChildCount(); i++) {
                Object tag = bar.getChildAt(i).getTag();
                if (tag instanceof String s && s.startsWith(SHORTCUT)) have.append(s).append(',');
            }
            for (String s : want) need.append(SHORTCUT).append(s).append(',');
            if (have.toString().equals(need.toString())) return;
            for (int i = bar.getChildCount() - 1; i >= 0; i--) {
                Object tag = bar.getChildAt(i).getTag();
                if (tag instanceof String s && s.startsWith(SHORTCUT)) bar.removeViewAt(i);
            }
            int at = 0;
            for (String s : want) bar.addView(button(a, s), Math.min(at++, bar.getChildCount()));
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ " + t);
        }
    }

    @SuppressLint("DiscouragedApi")
    private static View button(Activity a, String shortcut) {
        ImageView b = new ImageView(a);
        b.setTag(SHORTCUT + shortcut);
        int icon = ToolbarRules.EXPLORE.equals(shortcut) ? R.drawable.ic_ui_search
                : ToolbarRules.REELS.equals(shortcut) ? R.drawable.ic_ui_movie : R.drawable.ic_ui_at;
        boolean night = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Drawable dr = DialogUtils.moduleIcon(icon, night ? Color.WHITE : Color.BLACK);
        if (dr != null) b.setImageDrawable(dr);
        b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        float d = a.getResources().getDisplayMetrics().density;
        int pad = (int) (10 * d), sz = (int) (44 * d);
        b.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.gravity = Gravity.CENTER_VERTICAL;
        b.setLayoutParams(lp);
        int label = ToolbarRules.EXPLORE.equals(shortcut) ? R.string.browse_toolbar_explore
                : ToolbarRules.REELS.equals(shortcut) ? R.string.browse_toolbar_reels : R.string.browse_toolbar_profile;
        b.setContentDescription(I18n.t(a, label));
        b.setOnClickListener(v -> {
            String tab = ToolbarRules.tabFor(shortcut);
            int id = tab == null ? 0 : a.getResources().getIdentifier(tab, "id", a.getPackageName());
            View t = id != 0 ? a.findViewById(id) : null;
            if (t != null) t.performClick();
        });
        return b;
    }
}
