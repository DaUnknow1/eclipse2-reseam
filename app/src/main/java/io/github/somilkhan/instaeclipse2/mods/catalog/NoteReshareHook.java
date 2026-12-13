package io.github.somilkhan.instaeclipse2.mods.catalog;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.compat.XposedHelpers;
import io.github.somilkhan.instaeclipse2.utils.core.DexQuery;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * "Hide sharing posts to Notes": the post's {@code enable_media_notes_production} flag turns on
 * the "Add to note" share entry and media notes on posts.
 *
 * <p>457.0.0.55.73: {@code Media.A3i()Boolean} reads the flag (cached), and other code reads it
 * straight from the post tree with {@code LiveTreeJNI.getOptionalBooleanValueByHashCode(int)}
 * (stable name; the hash is the field name's {@code String.hashCode()}). Both answer false
 * while the switch is on.
 */
public class NoteReshareHook {

    static final String KEY = "hide_note_reshare";
    static final String FIELD = "enable_media_notes_production";
    static final int FIELD_HASH = FIELD.hashCode();
    private static final String TAG = "(InstaEclipse | NoteReshare): ";

    public void install(DexKitBridge bridge) {
        int hooks = 0;
        ClassLoader cl = Module.hostClassLoader;
        XC_MethodHook falseWhenOn = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                if (FeatureCatalog.on(KEY)) param.setResult(Boolean.FALSE);
            }
        };
        try {
            for (MethodData md : DexQuery.findMethod(bridge, "q_446341934f95632b", FindMethod.create().matcher(MethodMatcher.create()
                    .declaredClass("com.instagram.feed.media.Media").paramCount(0)
                    .returnType("java.lang.Boolean").usingStrings(FIELD)))) {
                if (!md.isMethod()) continue;
                XposedBridge.hookMethod(md.getMethodInstance(cl), falseWhenOn);
                hooks++;
            }
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ media getter: " + t);
        }
        try {
            Class<?> tree = XposedHelpers.findClass("com.instagram.pando.livetree.LiveTreeJNI", cl);
            XposedHelpers.findAndHookMethod(tree, "getOptionalBooleanValueByHashCode", int.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (forced((Integer) param.args[0], FeatureCatalog.on(KEY))) param.setResult(Boolean.FALSE);
                }
            });
            hooks++;
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ tree reader: " + t);
        }
        ModuleLog.line(TAG + (hooks > 0 ? "✅ " : "❌ ") + hooks + " hook(s)");
        if (hooks > 0) FeatureStatusTracker.setHooked("HideNoteReshare");
    }

    /** Pure decision, unit-tested. The int compare comes first: this reader is a hot path. */
    static boolean forced(int hash, boolean on) {
        return hash == FIELD_HASH && on;
    }
}
