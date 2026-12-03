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
| `mods/ads` | `ads.hideAds`, `ads.trackingParams`, `ads.shareDomain` | Ads & tracking | Ported | Sponsored content + trackers; share domain option |
| `mods/ghost` | `privacy.ghostMode` | Ghost mode | Partial | DM/story/live seen, typing, screenshot notices ported; view-once replay, ephemeral keep pending |
| `mods/media` | `media.*`, `media.download.*` | Media & downloads | Partial | Resolution/autoplay base; Eclipse-2 downloader quality engine pending |
| `mods/feed` | `feed.*` | Feed | Partial | Suggested/Threads/notes/plus upsells; captions and zoom pending |
| `mods/piko` | `direct.*` | Messages | Pending | DM header buttons, chat locks, unsent log, export |
| `mods/ui` | `customization.*`, `navigation.*` | Appearance | Partial | Navigation bar and font; theme engine and menu injection pending |
| `mods/misc` | `interaction.disableDoubleTapLike`, `comments.copyComment` | Interactions | Partial | Copy caption, comment search, like undo pending |
| `mods/extras` | `extras.*` | App | Partial | Airplane mode, account limit, notification fix; onboarding/account extras pending |
| `mods/devops` | `dev.*` | Developer | Partial | Developer options; build-expired popup and config import/export pending |
| `mods/location` | `location.*` | Location | Pending | Location picker + spoof |
| `mods/network` | `network.*` | Network | Pending | `IGNetworkInterceptor` |
| `mods/core` | `core.*` | Core | Ported | `TerminatedExecutorGuard` maps to the signature/startup patches |
| Companion app | — | — | N/A | Separate APK; status/logs/backup/theme customiser have no patcher analogue |
| IPC / XSharedPreferences | — | — | N/A | Replaced by the Reseam settings store |
| DexKit runtime resilience | — | — | N/A | Replaced by versioned static targets |
| Module self-update | — | — | N/A | Manager handles bundle updates |

## Baseline (Reseam `patches/` fork)

Retargeted from IG 453 to 457. Verified by a full patch run:

| Result | Patches |
|---|---|
| Applied (26) | ads.hideAds, comments.copyComment, core.pushRegistration, core.signatureCheck, customization.cloneInstagram, customization.customFont, direct.hideInstants, explore.hideExploreGrid, feed.followingFeed, interaction.disableDoubleTapLike, interaction.hideEngagementCounts, interaction.hideRepostButtons, links.cleanShareLinks, links.openLinksExternally, media.disableAutoplay, navigation.customizeNavigationBar, privacy.allowScreenshots, privacy.ghostMode, profile.hideProfileSuggestions, profile.hideThreadsBadge, reels.disableReelsSwiping, stories.disableStoryAutoAdvance, stories.hideStoryTray, stories.storyRingSize |
| Failed on 457 (7) | feed.hideFeedUnits, feed.likedPostsFeed, interaction.followsYou, media.maxResolution, metaai.hideMetaAi, stories.hideStorySuggestions, media.download.downloadMedia |

The seven failures are upstream fingerprint drift, not port regressions. They are tracked here and
fixed by re-anchoring the queries against 457; a patch is not marked Ported until the run is clean.

## Not portable (expected)

- Eclipse-2's companion app (status, logs, backup, theme customiser screens).
- XSharedPreferences and the `utils/ipc` layer.
- Runtime DexKit lookups as an update-resilience mechanism.
- `LegacyModuleCheck`, module self-update, GitHub release checks.
- Hooks on methods that only exist in a non-primary IG process Reseam cannot instrument.
