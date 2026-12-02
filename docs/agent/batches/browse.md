# Browse batch notes

Rows (30): hide_discover_inbox, hide_discover_news, hide_discover_reels, hide_discover_search,
hide_discover_stories, story_organizer_enabled, story_organizer_order, story_organizer_seen,
story_organizer_muted, story_organizer_friends, story_organizer_hours, story_organizer_count,
story_organizer_continuous, stories_sound_autoplay, instants_allow_screenshots,
instants_capture_preview, instants_new_ui, instants_photo_zoom, instants_swipe_navigation,
reels_pinch_zoom, scroll_break, hide_save_reels, hide_save_posts, feed_video_tap_pause,
comment_gif_name, home_toolbar_settings, find_reel_origin, find_reel_origin_wait,
highlight_cover_viewer, chat_options_gallery. Code: `app/src/main/java/.../mods/browse/`.
None of them sends extra requests, so none is marked `risky(...)`.

| Row(s) | Status id | Implementation |
|---|---|---|
| hide_discover_* (5) | HideDiscoverSurfaces | SurfaceTracker (screen from Fragment.getModuleName) + ViewFilter hides suggestion units; DiscoverRules.dropNow drops suggestion endpoints in IGNetworkInterceptor while that screen is open |
| story_organizer_* (7 + enabled) | StoryOrganizer | ReelStore tray merge hook; TrayOrganizer sorts/filters (order, viewed, muted, close friends, age, ads/suggestions) |
| story_organizer_count | StoryOrganizerCount | tray labels get "name · N" for rings with unseen stories |
| stories_sound_autoplay | StoriesSound | AudioManager.getRingerMode reads NORMAL while the Story viewer is open |
| instants_allow_screenshots | InstantsScreenshots | FLAG_SECURE stripped/cleared on the Instants screen only |
| instants_new_ui | InstantsFullscreen | immersive Instants (decision "replace": no MyInsta layout) |
| instants_capture_preview | InstantsPreview | QuickSnap capture handler deferred behind a Send / Discard dialog |
| instants_photo_zoom, instants_swipe_navigation | InstantsGestures | TouchRouter (Activity.dispatchTouchEvent) zoom + swipe-to-edge-tap |
| reels_pinch_zoom | ReelsPinchZoom | TouchRouter zoom on the reel media view, snaps back |
| feed_video_tap_pause | FeedTapPause | TouchRouter: tap holds Instagram's press-to-pause, next tap releases |
| highlight_cover_viewer | HighlightCoverViewer | TouchRouter long press on highlights_tray item → HighlightCover dialog, save to Pictures/Eclipse |
| chat_options_gallery | ChatGalleryOptions | TouchRouter long press on the composer gallery button → ThreadHeaderMenu (`ie_thread_menu`) |
| scroll_break (+ scroll_break_minutes) | ScrollBreak | ScrollBreakTimer over Reels time, break dialog (leave → Home tab / keep watching) |
| hide_save_reels | HideSaveReels | ViewFilter hides the Reels Save control (SaveRules.isReelsSaveView) |
| hide_save_posts | HideSavePosts | improves FeedUfiButtonsHook (see shared edits) |
| comment_gif_name | CommentGifName | improves the comment long-press popup: "GIF: name" (copy) via GifNames |
| home_toolbar_settings (+ 7 sub keys) | HomeToolbar | hide Create/Activity/Messages, add ordered Explore/Reels/Profile shortcuts in `action_bar_end_action_buttons` |
| find_reel_origin, find_reel_origin_wait | FindReelOrigin | ClipsVideoPlayer pause hook records the reel; chip on the next profile reopens instagram.com/reel/&lt;shortcode&gt;/ |

Already present, not duplicated: the content-filter list editor (TEXT entries with the line editor in
DialogUtils, from the merged Batch C content filters); app-wide "Allow screenshots" (kept; the Instants
switch is the Instants-only variant); feed "Photo zoom" (feed only; Reels/Instants zoom are new
surfaces); "Disable discover people" (kept app-wide; hide_discover_* are per screen);
FilterStoryTray (kept; the organizer sorts/filters on top of it); "Hide save buttons" (improved,
below). Ghost status icon rows belong to the alerts batch.

### Shared edits (a few lines each)

- `mods/network/IGNetworkInterceptor.java`: 1 line after the Disable-discover-people block,
  `shouldDrop |= DiscoverRules.dropNow(uri.getPath())`.
- `mods/feed/FeedUfiButtonsHook.java`: 2 lines. `anyOn()` also checks `SaveRules.anyOn()`; the Save
  clear calls `SaveRules.hideUfiSaveNow(FeatureFlags.hideFeedSaveButton)`. With the screen tracker
  running, "Hide save buttons" applies to Home and "Hide Save on other posts" to all other posts;
  without the tracker the old app-wide behaviour stays.
- `mods/misc/CommentCopyHook.java`: 6 lines. The popup gets an extra `gif` argument and a
  "GIF: name" choice; a GIF-only comment opens the popup when a name is found.

## Changelog lines

- Account suggestions: hide them separately in Messages, Notifications, Reels, Search and Stories.
- Story organizer: sort the stories tray (newest, oldest, A–Z, most stories), move or hide viewed and muted accounts, close friends first, hide old stories, skip ads and suggestions, unseen story count.
- Stories: start with sound even when the phone is on silent or vibrate.
- Instants: screenshots on the Instants screen only, preview before sending, full-screen mode, pinch to zoom and swipe between Instants.
- Reels: pinch to zoom, scroll-break reminder after a set time, hide the Save button.
- Feed: tap a video to pause it, GIF names in the comment long-press menu, hide Save on posts outside Home, Home toolbar editor (hide Create/Activity/Messages, add Explore/Reels/Profile shortcuts in your order).
- Profiles: "Back to the reel" button when you open a profile from Reels; long-press a highlight to view and save its cover.
- Messages: long-press the gallery button to open the Eclipse chat options.

## README lines

- Per-screen account suggestion hiding (Messages, Notifications, Reels, Search, Stories)
- Story organizer: order, viewed/muted placement, close friends first, story age, continuous playback, unseen count
- Stories with sound on silent
- Instants: screenshots, capture preview, full screen, pinch zoom, swipe navigation
- Reels pinch zoom and scroll break
- Tap-to-pause feed videos, comment GIF names, Home toolbar editor
- Back to the reel, highlight cover viewer, gallery-button chat options

## Device test script

Build: Instagram 457.0.0.55.73, LSPosed API 102. After each step open Eclipse > Hook health and check the named status id.

1. Account suggestions (Eclipse menu > Account suggestions): turn on "Hide suggestions in Messages". Open the inbox: the suggested-accounts row is gone; Home feed suggestions are unchanged unless the existing feed switch is on. HideDiscoverSurfaces hooked.
2. Repeat with Notifications (Activity screen), Reels (scroll until a suggested-accounts card would appear), Search (Explore and the search screen before typing) and Stories (watch past several accounts).
3. Account suggestions > Story organizer: enable it, set Order = Newest first. Pull to refresh Home: tray sorted by latest story. Try Oldest, A–Z, Most stories. StoryOrganizer hooked.
4. Set Watched stories = Move to the end, then Hide; set Muted accounts likewise; enable Close friends first; set Only recent stories = 2 h; refresh each time and check the tray.
5. Enable Skip ads and suggestions: no ad or suggestion items in the tray; play stories from the first ring and confirm playback goes account to account.
6. Enable Unseen story count: rings with new stories show "name · N". StoryOrganizerCount hooked.
7. Put the phone on vibrate. Enable Start Stories with sound and open a story: sound plays. Leave Stories and confirm the system ringer is still vibrate. StoriesSound hooked.
8. Account suggestions > Instants: enable Allow screenshots in Instants. Open Instants and take a screenshot: works. A view-once DM photo still blocks screenshots unless the app-wide switch is on. InstantsScreenshots hooked.
9. Enable Full-screen Instants: status and navigation bars hide in Instants and return on exit. InstantsFullscreen hooked.
10. Enable Preview before sending; take an Instant: a Send / Discard dialog shows. Discard: nothing is sent. Send: the Instant is delivered. InstantsPreview hooked (if not, log line "Browse.Instants" says which lookup failed).
11. Enable Pinch to zoom Instants and Swipe between Instants; open received Instants: two fingers zoom; swipe left/right moves next/previous. InstantsGestures hooked.
12. Reels (in the Reels card): enable Pinch to zoom Reels; zoom a reel, release: it snaps back; single swipes still scroll. ReelsPinchZoom hooked.
13. Enable Scroll break, set 5 minutes. Watch Reels 5 minutes: "Time for a break" dialog. Keep watching: next prompt 5 minutes later. Leave Reels: you land on Home. ScrollBreak hooked.
14. Enable Hide Save in Reels: the Save/bookmark control is gone in Reels, still visible on Home posts. HideSaveReels hooked.
15. Feed card: enable Hide Save on other posts with "Hide save buttons" off. Home posts keep Save; a profile post and an Explore post have none. Turn "Hide save buttons" on: Home posts lose Save too. HideSavePosts hooked.
16. Enable Tap to pause feed videos: tap a feed video, it pauses; tap again, it resumes; taps outside videos and scrolling behave normally. FeedTapPause hooked.
17. With Copy comments on, enable Show GIF names in comments. Long-press a GIF comment: "GIF: <name>" appears; tapping it copies the name. CommentGifName hooked.
18. Enable Edit Home toolbar, Hide Create, Add Explore and Add Profile shortcuts, order "profile↵explore". Home header: Create gone, Profile then Explore buttons that open those tabs; the Eclipse search long-press still works. HomeToolbar hooked.
19. Profiles card: enable Back to the reel. In Reels tap a creator's name: on the profile a "Back to the reel" chip shows and hides after 8 s; tap it in time: the same reel opens. Enable Keep the button until tapped: it stays. FindReelOrigin hooked.
20. Enable View highlight covers. Long-press a highlight on a profile: cover dialog; Save writes Pictures/Eclipse/eclipse_<title>_<time>.png. HighlightCoverViewer hooked.
21. Messages card: enable Chat options from the gallery button. Long-press the gallery button in a chat: the Eclipse chat options open (or a toast if the thread menu is unavailable); a normal tap still opens the gallery. ChatGalleryOptions hooked.
22. Turn every switch off: Instagram behaves as stock (hooks stay installed but pass through).

## 457 lookups

Checked by string/resource presence in the 457.0.0.55.73 sibling builds (vc 386413691/386413689); obfuscated
class names differ per build, so the DexKit results themselves still need a device or hook-verify run on gate 386314291.

| Lookup | How | Sibling check |
|---|---|---|
| Screen | `androidx.fragment.app.Fragment#onResume` + `getModuleName()`; Activity#onResume (quicksnap) | Fragment kept by name; modules `feed_timeline`, `clips_viewer*`, `reel_*`, `direct_thread`, `direct_inbox`, `newsfeed*`, `explore_popular` present |
| Story tray merge | DexKit: static void method usingStrings `ReelStore.maybeAddNewTrayReelResponseItemIntfs` with a List parameter; items `com.instagram.model.reels.ReelResponseItemIntf` | both present (classes.dex) |
| Tray / highlights / composer / header | resource ids `reels_tray_container`, `highlights_tray`, `row_thread_composer_container`, `action_bar_end_action_buttons`, `action_bar_inbox_button`, tabs `feed_tab`, `search_tab`, `clips_tab`, `profile_tab` | all present in resources.arsc |
| Reels player | DexKit: returnType boolean usingStrings `ClipsVideoPlayer.prepareVideo autoPlayEnabled=` → declaring class; pause = its only `(String)int` instance method; reel = its only field of the prepare method's 2nd parameter type (`getId()`) | string present (classes3.dex); `out_of_playback_range` reason ignored |
| Instants capture | `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel` method matching CaptureShape (Context, Bitmap, model, …) | class present |
| Suggestion endpoints | `/discover/ayml/`, `discover/chaining/`, `/fbsearch/accounts_recs/`, … | present |
| Framework only | Window#setFlags, AudioManager#getRingerMode, Activity#dispatchTouchEvent, ViewGroup#addView | n/a |
