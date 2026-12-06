# Eclipse2 — roadmap (release/0.10.0-beta)

Short view. Full state and log: `docs/agent/PROJECT_STATUS_HANDOFF.md`.

## Strategy
One public beta: **Eclipse2 0.10.0 Beta**. Out of 0.10.0 (owner decision): Media Center, Analyzer 2, Follows You label, Like Protection additions, in-Instagram download overlay buttons, History, Security, Alerts, Foldable, Browse, Secret voice notes, Blend visits, content filter.

## Now (0.10.0 Beta)
- [x] Reels ⋯ sheet rows (Download, Copy caption, Media info, Copy media link) — offline; device pending
- [x] Startup: Ghost Mode, appear offline, theme inline on warm launch — offline; device pending
- [x] Hook quarantine no longer counts process kills — offline; device pending
- [x] Compact in-Instagram menu header, no page flash — offline; device pending
- [x] MyInsta theme library (8 themes, light + dark) — offline; device pending
- [x] Feed and profile declutter (InstaEclipse 0.8.3) — offline; device pending
- [ ] Exact active time root cause (needs the `inbox gate` trace from the next device log)
- [ ] AMOLED, Monet, "Theme dark screens", "Home header line" toggles
- [ ] Owner device test pass (see handoff checklist)

## Next (0.10.x / 0.11)
- InstaEclipse 0.8.3 features with 457 anchors present: follow confirm, call block/confirm, unsent marker, post count spoof, voice list, profile menu, glass tab bar, profile download all.
- New 457 lookups needed: stop wakeups, video PiP, explore no-personalization, paid partnership filter, reels filter, feed video controls, notification control, device spoof, background play.
- Profile spoof (+ editor, avatar), app icon picker, data backup.
- Non-root patcher (LSPatch) on its own branch, 0.11.

## Deferred (named blockers)
online_alerts, typing_alerts, activity_alerts_chosen_only, local_read, unsent_other_accounts, block_background_alarms, privacy_cachebatch, Like Protection for stories/notes/DMs (needs device trace LP6).
