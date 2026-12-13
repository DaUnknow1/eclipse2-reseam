# Companion app code audit

Scope: `app/src/main/java/io/github/somilkhan/instaeclipse2` excluding `mods/`, branch
`wip/atlas-9174-verify`. Read-only audit: no source file was modified.

Method: read the lifecycle-sensitive screens in full (`MainActivity`, the four fragments,
`AppearanceActivity`, `ThemeCustomizerActivity`, `UpdateManagerActivity`, the glass views,
`Logging`, `LoggingFragment`, `SettingsManager`, `StoryCache`, the IPC/settings providers and the
persistence helpers), then grep the whole tree for the usual bug shapes (empty/swallowed catches,
`postDelayed` without `removeCallbacks`, animators without `cancel`, static mutable state,
unchecked `get(index)`, `commit()` results ignored, hard-coded package names).

What is already clean: no Kotlin files (so no `!!`), no `getActivity().x()` chains without an
`instanceof` guard, no `printStackTrace`, zero `TODO`/`FIXME`/`HACK`/`XXX` markers in the companion
tree, and the big fragments guard almost every async callback with `isAdded()` / `getView() == null`
/ generation counters.

## Counts

| Priority | Count |
|----------|-------|
| P0 (crash / data loss) | 0 |
| P1 (wrong behaviour) | 6 |
| P2 (polish / robustness) | 32 |

No unconditional crash or data-loss path was found. The P1 items are functional bugs, one of them
an edge-case crash.

---

## P1

### P1-1 Prefs request in `FeaturesFragment.onResume` is not addressed to the installed package
`fragments/FeaturesFragment.java:4195-4198`

The request Intent has no `setPackage`, so `IpcSecurity.requestReply` falls back to
`CommonUtils.IG_PACKAGE_NAME` (`utils/core/IpcSecurity.java:47`), i.e. always
`com.instagram.android`. On a device that only has a clone (`com.myinsta.android`, Instafel, …),
`ModuleReplies.request` returns `null` because that host is not installed/trusted
(`utils/ipc/ModuleReplies.java:49-50`), so the Features tab never receives the live prefs reply
and silently shows stale/empty data. `HomeFragment.pingModule` does it correctly with
`activePackage` (`fragments/HomeFragment.java:1255`).

Impact: no settings sync from Instagram to the companion on clone-only installs.
Fix: resolve the active/installed supported package (same helper as Home's `pickActivePackage`)
and `setPackage` it, or iterate installed targets.

### P1-2 Config export targets only the official package
`fragments/FeaturesFragment.java:3820-3824` (`request.setPackage("com.instagram.android")`)

Same root cause as P1-1: on a clone install the export request is broadcast to a package that
isn't installed, so no reply ever arrives and the export dialog just never opens (the 30 s pending
timeout is the only feedback).

Fix: address the running/active host package; keep the official package as a fallback only.

### P1-3 "Restore default config" broadcasts only to the official package
`fragments/FeaturesFragment.java:3840` (`broadcast.setPackage("com.instagram.android")`)

The user gets the "default config restored" toast (`:3843`) even though a clone never received the
broadcast. Wrong-success feedback plus a no-op restore.

Fix: use `CommonUtils.broadcastToInstagram(...)` (which already walks all trusted installed
packages) instead of a hand-built targeted intent.

### P1-4 Restore writes are `apply()`d after the per-key broadcasts
`fragments/FeaturesFragment.java:205-207` and `fragments/HomeFragment.java:1211-1213`

Each restored key is broadcast to Instagram first and the companion's own cache is only
`apply()`d afterwards (asynchronous disk write). Everywhere else in these files writes use
`commit()` on purpose (e.g. `FeaturesFragment.java:2817`, `HomeFragment.java:1120`) because the
file is read cross-process and must be durable. If the process is killed right after the restore,
Instagram has the new values but the companion copy still has the old ones, and the next sync can
push the old values back.

Impact: restored settings can be lost or reverted; the UI can also read stale values before the
async write lands.
Fix: `commit()` the editor before sending the broadcasts.

### P1-5 Applying staged changes has the same broadcast-before-write ordering
`fragments/FeaturesFragment.java:4161-4172`

`commitStagedChanges` loops over the staged map, broadcasts each key, and only then calls
`editor.apply()`. Same failure mode as P1-4, plus the in-memory cache is only updated at the end,
so anything that reads the prefs from the broadcast's side effects sees old values.

Fix: write with `commit()` first, then broadcast.

### P1-6 Unchecked index in the Material "Detected versions" dialog
`fragments/HomeFragment.java:2172` (`installedPackages.get(selectedIndex[0])`)

`selectedIndex` starts as `installedPackages.indexOf(activePackage)`, which is `-1` if the active
package is not in the list (list refreshed after an uninstall, active package removed, stale
dialog). `setSingleChoiceItems(labels, -1, …)` is legal and leaves the selection at -1, so tapping
"Use this" throws `IndexOutOfBoundsException`. The Glass counterpart guards it
(`fragments/HomeFragment.java:2144`).

Fix: `if (idx < 0 || idx >= installedPackages.size()) return;` like the Glass path.

---

## P2

### Lifecycle / leaks

1. `MainActivity.java:68,146,178` – `launchFlight` is set to `true` and never reset (only
   assignments in the file). Consequences: the cold-start entrance gate at `:1065`
   (`!launchFlight`) is permanently off for the Activity's lifetime, and prewarming keeps the
   1900 ms delay from `:311` long after the splash is gone. Reset it when the launch timeline ends
   (`MainActivity.java:809-819`) or when `cancelSplash()` runs.
2. `MainActivity.java:49` – `hostStarted` is written at `:906` and `:912` but never read: dead field.
3. `ui/glass/IosSwitch.java:57,113-118` – `SpringAnimation`s are never cancelled on detach (the
   class has no `onDetachedFromWindow`). A running spring keeps a frame callback on a detached view
   until it settles; add `onDetachedFromWindow` that calls `posSpring.cancel()` / `pressSpring.cancel()`.
4. `ui/glass/WavyProgressView.java:84-98` – motion settings are read only in `onAttachedToWindow`.
   Turning animations off later leaves the infinite animator running until the view is detached;
   observe the setting or stop the animator in `onWindowVisibilityChanged`.
5. `utils/toast/CustomToast.java:380-398` – the details sheet `Dialog` is built with the Activity
   context and is never dismissed when the Activity is destroyed. If the user leaves while it is
   open, the Activity leaks through the dialog window. Dismiss it in an
   `OnAttachStateChangeListener`/lifecycle observer.
6. `utils/dialog/DialogUtils.java:51` – `private static AlertDialog currentDialog` keeps the last
   dialog (and its Activity context) alive process-wide. Nothing dismisses it on Activity destroy.
   A destroyed Instagram activity stays reachable until the next menu is opened.

### State handling

7. `ui/theme/ThemeCustomizerActivity.java:117,331-334,342-345` – when the enable switch is off,
   `onColorPicked`/`selectPreset` call `enableSwitch.setChecked(true)`, which synchronously fires
   the listener at `:117` (`persist()`), and then they call `persist()` again. Result: two
   broadcasts, two "Theme saved" toasts per action. Detach the listener around the programmatic
   set, or drop the explicit `persist()`.
8. `ui/theme/ThemeCustomizerActivity.java:70,327,348-351` – `pendingSlotKey` is not saved in
   `onSaveInstanceState` (only the two expand flags at `:183-188`). After a rotation the restored
   color dialog applies its result to `pendingSlotKey == null`, so the picked color is silently
   discarded.
9. `fragments/FeaturesFragment.java:109` – `stagedChanges` is a plain field and the fragment has no
   `onSaveInstanceState`: rotation/recreation silently drops every staged toggle.
10. `utils/media/StoryCache.java:63-65` – `loaded = true` is set before the read succeeds; a failed
    read is never retried for the life of the process.
11. `utils/media/StoryCache.java:136-149` – `has(id)` is checked outside the lock, then the entry is
    added under the lock: two concurrent captures of the same story create duplicate entries and
    index rows.
12. `utils/media/StoryCache.java:175-180` – `entries()` does not prune, although the class doc says
    the cache is pruned on every access; expired/oversized entries stay visible until a capture.

### Async correctness

13. `utils/core/SettingsManager.java:23-29` – `init(null)` dereferences `context` when `prefs` is
    still null (NPE). `saveAllFlags()` (`:60-61`) and `loadAllFlags` (`:331-333`) also assume the
    prefs were initialized. Add an explicit null guard/early return.
14. `utils/update/UpdateController.java:39,69,93` – the `task` `Future` is assigned but never read or
    cancelled: a running check cannot be cancelled, and `cancelDownload()` (`:108`) only flips a
    flag the network loop polls between reads.
15. `utils/update/UpdateManagerActivity.java:114-121` – `onUpdateState` is invoked on every
    download progress post (~150 ms) and re-renders the whole changelog
    (`SafeMarkdown.render` + `guardLinks`) and calls `installedVersion()` (a PackageManager binder
    call, `:115`) each time. Cache the static parts and update only progress/status.
16. `utils/update/UpdateChecker.java:34-44` – the listener returns at `:36` while the state is
    CHECKING/IDLE without detaching, so it stays attached for the whole check (the WeakReference
    prevents a leak, but every resume installs another listener over the previous one).
17. `utils/core/CacheAutoClear.java:64-66` – `lastClear` is stamped before knowing whether the
    cache is over the limit, so a background event below the limit suppresses a real clear for the
    next 30 s. Also `installed = true` at `:42` before `registerActivityLifecycleCallbacks`: if the
    registration throws, auto-clear is disabled forever.

### Persistence / silent failures

18. `fragments/FeaturesFragment.java:2817,2828,2936`, `fragments/HomeFragment.java:1120,1129`,
    `ui/theme/ThemeCustomizerActivity.java:275,301` – every `commit()` result is ignored. On a full
    disk the switch/UI shows the new value but nothing was persisted. At minimum log/notify on
    `false`.
19. `utils/ghost/UnsentLog.java:105-131` – after `finishWrite()` the snapshot is verified by
    re-reading it; if that verification fails, the catch calls `atomic.failWrite(null)` and reports
    FAILED although the file was already replaced. Callers (e.g. `removeEntryFrom`) then keep an
    entry that no longer exists on disk.
20. `utils/users/WatchlistStore.java:252-261` – `remove()` deletes the per-profile file even when
    saving the index failed (the exception is swallowed at `:257`), leaving the index pointing at a
    deleted profile.

### Edge cases

21. `utils/log/Logging.java:460-467` – IPC truncation slices by char count and can cut a surrogate
    pair in half, sending an invalid string over the broadcast.
22. `utils/ui/AvatarLoader.java:34-35,46-53` – fixed pool with an unbounded queue and non-daemon
    threads, and no in-flight de-duplication: the same URL requested by several views is fetched
    several times.
23. `fragments/HomeFragment.java:1088` – `v6Ring.setProgress(on / 4f)` hard-codes the toggle count
    instead of `V6_TOGGLE_KEYS.length` (the repo's "nothing hard-coded" rule).

### Structure / dead code / duplication

24. `utils/core/BackgroundAccess.java` – whole class is never referenced anywhere in `app/src`
    (verified by grep). The battery-optimisation prompt it implements is dead code.
25. `ui/glass/GlassSheet.java` – never referenced (the javadoc says it is kept "for future
    callers", so this is dead-by-design, but it is still dead weight in the build).
26. `utils/core/HookInstallCoordinator.java` – referenced only by
    `app/src/test/.../HookInstallCoordinatorTest.java`, not by production code.
27. `fragments/FeaturesFragment.java:4192` – `IntentFilter filter` is created and never used.
28. `makeLocalCacheWorldReadable()` is duplicated three times with the same body:
    `fragments/FeaturesFragment.java:3623`, `fragments/HomeFragment.java:1452`,
    `ui/theme/ThemeCustomizerActivity.java:318`. The SAF path→filesystem-path normalisation is also
    duplicated (`fragments/FeaturesFragment.java:277-280` vs `:305-310`).
29. `ui/glass/Fonts.java:15-21` – `inter()` builds a new `Typeface` on every call; it is called from
    `onBindViewHolder` (`fragments/FeaturesFragment.java:759-782`), i.e. on every recycled row bind.
    Cache per weight.

### Exception handling

30. `fragments/FeaturesFragment.java:211`, `fragments/HomeFragment.java:1219`,
    `utils/root/RootUi.java:152` – `requireContext()`/`getString()` is called inside a `catch`
    block. If the fragment is detached, the catch throws `IllegalStateException` and replaces the
    original, handled error with a crash. Capture the context/strings before the try, or guard
    with `isAdded()`.
31. `fragments/FeaturesFragment.java:210-211` and `fragments/HomeFragment.java:1218-1219` –
    `IeToast.makeText(ctx, e.getMessage(), …)`: `getMessage()` is null for many JSON/IO
    exceptions, and `IeToast.show()` silently drops a null text (`utils/toast/IeToast.java:50`), so
    the failure is invisible. Fall back to a generic string.
32. `utils/update/UpdateManagerActivity.java:215` – the Activity mutates `controller.state`
    directly (`controller.state = UpdateController.State.AVAILABLE`). `UpdateController` documents
    its state as main-thread single-writer; a second writer in the UI makes the transitions
    impossible to reason about. Add a controller method instead.
