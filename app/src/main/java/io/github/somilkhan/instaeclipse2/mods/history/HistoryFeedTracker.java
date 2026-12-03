package io.github.somilkhan.instaeclipse2.mods.history;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Posts (and reels shown in the feed): Instagram's viewpoint framework. Every visible list item has
 * a ViewpointData (the class whose constructor throws "ViewpointData should not contain a view as
 * model"; X.02rm on 457.0.0.55.73) and on each scroll snapshot Instagram calls its single
 * {@code void (Snapshot)} dispatch method (A01). The snapshot interface reports the item's state
 * ({@code (ViewpointData) -> Enum}: ENTER / UPDATE / EXIT) and visible fraction
 * ({@code (ViewpointData) -> float}). The model is the ViewpointData's Object field holding a
 * {@code com.instagram.feed.media.Media}.
 *
 * <p>Same rule Instagram's own "viewed impression" uses: an item is on screen while at least half
 * of it is visible. The time on screen is measured here, so the "Time on screen" setting works.
 */
final class HistoryFeedTracker {
    private HistoryFeedTracker() {}

    static final String ANCHOR = "ViewpointData should not contain a view as model";
    private static final String CACHE = "History_viewpointDispatch";
    static final float VISIBLE = 0.5f;

    static final DwellTracker<Object> DWELL = new DwellTracker<>(64);

    private static Method stateOf, fractionOf;
    private static Field[] modelFields;
    /** The ViewpointData's final String key (stable across rebinds of the same row), or null. */
    private static Field keyField;
    private static Class<?> mediaClass;

    static boolean install(DexKitBridge bridge, ClassLoader cl) {
        try {
            mediaClass = Class.forName(IgModels.MEDIA, false, cl);
            Method dispatch = DexKitCache.isCacheValid() ? DexKitCache.loadMethod(CACHE, cl) : null;
            if (dispatch == null) {
                Class<?> vd = null;
                List<MethodData> hits = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create().usingStrings(ANCHOR)));
                for (MethodData md : hits) {
                    try { vd = Class.forName(md.getClassName(), false, cl); break; } catch (Throwable ignored) {}
                }
                if (vd == null) { ModuleLog.line(HistoryRecorder.TAG + "❌ ViewpointData not found (" + hits.size() + ")"); return false; }
                dispatch = dispatchOf(vd);
                if (dispatch == null) { ModuleLog.line(HistoryRecorder.TAG + "❌ ViewpointData dispatch not unique in " + vd.getName()); return false; }
                DexKitCache.saveMethod(CACHE, dispatch);
            }
            Class<?> vd = dispatch.getDeclaringClass();
            Class<?> snap = dispatch.getParameterTypes()[0];
            for (Method m : snap.getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length != 1 || p[0] != vd) continue;
                if (m.getReturnType() == float.class) fractionOf = m;
                else if (m.getReturnType().isEnum()) stateOf = m;
            }
            List<Field> fs = new ArrayList<>();
            for (Field f : vd.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType() != Object.class) continue;
                f.setAccessible(true);
                fs.add(f);
            }
            modelFields = fs.toArray(new Field[0]);
            for (Field f : vd.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType() != String.class || !Modifier.isFinal(f.getModifiers())) continue;
                f.setAccessible(true);
                keyField = f;
                break;
            }
            if (fractionOf == null || modelFields.length == 0) {
                ModuleLog.line(HistoryRecorder.TAG + "❌ viewpoint snapshot shape changed (fraction=" + fractionOf + ", models=" + fs.size() + ")");
                return false;
            }
            XposedBridge.hookMethod(dispatch, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("history_enabled")) return;
                    try { onSnapshot(param.thisObject, param.args[0]); } catch (Throwable ignored) {}
                }
            });
            ModuleLog.line(HistoryRecorder.TAG + "✅ feed: " + vd.getName() + "." + dispatch.getName() + " (state "
                    + (stateOf != null ? stateOf.getName() : "-") + ", fraction " + fractionOf.getName() + ")");
            return true;
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "❌ feed: " + t);
            return false;
        }
    }

    /** The only non-static {@code void m(Interface)} declared on the ViewpointData class. */
    static Method dispatchOf(Class<?> vd) {
        Method found = null;
        for (Method m : vd.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class || m.isSynthetic()) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length != 1 || !p[0].isInterface()) continue;
            if (found != null) return null;
            found = m;
        }
        if (found != null) found.setAccessible(true);
        return found;
    }

    private static void onSnapshot(Object vd, Object snapshot) throws Exception {
        Object media = null;
        for (Field f : modelFields) {
            Object v = f.get(vd);
            if (v != null && mediaClass.isInstance(v)) { media = v; break; }
        }
        if (media == null) return;
        String id = io.github.somilkhan.instaeclipse2.utils.core.MediaFields.mediaId(media);
        if (id == null) return;
        Object state = stateOf != null ? stateOf.invoke(snapshot, vd) : null;
        float fraction = (Float) fractionOf.invoke(snapshot, vd);
        boolean visible = onScreen(state instanceof Enum ? ((Enum<?>) state).name() : null, fraction);
        long now = android.os.SystemClock.elapsedRealtime();
        Object k = keyField != null ? keyField.get(vd) : null;
        String part = k != null ? (String) k : String.valueOf(System.identityHashCode(vd));
        if (visible) {
            DWELL.enter(id, part, media, now);
        } else {
            DwellTracker.Visit<Object> v = DWELL.exit(id, part, now);
            if (v != null) HistoryRecorder.media(v.model, v.dwellMs, false);
        }
    }

    /** On screen = not exiting and at least half visible (Instagram's viewed-impression rule). */
    static boolean onScreen(String state, float fraction) {
        if ("EXIT".equals(state)) return false;
        return fraction >= VISIBLE;
    }

    /** App went to the background: everything still visible ends its visit now. */
    static void flush() {
        for (DwellTracker.Visit<Object> v : DWELL.exitAll(android.os.SystemClock.elapsedRealtime()))
            HistoryRecorder.media(v.model, v.dwellMs, false);
    }
}
