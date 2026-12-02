package io.github.somilkhan.instaeclipse2.mods.analyzer;

import java.net.URI;

import io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog;
import io.github.somilkhan.instaeclipse2.utils.feature.FeatureStatusTracker;

/**
 * analyzer_own_actions: notes your own follow, unfollow and remove-follower taps from the requests
 * Instagram itself sends (IGNetworkInterceptor hands every request URI here; nothing is added,
 * changed or dropped). Only the action and the account id are written to the local Analyzer store,
 * so a later Following snapshot does not report your own unfollow as a change a second time.
 */
public final class AnalyzerOwnActions {
    private AnalyzerOwnActions() {}

    /** Called for every Instagram API request; cheap when the feature is off. */
    public static void onRequest(URI uri) {
        if (uri == null || !FeatureCatalog.on("analyzer_own_actions")) return;
        String[] a = parse(uri.getPath());
        if (a == null) return;
        FeatureStatusTracker.setHooked("AnalyzerOwnActions");
        AnalyzerRecorder.ownAction(a[0], a[1]);
    }

    /** {type, user id} for /api/vN/friendships/{create|destroy|remove_follower}/<id>/, else null. */
    static String[] parse(String path) {
        if (path == null || !path.startsWith("/api/v")) return null;
        String[] p = path.split("/");
        // "", "api", "v1", "friendships", action, id   (any API version)
        if (p.length < 6 || !p[2].matches("v\\d+") || !"friendships".equals(p[3]) || !p[5].matches("\\d+")) return null;
        switch (p[4]) {
            case "create": return new String[]{AnalyzerDiff.OWN_FOLLOW, p[5]};
            case "destroy": return new String[]{AnalyzerDiff.OWN_UNFOLLOW, p[5]};
            case "remove_follower": return new String[]{AnalyzerDiff.OWN_REMOVE, p[5]};
            default: return null;
        }
    }
}
