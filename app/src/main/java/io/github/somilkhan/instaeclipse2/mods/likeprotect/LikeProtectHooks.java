package io.github.somilkhan.instaeclipse2.mods.likeprotect;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the LikeProtect parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Post and
 * reel likes are held by the existing LikeUndoHook (now area-aware, see LikeRules); this adds the
 * comment like sender. Each install catches its own failures and reports its status id.
 */
public final class LikeProtectHooks {
    private LikeProtectHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        try { new CommentLikeHook().install(bridge, cl); }
        catch (Throwable t) { ModuleLog.line("(InstaEclipse | LikeProtectComments): failed " + t); }
    }
}
