package io.github.somilkhan.instaeclipse2.mods.analyzer;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.mods.misc.FollowListExportHook;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Quick check (analyzer_quick_check): when you leave your own Followers or Following list, whatever
 * Instagram has already loaded into it is stored as a snapshot and compared with the last one. No
 * request is sent for this: it reads the list adapter the way the Export CSV pill does
 * (FollowListExportHook, which also resolved the fragment class and IG's pager).
 *
 * <p>Full update (analyzer_full_update, risky, off by default) adds a pill to your own lists that,
 * only when tapped and confirmed, pages through the list with {@link AnalyzerFullUpdate}.
 */
final class AnalyzerLists {
    private AnalyzerLists() {}

    static final String PILL_TAG = "ie_analyzer_full";
    /** Own-list fragments on screen -> their root view. */
    private static final Map<Object, View> LIVE = Collections.synchronizedMap(new WeakHashMap<>());

    static boolean install(org.luckypray.dexkit.DexKitBridge bridge, ClassLoader cl) throws Throwable {
        Class<?> frag = FollowListExportHook.fragmentClass(bridge, cl);
        if (frag == null) { ModuleLog.line(AnalyzerRecorder.TAG + "❌ FollowListFragment not resolved"); return false; }
        Method ovc = null;
        for (Class<?> c = frag; c != null && ovc == null; c = c.getSuperclass()) {
            try { ovc = c.getDeclaredMethod("onViewCreated", View.class, Bundle.class); } catch (NoSuchMethodException ignored) {}
        }
        if (ovc == null) { ModuleLog.line(AnalyzerRecorder.TAG + "❌ onViewCreated not found"); return false; }
        XposedBridge.hookMethod(ovc, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                JitGuard.tick(param.method);
                if (!FeatureCatalog.on("analyzer_quick_check") || !frag.isInstance(param.thisObject)) return;
                if (!(param.args[0] instanceof View root)) return;
                Object f = param.thisObject;
                root.post(() -> {
                    String[] own = ownListOf(f);
                    if (own == null) return;
                    LIVE.put(f, root);
                    if (FeatureCatalog.on("analyzer_full_update")) addFullPill(root, f, own[0], own[1]);
                });
            }
        });
        Class<?> base = cl.loadClass("androidx.fragment.app.Fragment");
        XposedHelpers.findAndHookMethod(base, "onPause", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                JitGuard.tick(param.method);
                Object f = param.thisObject;
                if (!frag.isInstance(f)) return;
                View root = LIVE.get(f);
                if (root == null || !FeatureCatalog.on("analyzer_quick_check") || AnalyzerFullUpdate.running()) return;
                try { quickSnapshot(f, root); } catch (Throwable t) { ModuleLog.line(AnalyzerRecorder.TAG + "⚠️ snapshot: " + t); }
            }
        });
        ModuleLog.line(AnalyzerRecorder.TAG + "✅ list hooks on " + frag.getName());
        return true;
    }

    private static void quickSnapshot(Object frag, View root) {
        String[] own = ownListOf(frag);
        if (own == null) return;
        Map<String, String[]> rows = FollowListExportHook.loadedUsers(root);
        boolean complete = Boolean.FALSE.equals(FollowListExportHook.hasMorePages(frag));
        AnalyzerRecorder.snapshot(own[0], own[1], rows, complete, AnalyzerStore.QUICK, null);
    }

    /** {your user id, list kind} when {@code frag} shows your own Followers or Following, else null. */
    static String[] ownListOf(Object frag) {
        try {
            Bundle b = (Bundle) frag.getClass().getMethod("getArguments").invoke(frag);
            if (b == null) return null;
            Object token = b.get("IgSessionManager.SESSION_TOKEN_KEY");
            Object data = b.get("FollowListFragment.FollowListData");
            if (!(token instanceof String t) || data == null) return null;
            String self = selfFromToken(t);
            if (self == null) return null;
            String kind = null;
            boolean own = false;
            for (Class<?> c = data.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                for (Field fd : c.getDeclaredFields()) {
                    if (Modifier.isStatic(fd.getModifiers())) continue;
                    fd.setAccessible(true);
                    Object v = fd.get(data);
                    if (v instanceof Enum<?> e && kind == null) kind = AnalyzerDiff.kindOf(e.name());
                    if (self.equals(v)) own = true;
                }
            return own && kind != null ? new String[]{self, kind} : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Your numeric user id: the part after the last ':' of the session token argument. */
    static String selfFromToken(String token) {
        if (token == null) return null;
        String s = token.substring(token.lastIndexOf(':') + 1);
        return s.matches("\\d+") ? s : null;
    }

    private static void addFullPill(View root, Object frag, String self, String kind) {
        View host = root;
        while (host != null && !(host instanceof FrameLayout)) host = host.getParent() instanceof View p ? p : null;
        if (!(host instanceof FrameLayout g) || g.findViewWithTag(PILL_TAG) != null) return;
        float d = root.getResources().getDisplayMetrics().density;
        TextView pill = new TextView(root.getContext());
        pill.setTag(PILL_TAG);
        pill.setText(I18n.t(root.getContext(), R.string.analyzer_full_pill) + " · " + I18n.t(root.getContext(), R.string.badge_risk));
        pill.setTextColor(Color.WHITE);
        pill.setTextSize(13);
        int ph = (int) (14 * d), pv = (int) (8 * d);
        pill.setPadding(ph, pv, ph, pv);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xEEB3261E); // risk red, same meaning as the menu's Risk pill
        bg.setCornerRadius(18 * d);
        pill.setBackground(bg);
        pill.setElevation(20 * d);
        pill.setContentDescription(I18n.t(root.getContext(), R.string.analyzer_full_pill));
        pill.setOnClickListener(v -> AnalyzerFullUpdate.start(v.getContext(), root, frag, self, kind));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
        lp.bottomMargin = (int) (24 * d);
        lp.leftMargin = (int) (16 * d);
        g.addView(pill, lp);
        pill.bringToFront();
    }

    static void markHooked() {
        FeatureStatusTracker.setHooked("AnalyzerSnapshot");
    }
}
