# Gesture hooks mapping

There is no `GestureHooks` class in this codebase (verified: no class declaration
matches that name under `app/src/main/java`). Gesture behaviour lives in the
classes below. This document only maps names to behaviour — it renames nothing.
Every install line was verified by grep against the current source; line numbers
are for the cites shown and will drift as files change.

Install lines live in
`app/src/main/java/io/github/somilkhan/instaeclipse2/Xposed/Module.java`
unless a row says otherwise.

Owner-approved 2026-12-13 (delivery report section G, decision 7-A): the mapping
below is accepted as the correct record of gesture behaviour; no classes renamed.

| Gesture | Class | Source file | Install evidence |
|---|---|---|---|
| Double-tap (feed and reels like) | `DisableDoubleTapLikeHook` | `mods/misc/DisableDoubleTapLikeHook.java` | `Module.java:693` — `new DisableDoubleTapLikeHook().install(dexKitBridge, lpparam.classLoader)`, skip-gated in its own try |
| Double-tap (comments and DMs extension of the above) | `DoubleTapExtrasHook` | `mods/misc/DoubleTapExtrasHook.java` | `Module.java:699` — `new ...DoubleTapExtrasHook().install(dexKitBridge, lpparam.classLoader)`, skip-gated in its own try |
| Hold-to-speed (chosen playback speed re-applied per video; hold-side tracking via `Activity.dispatchTouchEvent`) | `PlaybackSpeedHook` | `mods/media/PlaybackSpeedHook.java` | `Module.java:546` — `new ...PlaybackSpeedHook().install(dexKitBridge, hostClassLoader)`, skip-gated in its own try |
| Long-press zoom on feed photos, gated | `FeedPhotoZoomHook` | `mods/feed/FeedPhotoZoomHook.java` | `Module.java:706` — `new FeedPhotoZoomHook().install(lpparam.classLoader)`, skip-gated in its own try. The class itself is also gated: it returns early unless `FeatureFlags.enablePhotoZoom` is on (`FeedPhotoZoomHook.java:75`), and the long-press handler re-checks the flag plus feed-row identity (`FeedPhotoZoomHook.java:80`) |
| DM thread header/title long-press (chat actions menu) | `ConversationMenuHook` | `mods/ghost/ConversationMenuHook.java` | `Module.java:371` — `ConversationMenuHook.install()`, in its own try and not skip-gated. Title gesture: a `View.performLongClick` hook for registered title views (`ConversationMenuHook.java:61`) plus `HeaderGestureBinding` (`ConversationMenuHook.java:118`) |
| DM thread header menu button (tap) and Compose-header long-press fallback | `ThreadHeaderMenu` | `mods/ghost/ThreadHeaderMenu.java` | **Not installed.** No install line in `Module.java` and no public `install()` entry point. Features register entries with `ThreadHeaderMenu.add(...)` (`ThreadHeaderMenu.java:50`); the menu button opens on tap (`ThreadHeaderMenu.java:173`), and `add()` lazily installs the header long-press fallback (`installHeaderLongPress`, `ThreadHeaderMenu.java:78`) only when no header View exists. Current callers: `ChatExportHook.java:140`, `JumpToFirstMessageHook.java:67`, `JumpToFirstMessageHook.java:72`, `ReadReceiptChatHook.java:92` |
| Inbox long-press | `UIHookManager` (`performLongClick` hook) | `mods/ui/UIHookManager.java` | Hook installed at `UIHookManager.java:229` inside `mainActivity()` (`UIHookManager.java:174`), reached from `Module.java:301` (`instagramUI.mainActivity(hostClassLoader)`, skip-gated as `instagramUI`). It only acts on the inbox/direct-tab view ids and consumes the event (`UIHookManager.java:229-242`) |
| Tap entry (thread-menu button or its Compose fallback), tap again to stop | `JumpToFirstMessageHook` | `mods/ghost/JumpToFirstMessageHook.java` | `Module.java:574` — `new ...JumpToFirstMessageHook().install()`, skip-gated in its own try. The action itself is registered via `ThreadHeaderMenu.add(a, "jump", ...)` (`JumpToFirstMessageHook.java:67` and `:72`) |
| Click hooks (manual-play overlay clicks) | `DisableVideoAutoPlayHook` | `mods/misc/DisableVideoAutoPlayHook.java` | `Module.java:740` — `new DisableVideoAutoPlayHook().handleAutoPlayDisable(dexKitBridge)` (entry point is `handleAutoPlayDisable`, not `install()`), skip-gated in its own try. Click interception: `View.performClick` / `View.callOnClick` (`DisableVideoAutoPlayHook.java:194-195`), gated on `FeatureFlags.disableVideoAutoPlay` |

## Notes

- Skip-gated rows use the one-line own-try install form in `Module.java`;
  `ConversationMenuHook` (`Module.java:371`) is the exception in this list —
  it has its own try but no `skip(...)` gate.
- `ThreadHeaderMenu` is the only class in this mapping that is **not
  installed** from `Module.java`. Recording it as installed would be wrong:
  grep finds no `ThreadHeaderMenu` install line there.
