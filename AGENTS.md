# Eclipse 2 — Agent Instructions

## Project
Eclipse 2 is an Xposed module for Instagram on Android 9+, built on libxposed API 102. It adds privacy switches, media downloads, feed cleanup, and theming via an in-Instagram menu, plus a companion app for status, logs, settings backup, and theme editing.

## Skills
- Skills are installed globally in `~/.config/opencode/skills`. For UI, design, motion or accessibility work, load the matching skill with the `skill` tool before starting (e.g. `better-ui`, `improve-ui`, `review-animations`, `ui-states`, `audit-ai-design-slop`) instead of waiting for the user to name one.
- The `description` in a skill's frontmatter is what makes it trigger: keep it specific and action-oriented when adding new skills.

## Current Mission: Coldberg → Eclipse 2 Merge
Base code: **Coldberg** (InstaEclipse 1.4, package `com.ps.instaeclipse`, dual Xposed backend legacy API 82 + modern 102).
Target identity: **Eclipse 2** (package `io.github.somilkhan.instaeclipse2`, modern 102 only).
Release target: **1.0 stable**.

## Branch Rule
- Work on local weird branch: `wip/atlas-9174-verify`
- **Do NOT push to main or GitHub** until owner verifies
- No Coldberg/Codeberg names anywhere in code, README, or docs

## What to Keep from Eclipse 2
- Package id `io.github.somilkhan.instaeclipse2`, app name "Eclipse 2", branding
- Root layer: `RootAccess`, `RootSession`, `RootActions`, `RootCommands`, `RootUi` (default off, allow-listed)
- Updater: `utils/update/` — 13 files, GitHub releases, unchanged
- Glass UI: `GlassNavPill`, `GlassCardView`, `BackdropBlurLayout`, `IosSwitch`, etc. (companion app only)
- Catalog system, GestureHooks, FocusLock/safe pacing, loop stories, crash reporter, pacing
- Liquid glass dep: `com.github.QWEA0:liquidglass:v2.0.11` (Views-based, already in build.gradle)
- 8 uncommitted WIP files: **ignore for now**

## What to Port from Coldberg
All Coldberg features/patches: DeviceSpoof (pixel/s26), FollowConfirm, FeedRefreshConfirm, RoundedFeedPosts, StoryTray ring/color, CallConfirm, SearchHistory, ProfileMenu (copy username/bio, download all), ProfileSpoofer (counts/verified/avatar), PostCountSpoof, ShareLinkDownload, MaxUploadQuality, TerminatedExecutorGuard, InstantSave, InstantUpload, DataBackup.
Core utils: `DexKitQueryCache`, `SafeReflect`, `RemotePrefsMirror`, `WatchlistStore`.
Dual Xposed backend: legacy API 82 + modern 102 via `xposedcompat/` wrappers.

## What to Keep Coldberg-Specific (do NOT overwrite with Eclipse 2)
- Coldberg theme engine (`IgThemeEngine`, 15 color slots, light/dark presets)
- Coldberg full-page in-Instagram menu
- Coldberg catalog/search layout
- Coldberg Dual backend structure

## UI/UX Rules
- **Companion app**: subtle liquid glass on cards/dialogs (QWEA0 lib, already a dep), better icons/stickers, subtle spring motion only
- **In-Instagram menu**: Coldberg-functional, no glass/heavy motion (stability inside Instagram)
- **Nothing hard-coded**: colors, dimensions, motion curves from `res/values/` theme resources
- **Views only**: no Compose migration

## Verification
- Per-hook verify via `tools/hook-verify`
- Unit tests: 740 authored `@Test` methods at HEAD `7493c9bc` (108 files containing tests); 733 runnable on aarch64 after the build's own 7 exclusions (the aarch64 `filter` block in `app/build.gradle`); final B10 measured run on ARM: 620 passed, 111 ARM-blocked (Robolectric/conscrypt `UnsatisfiedLinkError: libc.so.6`), 2 skipped, 0 ordinary failures. A full pass claim requires an x86_64/CI machine where the Robolectric native helper loads. Counts must not regress on a machine where they can run.
- `assembleDebug` must succeed
- Parity gate: every Coldberg feature mapped to Eclipse 2 equivalent

## Do Not
- Do not push/merge to main or GitHub without owner verification
- Do not modify Eclipse 2's 8 uncommitted WIP files
- Do not use Compose
- Do not hard-code colors/dimensions/motion
- Do not add glass to the in-Instagram menu
