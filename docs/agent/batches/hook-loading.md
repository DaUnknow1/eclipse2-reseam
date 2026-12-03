# Hook loading at startup (batch notes)

Scope: when each hook install runs, what it costs, and what moved to startup. Instagram 457.0.0.55.73 (386314284) only. Offline numbers, not device numbers.

Cost column: ms per step from `docs/hook-verify/report-457.0.0.55.73-386314284-api102.md`. That harness runs a cold DexKit scan on a Linux host and sleeps 50 ms after every step, so about 51 ms means "free". Phones are slower; use the ratios, not the values.

Phases before this change: **startup** = inside `Application.attach` on the attach thread; **background** = the `InstaEclipse-Init` worker thread (the whole sweep, after attach returned). After this change every step runs on the attach thread (**startup**), in the same order.

| Step | Phase before | Cost (ms) | Phase after | Safe at startup / note |
|---|---|---:|---|---|
| HdrBoostControl | startup | 101 | startup (unchanged) | Already at startup. |
| CommentKeyboardControl | startup | 66 | startup (unchanged) | Already at startup. |
| StartupTabHook | startup | 58 | startup (unchanged) | Already at startup. |
| LikeAnimationHook | startup | 95 | startup (unchanged) | Already at startup. |
| CopyProfileUsernameHook | startup | 65 | startup (unchanged) | Already at startup. |
| ConfirmFollowHook | startup | 74 | startup (unchanged) | Already at startup. |
| FeedVideoDownloadHook | background | 88 | startup (sequential) | Reflection only; its media-menu actions need a live feed Activity at use time. |
| FeedVideoDownloadHook.videoUrlCapture | background | 2608 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| PostDownloadContextMenuHook | background | 837 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| StoryDownloadHook | background | 956 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| ReelDownloadHook | background | 621 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| instagramUI | background | 200 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| DevOptionsUnlockHook | background | 559 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| GhostDMSeenHook | background | 155 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| GhostDMMarkAsReadHook | background | 52 | startup (sequential) | Yes. Framework/reflection only. |
| GhostChannelMarkAsReadHook | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| GhostTypingIndicatorHook | background | 150 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| GhostScreenshotDetectionHook | background | 139 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| ScreenshotPermissionHook | background | 55 | startup (sequential) | Yes. Framework/reflection only. |
| GhostViewOnceHook | background | 163 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| GhostStorySeenHook | background | 165 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| KeepUnsentMessagesHook | background | 691 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| UnsentThreadButtonHook | background | 53 | startup (sequential) | Yes. Framework/reflection only. |
| HideChatsHook | background | 256 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| CustomFontHook | background | 76 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| metaAi | background | 52 | startup (sequential) | Yes. Framework/reflection only. |
| metaAi.reels | background | 1462 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| DisableRepostHook | background | 360 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| LockDirectMessagesHook | background | 52 | startup (sequential) | Yes. Framework/reflection only. |
| HideSuggestedFeedItemsHook | background | 489 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| AdBlocker | background | 163 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| TrackingLinkDisable | background | 56 | startup (sequential) | Yes. Framework/reflection only. |
| ExactTimestampHook | background | 119 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ExpandCaptionsHook | background | 155 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| HideCommunityNotesHook | background | 62 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ReelsControlsHook | background | 853 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| AccountLimitHook | background | 855 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| AirplaneModeHook | background | 55 | startup (sequential) | Yes. Framework/reflection only. |
| HighResolutionImageHook | background | 160 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| OnboardingPromptHook | background | 147 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| NotificationRegistrationHook | background | 51 | startup (sequential) | Installs at startup; harness NO-HOOK is SDK_INT < 31 in the offline JVM. |
| SwipeToCameraHook | background | 54 | startup (sequential) | Yes. Framework/reflection only. |
| FollowingOnlyFeedHook | background | 157 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ProfileFollowsYouHook | background | 115 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| PlaybackSpeedHook | background | 953 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| HideNotesTrayHook | background | 163 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| FeedUfiButtonsHook | background | 68 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ProfileHighlightsHook | background | 66 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| HideHiddenRequestsHook | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| BottomSpaceHook | background | 156 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| FollowButtonsHook.stories | background | 245 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| FollowButtonsHook.reels | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| LoopStoryHook | background | 119 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| DisappearingSwipeHook | background | 798 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| ChatCallButtonsHook | background | 93 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ComposerButtonsHook | background | 112 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ProfileTabsHook | background | 144 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ProfileNoteBubbleHook | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| InterestPromptHook | background | 124 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| NoteReshareHook | background | 86 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ActiveTimeHook | background | 108 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| FullscreenBarsControl | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| RecentSearchesHook | background | 227 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| SplitMediaByType | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| GestureHooks.refresh | background | 53 | startup (sequential) | Yes. Framework/reflection only. |
| GestureHooks.confirmRefresh | background | 65 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| GestureHooks.swipe | background | 53 | startup (sequential) | Yes. Framework/reflection only. |
| GestureHooks.home | background | 904 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| GestureHooks.pinch | background | 64 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| GestureHooks.peek | background | 209 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| GestureHooks.storyReply | background | 88 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| StoryTrayFilterHook | background | 154 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| StoryRingSizeHook | background | 74 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ResumeReelsHook | background | 148 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| MarkReadAfterReplyHook | background | 252 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| VoiceMessageDownloadHook | background | 566 | startup (sequential) | Startup. Not prefetched (harness PARTIAL: stubbed IG code). |
| EditHistoryHook | background | 219 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| JumpToFirstMessageHook | background | 51 | startup (sequential) | Installs at startup, but its UI work waits for a live DM Activity (CurrentThreadTracker listener). Harness NO-HOOK: nothing to hook without an Activity. |
| ReadReceiptChatHook | background | 51 | startup (sequential) | Installs at startup (Activity onResume hooks); chat menu registers on first live Activity. Harness NO-HOOK for the same reason. |
| StoryViewerSearchHook | background | 246 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| CommentSearchHook | background | 412 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ChatExportHook | background | 317 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| FollowListExportHook | background | 286 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| LikeUndoHook | background | 262 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| BatchHooks | background | 1501 | startup (sequential) | Installs at startup, sequential, not prefetched: nine batches. Inner parts stay lazy on purpose (MediaCenter receiver retries until the Application is ready; HistoryLock/ResumePrompt/LockSession/CurrentConversation attach per Activity; Security needs a live session). |
| ShareSheetCleanupHook | background | 55 | startup (sequential) | Yes. Framework/reflection only. |
| ExternalBrowserHook | background | 51 | startup (sequential) | Installs at startup (Instrumentation.execStartActivity); harness NO-HOOK is a mockable-android.jar limit. |
| DisableStoryFlippingHook | background | 75 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| StoryMentionHook | background | 478 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| StoryLinksHook | background | 296 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| StoryInfoHook | background | 1366 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| CommentCopyHook | background | 226 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| CaptionCopyContextMenuHook | background | 971 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| DisableDoubleTapLikeHook | background | 634 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| DoubleTapExtrasHook | background | 258 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| FeedPhotoZoomHook | background | 53 | startup (sequential) | Yes. Framework/reflection only. |
| LocationSpoofHook | background | 52 | startup (sequential) | Startup. Harness FAIL is the offline stub, not a lookup. |
| IgThemeHook | background | 60 | startup (sequential) | Yes. Framework/reflection only. |
| ForceReelQualityHook | background | 94 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| MaxUploadQualityHook | background | 360 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| DisableVideoAutoPlayHook | background | 143 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| BuildExpiredPopupHook | background | 234 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| InstantSaveHook | background | 53 | startup (sequential) | Yes. Framework/reflection only. |
| InstantUploadHook | background | 54 | startup (sequential) | Yes. Framework/reflection only. |
| GhostEphemeralKeepHook | background | 358 | startup, parallel prefetch on cold launch | Yes. Cache-backed DexKit lookup; resolved in parallel on a cold launch. |
| GhostPermanentViewHook | background | 146 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| ViewOnceBadgeHook | background | 79 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| LockedCollectionsHook | background | 52 | startup (sequential) | Yes. Framework/reflection only. |
| SavedOnProfileHook | background | 57 | startup (sequential) | Yes. Framework/reflection only. |
| HideHeaderButtonsHook | background | 51 | startup (sequential) | Yes. Framework/reflection only. |
| ShareLinkDownloadHook | background | 52 | startup (sequential) | Yes. Framework/reflection only. |
| ProfilePicDownloadHook | background | 78 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| interceptor | background | 74 | startup (sequential) | Yes. Yes. Cold DexKit cost only; warm path replays the cache. |
| TerminatedExecutorGuard | background | 51 | startup (sequential) | Yes. Framework/reflection only. |

Totals (114 steps): 29954 ms summed offline, of which 459 ms were already at startup and 29495 ms ran on the background thread. 32 steps are at the harness floor. The 22 prefetched steps are 14272 ms of the sum (48%).

By count, 108 of 114 steps (95%) now install at startup that were background before; the 6 earlier startup steps are unchanged. Nothing was left deferred except the runtime-only parts named above (they need a live Activity, inbox or session and no earlier install can help them).

## What changed

- `Module.java`: the sweep runs on the attach thread (`sweep.run()`), not on a worker. `debug.instaeclipse.bgsweep=1` restores the old worker for an A/B test on a device.
- One DexKit bridge: unchanged (`Module.dexKitBridge`, created once per process in `handleLoadPackage`, shared by every hook).
- Cache key: new `utils/core/CacheKey` = IG versionCode + `base.apk` path, size, mtime + module build id. `DexKitCache` (SharedPreferences in the host app's data dir) clears itself when the key differs, as before; the key is just stricter. HookLoader's crash-guard key is unchanged.
- Cold launch only (cache invalid or last sweep unfinished): `utils/hooks/StartupScheduler` splits 22 audited DexKit steps over up to 4 workers (`PREFETCH_STEPS` in Module). Each worker walks the same install block in resolve-only mode: `skip()` lets only its own steps through, `XposedBridge.hookMethod`/`deoptimizeMethod` do nothing, `ModuleLog`, `FeatureStatusTracker` and the crash-resume tracking stay silent. Lookups land in DexKitCache and the hooks' own memo fields. The real pass then applies every hook on the attach thread, with the usual per-step isolation (`HookLoader.run`), quarantine, safe mode and FeatureStatusTracker reporting. A 20 s cap means a stuck worker cannot hold startup; `debug.instaeclipse.noprefetch=1` turns the prefetch off.
- Timing: one `ModuleLog` line at the end of the sweep: total ms, prefetch ms, summed step ms and the 5 slowest steps (from timings `HookLoader` already records per step, so no extra work per step). Steps written as `if (!skip(..))` try-blocks are not timed individually, only counted in the total.

## Why some prefetch candidates were left out

Resolve-only runs install code twice, so only steps with no side effects beyond lookup + hook are listed. Excluded after grep: `DisableDoubleTapLikeHook` (static `hookedMethods` guard would make the real pass skip hooks), `BatchHooks` and all steps that register receivers or lifecycle callbacks, steps with thread/handler work at install (`FollowListExportHook`, `ChatExportHook`, `PlaybackSpeedHook`), and the rest of the cheap steps (nothing to gain). The audit is a grep, not a proof: each included hook was checked for receiver/lifecycle/static-guard patterns only. Anything wrong shows as a missing hook on a cold launch, so the device check below matters.

## Results

### What moved
- 108 of 114 steps: background worker -> attach thread. 22 of them also get a parallel DexKit prefetch on a cold launch. The 6 steps that were already at startup are unchanged.
- Kept lazy (needs a live Activity, inbox or session): JumpToFirstMessage and ReadReceiptChat UI registration, BatchHooks inner parts, media-menu actions at use time. Their hooks still install at startup.

### Measured vs expected
- Measured offline (not on a device): per-step costs above; hook-verify rerun on `base.apk` of 457.0.0.55.73 (386314284) after the change: 114 steps, OK=107, PARTIAL=1, FAIL=1 (harness), NO-HOOK=5, ERROR=0, HOOKED=95 BROKEN=1 SILENT=9. Identical to the committed report. The harness does not run the sweep orchestration or resolve-only mode, so it shows no install regression, not a speedup.
- Expected, not measured: warm launch = cached lookups only, no DexKit scan, small and bounded. Cold launch: about 24 s of real work offline sequential (29.95 s minus the 50 ms/step sleep), the 22 prefetched steps are about 14 s of that; with 4 workers expect roughly 13 to 14 s total offline (longest single step 2.6 s), still long on a phone. That cold launch happens once per Instagram or module build, on the attach thread.
- Risk the owner should know: a cold sweep on the main thread can exceed the time Instagram's own startup watchdog tolerates. The old code moved it off-thread for that reason ("failed to complete startup"). `debug.instaeclipse.bgsweep=1` brings the old behaviour back for comparison.

### Tests run
- `python3 tools/parity/build_matrix.py --check`: 358 rows, 0 problems. `python3 tools/menu/gen_menu_index.py --check`: OK. `python3 tools/registry/generate.py --check --strict`: OK.
- New unit tests: `CacheKeyTest` (2), `StartupSchedulerTest` (4): pass. First `./gradlew --offline testDebugUnitTest` and `assembleDebug` runs passed (APK built). Later reruns failed only at "Could not write XML test results" for `SecondaryScreensScreenshotTest` and `CompanionA11yAuditTest` (menu-redesign area, while the other agent also runs Gradle); no assertion failure was seen. Rerun when the menu work settles.

### Needs a device
1. Cold launch after an Instagram or module update: hooks all present (compare the Logs tab and feature health against a `bgsweep=1` run), no ANR or startup watchdog kill, the "cold hook sweep ... duration" log line.
2. Warm second launch: "cached hook sweep" duration, hooks active right after the first screen.
3. Concurrent DexKit queries from 4 workers: DexKit thread-safety is assumed, not verified (offline harness is single-threaded).
4. Prefetch side effects: the 22 steps were audited by grep only; a hook that kept a static "already installed" guard would show as missing on a cold launch. Disable with `debug.instaeclipse.noprefetch=1` to confirm.
5. Safe mode / crash-resume: kill Instagram mid-sweep and relaunch.

## Decision after review (2026-12-03, lead)
The first version ran the cold sweep (~13-24 s of DexKit work, offline estimate) on the attach thread. That risks a startup watchdog kill and a frozen first launch. Final behaviour:
- **Warm launch** (cache valid and complete): the whole sweep runs on the attach thread at startup. This is the case for every launch after the first one per Instagram or module build.
- **Cold launch**: stays on the `InstaEclipse-Init` worker thread (the old behaviour), and fills the cache. Hooks are active after that one-time pass.
- `debug.instaeclipse.coldsync=1` forces the synchronous cold path with the parallel prefetch (for A/B on a device); `debug.instaeclipse.bgsweep=1` forces the worker thread for every launch.
Needs a device: warm-launch time to first hook, cold-launch behaviour, and whether synchronous prefetch is safe.
