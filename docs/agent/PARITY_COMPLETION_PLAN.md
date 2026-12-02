# MyInsta parity: completion plan (owner decision 2026-12-02)

Owner decision (2026-12-02): every deferred MyInsta item is built, including the ones that can put the
account at risk. Risky features carry a visible risk label in the menu and in the companion app. The 3
rejected rows (`app_icon`, `internal_menu`, `project_discord`) stay as "future". The 11 MyInsta branding
rows are rebranded to Eclipse 2 equivalents or dropped where there is none. The 32 container rows become
menu groups.

Work lands on `agent/parity-complete` (draft PR into `agent/phase6-rc`, then folded into #34), one
commit per batch, pushed as soon as it compiles and its unit tests pass.

| Batch | Scope | MyInsta rows |
|---|---|---|
| A | Risk label on catalog entries; branding rows rebranded; containers mapped to menu groups; crash-loop/safe-mode rows marked existing; wiki link | branding 11, container 32, `myinsta_resume`, `project_wiki` |
| B | Request-level features on the existing network interceptor: per-area like protection with undo, Blend visit receipt, secret voice notes, video cache, background alarms, data saver | like_protection_* (7), hide_blend_visits, secret_voice_notes, privacy_cachebatch, block_background_alarms, data_saver_mobile |
| C | Feed/content filters at parse time: accounts, caption words, AI-labeled, paid partnerships, list editor; account suggestions in inbox/notifications/search/reels/stories; story organizer | content_filter_*, hide_* filters, hide_discover_*, story_organizer_* |
| D | History: local SQLite store, recorder (posts, reels, stories, profiles, highlights), viewer, retention, previews, biometric lock | history_* (23), biometric_history, security_history |
| E | Media Center: downloads index, browser by account, collections | media_center*, download_collections* |
| F | Analyzer v2 (risk label): full update + quick check of followers/following, keep list, change log, profile changes, own actions, reminders, profile button, lock | analyzer_* (13), biometric_analyzer, security_analyzer |
| G | Alerts and DM extras: online/typing alerts, unsent notifications, own unsends, pinned chats, local read, seen after reacting, conversation sounds, calls | online_alerts, typing_alerts, unsent_*, unlimited_pinned_chats, local_read, ... |
| H | Remaining small switches (Instants, Reels pinch zoom, scroll break, reel origin, feed tap-to-pause, story sound, highlight cover, comment GIF names, home toolbar, gallery options, download buttons, keep post date, ghost status icon, locks) | the SMALL rows |
| I | Foldable / flip layouts (WindowManager posture + width rules) | foldable_* (19) |

Evidence: every row ends at BEHAVIOR-VERIFIED (unit tests) plus LOOKUP-RESOLVED on the Instagram
457.0.0.55.73 offline hook-verify where a lookup exists. No device is available to the agent; device
checks are in `docs/testing/DEVICE_TEST_SCRIPTS.md`.
