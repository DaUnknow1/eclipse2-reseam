package io.github.somilkhan.instaeclipse2.mods.browse;

import java.math.BigInteger;

/** Media id ("pk" or "pk_ownerId") to the shortcode used in instagram.com/reel/<code>/ links. Pure. */
public final class Shortcode {
    private Shortcode() {}

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    public static String fromMediaId(String id) {
        if (id == null) return null;
        String pk = id.trim();
        int u = pk.indexOf('_');
        if (u >= 0) pk = pk.substring(0, u);
        if (pk.isEmpty() || !pk.chars().allMatch(Character::isDigit)) return null;
        BigInteger n = new BigInteger(pk);
        if (n.signum() == 0) return "A";
        StringBuilder sb = new StringBuilder();
        BigInteger b64 = BigInteger.valueOf(64);
        while (n.signum() > 0) {
            BigInteger[] qr = n.divideAndRemainder(b64);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            n = qr[0];
        }
        return sb.reverse().toString();
    }

    public static String reelUrl(String mediaId) {
        String c = fromMediaId(mediaId);
        return c == null ? null : "https://www.instagram.com/reel/" + c + "/";
    }
}
