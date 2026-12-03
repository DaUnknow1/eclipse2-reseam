# Release stages: 3 public betas, then the RC

Owner-approved staging (chat, 2026-12-03): **Beta 1 foundation → Beta 2 UI parity → Beta 3 risky
feature groups → RC**. This file is the gate list. One stage is finished when every line in its
"Exit" table has evidence; "device" evidence only ever comes from the owner's phone.

Nothing here is a release action. Tagging and publishing stay with the owner (`RELEASING.md`,
OWNER_DECISIONS #12). Work lands on `agent/integration`; `main` is untouched.

## Why stage it at all

Everything in `agent/integration` builds and passes 1000+ unit tests, but **0% of it has run on a
phone**. Shipping 129 features and ~114 hook steps in one go means a crash report that could come
from anywhere. Each beta narrows what a new report can be about:

| Stage | What the beta is for | What a bug report in it means |
|---|---|---|
| Beta 1 | The module loads, hooks install, nothing ANRs, settings survive | The framework or the hook loader |
| Beta 2 | What the user sees: menu, labels, icons, buttons, companion sync | A UI binding or a label/state rule |
| Beta 3 | The groups that touch the account: Like Protection, Analyzer, History, Media Center | One feature group |
| RC | Regression pass over all of it | Release blocker |

## Beta 1 — foundation (`0.10.0-beta.1`)

Scope: API 102 adapter, per-hook crash isolation and safe mode, hook-loading cost, preference
migration from 0.9.1. Features from 0.9.1 and the already-implemented set are enabled; the beta is
not judged on the newer feature groups.

Entry (all met on `agent/integration`): libxposed API 102 migration merged; `HookLoader` quarantine
+ safe mode; 1000+ unit tests green; `assembleDebug` green; APK scans (API 102 packaging, 16 KB
native alignment) green.

Exit:

| Gate | Evidence today | Needs |
|---|---|---|
| Module loads under LSPosed on the gate build (IG 457.0.0.55.73 / 386314284) | offline hook-verify: 114 steps, OK=107, ERROR=0 | device |
| Warm launch does no DexKit work | `Dex` opens the bridge on first cache miss only; startup log line `DexKit not opened` | device: read the log line |
| Cold launch installs every hook without an ANR | worker thread by default; `coldsync`/`bgsweep` debug props for A/B | device |
| Slow steps are cached | `GestureHooks` (6 lookups), `MarkReadAfterReply` (2), `videoUrlCapture`, media getters now cache | device: `DexKit lookups from ...` must be empty on the 2nd launch |
| Crash isolation | `HookGuardPolicyTest`, crash-resume prompt | device: kill mid-sweep, relaunch |
| Upgrade from 0.9.1 keeps settings | `PrefsMergeTest`, `CatalogBackupRoundTripTest`, no key regressions vs `main` | device |
| Username copy | `CopyProfileUsernameHook` hardened (361a543) | device |
| Profile relationship label ("Follows You") | `RelationshipTest` (4 states, 16 transitions, recycled view), diagnostics added | device |

Blockers the owner named for Beta 1: slow startup, username copy, relationship label. The first has
code in hand and needs a device reading; the other two need a device reading only.

## Beta 2 — UI parity (`0.10.0-beta.2`)

Scope: everything the user looks at. The in-Instagram menu (full-screen page, List/Grid, search,
per-row descriptions, section icons), the companion app's Features tab and its settings sync, and
the correctness of labels, icons, buttons and their states.

Exit:

| Gate | Evidence today | Needs |
|---|---|---|
| Menu renders, icons load, search finds every row | `gen_menu_index.py --check` (104 rows, 25 sections); module-icon fix (`param.thisObject`) | device |
| Every feature row is reachable and its switch sticks | `FeatureCatalogTest`, registry `--strict` | device |
| Labels say what they do | duplicate-feature audit done; "Hide Reels tab on profiles" renamed | device |
| Download buttons appear on feed, Reels and stories | `MediaButtons` re-attach scan, own overlay layer | device |
| Companion ↔ module settings sync | `prefsync` provider, `CompanionFeaturesTest` | device |
| Companion a11y (48 dp targets, contrast) | `CompanionA11yAuditTest`, grid audits | — |
| No `MissingTranslation` regressions in shipped locales | lint: 817 `MissingTranslation`, triaged, not a CI gate | decision: which locales ship |

## Beta 3 — risky feature groups (`0.10.0-beta.3`)

Scope: the groups that act on the account or store data. Each carries its risk label in the menu and
in the companion app (PARITY_COMPLETION_PLAN batch A).

| Group | State | Gate |
|---|---|---|
| Like Protection (feed, comments, profile) | implemented | device; stories/notes/DM reactions stay out (need trace LP6) |
| Analyzer (snapshots, changes, keep list, lock) | implemented | device: full update + quick check on a real account |
| History (recorder, viewer, retention, lock) | implemented | device |
| Media Center (index, per-account browse, collections) | implemented | device: Android 10+ storage paths |
| Browse (pinch, swipe, tap-to-pause, scroll break, shortcuts) | implemented | device incl. Android 9 (API 28) pinch |
| Security (passcode, biometric, area locks) | implemented | device |
| Foldable layouts | implemented | device with a foldable (owner has none: ships as untested) |

Deferred, not in any beta (named blockers, `docs/parity/MYINSTA_PARITY.md`): `online_alerts`,
`typing_alerts`, `activity_alerts_chosen_only`, `local_read`, `unsent_other_accounts`,
`block_background_alarms`, `privacy_cachebatch`, Like Protection for stories / notes / DMs.

## RC (`0.10.0-rc.1`)

Entry: Beta 1-3 exit gates met, no open crash report from a beta.

Exit: regression pass over the 0.9.1 feature set (ghost mode, ad blocking, content filters); update
manager end to end on a test release, including a rejected wrong-signer APK; `docs/hook-verify`
report regenerated on the gate build; `docs/features/REGISTRY_REPORT.md` device column filled in
from the beta runs; `CHANGELOG.md` written. Then the owner decides on merge and tag.

## Rules for every stage

1. A feature's status moves to DEVICE-TESTED only from an owner report. No agent writes that.
2. A beta build is the CI debug APK from `agent/integration`, signed with the release key, so it
   updates over a previous install.
3. A crash report from a beta goes to `docs/BUG_TRACKER.md` with the hook name from the Logs tab.
4. The beta group gets the next build only after it reports on the current one.
