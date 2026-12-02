package io.github.somilkhan.instaeclipse2.mods.history;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * history_profile_shortcut: a clock button in your own profile's action bar (right_action_bar_buttons,
 * next to Threads / Options; same placement as SavedOnProfileHook) that opens the History viewer,
 * behind the History lock when it is on. Uses Instagram's own history icon so it matches the bar.
 */
final class HistoryShortcut {
    private HistoryShortcut() {}

    static final String BTN_TAG = "ie_history_profile_btn";
    private static final String[] ICONS = {"instagram_history_pano_outline_24", "instagram_history_outline_24"};
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean logged;

    static void onProfileResumed(Object frag) {
        if (!FeatureCatalog.on("history_profile_shortcut")) return;
        View root;
        try { root = (View) frag.getClass().getMethod("getView").invoke(frag); } catch (Throwable t) { return; }
        if (root == null) return;
        root.postDelayed(() -> inject(root), 500);
        // Instagram rebuilds the action bar after resume and drops our button: re-add when missing.
        if (WATCHED.add(root))
            root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                if (FeatureCatalog.on("history_profile_shortcut") && root.findViewWithTag(BTN_TAG) == null) inject(root);
            });
    }

    @SuppressLint("DiscouragedApi")
    static void inject(View root) {
        try {
            String pkg = root.getContext().getPackageName();
            android.content.res.Resources r = root.getResources();
            int createId = r.getIdentifier("profile_header_create_button", "id", pkg);
            int rightId = r.getIdentifier("right_action_bar_buttons", "id", pkg);
            if (createId == 0 || rightId == 0 || root.findViewById(createId) == null) return; // not your profile
            if (!(root.findViewById(rightId) instanceof ViewGroup bar) || bar.findViewWithTag(BTN_TAG) != null) return;
            ImageView btn = new ImageView(root.getContext());
            btn.setTag(BTN_TAG);
            int icon = 0;
            for (String name : ICONS) if ((icon = r.getIdentifier(name, "drawable", pkg)) != 0) break;
            if (icon != 0) btn.setImageResource(icon);
            else btn.setImageDrawable(moduleIcon(root));
            View sib = bar.getChildCount() > 0 ? bar.getChildAt(0) : null;
            if (sib instanceof ImageView iv && iv.getImageTintList() != null) btn.setImageTintList(iv.getImageTintList());
            else if (sib instanceof ImageView iv && iv.getColorFilter() != null) btn.setColorFilter(iv.getColorFilter());
            else btn.setColorFilter(Color.WHITE);
            btn.setScaleType(ImageView.ScaleType.CENTER);
            btn.setContentDescription(I18n.t(root.getContext(), R.string.history_open));
            int w = sib != null && sib.getWidth() > 0 ? sib.getWidth() : (int) (48 * r.getDisplayMetrics().density);
            btn.setLayoutParams(new LinearLayout.LayoutParams(w, ViewGroup.LayoutParams.MATCH_PARENT));
            btn.setOnClickListener(v -> HistoryLock.open(v.getContext()));
            bar.addView(btn, 0);
            if (!logged) { logged = true; ModuleLog.line(HistoryRecorder.TAG + "profile shortcut added"); }
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "⚠️ shortcut: " + t);
        }
    }

    private static android.graphics.drawable.Drawable moduleIcon(View root) {
        try { return I18n.moduleResources(root.getContext()).getDrawable(R.drawable.ic_ui_timer, null); }
        catch (Throwable t) { return null; }
    }
}
