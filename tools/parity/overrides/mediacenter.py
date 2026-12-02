# Parity rows resolved by the MediaCenter batch: MyInsta id -> (status, eclipse_impl, decision, reason)
MAP = {
    "media_center": ("existing", "MediaCenter (media_center_enabled)", "port",
                     "mods/mediacenter MediaCenterScreen: grid of every Eclipse download (MediaIndex SQLite + MediaBackfill of the download folder/MediaStore/SAF), search, type chips, open/share/open original/delete"),
    "media_center_by_account": ("existing", "MediaCenter (media_center_by_account)", "port",
                                "mods/mediacenter MediaGroups.byAccount: Accounts tab with one folder per owner parsed from Eclipse filenames (MediaNames)"),
    "download_collections": ("existing", "DownloadCollections (download_collections)", "port",
                             "mods/mediacenter MediaCollections.onSaved: after each save (DownloadPublisher -> MediaCenterSink) asks for, or auto-picks (default/last), a collection"),
    "download_collections_manage": ("existing", "DownloadCollections (Manage collections)", "port",
                                    "mods/mediacenter MediaCollections.manage + Media Center Collections tab: create, rename, delete, set default, add/move/remove items"),
    "download_feed_button": ("existing", "FeedDownloadButton (download_feed_button)", "port",
                             "mods/mediacenter MediaButtons.installFeed: download glyph next to the feed UFI save button (DexKit holder ctor using row_feed_button_save), opens SelectedMediaDownloads"),
    "download_reels_button": ("existing", "ReelsDownloadButton (download_reels_button)", "port",
                              "mods/mediacenter MediaButtons.installReels: button above clips_ufi_component on pages from ClipsViewPagerImpl_getViewAtIndex, opens SelectedMediaDownloads"),
    "download_story_button": ("existing", "StoryDownloadButton (download_story_button)", "port",
                              "mods/mediacenter MediaButtons.installStories: button under reel_viewer_header, media from ReelViewerFragment.onCurrentActiveItemBound, opens SelectedMediaDownloads"),
    "download_keep_post_date": ("existing", "KeepPostDate (download_keep_post_date)", "port",
                                "mods/mediacenter PostDate: EXIF DateTime*/OffsetTime*, MP4 mvhd/tkhd/mdhd creation time and file mtime set to the post's taken_at (fallback: media id timestamp)"),
}
