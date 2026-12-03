package io.github.somilkhan.instaeclipse2.mods.browse;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Story organizer (story_organizer_*). Same anchor as the existing story tray filter
 * (mods/piko/StoryTrayFilterHook): ReelStore's static tray merge, found by its systrace string
 * "ReelStore.maybeAddNewTrayReelResponseItemIntfs" (X.04ol.A0G on 457.0.0.55.73, resolved offline).
 * The List argument of ReelResponseItemIntf is replaced by the organized copy before the merge; the
 * viewer plays the tray in that order. Fields are read through the generic Pando accessor
 * (IgModels.read): latest_reel_media, seen, muted, has_besties_media, media_count, user.username,
 * reel_type. The unseen count is drawn next to each name in the tray (reels_tray_container).
 */
final class StoryOrganizer {
    private StoryOrganizer() {}

    private static final String TAG = "(InstaEclipse | Browse.StoryOrganizer): ";
    private static final String INTF = "com.instagram.model.reels.ReelResponseItemIntf";
    /** username -> story count, from the last merge */
    static final Map<String, Integer> COUNTS = new ConcurrentHashMap<>();
    private static Method typeGetter;

    static void install(DexKitBridge bridge) {
        ClassLoader cl = Module.hostClassLoader;
        Class<?> intf;
        try {
            intf = Class.forName(INTF, false, cl);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + INTF + " missing");
            return;
        }
        Method target = null;
        int n = 0, listIndex = -1;
        for (MethodData md : Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                .returnType("void").usingStrings("ReelStore.maybeAddNewTrayReelResponseItemIntfs")))) {
            Method m;
            try { m = md.getMethodInstance(cl); } catch (Throwable t) { continue; }
            if (!Modifier.isStatic(m.getModifiers())) continue;
            Class<?>[] p = m.getParameterTypes();
            int li = -1;
            for (int i = 0; i < p.length; i++) if (p[i] == List.class) { li = i; break; }
            if (li < 0 || p.length < 2) continue;
            target = m;
            listIndex = li;
            n++;
        }
        if (n != 1) {
            ModuleLog.line(TAG + "❌ expected 1 tray merge method, found " + n);
            return;
        }
        for (Method m : intf.getMethods()) {
            Class<?> r = m.getReturnType();
            if (m.getParameterCount() == 0 && r.isEnum() && hasConstant(r, "ads_reel")) { typeGetter = m; break; }
        }
        final int idx = listIndex;
        XposedBridge.hookMethod(target, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (!Keys.on(Keys.ORG)) return;
                Object arg = param.args[idx];
                if (!(arg instanceof List)) return;
                try {
                    List<?> out = organize((List<?>) arg, intf);
                    if (out != null) param.args[idx] = out;
                } catch (Throwable t) {
                    ModuleLog.line(TAG + "⚠️ " + t);
                }
            }
        });
        ModuleLog.line(TAG + "✅ Hooked " + target.getDeclaringClass().getName() + "." + target.getName());
        FeatureStatusTracker.setHooked("StoryOrganizer");
    }

    static TrayOrganizer.Options options() {
        TrayOrganizer.Options o = new TrayOrganizer.Options();
        o.order = Keys.num(Keys.ORG_ORDER);
        o.seen = Keys.num(Keys.ORG_SEEN);
        o.muted = Keys.num(Keys.ORG_MUTED);
        o.hours = Keys.num(Keys.ORG_HOURS);
        o.friendsFirst = Keys.on(Keys.ORG_FRIENDS);
        o.continuous = Keys.on(Keys.ORG_CONTINUOUS);
        return o;
    }

    private static List<?> organize(List<?> items, Class<?> intf) {
        TrayOrganizer.Options o = options();
        boolean count = Keys.on(Keys.ORG_COUNT);
        if (o.isNoop() && !count) return null;
        List<TrayOrganizer.Item> mapped = new ArrayList<>(items.size());
        List<Object> foreign = new ArrayList<>();
        for (Object it : items) {
            if (!intf.isInstance(it)) { foreign.add(it); continue; }
            Object user = IgModels.read(it, "user");
            String name = IgModels.readString(user, "username");
            int c = (int) number(IgModels.read(it, "media_count"));
            TrayOrganizer.Item item = new TrayOrganizer.Item(it, name, number(IgModels.read(it, "latest_reel_media")),
                    number(IgModels.read(it, "seen")), Boolean.TRUE.equals(IgModels.readBoolean(it, "muted")),
                    Boolean.TRUE.equals(IgModels.readBoolean(it, "has_besties_media")), c, type(it));
            // The tray response carries the account's story count, not per-story seen state, so the
            // count is shown only on rings that still have unseen stories.
            if (name != null) { if (c > 0 && item.unseen()) COUNTS.put(name, c); else COUNTS.remove(name); }
            mapped.add(item);
        }
        if (o.isNoop()) return null;
        List<TrayOrganizer.Item> sorted = TrayOrganizer.organize(mapped, o, System.currentTimeMillis() / 1000L);
        List<Object> out = new ArrayList<>(sorted.size() + foreign.size());
        for (TrayOrganizer.Item i : sorted) out.add(i.ref);
        out.addAll(foreign);
        return out;
    }

    private static String type(Object item) {
        try {
            if (typeGetter != null) {
                Object v = typeGetter.invoke(item);
                if (v != null) return String.valueOf(v);
            }
        } catch (Throwable ignored) { }
        return IgModels.readString(item, "reel_type");
    }

    static long number(Object v) {
        return v instanceof Number ? ((Number) v).longValue() : 0L;
    }

    private static boolean hasConstant(Class<?> e, String value) {
        try {
            Object[] cs = e.getEnumConstants();
            if (cs == null) return false;
            for (Object c : cs) {
                try { if (value.equals(String.valueOf(c))) return true; } catch (Throwable ignored) { }
            }
        } catch (Throwable ignored) { }
        return false;
    }

    // ---- unseen story count in the tray ----

    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<TextView, String> ORIGINAL = new WeakHashMap<>();
    private static int trayId = -1;

    @SuppressLint("DiscouragedApi")
    static void watchTray(Activity a) {
        if (a == null || !Keys.on(Keys.ORG_COUNT)) return;
        try {
            if (trayId == -1) trayId = a.getResources().getIdentifier("reels_tray_container", "id", a.getPackageName());
            if (trayId == 0) return;
            View tray = a.findViewById(trayId);
            if (tray == null || !WATCHED.add(tray)) return;
            tray.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override public boolean onPreDraw() {
                    if (Keys.on(Keys.ORG_COUNT)) label(tray);
                    return true;
                }
            });
            FeatureStatusTracker.setHooked("StoryOrganizerCount");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "⚠️ tray: " + t);
        }
    }

    private static void label(View v) {
        if (v instanceof TextView tv) {
            CharSequence cur = tv.getText();
            if (cur == null) return;
            String s = cur.toString();
            String base = ORIGINAL.get(tv);
            if (base == null || !s.equals(TrayOrganizer.countLabel(base, count(base)))) base = s;
            Integer c = COUNTS.get(base);
            if (c == null || c <= 0) return;
            ORIGINAL.put(tv, base);
            String want = TrayOrganizer.countLabel(base, c);
            if (!want.equals(s)) tv.setText(want);
        } else if (v instanceof ViewGroup g) {
            for (int i = 0; i < g.getChildCount(); i++) label(g.getChildAt(i));
        }
    }

    private static int count(String name) {
        Integer c = COUNTS.get(name);
        return c == null ? 0 : c;
    }
}
