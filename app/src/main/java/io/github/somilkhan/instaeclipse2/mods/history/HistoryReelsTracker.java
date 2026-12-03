package io.github.somilkhan.instaeclipse2.mods.history;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.IgModels;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.core.MediaFields;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Reels viewer: the Clips player (X.08v5 on 457.0.0.55.73) prepares a reel in the boolean method
 * logging "ClipsVideoPlayer.prepareVideo autoPlayEnabled=" (Gs4) whose 2nd argument is the reel
 * item (X.075A, holds the Media in a final field), and pauses it in its only
 * {@code int (String reason)} method with "out_of_playback_range" when the reel scrolls away. The
 * player keeps the playing item in its one field of the item type. Same anchors as ResumeReelsHook.
 *
 * <p>Instagram prepares the next reel before the current one leaves, so a reel's time on screen
 * starts at the later of its prepare and the previous reel's scroll-out.
 */
final class HistoryReelsTracker {
    private HistoryReelsTracker() {}

    static final String ANCHOR = "ClipsVideoPlayer.prepareVideo autoPlayEnabled=";
    static final String SCROLLED_OUT = "out_of_playback_range";
    static final DwellTracker<Object> DWELL = new DwellTracker<>(16);
    private static volatile long lastSwitch;

    static boolean install(DexKitBridge bridge, ClassLoader cl) {
        try {
            List<MethodData> prepares = Dex.kit().findMethod(FindMethod.create().matcher(MethodMatcher.create()
                    .returnType("boolean").usingStrings(ANCHOR)));
            if (prepares.size() != 1) { ModuleLog.line(HistoryRecorder.TAG + "❌ reels: " + prepares.size() + " prepareVideo"); return false; }
            Method prepare = prepares.get(0).getMethodInstance(cl);
            Class<?>[] pp = prepare.getParameterTypes();
            if (pp.length < 2) { ModuleLog.line(HistoryRecorder.TAG + "❌ reels: prepareVideo shape changed"); return false; }
            Class<?> player = prepare.getDeclaringClass();
            Class<?> itemType = pp[1];
            Class<?> mediaClass = Class.forName(IgModels.MEDIA, false, cl);
            Field mediaField = fieldOfType(itemType, mediaClass);
            if (mediaField == null) { ModuleLog.line(HistoryRecorder.TAG + "❌ reels: no Media in " + itemType.getName()); return false; }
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
            for (Field f : player.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && f.getType() == itemType) { item = f; nf++; }
            }
            if (np != 1 || nf != 1) { ModuleLog.line(HistoryRecorder.TAG + "❌ reels: pause=" + np + " item=" + nf); return false; }
            item.setAccessible(true);
            final Field itemField = item;

            XposedBridge.hookMethod(prepare, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    if (!FeatureCatalog.on("history_enabled")) return;
                    try {
                        Object media = mediaField.get(param.args[1]);
                        String id = MediaFields.mediaId(media);
                        if (id != null) DWELL.enter(id, media, android.os.SystemClock.elapsedRealtime());
                    } catch (Throwable ignored) {}
                }
            });
            XposedBridge.hookMethod(pause, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    JitGuard.tick(param.method);
                    if (!SCROLLED_OUT.equals(param.args[0]) || !FeatureCatalog.on("history_enabled")) return;
                    try {
                        Object reel = itemField.get(param.thisObject);
                        Object media = reel != null ? mediaField.get(reel) : null;
                        String id = MediaFields.mediaId(media);
                        long now = android.os.SystemClock.elapsedRealtime();
                        DwellTracker.Visit<Object> v = DWELL.exit(id, now);
                        long dwell = onScreen(v != null ? v.dwellMs : -1, now, lastSwitch);
                        lastSwitch = now;
                        if (dwell >= 0) HistoryRecorder.media(media, dwell, true);
                    } catch (Throwable ignored) {}
                }
            });
            ModuleLog.line(HistoryRecorder.TAG + "✅ reels: " + player.getName() + "." + prepare.getName() + " / " + pause.getName());
            return true;
        } catch (Throwable t) {
            ModuleLog.line(HistoryRecorder.TAG + "❌ reels: " + t);
            return false;
        }
    }

    /** Time on screen of a reel prepared {@code sincePrepare} ms ago, capped at the last switch; -1 if none. */
    static long onScreen(long sincePrepare, long now, long lastSwitch) {
        if (sincePrepare < 0) return -1;
        return lastSwitch > 0 ? Math.min(sincePrepare, Math.max(0, now - lastSwitch)) : sincePrepare;
    }

    static void flush() {
        long now = android.os.SystemClock.elapsedRealtime();
        // Only the playing reel was really on screen; preloaded ones never were.
        List<DwellTracker.Visit<Object>> open = DWELL.exitAll(now);
        DwellTracker.Visit<Object> playing = null;
        for (DwellTracker.Visit<Object> v : open) if (playing == null || v.dwellMs > playing.dwellMs) playing = v;
        if (playing != null) HistoryRecorder.media(playing.model, onScreen(playing.dwellMs, now, lastSwitch), true);
        lastSwitch = 0;
    }

    static Field fieldOfType(Class<?> owner, Class<?> type) {
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || !type.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                return f;
            }
        return null;
    }
}
