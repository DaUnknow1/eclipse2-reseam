# Eclipse-2 → Reseam parity matrix

Target: `com.instagram.android` **457.0.0.55.73** (version code from the APKPure build).
Source: Eclipse-2 **0.9.1** (`upstream/`).
Legend: **Ported** = patch builds and applies on 457; **Partial** = some toggles ported;
**Pending** = declared but not gated; **N/A** = not portable, with a reason.

> This file is the human-readable view. The machine-readable source of truth is
> `apps/instagram/settings` — every setting declared there appears below.
>
> **Coverage:** 115 Eclipse-2 settings declared, **40 read by a patch** (the rest are declared but
> not yet wired), 39 patches apply on IG 457, 4 are still drifted.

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
| `mods/extras` | `eclipse2.eclipse2Extras` | App | Partial | Airplane mode ported; account limit blocked by a codegen limit on the 457 check, onboarding/swipe-to-camera pending |
| `mods/devops` | `dev.*`, `eclipse2.eclipse2BuildExpired` | Developer | Partial | Developer options, build-expired popup; config import/export pending |
| `mods/location` | `eclipse2.eclipse2Location` | Location | Ported | Coordinates from settings; app-side Location getters redirected |
| `mods/network` | `links.cleanShareLinks`, `eclipse2.eclipse2Network` | Network | Ported | Tracking params, analytics, ads, ghost seen/story/live, last-seen, Explore/comments, Discover people |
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
| Applied (39) | the Reseam Instagram base plus the Eclipse-2 ports below; downloads (feed, story, voice, Instants) now apply, with the Reels menu skipped |
| Failed on 457 (4) | feed.hideFeedUnits, feed.likedPostsFeed, metaai.hideMetaAi, stories.hideStorySuggestions |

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
| `eclipse2.eclipse2FeedUfi` | `Eclipse2FeedSettings.hideFeedShareButton`, `.hideFeedSaveButton`, `.hideFeedRepostButton`, `.hideFeedLikeCount` | `MediaUfiUiState` constructors; toString labels resolve the obfuscated booleans |
| `eclipse2.eclipse2ViewOnce` | `Eclipse2GhostSettings.isGhostViewOnce`, `.permanentViewMode` | `direct_v2/visual_threads/%s/item_seen/` + `raven_media`; `archived_media_timestamp` parser |
| `eclipse2.eclipse2Location` | `Eclipse2LocationSettings.spoofLocation` (+ lat/lng) | redirected `Location.getLatitude/getLongitude/isFromMockProvider` call sites |
| `eclipse2.eclipse2HeaderButtons` | `Eclipse2ProfileSettings.hideThreadsButton`, `Eclipse2MessagesSettings.hideDmBlend` | view-tree pass on `right_action_bar_buttons` / `header_right_buttons` |
| `eclipse2.eclipse2Network` | ghost seen/story/view-once/live, spoof last seen, keep ephemeral, analytics, ads, Explore/comments, Discover people, distraction-free feed/stories/reels, Meta AI requests | `TigonServiceLayer.startRequest` + URL-field rewrite |
| `media.download.downloadMedia` (fixed) | `Eclipse2DownloadSettings.enablePostDownload`, `.enableReelDownload`, `.enableStoryDownload` | 457 feed menu signature; Reels helper still unresolved and skipped |
| `media.download.downloadInstants` (fixed) | `.saveInstants` | 457 Compose screen disambiguated |
| `navigation.customizeNavigationBar` (extended) | `Eclipse2NavigationSettings.hideTab*` | tab filter in the NavigationBar extension |
| `stories.disableStoryAutoAdvance` (extended) | `Eclipse2StoriesSettings.disableStoryFlipping` | Eclipse-2 switch covers the Reseam setting |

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
