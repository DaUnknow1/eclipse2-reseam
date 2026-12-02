package io.github.somilkhan.instaeclipse2.utils.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.github.somilkhan.instaeclipse2.utils.version.VersionComparator;

/** Pure parsing/selection of GitHub Releases API data. All input is untrusted. */
public final class ReleaseParser {
    private ReleaseParser() {}

    private static final Pattern SHA256 = Pattern.compile("\\b([0-9a-fA-F]{64})\\b");
    private static final int MAX_BODY_CHARS = 64 * 1024;

    /** Parses {@code GET /repos/{o}/{r}/releases}. Drafts and malformed entries are skipped; never throws. */
    public static List<ReleaseInfo> parse(String json) {
        List<ReleaseInfo> out = new ArrayList<>();
        if (json == null) return out;
        JsonArray arr;
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonArray()) return out;
            arr = root.getAsJsonArray();
        } catch (RuntimeException e) {
            return out;
        }
        for (JsonElement el : arr) {
            try {
                if (!el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                if (bool(o, "draft")) continue;
                String tag = str(o, "tag_name");
                if (tag == null || tag.isEmpty()) continue;
                String html = str(o, "html_url");
                if (!UrlPolicy.isRepoLink(html)) html = null;
                String apkName = null, apkUrl = null, shaUrl = null;
                long apkSize = 0;
                JsonArray assets = o.has("assets") && o.get("assets").isJsonArray() ? o.getAsJsonArray("assets") : new JsonArray();
                for (JsonElement a : assets) {
                    if (!a.isJsonObject()) continue;
                    JsonObject ao = a.getAsJsonObject();
                    String n = str(ao, "name"), u = str(ao, "browser_download_url");
                    if (n == null || !UrlPolicy.isRepoLink(u)) continue;
                    if (apkUrl == null && n.toLowerCase(Locale.ROOT).endsWith(".apk")) {
                        apkName = n; apkUrl = u;
                        apkSize = ao.has("size") && ao.get("size").isJsonPrimitive() ? ao.get("size").getAsLong() : 0;
                    }
                }
                if (apkName != null) {
                    for (JsonElement a : assets) {
                        if (!a.isJsonObject()) continue;
                        JsonObject ao = a.getAsJsonObject();
                        String n = str(ao, "name"), u = str(ao, "browser_download_url");
                        if ((apkName + ".sha256").equalsIgnoreCase(n) && UrlPolicy.isRepoLink(u)) shaUrl = u;
                    }
                }
                String body = str(o, "body");
                if (body != null && body.length() > MAX_BODY_CHARS) body = body.substring(0, MAX_BODY_CHARS);
                out.add(new ReleaseInfo(tag, str(o, "name"), bool(o, "prerelease"), body, html,
                        str(o, "published_at"), apkName, apkUrl, apkSize, shaUrl));
            } catch (RuntimeException ignored) {
                // one malformed release must not hide the others
            }
        }
        return out;
    }

    /** Newest release for the channel: stable only, or stable + prerelease when opted in. */
    public static ReleaseInfo latest(List<ReleaseInfo> releases, boolean includePrerelease) {
        ReleaseInfo best = null;
        for (ReleaseInfo r : releases) {
            if (r.prerelease && !includePrerelease) continue;
            if (best == null || VersionComparator.compare(r.version, best.version) > 0) best = r;
        }
        return best;
    }

    /** Releases for the channel, newest first. */
    public static List<ReleaseInfo> forChannel(List<ReleaseInfo> releases, boolean includePrerelease) {
        List<ReleaseInfo> out = new ArrayList<>();
        for (ReleaseInfo r : releases) if (includePrerelease || !r.prerelease) out.add(r);
        Collections.sort(out, (a, b) -> VersionComparator.compare(b.version, a.version));
        return out;
    }

    public static boolean isNewer(ReleaseInfo r, String installedVersion) {
        return r != null && VersionComparator.compare(r.version, installedVersion) > 0;
    }

    /**
     * Extracts the hex digest from a {@code sha256sum}-style file ("<hex>  <name>"). When the file
     * names files, the line for {@code apkName} must be present. Returns lower-case hex or null.
     */
    public static String parseSha256(String content, String apkName) {
        if (content == null) return null;
        String fallback = null;
        for (String line : content.split("\\r?\\n")) {
            Matcher m = SHA256.matcher(line);
            if (!m.find()) continue;
            String rest = line.substring(m.end()).trim();
            if (rest.startsWith("*")) rest = rest.substring(1);
            if (rest.isEmpty()) { if (fallback == null) fallback = m.group(1); continue; }
            if (apkName != null && rest.equals(apkName)) return m.group(1).toLowerCase(Locale.ROOT);
        }
        return fallback == null ? null : fallback.toLowerCase(Locale.ROOT);
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    private static boolean bool(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean();
    }
}
