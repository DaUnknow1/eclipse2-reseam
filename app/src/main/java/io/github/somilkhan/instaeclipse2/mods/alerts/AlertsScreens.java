package io.github.somilkhan.instaeclipse2.mods.alerts;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.CommonUtils;
import io.github.somilkhan.instaeclipse2.utils.dialog.DialogUtils;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;

/**
 * The two small views this batch adds to Instagram's screens: the chat-options button in a DM
 * thread header (pin / notification sound) and the ghost status badge in the home top bar.
 * One layout listener per resumed activity; views are found by resource name, never by class.
 */
final class AlertsScreens {
    private AlertsScreens() {}

    static final String CHAT_TAG = "ie_alerts_chat_btn";
    static final String GHOST_TAG = "ie_alerts_ghost_badge";
    private static final Map<Activity, Reg> regs = new WeakHashMap<>();
    private static boolean installed;

    static synchronized void install() {
        if (installed) return;
        installed = true;
        XposedBridge.hookAllMethods(Activity.class, "onPostResume", new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                Activity a = (Activity) p.thisObject;
                if (!CommonUtils.SUPPORTED_PACKAGES.contains(a.getPackageName())) return;
                if (!anyOn()) return;
                register(a);
            }
        });
        XC_MethodHook release = new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                Reg r;
                synchronized (AlertsScreens.class) { r = regs.remove((Activity) p.thisObject); }
                if (r != null) r.release();
            }
        };
        XposedBridge.hookAllMethods(Activity.class, "onPause", release);
        XposedBridge.hookAllMethods(Activity.class, "onDestroy", release);
        FeatureStatusTracker.setHooked("GhostStatusIcon");
    }

    static boolean anyOn() {
        return FeatureCatalog.on(PinnedInboxSort.KEY) || FeatureCatalog.on(ChatSounds.KEY) || FeatureCatalog.on(GhostBadge.KEY);
    }

    static synchronized void refreshAll() {
        for (Reg r : regs.values()) {
            Activity a = r.activity.get();
            if (a != null) a.runOnUiThread(r::scan);
        }
    }

    private static synchronized void register(Activity a) {
        Reg old = regs.remove(a);
        if (old != null) old.release();
        if (a.isFinishing() || a.isDestroyed() || a.getWindow() == null) return;
        Reg r = new Reg(a);
        regs.put(a, r);
        a.getWindow().getDecorView().getViewTreeObserver().addOnGlobalLayoutListener(r);
        r.scan();
    }

    static View find(Activity a, View in, String name) {
        int id = a.getResources().getIdentifier(name, "id", a.getPackageName());
        if (id == 0) return null;
        return in == null ? a.findViewById(id) : in.findViewById(id);
    }

    static void remove(View root, String tag) {
        View v;
        while (root != null && (v = root.findViewWithTag(tag)) != null) {
            if (!(v.getParent() instanceof ViewGroup)) return;
            v.setOnClickListener(null);
            ((ViewGroup) v.getParent()).removeView(v);
        }
    }

    static int iconColor(Activity a) {
        return (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES ? Color.WHITE : Color.BLACK;
    }

    static ImageView iconButton(Activity a, String tag, int iconRes, int color, int labelRes, float sizeDp, float padDp) {
        Drawable icon = DialogUtils.moduleIcon(iconRes, color);
        if (icon == null) return null;
        ImageView b = new ImageView(a);
        b.setTag(tag);
        b.setImageDrawable(icon);
        b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        float d = a.getResources().getDisplayMetrics().density;
        int pad = Math.round(padDp * d);
        b.setPadding(pad, pad, pad, pad);
        b.setContentDescription(I18n.t(a, labelRes));
        b.setFocusable(true);
        b.setLayoutParams(new LinearLayout.LayoutParams(Math.round(sizeDp * d), Math.round(sizeDp * d)));
        return b;
    }

    private static final class Reg implements ViewTreeObserver.OnGlobalLayoutListener {
        final WeakReference<Activity> activity;
        final WeakReference<View> decor;
        Reg(Activity a) { activity = new WeakReference<>(a); decor = new WeakReference<>(a.getWindow().getDecorView()); }
        @Override public void onGlobalLayout() { scan(); }
        void scan() {
            Activity a = activity.get();
            View root = decor.get();
            if (a == null || root == null || a.isFinishing() || a.isDestroyed()) { release(); return; }
            try { chatButton(a, root); } catch (Throwable ignored) {}
            try { GhostBadge.update(a, root); } catch (Throwable ignored) {}
        }
        void release() {
            View root = decor.get();
            if (root == null) return;
            ViewTreeObserver o = root.getViewTreeObserver();
            if (o.isAlive()) o.removeOnGlobalLayoutListener(this);
        }
    }

    private static void chatButton(Activity a, View root) {
        boolean show = FeatureCatalog.on(PinnedInboxSort.KEY) || FeatureCatalog.on(ChatSounds.KEY);
        View header = show ? find(a, null, "direct_thread_header") : null;
        if (header == null || !header.isShown()) { remove(root, CHAT_TAG); return; }
        if (root.findViewWithTag(CHAT_TAG) != null) return;
        View target = find(a, header, "header_right_buttons");
        if (target == null) target = find(a, header, "action_bar_end_action_buttons");
        if (!(target instanceof LinearLayout) || !target.isShown()) return;
        ImageView b = iconButton(a, CHAT_TAG, R.drawable.ic_ui_pin, iconColor(a), R.string.alerts_chat_options, 40, 10);
        if (b == null) return;
        b.setOnClickListener(v -> ChatActions.show(a));
        ((LinearLayout) target).addView(b, 0);
    }
}
