package io.github.somilkhan.instaeclipse2.mods.history;

import org.luckypray.dexkit.DexKitBridge;

/**
 * Hook entry point of the History parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 */
public final class HistoryHooks {
    private HistoryHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
    }
}
