package io.github.somilkhan.instaeclipse2.utils.feature;

import static io.github.somilkhan.instaeclipse2.utils.feature.FeatureCatalog.*;

import io.github.somilkhan.instaeclipse2.R;

/**
 * Catalog entries of the Foldable parity batch (mods/foldable). Every rule is local layout work
 * and sends nothing to Instagram, so none is account-risky. All rules are no-ops on a normal phone:
 * they only act on a wide window (600dp+), a flip phone's cover screen, or a half-open fold.
 */
final class FoldableEntries {
    private FoldableEntries() {}

    static Entry[] build() {
        return flatten(
                // ---- open (wide) screen layout ----
                hook("FoldableLayout",
                bool("foldable_navigation", S_FOLDABLE, R.string.foldable_navigation, R.string.foldable_navigation_s, R.drawable.ic_ui_app_window),
                bool("foldable_glass", S_FOLDABLE, R.string.foldable_glass, R.string.foldable_glass_s, R.drawable.ic_ui_sparkle),
                bool("foldable_feed_width", S_FOLDABLE, R.string.foldable_feed_width, R.string.foldable_feed_width_s, R.drawable.ic_ui_home),
                number("foldable_feed_width_dp", "foldable_feed_width", S_FOLDABLE, R.string.foldable_feed_width_dp, R.string.foldable_feed_width_dp_s, R.drawable.ic_ui_tune, 600, 360, 1200, 20),
                bool("foldable_fit_tall_media", S_FOLDABLE, R.string.foldable_fit_tall_media, R.string.foldable_fit_tall_media_s, R.drawable.ic_ui_gallery),
                bool("foldable_direct_list_width", S_FOLDABLE, R.string.foldable_direct_list_width, R.string.foldable_direct_list_width_s, R.drawable.ic_ui_chat),
                number("foldable_direct_list_width_dp", "foldable_direct_list_width", S_FOLDABLE, R.string.foldable_direct_list_width_dp, R.string.foldable_direct_list_width_dp_s, R.drawable.ic_ui_tune, 400, 280, 720, 20),
                bool("foldable_direct_split", S_FOLDABLE, R.string.foldable_direct_split, R.string.foldable_direct_split_s, R.drawable.ic_ui_chat),
                bool("foldable_side_comments", S_FOLDABLE, R.string.foldable_side_comments, R.string.foldable_side_comments_s, R.drawable.ic_ui_chat),
                bool("foldable_media_backdrop", S_FOLDABLE, R.string.foldable_media_backdrop, R.string.foldable_media_backdrop_s, R.drawable.ic_ui_movie),
                bool("foldable_story_neighbours", S_FOLDABLE, R.string.foldable_story_neighbours, R.string.foldable_story_neighbours_s, R.drawable.ic_ui_story_ring),
                bool("foldable_gestures", S_FOLDABLE, R.string.foldable_gestures, R.string.foldable_gestures_s, R.drawable.ic_ui_jump_first)),
                new Entry[]{choice("foldable_inner_layout", S_FOLDABLE, R.string.foldable_inner_layout, R.string.foldable_inner_layout_s, R.drawable.ic_ui_app_window, 0,
                        R.string.foldable_layout_center, R.string.foldable_layout_left, R.string.foldable_layout_right)},
                hook("FoldableRotation",
                bool("foldable_inner_rotation", S_FOLDABLE, R.string.foldable_inner_rotation, R.string.foldable_inner_rotation_s, R.drawable.ic_ui_refresh)),
                hook("FoldableKeepPlace",
                bool("foldable_keep_place", S_FOLDABLE, R.string.foldable_keep_place, R.string.foldable_keep_place_s, R.drawable.ic_ui_pin)),
                // ---- half-open (tabletop / flex) posture ----
                hook("FoldablePosture",
                bool("foldable_flex_avoid_fold", S_FOLDABLE, R.string.foldable_flex_avoid_fold, R.string.foldable_flex_avoid_fold_s, R.drawable.ic_ui_app_window),
                bool("foldable_flex_video", S_FOLDABLE, R.string.foldable_flex_video, R.string.foldable_flex_video_s, R.drawable.ic_ui_movie)),
                // ---- flip phone cover screen ----
                hook("FoldableCover",
                bool("foldable_cover_compact_bar", S_FOLDABLE, R.string.foldable_cover_compact_bar, R.string.foldable_cover_compact_bar_s, R.drawable.ic_ui_home),
                bool("foldable_cover_reels_fit", S_FOLDABLE, R.string.foldable_cover_reels_fit, R.string.foldable_cover_reels_fit_s, R.drawable.ic_ui_movie),
                bool("foldable_flip_avoid_cameras", S_FOLDABLE, R.string.foldable_flip_avoid_cameras, R.string.foldable_flip_avoid_cameras_s, R.drawable.ic_ui_camera)),
                new Entry[]{choice("foldable_flip_start_tab", S_FOLDABLE, R.string.foldable_flip_start_tab, R.string.foldable_flip_start_tab_s, R.drawable.ic_ui_home, 0,
                        R.string.foldable_tab_off, R.string.foldable_tab_feed, R.string.foldable_tab_reels, R.string.foldable_tab_direct,
                        R.string.foldable_tab_search, R.string.foldable_tab_profile)});
    }
}
