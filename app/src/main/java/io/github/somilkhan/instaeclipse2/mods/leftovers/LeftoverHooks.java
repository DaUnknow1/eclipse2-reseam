package io.github.somilkhan.instaeclipse2.mods.leftovers;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/** Parity leftovers (secret voice notes, Blend visits), each isolated; called from {@code BatchHooks}. */
public final class LeftoverHooks {
    private LeftoverHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        try { new SecretVoiceHook().install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | SecretVoice): failed " + t); }
        try { new BlendVisitHook().install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | BlendVisits): failed " + t); }
    }
}
