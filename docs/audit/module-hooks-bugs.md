# Module hooks audit — `app/src/main/java/io/github/somilkhan/instaeclipse2/mods/`

Branch: `wip/atlas-9174-verify` · Scope: all hook packages under `mods/` (152 files, ~43k lines) ·
Read-only audit, no source changed.

Method: full reads of the small/medium hooks that run on hot framework paths, targeted reads of
the large download/DM hooks, plus repo-wide pattern searches (`catch (Throwable ignored)`,
`post`/`postDelayed` loops, `getIdentifier` in callbacks, static mutable state, global
`TextView.setText` / `Paint.setColor` / `View.performClick` hooks, `WeakReference.get()` without
null checks, `setResult` in `afterHookedMethod`). Note that `compat.XposedBridge.invoke()` catches
callback exceptions (before → proceeds, after → restores the previous result), so a throwing hook
usually breaks the feature rather than Instagram. Items below are ranked by the *remaining* crash /
ANR / misbehaviour risk after that safety net.

Counts: **P0 = 1 · P1 = 12 · P2 = 25**

---

## P0 — can crash Instagram

### P0-1 `GhostDMMarkAsReadHook` adds a view at a fixed index inside a posted runnable
- **Where:** `mods/ghost/GhostDMMarkAsReadHook.java:88-90`
- **Problem:** `parent.post(() -> parent.addView(ghostBtn, 3));` assumes the composer button
  container already has ≥ 3 children. `ViewGroup.addView(View, int)` throws
  `IndexOutOfBoundsException` when `index > childCount`, and this runs inside a `Handler`
  callback on the main thread, outside any hook-callback try/catch.
- **Impact:** hard crash of Instagram when the ghost-seen toggle is on and the composer
  container has fewer than 3 children at the moment the post runs (common on first attach /
  layout).
- **Fix:** clamp the index (`Math.min(3, parent.getChildCount())`) or just append
  (`parent.addView(ghostBtn)`), and wrap the posted body in `try/catch (Throwable)`.

---

## P1 — feature broken / misbehaves (incl. ANR and hot-path cost)

### P1-1 `PostCountSpoof` hooks `TextView.setText` app-wide and posts work for every text update
- **Where:** `mods/feed/PostCountSpoof.java:210-211` (`hookAllMethods(TextView, "setText")`),
  `:203-207` (`v.post(...)` for every text view), `:226-240` / `:398-440` (row and model walks),
  `:452-477` (`ensureLoaded`), `:480-500` (`save`)
- **Problem:** `setText` is one of the hottest methods in any Android app. With the feature on,
  every text set on every `TextView` (feed binds, edits, comments, typing) passes the id filter
  (`v instanceof TextView` is true for almost everything) and queues a `post` runnable that then
  searches the row, reads the model graph and rewrites labels. `ensureLoaded()` also does a file
  `exists()/lastModified()` check on the UI thread once per second and reads
  `ie_post_counts.json` synchronously; `save()` writes it synchronously from the dialog.
- **Impact:** massive main-thread churn, jank and ANR risk while the feature is enabled;
  StrictMode disk-read violations.
- **Fix:** only react to views whose id is one of the four count labels (resolve ids once, compare
  before posting), coalesce with a single pending flag per row, and move `ensureLoaded`/`save`
  off the UI thread (load once at install, save on a worker).

### P1-2 `RemoveMetaAIHook` full decor DFS on every global layout
- **Where:** `mods/ui/RemoveMetaAIHook.java:521-523` (listener), `:528-559` (`sweepActionSheet`),
  `:561-566` (`findViewsById`), armed from `UIHookManager.java:115` on every resume
- **Problem:** The listener is never removed and does two `getIdentifier` calls plus a complete
  depth-first walk of the activity's decor tree on *every* layout pass (the main feed lays out
  continuously: video, animations, scroll). No debounce, unlike `DistractionFreeUIHook` which was
  explicitly debounced for this reason (`DistractionFreeUIHook.java:71-77`).
- **Impact:** continuous main-thread work and battery drain; ANR risk on large/complex windows.
- **Fix:** debounce like `DistractionFreeUIHook`, resolve the two ids once, and stop walking when
  the action sheet container is not present.

### P1-3 `ProfileSpoofHook` profile-tab avatar listener does a full root DFS per layout
- **Where:** `mods/ui/ProfileSpoofHook.java:445-451` (listener registered per `ImageView`),
  `:453-457` (`syncTabAvatar` → `ownProfileShown`), `:341-354` (`ownProfileShown` full DFS)
- **Problem:** `OnGlobalLayoutListener` is added to the tab avatar and never removed; each layout
  calls `syncTabAvatar`, which calls `ownProfileShown`, which walks the entire root view tree.
  The same global `TextView.setText` / `ImageView.setImageDrawable` hooks (`:286`, `:319-320`)
  feed this on every bind.
- **Impact:** persistent per-layout tree walk while the profile tab avatar exists → jank/ANR.
- **Fix:** debounce the sync, stop the DFS as soon as the chevron is found, and remove the
  listener when the view detaches.

### P1-4 `ProfileFollowsYouHook` unbounded 1.5 s retry chain
- **Where:** `mods/ui/ProfileFollowsYouHook.java:141-145` (`apply` re-posts itself while the
  result is unknown), `:96` (one chain started per profile resume)
- **Problem:** When the followed-by result never arrives, each call posts another 1.5 s retry with
  no attempt cap, no "already pending" guard and no lifecycle check. Every profile resume starts
  an additional chain, and each closure holds the fragment strongly.
- **Impact:** several permanent timers doing reflection every 1.5 s, battery drain and a leaked
  fragment chain.
- **Fix:** one pending retry per fragment (set/weak map), a retry counter (e.g. 3), and abort when
  the view is detached or the fragment is not resumed.

### P1-5 `DisableVideoAutoPlayHook` schedules four deep view-tree sweeps per tap
- **Where:** `mods/misc/DisableVideoAutoPlayHook.java:198-204` (four posts),
  `:206-225` (5 ancestors), `:238-248` (`hidePlayOverlayDescendants`: depth 4, up to 80 children
  per level, no visited budget)
- **Problem:** each tap runs the sweep 4 times (0/80/250/700 ms), and each sweep can descend
  `80^4` nodes in the worst case (bounded only by depth and per-level child cap).
- **Impact:** visible jank and ANR risk on dense video screens.
- **Fix:** one scheduled sweep with a one-shot guard, a global visited counter, and stop at the
  first overlay found.

### P1-6 `ProfileDownloadAll` polling runnable has no guard; a throw escapes to the main looper
- **Where:** `mods/media/ProfileDownloadAll.java:100-129` (`tick`), `:245-285` (`gather`
  60k-node BFS on the UI thread), `:193-212` (`swipeUp` dispatches synthetic touches)
- **Problem:** `tick` is a plain `Handler` runnable. `gather`, `dlg.message` and `swipeUp` are not
  inside a try/catch; any throw (e.g. from adapter reflection or IG's touch dispatch) crashes the
  main thread and leaves `busy = true` forever. The BFS also runs on the UI thread every 600 ms.
- **Impact:** crash or frozen "download all" state; jank while collecting.
- **Fix:** wrap the tick body in `try/catch/finally` (reset `busy`, dismiss dialog) and move the
  adapter-graph collection to a worker thread.

### P1-7 `StoryTrayHook` async re-apply is unguarded
- **Where:** `mods/ui/StoryTrayHook.java:153-160` (listener → `postDelayed`), `:166-177`
  (`apply`), `:180-220` (`scale`)
- **Problem:** unlike the synchronous part (wrapped at `:141-163`), the delayed lambda has no
  try/catch. `scale` dereferences `list.getLayoutParams()` / `container.getLayoutParams()` and
  calls view APIs from a main-thread callback where an exception is not caught by the hook
  bridge.
- **Impact:** a null layout params / detached view throws on the main thread → Instagram crash.
- **Fix:** wrap the posted body in `try/catch (Throwable)` and null-check both layout param
  objects.

### P1-8 `IgColorRemapEngine` shares a non-thread-safe `SparseIntArray` cache across threads
- **Where:** `mods/ui/theme/IgColorRemapEngine.java:163-170` (`fuzzyCache.get/put` inside
  `remap`), `:73-79` (`moduleUiDepth++/--`, non-atomic), `:41-43`
- **Problem:** `remap` runs from arbitrary IG threads (resource/color resolution is not UI-thread
  only) and mutates `SparseIntArray fuzzyCache` without synchronization; `SparseIntArray` is not
  thread-safe (concurrent `put` can corrupt its arrays). `moduleUiDepth` is a volatile int mutated
  with `++/--`, so a lost update can leave it permanently > 0, which disables all remapping.
- **Impact:** rare `ArrayIndexOutOfBoundsException`/wrong colors; a possible permanent "theme
  stops applying" state. (Exceptions from hook callbacks are swallowed by the bridge, so this is
  not a guaranteed crash, but it is a real data race.)
- **Fix:** use a synchronized map / `ConcurrentHashMap<Integer,Integer>` for the fuzzy cache, and
  make `moduleUiDepth` an `AtomicInteger` (or remove it, see P2-19).

### P1-9 `HideSuggestedFeedItemsHook` hooks every bridge method of the parser and scans fields per item
- **Where:** `mods/feed/HideSuggestedFeedItemsHook.java:244-248` (`hookBridgeMethod` hooks all
  bridge overloads), `:49-67` (per-item `getDeclaredFields` + `setAccessible`), `:69-81`
  (`param.setResult(null)` for anything without a Media field)
- **Problem:** the hook is attached to *all* bridge methods of the class, not just the FeedItem
  parser, and the callback assumes every non-null result is a FeedItem union. Any unrelated
  bridged parse returning a model without a `Media` field is silently turned into `null` when
  suggestions are hidden. The field scan repeats reflection for every parsed item.
- **Impact:** unrelated parsing paths can start returning null (feed gaps / NPEs downstream),
  plus avoidable per-item reflection cost.
- **Fix:** filter by method name/signature (`unsafeParseFromJson` + FeedItem return type), verify
  `result` is an instance of the resolved FeedItem class, and cache the per-class field list.

### P1-10 `FollowingOnlyFeedHook` assumes the cached builder shape and a non-nested call
- **Where:** `mods/feed/FollowingOnlyFeedHook.java:85-93` (`builderArg`, `param.args[builderArg]`,
  `STATE.set`), `:97-99` (`STATE.remove`)
- **Problem:** `builderIndex()` can return `-1` for a stale/mismatched cached method and
  `param.args[-1]` throws on every feed request. The single `ThreadLocal<CallState>` is not a
  stack: a nested invocation of the builder overwrites the outer state and the inner after-hook
  removes it, so the outer request silently loses `pagination_source`.
- **Impact:** feature intermittently does nothing (or throws in the before hook) on the home feed.
- **Fix:** guard `builderArg < 0` (fall back to a fresh lookup), and use a per-thread stack
  (`Deque<CallState>`) instead of one slot.

### P1-11 `AirplaneModeHook` nulls the result of every `onRealtimeEvent` overload
- **Where:** `mods/extras/AirplaneModeHook.java:73-77`
- **Problem:** `hookAllMethods(handler, "onRealtimeEvent", …)` hooks every overload, and the
  callback unconditionally does `param.setResult(null)` without checking the return type. If any
  overload returns a primitive/object, the caller receives `null` (unboxing NPE / null deref),
  which the hook bridge cannot protect against because it is in the host frame.
- **Impact:** crash or broken realtime handling while "airplane mode" is on.
- **Fix:** only null results for `void` methods (`param.method.getReturnType() == void.class`),
  or hook the specific overload.

### P1-12 `IGNetworkInterceptor` early-returns for DM traffic, skipping every other drop rule
- **Where:** `mods/network/IGNetworkInterceptor.java:191-194`
- **Problem:** when `disableReelsExceptDM` is on, any `/api/v1/direct_v2/` request returns from
  the before hook. That also skips Meta AI, ad, analytics, seen, presence and screenshot drops for
  DM requests, even when those features are enabled.
- **Impact:** in DMs, ghost/seen, Meta AI removal, ad and analytics blocking silently stop
  working while that Reels option is enabled.
- **Fix:** don't return; restrict only the Reels checks (`if (!path.startsWith("/api/v1/direct_v2/")) { … reels rules … }`)
  and let the remaining rules run.

---

## P2 — hygiene / polish

### P2-1 Tracking-link feature reports "hooked" before anything is hooked
- **Where:** `mods/ads/TrackingLinkDisable.java:23`, with all hook failures swallowed at
  `:55, :71, :74, :91, :95`
- **Problem:** `FeatureStatusTracker.setHooked("DisableTrackingLinks")` runs first; every
  `findAndHookMethod` failure is ignored. The health UI reports success even when zero hooks
  installed.
- **Fix:** count successful hooks and set the status (or `setBroken`) at the end.

### P2-2 Header-button features report "hooked" unconditionally
- **Where:** `mods/ui/HideHeaderButtonsHook.java:44-45`
- **Problem:** both `HideThreadsButton` and `HideDmBlend` are marked hooked even when their flags
  are off and the id lookups return 0 (`:55-59`), i.e. nothing can ever be hidden.
- **Fix:** set the status per flag after `scan()` actually resolves the container id.

### P2-3 Id caches freeze after a partial lookup
- **Where:** `mods/ui/DistractionFreeUIHook.java:99` (`idsResolved = true` regardless),
  `mods/ui/ShareSheetCleanupHook.java:154`, `mods/ui/LockDirectMessagesHook.java:75`
- **Problem:** a lookup that fails on the first resume (view not inflated, wrong package yet) is
  cached as "not found" for the rest of the process, so the feature never recovers without an
  Instagram restart.
- **Fix:** only cache the ids that resolved non-zero; retry the missing ones on the next call.

### P2-4 `hookPagerTouch` marks itself done before verifying any hook
- **Where:** `mods/ui/DistractionFreeUIHook.java:215, :222`
- **Problem:** `pagerTouchHooked = true` is set before the two `hookMethod` attempts; if both
  fail (`n == 0`), the retry path is gone forever.
- **Fix:** set the flag only when `n > 0`.

### P2-5 Story ring color parsing in the per-ring hot path
- **Where:** `mods/ui/StoryTrayHook.java:64` (called per gradient build), `:87-98`
  (`parseColors`: `split` + `String.matches` compiles a regex every call), `:120-127`
  (`isCloseFriends` allocates a `float[3]`)
- **Problem:** this runs for every story ring created; `String.matches` recompiles a `Pattern`
  each time.
- **Fix:** precompile the pattern, cache the parsed colors keyed by the setting string, and reuse
  one HSV array.

### P2-6 `FeedPhotoZoomHook` re-resolves the id on every call despite the cache comment
- **Where:** `mods/feed/FeedPhotoZoomHook.java:49` (`sFeedLikeButtonId` "cached once resolved"),
  `:146` (unconditional assignment), `:145-155` (up to 6 subtree searches per attach)
- **Problem:** `ResIds` caches internally so it is cheap, but the static field is written on every
  call and the ancestor/subtree search runs on every `IgProgressImageView` attach (a component
  shared by feed, DM and stories).
- **Fix:** `if (sFeedLikeButtonId == 0) …` and cache the feed-row decision per view.

### P2-7 Persistent layout listeners that re-run `getIdentifier` on every layout
- **Where:** `mods/ui/SavedOnProfileHook.java:122-124`, `mods/ui/FancyBioFontHook.java:55-59`
- **Problem:** both listeners live as long as the window and call `getIdentifier` (and, for
  FancyBio, a recursive `input()` search) on every layout pass.
- **Fix:** resolve ids once and remove the listener when the target view is gone.

### P2-8 `MenuIcons` full-window walk on every pre-draw while a menu is open
- **Where: `mods/ui/MenuIcons.java:104-109` (pre-draw), `:134-161` (`applyUnsafe` BFS +
  two `getIdentifier` calls per pass)
- **Problem:** while any sheet is open, the whole window tree is walked at most every 80 ms, even
  when nothing changed; `start()` can also have several retry chains alive at once (`:72-83`).
- **Impact:** battery/jank while menus are open (short-lived, but frequent).
- **Fix:** resolve ids once, stop the walk after the first matching row set, and keep one retry
  chain.

### P2-9 Static activity reference never cleared
- **Where:** `mods/ui/UIHookManager.java:43-47`
- **Problem:** `currentActivity` holds the main `Activity` forever and is only refreshed on main
  activity create/resume; after a configuration change or finish it is stale. Everything that
  uses `dialogHost()` / `getCurrentActivity()` may act on the wrong window.
- **Fix:** update it from the lifecycle callbacks (including destroy) or use a weak reference.

### P2-10 Unbounded / stale state in `DataBackup`
- **Where:** `mods/media/DataBackup.java:120` (`PENDING`), `:128-141`
- **Problem:** if a restore never receives all pieces, the `String[]` (up to 2000 × 120 KB) stays
  in `PENDING` until the next restore clears it; there is no timeout.
- **Fix:** timestamp entries and drop them after a few minutes.

### P2-11 Clipboard rewrite drops everything but the first item and the label
- **Where:** `mods/ads/TrackingLinkDisable.java:32-38`
- **Problem:** `param.args[0] = ClipData.newPlainText("URL", cleaned)` replaces a multi-item clip
  (e.g. copied text + image URI) with a single plain-text item and loses the original label.
- **Fix:** rebuild the clip preserving all items, rewriting only text items.

### P2-12 Unchecked nullable string flag
- **Where:** `mods/ads/TrackingLinkDisable.java:118` (`!FeatureFlags.customShareDomain.isEmpty()`)
- **Problem:** the flag is a nullable `String` loaded from prefs; the rest of the codebase
  null-checks similar fields (`spoofAvatar`, `spoofBio`). A null value NPEs inside the hook.
- **Fix:** `customShareDomain != null && !customShareDomain.isEmpty()`.

### P2-13 After-hooks override results even when the original threw
- **Where:** `mods/extras/AccountLimitHook.java:33-35`, `mods/extras/ReelsControlsHook.java:62`,
  `mods/devops/DevOptionsUnlockHook.java:234-238`, `mods/media/MaxUploadQualityHook.java:56-60`,
  `mods/feed/PostCountSpoof.java:133-136`
- **Problem:** `param.setResult(...)` in `afterHookedMethod` without `param.hasThrowable()`
  converts a host exception into a fake success. The compat layer only restores the throwable if
  the callback itself throws.
- **Fix:** `if (param.hasThrowable()) return;` before overriding.

### P2-14 `LikeUndoHook` keeps an `Activity` in a delayed closure
- **Where:** `mods/misc/LikeUndoHook.java:263-285`
- **Problem:** the undo window runnable holds `act` (and views) strongly for `DELAY_MS` and then
  invokes the original like even if the activity was destroyed meanwhile.
- **Fix:** check `act.isFinishing()/isDestroyed()` before replaying, and drop the bar with the
  activity.

### P2-15 Theme flag check calls `isNightNow()` on every color resolution
- **Where: `mods/ui/theme/IgThemeEngine.java:55-58`, `:62-74`
- **Problem:** when `themeLightPresetId == -1`, `themeEnabled()` calls `isNightNow()` (activity
  lookup + `getConfiguration()`), and `themeEnabled()` is called from every hooked
  `getColor`/`resolveAttribute`/`remap` call.
- **Fix:** cache the night mode per activity/config, or compute it only on resume (it already
  changes the palette on mode flips).

### P2-16 `GhostStorySeenHook` keeps strong IG references and matches media ids by substring
- **Where:** `mods/ghost/GhostStorySeenHook.java:118-129` (`BLOCKED` holds `thisObject` and args),
  `:164` (`((String) e[3]).contains(mediaId)`)
- **Problem:** up to 80 blocked calls keep IG objects/activities alive, and a short media id can
  match a longer one ("12" matches "1234"), replaying the wrong seen report from "Mark as seen".
- **Fix:** match with a token boundary (split the fingerprint on `|` and compare exactly), and
  clear entries when the viewer/activity goes away.

### P2-17 Per-request status bookkeeping in the network hot path
- **Where:** `mods/network/IGNetworkInterceptor.java:151, :155, :210, :242, :251, :260`
- **Problem:** each request can take the synchronized `FeatureStatusTracker` sets/maps (6 lock
  acquisitions) just to record that a feature was seen.
- **Fix:** record once (guard with a boolean) or move the observation to a cheap volatile flag
  flushed later.

### P2-18 `FeedRefreshConfirmHook` can stack one confirm dialog per pull
- **Where:** `mods/feed/FeedRefreshConfirmHook.java:85-100` (proxy handler), `:120-140` (`ask`)
- **Problem:** there is no "dialog already showing" guard, so repeated pull-to-refresh gestures
  before the first dialog is answered create several dialogs (and several wrapped listeners).
- **Fix:** keep a pending flag / weak reference to the open dialog and ignore new pulls while it
  is showing.

### P2-19 Dead public API in the theme engine
- **Where: `mods/ui/theme/IgColorRemapEngine.java:49-97`
- **Problem:** `shouldSkipRemap`, `isModuleUiTarget`, `markModuleDialogView`, `withBypass`,
  `enterModuleUi`, `leaveModuleUi`, `applyRemapArg`, `remapIfChanged`, `sampleColor`,
  `remapResourceColor` have no callers anywhere in `app/src/main/java` (verified by grep).
  `moduleUiDepth` can therefore never become non-zero, so `isBypassing()`'s second condition and
  `isModuleUiView`'s tag check are effectively dead too.
- **Impact:** misleading code: the module-UI bypass appears to exist but is never armed.
- **Fix:** either wire `markModuleDialogView` into `IeDialog`/`GlassStyle` creation or delete the
  dead API and the `moduleUiDepth` field.

### P2-20 Dead classes
- **Where: `mods/ui/theme/ThemeRefresh.java`** (only referenced by
  `app/src/test/.../ThemeRefreshTest.java`; production callers call
  `IgThemeHook.refreshCurrentActivity()` directly, see `Xposed/Module.java:1004,1019,1035` and
  `utils/dialog/DialogUtils.java:3106,3184,3208`), and
  **`mods/ui/utils/ViewHookUtil.java`** (empty class, all code commented out).
- **Impact:** duplicated/obsolete refresh logic that is easy to mistake for the live path.
- **Fix:** delete both, or wire `ThemeRefresh.onPrefChanged` into the settings-sync receiver and
  remove the direct calls.

### P2-21 Log volume in the module
- **Where:** 1008 `ModuleLog.line` calls under `mods/`; `ModuleLog.line`
  (`utils/log/ModuleLog.java:65-84`) always does a stack walk, appends to the in-memory ring and
  writes logcat, while only `probe` is gated by `verbose`.
- **Examples on repeated paths:**
  `mods/ui/ProfileMenuHook.java:264` (every profile screen resolution),
  `mods/ghost/UnsentMessageResolver.java:150,156` (stage/candidate details),
  `mods/misc/FollowListExportHook.java:264` (pager),
  `mods/ui/BackLeavesHomeHook.java:75` (every Back key-up),
  `mods/ghost/GhostStorySeenHook.java:179` (mark-seen).
- **Impact:** logcat noise and string building in paths that run often; stack walk per line.
- **Fix:** gate per-event lines with `ModuleLog.probe`, and add a `probe(Supplier<String>)`
  overload so the message is not built when verbose is off.

### P2-22 Eager string building passed to gated logs
- **Where:** e.g. `mods/feed/HideSuggestedFeedItemsHook.java:95,121,133`,
  `mods/media/FeedVideoDownloadHook.java` (88 logging calls), `mods/media/StoryDownloadHook.java`
  (52), `mods/misc/CaptionCopyContextMenuHook.java` (36)
- **Problem:** the message (class names, lists, `t.getMessage()`) is concatenated before the
  call, so even suppressed debug lines cost allocations.
- **Fix:** the supplier overload above, or `if (ModuleLog.verbose) …`.

### P2-23 Duplicated helpers that should be shared utilities
- `findContext(Object)` reflection walk: `mods/media/PostDownloadContextMenuHook.java:733`,
  `mods/media/StoryDownloadHook.java:1255`,
  `mods/misc/CaptionCopyContextMenuHook.java:1077`.
- `activityOf(Context)` unwrap: `mods/misc/LikeUndoHook.java:224`,
  `mods/misc/FollowConfirmHook.java:211`, `mods/ui/ProfileMenuHook.java:752`,
  `mods/security/GlassStyle.java:98`, `mods/ui/LockedCollectionsHook.java:305`,
  `mods/media/ReelDownloadHook.java:462`.
- `isRecyclerView(Class)` superclass-name scan: `mods/media/ProfileDownloadAll.java:235`,
  `mods/feed/PostCountSpoof.java:419`.
- **Fix:** move these into `utils/` (e.g. `utils/ui/ViewUtils`, `utils/core/ReflectUtils`).

### P2-24 `new Handler(Looper.getMainLooper())` allocated per callback
- **Where:** 49 occurrences under `mods/`, e.g. `mods/media/DataBackup.java:174,250`,
  `mods/ghost/ChatExportHook.java:325,334`, `mods/media/DownloadSaveService.java:234,533,729`
- **Problem:** a new `Handler` per event instead of a shared static one.
- **Fix:** reuse the existing static main handlers (`FeedVideoDownloadHook.mainHandler`,
  per-class `MAIN`).

### P2-25 Main-thread file IO at service/startup entry points
- **Where:** `mods/media/DownloadSaveService.java:95-102` (`FrameSessionCache.cleanupOrphans`
  in `onCreate`: directory listing, `toRealPath`, deletes), `mods/misc/DeviceSpoofHook.java:188-206`
  (`syncOverrides` reads/writes JSON; called at Instagram start)
- **Problem:** disk work on the main thread of the service/app process.
- **Fix:** run both on a background executor and post only the result.

### P2-26 `PostCountSpoof` re-shows labels Instagram hid
- **Where:** `mods/feed/PostCountSpoof.java:255-262`
- **Problem:** `if (label.getVisibility() != VISIBLE) label.setVisibility(VISIBLE)` runs for every
  edited count, including counts IG intentionally hides (hidden like counts, zero view counts).
- **Fix:** only force visible when `c[k] > 0` and the label was visible before, or respect the
  model's `*_counts_disabled` flags for the view path too.

---

## Notes on what checked out clean

- The hook bridge (`compat/XposedBridge.invoke`, `compat/XposedBridge.java:107-141`) correctly
  isolates callback exceptions with legacy semantics.
- `FrameSessionCache` synchronizes all access to `ACTIVE` and bounds both entry counts and bytes.
- `AirplaneModeHook.MANAGERS` is correctly guarded by `synchronized (MANAGERS)` on both sides.
- `TerminatedExecutorGuard` checks `ex.isShutdown()` before swallowing the rejection.
- `ExpandCaptionsHook` balances its `ThreadLocal` depth in before/after.
- `DataBackup` restore receiver synchronizes `PENDING` and validates manifest/size limits.
- `DownloadRequestValidator` / `BrokerPayload` bound payload sizes and validate before parsing.
