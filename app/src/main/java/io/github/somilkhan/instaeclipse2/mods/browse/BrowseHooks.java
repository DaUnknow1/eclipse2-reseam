package io.github.somilkhan.instaeclipse2.mods.browse;

import org.luckypray.dexkit.DexKitBridge;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.hooks.HookLoader;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the Browse parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 */
public final class BrowseHooks {
    private BrowseHooks() {}

    private static final String TAG = "(InstaEclipse | Browse): ";

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        // Screen tracker: cheap (two onResume hooks) and needed by most switches below.
        HookLoader.run("Browse.Surface", SurfaceTracker::install);
        HookLoader.onDemand("Browse.Views", () -> Keys.anyDiscover() || Keys.on(Keys.HIDE_SAVE_REELS), ViewFilter::install);
        HookLoader.onDemand("Browse.Touch", Keys::anyTouch, () -> wrap("Touch", TouchRouter::install));
        HookLoader.onDemand("Browse.StoryOrganizer", () -> Keys.on(Keys.ORG), () -> {
            StoryOrganizer.install(bridge);
            SurfaceTracker.listen((a, now, before) -> { if (now == Surface.HOME && a != null) StoryOrganizer.watchTray(a); });
        });
        HookLoader.onDemand("Browse.InstantsWindow", () -> Keys.on(Keys.INSTANTS_SCREENSHOTS) || Keys.on(Keys.INSTANTS_NEW_UI),
                Instants::installScreenshots);
        HookLoader.onDemand("Browse.InstantsPreview", () -> Keys.on(Keys.INSTANTS_PREVIEW), Instants::installPreview);
        HookLoader.onDemand("Browse.ScrollBreak", () -> Keys.on(Keys.SCROLL_BREAK), ScrollBreak::install);
        HookLoader.onDemand("Browse.StoriesSound", () -> Keys.on(Keys.STORIES_SOUND), StoriesSound::install);
        HookLoader.onDemand("Browse.ReelOrigin", () -> Keys.on(Keys.REEL_ORIGIN), () -> wrap("ReelOrigin", () -> ReelOrigin.install(bridge)));
        HookLoader.onDemand("Browse.HomeToolbar", () -> Keys.on(Keys.TOOLBAR), HomeToolbar::install);
        // Save-button hiding rides on mods/feed/FeedUfiButtonsHook (posts) and ViewFilter (reels).
        HookLoader.onDemand("Browse.HideSavePosts", () -> Keys.on(Keys.HIDE_SAVE_POSTS), () -> FeatureStatusTracker.setHooked("HideSavePosts"));
        // Comment GIF names ride on the comment long-press popup (mods/misc/CommentCopyHook).
        HookLoader.onDemand("Browse.CommentGif", () -> Keys.on(Keys.COMMENT_GIF), () -> FeatureStatusTracker.setHooked("CommentGifName"));
    }

    interface Install { void run() throws Throwable; }

    private static void wrap(String name, Install i) {
        try {
            i.run();
        } catch (Throwable t) {
            ModuleLog.line(TAG + "❌ " + name + ": " + t);
            throw new RuntimeException(t);
        }
    }
}
