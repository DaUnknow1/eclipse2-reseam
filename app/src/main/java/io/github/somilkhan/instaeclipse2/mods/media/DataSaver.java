package io.github.somilkhan.instaeclipse2.mods.media;

import android.content.Context;
import android.net.ConnectivityManager;
import android.os.SystemClock;

import io.github.somilkhan.instaeclipse2.compat.AndroidAppHelper;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureFlags;

/**
 * Picks the video height ForceReelQualityHook collapses the quality list to. Data saver lowers the
 * forced height (or forces one when none is set) while the active network is metered.
 */
final class DataSaver {
    private DataSaver() {}

    static final String KEY = "data_saver_mobile", CAP_KEY = "data_saver_max_height";
    private static final long TTL_MS = 3000;
    private static long checkedAt;
    private static boolean metered;

    /** 0 = no forcing. {@code forced} is the user's fixed quality (0 = auto), {@code cap} the saver ceiling. */
    static int effectiveHeight(int forced, boolean saverOn, boolean onMetered, int cap) {
        if (!saverOn || !onMetered || cap <= 0) return forced;
        return forced > 0 ? Math.min(forced, cap) : cap;
    }

    static int height() {
        boolean on = FeatureCatalog.on(KEY);
        return effectiveHeight(FeatureFlags.forceReelQuality, on, on && isMetered(), FeatureCatalog.num(CAP_KEY));
    }

    /** Cached for a few seconds: the hook runs for every video list read. */
    private static synchronized boolean isMetered() {
        long now = SystemClock.elapsedRealtime();
        if (now - checkedAt < TTL_MS) return metered;
        checkedAt = now;
        try {
            Context c = AndroidAppHelper.currentApplication();
            ConnectivityManager cm = c == null ? null : (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            metered = cm != null && cm.isActiveNetworkMetered();
        } catch (Throwable t) {
            metered = false;
        }
        return metered;
    }
}
