package io.github.somilkhan.instaeclipse2.mods.analyzer;

import org.luckypray.dexkit.DexKitBridge;

/**
 * Hook entry point of the Analyzer parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 */
public final class AnalyzerHooks {
    private AnalyzerHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
    }
}
