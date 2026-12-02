# Parity rows resolved by the Foldable batch: MyInsta id -> (status, eclipse_impl, decision, reason)
_L = "mods/foldable/FoldableLayout.java"
MAP = {
 "foldable_cover_compact_bar": ("existing", "foldable_cover_compact_bar (" + _L + " bar rule)", "port", "FoldableLayout shrinks the tab bar to 75% and hides tab labels when FoldState.cover()"),
 "foldable_cover_reels_fit": ("existing", "foldable_cover_reels_fit (" + _L + " media rule)", "port", "FoldableLayout fits the Reels pager into a 9:16 column on the cover screen (FoldMath.portraitColumnMargin)"),
 "foldable_direct_list_width": ("existing", "foldable_direct_list_width + foldable_direct_list_width_dp (" + _L + " columns rule)", "port", "FoldableLayout caps the Messages inbox list width with side padding on wide windows"),
 "foldable_direct_split": ("existing", "foldable_direct_split (" + _L + " containers rule)", "port", "FoldableLayout keeps the inbox visible on the left and shifts the open chat right (FoldMath.splitListWidth)"),
 "foldable_feed_width": ("existing", "foldable_feed_width + foldable_feed_width_dp (" + _L + " columns rule)", "port", "FoldableLayout centres the home feed in a column of the chosen width on wide windows"),
 "foldable_fit_tall_media": ("existing", "foldable_fit_tall_media (" + _L + " columns rule)", "port", "FoldableLayout narrows the feed column so 4:5 posts fit the screen height (FoldMath.fitTallWidth)"),
 "foldable_flex_avoid_fold": ("existing", "foldable_flex_avoid_fold (" + _L + " insets rule, mods/foldable/WindowWatcher.java)", "port", "WindowWatcher reads the hinge from Jetpack WindowManager extensions; FoldableLayout pads content off the fold (FoldMath.avoidFoldInsets)"),
 "foldable_flex_video": ("existing", "foldable_flex_video (" + _L + " media rule)", "port", "FoldableLayout keeps Reels/story media in the top half in tabletop posture (FoldMath.flexVideoBottom)"),
 "foldable_flip_avoid_cameras": ("existing", "foldable_flip_avoid_cameras (" + _L + " insets rule)", "port", "FoldableLayout pads cover-screen content around DisplayCutout camera rects (FoldMath.cutoutInsets)"),
 "foldable_flip_start_tab": ("existing", "foldable_flip_start_tab (mods/foldable/CoverTab.java)", "port", "CoverTab opens the chosen tab when the main screen appears on the cover screen"),
 "foldable_gestures": ("existing", "foldable_gestures (mods/foldable/SideTaps.java)", "port", "SideTaps turns taps in the side margins into page scroll / next-previous story or reel"),
 "foldable_glass": ("existing", "foldable_glass (" + _L + " bar rule)", "port", "FoldableLayout makes the tab bar / rail translucent on inner and cover screens"),
 "foldable_inner_layout": ("existing", "foldable_inner_layout (" + _L + " columns rule)", "port", "FoldableLayout places feed/inbox columns centre, left or right (FoldMath.columnPadding)"),
 "foldable_inner_rotation": ("existing", "foldable_inner_rotation (mods/foldable/Rotation.java)", "port", "Rotation replaces Instagram's portrait locks with FULL_USER on the unfolded screen and restores them when folded"),
 "foldable_keep_place": ("existing", "foldable_keep_place (mods/foldable/KeepPlace.java)", "port", "KeepPlace saves list scroll state and pager pages before a fold change and restores them after"),
 "foldable_media_backdrop": ("existing", "foldable_media_backdrop (mods/foldable/Backdrop.java)", "port", "Backdrop fills the side bars next to centred Reels/stories with a blurred PixelCopy of the media"),
 "foldable_navigation": ("existing", "foldable_navigation (" + _L + " bar rule)", "port", "FoldableLayout turns the bottom tab bar into a left navigation rail on wide windows"),
 "foldable_side_comments": ("existing", "foldable_side_comments (" + _L + " comments rule)", "port", "FoldableLayout docks the comments sheet as a right side pane on wide windows (FoldMath.sidePaneWidth)"),
 "foldable_story_neighbours": ("existing", "foldable_story_neighbours (mods/foldable/Neighbours.java)", "port", "Neighbours shows the previous/next stories scaled and dimmed beside the centred story column"),
}
