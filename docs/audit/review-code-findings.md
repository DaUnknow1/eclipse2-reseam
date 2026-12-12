# Independent review of the audit findings

Reviewer pass over `module-hooks-bugs.md`, `companion-code-bugs.md` and `motion-hunt.md` against the
tree at `wip/atlas-9174-verify` (HEAD `91175916`). Read-only: no product source was modified.
Scope: every P0/P1 finding plus the P2 findings that propose removal or redesign.

Verdicts: **ACCEPT** = the claim holds in the current source · **PARTIAL** = part of the claim
holds, part is stale/overstated · **REJECT** = stale (already fixed in a later commit) or wrong.

| Finding | Verdict | Evidence | Note |
|---|---|---|---|
| MH P0-1 GhostDMMarkAsReadHook fixed-index addView | REJECT | `mods/ghost/GhostDMMarkAsReadHook.java:88-94` | Already clamped with `Math.min(3, childCount)` + attach/tag guards; fixed in `d68d407c`, i.e. before the audit snapshot. |
| MH P1-1 PostCountSpoof hooks TextView.setText app-wide | PARTIAL | `mods/feed/PostCountSpoof.java:200-230`, `:466-493` | Hot-path churn fixed: id/row pre-filter, weak `PENDING` coalescing. Still does `exists()/lastModified()` + sync read on the UI thread once per second (`ensureLoaded`) and sync `save()`. |
| MH P1-2 RemoveMetaAI full decor DFS per layout | REJECT | `mods/ui/RemoveMetaAIHook.java:521-559` | Fixed in `d68d407c`: 250 ms debounce, ids cached once, walk skipped when no action sheet. |
| MH P1-3 ProfileSpoof tab-avatar DFS per layout | REJECT | `mods/ui/ProfileSpoofHook.java:448-474` | Fixed: debounced 200 ms, weak ref, listener removed on detach, `ownProfileShown` returns early on chevron. |
| MH P1-4 ProfileFollowsYou unbounded retry chain | REJECT | `mods/ui/ProfileFollowsYouHook.java:131-148` | Fixed: weak `RETRYING` set allows one pending retry per fragment, attach-checked. No attempt counter, but no chain either. |
| MH P1-5 DisableVideoAutoPlay four sweeps per tap | PARTIAL | `mods/misc/DisableVideoAutoPlayHook.java:200-260` | Still four posts per tap, but one-shot `HIDE_PENDING` per view and a 600-node budget per sweep bound the old `80^4` worst case. |
| MH P1-6 ProfileDownloadAll unguarded tick | PARTIAL | `mods/media/ProfileDownloadAll.java:101-138`, `:245-285` | `tick` is now in try/catch resetting `busy` and dismissing the dialog; `gather` is bounded to 60k nodes. The 60k BFS still runs on the UI thread every 600 ms. |
| MH P1-7 StoryTray async re-apply unguarded | REJECT | `mods/ui/StoryTrayHook.java:160-173` | Fixed: delayed lambda wrapped in try/catch, `pending` coalescing per decor. |
| MH P1-8 IgColorRemapEngine non-thread-safe cache | REJECT | `mods/ui/theme/IgColorRemapEngine.java:36-37`, `:165-177` | Fixed: `moduleUiDepth` is an `AtomicInteger`; fuzzy cache get/put are synchronized on the array. |
| MH P1-9 HideSuggestedFeedItems hooks all bridge methods | PARTIAL | `mods/feed/HideSuggestedFeedItemsHook.java:49-81`, `:244-249` | Per-item `getDeclaredFields`/`setAccessible` is real. "Unrelated parse paths return null" is unproven: the target is the FeedItem parser class and the non-Media branch is only taken when suggestion flags are on. |
| MH P1-10 FollowingOnlyFeed assumes builder shape / non-nested | ACCEPT | `mods/feed/FollowingOnlyFeedHook.java:85-99`, `:156-162` | `builderIndex` can return `-1` and is used unguarded at `:92`; `STATE` is a single `ThreadLocal` slot, not a stack. |
| MH P1-11 AirplaneMode nulls every onRealtimeEvent result | ACCEPT | `mods/extras/AirplaneModeHook.java:73-77` | No return-type guard before `setResult(null)`. Impact is conditional on the overloads' return types (not verifiable from this repo). |
| MH P1-12 IGNetworkInterceptor early-returns for DM | REJECT | `mods/network/IGNetworkInterceptor.java:189-197` | Fixed: no early return; only the reels-feed drops are skipped for `/api/v1/direct_v2/`. |
| MH P2-9 Static activity reference never cleared | ACCEPT | `mods/ui/UIHookManager.java:43-47`, `:195`, `:248` | Static `Activity`, assigned on create/resume, never cleared on destroy. |
| MH P2-19 Dead public API in the theme engine | ACCEPT | `mods/ui/theme/IgColorRemapEngine.java:49-97` | Grep confirms zero callers outside the class for all ten listed methods. |
| MH P2-20 Dead classes | ACCEPT | `mods/ui/theme/ThemeRefresh.java`, `mods/ui/utils/ViewHookUtil.java` | `ThemeRefresh` has no production caller; `ViewHookUtil` contains only commented code. |
| MH P2-23 Duplicated helpers | ACCEPT | e.g. `findContext` in `PostDownloadContextMenuHook.java:733`, `StoryDownloadHook.java:1255`, `CaptionCopyContextMenuHook.java:1077`, `StoryMentionHook.java:458` | Duplication confirmed (one more copy than listed). |
| MH P2-24 New Handler per callback | ACCEPT | 49 `new Handler(Looper.getMainLooper())` under `mods/` | Count re-verified (39 + 10 spellings). |
| CC P1-1 Prefs request not addressed to installed package | REJECT | `utils/core/IpcSecurity.java:44-49` | Fixed in `84ebc8b7`: `requestReply` now defaults to `CommonUtils.activeInstagramPackage(context)`. |
| CC P1-2 Config export targets only official package | REJECT | `fragments/FeaturesFragment.java:3820-3824` | Fixed: `request.setPackage(CommonUtils.activeInstagramPackage(...))`. |
| CC P1-3 Restore-default broadcasts only official package | REJECT | `fragments/FeaturesFragment.java:3851-3854` | Fixed: addresses `activeInstagramPackage` and goes through `broadcastToInstagram`. |
| CC P1-4 Restore writes `apply()`d after broadcasts | PARTIAL | `fragments/FeaturesFragment.java:205-207` | `apply()` is now `commit()`, but the commit still runs after the per-key broadcasts, so the ordering window remains (small). |
| CC P1-5 Staged changes broadcast-before-write | PARTIAL | `fragments/FeaturesFragment.java:4161-4177` | Same: `commit()` now, still after the broadcast loop. |
| CC P1-6 Unchecked index in "Detected versions" | REJECT | `fragments/HomeFragment.java:2212-2214` | Fixed: the Material path now guards `chosenIndex < 0 || >= size` like the Glass path. |
| CC P2-24 BackgroundAccess dead | ACCEPT | `utils/core/BackgroundAccess.java` | No references outside its own file. |
| CC P2-25 GlassSheet dead | ACCEPT | `ui/glass/GlassSheet.java:44` | No external reference (dead-by-design per its javadoc). |
| CC P2-26 HookInstallCoordinator only used by tests | ACCEPT | `utils/core/HookInstallCoordinator.java` | Only referenced from `HookInstallCoordinatorTest`. |
| CC P2-28 `makeLocalCacheWorldReadable` duplicated | ACCEPT | `FeaturesFragment.java:3634`, `HomeFragment.java:1490`, `ThemeCustomizerActivity.java` | Three copies confirmed. |
| CC P2-29 Fonts.inter builds a Typeface per call | REJECT | `ui/glass/Fonts.java:15-30` | Fixed in `91175916`: per-weight `ConcurrentHashMap` cache. |
| MO H-1 TabReveal allocates RenderEffect per frame | REJECT | `ui/glass/TabReveal.java:160-210` | Fixed in `cfc08f37`: rim/push effects created once, blur chains cached by radius bucket. |
| MO M-1 GlassSheet enter animator untracked | REJECT | `ui/glass/GlassSheet.java:194-256` | Fixed: `enterAnimator` field, listeners removed and cancelled at the top of `dismiss()`. |
| MO M-2 IosSwitch springs not cancelled / ignore setting | REJECT | `ui/glass/IosSwitch.java:160-199` | Fixed: `onDetachedFromWindow` cancels both springs, `Appearance.screenAnimations` gates animate/press. |
| MO M-3 Material entrance clickable invisible views | PARTIAL | `MainActivity.java:401-406`, `:1099-1141` | Tab switch now calls `finishMaterialEntrance()`; views are still enabled/hit-testable during the stagger (no overlay or `setEnabled(false)`). |
| MO M-4 Infinite blob rotations run while paused | REJECT | `fragments/HelpFragment.java:159-168`, `fragments/FeaturesFragment.java:4272-4278` | Fixed: both stop in `onPause` and restart in `onResume`. |
| MO L-7 Dead motion resources | ACCEPT | `res/anim/ie_fade_in.xml`, `ie_fade_out.xml` | Grep finds no Java/XML reference. |
