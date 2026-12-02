package io.github.somilkhan.instaeclipse2.mods.mediacenter;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure helpers for Media Center metadata: parsing Eclipse download filenames
 * ({@code <user>_<type>_<mediaId>[_yyyyMMdd_HHmmss][_NNofM].ext}), Instagram media-id dates,
 * shortcodes and original-post links. Framework-free so it is unit-tested.
 */
public final class MediaNames {
    private MediaNames() {}

    /** Instagram ids are snowflakes: (ms since this epoch) << 23 | shard | sequence. */
    static final long IG_EPOCH_MS = 1314220021721L;

    public static final String KIND_PHOTO = "photo", KIND_VIDEO = "video", KIND_AUDIO = "audio", KIND_OTHER = "other";

    /** Source types written by the download paths, longest first so "post_audio" wins over "post". */
    static final String[] TYPES = {"post_audio", "post_music", "reel_audio", "story_audio", "highlight", "instant",
            "profile", "story", "voice", "photo", "video", "reel", "post", "dm"};
    private static final Set<String> TYPE_SET = new HashSet<>(Arrays.asList(TYPES));
    private static final Pattern SLIDE = Pattern.compile("_(\\d{1,3})of(\\d{1,3})(?=\\.|$)");

    /** Parsed filename fields; any of them may be null/0 when the name is not an Eclipse name. */
    public static final class Parsed {
        public final String owner, type, mediaId;
        public final int slide, slides;

        Parsed(String owner, String type, String mediaId, int slide, int slides) {
            this.owner = owner; this.type = type; this.mediaId = mediaId; this.slide = slide; this.slides = slides;
        }
    }

    public static Parsed parse(String filename) {
        if (filename == null) return new Parsed(null, null, null, 0, 0);
        String name = filename;
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        int slide = 0, slides = 0;
        Matcher s = SLIDE.matcher(stem);
        if (s.find()) {
            try { slide = Integer.parseInt(s.group(1)); slides = Integer.parseInt(s.group(2)); }
            catch (NumberFormatException ignored) { slide = 0; slides = 0; }
        }
        String owner = null, type = null, id = null;
        for (String t : TYPES) {
            Matcher m = Pattern.compile("^(.+)_" + t + "_(\\d{5,}(?:_\\d{3,})?)(?=[_.]|$)").matcher(stem);
            if (m.find()) {
                owner = m.group(1);
                type = t;
                id = m.group(2);
                // "<pk>_<userId>" story ids keep the pk only; a trailing _yyyyMMdd date is not an id part.
                int u = id.indexOf('_');
                if (u > 0 && id.length() - u - 1 == 8 && id.substring(u + 1).startsWith("20")) id = id.substring(0, u);
                break;
            }
        }
        if ("unknown".equals(owner)) owner = null;
        return new Parsed(owner, type, id, slide, slides);
    }

    /** Creation time (ms) encoded in an Instagram media pk ("123" or "123_456"), or 0. */
    public static long idToMillis(String mediaId) {
        long pk = pk(mediaId);
        if (pk <= 0) return 0;
        long ms = (pk >>> 23) + IG_EPOCH_MS;
        // Plausible range only: 2011 .. 2100. Anything else is not a snowflake id.
        return ms > IG_EPOCH_MS && ms < 4102444800000L ? ms : 0;
    }

    public static long pk(String mediaId) {
        if (mediaId == null || mediaId.isEmpty()) return 0;
        String head = mediaId;
        int u = head.indexOf('_');
        if (u > 0) head = head.substring(0, u);
        try { return Long.parseLong(head); } catch (NumberFormatException e) { return 0; }
    }

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    /** Instagram shortcode of a media pk (base64-url digits of the pk), or null. */
    public static String shortcode(String mediaId) {
        long pk = pk(mediaId);
        if (pk <= 0) return null;
        StringBuilder sb = new StringBuilder();
        while (pk > 0) {
            sb.append(ALPHABET.charAt((int) (pk & 63)));
            pk >>>= 6;
        }
        return sb.reverse().toString();
    }

    /** Web link that Instagram itself opens for the original item, or null when unknown. */
    public static String originalUrl(String type, String owner, String mediaId, String code) {
        String t = type == null ? "" : type;
        String c = code != null && !code.isEmpty() ? code : shortcode(mediaId);
        if (t.startsWith("story") && owner != null && pk(mediaId) > 0)
            return "https://www.instagram.com/stories/" + owner + "/" + pk(mediaId) + "/";
        if (t.startsWith("reel") && c != null) return "https://www.instagram.com/reel/" + c + "/";
        if ((t.startsWith("post") || t.equals("photo") || t.equals("video") || t.equals("instant")) && c != null)
            return "https://www.instagram.com/p/" + c + "/";
        if (owner != null && !owner.isEmpty()) return "https://www.instagram.com/" + owner + "/";
        return c != null ? "https://www.instagram.com/p/" + c + "/" : null;
    }

    /** Photo/video/audio from the MIME type, falling back to the extension. */
    public static String kind(String mime, String filename) {
        String m = mime == null ? "" : mime.toLowerCase(Locale.US);
        if (m.startsWith("image/")) return KIND_PHOTO;
        if (m.startsWith("video/")) return KIND_VIDEO;
        if (m.startsWith("audio/")) return KIND_AUDIO;
        String ext = extension(filename);
        switch (ext) {
            case "jpg": case "jpeg": case "png": case "webp": case "heic": case "gif": return KIND_PHOTO;
            case "mp4": case "mov": case "webm": case "mkv": return KIND_VIDEO;
            case "m4a": case "aac": case "mp3": case "ogg": case "opus": case "wav": return KIND_AUDIO;
            default: return KIND_OTHER;
        }
    }

    public static String mimeFor(String filename) {
        switch (extension(filename)) {
            case "jpg": case "jpeg": return "image/jpeg";
            case "png": return "image/png";
            case "webp": return "image/webp";
            case "gif": return "image/gif";
            case "heic": return "image/heic";
            case "mp4": return "video/mp4";
            case "mov": return "video/quicktime";
            case "webm": return "video/webm";
            case "m4a": return "audio/mp4";
            case "aac": return "audio/aac";
            case "mp3": return "audio/mpeg";
            case "ogg": case "opus": return "audio/ogg";
            default: return "application/octet-stream";
        }
    }

    static String extension(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        return dot < 0 || dot == filename.length() - 1 ? "" : filename.substring(dot + 1).toLowerCase(Locale.US);
    }

    /** True for files the Media Center should list (not our own temp files). */
    public static boolean listable(String filename) {
        if (filename == null || filename.isEmpty() || filename.startsWith(".")) return false;
        return !KIND_OTHER.equals(kind(null, filename));
    }
}
