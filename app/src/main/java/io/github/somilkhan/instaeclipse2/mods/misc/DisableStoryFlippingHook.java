package io.github.somilkhan.instaeclipse2.mods.misc;
import io.github.somilkhan.instaeclipse2.utils.core.DexQuery;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.util.List;

import io.github.somilkhan.instaeclipse2.compat.XC_MethodHook;
import io.github.somilkhan.instaeclipse2.compat.XposedBridge;
import io.github.somilkhan.instaeclipse2.Xposed.Module;
import io.github.somilkhan.instaeclipse2.utils.core.DexKitCache;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

public class DisableStoryFlippingHook {

    private static final XC_MethodHook HOOK = new XC_MethodHook() {
        @Override
        protected void beforeHookedMethod(MethodHookParam param) throws Throwable { io.github.somilkhan.instaeclipse2.utils.core.JitGuard.tick(param.method);
            if (FeatureFlags.disableStoryFlipping) param.setResult(null);
        }
    };

    public void handleStoryFlippingDisable(DexKitBridge bridge) {
        if (DexKitCache.isCacheValid()) {
            Method cached = DexKitCache.loadMethod("StoryFlipping", Module.hostClassLoader);
            if (cached != null) {
                XposedBridge.hookMethod(cached, HOOK);
                io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker.setHooked("DisableStoryFlipping");
                ModuleLog.line("(InstaEclipse | StoryFlipping): ✅ Hooked (dynamic check): " + cached.getDeclaringClass().getName() + "." + cached.getName());
                return;
            }
        }
        try {
            findAndHookMethod(bridge);
        } catch (Exception e) {
            ModuleLog.line("(InstaEclipse | StoryFlipping): ❌ Error handling Story Flipping hook: " + e.getMessage());
        }
    }

    private void findAndHookMethod(DexKitBridge bridge) {
        try {
            // Step 1: the "story item finished → advance" callback on ReelViewerFragment.
            // IG 452+: typed A1L(ReelItem)V holding the "end_scene" check; the (Object)V
            // interface method became a bare bridge to it, and the progress callback also calls
            // it at 100%, so hooking it covers both paths.
            String rvf = "instagram.features.stories.fragment.ReelViewerFragment";
            List<MethodData> methods = DexQuery.findMethod(bridge, "q_f99e92252e895739", 
                    FindMethod.create().matcher(
                            MethodMatcher.create()
                                    .declaredClass(rvf)
                                    .paramTypes("com.instagram.model.reels.ReelItem")
                                    .returnType("void")
                                    .usingStrings("end_scene")
                    )
            );
            // IG <=451: the (Object)V interface method itself held the body.
            if (methods.isEmpty()) {
                methods = DexQuery.findMethod(bridge, "q_79b8706a15cbd5c1", 
                        FindMethod.create().matcher(
                                MethodMatcher.create()
                                        .declaredClass(rvf)
                                        .paramTypes("java.lang.Object")
                                        .returnType("void")
                                        .usingStrings("userSession")
                        )
                );
            }

            // IG 458+: "end_scene" moved into an enum constant, so the typed callback no longer
            // holds the literal. It is still the only (ReelItem)V on the fragment that opens the
            // "comment" scene and null-checks "userSession".
            if (methods.isEmpty()) {
                methods = DexQuery.findMethod(bridge, "q_b3bb15d26e9e1f54", 
                        FindMethod.create().matcher(
                                MethodMatcher.create()
                                        .declaredClass(rvf)
                                        .paramTypes("com.instagram.model.reels.ReelItem")
                                        .returnType("void")
                                        .usingStrings("comment", "userSession")
                        )
                );
                if (methods.size() > 1) {
                    ModuleLog.line("(InstaEclipse | StoryFlipping): ⚠️ " + methods.size()
                            + " story-advance candidates, not guessing");
                    return;
                }
            }

            if (methods.isEmpty()) {
                ModuleLog.line("(InstaEclipse | StoryFlipping): ❌ story-advance method not found (end_scene / userSession / comment).");
                io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker.setBroken("DisableStoryFlipping", "story-advance method not found");
                return;
            }

            // Step 2: Hook the correct method
            for (MethodData method : methods) {
                try {
                    Method targetMethod = method.getMethodInstance(Module.hostClassLoader);
                    DexKitCache.saveMethod("StoryFlipping", targetMethod);
                    XposedBridge.hookMethod(targetMethod, HOOK);
                    io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker.setHooked("DisableStoryFlipping");

                    ModuleLog.line("(InstaEclipse | StoryFlipping): ✅ Hooked (dynamic check): " +
                            method.getClassName() + "." + method.getName());
                    return;

                } catch (Exception e) {
                    ModuleLog.line("(InstaEclipse | StoryFlipping): ❌ Error hooking method: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            ModuleLog.line("(InstaEclipse | StoryFlipping): ❌ Error during dynamic method discovery: " + e.getMessage());
        }
    }
}
