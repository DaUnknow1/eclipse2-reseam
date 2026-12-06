# Project status handoff (release/0.10.0-beta)

Incremental log. Append new entries at the top of "Log"; do not rewrite older ones.
Device testing is the owner's job. Nothing below is device-verified unless the owner's report says so.

## Branch and release state
- Release branch: `release/0.10.0-beta` (Eclipse2 0.10.0 Beta, one public beta). Head: see `git log -1`.
- Target: Instagram 457.0.0.55.73, versionCode 386314284 (gate APK).
- No tags, releases or merges without the owner's approval.

## Open items
1. **Device testing:** 0%. Owner only. Each changelog entry marked "Not verified on a device" needs a device report.
2. **Reel ⋯ sheet Download row:** fixed offline in 0013/0014 (hook always on the 457 row adder). Needs the next device log to confirm `row-adder fired` and `Download row injected`.
3. **Exact active time:** only traced (0015). The `inbox gate window=… ageMin=…` lines from the next log decide the real fix. `X.01XN.A06` decides the Active/Sent text.
4. **Hook load timing:** early privacy hooks (Ghost, appear offline, theme) install before Instagram's first screen on warm launches (0016). Owner's log line "early privacy hooks ready in N ms" confirms it.
5. **InstaEclipse 0.8.3 features still missing:** follow confirm, call block/confirm, unsent marker, post count spoof, voice message list, profile menu, glass tab bar, profile download all. Anchors mostly present on 457; needs bytecode re-check per feature. Anchors missing on 457 (need a new lookup, not a port): stop wakeups heartbeat, video PiP, explore no-personalization, paid partnership filter, reels filter, feed video controls, notification control, device spoof, background play.
6. **Big InstaEclipse items:** profile spoof (+ editor, avatar), app icon picker, data backup, non-root patcher (LSPatch; proposed for a separate 0.11 branch).
7. **MyInsta toggles not yet ported:** AMOLED, Monet, "Theme dark screens", "Home header line" (screens in the owner's 19:35 capture).
8. **Excluded from 0.10.0 by owner:** Media Center, Analyzer 2, Follows You label, Like Protection additions, in-Instagram download overlay buttons, History/Security/Alerts/Foldable/Browse, Secret voice notes, Blend visits, content filter. Restore order: owner decision.
9. **Skills:** the 11 recommended GitHub skills are not installed (not auto-installable in this environment). Checks were done by bytecode and offline `tools/hook-verify`.
10. **Docs:** `docs/agent/PROJECT_STATUS_HANDOFF.md` and `ROADMAP.md` now exist on this branch. The `agent/integration` copy of the handoff is separate and not updated by this batch.

## Log
### 2026-12-03 (batch 0014–0019, plus 0020 docs)
- 0014–0018 (applied, pushed `42546bde`): reel ⋯ sheet gets Copy caption, Media info, Copy media link; active-time trace; Ghost/appear offline/theme inline on warm launch; no quarantine when the process was killed; compact menu header, no page flash.
- 0019 (pushed `f0ed8f1b`): MyInsta theme library: Porcelain, Ocean, Midnight, Pastel, Forest, Earth, Amber, Slate, each with light and dark palettes read from MyInsta 27.1.1 bytecode (`ThemeResolver.preset`). Feed declutter (follow, like button, activity bubbles, audio icon, Made with Edits, captions) and profile declutter (song, bio links, interests, banners) from InstaEclipse 0.8.3. Declutter ids checked against the 457 resources. Highlights, Save and like count not duplicated.
- Checks (offline): 795 unit tests pass, 0 fail, 2 skipped. Gates: parity 358 rows 0 problems; menu index OK (105 rows, 25 sections); registry regenerated, `--check --strict` OK. `assembleDebug` OK.
- Known gap: the 0014 patch fails on a branch that already has it. Apply 0019 alone on top of the pushed branch.
