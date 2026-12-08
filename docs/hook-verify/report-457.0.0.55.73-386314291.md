# hook-verify report

APK: `com.instagram.android.apk` — Instagram 457.0.0.55.73 (386314291)

Results hold for this exact build only; a device running another build of the same major version can resolve different classes.

Status legend: **OK** = hooks installed and no failure lines; **PARTIAL** = some hooks installed but at least one sub-lookup logged a failure; **FAIL** = failure logged and nothing hooked; **NO-HOOK** = nothing hooked and nothing logged (usually a hook that installs lazily at runtime, or one that only hooks framework classes once an Activity exists); **ERROR** = install threw. **(harness)** = every failure line comes from the offline harness (stubbed Instagram code or mockable android.jar), not from a lookup; confirm on a device.

```
OK       HdrBoostControl                  hooks=0      102 ms
OK       CommentKeyboardControl           hooks=2       71 ms
OK       StartupTabHook                   hooks=4       57 ms
OK       LikeAnimationHook                hooks=2      102 ms
OK       CopyProfileUsernameHook          hooks=1       68 ms
OK       ConfirmFollowHook                hooks=1       68 ms
NO-HOOK  FeedVideoDownloadHook            hooks=0      108 ms
OK       FeedVideoDownloadHook.videoUrlCapture hooks=2     3405 ms
OK       PostDownloadContextMenuHook      hooks=5      922 ms
OK       StoryDownloadHook                hooks=14    1149 ms
OK       ReelDownloadHook                 hooks=5      534 ms
OK       instagramUI                      hooks=5      216 ms
OK       DevOptionsUnlockHook             hooks=7      657 ms
OK       GhostDMSeenHook                  hooks=1      168 ms
OK       GhostDMMarkAsReadHook            hooks=1       52 ms
OK       GhostChannelMarkAsReadHook       hooks=1       51 ms
OK       GhostTypingIndicatorHook         hooks=1      210 ms
OK       GhostScreenshotDetectionHook     hooks=1      161 ms
OK       ScreenshotPermissionHook         hooks=2       53 ms
OK       GhostViewOnceHook                hooks=1      185 ms
OK       GhostStorySeenHook               hooks=6      175 ms
OK       KeepUnsentMessagesHook           hooks=7      948 ms
OK       UnsentThreadButtonHook           hooks=5       54 ms
OK       HideChatsHook                    hooks=3      285 ms
OK       CustomFontHook                   hooks=9       74 ms
OK       metaAi                           hooks=2       52 ms
OK       metaAi.reels                     hooks=8     1775 ms
OK       DisableRepostHook                hooks=2      408 ms
OK       LockDirectMessagesHook           hooks=1       52 ms
OK       HideSuggestedFeedItemsHook       hooks=2      566 ms
OK       AdBlocker                        hooks=1      168 ms
OK       TrackingLinkDisable              hooks=5       53 ms
OK       ExactTimestampHook               hooks=1      134 ms
OK       ExpandCaptionsHook               hooks=2      206 ms
OK       HideCommunityNotesHook           hooks=2       64 ms
OK       ReelsControlsHook                hooks=3      886 ms
OK       AccountLimitHook                 hooks=1     1056 ms
OK       AirplaneModeHook                 hooks=3       55 ms
OK       HighResolutionImageHook          hooks=1      171 ms
OK       OnboardingPromptHook             hooks=1      166 ms
NO-HOOK  NotificationRegistrationHook     hooks=0       51 ms
OK       SwipeToCameraHook                hooks=1       53 ms
OK       FollowingOnlyFeedHook            hooks=5      165 ms
OK       ProfileFollowsYouHook            hooks=2      123 ms
OK       PlaybackSpeedHook                hooks=23    1243 ms
OK       HideNotesTrayHook                hooks=1      209 ms
OK       FeedUfiButtonsHook               hooks=1       69 ms
OK       ProfileHighlightsHook            hooks=1       66 ms
OK       HideHiddenRequestsHook           hooks=1       51 ms
OK       BottomSpaceHook                  hooks=1      179 ms
OK       FollowButtonsHook.stories        hooks=1      284 ms
OK       FollowButtonsHook.reels          hooks=3       51 ms
OK       LoopStoryHook                    hooks=2      116 ms
OK       DisappearingSwipeHook            hooks=2     1049 ms
OK       ChatCallButtonsHook              hooks=1       99 ms
OK       ComposerButtonsHook              hooks=1      107 ms
OK       ProfileTabsHook                  hooks=1      163 ms
OK       ProfileNoteBubbleHook            hooks=1       52 ms
OK       InterestPromptHook               hooks=5      148 ms
OK       NoteReshareHook                  hooks=2      137 ms
OK       ActiveTimeHook                   hooks=1      177 ms
OK       FullscreenBarsControl            hooks=2       52 ms
OK       RecentSearchesHook               hooks=2      267 ms
OK       SplitMediaByType                 hooks=0       51 ms
OK       GestureHooks.refresh             hooks=3       53 ms
OK       GestureHooks.confirmRefresh      hooks=3       69 ms
OK       GestureHooks.swipe               hooks=2       54 ms
OK       GestureHooks.home                hooks=2     1233 ms
OK       GestureHooks.pinch               hooks=1       66 ms
OK       GestureHooks.peek                hooks=2      161 ms
OK       GestureHooks.storyReply          hooks=2       99 ms
OK       StoryTrayFilterHook              hooks=1      176 ms
OK       StoryRingSizeHook                hooks=2       73 ms
OK       ResumeReelsHook                  hooks=2      171 ms
OK       MarkReadAfterReplyHook           hooks=1      396 ms
PARTIAL  VoiceMessageDownloadHook         hooks=6      675 ms
OK       EditHistoryHook                  hooks=2      296 ms
NO-HOOK  JumpToFirstMessageHook           hooks=0       53 ms
NO-HOOK  ReadReceiptChatHook              hooks=0       53 ms
OK       StoryViewerSearchHook            hooks=1      298 ms
OK       CommentSearchHook                hooks=2      481 ms
OK       ChatExportHook                   hooks=1      352 ms
OK       FollowListExportHook             hooks=1      384 ms
OK       LikeUndoHook                     hooks=1      338 ms
OK       ShareSheetCleanupHook            hooks=2       56 ms
NO-HOOK  ExternalBrowserHook              hooks=0       53 ms
OK       DisableStoryFlippingHook         hooks=1       76 ms
OK       StoryMentionHook                 hooks=9      570 ms
OK       StoryLinksHook                   hooks=9      365 ms
OK       StoryInfoHook                    hooks=9     1553 ms
OK       CommentCopyHook                  hooks=4      263 ms
OK       CaptionCopyContextMenuHook       hooks=11    1239 ms
OK       DisableDoubleTapLikeHook         hooks=3      778 ms
OK       DoubleTapExtrasHook              hooks=6      299 ms
OK       FeedPhotoZoomHook                hooks=1       55 ms
FAIL     LocationSpoofHook                hooks=0       52 ms  (harness)
OK       IgThemeHook                      hooks=21      64 ms
OK       ForceReelQualityHook             hooks=1      114 ms
OK       MaxUploadQualityHook             hooks=1      542 ms
OK       DisableVideoAutoPlayHook         hooks=9      199 ms
OK       BuildExpiredPopupHook            hooks=2      290 ms
OK       InstantSaveHook                  hooks=2       52 ms
OK       InstantUploadHook                hooks=10      57 ms
OK       GhostEphemeralKeepHook           hooks=6      450 ms
OK       GhostPermanentViewHook           hooks=1      172 ms
OK       ViewOnceBadgeHook                hooks=1       78 ms
OK       LockedCollectionsHook            hooks=1       52 ms
OK       SavedOnProfileHook               hooks=1       58 ms
OK       HideHeaderButtonsHook            hooks=1       52 ms
OK       ShareLinkDownloadHook            hooks=3       52 ms
OK       ProfilePicDownloadHook           hooks=2       73 ms
OK       interceptor                      hooks=2       69 ms
OK       TerminatedExecutorGuard          hooks=1       51 ms
TOTAL: 113 steps  OK=106 PARTIAL=1 FAIL=1 NO-HOOK=5 ERROR=0
```

## Feature status (FeatureStatusTracker)

Every feature registered by `FeatureManager.refreshFeatureStatus()` with all flags on, after all steps. **HOOKED** = the feature reported its hook; **BROKEN** = it reported a failed lookup (shown red in the load toast); **SILENT** = it reported neither, so on a device the load toast cannot say whether it works. SILENT is not proof of a failure: runtime-only hooks report later.

HOOKED=94 BROKEN=1 SILENT=9

| Feature key | State |
|---|---|
| `AdBlocker` | HOOKED |
| `AllowScreenshots` | HOOKED |
| `BulkUnsend` | HOOKED |
| `CacheStories` | HOOKED |
| `CaptionCopy` | HOOKED |
| `ChatExport` | HOOKED |
| `ChatTranslate` | BROKEN |
| `CommentSearch` | HOOKED |
| `ConfirmFollow` | HOOKED |
| `CopyComment` | HOOKED |
| `CopyMediaLink` | HOOKED |
| `CopyProfileUsername` | HOOKED |
| `CustomEmoji` | HOOKED |
| `CustomFont` | HOOKED |
| `CustomLikeAnimation` | HOOKED |
| `CustomStoryRingSize` | HOOKED |
| `CustomTheme` | HOOKED |
| `DevOptions` | HOOKED |
| `DisableDisappearingSwipe` | HOOKED |
| `DisableDiscoverPeople` | SILENT |
| `DisableDoubleTapLike` | HOOKED |
| `DisableHighlights` | HOOKED |
| `DisableRepost` | HOOKED |
| `DisableStoryFlipping` | HOOKED |
| `DisableTrackingLinks` | HOOKED |
| `DisableVideoAutoPlay` | HOOKED |
| `DmMediaDownload` | HOOKED |
| `EditHistory` | HOOKED |
| `ExactTimestamps` | HOOKED |
| `ExpandCaptions` | HOOKED |
| `ExternalDownloader` | HOOKED |
| `FancyBioFont` | SILENT |
| `FilterStoryTray` | HOOKED |
| `FollowListExport` | HOOKED |
| `FollowerToast` | SILENT |
| `FollowersHistory` | HOOKED |
| `FollowingOnlyFeed` | HOOKED |
| `GhostLive` | SILENT |
| `GhostScreenshot` | HOOKED |
| `GhostSeen` | HOOKED |
| `GhostStories` | HOOKED |
| `GhostTyping` | HOOKED |
| `GhostViewOnce` | HOOKED |
| `HideChatCallButtons` | HOOKED |
| `HideCommunityNotes` | HOOKED |
| `HideDmBlend` | HOOKED |
| `HideFeedLikeCount` | HOOKED |
| `HideFeedRepostButton` | HOOKED |
| `HideFeedSaveButton` | HOOKED |
| `HideFeedShareButton` | HOOKED |
| `HideHiddenRequests` | HOOKED |
| `HideLikedPosts` | HOOKED |
| `HideNotesTray` | HOOKED |
| `HideReelsFollowButton` | HOOKED |
| `HideShareCreateGroup` | HOOKED |
| `HideSpecificChats` | HOOKED |
| `HideStoryFollowButton` | HOOKED |
| `HideSuggestionsInFeed` | HOOKED |
| `HideThreadsButton` | HOOKED |
| `HideThreadsSuggestions` | HOOKED |
| `HoldSlowMotion` | HOOKED |
| `JumpToFirstMessage` | HOOKED |
| `KeepEphemeralMessages` | HOOKED |
| `KeepUnsentMessages` | HOOKED |
| `LikeUndo` | HOOKED |
| `LockDirectMessages` | HOOKED |
| `LockSavedCollections` | HOOKED |
| `LockWholeApp` | SILENT |
| `LoopStories` | HOOKED |
| `MarkReadAfterReply` | HOOKED |
| `MaxUploadQuality` | HOOKED |
| `OpenLinksExternally` | HOOKED |
| `PermanentViewMode` | HOOKED |
| `PhotoZoom` | HOOKED |
| `PlaybackSpeed` | HOOKED |
| `PostDownload` | HOOKED |
| `ProfileDownload` | HOOKED |
| `ProfileFollowsYou` | HOOKED |
| `ReadReceiptChats` | HOOKED |
| `ReelDownload` | HOOKED |
| `RemoveBuildExpiredPopup` | HOOKED |
| `RemoveEmptyBottomSpace` | HOOKED |
| `RemoveMetaAI` | HOOKED |
| `ResumeReels` | HOOKED |
| `SaveInstants` | HOOKED |
| `SavedOnProfile` | HOOKED |
| `SpoofLastSeen` | SILENT |
| `SpoofLocation` | SILENT |
| `StoryDownload` | HOOKED |
| `StoryInfo` | HOOKED |
| `StoryLinks` | HOOKED |
| `StoryMentions` | HOOKED |
| `StoryViewerSearch` | HOOKED |
| `UploadInstants` | HOOKED |
| `VoiceDownload` | HOOKED |
| `airplaneMode` | HOOKED |
| `disableSwipeToCamera` | HOOKED |
| `fixNotificationRegistration` | SILENT |
| `hideOnboardingPrompts` | HOOKED |
| `hideStoriesTray` | SILENT |
| `highResolutionImages` | HOOKED |
| `reelsAutoScroll` | HOOKED |
| `reelsLockScroll` | HOOKED |
| `unlimitedAccounts` | HOOKED |

## OK — HdrBoostControl

`io.github.somilkhan.instaeclipse2.mods.catalog.HdrBoostControl.register((android.app.Application) param.thisObject)` (102 ms)

Log:
```
   [HdrBoostControl.register:64] (InstaEclipse | HdrBoost): framework-only; inactive below Android 15 (API 35), device has 0
```

## OK — CommentKeyboardControl

`io.github.somilkhan.instaeclipse2.mods.catalog.CommentKeyboardControl.register((android.app.Application) param.thisObject)` (71 ms)

Hooked (2):
- `android.app.Activity#dispatchTouchEvent(android.view.MotionEvent)boolean`
- `android.app.Dialog#dispatchTouchEvent(android.view.MotionEvent)boolean`

Log:
```
   [CommentKeyboardControl.register:80] (InstaEclipse | CommentKeyboard): ✅ watching comment field focus
```

## OK — StartupTabHook

`new io.github.somilkhan.instaeclipse2.mods.ui.StartupTabHook().install(hostClassLoader)` (57 ms)

Hooked (4):
- `android.app.Instrumentation#callActivityOnCreate(android.app.Activity,android.os.Bundle,android.os.PersistableBundle)void`
- `android.app.Instrumentation#callActivityOnCreate(android.app.Activity,android.os.Bundle)void`
- `android.content.Intent#getBooleanExtra(java.lang.String,boolean)boolean`
- `android.app.Instrumentation#callActivityOnResume(android.app.Activity)void`

Log:
```
   [StartupTabHook.install:113] (InstaEclipse | StartupTab): ✅ hooked Instrumentation.callActivityOnCreate x2
```

## OK — LikeAnimationHook

`new io.github.somilkhan.instaeclipse2.mods.piko.LikeAnimationHook().install()` (102 ms)

Hooked (2):
- `com.instagram.api.schemas.XDTUserActivationMetadataImpl#<init>(X.04Pm,java.lang.Boolean,java.lang.Boolean,java.lang.Boolean,java.lang.Boolean,java.lang.Boolean)`
- `com.instagram.ui.mediaactions.LikeActionView#A00(com.instagram.common.session.UserSession,X.0AGv)void`

Log:
```
   [LikeAnimationHook.installMetadata:139] (InstaEclipse | LikeAnimation): ✅ Hooked activation metadata (1 ctor, 26 animations)
   [LikeAnimationHook.installView:261] (InstaEclipse | LikeAnimation): ✅ Hooked LikeActionView.A00 (26 animations, mapper found)
```

## OK — CopyProfileUsernameHook

`new io.github.somilkhan.instaeclipse2.mods.ui.CopyProfileUsernameHook().install(hostClassLoader)` (68 ms)

Hooked (1):
- `androidx.fragment.app.Fragment#onResume()void`

Log:
```
   [CopyProfileUsernameHook.install:49] (IE|CopyUsername) profile resume hook installed
```

## OK — ConfirmFollowHook

`new io.github.somilkhan.instaeclipse2.mods.ui.ConfirmFollowHook().install(hostClassLoader)` (68 ms)

Hooked (1):
- `android.view.View#performClick()boolean`

Log:
```
   [ConfirmFollowHook.install:64] (IE|ConfirmFollow) performClick hook installed
```

## NO-HOOK — FeedVideoDownloadHook

`new FeedVideoDownloadHook().install(lpparam.classLoader)` (108 ms)

Log:
```
   [FeedVideoDownloadHook.install:172] (IE|DL) image url method=A0Q (ExtendedImageUrl)
   [FeedVideoDownloadHook.install:191] (IE|DL) media model: mutable=false liveTree=false listCandidates=0
```

## OK — FeedVideoDownloadHook.videoUrlCapture

`FeedVideoDownloadHook.installVideoUrlCaptureHook(dexKitBridge, lpparam.classLoader)` (3405 ms)

Hooked (2):
- `com.instagram.api.schemas.ImmutablePandoVideoVersion#getUrl()java.lang.String`
- `com.instagram.api.schemas.VideoVersion#getUrl()java.lang.String`

Log:
```
   [SelectedMediaAdapter.install:63] (IE|MediaAdapter) resolved properties=13 manifest=true direct=true story=true hashed=true
   [FeedVideoDownloadHook.discoverDynamicMediaModel:1310] (IE|DL|DexKit) dynamic media dict=X.09AK
   [FeedVideoDownloadHook.resolveVideoVersionsGetters:1366] (IE|DL|DexKit) video_versions getters=1
   [FeedVideoDownloadHook.resolveCarouselGetter:1411] (IE|DL|DexKit) carousel getter=com.instagram.feed.media.Media.A8U
   [FeedVideoDownloadHook.resolveDashManifestGetter:1484] (IE|DL|DexKit) dash manifest getter=com.instagram.feed.media.Media.A89
   [FeedVideoDownloadHook.resolveHasAudioGetter:1438] (IE|DL|DexKit) has_audio getter=A3l
   [FeedVideoDownloadHook.resolveMediaGetter:1712] (IE|DL|DexKit) music_metadata getter=A29
   [FeedVideoDownloadHook.resolveMediaGetter:1712] (IE|DL|DexKit) clips_metadata getter=A2y
   [FeedVideoDownloadHook.resolveIsVideoMethod:1854] (IE|DL|DexKit) isVideo: no Media ()Z getter (457+ layout), using video_versions presence
   [FeedVideoDownloadHook.installVideoUrlCaptureHook:1236] (IE|DL|DexKit) VideoVersionIntf implementors found: 2
   [FeedVideoDownloadHook.installVideoUrlCaptureHook:1252] (IE|DL|DexKit) ✅ Hooked getUrl() on com.instagram.api.schemas.ImmutablePandoVideoVersion
   [FeedVideoDownloadHook.installVideoUrlCaptureHook:1252] (IE|DL|DexKit) ✅ Hooked getUrl() on com.instagram.api.schemas.VideoVersion
   [FeedVideoDownloadHook.resolveUsernameGetter:1905] (IE|DL|Username) userClass=com.instagram.user.model.User
   [FeedVideoDownloadHook.resolveUsernameGetter:1946] (IE|DL|Username) userUsernameGetter=A7i (excluded 0 full_name getter(s))
   [FeedVideoDownloadHook.resolveMediaAuthorGetter:1994] (IE|DL|Username) ✅ mediaAuthorGetter (Media."user"): A3M
   [FeedVideoDownloadHook.resolveDictUserGetter:2079] (IE|DL|Username) dictUserGetter: no dict author getter (446+ layout), using Media.A3M
```

## OK — PostDownloadContextMenuHook

`new PostDownloadContextMenuHook().install(dexKitBridge, lpparam.classLoader)` (922 ms)

Hooked (5):
- `X.0diz#A00(X.03bC,com.instagram.feed.media.mediaoption.MediaOption$Option,X.0diz,X.0VWq,java.lang.CharSequence,java.util.ArrayList,boolean)void`
- `X.0Ckv#A0g(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0Ckv#A0h(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0Mgn#A09(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0cnG#A01(boolean)java.util.List`

Log:
```
   [PostDownloadContextMenuHook.installAddButtonHook:370] (IE|Post) ✅ Post menu inject hook installed
   [PostDownloadContextMenuHook.resolveReelClickDispatcher:419] (IE|Post) selected Reel dispatcher bound=false
   [PostDownloadContextMenuHook.installAllowlistPatchHook:578] (IE|Post) ✅ Allowlist patch hooked: X.0cnG.A01
```

## OK — StoryDownloadHook

`new StoryDownloadHook().install(dexKitBridge, lpparam.classLoader)` (1149 ms)

Hooked (14):
- `X.0NnR#A0x(X.00I2,X.0NnR,X.0BT1,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0y(X.0NnR)java.lang.CharSequence[]`
- `X.0NnR#A0z(X.0NnR,boolean)java.lang.CharSequence[]`
- `X.0NnR#A09(X.0NnR)java.util.ArrayList`
- `X.0NnR#A0A(X.0NnR,boolean)java.util.ArrayList`
- `X.0NnR#A0I(android.content.Context,X.0Zwh,com.instagram.model.reels.ReelItem,X.0NnR,X.067w)void`
- `X.0NnR#A0J(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Ody,X.0Odz,X.0Oeb,X.0Oec,X.0Oef,X.0NnR,X.068N,X.067u,X.068u,X.068F,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0L(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Oeb,X.0Oef,X.0NnR,X.068o,X.067u,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0M(android.content.DialogInterface$OnDismissListener,X.09rh,X.0Oeb,X.0Wtj,X.0Oee,X.0NnR,X.068u,X.068q,X.067w,X.068t,java.lang.CharSequence)void`
- `X.0NnR#A0h(java.util.List)void`
- `X.0NnR#A10(android.content.Context,android.content.DialogInterface$OnDismissListener,android.view.View,X.09rh,X.0vnm,X.0Oeb,X.0Wtj,X.0Oee,X.0kLk,X.068u,X.068q,X.067w,X.068t,X.068s)void`
- `X.0O1f#A0H(android.view.View,X.0YmM,com.instagram.model.reels.ReelItem,java.lang.Integer)void`
- `X.0PHJ#A00()java.util.List`
- `instagram.features.stories.fragment.ReelViewerFragment#FS2(com.instagram.model.reels.ReelItem,X.0Ooq)void`

Log:
```
   [StoryDownloadHook.install:199] (IE|Highlight) reel class X.04ot
   [StoryDownloadHook.installButtonInjectorHook:620] (IE|Story) button injector hooked 3 builder(s)
   [StoryDownloadHook.installHighlightButtonInjectorHook:696] (IE|Story) Highlight injector hooked 2 builder(s)
   [StoryDownloadHook.installClickHandlerHook:830] (IE|Story) click handler hooked 6 dispatcher(s)
   [StoryDownloadHook.installHighlightTrayHook:297] (IE|HighlightTray) ✅ X.0O1f legacy=true popup=false loader=false
   [StoryDownloadHook.installStoryCaptureHook:455] (IE|StoryCache) capture hook: 1 method(s)
```

## OK — ReelDownloadHook

`new ReelDownloadHook().install(dexKitBridge, lpparam.classLoader)` (534 ms)

Hooked (5):
- `X.0Ckr#A06(X.0BX4,X.075A,X.0Ckr)java.util.ArrayList`
- `X.071o#A07(X.0ELB,com.instagram.common.session.UserSession)boolean`
- `X.0Ckr#A0B(android.graphics.PointF,android.view.View,android.view.View,X.075A,X.0Ddj,X.0NHx,X.0Ckr)void`
- `X.0Ckr#A0J(com.instagram.feed.media.mediaoption.MediaOption$Option,X.0PHJ)void`
- `X.0Ckr#A0K(com.instagram.feed.media.mediaoption.MediaOption$Option,X.0PHJ)void`

Log:
```
   [ReelDownloadHook.installGateHook:552] (IE|Reel) gate config 36313978552585585 absent (pre-457 gate; 457 uses the sheet row injection)
   [ReelDownloadHook.installGateHook:552] (IE|Reel) gate config 36313978552847731 absent (pre-457 gate; 457 uses the sheet row injection)
   [ReelDownloadHook.installReduceOptionsListPatch:245] (IE|Reel) ✅ Options-list patch hooked: X.0Ckr.A06
   [ReelDownloadHook.install:81] (IE|Reel) string matches=4 candidateClasses=3
   [ReelDownloadHook.installEligibilityGate457:469] (IE|Reel) ✅ 457 eligibility gate: X.071o.A07
   [ReelDownloadHook.installSheetRowInjection:402] (IE|Reel) ✅ sheet row injection: X.0Ckr builders=1 rowAdders=2
```

## OK — instagramUI

`instagramUI.mainActivity(hostClassLoader)` (216 ms)

Hooked (5):
- `com.instagram.base.activity.BaseFragmentActivity#onCreate(android.os.Bundle)void`
- `com.instagram.base.activity.IgFragmentActivity#onResume()void`
- `com.instagram.mainactivity.InstagramMainActivity#BOQ()X.04hD`
- `android.view.View#performLongClick()boolean`
- `com.instagram.modal.ModalActivity#onResume()void`

Log:
```
   [UIHookManager.mainActivity:184] (InstaEclipse): ✅ main onCreate hooked via com.instagram.base.activity.BaseFragmentActivity#onCreate
   [UIHookManager.mainActivity:201] (InstaEclipse): ✅ main onResume hooked via com.instagram.base.activity.IgFragmentActivity#onResume
   [BottomSheetHookUtil.hookMethod:75] (InstaEclipse | BottomSheet): ✅ Hooked: com.instagram.mainactivity.InstagramMainActivity.BOQ
```

## OK — DevOptionsUnlockHook

`new DevOptionsUnlockHook().handleDevOptions(dexKitBridge)` (657 ms)

Hooked (7):
- `X.02go#BNi(long)boolean`
- `X.02lc#BNi(long)boolean`
- `X.02me#BNi(long)boolean`
- `X.07gK#BNi(long)boolean`
- `X.086h#BNi(long)boolean`
- `X.0Ry5#BNi(long)boolean`
- `X.06ka#A00(com.instagram.common.session.UserSession)boolean`

Log:
```
   [EmployeeConfigOverride.install:114] (InstaEclipse | DevOptionsConfig): ✅ hooked 6 MobileConfig getter(s); id learned on first gate call
   [DevOptionsUnlockHook.findAndHookDynamicMethod:81] (InstaEclipse | DevOptionsEnable): 🔍 Discovery Tier 1 (string/table)...
   [DevOptionsUnlockHook.hookExactMethod:248] (InstaEclipse | DevOptionsEnable): hook installed; waiting for enabled gate call: X.06ka.A00
   [DevOptionsUnlockHook.findAndHookDynamicMethod:92] (InstaEclipse | DevOptionsEnable): 🎯 Exact employee gate from X.0Bjs.A00 → X.06ka.A00
```

## OK — GhostDMSeenHook

`new GhostDMSeenHook().handleSeenBlock(dexKitBridge)` (168 ms)

Hooked (1):
- `X.0Atf#A0A(com.instagram.common.session.UserSession,X.02wI,java.lang.String,java.lang.String,java.lang.String)void`

Log:
```
   [GhostDMSeenHook.handleSeenBlock:88] (InstaEclipse | GhostModeSeen): ✅ Hooked: X.0Atf.A0A
```

## OK — GhostDMMarkAsReadHook

`new GhostDMMarkAsReadHook(moduleSourceDir).install(lpparam.classLoader)` (52 ms)

Hooked (1):
- `android.view.View#onAttachedToWindow()void`

## OK — GhostChannelMarkAsReadHook

`new GhostChannelMarkAsReadHook().install(lpparam.classLoader)` (51 ms)

Hooked (1):
- `android.view.View#onAttachedToWindow()void`

## OK — GhostTypingIndicatorHook

`new GhostTypingIndicatorHook().handleTypingBlock(dexKitBridge)` (210 ms)

Hooked (1):
- `X.06Zw#A0S(boolean)void`

Log:
```
   [GhostTypingIndicatorHook.handleTypingBlock:86] (InstaEclipse | TypingBlock): ✅ Hooked (dynamic check): X.06Zw.A0S
```

## OK — GhostScreenshotDetectionHook

`new GhostScreenshotDetectionHook().handleScreenshotBlock(dexKitBridge)` (161 ms)

Hooked (1):
- `X.07WF#GKZ(long)void`

Log:
```
   [GhostScreenshotDetectionHook.handleScreenshotBlock:74] (InstaEclipse | ScreenshotBlock): ✅ Hooked (dynamic check): X.07WF.GKZ
```

## OK — ScreenshotPermissionHook

`new ScreenshotPermissionHook().install(lpparam.classLoader)` (53 ms)

Hooked (2):
- `android.view.Window#setFlags(int,int)void`
- `android.view.Window#addFlags(int)void`

Log:
```
   [ScreenshotPermissionHook.install:47] (InstaEclipse | ScreenshotPermission): ✅ Hooked Window.setFlags + addFlags
```

## OK — GhostViewOnceHook

`new GhostViewOnceHook().handleViewOnceBlock(dexKitBridge)` (185 ms)

Hooked (1):
- `X.05tf#HCv(X.02sx,X.0XoP,X.0ArI)void`

Log:
```
   [GhostViewOnceHook.tryHookViewOnce:77] (InstaEclipse | ViewOnce): ✅ Hooked (endpoint+raven_media): X.05tf.HCv
```

## OK — GhostStorySeenHook

`new GhostStorySeenHook().handleStorySeenBlock(dexKitBridge)` (175 ms)

Hooked (6):
- `X.019u#A0E(java.lang.String,java.lang.Object)void`
- `X.019u#A0F(java.util.Map)void`
- `X.019u#A0R(java.lang.String,java.lang.Object)void`
- `X.02pM#A0K(java.lang.Object)void`
- `X.02pM#A0S(X.02pN)void`
- `X.02pM#A0T(X.02pN)void`

Log:
```
   [GhostStorySeenHook.tryModernBatchBlock:103] (InstaEclipse | StoryBlock): ✅ Hooked 6 sender(s) on store X.02pM (item builder: X.02pN.A06)
```

## OK — KeepUnsentMessagesHook

`new KeepUnsentMessagesHook().install(dexKitBridge, lpparam.classLoader)` (948 ms)

Hooked (7):
- `androidx.fragment.app.Fragment#performResume()void`
- `androidx.fragment.app.Fragment#performPause()void`
- `androidx.fragment.app.Fragment#performDestroyView()void`
- `com.instagram.direct.store.impl.DirectThreadStoreImpl#H20(com.instagram.model.direct.DirectThreadKey,java.lang.String,java.lang.String)void`
- `com.instagram.direct.store.impl.DirectThreadStoreImpl#H21(com.instagram.model.direct.DirectThreadKey,java.lang.String,java.lang.String,boolean)void`
- `androidx.fragment.app.Fragment#onResume()void`
- `androidx.fragment.app.Fragment#onPause()void`

Log:
```
   [CurrentConversation.install:81] (IE|Conversation) lifecycle dispatchers resolved=3
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=anchors candidates=1 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=remove-shape candidates=5 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=remove-invokes candidates=31 matches=25
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=entry-call candidates=25 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=ownership-call candidates=25 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=ownership-definition candidates=1 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=sender-field candidates=4 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=id-getter candidates=2 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=client-getter candidates=3 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=id-lookup candidates=38 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=client-lookup candidates=38 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=store-session candidates=1 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=entry-session candidates=1 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=lookup-lists candidates=2 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=lookup-comparator candidates=2 matches=1
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=comparator-value candidates=1 matches=0
   [UnsentMessageResolver.diagnostic:156] (IE|UnsentBinding-v1) stage=resolved candidates=1 matches=0
   [KeepUnsentMessagesHook.install:93] (IE|KeepUnsent) sender binding=false; optional in-chat binding=false
   [KeepUnsentMessagesHook.resolveEntryClass:395] (IE|KeepUnsent) ✅ thread entry → X.03GI
   [KeepUnsentMessagesHook.hookRemovePrimitive:296] (IE|KeepUnsent) ✅ remove hook → com.instagram.direct.store.impl.DirectThreadStoreImpl.H20 (3-arg)
   [KeepUnsentMessagesHook.hookRemovePrimitive:296] (IE|KeepUnsent) ✅ remove hook → com.instagram.direct.store.impl.DirectThreadStoreImpl.H21 (4-arg)
   [CurrentThreadTracker.install:95] (IE|ThreadTracker) ✅ Fragment onResume/onPause hooked
   [KeepUnsentMessagesHook.hookCurrentThread:135] (IE|KeepUnsent) current-thread tracker hooked 0 method(s)
```

## OK — UnsentThreadButtonHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.UnsentThreadButtonHook().install(lpparam.classLoader)` (54 ms)

Hooked (5):
- `android.app.Activity#onPostResume()void`
- `android.app.Activity#onPause()void`
- `android.app.Activity#onDestroy()void`
- `android.view.View#performLongClick()boolean`
- `android.view.View#performLongClick(float,float)boolean`

Log:
```
   [UnsentThreadButtonHook.install:65] (IE|UnsentBtn) ✅ installed
```

## OK — HideChatsHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.HideChatsHook().install(dexKitBridge, lpparam.classLoader)` (285 ms)

Hooked (3):
- `X.00BN#<init>(android.content.Context,X.04om,com.instagram.common.session.UserSession,com.instagram.direct.store.impl.DirectThreadStoreImpl,com.instagram.direct.store.impl.sqlite.DirectSQLiteDiskIO,X.00B6,java.lang.Object)`
- `com.instagram.direct.store.impl.DirectThreadStoreImpl#A0d(X.00EF,X.0HjN,java.util.Comparator,java.util.List,boolean)java.util.ArrayList`
- `com.instagram.direct.store.impl.DirectThreadStoreImpl#A0e(java.util.List)java.util.ArrayList`

Log:
```
   [HiddenInboxFilter.installRefresh:121] (IE|HideChats) local inbox refresh method resolved
   [HiddenInboxFilter.install:93] (IE|HideChats) inbox methods resolved=2; execution requires a real inbox
```

## OK — CustomFontHook

`new io.github.somilkhan.instaeclipse2.mods.ui.CustomFontHook().install(lpparam.classLoader)` (74 ms)

Hooked (9):
- `android.graphics.Typeface#createFromAsset(android.content.res.AssetManager,java.lang.String)android.graphics.Typeface`
- `android.graphics.Typeface#createFromFile(java.io.File)android.graphics.Typeface`
- `android.graphics.Typeface#createFromFile(java.lang.String)android.graphics.Typeface`
- `android.widget.TextView#setTypeface(android.graphics.Typeface)void`
- `android.widget.TextView#setTypeface(android.graphics.Typeface,int)void`
- `android.graphics.Typeface$Builder#build()android.graphics.Typeface`
- `android.graphics.Typeface$CustomFallbackBuilder#build()android.graphics.Typeface`
- `android.app.Activity#onActivityResult(int,int,android.content.Intent)void`
- `X.00ab#run()void`

Log:
```
   [CustomFontHook.installFontHooks:55] (IE|Font) ✅ installed
   [CustomFontHook.installEmojiWorkerHook:397] (IE|Emoji) ✅ hook installed (emoji2 loader worker x1)
```

## OK — metaAi

`metaAi.install(lpparam.classLoader)` (52 ms)

Hooked (2):
- `android.view.LayoutInflater#inflate(int,android.view.ViewGroup,boolean)android.view.View`
- `android.view.LayoutInflater#inflate(int,android.view.ViewGroup)android.view.View`

Log:
```
   [RemoveMetaAIHook.install:126] (IE|RemoveMetaAI) ✅ installed
```

## OK — metaAi.reels

`metaAi.installReels(dexKitBridge, lpparam.classLoader)` (1775 ms)

Hooked (8):
- `X.0cnG#A01(boolean)java.util.List`
- `X.0Ckr#A06(X.0BX4,X.075A,X.0Ckr)java.util.ArrayList`
- `X.0Ckv#A0h(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0Ckv#A0c(android.content.Context,com.instagram.feed.media.mediaoption.MediaOption$Option,X.0Zwh,X.0Knm)void`
- `X.0Ckr#A0K(com.instagram.feed.media.mediaoption.MediaOption$Option,X.0PHJ)void`
- `X.0Ckv#A09(X.0BX4,com.instagram.feed.media.mediaoption.MediaOption$Option,X.0Zwh,X.0Ckv)void`
- `X.0Ckr#A0J(com.instagram.feed.media.mediaoption.MediaOption$Option,X.0PHJ)void`
- `X.0Ckv#A0d(android.content.Context,com.instagram.feed.media.mediaoption.MediaOption$Option,X.0Zwh,X.0Knm,java.lang.Integer,java.lang.String)void`

Log:
```
   [RemoveMetaAIHook.installReelsCardEligibility:340] (IE|RemoveMetaAI) reels-card eligibility: 0 method(s)
   [RemoveMetaAIHook.installVideoAttribution:376] (IE|RemoveMetaAI) video-attribution: 0 method(s)
   [RemoveMetaAIHook.installReelsOverflowGate:406] (IE|RemoveMetaAI) reels-overflow gate: 0 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) list-GEN_AI_INFO filter: 1 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) arraylist-GEN_AI_INFO filter: 0 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) list-GEN_AI filter: 0 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) arraylist-GEN_AI filter: 0 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) list-CONTENT_DEEP_DIVE filter: 0 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) arraylist-CONTENT_DEEP_DIVE filter: 0 method(s)
   [RemoveMetaAIHook.hookBuilder:489] (IE|RemoveMetaAI) reel-options filter: 1 method(s)
   [RemoveMetaAIHook.installSearchSerpMetaAiHcm:304] (IE|RemoveMetaAI) search-serp-hcm: 0 method(s)
   [RemoveMetaAIHook.hookByMarker:271] (IE|RemoveMetaAI) cdd-should-show: 0 method(s)
   [RemoveMetaAIHook.hookByMarker:271] (IE|RemoveMetaAI) cdd-uistate: 0 method(s)
   [RemoveMetaAIHook.hookByMarker:271] (IE|RemoveMetaAI) cdd-fetch: 0 method(s)
   [RemoveMetaAIHook.hookByMarker:271] (IE|RemoveMetaAI) reel-menu-genai-row: 0 method(s)
   [RemoveMetaAIHook.installSheetRowFilter:185] (IE|RemoveMetaAI) sheet-row filter: 6 method(s)
```

## OK — DisableRepostHook

`new io.github.somilkhan.instaeclipse2.mods.ui.DisableRepostHook().install(dexKitBridge, lpparam.classLoader)` (408 ms)

Hooked (2):
- `X.0Mnv#EF5(android.view.View,X.010B,X.0Gv1,java.lang.String,java.lang.String,java.lang.String,kotlin.jvm.functions.Function0,int)void`
- `X.0Agr#A0R(X.0Ktu,kotlin.jvm.functions.Function1)void`

Log:
```
   [DisableRepostHook.installFeedCommit:156] (IE|Repost) feed postRepost launcher: 1 method(s)
   [DisableRepostHook.install:73] (IE|Repost) ✅ installed: 2 method(s)
```

## OK — LockDirectMessagesHook

`new io.github.somilkhan.instaeclipse2.mods.ui.LockDirectMessagesHook().install(lpparam.classLoader)` (52 ms)

Hooked (1):
- `com.instagram.modal.ModalActivity#onResume()void`

Log:
```
   [LockDirectMessagesHook.install:61] (IE|LockDMs) ✅ installed
```

## OK — HideSuggestedFeedItemsHook

`new HideSuggestedFeedItemsHook().install(dexKitBridge, hostClassLoader)` (566 ms)

Hooked (2):
- `X.02AQ#parseFromJsonParser(X.088A)java.lang.Object`
- `X.02AQ#unsafeParseFromJson(X.088A)java.lang.Object`

Log:
```
   [HideSuggestedFeedItemsHook.resolveHasLikedGetter:168] (InstaEclipse | HideLiked): ✅ has_liked getter com.instagram.feed.media.Media.A3t
   [HideSuggestedFeedItemsHook.install:140] (InstaEclipse | HideSuggested): ✅ Hooked: X.02AQ
```

## OK — AdBlocker

`new AdBlocker().disableSponsoredContent(dexKitBridge, hostClassLoader)` (168 ms)

Hooked (1):
- `X.06jF#A02(X.06jF,X.04Ib,X.05a3)boolean`

Log:
```
   [AdBlocker.disableSponsoredContent:68] (InstaEclipse | AdBlocker): ✅ Hooked (dynamic check, marker='Is ad pod'): X.06jF.A02
```

## OK — TrackingLinkDisable

`new TrackingLinkDisable().disableTrackingLinks(hostClassLoader)` (53 ms)

Hooked (5):
- `android.content.ClipboardManager#setPrimaryClip(android.content.ClipData)void`
- `android.content.Intent#putExtra(java.lang.String,java.lang.String)android.content.Intent`
- `android.content.Intent#putExtra(java.lang.String,java.lang.CharSequence)android.content.Intent`
- `android.content.Intent#createChooser(android.content.Intent,java.lang.CharSequence)android.content.Intent`
- `android.content.Intent#createChooser(android.content.Intent,java.lang.CharSequence,android.content.IntentSender)android.content.Intent`

## OK — ExactTimestampHook

`new io.github.somilkhan.instaeclipse2.mods.misc.ExactTimestampHook().install(dexKitBridge)` (134 ms)

Hooked (1):
- `X.03fs#A08(android.content.res.Resources,X.04TA,X.03fs,java.lang.Integer,double,double,boolean,boolean,boolean,boolean)java.lang.String`

Log:
```
   [ExactTimestampHook.install:84] (InstaEclipse | ExactTime): ✅ Hooked X.03fs.A08
```

## OK — ExpandCaptionsHook

`new io.github.somilkhan.instaeclipse2.mods.feed.ExpandCaptionsHook().install(dexKitBridge)` (206 ms)

Hooked (2):
- `X.02oM#A03(android.content.Context,X.05i1,com.instagram.search.common.analytics.SearchContext,X.02oM,java.lang.String,java.lang.String,boolean)android.text.SpannableStringBuilder`
- `X.05k3#A00(X.02oW,java.lang.CharSequence,java.lang.CharSequence,java.lang.CharSequence,int,boolean)java.lang.CharSequence`

Log:
```
   [ExpandCaptionsHook.install:67] (InstaEclipse | ExpandCaptions): ✅ Hooked X.02oM.A03 → X.05k3.A00
```

## OK — HideCommunityNotesHook

`new io.github.somilkhan.instaeclipse2.mods.feed.HideCommunityNotesHook().install(dexKitBridge, hostClassLoader)` (64 ms)

Hooked (2):
- `com.instagram.api.schemas.ImmutablePandoMediaOverlayPayloadSchema#Cqf()X.02ES`
- `com.instagram.api.schemas.MediaOverlayPayloadSchema#Cqf()X.02ES`

Log:
```
   [HideCommunityNotesHook.install:71] (InstaEclipse | CommunityNotes): ✅ notes getter Cqf hooked on 2 class(es)
```

## OK — ReelsControlsHook

`new io.github.somilkhan.instaeclipse2.mods.extras.ReelsControlsHook().install(dexKitBridge, hostClassLoader)` (886 ms)

Hooked (3):
- `X.0AMH#A09(com.instagram.common.session.UserSession,boolean)boolean`
- `X.0CBZ#E59(int)android.view.View`
- `instagram.features.clips.viewer.ui.ClipsSwipeRefreshLayout#onInterceptTouchEvent(android.view.MotionEvent)boolean`

Log:
```
   [ReelsControlsHook.installAutoScroll:66] (InstaEclipse | Reels): ✅ auto-scroll gate X.0AMH.A09
   [ReelsControlsHook.installScrollLock:97] (InstaEclipse | Reels): ✅ pager X.0CBZ.A0H
```

## OK — AccountLimitHook

`new io.github.somilkhan.instaeclipse2.mods.extras.AccountLimitHook().install(dexKitBridge, hostClassLoader)` (1056 ms)

Hooked (1):
- `X.0BJH#A01(X.08Ji,int)boolean`

Log:
```
   [AccountLimitHook.install:38] (InstaEclipse | UnlimitedAccounts): ✅ hooked X.0BJH.A01
```

## OK — AirplaneModeHook

`new io.github.somilkhan.instaeclipse2.mods.extras.AirplaneModeHook().install(hostClassLoader)` (55 ms)

Hooked (3):
- `com.instagram.realtimeclient.RealtimeClientManager#<init>(android.content.Context,com.instagram.common.session.UserSession,com.instagram.realtimeclient.clientconfig.RealtimeClientConfig,com.instagram.realtimeclient.MainRealtimeEventHandler,X.0GeL)`
- `com.instagram.realtimeclient.RealtimeClientManager#startMqttClient()void`
- `com.instagram.realtimeclient.MainRealtimeEventHandler#onRealtimeEvent(java.lang.String,com.instagram.realtimeclient.RealtimeEvent)void`

Log:
```
   [AirplaneModeHook.install:84] (InstaEclipse | Airplane): ✅ hooked
```

## OK — HighResolutionImageHook

`new io.github.somilkhan.instaeclipse2.mods.extras.HighResolutionImageHook().install(dexKitBridge, hostClassLoader)` (171 ms)

Hooked (1):
- `X.03kB#A02(java.lang.Integer,java.util.List,int)com.instagram.common.typedurl.ImageUrl`

Log:
```
   [HighResolutionImageHook.install:88] (InstaEclipse | HighResImages): ✅ hooked 1 picker(s)
```

## OK — OnboardingPromptHook

`new io.github.somilkhan.instaeclipse2.mods.extras.OnboardingPromptHook().install(dexKitBridge, hostClassLoader)` (166 ms)

Hooked (1):
- `X.0dcp#A09(android.content.Context,com.instagram.bloks.hosting.IgBloksScreenConfig)void`

Log:
```
   [OnboardingPromptHook.install:77] (InstaEclipse | Onboarding): ✅ hooked 1 launcher(s)
```

## NO-HOOK — NotificationRegistrationHook

`new io.github.somilkhan.instaeclipse2.mods.extras.NotificationRegistrationHook().install()` (51 ms)

## OK — SwipeToCameraHook

`new io.github.somilkhan.instaeclipse2.mods.extras.SwipeToCameraHook().install(hostClassLoader)` (53 ms)

Hooked (1):
- `com.instagram.ui.swipenavigation.container.SwipeNavigationContainer#setInternalPosition(com.instagram.ui.swipenavigation.container.PositionConfig)void`

Log:
```
   [SwipeToCameraHook.install:69] (InstaEclipse | SwipeCamera): ✅ hooked
```

## OK — FollowingOnlyFeedHook

`new io.github.somilkhan.instaeclipse2.mods.feed.FollowingOnlyFeedHook().install(dexKitBridge, hostClassLoader)` (165 ms)

Hooked (5):
- `X.03dn#A01(android.content.Context,X.08Ci,X.0TXl,com.instagram.common.session.UserSession,X.03dA,X.02vf)void`
- `X.08Ci#A0L(java.lang.String,java.lang.String)void`
- `X.08Ci#AO3(java.lang.String,java.lang.String)void`
- `X.08Ci#APN(java.lang.String,java.lang.String)void`
- `X.08Ci#APe(java.lang.String,java.lang.String)void`

Log:
```
   [FollowingOnlyFeedHook.install:129] (InstaEclipse | FollowingFeed): ✅ hooked X.03dn.A01 + 4 adders
```

## OK — ProfileFollowsYouHook

`new io.github.somilkhan.instaeclipse2.mods.ui.ProfileFollowsYouHook().install(dexKitBridge, hostClassLoader)` (123 ms)

Hooked (2):
- `com.instagram.profile.fragment.UserDetailFragment#A0m(com.instagram.profile.fragment.UserDetailFragment,boolean)void`
- `androidx.fragment.app.Fragment#onResume()void`

Log:
```
   [ProfileFollowsYouHook.install:103] (InstaEclipse | FollowsYou): ✅ Hooked A0m / followed_by A2K
```

## OK — PlaybackSpeedHook

`new io.github.somilkhan.instaeclipse2.mods.media.PlaybackSpeedHook().install(dexKitBridge, hostClassLoader)` (1243 ms)

Hooked (23):
- `X.06mS#A0O(com.instagram.feed.media.Media,X.0Kel,X.09tm,X.010B,X.0KcA,int,boolean)boolean`
- `X.06n0#Gj0(long,long)void`
- `X.0EqZ#HXv(float)void`
- `X.0Gc6#HXv(float)void`
- `X.0Gc6#<init>(android.content.Context,com.instagram.common.session.UserSession,X.00I2,X.01CE,X.0Msv)`
- `X.0Ixr#HXv(float)void`
- `X.0Ixr#<init>(android.content.Context,com.instagram.common.session.UserSession,X.0Kel,X.0Nmi,X.0GdS,kotlin.jvm.functions.Function1,boolean,boolean)`
- `X.0Izr#HXv(float)void`
- `X.0Izr#<init>(android.content.Context,com.instagram.common.session.UserSession,X.00I2,X.01CE,X.0Msv)`
- `X.0S4O#HXv(float)void`
- `X.0S4O#<init>(android.content.Context,com.instagram.common.session.UserSession,X.0Kel,java.lang.String)`
- `X.06r1#A0D(X.06r1,float,float)void`
- `X.06r1#A02(X.06r1)void`
- `X.0HbX#A00(X.0Bb9,long,boolean)boolean`
- `android.app.Activity#dispatchTouchEvent(android.view.MotionEvent)boolean`
- `android.widget.TextView#setText(java.lang.CharSequence,android.widget.TextView$BufferType)void`
- `android.text.StaticLayout$Builder#obtain(java.lang.CharSequence,int,int,android.text.TextPaint,int)android.text.StaticLayout$Builder`
- `android.text.BoringLayout#make(java.lang.CharSequence,android.text.TextPaint,int,android.text.Layout$Alignment,float,float,android.text.BoringLayout$Metrics,boolean,android.text.TextUtils$TruncateAt,int)android.text.BoringLayout`
- `android.text.BoringLayout#make(java.lang.CharSequence,android.text.TextPaint,int,android.text.Layout$Alignment,float,float,android.text.BoringLayout$Metrics,boolean)android.text.BoringLayout`
- `android.text.BoringLayout#make(java.lang.CharSequence,android.text.TextPaint,int,android.text.Layout$Alignment,android.text.BoringLayout$Metrics,boolean,android.text.TextUtils$TruncateAt,int,boolean)android.text.BoringLayout`
- `android.text.BoringLayout#replaceOrMake(java.lang.CharSequence,android.text.TextPaint,int,android.text.Layout$Alignment,float,float,android.text.BoringLayout$Metrics,boolean)android.text.BoringLayout`
- `android.text.BoringLayout#replaceOrMake(java.lang.CharSequence,android.text.TextPaint,int,android.text.Layout$Alignment,android.text.BoringLayout$Metrics,boolean,android.text.TextUtils$TruncateAt,int,boolean)android.text.BoringLayout`
- `android.text.BoringLayout#replaceOrMake(java.lang.CharSequence,android.text.TextPaint,int,android.text.Layout$Alignment,float,float,android.text.BoringLayout$Metrics,boolean,android.text.TextUtils$TruncateAt,int)android.text.BoringLayout`

Log:
```
   [PlaybackSpeedHook.installFeed:511] (InstaEclipse | PlaybackSpeed): story/reel speed methods: 5
   [PlaybackSpeedHook.installFeed:512] (InstaEclipse | PlaybackSpeed): ✅ feed player X.06mS.A0O, started-cb X.06n0.Gj0, setters 1
   [PlaybackSpeedHook.installHero:268] (InstaEclipse | PlaybackSpeed): ✅ hero X.06r1.A0D, prepare A02
   [PlaybackSpeedHook.installReelScrubber:771] (InstaEclipse | PlaybackSpeed): ✅ reel scrubber gate X.0HbX.A00
   [PlaybackSpeedHook.installHoldSide:153] (InstaEclipse | PlaybackSpeed): ✅ hold side tracking
```

## OK — HideNotesTrayHook

`new io.github.somilkhan.instaeclipse2.mods.ui.HideNotesTrayHook().install(dexKitBridge)` (209 ms)

Hooked (1):
- `X.0BUT#invoke(java.lang.Object,java.lang.Object,java.lang.Object)java.lang.Object`

Log:
```
   [HideNotesTrayHook.installTaggedTray:112] (InstaEclipse | NotesTray): ✅ tagged tray X.0BUT.invoke
```

## OK — FeedUfiButtonsHook

`new io.github.somilkhan.instaeclipse2.mods.feed.FeedUfiButtonsHook().install(dexKitBridge)` (69 ms)

Hooked (1):
- `X.03Ca#<init>(X.01Dh,com.instagram.common.typedurl.ImageUrl,com.instagram.feed.media.Media,X.010B,X.06EH,X.08VI,X.03Bm,X.024A,X.01z6,X.02z0,X.03By,java.lang.Integer,java.lang.String,int,int,int,int,int,long,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean)`

Log:
```
   [FeedUfiButtonsHook.install:84] (InstaEclipse | FeedUfi): ✅ Hooked 1 constructor(s) of X.03Ca
```

## OK — ProfileHighlightsHook

`new io.github.somilkhan.instaeclipse2.mods.ui.ProfileHighlightsHook().install(dexKitBridge)` (66 ms)

Hooked (1):
- `X.0Bl5#bindView(int,android.view.View,java.lang.Object,java.lang.Object)void`

Log:
```
   [ProfileHighlightsHook.install:69] (InstaEclipse | Highlights): ✅ Hooked X.0Bl5.bindView
```

## OK — HideHiddenRequestsHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.HideHiddenRequestsHook().install()` (51 ms)

Hooked (1):
- `android.view.LayoutInflater#inflate(int,android.view.ViewGroup,boolean)android.view.View`

Log:
```
   [HideHiddenRequestsHook.install:45] (InstaEclipse | HiddenRequests): ✅ Hooked LayoutInflater.inflate
```

## OK — BottomSpaceHook

`new io.github.somilkhan.instaeclipse2.mods.ui.BottomSpaceHook().install(dexKitBridge)` (179 ms)

Hooked (1):
- `X.07rh#A00(android.app.Activity,int,int,int)int`

Log:
```
   [BottomSpaceHook.install:57] (InstaEclipse | BottomSpace): ✅ Hooked X.07rh.A00
```

## OK — FollowButtonsHook.stories

`new io.github.somilkhan.instaeclipse2.mods.piko.FollowButtonsHook().installStories(dexKitBridge)` (284 ms)

Hooked (1):
- `X.0HCo#A0O(java.lang.Object)void`

Log:
```
   [FollowButtonsHook.installStories:97] (InstaEclipse | FollowButtons): ✅ Hooked story component bind X.0HCo.A0O
```

## OK — FollowButtonsHook.reels

`new io.github.somilkhan.instaeclipse2.mods.piko.FollowButtonsHook().installReels()` (51 ms)

Hooked (3):
- `com.instagram.user.follow.FollowButtonBase#<init>(android.content.Context,android.util.AttributeSet)`
- `com.instagram.user.follow.FollowButtonBase#<init>(android.content.Context)`
- `com.instagram.user.follow.FollowButtonBase#<init>(android.content.Context,android.util.AttributeSet,int)`

Log:
```
   [FollowButtonsHook.installReels:197] (InstaEclipse | FollowButtons): ✅ Hooked 3 FollowButtonBase constructors
```

## OK — LoopStoryHook

`new io.github.somilkhan.instaeclipse2.mods.piko.LoopStoryHook().install(dexKitBridge)` (116 ms)

Hooked (2):
- `instagram.features.stories.fragment.ReelViewerFragment#A1h(com.instagram.model.reels.ReelItem)void`
- `instagram.features.stories.fragment.ReelViewerFragment#A1T(com.instagram.model.reels.ReelItem)boolean`

Log:
```
   [LoopStoryHook.install:125] (InstaEclipse | LoopStory): ✅ Hooked A1h / A1T (video seek HCA)
```

## OK — DisappearingSwipeHook

`new io.github.somilkhan.instaeclipse2.mods.piko.DisappearingSwipeHook().install(dexKitBridge)` (1049 ms)

Hooked (2):
- `X.02Ec#A01()void`
- `X.02eX#A07(com.instagram.common.session.UserSession,X.06WK,boolean)boolean`

Log:
```
   [DisappearingSwipeHook.install:112] (InstaEclipse | DisappearingSwipe): ✅ Hooked X.02Ec.A01 gate X.02eX.A07
```

## OK — ChatCallButtonsHook

`new io.github.somilkhan.instaeclipse2.mods.piko.ChatCallButtonsHook().install(dexKitBridge)` (99 ms)

Hooked (1):
- `X.06ZE#A06(android.content.Context,X.08DY,X.06ZE)java.util.ArrayList`

Log:
```
   [ChatCallButtonsHook.install:88] (InstaEclipse | ChatCallButtons): ✅ Hooked X.06ZE.A06
```

## OK — ComposerButtonsHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.ComposerButtonsHook().install(dexKitBridge)` (107 ms)

Hooked (1):
- `X.0JdV#A0B(X.06VJ)boolean`

Log:
```
   [ComposerButtonsHook.install:83] (InstaEclipse | ComposerButtons): ✅ Hooked X.0JdV.A0B
```

## OK — ProfileTabsHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.ProfileTabsHook().install(dexKitBridge)` (163 ms)

Hooked (1):
- `X.0Bqi#A00(com.instagram.user.model.User)java.util.List`

Log:
```
   [ProfileTabsHook.install:49] (InstaEclipse | ProfileTabs): ✅ Hooked X.0Bqi.A00
```

## OK — ProfileNoteBubbleHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.ProfileNoteBubbleHook().install()` (52 ms)

Hooked (1):
- `com.instagram.profile.fragment.UserDetailFragment#onViewCreated(android.view.View,android.os.Bundle)void`

Log:
```
   [ProfileNoteBubbleHook.install:44] (InstaEclipse | ProfileNote): ✅ Hooked com.instagram.profile.fragment.UserDetailFragment.onViewCreated
```

## OK — InterestPromptHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.InterestPromptHook().install(dexKitBridge)` (148 ms)

Hooked (5):
- `com.instagram.feed.media.Media#A2B()X.00dm`
- `X.06tQ#buildRowViewTypes(X.09ot,java.lang.Object,java.lang.Object)void`
- `X.06uO#buildRowViewTypes(X.09ot,java.lang.Object,java.lang.Object)void`
- `X.06uR#buildRowViewTypes(X.09ot,java.lang.Object,java.lang.Object)void`
- `X.012h#A08(X.09ot,java.lang.Object,java.lang.Object,int)void`

Log:
```
   [InterestPromptHook.installRowSkip:119] (InstaEclipse | InterestPrompt): feed rows: 3 binder(s), 1 adder(s), ordinal 7
   [InterestPromptHook.install:70] (InstaEclipse | InterestPrompt): ✅ 5 hook(s)
```

## OK — NoteReshareHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.NoteReshareHook().install(dexKitBridge)` (137 ms)

Hooked (2):
- `com.instagram.feed.media.Media#A3i()java.lang.Boolean`
- `com.instagram.pando.livetree.LiveTreeJNI#getOptionalBooleanValueByHashCode(int)java.lang.Boolean`

Log:
```
   [NoteReshareHook.install:65] (InstaEclipse | NoteReshare): ✅ 2 hook(s)
```

## OK — ActiveTimeHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.ActiveTimeHook().install(dexKitBridge)` (177 ms)

Hooked (1):
- `X.01XN#A04(android.content.res.Resources,java.util.List)java.lang.String`

Log:
```
   [ActiveTimeHook.install:74] (InstaEclipse | ActiveTime): ✅ Hooked X.01XN.A04
```

## OK — FullscreenBarsControl

`new io.github.somilkhan.instaeclipse2.mods.catalog.FullscreenBarsControl().install()` (52 ms)

Hooked (2):
- `androidx.fragment.app.Fragment#onResume()void`
- `androidx.fragment.app.Fragment#onPause()void`

Log:
```
   [FullscreenBarsControl.install:60] (InstaEclipse | Fullscreen): ✅ Hooked Fragment.onResume/onPause
```

## OK — RecentSearchesHook

`new io.github.somilkhan.instaeclipse2.mods.catalog.RecentSearchesHook().install(dexKitBridge)` (267 ms)

Hooked (2):
- `X.0GVW#A00(com.instagram.common.session.UserSession,java.lang.String,java.lang.String,int)void`
- `X.0C1a#A04(java.lang.Object)void`

Log:
```
   [RecentSearchesHook.install:66] (InstaEclipse | RecentSearches): ✅ 2 hook(s)
```

## OK — SplitMediaByType

`io.github.somilkhan.instaeclipse2.mods.media.DownloadPublisher.markReady()` (51 ms)

Log:
```
   [DownloadPublisher.markReady:176] (InstaEclipse | Downloads): ✅ framework-only: sort by type ready
```

## OK — GestureHooks.refresh

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installPullToRefresh()` (53 ms)

Hooked (3):
- `com.instagram.ui.widget.refresh.RefreshableNestedScrollingParent#setSourceIdentifier(java.lang.String)void`
- `com.instagram.ui.widget.refresh.RefreshableNestedScrollingParent#onStartNestedScroll(android.view.View,android.view.View,int)boolean`
- `X.044K#onStartNestedScroll(android.view.View,android.view.View,int)boolean`

Log:
```
   [GestureHooks.installPullToRefresh:84] (InstaEclipse | Gestures): ✅ Hooked pull to refresh (X.044K)
```

## OK — GestureHooks.confirmRefresh

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installConfirmRefresh(dexKitBridge)` (69 ms)

Hooked (3):
- `com.instagram.ui.widget.refresh.RefreshableNestedScrollingParent#A01()void`
- `com.instagram.ui.widget.refresh.RefreshableNestedScrollingParent#setRefreshing(boolean)void`
- `X.044K#A02(float)void`

Log:
```
   [GestureHooks.installConfirmRefresh:179] (InstaEclipse | Gestures): ✅ confirm refresh: 3 hook(s)
```

## OK — GestureHooks.swipe

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installSwipeNavigation()` (54 ms)

Hooked (2):
- `androidx.recyclerview.widget.RecyclerView#onInterceptTouchEvent(android.view.MotionEvent)boolean`
- `androidx.recyclerview.widget.RecyclerView#onTouchEvent(android.view.MotionEvent)boolean`

Log:
```
   [GestureHooks.installSwipeNavigation:222] (InstaEclipse | Gestures): ✅ Hooked swipe navigation
```

## OK — GestureHooks.home

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installHomeTab(dexKitBridge)` (1233 ms)

Hooked (2):
- `X.06HA#A0h(X.0WzR)void`
- `X.06HA#onBackPressed()boolean`

Log:
```
   [GestureHooks.installHomeTab:262] (InstaEclipse | Gestures): ✅ Hooked home re-tap X.06HA.A0h
   [GestureHooks.installHomeTab:288] (InstaEclipse | Gestures): ✅ Hooked home back
```

## OK — GestureHooks.pinch

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installPinchZoom(dexKitBridge)` (66 ms)

Hooked (1):
- `X.03e2#onScaleBegin(android.view.ScaleGestureDetector)boolean`

Log:
```
   [GestureHooks.installPinchZoom:343] (InstaEclipse | Gestures): ✅ Hooked pinch zoom X.03e2
```

## OK — GestureHooks.peek

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installLongPressPreview(dexKitBridge)` (161 ms)

Hooked (2):
- `X.06E4#Gam(android.view.MotionEvent,android.view.View,X.0C1q,java.lang.String,int)boolean`
- `X.0Bsj#Gam(android.view.MotionEvent,android.view.View,X.0C1q,java.lang.String,int)boolean`

Log:
```
   [GestureHooks.installLongPressPreview:380] (InstaEclipse | Gestures): ✅ Hooked 2 long-press preview handlers
```

## OK — GestureHooks.storyReply

`new io.github.somilkhan.instaeclipse2.mods.catalog.GestureHooks().installStorySwipeReply(dexKitBridge)` (99 ms)

Hooked (2):
- `X.067p#GX0(android.view.MotionEvent,android.view.MotionEvent,java.lang.Object,float,float,boolean)boolean`
- `X.067p#Gmb(java.lang.Integer)void`

Log:
```
   [GestureHooks.installStorySwipeReply:441] (InstaEclipse | Gestures): ✅ Hooked story swipe reply (X.067p.GX0 → Gmb)
```

## OK — StoryTrayFilterHook

`new io.github.somilkhan.instaeclipse2.mods.piko.StoryTrayFilterHook().install(dexKitBridge)` (176 ms)

Hooked (1):
- `X.04ol#A0G(X.00LV,com.instagram.user.model.User,X.04op,X.04ol,java.lang.String,java.util.List,java.util.List,boolean,boolean)void`

Log:
```
   [StoryTrayFilterHook.install:91] (InstaEclipse | StoryFilter): ✅ Hooked X.04ol.A0G (type getter pando, user getter E0x)
```

## OK — StoryRingSizeHook

`new io.github.somilkhan.instaeclipse2.mods.piko.StoryRingSizeHook().install(dexKitBridge)` (73 ms)

Hooked (2):
- `X.07gH#<init>(android.content.Context,com.instagram.common.session.UserSession,java.lang.Integer,float,int,int,int,int,boolean)`
- `X.07qw#A06(android.content.Context,float)float`

Log:
```
   [StoryRingSizeHook.install:102] (InstaEclipse | StoryRingSize): ✅ Hooked X.07gH.<init> via X.07qw.A06 = 100dp
```

## OK — ResumeReelsHook

`new io.github.somilkhan.instaeclipse2.mods.piko.ResumeReelsHook().install(dexKitBridge)` (171 ms)

Hooked (2):
- `X.08v5#GoT(java.lang.String)int`
- `X.08v5#Gs4(X.06hE,X.075A,X.0Ddj,X.06m0,X.0Npa,float,int,int,boolean,boolean,boolean,boolean)boolean`

Log:
```
   [ResumeReelsHook.install:108] (InstaEclipse | ResumeReels): ✅ Hooked X.08v5.GoT / Gs4
```

## OK — MarkReadAfterReplyHook

`new io.github.somilkhan.instaeclipse2.mods.piko.MarkReadAfterReplyHook().install(dexKitBridge)` (396 ms)

Hooked (1):
- `X.03SS#FzX(X.02sx,X.0ArI)void`

Log:
```
   [MarkReadAfterReplyHook.install:84] (InstaEclipse | MarkReadAfterReply): ✅ Hooked X.03SS.FzX for X.0AvD
```

## PARTIAL — VoiceMessageDownloadHook

`new io.github.somilkhan.instaeclipse2.mods.media.VoiceMessageDownloadHook().install(dexKitBridge, hostClassLoader)` (675 ms)

Hooked (6):
- `X.0QCO#A00(X.0QCO,java.lang.String,java.lang.String,boolean)X.02wO`
- `com.instagram.direct.messagethread.messageactions.model.MessageActionsViewModel#A00(android.content.Context,android.graphics.PointF,android.graphics.Rect,com.instagram.aistudio.logging.AiStudioLoggingData,com.instagram.common.session.UserSession,X.02xK,com.instagram.model.direct.messageid.MessageIdentifier,java.lang.Integer,java.lang.Integer,java.lang.Long,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.util.List,java.util.List,java.util.List,int,int,long,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean,boolean)com.instagram.direct.messagethread.messageactions.model.MessageActionsViewModel`
- `X.0ecS#A08(android.app.Activity,android.view.View,com.instagram.common.session.UserSession,X.0mwp,X.0GfQ,X.0mo3,X.0muc,X.0mo5,X.0muw,X.0msr,X.0mvj,X.0moC,X.0moO,X.0GhL,X.0mp2,X.0Hav,X.0mph,X.0mpo,X.0mpp,X.0Gzs,X.0mpq,X.0mps,X.0mpt,X.0mpu,X.0mfm,X.0mui,X.0mpx,X.0muy,X.0Haw,X.0GlL,X.0Gzw,X.0GlN,X.0muk,X.0W1H,X.0aHO,X.02wO,com.instagram.model.direct.DirectThreadKey,X.02xK,com.instagram.model.direct.messageid.MessageIdentifier,X.0aiX,X.07GY,X.07GY,X.07GY,X.07GY,X.07GY,X.0ais,X.0gmh,X.0gmh,X.0gmh,X.0gmh,X.0gmh,X.0gmh,X.0atW,X.07GK,X.07GK,X.0aur,java.lang.String,java.lang.String,java.lang.String,java.util.List,kotlin.jvm.functions.Function0,int,long)void`
- `X.0fm5#A02(com.instagram.direct.messagethread.interaction.longpressaction.LongPressActionData,X.0fm5,java.lang.String)void`
- `X.0ZlE#EAl(X.0aHO,java.lang.String)void`
- `X.0go7#EAl(X.0aHO,java.lang.String)void`

Log:
```
!! [VoiceMessageDownloadHook.install:383] (IE|VoiceDL) ⚠️ compose rows: java.lang.reflect.InvocationTargetException / java.lang.UnsupportedOperationException: hook-verify stub: Instagram code does not run on the host JVM
!! [VoiceMessageDownloadHook.install:385] (IE|VoiceDL) compose row hooks=0 (label field not found)
   [VoiceMessageDownloadHook.install:387] (IE|VoiceDL) ✅ lookups=1 factories=1 dispatchers=4 mapper=true message=X.02wO
!! [VoiceMessageDownloadHook.install:397] (IE|VoiceDL) ⚠️ translate row unavailable: factories=1 labelField=false
   [BulkUnsend.install:142] (IE|BulkUnsend) ✅ unsend=X.07Hp.A0I ref=X.0ZMF
```

## OK — EditHistoryHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.EditHistoryHook().install(dexKitBridge, hostClassLoader)` (296 ms)

Hooked (2):
- `X.02wO#A19(com.instagram.common.session.UserSession,X.02wO,X.02yO)void`
- `X.02wO#A11()java.util.List`

Log:
```
   [EditHistoryHook.install:149] (IE|EditHistory) ✅ merge A19, history getter A11
```

## NO-HOOK — JumpToFirstMessageHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.JumpToFirstMessageHook().install()` (53 ms)

Log:
```
   [JumpToFirstMessageHook.install:51] (IE|JumpFirst) ✅ installed
```

## NO-HOOK — ReadReceiptChatHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.ReadReceiptChatHook().install(hostClassLoader)` (53 ms)

Log:
```
   [ReadReceiptChatHook.install:51] (IE|ReadReceiptChat) ✅ installed
```

## OK — StoryViewerSearchHook

`new io.github.somilkhan.instaeclipse2.mods.ui.StoryViewerSearchHook().install(dexKitBridge, hostClassLoader)` (298 ms)

Hooked (1):
- `X.0TVX#A07(java.util.List,boolean,boolean,boolean)void`

Log:
```
   [StoryViewerSearchHook.install:105] (IE|ViewerSearch) ✅ adapter X.0TVX.A07 rebuild=A14
```

## OK — CommentSearchHook

`new io.github.somilkhan.instaeclipse2.mods.misc.CommentSearchHook().install(dexKitBridge, hostClassLoader)` (481 ms)

Hooked (2):
- `com.instagram.comments.mvvm.viewmodel.CommentListViewModel#A07(X.0Cwz,X.0Cwy,X.0Cwy,X.0Cxi,X.0D3l,X.0DBq,X.0DBr,X.0Cvj,X.0Cwv,X.0D7l,com.instagram.comments.mvvm.viewmodel.CommentListViewModel,X.0Nxz,X.0DBs,X.0Gom,boolean,boolean,boolean)X.0ejk`
- `X.0M5A#onViewCreated(android.view.View,android.os.Bundle)void`

Log:
```
   [CommentSearchHook.install:131] (IE|CommentSearch) comment json: serializer=true factory=true
   [CommentSearchHook.install:152] (IE|CommentSearch) ✅ vm com.instagram.comments.mvvm.viewmodel.CommentListViewModel builders=1 fragments=1
```

## OK — ChatExportHook

`new io.github.somilkhan.instaeclipse2.mods.ghost.ChatExportHook().install(dexKitBridge, hostClassLoader)` (352 ms)

Hooked (1):
- `X.03GI#<init>(com.instagram.common.session.UserSession,X.02yB,java.util.List)`

Log:
```
   [ChatExportHook.install:125] (IE|ChatExport) ✅ store X.03GI messages=true serializer=true factory=X.02az
```

## OK — FollowListExportHook

`new io.github.somilkhan.instaeclipse2.mods.misc.FollowListExportHook().install(dexKitBridge, hostClassLoader)` (384 ms)

Hooked (1):
- `X.0T5x#onViewCreated(android.view.View,android.os.Bundle)void`

Log:
```
   [FollowListExportHook.findPager:233] (IE|FollowExport) pager=X.0CqI loadMore=AXk
   [FollowListExportHook.install:107] (IE|FollowExport) ✅ X.0T5x fullName=true
```

## OK — LikeUndoHook

`new io.github.somilkhan.instaeclipse2.mods.misc.LikeUndoHook().install(dexKitBridge)` (338 ms)

Hooked (1):
- `X.0Sm8#A03(android.content.Context,X.09rh,com.instagram.common.session.UserSession,X.0Whp,com.instagram.feed.media.Media,X.01Yz,com.instagram.search.common.analytics.SearchContext,java.lang.Double,java.lang.Integer,java.lang.Integer,java.lang.Integer,java.lang.Integer,java.lang.Integer,java.lang.Long,java.lang.Long,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.lang.String,java.util.Map,boolean)void`

Log:
```
   [LikeUndoHook.install:130] (InstaEclipse | LikeUndo): ✅ Hooked X.0Sm8.A03
```

## OK — ShareSheetCleanupHook

`new io.github.somilkhan.instaeclipse2.mods.ui.ShareSheetCleanupHook().install(hostClassLoader)` (56 ms)

Hooked (2):
- `instagram.features.direct.fragment.sharesheet.DirectShareSheetFragment#onViewCreated(android.view.View,android.os.Bundle)void`
- `android.view.LayoutInflater#inflate(int,android.view.ViewGroup,boolean)android.view.View`

Log:
```
   [ShareSheetCleanupHook.install:99] (IE|ShareSheet) ✅ installed (2 hooks)
```

## NO-HOOK — ExternalBrowserHook

`new io.github.somilkhan.instaeclipse2.mods.misc.ExternalBrowserHook().install()` (53 ms)

Log:
```
   [ExternalBrowserHook.install:44] (IE|ExtBrowser) ✅ hooked execStartActivity x0
```

## OK — DisableStoryFlippingHook

`new DisableStoryFlippingHook().handleStoryFlippingDisable(dexKitBridge)` (76 ms)

Hooked (1):
- `instagram.features.stories.fragment.ReelViewerFragment#A1h(com.instagram.model.reels.ReelItem)void`

Log:
```
   [DisableStoryFlippingHook.findAndHookMethod:107] (InstaEclipse | StoryFlipping): ✅ Hooked (dynamic check): instagram.features.stories.fragment.ReelViewerFragment.A1h
```

## OK — StoryMentionHook

`new StoryMentionHook().install(dexKitBridge, lpparam.classLoader)` (570 ms)

Hooked (9):
- `X.0NnR#A0x(X.00I2,X.0NnR,X.0BT1,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0y(X.0NnR)java.lang.CharSequence[]`
- `X.0NnR#A0z(X.0NnR,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0I(android.content.Context,X.0Zwh,com.instagram.model.reels.ReelItem,X.0NnR,X.067w)void`
- `X.0NnR#A0J(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Ody,X.0Odz,X.0Oeb,X.0Oec,X.0Oef,X.0NnR,X.068N,X.067u,X.068u,X.068F,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0L(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Oeb,X.0Oef,X.0NnR,X.068o,X.067u,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0M(android.content.DialogInterface$OnDismissListener,X.09rh,X.0Oeb,X.0Wtj,X.0Oee,X.0NnR,X.068u,X.068q,X.067w,X.068t,java.lang.CharSequence)void`
- `X.0NnR#A0h(java.util.List)void`
- `X.0NnR#A10(android.content.Context,android.content.DialogInterface$OnDismissListener,android.view.View,X.09rh,X.0vnm,X.0Oeb,X.0Wtj,X.0Oee,X.0kLk,X.068u,X.068q,X.067w,X.068t,X.068s)void`

Log:
```
   [StoryMentionHook.resolveMentionPipeline:165] (IE|Mention) ✅ pipeline resolved: A9B -> A0E
   [StoryMentionHook.installButtonHook:245] (IE|Mention) ✅ button hook installed on 3 builder(s)
   [StoryMentionHook.installClickHook:300] (IE|Mention) ✅ click hook installed
```

## OK — StoryLinksHook

`new io.github.somilkhan.instaeclipse2.mods.misc.StoryLinksHook().install(dexKitBridge, lpparam.classLoader)` (365 ms)

Hooked (9):
- `X.0NnR#A0x(X.00I2,X.0NnR,X.0BT1,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0y(X.0NnR)java.lang.CharSequence[]`
- `X.0NnR#A0z(X.0NnR,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0I(android.content.Context,X.0Zwh,com.instagram.model.reels.ReelItem,X.0NnR,X.067w)void`
- `X.0NnR#A0J(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Ody,X.0Odz,X.0Oeb,X.0Oec,X.0Oef,X.0NnR,X.068N,X.067u,X.068u,X.068F,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0L(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Oeb,X.0Oef,X.0NnR,X.068o,X.067u,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0M(android.content.DialogInterface$OnDismissListener,X.09rh,X.0Oeb,X.0Wtj,X.0Oee,X.0NnR,X.068u,X.068q,X.067w,X.068t,java.lang.CharSequence)void`
- `X.0NnR#A0h(java.util.List)void`
- `X.0NnR#A10(android.content.Context,android.content.DialogInterface$OnDismissListener,android.view.View,X.09rh,X.0vnm,X.0Oeb,X.0Wtj,X.0Oee,X.0kLk,X.068u,X.068q,X.067w,X.068t,X.068s)void`

Log:
```
   [StoryLinksHook.installButtonHook:155] (IE|StoryLinks) ✅ button hook on 3 builder(s)
   [StoryLinksHook.installClickHook:201] (IE|StoryLinks) ✅ click hook installed
```

## OK — StoryInfoHook

`new io.github.somilkhan.instaeclipse2.mods.misc.StoryInfoHook().install(dexKitBridge, lpparam.classLoader)` (1553 ms)

Hooked (9):
- `X.0NnR#A0x(X.00I2,X.0NnR,X.0BT1,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0y(X.0NnR)java.lang.CharSequence[]`
- `X.0NnR#A0z(X.0NnR,boolean)java.lang.CharSequence[]`
- `X.0NnR#A0I(android.content.Context,X.0Zwh,com.instagram.model.reels.ReelItem,X.0NnR,X.067w)void`
- `X.0NnR#A0J(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Ody,X.0Odz,X.0Oeb,X.0Oec,X.0Oef,X.0NnR,X.068N,X.067u,X.068u,X.068F,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0L(android.content.DialogInterface$OnDismissListener,X.09rh,X.0WiA,X.0Oeb,X.0Oef,X.0NnR,X.068o,X.067u,X.067w,java.lang.CharSequence)void`
- `X.0NnR#A0M(android.content.DialogInterface$OnDismissListener,X.09rh,X.0Oeb,X.0Wtj,X.0Oee,X.0NnR,X.068u,X.068q,X.067w,X.068t,java.lang.CharSequence)void`
- `X.0NnR#A0h(java.util.List)void`
- `X.0NnR#A10(android.content.Context,android.content.DialogInterface$OnDismissListener,android.view.View,X.09rh,X.0vnm,X.0Oeb,X.0Wtj,X.0Oee,X.0kLk,X.068u,X.068q,X.067w,X.068t,X.068s)void`

Log:
```
   [StoryInfoHook.install:89] (IE|StoryInfo) getters: [taken_at, expiring_at, story_edited_at, is_story_edited, music_metadata, story_music_stickers, story_music_lyric_stickers, clips_metadata, story_locations, story_hashtags, reshared_story_media_author, story_feed_media, story_app_attribution, accessibility_caption, original_width, original_height, has_audio, story_countdowns, story_questions, story_mention_request_info, story_quizs, story_polls, story_sliders, story_prompts, sponsor_tags, is_paid_partnership, coauthor_producers]
   [StoryInfoHook.installButtonHook:187] (IE|StoryInfo) ✅ button hook on 3 builder(s)
   [StoryInfoHook.installClickHook:240] (IE|StoryInfo) ✅ click hook installed
```

## OK — CommentCopyHook

`new CommentCopyHook().install(dexKitBridge, lpparam.classLoader)` (263 ms)

Hooked (4):
- `X.0M5A#onViewCreated(android.view.View,android.os.Bundle)void`
- `android.app.Activity#onResume()void`
- `android.app.Activity#onDestroy()void`
- `com.instagram.comments.mvvm.viewmodel.CommentListViewModel#GP6(java.lang.String,java.lang.String,float,boolean)void`

Log:
```
   [CommentCopyHook.findAndHookNew:200] (InstaEclipse | CopyComment): ✅ Hooked com.instagram.comments.mvvm.viewmodel.CommentListViewModel.GP6 (resolver=X.0DCn.A01)
```

## OK — CaptionCopyContextMenuHook

`new CaptionCopyContextMenuHook().install(dexKitBridge, lpparam.classLoader)` (1239 ms)

Hooked (11):
- `android.app.Activity#onResume()void`
- `android.app.Activity#onDestroy()void`
- `X.0diz#A00(X.03bC,com.instagram.feed.media.mediaoption.MediaOption$Option,X.0diz,X.0VWq,java.lang.CharSequence,java.util.ArrayList,boolean)void`
- `X.0Ckv#A0g(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0Ckv#A0h(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0Mgn#A09(com.instagram.feed.media.mediaoption.MediaOption$Option)void`
- `X.0cnG#A01(boolean)java.util.List`
- `X.0Ckr#A06(X.0BX4,X.075A,X.0Ckr)java.util.ArrayList`
- `X.0Ckw#A01(com.instagram.common.session.UserSession,com.instagram.feed.media.mediaoption.MediaOption$Option,boolean)int`
- `X.0Zwh#A00(android.content.Context,android.view.View$OnClickListener,android.view.View$OnClickListener,X.0RNw,X.0kyJ,java.lang.Integer,java.lang.String,java.lang.String,java.lang.String,float,boolean)void`
- `X.0Zwh#A01(android.content.Context,android.view.View$OnClickListener,android.view.View$OnClickListener,java.lang.String,java.lang.String,float,int,int,boolean,boolean,boolean,boolean,boolean)void`

Log:
```
   [CaptionCopyContextMenuHook.resolveCaptionGetter:225] (IE|Caption) ✅ captionGetter=com.instagram.feed.media.Media.A32
   [CaptionCopyContextMenuHook.installAddButtonHook:525] (IE|Caption) ✅ Caption copy menu hook installed
   [CaptionCopyContextMenuHook.installReelLabelOverrideHook:793] (IE|Caption) ✅ reel label override on X.0Zwh.A00
   [CaptionCopyContextMenuHook.installReelLabelOverrideHook:793] (IE|Caption) ✅ reel label override on X.0Zwh.A01
```

## OK — DisableDoubleTapLikeHook

`new DisableDoubleTapLikeHook().install(dexKitBridge, lpparam.classLoader)` (778 ms)

Hooked (3):
- `X.0Dao#A01(android.app.Activity,X.03yW,com.instagram.common.session.UserSession,com.instagram.feed.media.Media,X.01Yz,X.0Kel,com.instagram.search.common.analytics.SearchContext,X.0WgF,java.lang.Double,java.lang.Integer,java.lang.Long,java.lang.String,java.lang.String,int,int,int,boolean)void`
- `X.0Sm8#A02(android.app.Activity,android.content.Context,X.03yW,com.instagram.common.session.UserSession,X.0Whp,com.instagram.feed.media.Media,X.01Yz,X.092z,X.0Kel,X.0ezo,com.instagram.search.common.analytics.SearchContext,X.0WgF,java.lang.Double,java.lang.Integer,java.lang.Long,java.lang.Long,java.lang.String,java.lang.String,java.lang.String,java.lang.String,int,int,int,int,boolean)void`
- `X.0JdR#invoke(java.lang.Object,java.lang.Object,java.lang.Object,java.lang.Object)java.lang.Object`

Log:
```
   [DisableDoubleTapLikeHook.findAndHook:139] (InstaEclipse | DoubleTapLike): Feed hooked on X.0Dao.A01
   [DisableDoubleTapLikeHook.findAndHook:139] (InstaEclipse | DoubleTapLike): Feed hooked on X.0Sm8.A02
   [DisableDoubleTapLikeHook.findAndHook:161] (InstaEclipse | DoubleTapLike): Reels like action hooked on X.0JdR.invoke
```

## OK — DoubleTapExtrasHook

`new io.github.somilkhan.instaeclipse2.mods.misc.DoubleTapExtrasHook().install(dexKitBridge, lpparam.classLoader)` (299 ms)

Hooked (6):
- `X.0EcE#onDoubleTap(android.view.MotionEvent)boolean`
- `X.0Ecb#onDoubleTap(android.view.MotionEvent)boolean`
- `X.0ZdC#FW1()void`
- `X.0giW#Fwr(X.02xK,com.instagram.model.direct.messageid.MessageIdentifier,java.lang.String,java.lang.String,java.util.List,boolean)void`
- `X.0gjX#Fwr(X.02xK,com.instagram.model.direct.messageid.MessageIdentifier,java.lang.String,java.lang.String,java.util.List,boolean)void`
- `X.08Rv#A00(X.0GhL,X.02xK,X.02nf,java.lang.String,java.lang.String,java.util.List,boolean)void`

Log:
```
   [DoubleTapExtrasHook.install:101] (InstaEclipse | DoubleTapLike): ✅ comments 2, DM senders 3, DM double-tap 1
```

## OK — FeedPhotoZoomHook

`new FeedPhotoZoomHook().install(lpparam.classLoader)` (55 ms)

Hooked (1):
- `com.instagram.common.ui.widget.imageview.IgProgressImageView#onAttachedToWindow()void`

Log:
```
   [FeedPhotoZoomHook.install:100] (IE|PhotoZoom) ✅ hook installed on com.instagram.common.ui.widget.imageview.IgProgressImageView
```

## FAIL — LocationSpoofHook

`new LocationSpoofHook().install(lpparam.classLoader)` (52 ms)

Log:
```
!! [LocationSpoofHook.install:56] (InstaEclipse | SpoofLocation): ❌ Install failed: Cannot invoke "Object.getClass()" because "android.location.Location.CREATOR" is null
```

## OK — IgThemeHook

`new IgThemeHook().install(hostClassLoader)` (64 ms)

Hooked (21):
- `android.content.res.Resources$Theme#resolveAttribute(int,android.util.TypedValue,boolean)boolean`
- `android.content.res.Resources#getColor(int,android.content.res.Resources$Theme)int`
- `android.content.res.Resources#getColor(int)int`
- `android.content.Context#getColor(int)int`
- `android.content.res.TypedArray#getColor(int,int)int`
- `androidx.compose.ui.platform.AndroidComposeView#dispatchDraw(android.graphics.Canvas)void`
- `android.graphics.Paint#setColor(int)void`
- `android.content.res.TypedArray#getColorStateList(int)android.content.res.ColorStateList`
- `android.content.res.Resources#getColorStateList(int,android.content.res.Resources$Theme)android.content.res.ColorStateList`
- `android.content.res.Resources#getColorStateList(int)android.content.res.ColorStateList`
- `android.content.res.ColorStateList#valueOf(int)android.content.res.ColorStateList`
- `android.graphics.drawable.ColorDrawable#setColor(int)void`
- `android.graphics.drawable.ColorDrawable#<init>(int)`
- `android.graphics.drawable.ColorDrawable#<init>(int)`
- `android.graphics.drawable.ColorDrawable#<init>()`
- `android.graphics.drawable.ColorDrawable#draw(android.graphics.Canvas)void`
- `android.graphics.drawable.GradientDrawable#setColor(int)void`
- `android.graphics.drawable.GradientDrawable#setColor(android.content.res.ColorStateList)void`
- `android.graphics.PorterDuffColorFilter#<init>(int,android.graphics.PorterDuff$Mode)`
- `android.app.Activity#onResume()void`
- `android.app.Activity#onCreate(android.os.Bundle)void`

Log:
```
   [IgThemeColorSourceHooks.install:57] (InstaEclipse | Theme): color-source hooks installed=12
   [IgThemeHook.install:62] (InstaEclipse | Theme): hooks installed enabled=true
```

## OK — ForceReelQualityHook

`new ForceReelQualityHook().install(dexKitBridge, lpparam.classLoader)` (114 ms)

Hooked (1):
- `com.instagram.feed.media.Media#AAM()java.util.List`

Log:
```
   [ForceReelQualityHook.install:137] (InstaEclipse | ForceReelQuality): ✅ Hooked com.instagram.feed.media.Media#AAM (height=CHg)
```

## OK — MaxUploadQualityHook

`new io.github.somilkhan.instaeclipse2.mods.media.MaxUploadQualityHook().install(dexKitBridge, lpparam.classLoader)` (542 ms)

Hooked (1):
- `X.0BWS#A00(X.02nf)boolean`

Log:
```
   [MaxUploadQualityHook.install:73] (IE|MaxUploadQuality) ✅ hooked 1 method(s)
```

## OK — DisableVideoAutoPlayHook

`new DisableVideoAutoPlayHook().handleAutoPlayDisable(dexKitBridge)` (199 ms)

Hooked (9):
- `android.content.res.Resources#getDrawable(int)android.graphics.drawable.Drawable`
- `android.content.res.Resources#getDrawable(int,android.content.res.Resources$Theme)android.graphics.drawable.Drawable`
- `android.content.res.Resources#getDrawableForDensity(int,int)android.graphics.drawable.Drawable`
- `android.content.res.Resources#getDrawableForDensity(int,int,android.content.res.Resources$Theme)android.graphics.drawable.Drawable`
- `android.widget.ImageView#setImageResource(int)void`
- `android.widget.ImageView#setImageDrawable(android.graphics.drawable.Drawable)void`
- `android.view.View#performClick()boolean`
- `android.view.View#callOnClick()boolean`
- `X.04jN#A00(com.instagram.common.session.UserSession)boolean`

Log:
```
   [DisableVideoAutoPlayHook.hookManualPlayOverlayLifecycle:124] (InstaEclipse | AutoPlayDisable): Hooked manual play overlay lifecycle.
   [DisableVideoAutoPlayHook.hookMethod:96] (InstaEclipse | AutoPlayDisable): ✅ Hooked (dynamic check): X.04jN.A00
```

## OK — BuildExpiredPopupHook

`new BuildExpiredPopupHook().install(dexKitBridge, lpparam.classLoader)` (290 ms)

Hooked (2):
- `X.02zV#A02(androidx.fragment.app.FragmentActivity,X.0mlb)void`
- `X.02zV#A04()boolean`

Log:
```
   [BuildExpiredPopupHook.install:86] (IE|BuildExpired) ✅ hooked show-popup → X.02zV.A02
   [BuildExpiredPopupHook.install:109] (IE|BuildExpired) ✅ hooked snooze-check → X.02zV.A04
```

## OK — InstantSaveHook

`new io.github.somilkhan.instaeclipse2.mods.media.InstantSaveHook().install(lpparam.classLoader)` (52 ms)

Hooked (2):
- `com.instagram.quicksnap.viewer.compose.QuickSnapMediaViewerScreenKt$QuickSnapMediaViewerScreen$30$1$1$21$1#<init>(androidx.compose.runtime.MutableState,androidx.compose.runtime.MutableState,androidx.compose.runtime.MutableState,X.0X94,com.instagram.common.session.UserSession,com.instagram.compose.ui.emitter.AnimatedParticleEffectState,X.03Et,java.util.List,java.util.List,X.0UAG,int,boolean)`
- `com.instagram.quicksnap.viewer.compose.PointerTouchKt$handleTapAndLongPressWithRelease$2$1$1$1#<init>(X.0UAG,kotlin.jvm.functions.Function0,kotlin.jvm.functions.Function1,kotlin.jvm.functions.Function1,float,long,boolean)`

Log:
```
   [InstantSaveHook.cacheCurrentInstant:77] (IE|InstantSave) ✅ viewer cache hooked: com.instagram.quicksnap.viewer.compose.QuickSnapMediaViewerScreenKt$QuickSnapMediaViewerScreen$30$1$1$21$1
   [InstantSaveHook.wrapLongPress:183] (IE|InstantSave) ✅ long-press hooked
```

## OK — InstantUploadHook

`new io.github.somilkhan.instaeclipse2.mods.media.InstantUploadHook().install(lpparam.classLoader)` (57 ms)

Hooked (10):
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1C(android.content.Context,android.graphics.Bitmap,X.07aN,X.0SYs,X.0TL7,X.0ZCd,java.lang.Long,java.lang.String,java.lang.String,X.0UAG,X.02oc,X.0mym,float,long,boolean)java.lang.Object`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A08()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1A()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1D()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1E()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1F()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1G()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1H()void`
- `com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel#A1I()void`
- `android.app.Activity#onActivityResult(int,int,android.content.Intent)void`

Log:
```
   [InstantUploadHook.hookSwap:118] (IE|InstantUpload) ✅ capture handler hooked
   [InstantUploadHook.hookCameraOpen:239] (IE|InstantUpload) ✅ camera-open hooked (8 VM methods)
   [InstantUploadHook.hookPickerResult:686] (IE|InstantUpload) ✅ picker-result hooked
```

## OK — GhostEphemeralKeepHook

`new GhostEphemeralKeepHook().install(dexKitBridge, lpparam.classLoader)` (450 ms)

Hooked (6):
- `X.03GI#A0b(boolean)boolean`
- `X.03GI#A0Z()boolean`
- `X.06ec#HCv(X.02sx,X.0XoP,X.0ArI)void`
- `X.0005#A00(int)java.lang.String`
- `X.02wQ#unsafeParseFromJson(X.088A)java.lang.Object`
- `X.02wQ#parseFromJsonParser(X.088A)java.lang.Object`

Log:
```
   [GhostEphemeralKeepHook.hookVanishLocalDelete:112] (IE|Ephemeral) ✅ local purge hook → X.03GI.A0b
   [GhostEphemeralKeepHook.hookVanishLocalDelete:112] (IE|Ephemeral) ✅ local purge hook → X.03GI.A0Z
   [GhostEphemeralKeepHook.hookServerPing:187] (IE|Ephemeral) ✅ server-ping hook → X.06ec.HCv
   [GhostEphemeralKeepHook.hookExpiryParser:253] (IE|Ephemeral) ✅ expiry-parser hook → X.0005.A00
   [GhostEphemeralKeepHook.hookExpiryParser:253] (IE|Ephemeral) ✅ expiry-parser hook → X.02wQ.unsafeParseFromJson
   [GhostEphemeralKeepHook.hookExpiryParser:253] (IE|Ephemeral) ✅ expiry-parser hook → X.02wQ.parseFromJsonParser
```

## OK — GhostPermanentViewHook

`new GhostPermanentViewHook().install(dexKitBridge, lpparam.classLoader)` (172 ms)

Hooked (1):
- `X.0000#A00(int)java.lang.String`

Log:
```
   [GhostPermanentViewHook.install:98] (IE|ViewOnceMedia) ✅ hooking X.0000.A00
   [GhostPermanentViewHook.install:105] (IE|ViewOnceMedia) ✅ hooked
```

## OK — ViewOnceBadgeHook

`new ViewOnceBadgeHook().install(dexKitBridge, lpparam.classLoader)` (78 ms)

Hooked (1):
- `X.08XG#<init>(X.02HI,X.02GX,X.08XF,com.instagram.direct.thread.analytics.DirectThreadAnalyticsParams,com.instagram.direct.wellbeing.harmfulcontent.ondevicenudity.view.data.PrivacyMediaOverlayViewModel,X.0AHT,java.lang.String,java.lang.String,boolean,boolean,boolean,boolean)`

Log:
```
   [ViewOnceBadgeHook.install:75] (IE|VOBadge) ✅ hooked X.08XG.<init>
```

## OK — LockedCollectionsHook

`new io.github.somilkhan.instaeclipse2.mods.ui.LockedCollectionsHook().install(hostClassLoader)` (52 ms)

Hooked (1):
- `androidx.fragment.app.Fragment#onResume()void`

Log:
```
   [LockedCollectionsHook.install:77] (IE|LockedColl) ✅ installed
```

## OK — SavedOnProfileHook

`new io.github.somilkhan.instaeclipse2.mods.ui.SavedOnProfileHook().install(dexKitBridge, hostClassLoader)` (58 ms)

Hooked (1):
- `androidx.fragment.app.Fragment#onResume()void`

Log:
```
   [SavedOnProfileHook.install:128] (IE|SavedProfile) ✅ X.0P5K.A00 / public static X.04MO X.01X3.A0Y(androidx.fragment.app.FragmentActivity,X.01xo)
```

## OK — HideHeaderButtonsHook

`new io.github.somilkhan.instaeclipse2.mods.ui.HideHeaderButtonsHook().install(hostClassLoader)` (52 ms)

Hooked (1):
- `android.app.Activity#onResume()void`

Log:
```
   [HideHeaderButtonsHook.install:46] (IE|HideButtons) ✅ installed
```

## OK — ShareLinkDownloadHook

`new io.github.somilkhan.instaeclipse2.mods.media.ShareLinkDownloadHook().install(hostClassLoader)` (52 ms)

Hooked (3):
- `com.instagram.common.session.UserSession#<init>(X.08Jf,java.lang.String,X.02as,boolean,boolean)`
- `android.app.Activity#onCreate(android.os.Bundle)void`
- `android.app.Activity#onNewIntent(android.content.Intent)void`

Log:
```
   [ShareLinkDownloadHook.install:75] (IE|ShareDL) ✅ installed
```

## OK — ProfilePicDownloadHook

`ProfilePicDownloadHook.install(dexKitBridge, hostClassLoader)` (73 ms)

Hooked (2):
- `androidx.fragment.app.Fragment#onResume()void`
- `android.view.View#onAttachedToWindow()void`

Log:
```
   [ProfilePicDownloadHook.resolveHdGetter:129] (IE|ProfileDL) ✅ HD getter User.A1D
```

## OK — interceptor

`interceptor.handleInterceptor(lpparam)` (69 ms)

Hooked (2):
- `com.instagram.api.tigon.TigonServiceLayer#startRequest(X.03wd,X.03wu,X.04kA)X.0A0F`
- `X.01xv#startRequest(X.03wd,X.03wu,X.04kA)X.0A0F`

Log:
```
   [IGNetworkInterceptor.hookChainEntry:76] (InstaEclipse | Interceptor): chain-entry hooks: 1
```

## OK — TerminatedExecutorGuard

`new io.github.somilkhan.instaeclipse2.mods.core.TerminatedExecutorGuard().install(lpparam.classLoader)` (51 ms)

Hooked (1):
- `java.util.concurrent.ThreadPoolExecutor$AbortPolicy#rejectedExecution(java.lang.Runnable,java.util.concurrent.ThreadPoolExecutor)void`

Log:
```
   [TerminatedExecutorGuard.install:53] (IE|ExecGuard) ✅ installed
```

