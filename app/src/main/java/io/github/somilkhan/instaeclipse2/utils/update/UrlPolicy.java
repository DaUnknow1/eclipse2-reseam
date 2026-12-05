package io.github.somilkhan.instaeclipse2.utils.update;

import java.net.URI;
import java.util.Locale;

import io.github.somilkhan.instaeclipse2.utils.core.RepoLinks;

/**
 * A11 origin policy: HTTPS only, GitHub hosts only. Release asset downloads redirect from
 * github.com to GitHub's asset CDN, so those two CDN hosts are allowed; anything else is refused.
 */
public final class UrlPolicy {
    private UrlPolicy() {}

    static final String[] HOSTS = {
            "api.github.com", "github.com",
            "objects.githubusercontent.com", "release-assets.githubusercontent.com",
            "raw.githubusercontent.com",
    };

    public static boolean isAllowed(String url) {
        if (url == null) return false;
        try {
            URI u = new URI(url);
            if (!"https".equalsIgnoreCase(u.getScheme())) return false;
            if (u.getUserInfo() != null) return false;
            if (u.getPort() != -1 && u.getPort() != 443) return false;
            String h = u.getHost();
            if (h == null) return false;
            h = h.toLowerCase(Locale.ROOT);
            for (String ok : HOSTS) if (ok.equals(h)) return true;
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /** Release page / asset links must also belong to this repository on github.com. */
    public static boolean isRepoLink(String url) {
        if (!isAllowed(url)) return false;
        try {
            URI u = new URI(url);
            if (!"github.com".equalsIgnoreCase(u.getHost())) return true; // CDN hosts carry no repo path
            String p = u.getPath() == null ? "" : u.getPath();
            return p.toLowerCase(Locale.ROOT).startsWith(("/" + RepoLinks.REPO + "/").toLowerCase(Locale.ROOT));
        } catch (Exception e) {
            return false;
        }
    }

    /** Changelog links: https only (any host; opened in the external browser, never in-app). */
    public static boolean isSafeExternalLink(String url) {
        if (url == null) return false;
        try {
            URI u = new URI(url);
            return "https".equalsIgnoreCase(u.getScheme()) && u.getHost() != null && u.getUserInfo() == null;
        } catch (Exception e) {
            return false;
        }
    }
}
