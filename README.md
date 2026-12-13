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

Everything below is a switch in the menu. Tap a group to expand it; the full registry with preference keys and tests is in [docs/features/REGISTRY_REPORT.md](docs/features/REGISTRY_REPORT.md).

<details><summary><b>👻 Ghost Mode</b> — browse without leaving footprints</summary>

- **Hide DM seen** — Read messages without sending a read receipt
- **Read receipts for specific chats** — Keep Hide DM seen on for everyone, but still send "Seen" in the chats…
- **Hide typing indicator** — Type without the other person seeing the dots
- **Hide story views** — Watch stories without appearing in the viewer list
- **Mark a story as seen** — Send the view for one story on purpose, from the story menu
- **Hide live presence** — Join lives without being counted
- **Bypass screenshot detection** — Screenshot disappearing media without the other person being told
- **Allow screenshots in DMs** — Take screenshots where Instagram blocks them
- **Hide view once opened** — Open view once media without marking it as opened
- **Unlock view once and view twice** — Replay view once media instead of it disappearing
- **Spoof last seen** — Freeze your "active" status
- **Airplane mode** — Appear offline
- **Ghost icon** — Turn Ghost Mode on and off from an icon next to your inbox

</details>

<details><summary><b>💬 Messages</b> — keep what matters in your chats</summary>

- **Keep disappearing messages** — Stop ephemeral messages from deleting themselves
- **Log unsent messages** — When someone unsends a message, keep a private copy, grouped per chat…
- **Edit history** — See every earlier version of a message that was edited
- **Chat export** — Export a chat to a readable HTML page with replies, reactions, edit h…
- **Jump to first message** — Scroll a chat all the way back to its first message (device-verified…
- **Voice message downloads** — Save voice messages, named by sender
- **Translate messages** — Send a message to your translator app from its long press menu (under…
- **Unsend multiple messages** — Long press one of your messages, then More, Unsend multiple
- **Hide specific chats** — Hide chats from your inbox and manage them later
- **Hide the Notes tray** — Remove Notes from the top of your inbox
- **Hide Blend in chats** — Remove the Blend button from the chat header
- **Hide "Create group"** — Remove it from the share sheet
- **Hide "Hidden requests"** — Remove the hidden requests row from message requests
- **Hide call buttons** — Remove the audio and video call buttons from the chat header
- **No swipe to disappearing messages** — Stop a swipe up from turning on vanish mode
- **Mark as read when you reply** — With Ghost seen on, a chat is marked read only once you reply

</details>

<details><summary><b>📖 Stories</b> — see everything a story holds</summary>

- **Story Info** — Exact posted, expiry and edit times, music, location, hashtags, resha…
- **Music links** — Open the song in Spotify, YouTube Music or Apple Music, from Story In…
- **Poll, slider and quiz results** — Results drawn as bars, your own answer marked, and the correct quiz a…
- **Copy story links** — Copy the links from link stickers, or pick from a list when there are…
- **View story mentions** — See every @mention at once
- **Search your story viewers** — A search box over your viewer list
- **Disable story auto swipe** — Stories stop advancing on their own
- **Download a whole highlight** — From the highlight's long press menu
- **Hide the Follow button** — Remove Follow from story headers
- **Filter the story tray** — Hide tray items by story type, or by verified or unverified accounts
- **Story ring size** — Make the story tray rings 40% to 160% of normal

</details>

<details><summary><b>🎬 Reels</b> — watch on your terms</summary>

- **Force Reels quality** — Pick a fixed quality (Auto, 360p to 1080p, or Max)
- **Playback speed** — 0
- **Hold for slow motion** — Hold the left side of a reel for 0
- **Always show the seek bar** — Scrub through any reel
- **Reels auto scroll** — Move to the next reel when one ends
- **Lock Reels scrolling** — Stop accidental swipes
- **Disable repost** — Keep the repost button from reposting
- **Hide the Follow button** — Remove Follow from reels
- **Resume reels** — Pick up a reel where you left it

</details>

<details><summary><b>📥 Downloads and media</b> — save and share anything</summary>

- **Download posts, reels and stories** — Single photos, full carousels, reels, and stories (your own included,…
- **Download profile pictures** — Long press a profile picture to see the full-size original, square, a…
- **Audio only** — Save only the audio of a video or reel as
- **Copy media link** — Copy the direct link for a post, reel or a single carousel slide
- **Copy image** — Copy a photo straight to the clipboard
- **Media info** — Resolution, file size, the song with streaming links, and an option t…
- **Download with Eclipse 2** — Share a post or reel link from any app to download it
- **Story cache** — Keep stories you watched for 24 hours, so you can save ones that expired
- **Save Instants** — Long press an Instant to save it
- **Upload Instant from gallery** — Send a picture from your gallery as an Instant
- **Max upload quality** — Always upload at the highest quality
- **Download folder** — Choose the folder, sort into a folder per account, and add the date t…

</details>

<details><summary><b>✨ Feed</b> — see the people you actually follow</summary>

- **Following only feed** — Show only posts from accounts you follow
- **Hide suggestions** — Remove suggested posts, reels and accounts
- **Hide Threads suggestions** — Drop the Threads promos
- **Hide posts you already liked** — Skip what you have seen
- **Hide community notes** — Remove notes added under posts and reels
- **Hide Instagram Plus upsells** — No more Plus prompts
- **Hide the story tray** — Keep the feed, lose the story row
- **Disable Discover People** — Remove the "people you may know" row
- **Always show full captions** — No more "
- **Exact dates** — "17 Oct 2026 07
- **High resolution images** — Load the sharpest version of every photo
- **Photo zoom** — Long press a photo to zoom in
- **Disable video autoplay** — Videos wait for a tap
- **Hide post buttons** — Hide share, save or repost, and the like count, on feed posts
- **Custom like animation** — Pick the double tap like animation, or a random one

</details>

<details><summary><b>❤️ Likes, comments and profiles</b> — </summary>

- **Disable double tap to like** — No accidental likes, in posts, comments and DMs
- **Undo a like** — A few seconds to take a like back
- **Comment search** — Search a post's comments, load them all, and export them
- **Copy comments and captions** — Copy any comment, or a caption with or without hashtags
- **Translate** — Translate captions, comments and chat messages with your own translat…
- **Save comment GIFs and images** — Download the media in comments
- **Confirm follow and unfollow** — Ask before following, unfollowing or cancelling a follow request, so…
- **Export followers and following** — Save the whole list as CSV
- **Followers history** — See who unfollowed you and who followed you since your last check
- **Saved on your profile** — A Saved button right on your profile
- **Lock Saved collections** — Put a passcode on a collection
- **Hide the Threads button** — Remove it from profiles
- **Hide highlights** — Remove the highlights row from profiles

</details>

<details><summary><b>🧭 Navigation</b> — arrange Instagram's tabs</summary>

- **Hide tabs** — Hide Home, Reels, Create, Messages, Activity or Profile
- **Tab order** — Put the bottom tabs in any order
- **Startup tab** — Choose which tab Instagram opens on
- **Disable swipe to camera** — Stop the camera from opening on a swipe
- **Remove space under the tab bar** — Drop the empty gap below the bottom tabs

</details>

<details><summary><b>🔒 Privacy and security</b> — </summary>

- **Lock the whole app** — Passcode or fingerprint to open Instagram
- **Lock DMs** — Lock only the inbox, and optionally lock it again every time you leave
- **Block ads and analytics** — Drop sponsored posts and tracking calls
- **Disable tracking links** — Strip only the tracking parts from links you share
- **Open links externally** — Use your own browser instead of Instagram's
- **Custom share domain** — Share links with a different domain
- **Remove Meta AI** — Take Meta AI out of search, chats and reels
- **Hide onboarding prompts** — Skip the nag screens
- **Location spoofing** — Pick any place on a map

</details>

<details><summary><b>🎨 Appearance</b> — make it yours</summary>

- **Custom theme** — Presets or your own colors for every part of the app, applied live
- **Light and dark themes** — Every theme has both versions and follows your phone
- **Themed menus** — Eclipse 2's own menus, toggles and dialogs use your theme's accent color
- **Custom font** — Use any
- **Custom emoji** — Swap in another emoji font

</details>

<details><summary><b>🧘 Distraction Free</b> — quiet the parts that pull you in</summary>

- **Turn off sections** — Stories, Feed, Reels (or all Reels except in DMs), Explore and Commen…
- **Extreme mode** — Lock those choices in until you reinstall
- **Focus Lock** — Extreme mode with an end time, from 1 minute to 3 months

</details>

<details><summary><b>🛠️ Tools and developer options</b> — </summary>

- **Developer Options** — Instagram's hidden internal panel, with config import, export and a k…
- **Unlimited accounts** — Add more accounts than Instagram allows
- **Notification fix** — Repair notifications that stopped arriving
- **Auto clear cache** — Clear Instagram's media cache once it gets too big
- **Backup and restore** — All settings to a file and back
- **Feature toasts** — See which features loaded when Instagram starts
- **Crash reports** — When Instagram crashes, save a report with the error and recent logs…
- **External downloader** — Send a post or reel link to your downloader app from the post menu

</details>

<details><summary><b>📱 Companion app</b> — </summary>

- **Home dashboard** — Module status, Instagram version, launch and restart buttons, and you…
- **Feature search** — Find any switch by name, in the app and in the menu inside Instagram
- **Update manager** — Release notes, download progress, and checksum and signature checks b…
- **Community** — Star the project on GitHub or join the Telegram group from the Help s…
- **Live logs** — Hook status from Instagram and the app, no adb needed
- **Clone apps** — Trust clones such as Instafel or InstaAlpha so they get settings sync…
- **Help** — Frequently asked questions, setup links for LSPosed and LSPatch, and…
- **18 languages** — English, Arabic, Azerbaijani, Chinese (Simplified and Traditional), F…

</details>

## Compatibility

| | |
|---|---|
| **Instagram** | `457.0.0.55.73` (stable) — device-tested 2026-12-13 · `458.0.0.0.67` (alpha) — checked offline only. Get a checked build on [APKMirror](https://www.apkmirror.com/apk/instagram/instagram-instagram/instagram-457-0-0-55-73-release/) rather than the Play Store build. Full history: [COMPATIBILITY_MATRIX.md](docs/COMPATIBILITY_MATRIX.md) |
| **Android** | 9 and newer |
| **Framework** | libxposed API 102 only: [Vector](https://github.com/JingMatrix/Vector/releases/latest) 2.2+, official LSPosed 2.1+, or [LSPatch](https://github.com/JingMatrix/LSPatch/releases/latest) 1.0+. On an older (legacy) framework, 1.0.0 logs one unsupported message and installs nothing — updating the framework is the fix |
| **Tests** | 740 authored unit tests (733 runnable locally; final ARM run: 620 passed, 0 ordinary failures, 111 blocked by the Robolectric native helper on ARM, 2 skipped — a full-pass claim needs an x86_64/CI machine) |

"Checked offline" means every hook lookup was run against that exact APK with the [hook checker](tools/hook-verify/README.md); it does not mean the feature was used on a phone. The in-Instagram menu shows a Runtime / Installed / Pending / Failed pill — tap it to see which hooks could not attach.

### Known issues in 1.0.0

<details>
<summary><b>Known issues in 1.0.0 — honest list</b></summary>


Honest list — the items below are **not** claimed as working:

- **Jump to first message** works on the tested thread (Compose list, landing proof in the log). One scrolled-start shape could not be reproduced for re-proof, and normal-mode threads were not available on the test account — those shapes are NOT TESTED.
- **Hide suggestions** needs a positive marker match, with a safety valve that passes items through again after 8 consecutive hides, so the feed can never end up empty from this switch. The marker-absent pass-through path was not observed on device (NOT TESTED).
- **In-app patcher install step is not device-tested.** Patching a clean Instagram APK inside the app completes and passes verification on device, but installing the result over the official Instagram was deliberately not done in validation: the patched APK carries the patcher's built-in signature, so the official app must be uninstalled first (signature mismatch).
- **Ghost effects across accounts are NOT TESTED.** Seen hiding is inconclusive (the observer app showed no seen update in either mode on the disappearing-mode thread), typing indicators cannot be observed across two accounts on one screen, and no observer story segment appeared.
- **Not yet exercised on device:** the close-friends story ring, real-keyboard IME behavior in the menu, motion capture (animations are reduced-motion gated in code), the updater's full download/install path, and any legacy-framework runtime (unsupported by design in 1.0.0). The companion's Home status count (switches on) and the in-Instagram pill (hooks by evidence state) count different things by definition, so small differences between them are expected.
- A transient empty DexKit lookup is persisted until an Instagram version change or a manual cache clear (Features → Root → Clear DexKit cache) forces a fresh lookup — a "not found" right after an update may need a cache clear before it needs a code change.

If something breaks right after an Instagram update, check the [Telegram group](https://t.me/Eclipse2discussion) first.

---

</details>

## FAQ

<details>
<summary><b>A feature is not doing anything.</b></summary>

Disable and enable the module again in Vector/LSPosed/LSPatch, then force-stop and reopen Instagram. Features → Run patch diagnostics shows which features attached.


</details>

<details>
<summary><b>The module does not show up, or shows as unsupported.</b></summary>

1.0.0 needs libxposed API 102 (Vector 2.2+, LSPosed 2.1+ or LSPatch 1.0+). On an older framework it logs one unsupported message and installs nothing.


</details>

<details>
<summary><b>The text in the Eclipse 2 menus is missing.</b></summary>

Turn off Hide My Applist for Instagram (see the caution under Installation).


</details>

<details>
<summary><b>Some features will not work even when they are on.</b></summary>

Instagram's own config can block them: open Developer Options and choose Restore Default Config (also on Telegram).


</details>

<details>
<summary><b>Developer Options labels show up as numbers.</b></summary>

That happens on Instagram's Stable build; a Beta/Alpha build from APKMirror shows the names.


</details>

<details>
<summary><b>It does not work on the Play Store version.</b></summary>

Install a checked build from APKMirror instead (links under [Compatibility](#compatibility)).

**Still stuck?** Ask in the [Telegram group](https://t.me/Eclipse2discussion).



</details>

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
