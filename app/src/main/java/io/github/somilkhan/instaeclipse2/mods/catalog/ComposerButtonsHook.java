package io.github.somilkhan.instaeclipse2.mods.catalog;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindClass;
import org.luckypray.dexkit.query.matchers.ClassMatcher;
import org.luckypray.dexkit.query.matchers.FieldMatcher;
import org.luckypray.dexkit.result.ClassData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.utils.core.JitGuard;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;
import io.github.somilkhan.instaeclipse2.utils.core.Dex;

/**
 * Hides individual buttons in the DM message bar (camera, gallery, voice, sticker).
 *
 * <p>457.0.0.55.73: the bar's buttons are models of abstract class X.0JdV, each tagged with a
 * button-kind enum (X.013w: CAMERA, GALLERY, VOICE_MESSAGE, STICKER, STICKER_SEARCH, ...) in an
 * instance field. X.0JdV.A0B(state)Z decides whether a button is shown; we answer false for the
 * kinds the user hid, so Instagram lays out the rest itself.
 */
public class ComposerButtonsHook {

    private static final String TAG = "(InstaEclipse | ComposerButtons): ";
    private static Field kindField;

    public void install(DexKitBridge bridge) {
        try {
            ClassLoader cl = Module.hostClassLoader;
            List<ClassData> enums = Dex.kit().findClass(FindClass.create().matcher(ClassMatcher.create()
                    .superClass("java.lang.Enum").usingStrings("VOICE_MESSAGE", "STICKER_SEARCH", "GALLERY", "CAMERA")));
            if (enums.size() != 1) {
                ModuleLog.line(TAG + "❌ expected 1 composer button enum, found " + enums.size());
                return;
            }
            Class<?> kind = enums.get(0).getInstance(cl);

            Method target = null;
            int n = 0;
            for (ClassData cd : Dex.kit().findClass(FindClass.create().matcher(ClassMatcher.create()
                    .addField(FieldMatcher.create().type(kind.getName()))))) {
                Class<?> c = cd.getInstance(cl);
                if (!Modifier.isAbstract(c.getModifiers()) || c.isInterface()) continue;
                Field f = null;
                for (Field cand : c.getDeclaredFields()) {
                    if (!Modifier.isStatic(cand.getModifiers()) && cand.getType() == kind) f = cand;
                }
                if (f == null) continue;
                for (Method m : c.getDeclaredMethods()) {
                    if (Modifier.isStatic(m.getModifiers()) || Modifier.isAbstract(m.getModifiers())) continue;
                    if (m.getReturnType() != boolean.class || m.getParameterCount() != 1) continue;
                    Class<?> p = m.getParameterTypes()[0];
                    if (p == Object.class || p.isPrimitive() || "equals".equals(m.getName())) continue;
                    target = m;
                    kindField = f;
                    n++;
                }
            }
            if (n != 1) {
                ModuleLog.line(TAG + "❌ expected 1 composer button visibility check, found " + n);
                return;
            }
            kindField.setAccessible(true);
            XposedBridge.hookMethod(target, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) { JitGuard.tick(param.method);
                    try {
                        Object k = kindField.get(param.thisObject);
                        if (k instanceof Enum && hidden(((Enum<?>) k).name())) param.setResult(false);
                    } catch (Throwable t) {
                        ModuleLog.line(TAG + "⚠️ " + t);
                    }
                }
            });
            ModuleLog.line(TAG + "✅ Hooked " + target.getDeclaringClass().getName() + "." + target.getName());
            FeatureStatusTracker.setHooked("HideComposerButtons");
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + t);
        }
    }

    /** Enum constant name -> catalog key; pure so it can be unit tested. */
    public static String keyFor(String kind) {
        if (kind == null) return null;
        switch (kind) {
            case "CAMERA": return "hide_composer_camera";
            case "GALLERY": return "hide_composer_gallery";
            case "VOICE_MESSAGE": return "hide_composer_voice";
            case "STICKER":
            case "STICKER_SEARCH": return "hide_composer_sticker";
            default: return null;
        }
    }

    static boolean hidden(String kind) {
        String key = keyFor(kind);
        return key != null && FeatureCatalog.on(key);
    }
}
