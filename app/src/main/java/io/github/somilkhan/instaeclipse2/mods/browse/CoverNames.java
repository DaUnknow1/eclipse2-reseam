package io.github.somilkhan.instaeclipse2.mods.browse;

/** File names for saved covers and frames. Pure, unit-tested. */
public final class CoverNames {
    private CoverNames() {}

    public static String fileName(String title, long now) {
        String base = title == null ? "" : title.trim().replaceAll("[^\\p{L}\\p{N}._-]+", "_");
        base = base.replaceAll("_+", "_").replaceAll("^_|_$", "");
        if (base.length() > 40) base = base.substring(0, 40);
        if (base.isEmpty()) base = "highlight";
        return "eclipse_" + base + "_" + now + ".png";
    }
}
