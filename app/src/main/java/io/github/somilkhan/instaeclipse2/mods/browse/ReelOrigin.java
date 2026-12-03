package io.github.somilkhan.instaeclipse2.mods.browse;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Find the reel you came from. The Reels player's pause method — the (String reason)int method of the
 * class with "ClipsVideoPlayer.prepareVideo autoPlayEnabled=" (X.08v5 on 457.0.0.55.73; the same
 * lookup mods/piko/ResumeReelsHook resolves) — runs when a reel stops; its player field holds the reel
 * (getId()). When a profile opens right after Reels, a chip on the profile reopens that reel
 * (instagram.com/reel/&lt;shortcode&gt;/ handed to Instagram itself). "Wait for a tap" keeps the chip
 * until you tap it; otherwise it hides after 8 seconds.
 */
final class ReelOrigin {
    private ReelOrigin() {}

    private static final String TAG = "(InstaEclipse | Browse.ReelOrigin): ";
    private static final String CHIP = "ie_reel_origin";
    private static volatile String lastReel;
    private static volatile long lastAt;

    static void install(DexKitBridge bridge) throws Throwable {
        ClassLoader cl = Module.hostClassLoader;
        List<MethodData> prepares = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .returnType("boolean").usingStrings("ClipsVideoPlayer.prepareVideo autoPlayEnabled=")));
        if (prepares.size() != 1) {
            ModuleLog.line(TAG + "❌ expected 1 prepareVideo, found " + prepares.size());
            return;
        }
        Method prepare = prepares.get(0).getMethodInstance(cl);
        Class<?>[] pp = prepare.getParameterTypes();
        if (pp.length < 2) { ModuleLog.line(TAG + "❌ prepareVideo shape changed"); return; }
        Class<?> player = prepare.getDeclaringClass(), itemType = pp[1];
        Method getId = itemType.getMethod("getId");
        Method pause = null;
        int np = 0;
        for (Method m : player.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != int.class || p.length != 1 || p[0] != String.class) continue;
            pause = m;
            np++;
        }
        Field item = null;
        int nf = 0;
        for (Field f : player.getDeclaredFields())
            if (!Modifier.isStatic(f.getModifiers()) && f.getType() == itemType) { item = f; nf++; }
        if (np != 1 || nf != 1) {
            ModuleLog.line(TAG + "❌ pause/item not unique (pause=" + np + ", item=" + nf + ")");
            return;
        }
        item.setAccessible(true);
        final Field itemField = item;
        XposedBridge.hookMethod(pause, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (!Keys.on(Keys.REEL_ORIGIN) || "out_of_playback_range".equals(param.args[0])) return;
                try {
                    Object reel = itemField.get(param.thisObject);
                    Object id = reel != null ? getId.invoke(reel) : null;
                    if (id instanceof String s) { lastReel = s; lastAt = SystemClock.uptimeMillis(); }
                } catch (Throwable ignored) { }
            }
        });
        SurfaceTracker.listen((a, now, before) -> {
            if (a == null) return;
            removeChip(a);
            if (now == Surface.PROFILE && before == Surface.REELS && Keys.on(Keys.REEL_ORIGIN)
                    && lastReel != null && SystemClock.uptimeMillis() - lastAt < 15_000L)
                showChip(a, lastReel);
        });
        ModuleLog.line(TAG + "✅ Hooked " + player.getName() + "." + pause.getName());
        FeatureStatusTracker.setHooked("FindReelOrigin");
    }

    private static void removeChip(Activity a) {
        View old = a.getWindow().getDecorView().findViewWithTag(CHIP);
        if (old != null && old.getParent() instanceof ViewGroup g) g.removeView(old);
    }

    private static void showChip(Activity a, String mediaId) {
        String url = Shortcode.reelUrl(mediaId);
        if (url == null) return;
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        float d = a.getResources().getDisplayMetrics().density;
        TextView chip = new TextView(a);
        chip.setTag(CHIP);
        chip.setText(I18n.t(a, R.string.browse_reel_origin_chip));
        chip.setTextColor(Color.WHITE);
        chip.setTextSize(14);
        int ph = (int) (16 * d), pv = (int) (10 * d);
        chip.setPadding(ph, pv, ph, pv);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE6262626);
        bg.setCornerRadius(24 * d);
        chip.setBackground(bg);
        chip.setElevation(6 * d);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = (int) (96 * d);
        chip.setOnClickListener(v -> {
            removeChip(a);
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(a.getPackageName());
                a.startActivity(i);
            } catch (Throwable t) {
                ModuleLog.line(TAG + "⚠️ open " + t);
            }
        });
        decor.addView(chip, lp);
        if (!Keys.on(Keys.REEL_ORIGIN_WAIT)) chip.postDelayed(() -> removeChip(a), 8_000L);
    }
}
