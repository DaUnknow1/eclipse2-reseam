package io.github.somilkhan.instaeclipse2.utils.update;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;

public class ReleaseParserTest {
    static final String R = "https://github.com/somilkhan/Eclipse-2/releases";
    static String rel(String tag, boolean pre, boolean draft, String assets) {
        return "{\"tag_name\":\"" + tag + "\",\"name\":\"Eclipse 2 " + tag + "\",\"prerelease\":" + pre + ",\"draft\":" + draft
                + ",\"html_url\":\"" + R + "/tag/" + tag + "\",\"body\":\"## Fixes\\n- one\",\"assets\":[" + assets + "]}";
    }
    static String asset(String name, String url, long size) {
        return "{\"name\":\"" + name + "\",\"size\":" + size + ",\"browser_download_url\":\"" + url + "\"}";
    }
    static String apk(String tag) {
        String n = "Eclipse2-" + tag + ".apk";
        return asset(n, R + "/download/" + tag + "/" + n, 17306500) + "," + asset(n + ".sha256", R + "/download/" + tag + "/" + n + ".sha256", 86);
    }

    @Test public void parsesRealShapeAndPicksAssets() {
        List<ReleaseInfo> l = ReleaseParser.parse("[" + rel("v0.9.1", false, false, apk("v0.9.1")) + "]");
        assertEquals(1, l.size());
        ReleaseInfo r = l.get(0);
        assertEquals("0.9.1", r.version);
        assertEquals("Eclipse2-v0.9.1.apk", r.apkName);
        assertTrue(r.installable());
        assertEquals(17306500, r.apkSize);
        assertTrue(r.sha256Url.endsWith(".apk.sha256"));
    }

    @Test public void skipsDraftsAndMalformed() {
        String json = "[" + rel("v1.0.0", false, true, apk("v1.0.0")) + ",{\"oops\":1},42," + rel("v0.9.1", false, false, apk("v0.9.1")) + "]";
        List<ReleaseInfo> l = ReleaseParser.parse(json);
        assertEquals(1, l.size());
        assertEquals("0.9.1", l.get(0).version);
    }

    @Test public void malformedJsonNeverThrows() {
        assertTrue(ReleaseParser.parse("{not json").isEmpty());
        assertTrue(ReleaseParser.parse("{\"message\":\"API rate limit exceeded\"}").isEmpty());
        assertTrue(ReleaseParser.parse(null).isEmpty());
    }

    @Test public void foreignAssetHostsAreIgnored() {
        String bad = asset("Eclipse2.apk", "https://evil.example/Eclipse2.apk", 1) + "," + asset("Eclipse2.apk.sha256", "http://github.com/x.sha256", 1);
        ReleaseInfo r = ReleaseParser.parse("[" + rel("v2.0.0", false, false, bad) + "]").get(0);
        assertNull(r.apkUrl);
        assertFalse(r.installable());
    }

    @Test public void noChecksumMeansNotInstallable() {
        String only = asset("E.apk", R + "/download/v2/E.apk", 5);
        assertFalse(ReleaseParser.parse("[" + rel("v2.0.0", false, false, only) + "]").get(0).installable());
    }

    @Test public void channelSelection() {
        String json = "[" + rel("v1.0.0-beta1", true, false, apk("v1.0.0-beta1")) + "," + rel("v0.9.1", false, false, apk("v0.9.1")) + "]";
        List<ReleaseInfo> l = ReleaseParser.parse(json);
        assertEquals("0.9.1", ReleaseParser.latest(l, false).version);
        assertTrue(ReleaseParser.latest(l, true).prerelease);
        assertEquals(1, ReleaseParser.forChannel(l, false).size());
        assertTrue(ReleaseParser.isNewer(ReleaseParser.latest(l, false), "0.9.0"));
        assertFalse(ReleaseParser.isNewer(ReleaseParser.latest(l, false), "0.9.1"));
        assertNull(ReleaseParser.latest(ReleaseParser.parse("[]"), true));
    }

    @Test public void sha256Formats() {
        String h = "44341d8603cf4df745aa3d05d5b36e7719b4fecd07b9e291f82698e05781cf99";
        assertEquals(h, ReleaseParser.parseSha256(h + "  Eclipse2-v0.9.1.apk\n", "Eclipse2-v0.9.1.apk"));
        assertEquals(h, ReleaseParser.parseSha256(h.toUpperCase() + " *Eclipse2-v0.9.1.apk", "Eclipse2-v0.9.1.apk"));
        assertEquals(h, ReleaseParser.parseSha256(h, "x.apk"));
        assertNull(ReleaseParser.parseSha256(h + "  other.apk", "Eclipse2-v0.9.1.apk"));
        assertNull(ReleaseParser.parseSha256("not a hash", "a.apk"));
        assertNull(ReleaseParser.parseSha256(null, "a.apk"));
    }

    @Test public void assetsFromAnotherRepoAreNotInstallable() {
        String other = "https://github.com/someone-else/Eclipse-2/releases";
        String n = "Eclipse2-v0.9.1.apk";
        String assets = asset(n, other + "/download/v0.9.1/" + n, 1000) + "," + asset(n + ".sha256", other + "/download/v0.9.1/" + n + ".sha256", 86);
        List<ReleaseInfo> l = ReleaseParser.parse("[" + rel("v0.9.1", false, false, assets) + "]");
        assertEquals(1, l.size());
        assertFalse(l.get(0).installable());
    }
}
