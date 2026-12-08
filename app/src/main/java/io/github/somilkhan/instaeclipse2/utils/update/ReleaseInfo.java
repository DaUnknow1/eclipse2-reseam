package io.github.somilkhan.instaeclipse2.utils.update;

/** One GitHub release, reduced to what the update manager needs. Immutable. */
public final class ReleaseInfo {
    public final String tag;          // e.g. v0.9.2
    public final String version;      // tag without a leading "v"
    public final String name;
    public final boolean prerelease;
    public final String body;         // changelog Markdown (untrusted)
    public final String htmlUrl;      // release page (https, github.com)
    public final String publishedAt;
    public final String apkName;      // null when the release has no APK asset
    public final String apkUrl;
    public final long apkSize;
    public final String sha256Url;    // "<apk>.sha256" asset, null when missing

    public ReleaseInfo(String tag, String name, boolean prerelease, String body, String htmlUrl, String publishedAt,
                       String apkName, String apkUrl, long apkSize, String sha256Url) {
        this.tag = tag;
        this.version = tag != null && (tag.startsWith("v") || tag.startsWith("V")) ? tag.substring(1) : tag;
        this.name = name;
        this.prerelease = prerelease;
        this.body = body == null ? "" : body;
        this.htmlUrl = htmlUrl;
        this.publishedAt = publishedAt;
        this.apkName = apkName;
        this.apkUrl = apkUrl;
        this.apkSize = apkSize;
        this.sha256Url = sha256Url;
    }

    /** True when an in-app download can be offered (APK + checksum both published). */
    public boolean installable() { return apkUrl != null && sha256Url != null; }
}
