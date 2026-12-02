package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;

import org.luckypray.dexkit.DexKitBridge;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.utils.core.IpcSecurity;
import io.github.somilkhan.instaeclipse2.utils.core.MediaFields;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;
import io.github.somilkhan.instaeclipse2.utils.log.ModuleLog;

/**
 * Hook entry point of the MediaCenter parity batch (docs/agent/PARITY_COMPLETION_PLAN.md). Called once from
 * Module after the core hooks; each install must catch its own failures and report its status id.
 *
 * <ul>
 *   <li>MediaCenter / DownloadCollections / KeepPostDate: framework-level — the downloads index is
 *   written by {@link MediaCenterSink} from DownloadPublisher; this registers the companion
 *   "saved" receiver and resolves Media.taken_at for exact post dates.</li>
 *   <li>Feed / Reels / Story download buttons: see {@link MediaButtons}.</li>
 * </ul>
 */
public final class MediaCenterHooks {
    private MediaCenterHooks() {}

    private static final String TAG = MediaCenterSink.TAG;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    public static void install(DexKitBridge bridge, ClassLoader cl) {
        try { MediaFields.resolveTyped(bridge, cl, "taken_at"); }
        catch (Throwable t) { ModuleLog.line(TAG + "taken_at: " + t); }
        try { MediaButtons.installFeed(bridge, cl); } catch (Throwable t) { ModuleLog.line(TAG + "feed button: " + t); }
        try { MediaButtons.installReels(bridge, cl); } catch (Throwable t) { ModuleLog.line(TAG + "reels button: " + t); }
        try { MediaButtons.installStories(bridge, cl); } catch (Throwable t) { ModuleLog.line(TAG + "story button: " + t); }
        registerReceiver(0);
        FeatureStatusTracker.setHooked("MediaCenter");
        FeatureStatusTracker.setHooked("DownloadCollections");
        FeatureStatusTracker.setHooked("KeepPostDate");
        ModuleLog.line(TAG + "✅ framework-only: downloads index, collections, keep post date ready");
    }

    /** The application context may not exist yet at install time; retry briefly. */
    private static void registerReceiver(int attempt) {
        Context app = AndroidAppHelper.currentApplication();
        if (app == null) {
            if (attempt < 30) new Handler(Looper.getMainLooper()).postDelayed(() -> registerReceiver(attempt + 1), 1000);
            return;
        }
        try {
            IpcSecurity.registerCompanionOnlyReceiver(app, new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent intent) {
                    if (!MediaCenterSink.ACTION_SAVED.equals(intent.getAction())) return;
                    IO.execute(() -> {
                        List<Long> added = MediaActions.syncCompanion(app, false);
                        for (Long id : added) MediaCollections.onSaved(app, id);
                    });
                }
            }, new IntentFilter(MediaCenterSink.ACTION_SAVED));
        } catch (Throwable t) {
            ModuleLog.line(TAG + "receiver: " + t);
        }
    }
}
