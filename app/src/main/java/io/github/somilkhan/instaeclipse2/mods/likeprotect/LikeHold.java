package io.github.somilkhan.instaeclipse2.mods.likeprotect;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Shared Like Protection hold: shows the "Liked · UNDO" bar for the chosen delay, then runs
 * {@code send} unless UNDO was tapped. Used by LikeUndoHook (posts, reels) and CommentLikeHook.
 * Everything stays local: a cancelled like is simply never sent.
 */
public final class LikeHold {
    private LikeHold() {}

    private static final String TAG = "(InstaEclipse | LikeProtect): ";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Current hold time from the delay slider. */
    public static long delayMs() {
        return LikeRules.delayMs(FeatureCatalog.num(LikeRules.K_DELAY));
    }

    /** Holds a like for {@link #delayMs()} behind the UNDO bar; {@code send} runs on the main thread. */
    public static void hold(Activity act, LikeRules.Area area, Runnable send) {
        final long delay = delayMs();
        final boolean notice = FeatureCatalog.on(LikeRules.K_NOTICE);
        ModuleLog.line(TAG + area + " like held for " + delay + " ms");
        MAIN.post(() -> {
            final boolean[] undone = {false};
            final View bar = showBar(act, () -> undone[0] = true);
            MAIN.postDelayed(() -> {
                removeBar(bar);
                if (undone[0]) {
                    ModuleLog.line(TAG + area + " like cancelled by UNDO");
                    if (notice) io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(act,
                            I18n.t(act, R.string.ig_like_undo_cancelled), Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    send.run();
                    ModuleLog.line(TAG + area + " like sent after the undo window");
                    if (notice) io.github.somilkhan.instaeclipse2.utils.toast.IeToast.makeText(act,
                            I18n.t(act, R.string.likeprotect_sent), Toast.LENGTH_SHORT).show();
                } catch (Throwable t) {
                    ModuleLog.line(TAG + "⚠️ send failed: " + t);
                }
            }, delay);
        });
    }

    private static View showBar(Activity act, Runnable onUndo) {
        try {
            ViewGroup decor = (ViewGroup) act.getWindow().getDecorView();
            float d = act.getResources().getDisplayMetrics().density;
            TextView tv = new TextView(act);
            tv.setText(I18n.t(act, R.string.ig_like_undo_bar));
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(15);
            tv.setGravity(Gravity.CENTER);
            int ph = (int) (16 * d), pv = (int) (12 * d);
            tv.setPadding(ph, pv, ph, pv);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xEE262626);
            bg.setCornerRadius(12 * d);
            tv.setBackground(bg);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = (int) (110 * d);
            tv.setOnClickListener(v -> {
                onUndo.run();
                removeBar(v);
            });
            decor.addView(tv, lp);
            return tv;
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ bar: " + t);
            return null;
        }
    }

    private static void removeBar(View bar) {
        if (bar != null && bar.getParent() instanceof ViewGroup g) g.removeView(bar);
    }

    /** Instagram analytics module name from any argument that exposes {@code getModuleName()}. */
    public static String moduleName(Object[] args) {
        if (args == null) return null;
        for (Object a : args) {
            if (a == null || a instanceof String || a instanceof Number || a instanceof Boolean) continue;
            try {
                java.lang.reflect.Method m = a.getClass().getMethod("getModuleName");
                if (m.getReturnType() == String.class) {
                    Object v = m.invoke(a);
                    if (v instanceof String s && !s.isEmpty()) return s;
                }
            } catch (Throwable ignored) { }
        }
        return null;
    }
}
