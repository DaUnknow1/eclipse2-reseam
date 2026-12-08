package io.github.somilkhan.instaeclipse2.mods.catalog;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindClass;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.ClassMatcher;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.ClassData;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.DexQuery;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Hide interest prompts": the "Interested? / Not interested" content-control card Instagram adds
 * under some feed posts.
 *
 * <p>457.0.0.55.73:
 * <ul>
 *   <li>{@code Media.A2B()} reads the post's {@code feed_on_impression_control} tree; returning
 *   null removes the control for every surface that asks the post.</li>
 *   <li>Feed row binders ({@code buildRowViewTypes}, X.06tQ / X.06uO) also read the tree directly
 *   and add the row type {@code CONTENT_CONTROL_UNIFIED} (X.02vI, enum names kept) through the row
 *   builder's {@code (?, Object, Object, int)V} adder. That one add is skipped, only while a
 *   binder runs.</li>
 * </ul>
 */
public class InterestPromptHook {

    static final String KEY = "hide_interest_prompt";
    private static final String TAG = "(InstaEclipse | InterestPrompt): ";
    private static final String ROW = "CONTENT_CONTROL_UNIFIED";
    private static final ThreadLocal<Boolean> IN_BINDER = new ThreadLocal<>();
    private static volatile int rowOrdinal = -1;

    public void install(DexKitBridge bridge) {
        int hooks = 0;
        ClassLoader cl = Module.hostClassLoader;
        try {
            for (MethodData md : DexQuery.findMethod(bridge, "q_cdfd5e9592b9ff88", FindMethod.create().matcher(MethodMatcher.create()
                    .declaredClass("com.instagram.feed.media.Media").paramCount(0)
                    .usingStrings("feed_on_impression_control")))) {
                if (!md.isMethod() || "void".equals(md.getReturnTypeName())) continue; // skip <clinit>
                XposedBridge.hookMethod(md.getMethodInstance(cl), new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                        if (FeatureCatalog.on(KEY)) param.setResult(null);
                    }
                });
                hooks++;
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ media getter: " + t);
        }
        try {
            hooks += installRowSkip(bridge, cl);
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ feed row: " + t);
        }
        ModuleLog.line(TAG + (hooks > 0 ? "✅ " : "❌ ") + hooks + " hook(s)");
        if (hooks > 0) FeatureStatusTracker.setHooked("HideInterestPrompt");
    }

    private int installRowSkip(DexKitBridge bridge, ClassLoader cl) throws Throwable {
        List<ClassData> enums = bridge.findClass(FindClass.create().matcher(ClassMatcher.create()
                .superClass("java.lang.Enum").usingStrings(ROW, "content_control_unified")));
        if (enums.size() != 1) {
            ModuleLog.line(TAG + "⚠️ row type enum: " + enums.size() + " matches");
            return 0;
        }
        Class<?> rowEnum = enums.get(0).getInstance(cl);
        for (Object c : rowEnum.getEnumConstants()) {
            if (ROW.equals(((Enum<?>) c).name())) rowOrdinal = ((Enum<?>) c).ordinal();
        }
        if (rowOrdinal < 0) return 0;
        List<MethodData> binders = DexQuery.findMethod(bridge, "q_5d99d280359292ee", FindMethod.create().matcher(MethodMatcher.create()
                .name("buildRowViewTypes").addUsingField(org.luckypray.dexkit.query.matchers.FieldMatcher.create()
                        .declaredClass(rowEnum.getName()))));
        Set<Method> adders = new LinkedHashSet<>();
        int n = 0;
        for (MethodData b : binders) {
            for (MethodData inv : b.getInvokes()) {
                List<String> p = inv.getParamTypeNames();
                if (p.size() == 4 && "java.lang.Object".equals(p.get(1)) && "java.lang.Object".equals(p.get(2))
                        && "int".equals(p.get(3)) && "void".equals(inv.getReturnTypeName())) {
                    adders.add(inv.getMethodInstance(cl));
                }
            }
            XposedBridge.hookMethod(b.getMethodInstance(cl), new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    if (FeatureCatalog.on(KEY)) IN_BINDER.set(Boolean.TRUE);
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) { IN_BINDER.remove(); }
            });
            n++;
        }
        for (Method a : adders) {
            XposedBridge.hookMethod(a, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (skip(IN_BINDER.get() == Boolean.TRUE, (Integer) param.args[3], rowOrdinal)) param.setResult(null);
                }
            });
            n++;
        }
        ModuleLog.line(TAG + "feed rows: " + binders.size() + " binder(s), " + adders.size() + " adder(s), ordinal " + rowOrdinal);
        return adders.isEmpty() ? 0 : n;
    }

    /** Pure decision, unit-tested. */
    static boolean skip(boolean inBinder, int rowType, int contentControlOrdinal) {
        return inBinder && contentControlOrdinal >= 0 && rowType == contentControlOrdinal;
    }
}
