package io.github.somilkhan.instaeclipse2.mods.foldable;

import org.luckypray.dexkit.DexKitBridge;

/**
 * Hook entry point of the Foldable parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 */
public final class FoldableHooks {
    private FoldableHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
    }
}
