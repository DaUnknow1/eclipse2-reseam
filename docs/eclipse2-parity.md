# Eclipse-2 → Reseam parity matrix

Target: `com.instagram.android` **457.0.0.55.73** (version code from the APKPure build).
Source: Eclipse-2 **0.9.1** (`upstream/`).
Legend: **Ported** = patch builds and applies on 457; **Partial** = some toggles ported;
**Pending** = declared but not gated; **N/A** = not portable, with a reason.

> This file is the human-readable view. The machine-readable source of truth is
> `apps/instagram/settings` — every setting declared there appears below.

## Areas

| Eclipse-2 area | Reseam patch | Settings section | Status | Notes |
|---|---|---|---|---|
| `mods/ads` | `ads.hideAds`, `links.cleanShareLinks` | Ads & tracking | Ported | Sponsored content; clipboard/share tracking params; custom share host |
| `mods/ghost` | `privacy.ghostMode`, `eclipse2.eclipse2Extras` | Ghost mode | Partial | DM/story/live seen, typing, screenshot notices, airplane mode ported; view-once replay, ephemeral keep pending |
| `mods/media` | `media.*`, `media.download.*` | Media & downloads | Partial | Resolution/autoplay base; Eclipse-2 downloader quality engine pending |
| `mods/feed` | `feed.*`, `eclipse2.eclipse2Feed` | Feed | Partial | Suggested/Threads units, full captions, community notes; plus upsells and zoom pending |
| `mods/piko` | `direct.*` | Messages | Pending | DM header buttons, chat locks, unsent log, export |
| `mods/ui` | `customization.*`, `navigation.*` | Appearance | Partial | Navigation bar and font; theme engine and menu injection pending |
| `mods/misc` | `interaction.disableDoubleTapLike`, `comments.copyComment` | Interactions | Partial | Copy caption, comment search, like undo pending |
| `mods/extras` | `eclipse2.eclipse2Extras` | App | Partial | Airplane mode ported; account limit, onboarding, swipe-to-camera pending |
| `mods/devops` | `dev.*`, `eclipse2.eclipse2BuildExpired` | Developer | Partial | Developer options, build-expired popup; config import/export pending |
| `mods/location` | `location.*` | Location | Pending | Location picker + spoof |
| `mods/network` | `links.cleanShareLinks` | Network | Partial | Tracking params and external links; analytics blocking pending |
| `mods/core` | `core.*` | Core | Ported | `TerminatedExecutorGuard` maps to the signature/startup patches |
| Post menu | `eclipse2.eclipse2MaxUploadQuality` | Post menu | Ported | Highest-quality upload path; playback speed and media info pending |
| Messages | `eclipse2.eclipse2HideNotesTray` | Messages | Partial | Notes tray; DM header buttons, locks, unsent log pending |
| Companion app | — | — | N/A | Separate APK; status/logs/backup/theme customiser have no patcher analogue |
| IPC / XSharedPreferences | — | — | N/A | Replaced by the Reseam settings store |
| DexKit runtime resilience | — | — | N/A | Replaced by versioned static targets |
| Module self-update | — | — | N/A | Manager handles bundle updates |

## Baseline (Reseam `patches/` fork)

Retargeted from IG 453 to 457. Verified by a full patch run:

| Result | Patches |
|---|---|
| Applied (31) | ads.hideAds, comments.copyComment, core.pushRegistration, core.signatureCheck, customization.cloneInstagram, customization.customFont, direct.hideInstants, explore.hideExploreGrid, feed.followingFeed, interaction.disableDoubleTapLike, interaction.followsYou, interaction.hideEngagementCounts, interaction.hideRepostButtons, links.cleanShareLinks, links.openLinksExternally, media.disableAutoplay, media.maxResolution, navigation.customizeNavigationBar, privacy.allowScreenshots, privacy.ghostMode, profile.hideProfileSuggestions, profile.hideThreadsBadge, reels.disableReelsSwiping, stories.disableStoryAutoAdvance, stories.hideStoryTray, stories.storyRingSize, plus the six Eclipse-2 ports below |
| Failed on 457 (5) | feed.hideFeedUnits, feed.likedPostsFeed, metaai.hideMetaAi, stories.hideStorySuggestions, media.download.downloadMedia |

The seven failures are upstream fingerprint drift, not port regressions. They are tracked here and
fixed by re-anchoring the queries against 457; a patch is not marked Ported until the run is clean.

## Verified Eclipse-2 ports on 457

Each of these was run with `--preset none --enable` and reported `applied`:

| Patch | Setting | Target (457) |
|---|---|---|
| `eclipse2.eclipse2Extras` | `Eclipse2GhostSettings.airplaneMode` | `RealtimeClientManager.startMqttClient`, `MainRealtimeEventHandler.onRealtimeEvent` |
| `eclipse2.eclipse2BuildExpired` | `Eclipse2DeveloperSettings.removeBuildExpiredPopup` | `strings("lockout_active")` + `FragmentActivity` |
| `eclipse2.eclipse2HideNotesTray` | `Eclipse2MessagesSettings.hideNotesTray` | Compose `invoke` using `DirectInboxNotesTray` |
| `eclipse2.eclipse2MaxUploadQuality` | `Eclipse2PostMenuSettings.maxUploadQuality` | string-table index `0x322`, table `LX/0000;->A00(I)String` |
| `eclipse2.eclipse2Feed` | `Eclipse2FeedSettings.expandCaptions`, `.hideCommunityNotes` | `strings(" [...]")` builder; `0xc2d475a` getter |
| `links.cleanShareLinks` | `LinkSettings.disableTrackingLinks` | clipboard, `Intent.putExtra`, `Bundle.putString` |
| `media.maxResolution` (fixed) | `MediaSettings.maxResolution` | IG 457 shared picker `(Integer, List, int)ImageUrl`; largest-area candidate |
| `interaction.followsYou` (fixed) | `FollowSettings.followsYouIndicator` | `UserDetailViewModel` methods taking `User` |

## IG 457 string tables

Many literals moved into one static `(int) -> String` method with a 7,006-case
`packed-switch`. A plain `strings("…")` query matches that table, not its users. The port uses
`tools/string_table_index.py` to resolve the case index, then:

```kotlin
val table = method("table") { strings("the literal"); params(Type.Int); returns(Type.String) }
val users = methods("users") { literals(index); calls(table); returns(Type.Boolean) }
```

Keep the tool next to the port so re-anchoring on the next IG release is a script run, not a
manual smali read.

## Not portable (expected)

- Eclipse-2's companion app (status, logs, backup, theme customiser screens).
- XSharedPreferences and the `utils/ipc` layer.
- Runtime DexKit lookups as an update-resilience mechanism.
- `LegacyModuleCheck`, module self-update, GitHub release checks.
- Hooks on methods that only exist in a non-primary IG process Reseam cannot instrument.
