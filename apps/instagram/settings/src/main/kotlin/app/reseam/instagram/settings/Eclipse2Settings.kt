// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Slider
import app.reseam.patch.settings.number
import app.reseam.patch.settings.toggle

// Eclipse-2 toggles that do not already exist in InstagramSettings.
// Keys are stable; do not rename once released.

object Eclipse2GhostSettings : SettingsGroup(InstagramStrings) {
    val isGhostViewOnce by toggle(default = false)
    val permanentViewMode by toggle(default = false)
    val readReceiptChats by toggle(default = false)
    val spoofLastSeen by toggle(default = false)
    val airplaneMode by toggle(default = false)
}

object Eclipse2MessagesSettings : SettingsGroup(InstagramStrings) {
    val keepEphemeralMessages by toggle(default = false)
    val keepUnsentMessages by toggle(default = false)
    val keepUnsentInChat by toggle(default = false)
    val showDeletedMessagesButton by toggle(default = false)
    val keepEditHistory by toggle(default = false)
    val jumpToFirstMessage by toggle(default = false)
    val translateMessages by toggle(default = false)
    val bulkUnsend by toggle(default = false)
    val chatExport by toggle(default = false)
    val hideNotesTray by toggle(default = false)
    val hideDmBlend by toggle(default = false)
    val hideShareCreateGroup by toggle(default = false)
    val hideHiddenRequests by toggle(default = false)
    val hideChatCallButtons by toggle(default = false)
    val disableDisappearingSwipe by toggle(default = false)
    val markReadAfterReply by toggle(default = false)
}

object Eclipse2AdsSettings : SettingsGroup(InstagramStrings) {
    val isAnalyticsBlocked by toggle(default = false)
    val removeMetaAI by toggle(default = false)
    val hideOnboardingPrompts by toggle(default = false)
}

object Eclipse2FeedSettings : SettingsGroup(InstagramStrings) {
    val hideLikedPosts by toggle(default = false)
    val hideCommunityNotes by toggle(default = false)
    val hidePlusUpsells by toggle(default = false)
    val disableDiscoverPeople by toggle(default = false)
    val hideFeedShareButton by toggle(default = false)
    val hideFeedSaveButton by toggle(default = false)
    val hideFeedRepostButton by toggle(default = false)
    val hideFeedLikeCount by toggle(default = false)
    val disableHighlights by toggle(default = false)
    val customLikeAnimation by toggle(default = false)
    val expandCaptions by toggle(default = false)
    val exactTimestamps by toggle(default = false)
    val highResolutionImages by toggle(default = false)
    val enablePhotoZoom by toggle(default = false)
}

object Eclipse2DistractionSettings : SettingsGroup(InstagramStrings) {
    val isExtremeMode by toggle(default = false)
    val disableReelsExceptDM by toggle(default = false)
    val disableReels by toggle(default = false)
    val disableStories by toggle(default = false)
    val disableFeed by toggle(default = false)
    val disableExplore by toggle(default = false)
    val disableComments by toggle(default = false)
}

object Eclipse2NavigationSettings : SettingsGroup(InstagramStrings) {
    val hideTabHome by toggle(default = false)
    val hideTabReels by toggle(default = false)
    val hideTabCreate by toggle(default = false)
    val hideTabMessages by toggle(default = false)
    val hideTabActivity by toggle(default = false)
    val hideTabProfile by toggle(default = false)
    val disableSwipeToCamera by toggle(default = false)
    val removeEmptyBottomSpace by toggle(default = false)
}

object Eclipse2InteractionSettings : SettingsGroup(InstagramStrings) {
    val likeUndo by toggle(default = false)
    val commentSearch by toggle(default = false)
    val enableCaptionCopy by toggle(default = false)
}

object Eclipse2ProfileSettings : SettingsGroup(InstagramStrings) {
    val fancyBioFont by toggle(default = false)
    val hideThreadsButton by toggle(default = false)
    val showFollowerToast by toggle(default = false)
    val followListExport by toggle(default = false)
    val followersHistory by toggle(default = false)
    val savedOnProfile by toggle(default = false)
}

object Eclipse2AppSettings : SettingsGroup(InstagramStrings) {
    val autoClearCacheSizeMb by number(default = 100.0, slider = Slider(50.0, 5000.0, 50.0, " MB"))
    val unlimitedAccounts by toggle(default = false)
    val fixNotificationRegistration by toggle(default = false)
    val showFeatureToasts by toggle(default = false)
    val autoClearCache by toggle(default = false)
    val crashReports by toggle(default = false)
}

object Eclipse2LockSettings : SettingsGroup(InstagramStrings) {
    val lockDirectMessages by toggle(default = false)
    val lockDirectAlways by toggle(default = false)
    val lockWholeApp by toggle(default = false)
    val lockSavedCollections by toggle(default = false)
    val lockUseFingerprint by toggle(default = false)
}

object Eclipse2HideChatsSettings : SettingsGroup(InstagramStrings) {
    val hideSpecificChats by toggle(default = false)
    val showHideChatButton by toggle(default = false)
}

object Eclipse2ThemeSettings : SettingsGroup(InstagramStrings) {
    val customThemeEnabled by toggle(default = false)
    val customFontEnabled by toggle(default = false)
    val customEmojiEnabled by toggle(default = false)
}

object Eclipse2ReelsSettings : SettingsGroup(InstagramStrings) {
    val reelsAutoScroll by toggle(default = false)
    val reelsLockScroll by toggle(default = false)
    val forceReelScrubber by toggle(default = false)
    val holdLeftSlowMotion by toggle(default = false)
    val disableRepost by toggle(default = false)
    val hideReelsFollowButton by toggle(default = false)
    val resumeReels by toggle(default = false)
}

object Eclipse2StoriesSettings : SettingsGroup(InstagramStrings) {
    // The same behaviour as the Reseam story auto-advance setting: one switch controls it.
    val disableStoryFlipping by toggle(default = false, covers = listOf(StorySettings.disableAutoAdvance))
    val enableStoryMentions by toggle(default = false)
    val storyLinks by toggle(default = false)
    val storyInfo by toggle(default = false)
    val storyViewerSearch by toggle(default = false)
    val hideStoryFollowButton by toggle(default = false)
    val loopStories by toggle(default = false)
    val filterStoryTray by toggle(default = false)
}

object Eclipse2DownloadSettings : SettingsGroup(InstagramStrings) {
    val enablePostDownload by toggle(default = false)
    val enableStoryDownload by toggle(default = false)
    val enableReelDownload by toggle(default = false)
    val enableProfileDownload by toggle(default = false)
    val downloaderUsernameFolder by toggle(default = false)
    val downloaderAddTimestamp by toggle(default = false)
    val enableDmMediaDownload by toggle(default = false)
    val offerAudioDownload by toggle(default = false)
    val cacheStories by toggle(default = false)
    val downloaderUseOriginal by toggle(default = false)
    val downloaderCompatibility by toggle(default = false)
    val downloaderAllowFallback by toggle(default = false)
}

object Eclipse2PostMenuSettings : SettingsGroup(InstagramStrings) {
    val copyMediaLink by toggle(default = false)
    val offerCopyImage by toggle(default = false)
    val offerMediaInfo by toggle(default = false)
    val offerPlaybackSpeed by toggle(default = false)
    val externalDownloader by toggle(default = false)
    val maxUploadQuality by toggle(default = false)
    val uploadInstants by toggle(default = false)
}

object Eclipse2DeveloperSettings : SettingsGroup(InstagramStrings) {
    val removeBuildExpiredPopup by toggle(default = false)
}
