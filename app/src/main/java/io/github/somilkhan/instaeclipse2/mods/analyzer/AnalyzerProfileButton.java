package io.github.somilkhan.instaeclipse2.mods.analyzer;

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
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * analyzer_profile_button: an Analyzer button in your own profile's action bar
 * (right_action_bar_buttons). Your own profile is the UserDetailFragment that shows the create
 * button. Opens the Analyzer behind its lock when that is on. Uses Eclipse's own icon.
 */
final class AnalyzerProfileButton {
    private AnalyzerProfileButton() {}

    static final String PROFILE_FRAGMENT = "com.instagram.profile.fragment.UserDetailFragment";
    static final String BTN_TAG = "ie_analyzer_profile_btn";
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean logged;

    static boolean install(ClassLoader cl) throws Throwable {
        Class<?> fragment = cl.loadClass("androidx.fragment.app.Fragment");
        XposedHelpers.findAndHookMethod(fragment, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                JitGuard.tick(param.method);
                if (!FeatureCatalog.on("analyzer_profile_button") || !isA(param.thisObject, PROFILE_FRAGMENT)) return;
                onProfileResumed(param.thisObject);
            }
        });
        return true;
    }

    static boolean isA(Object o, String className) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            if (c.getName().equals(className)) return true;
        return false;
    }

    private static void onProfileResumed(Object frag) {
        View root;
        try { root = (View) frag.getClass().getMethod("getView").invoke(frag); } catch (Throwable t) { return; }
        if (root == null) return;
        root.postDelayed(() -> inject(root), 500);
        // Instagram rebuilds the action bar after resume and drops added views: re-add when missing.
        if (WATCHED.add(root))
            root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
                if (FeatureCatalog.on("analyzer_profile_button") && root.findViewWithTag(BTN_TAG) == null) inject(root);
            });
    }

    @SuppressLint("DiscouragedApi")
    private static void inject(View root) {
        try {
            String pkg = root.getContext().getPackageName();
            android.content.res.Resources r = root.getResources();
            int createId = r.getIdentifier("profile_header_create_button", "id", pkg);
            int rightId = r.getIdentifier("right_action_bar_buttons", "id", pkg);
            if (createId == 0 || rightId == 0 || root.findViewById(createId) == null) return; // not your profile
            if (!(root.findViewById(rightId) instanceof ViewGroup bar) || bar.findViewWithTag(BTN_TAG) != null) return;
            ImageView btn = new ImageView(root.getContext());
            btn.setTag(BTN_TAG);
            try { btn.setImageDrawable(I18n.moduleResources(root.getContext()).getDrawable(R.drawable.ic_ui_search, null)); }
            catch (Throwable ignored) {}
            View sib = bar.getChildCount() > 0 ? bar.getChildAt(0) : null;
            if (sib instanceof ImageView iv && iv.getImageTintList() != null) btn.setImageTintList(iv.getImageTintList());
            else if (sib instanceof ImageView iv && iv.getColorFilter() != null) btn.setColorFilter(iv.getColorFilter());
            else btn.setColorFilter(Color.WHITE);
            btn.setScaleType(ImageView.ScaleType.CENTER);
            btn.setContentDescription(I18n.t(root.getContext(), R.string.analyzer_open));
            int w = sib != null && sib.getWidth() > 0 ? sib.getWidth() : (int) (48 * r.getDisplayMetrics().density);
            btn.setLayoutParams(new LinearLayout.LayoutParams(w, ViewGroup.LayoutParams.MATCH_PARENT));
            btn.setOnClickListener(v -> AnalyzerLock.open(v.getContext()));
            bar.addView(btn, 0);
            if (!logged) { logged = true; ModuleLog.line(AnalyzerRecorder.TAG + "profile button added"); }
        } catch (Throwable t) {
            ModuleLog.line(AnalyzerRecorder.TAG + "⚠️ profile button: " + t);
        }
    }
}
