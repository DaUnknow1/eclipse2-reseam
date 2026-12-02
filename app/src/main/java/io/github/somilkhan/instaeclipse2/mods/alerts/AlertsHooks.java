package io.github.somilkhan.instaeclipse2.mods.alerts;

import org.luckypray.dexkit.DexKitBridge;

/**
 * Hook entry point of the Alerts parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 */
public final class AlertsHooks {
    private AlertsHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
    }
}
