package io.github.somilkhan.instaeclipse2.ui.glass;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Native line illustrations for Glass catalog tiles (prototype .sticker scenes).
 * The drawables color themselves through ?attr/color* slots, which the base
 * theme maps to the ie* palette attrs, so every scene follows the selected
 * palette and light/dark mode with no per-scene override. On API 31+ the same
 * slots take the system dynamic-color scheme; below that, XML vectors (like
 * every other ?attr vector icon in the app) stay on the static palette.
 *
 * <p>Monochrome Glass: the scenes use {@code colorOnSurface} for the accent
 * dots/badges the prototype paints in {@code --accent} (coral) and
 * {@code colorSurface} for the dot on top of an accent pill, so every tile
 * illustration is black/white/grey in both themes. Material stickers are
 * separate drawables ({@link IconMap#stickerFor}) and are untouched.
 */
public final class GlassScenes {
    private GlassScenes() {}

    public static int forCategory(String key) {
        if (key == null) return 0;
        switch (key) {
            case "theme": return R.drawable.glass_scene_theme;
            case "feed": return R.drawable.glass_scene_feed;
            case "navigation": return R.drawable.glass_scene_navigation;
            case "reels": return R.drawable.glass_scene_reels;
            case "stories": return R.drawable.glass_scene_stories;
            case "ghost": return R.drawable.glass_scene_ghost;
            case "messages": return R.drawable.glass_scene_messages;
            case "hidechats": return R.drawable.glass_scene_hidechats;
            case "lock": return R.drawable.glass_scene_lock;
            case "ads": return R.drawable.glass_scene_ads;
            case "location": return R.drawable.glass_scene_location;
            case "distract": return R.drawable.glass_scene_distract;
            case "downloader": return R.drawable.glass_scene_downloader;
            case "postmenu": return R.drawable.glass_scene_postmenu;
            case "quality": return R.drawable.glass_scene_quality;
            case "interactions": return R.drawable.glass_scene_interactions;
            case "profiles": return R.drawable.glass_scene_profiles;
            case "app": return R.drawable.glass_scene_app;
            case "appstyle": return R.drawable.glass_scene_appstyle;
            case "dev": return R.drawable.glass_scene_dev;
            default: return 0;
        }
    }
}
