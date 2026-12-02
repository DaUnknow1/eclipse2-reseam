# Foldable batch notes

All 19 MyInsta foldable rows are ported (behaviour only, no MyInsta code or assets) under
Personal > Foldable (`FeatureCatalog.S_FOLDABLE`, entries in `utils/feature/FoldableEntries.java`).
None are account-risky: every rule edits local view layout only and sends nothing to Instagram.

Every rule is a no-op on a normal phone: `FoldState.special()` is true only for a large window
(`FoldMath.isWideWindow`: 600dp+ wide and 480dp+ in the short direction, so a landscape phone is
excluded), a flip cover screen (`FoldMath.isCoverScreen`: under 600dp, at least 160dp, aspect
at most 1.35, not multi-window), or a reported half-open / separating hinge. When the window stops
being special, `ViewEdits` puts back every value Instagram had.

## Implementation map

| Row | Catalog key | Implementation |
|---|---|---|
| foldable_navigation | foldable_navigation | FoldableLayout "bar" rule: tab_bar becomes a vertical rail (72dp, 88dp at 840dp+) at the left; layout_container_main and the tab ViewPager2 get a left margin |
| foldable_glass | foldable_glass | FoldableLayout "bar": translucent (alpha 184) mutated copy of the bar background, or a night-aware translucent colour |
| foldable_feed_width | foldable_feed_width, foldable_feed_width_dp | FoldableLayout "columns": side padding on the feed page root (found from main_feed_action_bar) |
| foldable_fit_tall_media | foldable_fit_tall_media | FoldableLayout "columns": column width so a 4:5 post plus ~170dp of chrome fits the height (`FoldMath.fitTallWidth`) |
| foldable_inner_layout | foldable_inner_layout | column position centre / left / right (`FoldMath.columnPadding`) |
| foldable_direct_list_width | foldable_direct_list_width, foldable_direct_list_width_dp | FoldableLayout "columns": inbox list width cap |
| foldable_direct_split | foldable_direct_split | FoldableLayout "containers": with a thread open, the inbox (tab page or the inbox fragment kept under the thread) stays visible on the left, the thread is shifted right |
| foldable_side_comments | foldable_side_comments | FoldableLayout "comments": comment sheet container gets a left margin so it docks as a right pane (40%, 320-480dp); skipped when Instagram's own clips_viewer_comments_two_pane_layout is showing |
| foldable_media_backdrop | foldable_media_backdrop | Backdrop: PixelCopy of the media rect every second, 27x48 bitmap, `BoxBlur` r3 x2, dimmed 60%, drawn centre-cropped behind the 9:16 column |
| foldable_story_neighbours | foldable_story_neighbours | Neighbours: clipping off on the story ReboundViewPager, previous/next pages scaled 0.85 and alpha 0.55 next to the column (only while settled) |
| foldable_gestures | foldable_gestures | SideTaps: taps in side margins scroll lists by 80% of a page, go to next/previous story (forwarded tap at 10% / 90%), or next/previous reel (ViewPager2 setCurrentItem) |
| foldable_inner_rotation | foldable_inner_rotation | Rotation: setRequestedOrientation hook + per-state check replaces portrait locks (1, 5, 7, 12, 14) with FULL_USER on the inner screen, restores when folded (locked -> portrait) |
| foldable_keep_place | foldable_keep_place | KeepPlace: before a fold change reaches Activity.onConfigurationChanged, RecyclerView saved state and ViewPager2 pages are saved and restored right after |
| foldable_flex_avoid_fold | foldable_flex_avoid_fold | WindowWatcher (androidx.window.extensions WindowLayoutComponent listener) + FoldableLayout "insets": android.R.id.content padded off the fold half-open or on a separating hinge |
| foldable_flex_video | foldable_flex_video | FoldableLayout "media": tabletop posture keeps Reels / story media above the fold (`FoldMath.flexVideoBottom`) |
| foldable_cover_compact_bar | foldable_cover_compact_bar | FoldableLayout "bar": cover screen tab bar 75% high (min 40dp), labels hidden, main container bottom margin follows |
| foldable_cover_reels_fit | foldable_cover_reels_fit | FoldableLayout "media": Reels pager fitted to a 9:16 column on the cover screen |
| foldable_flip_avoid_cameras | foldable_flip_avoid_cameras | FoldableLayout "insets": DisplayCutout bounding rects on the cover screen turned into side/bottom padding (`FoldMath.cutoutInsets`; top already handled by IG's status-bar inset) |
| foldable_flip_start_tab | foldable_flip_start_tab | CoverTab: on entering the cover screen, clicks the chosen tab button; fallback `StartupTabHook.switchTab` via reflection |

Hook status ids: FoldableLayout, FoldablePosture, FoldableCover (Instrumentation.callActivityOnResume /
callActivityOnDestroy), FoldableKeepPlace (Activity.onConfigurationChanged), FoldableRotation
(Activity.setRequestedOrientation). Only framework methods are hooked; Instagram views are found by
resource name (`Ids`), so no obfuscated names and no DexKit queries are needed.

Reused infra: FeatureCatalog / FeatureStatusTracker / ModuleLog / JitGuard, StartupTabHook.switchTab
(fallback for the cover tab). Duplicates: none; foldable_flip_start_tab is separate from the global
startup tab (it fires on each switch to the cover screen, the startup tab only on cold start).

Shared-file edits: none (FoldableHooks was already registered as infrastructure, mods/BatchHooks already
calls it, FoldableMenu already opens S_FOLDABLE).

## Changelog lines

- Foldable: navigation rail, translucent bar, feed and Messages column widths (with left / centre / right placement) and fit-tall-posts on unfolded screens.
- Foldable: Messages split view, comments as a side pane, blurred backdrop and neighbouring stories beside centred Reels / stories, tap-the-margin navigation.
- Foldable: free rotation on the inner screen, keep your place when folding / unfolding, flex mode (keep content and video off the fold).
- Flip phones: compact tab bar, Reels fitted to the cover screen, keep clear of cover cameras, open a chosen tab on the cover screen.

## README lines

- **Foldable & flip** (Personal > Foldable): large-screen layouts for unfolded screens (rail, columns, split Messages, side comments, blurred backdrop, story neighbours, margin taps, free rotation, keep place), flex mode, and cover-screen tweaks for flip phones. Does nothing on normal phones.

## Device test script

Emulator setup (Android Studio, Device Manager > Create device):
1. Inner screen: Phone > "7.6" Fold-in with outer display" (or "Pixel Fold"), API 34 Google APIs image. Use the extended controls (... > Virtual sensors > Device posture / the fold toolbar buttons) to switch Closed / Half-open / Open.
2. Generic large screen: Phone > "Resizable (Experimental)", switch Phone / Foldable / Tablet from the toolbar.
3. Flip cover screen: create a custom hardware profile 1.0" x 1.0" area around 720x748 px, 320 dpi (about 360x374dp) or use the Resizable emulator with `adb shell wm size 720x748; adb shell wm density 320`. To fake cover cameras: Developer options > Display cutout > "Punch hole"/"Corner cutout" (then `adb shell wm size reset` afterwards).
4. Install LSPosed + Eclipse 2 debug build, Instagram 457.0.0.55.73, enable all Foldable toggles in Personal > Foldable, restart Instagram. Check Eclipse > Hook health: FoldableLayout, FoldablePosture, FoldableCover, FoldableKeepPlace, FoldableRotation are green. `adb logcat | grep "Foldable"` shows `FoldState{...}` lines on each change.

Checks (inner screen open, unless noted):
1. Normal phone baseline: on a regular Pixel emulator (and the fold closed), nothing changes in feed, Reels, stories, Messages; rotating the phone to landscape in a video does not turn on any layout.
2. Navigation: the tab bar is a vertical rail at the left; tapping each icon switches tabs; content starts right of the rail. Fold: bottom bar returns at normal height.
3. Glass: bar / rail is translucent (dark in dark mode, light in light mode).
4. Feed width: feed is a centred column (default 600dp); change the width slider (360-1200) and reopen the feed; Fit tall posts makes 4:5 posts fully visible without scrolling.
5. Inner layout: Left / Right moves the feed and inbox columns to the start / end.
6. Messages list width: inbox list is capped at the chosen width.
7. Messages split: open a chat from the inbox; the inbox stays on the left (tappable to open another chat), chat on the right; back returns to the full inbox. Fold: chat is full screen again.
8. Side comments: open comments on a feed post and on a Reel; the comment sheet occupies the right ~40% and the post stays visible on the left. (Where Instagram shows its own two-pane comments, that is left alone.)
9. Media backdrop: open Reels and a story; the 9:16 video is centred and the side bars show a blurred, dimmed copy that updates about once a second.
10. Story neighbours: in stories, the previous / next user's story peeks at the sides, smaller and dimmed; swiping still animates normally.
11. Gestures: tap right margin of the feed -> scrolls down a page, left -> up; in stories right / left margin -> next / previous; in Reels -> next / previous reel. Swipes in the margins still scroll.
12. Inner rotation: with auto-rotate on, rotate the emulator on the inner screen; Instagram rotates to landscape. Fold: Instagram is portrait-locked again.
13. Keep place: scroll the feed far down, fold, unfold; the same post is on screen. Same in the Messages inbox and on a Reel (same reel index).
14. Flex avoid fold: posture Half-open (tabletop, landscape): content ends above the fold. Book posture with the fold vertical: content stays on one side.
15. Flex video: in tabletop posture open Reels: video sits in the top half, bottom half below the fold is empty (backdrop if enabled).
16. Cover compact bar (cover-size emulator): bottom bar is ~75% high with no tab labels.
17. Cover Reels fit: Reels video is fully visible in a 9:16 column.
18. Avoid cameras: with a cutout simulated on a side or bottom edge, content is padded clear of it.
19. Flip start tab: set to Messages; close the fold (switch to the cover display) while on the feed: Instagram jumps to Messages. Opening on the inner screen does not switch.
20. Switch every toggle off: all layouts return to Instagram's own immediately (next layout pass).

## 457 lookups

Instagram 457.0.0.55.73 (`aapt dump resources`, `aapt dump xmltree`, smali):
- Manifest: `uses-library androidx.window.extensions` and `androidx.window.sidecar` (required=false); InstagramMainActivity `screenOrientation=14` (locked), `configChanges=0xda0` (includes orientation, screenSize, smallestScreenSize -> onConfigurationChanged instead of recreate); application `resizeableActivity=true`. IG itself reaches the extensions in classes5 (strings "androidx.window.extensions.WindowExtensionsProvider", "WindowLayoutComponent#addWindowLayoutInfoListener(").
- Main shell `layout_activity_main_internal_viewpager2`: layout_container_main_panel (0x7f0b22b4) > ls_vertical_nav_bar_stub (0x7f0b2530), layout_container_main_wrapper (0x7f0b22b5, IgFrameLayout) > layout_container_main (0x7f0b22b3), swipeable_tab_view_pager (0x7f0b4079, ViewPager2), tab_bar_shadow (0x7f0b409b), tab_bar (0x7f0b4099, TouchInterceptorLinearLayout); bottom_sheet_container_stub (0x7f0b069e), layout_container_right (0x7f0b22b7).
- Tab buttons: feed_tab 0x7f0b17ac, clips_tab 0x7f0b0c4e, direct_tab 0x7f0b1307, search_tab 0x7f0b39f1, profile_tab 0x7f0b30d5, tab_button_name_text 0x7f0b40a0.
- Screens: main_feed_action_bar, inbox_refreshable_thread_list_recyclerview, direct_inbox_action_bar, direct_thread_header, direct_thread_lazy_column_host, clips_viewer_view_pager 0x7f0b0ca3, clips_viewer_comments_two_pane_layout, reel_viewer_root 0x7f0b3535 (ReelViewerFragment, pager class com.instagram.common.ui.widget.reboundviewpager.ReboundViewPager), comment_composer_edit_text / layout_comment_composer_container / comment_composer, bottom_sheet_container / bottom_sheet_container_view / compose_bottom_sheet_container.
- androidx RecyclerView / ViewPager2 keep public names (onSaveInstanceState, onRestoreInstanceState, smoothScrollBy, getCurrentItem, setCurrentItem) in classes6.
- IG has its own large-screen helper (classes X/08qr, "Error finding left nav bar stub", MobileConfig-gated); not used because the gate names change per release.

## Limitations

- Messages split needs the inbox to still exist: as the Messages tab page behind the thread, or kept under the thread in layout_container_main. If a future build destroys the inbox view when a chat opens, the chat simply stays full width.
- Story neighbours rely on ReboundViewPager keeping the adjacent pages attached (true in 457).
- Avoid cameras only acts on cut-outs the OEM reports through DisplayCutout.
- Posture rules need the device to ship androidx.window.extensions (all current Samsung / Pixel / Moto / Oppo foldables do); without it only the size-based rules work, logged as "no window extensions on this device: size rules only".
