# MediaCenter batch notes

Rows: media_center, media_center_by_account, download_collections, download_collections_manage,
download_feed_button, download_reels_button, download_story_button, download_keep_post_date.
Code: `app/src/main/java/.../mods/mediacenter/`, catalog `utils/feature/MediaCenterEntries.java`,
strings `res/values/strings_mediacenter.xml`.

| Row | Status id | Implementation |
|---|---|---|
| media_center | MediaCenter | MediaCenterScreen (full-screen grid) over MediaIndex (SQLite `eclipse_media_center.db`), filled live by MediaCenterSink and on open by MediaBackfill |
| media_center_by_account | MediaCenter | MediaGroups.byAccount: "Accounts" tab, one folder per owner (owner parsed by MediaNames) |
| download_collections | DownloadCollections | MediaCollections.onSaved: ask (burst-grouped, 900 ms) / default collection / last used collection |
| download_collections_manage | DownloadCollections | MediaCollections.manage + Media Center "Collections" tab: create, rename, delete, default, add/move/remove |
| download_feed_button | FeedDownloadButton | MediaButtons.installFeed: glyph left of the UFI save button |
| download_reels_button | ReelsDownloadButton | MediaButtons.installReels: glyph above the clips UFI column |
| download_story_button | StoryDownloadButton | MediaButtons.installStories: glyph under the story header |
| download_keep_post_date | KeepPostDate | PostDate: EXIF DateTime/DateTimeOriginal/DateTimeDigitized + OffsetTime*, MP4 mvhd/tkhd/mdhd creation/modification times, file mtime |

Reused infrastructure (no duplicates): every button calls `SelectedMediaDownloads.captureAndShowPost`
(the existing download sheet: quality, carousel choice, folders, DownloadEngine queue); saves are seen
in `DownloadPublisher` (MediaStore, raw folder and SAF paths); the post date comes from
`MediaFields.resolveTyped("taken_at")` with the media-id snowflake timestamp as fallback; companion
saves reach Instagram through `CommonUtils.broadcastToInstagram`; menus use the catalog section helper.
Duplicates noticed: none of the 8 rows existed before; the existing in-sheet download actions stay as is.

## Changelog lines

- Media Center: browse every Eclipse download inside Instagram (photos, videos, audio) with search, type filters, open, share, open original post and delete; downloads made before the update are picked up from the download folder.
- Media Center: "Group by account" shows one folder per Instagram account.
- Download collections: put downloads into your own collections (ask each time, default collection or last used); manage, rename, delete and move items between collections.
- Download buttons on posts, Reels and Stories open the Eclipse download sheet with one tap.
- Keep original post date: downloaded photos and videos get the post's date (EXIF, MP4 metadata and file date) so galleries sort them correctly.

## README lines

- Media Center for all downloads, grouped by account, with collections
- One-tap download buttons on posts, Reels and Stories
- Keep the original post date on downloaded files

## Device test script

1. Eclipse menu > Media Center: enable "Media Center". Tap "Open Media Center": the grid lists earlier Eclipse downloads (backfill), newest first. Hook health shows MediaCenter hooked.
2. Download a feed photo, a carousel (2 slides), a Reel and a story with the existing download sheet. Reopen Media Center: all items appear with thumbnails; type chips Photos/Videos filter; search "<username>" filters.
3. Tap an item: Open (system viewer), Share (share sheet), Open original (Instagram opens the post/reel/story), Details (owner, type, date, size), Delete (file removed from the gallery and the list).
4. Long-press two items: selection bar; Share sends both; Delete removes both after confirm.
5. Enable "Group by account": Accounts tab shows one folder per owner with counts; unknown-owner files last; tap a folder to drill in, back returns.
6. Enable "Download to collection" with mode "Ask every time". Download a post: a picker appears (New collection... / existing / Skip); create "Trips". Download a carousel: one prompt for the whole burst. Collections tab shows Trips with the right count.
7. Mode "Default collection": Manage collections > Trips > Set as default; next download goes straight to Trips without a prompt. Mode "Last used": goes to the last picked collection.
8. Manage collections: rename Trips to "Food" (renaming to an existing name is refused), move an item from Food to another collection from the item menu, remove it, delete the collection: files stay in All.
9. Enable "Download button on posts": a download glyph appears left of the save (bookmark) icon on feed posts; tap it: the Eclipse download sheet for that post. FeedDownloadButton hooked.
10. Enable "Download button on Reels": glyph above the like/comment column on Reels; tap: sheet for the current reel; swipe to the next reel and tap again: the new reel. ReelsDownloadButton hooked.
11. Enable "Download button on Stories": glyph under the story header; tap: sheet for the visible story item. StoryDownloadButton hooked.
12. Enable "Keep original post date". Download an old post (photo) and an old reel (video). In Google Photos / Files the items sort at the post date; `exiftool` shows DateTimeOriginal = post time; `ffprobe` shows creation_time = post time. KeepPostDate hooked.
13. Companion process: save from the companion share flow (custom folder / SAF): the item appears in the Instagram Media Center (via the companion provider) and can be opened/shared/deleted.

## 457 lookups

Instagram 457.0.0.55.73 (arm64), smali in `/home/user/ig/smali`, resources via `aapt2 dump resources`.

- Feed holder: resource `row_feed_button_save` = 0x7f0b3717 is read in the constructor of `X.03l1` (`classes3/X/03l1.smali`, extends ViewHolder `X.07Ye`) and in `X.04JN`. DexKit: constructor with one `View` param, `usingNumbers(<runtime id of row_feed_button_save>)`, declaring class with at least two `IgBouncyUfiButtonImageView` fields; fallback: any class with an `IgBouncyUfiButtonImageView` field whose ctor takes a View. Cached as `MediaCenter_FeedUfiHolder`.
- Reels: string `ClipsViewPagerImpl_getViewAtIndex` in `classes5/X/0CBZ.smali` method `E59(I)Landroid/view/View;` (same anchor as ReelsControlsHook). DexKit `usingStrings` + return type `android.view.View`; button anchored to `clips_ufi_component` (0x7f0b0c6a), fallback: page bottom-end.
- Stories: `instagram.features.stories.fragment.ReelViewerFragment` is unobfuscated (`classes7/instagram/features/stories/fragment/ReelViewerFragment.smali`); the string `ReelViewerFragment.onCurrentActiveItemBound` (also used by StoryDownloadHook) marks the method that binds the current item; header view `reel_viewer_header` = 0x7f0b350c.
- Post date: string `taken_at` in `classes2/com/instagram/feed/media/Media.smali`, resolved with `MediaFields.resolveTyped`.
- Fallback for every lookup: the feature reports its status as failed in hook health and the Media Center / collections / post date still work (they do not depend on Instagram classes).

## Shared-file edits

- `mods/media/DownloadPublisher.java` (~20 lines): `save`/`saveToSaf` wrap the existing body with `MediaCenterSink.prepare/finish` (stamped copy for the post date) and call `MediaCenterSink.saved` after a successful publish (MediaStore, raw folder, SAF); scan callback calls `MediaCenterSink.scanned`.
- `AndroidManifest.xml` (8 lines): exported `MediaCenterProvider` (authority `io.github.somilkhan.instaeclipse2.mediacenter`); `call()` only for trusted Instagram callers, file reads need a per-file random token.
- `docs/features/registry.yaml`: regenerated by `tools/registry/generate.py` (DownloadPublisher verified_via_step).
