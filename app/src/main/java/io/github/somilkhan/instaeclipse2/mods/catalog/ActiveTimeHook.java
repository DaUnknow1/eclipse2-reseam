package io.github.somilkhan.instaeclipse2.mods.catalog;

import android.content.Context;
import android.content.res.Resources;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;
import org.luckypray.dexkit.result.UsingFieldData;

import java.lang.reflect.Field;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import io.github.somilkhan.instaeclipse2.R;
import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.i18n.I18n;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * DM presence label ("Active 5m ago" / "Active now" in the inbox and chat header).
 *
 * <p>457.0.0.55.73: {@code X.01XN.A04(Resources, List)} builds it from the first presence
 * entry ({@code X.03Ip}: last-active millis {@code A01:J}, online flag {@code A05:Z}). It shows
 * "Active now" until 6.5 minutes (390000 ms) after the person leaves. Both fields are read from
 * the method's own field uses, so nothing obfuscated is hard-coded.
 * <ul>
 * <li>{@code exact_active_time}: "Active at 15:42" / "Active yesterday at 15:42".</li>
 * <li>{@code accurate_active_status}: "Active now" only while the online flag is set.</li>
 * </ul>
 */
public class ActiveTimeHook {

    static final String EXACT = "exact_active_time", ACCURATE = "accurate_active_status";
    static final long NOW_WINDOW = 390_000L;
    private static final String TAG = "(InstaEclipse | ActiveTime): ";
    private static volatile Field timeField, onlineField;

    public void install(DexKitBridge bridge) {
        try {
            for (MethodData md : bridge.findMethod(FindMethod.create().matcher(MethodMatcher.create()
                    .paramTypes("android.content.res.Resources", "java.util.List").returnType("java.lang.String")
                    .usingNumbers(NOW_WINDOW)
                    .addInvoke(MethodMatcher.create().declaredClass("android.content.res.Resources").name("getQuantityString"))))) {
                ClassLoader cl = Module.hostClassLoader;
                for (UsingFieldData u : md.getUsingFields()) {
                    String t = u.getField().getTypeName();
                    if ("long".equals(t) && timeField == null) timeField = u.getField().getFieldInstance(cl);
                    else if ("boolean".equals(t) && onlineField == null) onlineField = u.getField().getFieldInstance(cl);
                }
                if (timeField == null || onlineField == null) {
                    ModuleLog.line(TAG + "❌ presence fields not found in " + md.getName());
                    return;
                }
                timeField.setAccessible(true);
                onlineField.setAccessible(true);
                XposedBridge.hookMethod(md.getMethodInstance(cl), new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                        boolean exact = FeatureCatalog.on(EXACT), accurate = FeatureCatalog.on(ACCURATE);
                        if (!exact && !accurate) return;
                        String label = relabel((Resources) param.args[0], (List<?>) param.args[1], exact, accurate);
                        if (label != null) param.setResult(label);
                    }
                });
                ModuleLog.line(TAG + "✅ Hooked " + md.getClassName() + "." + md.getName());
                traceInboxGate(md.getMethodInstance(cl).getDeclaringClass());
                FeatureStatusTracker.setHooked("ActiveTime");
                return;
            }
            ModuleLog.line(TAG + "❌ presence label method not found");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }

    private static final java.util.concurrent.atomic.AtomicInteger TRACE = new java.util.concurrent.atomic.AtomicInteger();

    /**
     * Diagnostic only: the inbox shows presence instead of "Sent …" when {@code (int, List)Z} in the
     * presence class says the person was active within IG's window. Logs the window and the age so
     * the next device log shows why a row kept "Sent …". Changes nothing.
     */
    private static void traceInboxGate(Class<?> owner) {
        for (java.lang.reflect.Method m : owner.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getReturnType() != boolean.class || p.length != 2 || p[0] != int.class || p[1] != List.class) continue;
            XposedBridge.hookMethod(m, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (!FeatureCatalog.on(EXACT) || TRACE.getAndIncrement() >= 15) return;
                    try {
                        List<?> l = (List<?>) param.args[1];
                        Object p0 = l == null || l.isEmpty() ? null : l.get(0);
                        long age = p0 == null ? -1 : (System.currentTimeMillis() - timeField.getLong(p0)) / 60_000L;
                        ModuleLog.line(TAG + "inbox gate window=" + param.args[0] + "min ageMin=" + age
                                + " online=" + (p0 != null && onlineField.getBoolean(p0)) + " show=" + param.getResult());
                    } catch (Throwable ignored) { }
                }
            });
            ModuleLog.line(TAG + "inbox gate traced: " + owner.getName() + "." + m.getName());
            return;
        }
    }

    private static String relabel(Resources res, List<?> list, boolean exact, boolean accurate) {
        try {
            if (list == null || list.isEmpty() || list.get(0) == null) return null;
            Object p = list.get(0);
            long last = timeField.getLong(p);
            boolean online = onlineField.getBoolean(p);
            long now = System.currentTimeMillis();
            int mode = mode(last, online, now, exact, accurate);
            if (mode == KEEP) return null;
            Context c = AndroidAppHelper.currentApplication();
            if (mode == MINUTES) {
                int id = res.getIdentifier("direct_digest_is_active_x_mins_ago", "plurals", c.getPackageName());
                int mins = (int) Math.max(1, (now - last) / 60_000L);
                return id == 0 ? null : res.getQuantityString(id, mins, mins);
            }
            String clock = android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date(last));
            return I18n.t(c, mode == AT_TODAY ? R.string.cat_active_at : R.string.cat_active_yesterday_at, clock);
        } catch (Throwable t) {
            return null;
        }
    }

    static final int KEEP = 0, MINUTES = 1, AT_TODAY = 2, AT_YESTERDAY = 3;

    /** Pure decision, unit-tested. */
    static int mode(long last, boolean online, long now, boolean exact, boolean accurate) {
        if (last <= 0 || online) return KEEP;
        boolean nativeNow = now - last <= NOW_WINDOW;
        if (nativeNow && !accurate) return KEEP;
        if (exact) {
            int day = day(now, last, TimeZone.getDefault());
            if (day == 0) return AT_TODAY;
            if (day == 1) return AT_YESTERDAY;
            return nativeNow ? MINUTES : KEEP;
        }
        return nativeNow ? MINUTES : KEEP;
    }

    /** 0 = same calendar day, 1 = the day before, -1 = older or in the future. */
    static int day(long now, long then, TimeZone tz) {
        if (then > now) return -1;
        Calendar a = Calendar.getInstance(tz), b = Calendar.getInstance(tz);
        a.setTimeInMillis(now);
        b.setTimeInMillis(then);
        if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)) return 0;
        a.add(Calendar.DAY_OF_YEAR, -1);
        if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)) return 1;
        return -1;
    }
}
