package io.github.somilkhan.instaeclipse2.mods;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/** Installs the MyInsta parity-completion batches, each isolated so one failure never blocks the rest. */
public final class BatchHooks {
    private BatchHooks() {}

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        // Crash guard (security batch): the resume prompt is a core part of the crash reporter, and in
        // safe mode none of the batches install, exactly like the non-core hooks in Module.
        io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader.run("CrashReporter.resume", io.github.somilkhan.instaeclipse2.mods.security.SecurityHooks::installResumePrompt);
        if (io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader.isSafeMode()) { ModuleLog.line("(InstaEclipse | BatchHooks): safe mode, batches skipped"); return; }
        try { io.github.somilkhan.instaeclipse2.mods.likeprotect.LikeProtectHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | LikeProtect): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.history.HistoryHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | History): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.mediacenter.MediaCenterHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | MediaCenter): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.analyzer.AnalyzerHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | Analyzer): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.alerts.AlertsHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | Alerts): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.browse.BrowseHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | Browse): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.security.SecurityHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | Security): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.foldable.FoldableHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | Foldable): failed " + t); }
        try { io.github.somilkhan.instaeclipse2.mods.leftovers.LeftoverHooks.install(bridge, cl); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | Leftovers): failed " + t); }
        try { new io.github.somilkhan.instaeclipse2.mods.piko.InteractionReceiptsHook().install(bridge); } catch (Throwable t) { ModuleLog.line("(InstaEclipse | InteractionReceipts): failed " + t); }
    }
}
