package io.github.somilkhan.instaeclipse2.mods.browse;

import java.util.Locale;

/** Recognises the DM composer's gallery button by id entry name or content description. Pure. */
public final class GalleryRules {
    private GalleryRules() {}

    public static boolean isGalleryButton(String entryName, String description) {
        String n = entryName == null ? "" : entryName.toLowerCase(Locale.ROOT);
        if (n.contains("gallery") || n.contains("media_picker") || n.contains("photo_button") || n.contains("composer_photo"))
            return true;
        String d = description == null ? "" : description.toLowerCase(Locale.ROOT);
        return d.equals("gallery") || d.contains("photo library") || d.contains("open gallery")
                || d.equals("photos") || d.contains("choose a photo") || d.contains("gallery");
    }
}
