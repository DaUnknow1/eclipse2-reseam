<div align="center">
  <img src="docs/images/hero.png" alt="Eclipse 2 on a phone, showing the Home and Features screens in light and dark themes" width="100%" />

  <p>
    <a href="https://github.com/somilkhan/Eclipse-2/releases/latest"><img alt="GitHub Release" src="https://img.shields.io/github/v/release/somilkhan/Eclipse-2?style=for-the-badge&logo=github&color=1a1a2e&labelColor=0d0d0d"/></a>
    <a href="https://github.com/somilkhan/Eclipse-2/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/somilkhan/Eclipse-2?style=for-the-badge&logo=github&color=1a1a2e&labelColor=0d0d0d"/></a>
    <a href="LICENSE"><img alt="License: GPL-3.0" src="https://img.shields.io/badge/License-GPL--3.0-5856D6?style=for-the-badge&labelColor=0d0d0d"/></a>
    <a href="https://t.me/Eclipse2discussion"><img alt="Telegram" src="https://img.shields.io/badge/Telegram-Community-26A5E4?style=for-the-badge&logo=telegram&labelColor=0d0d0d"/></a>
  </p>

  <p>
    <a href="#screenshots">Screenshots</a> •
    <a href="#features">Features</a> •
    <a href="#compatibility">Compatibility</a> •
    <a href="#installation">Installation</a> •
    <a href="#faq">FAQ</a> •
    <a href="#license">License</a>
  </p>
</div>

Eclipse 2 is an Xposed module for Instagram on Android 9 and newer, built on the modern libxposed API 102. It adds privacy switches, media downloads, feed cleanup and theming, all controlled from a menu inside Instagram, plus a companion app for status, logs, settings backup and themes.

Long-press the Explore (search) tab in Instagram and the Eclipse 2 menu slides up — most switches apply right away. The companion app shows whether the module is running, keeps logs, backs up settings, edits themes, and can patch Instagram for unrooted phones (see [Installation](#installation)).

**[Download the latest APK](https://github.com/somilkhan/Eclipse-2/releases/latest)** · [Telegram community](https://t.me/Eclipse2discussion) · If Eclipse 2 is useful to you, a star on this repo helps other people find it.


It finds what it needs inside Instagram at runtime with [DexKit](https://github.com/LuckyPray/DexKit), so most features keep working after Instagram updates without a new module release.
> Eclipse 2 was called InstaEclipse 2 until version 0.8.4. It continues [InstaEclipse](https://github.com/Xposed-Modules-Repo/ps.reso.instaeclipse) by [ReSo7200](https://github.com/ReSo7200) and keeps its full history — see [MAINTAINERS.md](MAINTAINERS.md) and [NOTICE](NOTICE). It has its own package name (`io.github.somilkhan.instaeclipse2`), so it installs next to the original; settings do not carry over, so back them up in the old app and restore them here.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/images/home-light.png" width="230" alt="Home screen, light theme"/><br/><sub><b>Home</b></sub></td>
    <td align="center"><img src="docs/images/home-dark.png" width="230" alt="Home screen, dark theme"/><br/><sub><b>Home, dark</b></sub></td>
    <td align="center"><img src="docs/images/features-light.png" width="230" alt="Features screen, light theme"/><br/><sub><b>Features</b></sub></td>
    <td align="center"><img src="docs/images/features-dark.png" width="230" alt="Features screen, dark theme"/><br/><sub><b>Features, dark</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/theme-light.png" width="230" alt="Theme customizer, light theme"/><br/><sub><b>Themes</b></sub></td>
    <td align="center"><img src="docs/images/theme-dark.png" width="230" alt="Theme customizer, dark theme"/><br/><sub><b>Themes, dark</b></sub></td>
    <td align="center"><img src="docs/images/logs-dark.png" width="230" alt="Logs screen, dark theme"/><br/><sub><b>Logs</b></sub></td>
    <td align="center"><img src="docs/images/help-light.png" width="230" alt="Help screen, light theme"/><br/><sub><b>Help</b></sub></td>
  </tr>
</table>

<sub>Screenshots from the app's own screenshot tests, not a phone — sample data, and glass blur is stronger on a real device than the test renderer draws.</sub>

---

## Installation

Download Eclipse 2 from [**Releases**](https://github.com/somilkhan/Eclipse-2/releases/latest), then follow the path for your phone.

### Rooted, with LSPosed

Needs a framework with libxposed API 102: [Vector](https://github.com/JingMatrix/Vector/releases/latest) 2.2+ (JingMatrix's LSPosed, renamed) or official LSPosed 2.1+.

1. Install Eclipse 2 from the APK.
2. In the Vector/LSPosed manager: Modules → enable Eclipse 2 → tick Instagram.
3. Force-stop Instagram and open it again.
4. Long-press the Explore (search) tab to open the menu.

> [!CAUTION]
> Using Hide My Applist? Do not hide Eclipse 2 from Instagram — it reads its menu text from its own app, and hiding it makes the text go missing and features stop working.

### No root — patch inside Eclipse 2 (or with LSPatch yourself)

**Primary: the in-app patcher.** Eclipse 2 ships an embedded patcher, so no separate patching app is needed:

1. Install Eclipse 2 from the APK.
2. Open Eclipse 2 → **Help → LSPatch**, pick a clean, single Instagram APK file (a checked build from [Compatibility](#compatibility) works well), and tap Patch. The patched APK is produced on your phone and passes the app's own verify step before it is offered.
3. Install the patched APK and log in. One honest caveat: it is signed with the patcher's built-in signing key, which differs from Instagram's official signature — installing it *over* the official Instagram will fail, so the official app has to be uninstalled first.
4. Long-press the Explore (search) tab to open the menu.

**Alternative: patch it yourself with LSPatch.** Still works if you prefer managing modules yourself — needs [JingMatrix's LSPatch](https://github.com/JingMatrix/LSPatch/releases/latest) 1.0+ (API 102). In LSPatch, patch Instagram (Manager mode lets you toggle modules without re-patching), install the result, then enable Eclipse 2 under Manage. Instagram patched with an older LSPatch has to be patched again.

### Updates

Open the companion app → **Help → About → Check for updates** (it also checks automatically, at most once every 6 hours). You see the version, release notes and progress before anything downloads. Before Android's install prompt, the app verifies the download's SHA-256 against the published checksum, that it is Eclipse 2, newer than yours, and signed with the same key — anything failing is deleted. Nothing installs without your tap; **Later** snoozes for 3 days. The [Releases page](https://github.com/somilkhan/Eclipse-2/releases/latest) button is always there as a manual fallback.

---

## Using it

- **Menu:** long-press the Explore (search) tab. Search at the top jumps straight to a setting; sections show how many of their switches are on, and Back steps back one page at a time.
- **Chat tools:** open any chat and tap the Eclipse 2 button next to the back arrow (export, jump to first message, and more).
- **Story tools:** open a story and tap its ⋯ menu for Story Info, links, mentions and results.

---

## Features

Everything is a switch in the in-Instagram menu (and most are in the companion app too). Full per-feature list: [feature registry](docs/features/REGISTRY_REPORT.md).

- **Ghost Mode** — hide DM seen / typing / story views / live presence, screenshot bypass, view-once unlock, last-seen spoof, airplane mode, ghost icon
- **Messages** — chat export, jump to first message, unsent-message log, edit history, voice downloads, keep disappearing messages, hide chats/notes/call buttons, per-chat read receipts
- **Stories** — story info (times, music, location, poll results, mentions), copy story links, viewer search, whole-highlight download, custom ring size and ring color (including the home tray), hide tray items
- **Reels** — force quality, playback speed, slow-motion hold, seek bar, auto-scroll, scrolling lock, disable repost, resume position
- **Downloads & media** — posts, reels, stories, profile pictures, whole profiles, audio-only, media info, copy image/link, share-to-download, story cache, max upload quality, per-account download folders
- **Feed** — following-only feed, hide suggestions (with a safety valve), hide liked/Threads promos, exact dates, full captions, photo zoom, disable autoplay, hide post buttons
- **Profiles & social** — confirm follow/unfollow/like, comment search and export, copy comments/captions, GIF/image saving, followers export and history, profile spoofing + analyzer with watchlist, lock Saved collections
- **Navigation & privacy** — hide/reorder tabs, startup tab, app and DM locks, block ads and tracking, strip tracking links, remove Meta AI, location spoofing, device spoofing
- **Appearance** — eight themes (light and dark) or your own colors, custom font and emoji, themed menus
- **Focus** — turn off Stories/Feed/Reels/Explore/Comments, Extreme mode, timed Focus Lock
- **Tools** — developer options panel, backup/restore, crash reports, auto cache clear, unlimited accounts, external downloader
- **Companion app** — home status, feature search, built-in updater (checksum + signature verified), live logs, in-app non-root patcher, 18 languages

How it survives Instagram updates: Eclipse 2 uses [DexKit](https://github.com/LuckyPray/DexKit) to find what it needs at runtime instead of relying on class names that change every build, so most features keep working after an Instagram update without a new module release.

---

## Compatibility

| | |
|---|---|
| **Instagram** | `457.0.0.55.73` (stable) — device-tested 2026-12-13 · `458.0.0.0.67` (alpha) — checked offline only. Get a checked build on [APKMirror](https://www.apkmirror.com/apk/instagram/instagram-instagram/instagram-457-0-0-55-73-release/) rather than the Play Store build. Full history: [COMPATIBILITY_MATRIX.md](docs/COMPATIBILITY_MATRIX.md) |
| **Android** | 9 and newer |
| **Framework** | libxposed API 102 only: [Vector](https://github.com/JingMatrix/Vector/releases/latest) 2.2+, official LSPosed 2.1+, or [LSPatch](https://github.com/JingMatrix/LSPatch/releases/latest) 1.0+. On an older (legacy) framework, 1.0.0 logs one unsupported message and installs nothing — updating the framework is the fix |
| **Tests** | 740 authored unit tests (733 runnable locally; final ARM run: 620 passed, 0 ordinary failures, 111 blocked by the Robolectric native helper on ARM, 2 skipped — a full-pass claim needs an x86_64/CI machine) |

"Checked offline" means every hook lookup was run against that exact APK with the [hook checker](tools/hook-verify/README.md); it does not mean the feature was used on a phone. The in-Instagram menu shows a Runtime / Installed / Pending / Failed pill — tap it to see which hooks could not attach.

### Known issues in 1.0.0

Honest list — the items below are **not** claimed as working:

- **Jump to first message** works on the tested thread (Compose list, landing proof in the log). One scrolled-start shape could not be reproduced for re-proof, and normal-mode threads were not available on the test account — those shapes are NOT TESTED.
- **Hide suggestions** needs a positive marker match, with a safety valve that passes items through again after 8 consecutive hides, so the feed can never end up empty from this switch. The marker-absent pass-through path was not observed on device (NOT TESTED).
- **In-app patcher install step is not device-tested.** Patching a clean Instagram APK inside the app completes and passes verification on device, but installing the result over the official Instagram was deliberately not done in validation: the patched APK carries the patcher's built-in signature, so the official app must be uninstalled first (signature mismatch).
- **Ghost effects across accounts are NOT TESTED.** Seen hiding is inconclusive (the observer app showed no seen update in either mode on the disappearing-mode thread), typing indicators cannot be observed across two accounts on one screen, and no observer story segment appeared.
- **Not yet exercised on device:** the close-friends story ring, real-keyboard IME behavior in the menu, motion capture (animations are reduced-motion gated in code), the updater's full download/install path, and any legacy-framework runtime (unsupported by design in 1.0.0). The companion's Home status count (switches on) and the in-Instagram pill (hooks by evidence state) count different things by definition, so small differences between them are expected.
- A transient empty DexKit lookup is persisted until an Instagram version change or a manual cache clear (Features → Root → Clear DexKit cache) forces a fresh lookup — a "not found" right after an update may need a cache clear before it needs a code change.

If something breaks right after an Instagram update, check the [Telegram group](https://t.me/Eclipse2discussion) first.

---

## FAQ

**A feature is not doing anything.**
Disable and enable the module again in Vector/LSPosed/LSPatch, then force-stop and reopen Instagram. Features → Run patch diagnostics shows which features attached.

**The module does not show up, or shows as unsupported.**
1.0.0 needs libxposed API 102 (Vector 2.2+, LSPosed 2.1+ or LSPatch 1.0+). On an older framework it logs one unsupported message and installs nothing.

**The text in the Eclipse 2 menus is missing.**
Turn off Hide My Applist for Instagram (see the caution under Installation).

**Some features will not work even when they are on.**
Instagram's own config can block them: open Developer Options and choose Restore Default Config (also on Telegram).

**Developer Options labels show up as numbers.**
That happens on Instagram's Stable build; a Beta/Alpha build from APKMirror shows the names.

**It does not work on the Play Store version.**
Install a checked build from APKMirror instead (links under [Compatibility](#compatibility)).

**Still stuck?** Ask in the [Telegram group](https://t.me/Eclipse2discussion).

---

## Building from source

Needs **JDK 21** and the Android SDK (the bundled patcher jar is Java 21 bytecode).

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug   # unit tests + debug APK
python3 tools/registry/generate.py --check --strict    # feature registry
python3 tools/parity/build_matrix.py --check           # feature parity matrix
python3 tools/menu/gen_menu_index.py --check           # in-Instagram menu search index
```

CI runs all of these on every pull request, then scans the APK for legacy Xposed references and checks 16 KB native-library alignment. Hook-maintenance rules (one-line own-try installs, bridge choice, hot-path discipline) are in [CONTRIBUTING.md](CONTRIBUTING.md); per-hook verification is `tools/hook-verify/run.sh` plus a cooled device pass for behaviour claims. Gesture behaviour has no `GestureHooks` class — see [docs/GESTURE_HOOKS_MAPPING.md](docs/GESTURE_HOOKS_MAPPING.md).

---

## Credits

Created by [ReSo7200](https://github.com/ReSo7200), who built InstaEclipse and led it through 0.8.x. Maintained by [somilkhan](https://github.com/somilkhan). Thank you to everyone who has pitched in — [contributors](https://github.com/somilkhan/Eclipse-2/graphs/contributors), translators, and the community on Telegram.

Built with [libxposed API](https://github.com/libxposed/api) · [Vector](https://github.com/JingMatrix/Vector) · [LSPatch](https://github.com/JingMatrix/LSPatch) · [DexKit](https://github.com/LuckyPray/DexKit)

---

## License

Eclipse 2 is free software under the [GNU General Public License v3.0](LICENSE). You can use, study, change and share it, and anyone you share it with gets the same rights. If you distribute a modified build, you must publish its source under the GPL as well.

The project reuses GPL-3.0 code from HushGram, so the whole work, APK included, has to be GPL-3.0. The original InstaEclipse code by ReSo7200 was Apache-2.0, which the GPL allows. Its notices and license text are kept in [LICENSES/Apache-2.0.txt](LICENSES/Apache-2.0.txt), and [NOTICE](NOTICE) lists every third-party component and its license.

---

<div align="center">
  <sub>Made by the Eclipse 2 community.</sub><br/>
  <sub>Not affiliated with Meta or Instagram. Released under <a href="LICENSE">GPL-3.0</a>. See the <a href="DISCLAIMER.md">Disclaimer</a>.</sub>
</div>
