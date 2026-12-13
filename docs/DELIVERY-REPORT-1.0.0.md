# Eclipse 2 — Delivery report for the 1.0.0 candidate

**What this page is, in plain words:** everything about the 1.0.0 candidate in
one place — what was built, what was tested, what passed on a real phone, and
what is still open. Each claim points to an evidence file so you can check it
yourself. Nothing in this report was pushed anywhere; it is all still on this
phone, waiting for your verification.

- **Branch:** `wip/atlas-9174-verify` (local only — no push, no tag, no release)
- **HEAD at writing:** `7fde48f2` (full hash in section A)
- **Written:** 2026-12-13, after the final device mini-retest (this report is
  batch B10c; it changes no app code)
- **Plan followed:** `docs/audit/master-fix-plan-1.0.0.md` sections 10.8 and 4 —
  sections A–G below follow that definition exactly

**How to read the verdict words:** PASS = checked and it worked ·
FAIL = checked and it did not work · BLOCKED = could not be checked here ·
NOT TESTED = not checked yet · PARTIAL = partly checked, partly open.
"P0/P1/P2" are severity labels from the plan: P0 can crash or block the
release, P1 is a user-visible problem, P2 is cleanup/polish.

---

## A — Identity: which app, which version, what state the code is in

**One line:** the app now calls itself version **1.0.0**, code **27**, and all
the work is saved only on this phone — nothing has been uploaded anywhere.

| Item | Value | Where to check |
|---|---|---|
| App name / package | Eclipse 2 · `io.github.somilkhan.instaeclipse2` | `app/build.gradle` (namespace) |
| versionName / versionCode | **1.0.0 / 27** | `app/build.gradle:26-27` |
| Updater pointer file | `latest_version 1.0.0`, tag `v1.0.0` | `version.json` |
| Changelog section | `## 1.0.0 (versionCode 27)` exists with Highlights, Compatibility, Testing status, Known device status | `CHANGELOG.md:5-35` |
| Tested Instagram build | 457.0.0.55.73 | `README.md`, hook-verify header |
| Supported framework | libxposed API 102 only; an old framework gets one "unsupported" log line and no features (loud, not silent) | `README.md` Compatibility; `docs/audit/b3-backend-spike.md` |

### Git state (proof nothing left this phone)

```text
$ git branch --show-current
wip/atlas-9174-verify
$ git rev-parse HEAD
7fde48f2f7554604654b6485688073605c0ad1b7
$ git tag --list
v0.10.0-beta.1   v0.9.1   v0.9.0   v0.8.4        ← only old tags; no 1.0.0 tag exists
$ git status --short
?? docs/audit/*.md  (untracked audit working papers, left untouched)
?? docs/screenshots/53-menu-main-b10b.png, 55-search-ghost-kbd.png, 78-appearance-b10b.png
```

In plain words: the branch name is the local work branch, the newest commit
is `7fde48f2`, the only release tags on the phone are the old ones, and the
only uncommitted files are audit papers and three screenshots. No push, no
merge, no tag was made for 1.0.0.

### Local commits for 1.0.0 (newest first, `864aafcf` → today)

29 commits. In plain words: the first one set the 1.0.0 version number; the
rest are the fix batches (crash-safety, installer isolation, feed fix,
backend decision, companion and menu fixes, lint gate, docs) ending with the
final device re-checks.

```text
7fde48f2 docs screenshots index for B10b captures
dae090ec header title autosize fix and single-source nav-pill inset
d67edfa7 feed predicate: hide only positively identified units, fail-safe pass-through
50c81a11 APK gates allowlist legacy entry surface
69565f20 B10 automated regression and final counts
7493c9bc docs and GitHub presentation for 1.0.0, local only
ecf2dcfd dead code and resource cleanup with build hygiene
f0dfac94 IG named constants for text sizes and accents
81ee9269 token infrastructure, accent dedupe and light tokens
f247c8b3 lint gate baseline and non-translation fixes
ee24a0d2 remove loop stories stub, honest story-ring copy, gesture mapping doc
3919390f IG raw-px dp sweep and picker honesty fixes
37e38ea0 IG toggle a11y, rendered-row counts and status coverage
df9477b3 IG menu glass removal, search, IME and header fixes
22aa3403 nav-pill inset, grid wrap, count honesty and framework signal
6e4adbfe rotation state and companion polish spots
d517486d accessibility single-node rows, radio/swatch and IeDialog semantics
7cfa3cc1 companion restore/logs/theme/update truth fixes
394b2fd5 backend decision: loud unsupported legacy
b3d71cb5 perf residues hot-path cleanup
bc1f9e30 HideSuggested type guard, reflection cache and cold-feed fix
ec9a48a9 PostCountSpoof async IO, filter tightening and guards
01e830ee small crash-safety guards and honest hook status
285d449f remove orphan HookGuardPolicy and stale HookHealth index/strings
12c912df remove dead HookLoader crash-guard system; list unverified installs
d4e7af17 IG menu back-pop guard with stack rollback; remove dead HookHealth UI
8d390d60 installer isolation: per-hook guards and distinct failure logs
4db73ff1 ProfileDownloadAll ANR fix: snapshot BFS and capture on background worker
864aafcf release identity: versionName 1.0.0 (versionCode 27), changelog section, honest unit-test counts
```

Full command used: `git log --oneline 864aafcf^..HEAD` (the same range from
the older base `355f6650` adds exactly one earlier commit, `355f6650` itself).

---

## B — Builds and tests: what ran, what passed, what honestly did not run

**One line:** both app builds pass and all ordinary tests pass; a group of
111 screen-render tests could not even start on this ARM phone, so they are
reported as *not run* — never as passed. They still need a normal
computer/CI run.

### Unit-test counts (final measured run vs the starting baseline)

Command: `./gradlew :app:testDebugUnitTest --offline` on this ARM
(aarch64) phone. Full evidence: `docs/audit/b10-automated-regression.md`
§10.2; starting line: `docs/audit/master-baseline-build.md`.

| Count | Baseline @ `355f6650` | Final @ HEAD | Delta | Why |
|---|---|---|---|---|
| Authored `@Test` methods | 750 | **740** | −10 | Dead tests deleted (crash-guard system −15, in-Instagram glass −3) and new tests added (installer isolation +5, legacy-unsupported +2, update policy +1); net −10, per file in the B10a report |
| Runnable on this ARM machine (authored − 7 build exclusions) | 743 | **733** | −10 | Same −10; the 7 exclusions are unchanged |
| **Passed** | 632 | **620** | −12 | Follows the smaller runnable set (see below); ordinary failures are 0 |
| ARM-blocked (`UnsatisfiedLinkError: libc.so.6`) | 109 | **111** | +2 | The 2 `LinkSettings` tests were reclassified: they now run under the screen-render runner, which cannot start on ARM, so they honestly moved from "ordinary failure" to "blocked" |
| Skipped | 2 | **2** | 0 | The 2 video-join checks need a desktop video tool that ARM lacks |
| Ordinary failures | 0 | **0** | 0 | Two trivial test fixes in B10a (stale version expectation; the 2 above) brought run-1 failures to zero |

**Plain checking, per architecture:**

- **This ARM phone:** 620 passed, 0 ordinary failures. The 111
  screen-render tests **did not run at all** — their test runner needs a
  desktop library (`libc.so.6`) that this phone does not have. That is a
  machine limit, not 111 app bugs, and equally **not** 111 passes.
- **x86_64 computer / CI (still owed):** the 111 must be run there before
  anyone claims a full pass. The 16 classes with no execution evidence on
  ARM are: `ScreenshotTest` (22), `SecondaryScreensScreenshotTest` (12 of
  its runnable set), `AppearanceThemeTest` (11), `SettingsBackupManagerTest`
  (10), `HyperSpringNavigationTest` (10), `CompanionFeaturesTest` (7),
  `InsetOverlapTest` (6 of its runnable set), `GlassNavPillDirectTest` (5),
  `FeatureCatalogTest` (5), `LegacyMediaSaveTest` (5),
  `LoggingRedactionTest` (4), `CompanionEntranceTest` (3),
  `GlassComponentsTest` (3), `ShareProofTest` (3), `CloneTrustHostTest` (3),
  `LinkSettingsActionsTest` (2, new). List source:
  `docs/audit/b10-automated-regression.md` §10.2.
- The Gradle task overall still reports FAILED on ARM solely because of
  those 111 blocked tests. Treat that red task line as "machine cannot run
  them", not as app failures.

### Builds and package gates

| Build / gate | Result | One-line meaning |
|---|---|---|
| `:app:assembleDebug` | **PASS** — BUILD SUCCESSFUL | The debug app builds; this is the mandatory gate |
| `:app:assembleRelease` | **PASS** — BUILD SUCCESSFUL, unsigned (17,975,758 bytes) | The release build works with the current SDK combination; no toolchain bump was needed |
| API-102 package gates (`check-api102-apk.py`, `scan-apk.py`, debug + release) | **PASS** with the allowlist (below) | The package contains only the one deliberate old-framework entry and nothing else old-style |
| Native alignment (`check-native-alignment.sh`, release) | **PASS** | All 64-bit native libraries meet the 16 KB page-size rule |
| `apksigner verify` | **SKIPPED** | There is no signed release file on this phone; signing is owner-only, so this gate runs only on a signed build |
| Minify (shrink/obfuscate) | **OFF by decision** | 1.0.0 ships unminified; comments in `app/build.gradle` + `app/proguard-rules.pro` say the rules are inert while it is off — do not trust them as protection |

**APK-gate allowlist — what was checked (enumeration, not a blanket pass):**
both gates now allow exactly the one deliberate legacy surface and fail on
everything else: the `xposed_init` file must contain exactly the one
allowlisted entry line (`…Xposed.LegacyEntry`); the 9 old-style type
references in the code are allowed only inside 4 named classes
(`LegacyEntry`, `LegacyBackend` and its two inner classes); no old-style
class is *defined* in either APK; anything unattributed fails closed.
Proof runs: debug + release PASS, and three tampered copies (extra entry,
extra line, patched class) all correctly FAIL. Evidence:
`docs/audit/b10-automated-regression.md` "APK gates resolution" (HEAD
`69565f20` touched only docs/tests/comments, so those APKs match HEAD code).
Debug APK SHA-256 at B10a: `ee722324…ac4ed` (21,474,962 bytes); release
(unsigned): `c2525a7c…276ba6`.

---

## C — Hook checks: do the features still attach to Instagram 457?

**One line:** the offline checker that tries every feature against the exact
Instagram build gives the same result as the starting baseline — 82 fully
OK, 1 partial, 1 fail, 5 no-hook out of 89 steps, zero change. "Partial"
lines flagged with `!!` were read individually (they are test-rig limits,
explained below), and 5 installs are deliberately outside this checker and
listed separately.

Evidence: `docs/audit/b10-automated-regression.md` §10.6 (latest full run,
exit 0) and `tools/hook-verify/build/report.md`. Baseline: 82/1/1/5
(89 steps) from the device interim. **Deltas vs baseline: none** — no step
changed bucket and no step changed hook count. (One step, `instagramUI`,
went from 5 hooks to 6 hooks and stays OK; already recorded in the earlier
continuation run.)

| Status | Count | Steps |
|---|---|---|
| OK | 82 | — |
| PARTIAL | 1 | `VoiceMessageDownloadHook` (see `!!` note below) |
| FAIL | 1 | `LocationSpoofHook (harness)` — every failure line is a known test-rig gap; lookups resolved; device confirm still owed |
| NO-HOOK | 5 | `NotificationRegistrationHook`, `JumpToFirstMessageHook`, `ReadReceiptChatHook`, `ExternalBrowserHook`, `FeedVideoDownloadHook` (its second entry is OK with 2 hooks) |
| ERROR | 0 | — |
| **Total** | **89** | |

**The 7 non-OK steps, honestly:** the PARTIAL (`VoiceMessageDownloadHook`)
shows `!!` lines because part of its check needs a screen row that does not
exist in the offline rig (`hook-verify stub: Instagram code does not run on
the host JVM`); its main path resolved — that is a rig limit, not a miss on
Instagram 457. Treat every PARTIAL `!!` line as "read me", never as a pass.
Two NO-HOOKs are also known offline artifacts: on the real phone the
Jump-to-first-message menu entry exists (the failure there is finding the
message list — section D) and the read-receipts chat entry renders.

**Outside this checker by design (5 installs):** `CrashReporter`,
the `Application.attach` bootstrap hook, `DeviceSpoofHook` apply/sync,
`CurrentConversation`, `ConversationMenuHook`. They are listed in
`tools/hook-verify/UNVERIFIED.md` (the checked-in manifest) and are covered
only by device evidence, never by this offline run. A green hook-check
proves hooks *attach* against this one Instagram build; it never proves a
feature *works* — that is what section D is for.

---

## D — Phone checks: every row with its evidence

**One line:** the feed, the freeze (ANR), the menu header and chat export
now pass on the phone; Jump-to-first-message still fails, the story-ring
colour is honestly labelled as not reaching the home tray (the exact
drawing code was found, the colour hook is still owed), and a few rows
could not be checked on this setup. Screenshots are numbered **01–122** in
`docs/audit/screens/device-verify/` (122 files); the full session log is
`docs/audit/master-device-verify.md` (interim + CONTINUATION + FINAL PASS
B10b + MINI RETEST, consolidated here).

| # | Check | Verdict | Evidence (screenshot / log / file) |
|---|---|---|---|
| 1 | Module alive, hooks install on cold launch | **PASS** | `01`–`06`; fresh-install `16`; B10b batch 0 (installer-failure log lines: 0) |
| 2 | **DEV-1 feed closure** (cold launch with "Hide suggestions" ON, the shipped state) | **PASS** (mini-retest) | `110-feed-cold-fixed.png` (posts render immediately, no refresh needed) after two B10b cold launches skeletoned (`42*`) under identical flags. **Trade-off, observed:** wrapper-form suggested posts (2 of 3 seen) are shown as normal posts — general hiding is inert by design on this build; see owner decision 4 in G |
| 3 | **Profile "download all posts" freeze (ANR)** | **PASS** | No ANR dialog; new file written this run with a fresh timestamp (`…_original (1).webp`, 102,984 bytes, modified 2026-12-13 02:25:43) — proof is the *new* file, not the old one. Shots `21`–`24`; interim ANR shot `15` |
| 4 | **Menu header title** | **PASS** | Full "Eclipse 2" renders, no ellipsis (`114-header-fixed.png`); B10b had shown the truncated "Eclips…" regression (`53`/`54`) |
| 5 | **Companion bottom pill** (floating tab bar covering buttons) | **Rest: FAIL · Scrolled: PASS** | At rest the second lines of "Backup & restore" / "Restart Instagram" are still clipped behind the pill (`115-pill-home-rest.png`); scrolled to the end both buttons are fully visible and the empty gap shrank (`116-pill-home-scrollend.png`). Features list end still pill-overlapped (`117-pill-features-scrollend.png`). Owner decision 1 in G |
| 6 | **Jump to first message** (chat) | **FAIL** | Menu entry works (`27`, `93-thread-menu-b10b.png`); tap logs "message list not found — synthetic swipe fallback" and does not jump (`28-after-jump.png`, `94-after-jump-b10b.png`). Owner decision 2 in G |
| 7 | **Story-ring colour** (home tray) | **FAIL but honestly labelled** | Rings stay Instagram pink/white despite the colour being set (`01`, `109-tray-rings-b10b.png`); the menu/setting now says "legacy surfaces only; home tray follows Instagram". Branch-A progress: the exact drawing class was found in the Instagram file (`GradientSpinnerNode`); the colour field inside it is still owed. Owner decision 3 in G |
| 8 | **Chat export** | **PASS** | New export folder this run: HTML + voice note + preview + 2 photos, timestamps from the run; log "exported locally 9 messages, 4 media" (`29`/`30`, `95-after-export-b10b.png`) |
| 9 | **Settings sync** (companion ↔ Instagram) | **PASS** | Toggle while Instagram is open behind the companion applies live; toggle while Instagram is dead applies on next launch (`96-sync-toggle-off.png`, `97-sync-dead-launch.png`) |
| 10 | **Crash-reporter trigger** | **BLOCKED** | No safe built-in way to force a crash exists to try (searched; none found), so nothing was triggered this pass. Older real reports from the interim ANR sit in the Crash reports folder — historical proof the reporter itself works, not a fresh test |
| 11 | **Menu motion** (open/close animation) | **NOT CAPTURED** | Rapid burst frames all show the settled screen (tool slower than the transition) — three sessions in a row (`62-menu-reopen.png` pair). Needs a screen recording, not stills |
| 12 | **Keyboard (IME) behaviour** | **PARTIAL** | No soft keyboard renders on the virtual screen, so "first Back dismisses keyboard only" is unprovable here; as observed on virtual, one Back closed the whole menu (`60-ime-back1.png`). Real-keyboard check still owed |
| 13 | **Post-count editor + save-on-close** | **NOT TESTED** | The editor entry was not found via the menu, companion card, or post menu despite several attempts (`100`–`107`); save-on-close therefore unproven. Builder to point at the real entry |
| 14 | **Old-framework (legacy) cold start** | **BLOCKED / unavailable** | No legacy-only framework/device exists here to test on (spike verdict: FAIL on all three bars → loud-unsupported decision). Evidence: `docs/audit/b3-backend-spike.md` §§3–4. The modern path is what every device row above exercised |
| 15 | **Menu counts** (Messages / Distraction / Ghost) | **PARTIAL-VERIFIED** | Messages card "11 on" with no contradiction found, but equality could not be fully enumerated from captures (`63`–`66`); Distraction correctly reads "Off" (`66-counts-distraction.png`) |
| 16 | Feed batch under posts-present config: post download, follow-confirm, rounded corners, exact timestamps, no double-tap-like | **PASS** (each item) | New downloaded photo file this run (`44`/`45`); follow dialog + cancel-restore (`47`/`48`); rounded corners (`43`); exact dates shown (`49`); like state unchanged after double-tap (`51`/`52`). Caveat: no "gesture blocked" log line seen for the last item — outcome evidence only |
| 17 | Instagram menu: list, grid, search (clear / switch keeps query / result highlight / Back keeps query), section page, pickers, header back-steps | **PASS** | `53`–`59`, `69` (ring picker, cancel = no change), `71` (profile editor, cancel = no change), `72`–`74` (deep back-steps, no stuck) |
| 18 | Companion: Features grid titles, Appearance, Logs copy button, Update "up to date", theme pick survives restart, invalid hex rejected, backup create + restore-confirm-cancel | **PASS** | `77`–`82`, `85`/`86` (bad hex → red error, Apply disabled), `87`–`92` (backup file on disk; restore confirm shown, cancelled, nothing written) |
| 19 | Followers-tap smoke (profile analyser pills) | **PASS** | `99-followers-tap.png` — normal followers list, module pills injected, no crash |
| 20 | `hideLikedPosts` / `hideThreadsSuggestions` units | **NOT TESTED** | No liked post and no Threads unit appeared in the scrolled feed; nothing was forced (mini-retest M1). Flags left as shipped |
| 21 | Update screen offline state | **NOT TESTED** | Up-to-date state passed (`81-update-check.png`); offline/airplane state deliberately not provoked |

**Honest caveats that stay attached to row 2:** the feed PASS is a single
cold-launch sample on build `7fde48f2` (regression-free in that run), and
the 2-of-3 wrapper observation is what "general hiding inert" means in
practice. All flag toggles during testing were restored exactly (final
ON-list diffs identical in every session).

---

## E — Lint: the code-quality gate

**One line:** lint now passes with **0 errors**; the only tolerated items
are 471 known missing-translation entries pinned in a baseline file, and
the 397 warnings are reported but not gated.

| Item | Baseline @ `355f6650` | Final | Delta / meaning |
|---|---|---|---|
| Lint errors | 667 | **0** | All 29 non-translation errors fixed individually; the build gate passes |
| Pinned `MissingTranslation` baseline entries | 638 errors, no baseline file | **471 pinned** (`app/lint-baseline.xml`, MissingTranslation only) | **−158 pruned** (629 first pinned − 158 whose strings no longer exist = 471; verified by counting the file and its header note). Android falls back to English for a missing translation, so users are not broken — the pin exists so any *new* untranslated string fails the build |
| New unpinned missing translations | — | **0** | No new string was added untranslated and the baseline was not silently regenerated |
| Warnings | 744 | **397 reported, ungated** (+ 7 info = 404 issues) | Largest groups: `UnusedResources` 58, `PluralsCandidate` 43, `VectorPath` 41, `Untranslatable` 29. Warnings are information here, not a gate |

Evidence: `docs/audit/b10-automated-regression.md` §10.5; baseline file
header in `app/lint-baseline.xml` (cause, scope, and the expiry rule:
regenerate only in a reviewed commit that re-counts the delta).

---

## F — Docs and presentation: what a visitor sees (all still local)

**One line:** README, contributing guide, security page, issue templates
and licence are in their 1.0.0 state on this phone; nothing has been
published. Two README sentences that contradicted the final evidence were
corrected in the same commit as this report (test counts; the feed bullet
now records the device-verified fix instead of "re-verify pending").

| File | State | Where to check |
|---|---|---|
| `README.md` | 1.0.0 wording throughout: API-102-only support, loop-stories removed, tested Instagram 457.0.0.55.73, honest validation paragraph, known-issues list matching section D above (Jump FAIL, ring-colour FAIL-labelled, counts explained) | `README.md` (What's new, Compatibility, Known issues) |
| `CONTRIBUTING.md` | Present with serialized-builds + temperature-gate rules, per-hook verify command, test-count honesty rule, and hook-maintenance rules (one-line own-try installs, bridge choice, callback contract, hot-path rules) | `CONTRIBUTING.md` headings |
| `SECURITY.md` | Present (created in B9): private reporting via GitHub Security Advisories; no invented email address; supported version = 1.0.0 (code 27) | `SECURITY.md` |
| Issue templates | Bug report asks for Eclipse 2 version, Instagram version, and framework + version (with an "API 102 needed" hint); feature request present | `.github/ISSUE_TEMPLATE/bug_report.yml` |
| Licence | Root `LICENSE` is **GPL-3.0** and governs; the Apache-2.0 text for the reused original code is kept in `LICENSES/Apache-2.0.txt` with `NOTICE` listing components — no conflict found (GPL allows the Apache code in) | `LICENSE` head; `README.md` §License |
| Registry / index checks | **Exit 0** for all three light checks (registry strict, parity matrix 358 rows, menu index 99 rows) — re-run cleanly for this report, real exit codes | `tools/registry/generate.py`, `tools/parity/build_matrix.py`, `tools/menu/gen_menu_index.py` |
| Project name in settings | `rootProject.name = "eclipse2"` | `settings.gradle:23` |
| Screenshots (reference set) | 8 promoted files with build + date each: menu main/section/sub-page (`31`–`33`, build `ec9a48a9`), companion Home/Features (`40`/`41`), IG grid main (`53`), IG search (`55`), companion Appearance (`78`, both `50c81a11`). Grid/search/Appearance gaps from B9 are filled by the B10b captures | `docs/screenshots/README.md` (the index); audit originals 01–122 in `docs/audit/screens/device-verify/` |
| Screenshot gaps (honest) | Companion Update (`81`) and Logs (`82`) exist as audit evidence but are not promoted into the reference set; mini-retest captures (`110`–`117`) are audit-only; the old `docs/audit/screens/home.png` set is marked historical, not current | `docs/screenshots/README.md` "Deliberately not promoted" |

**Release flow (for when you say yes — `RELEASING.md`):** confirm CI green →
bump version (already 1.0.0/27) → changelog section check
(`.github/scripts/changelog-section.sh 1.0.0`) → commit + annotated tag
`v1.0.0` + push → CI builds the signed release, verifies the signature, and
publishes `Eclipse2-v1.0.0.apk`. None of these steps has been run for 1.0.0.

---

## G — Open risks: everything still deferred, untested, or needing your call

**One line:** nothing below is hidden — each item says how serious it is,
what it affects, and what happens next. The release gate in the plan is
"zero known P0/P1 open"; jump-to-first-message FAIL, the story-ring
partial, and the inert general hiding are why the sign-off at the end says
**candidate**, not stable.

### G1 — Deferred P2 list (plan §4 — shipped only as this written list)

P2 = cleanup/polish debt; none of these blocks the gate by itself, and none
may be silently dropped.

| Item | Severity / impact | Next step |
|---|---|---|
| Duplicated helpers (`findContext` ×4, `makeCacheWorldReadable` ×3, per-callback `new Handler` ×38 in `mods/`) | P2 · maintainability, minor repeated work | Post-1.0 dedupe batch into shared helpers |
| `DisableVideoAutoPlay` still runs 4 sweeps per tap (bounded at 600 visits) | P2 · minor per-tap work | Measure on device; collapse the schedule only if jank is shown |
| gson/osmdroid version bumps, lockfile, JitPack checksums, local-jar provenance checks | P2 · supply-chain/reproducibility risk; no known exploit claimed | Dependency task with tests; provenance text already recorded in docs |
| Raw-id log lines (`ProfileAnalyzer`, `ChatExportHook`) | P2 · privacy hygiene | Audit log-append coverage on device, then fix stragglers |
| World-readable settings cache (3 copies) | P2 · simplification available only if the modern path alone suffices | Needs a modern cold-start device proof first; secret-key filtering is the mitigation until then |
| No ABI splits (one APK for all chip types) | P2 · APK size only | Packaging review after 1.0.0 |
| Id caches that can freeze after a partial lookup; layout listeners re-resolving ids; whole-window icon walk | P2 · occasional stale ids / small cost on future Instagram builds | Per-hook device pass on the next Instagram bump |
| `GhostStorySeen` strong references + substring match; module-log volume (1,010 log calls, eager strings) | P2 · memory/log-volume hygiene | Logging-infrastructure task after 1.0.0 |
| Runtime-callback installs the offline checker can never see (beyond the 5 listed in C) | P2 · verification blind spot, documented | Standing per-hook device record built up over time |
| 211 direct reflection calls bypassing the safe helper | P2 · silent hook death possible on older Android for affected members | Sweep hot files first, full sweep after 1.0.0 |
| Settings-mirror clear-then-copy race (rare empty/partial read on a cold start mid-sync) | P2 · rare | Sync-matrix device evidence (passed in D row 9); fix only if reproduced |
| `JitGuard` per-Android-version offset; crash-reporter 4-second wait | P2 · per-version risk; report loss already mitigated by next-start retry | Observation only; no change without a reproduction |
| Grid-tile height/clip polish (IG-14, no device proof yet); light-variant menu look (IG-16) | P2 · tile polish; light-host appearance | Device-proved tile pass; light token set as a feature if wanted |
| Copy/vocab polish group (explainer texts, "Share" literal) | P2 · trust/comprehension polish | Copy pass after 1.0.0 (README-facing subset already done) |
| Dead-end flows (settings route for notifications, Telegram setup guide, import-result reporting, picker retries) | P2 · recovery gaps, no data risk | Flow-fix batch after 1.0.0 |
| Motion residuals, polish adds, jank group (per-keystroke rebuilds etc.) | P2 · jank/polish; static-only until measured | Device measurement first; fix only where measured |
| Two toast systems | P2 · duplication | Merge after 1.0.0; colours tokenised in place meanwhile |
| Full layout/Java token migration remainder (T-1/T-2/T-3 beyond the B8 minimum) | P2 · structural debt | Continue from the frozen recount (numbers in G2) |
| 2 video-join tests skipped on ARM | P2 · coverage gap on this machine only | Closed by the x86_64/CI run (G3) |

### G2 — Builder deferrals carried out of the fix batches

| Item | Severity / impact | Next step |
|---|---|---|
| Device-spoof `syncOverrides` file read/write still on the startup (`Application.attach`) path | P2 · startup IO (hooks P2-25); plan allowed defer-with-reason if moving it destabilises startup | Move off the attach path (background) with a startup-log smoke |
| DexKit negative-cache: an empty first lookup can be saved as truth until the cache clears | P2 · a miss can look permanent on that build (hooks N6) | Stop persisting transient empties (with a miss→retry test), or keep the cache-clear note |
| Colour-picker SV box is touch-only; second-node accessibility residue | P2 · picker usability/TalkBack (UI C-24, A-P1-1 partial) | Labelled, keyboard-adjustable SV fields |
| Menu grid tiles keep full-height in a wrap line, no rounding clip (IG-14) | P2 · tile clipping polish | Wrap/fixed token height + clip, only with device screenshot proof |
| `DialogUtils` static search `Handler` needs a Looper at class-init (tests touching the class now need the screen runner) | P2 · fragility at the source; production on a real phone is unaffected | Lazy-initialise the handler (test-side workaround already applied) |
| Dead `actionRow` helper in `DialogUtils` (defined, zero callers) | P2 · dead code | Delete in a cleanup pass |
| Lint warnings (397) ungated | P2 · hygiene signal only, not errors | Triage in batches; errors stay gated at zero |
| **8.1/8.2 full token migration** — fresh recount today (`tools/audit/recount_literals.py`): **676** layout dp/sp literals vs **124** `@dimen` refs (20 layout files); **160** `"#hex"` strings + **251** `0x…` colour literals (701 `0x…` literals total, 330 Java files) | P2 · structural debt; zero-visual-change rule applies per screen | Screen-by-screen migration with paired screenshots, from this frozen recount |
| gson/osmdroid bumps; lockfile; JitPack checksum pins; jar provenance verification | P2 · supply-chain/reproducibility (same row as G1) | Dependency task with tests |
| New strings are English-only until locales are completed | P2 · non-English users see English for new text (fallback, not breakage) | Translate per maintained locale; the 471-pin baseline (E) is exactly this debt, pinned so it can only shrink |
| Baseline-471 future translations | P2 · pinned debt with an expiry rule | Shrink as locales complete; never silently regenerate |

### G3 — Still owed on a device / another machine (PENDING-DEVICE)

| Leftover | State |
|---|---|
| `hideLikedPosts` + `hideThreadsSuggestions` behaviour | NOT TESTED — no matching unit appeared in the scrolled feed (D row 20) |
| Post-count editor entry + save-on-close flush | NOT TESTED — entry not found (D row 13) |
| Update screen offline state | NOT TESTED — deliberately not provoked (D row 21) |
| Real-keyboard two-step Back (IME) | PARTIAL — unprovable on the virtual screen (D row 12) |
| Menu motion capture | NOT CAPTURED — needs a screen recording (D row 11) |
| Legacy-framework cold start | BLOCKED — no legacy device/framework here (D row 14) |
| Full unit-test pass (111 screen-render tests × 16 classes) | ARM-blocked here; needs an x86_64/CI run (B) |
| Paired before/after screenshots for B4/B5 items closed on code evidence | Code-evidence closures stand; fresh pairs still owed where a visual claim is made later |

### G4 — Owner decisions still needed (nothing below was decided for you)

1. **Pill rest spacing:** add roughly 35 dp of bottom spacing so the clipped
   buttons are fully visible at rest, or accept "scroll to reveal" as the
   design? (Rest still FAILs; scroll-end passes — D row 5.)
2. **Jump to first message:** fund a proper fix hunt on Instagram 457
   (the message-list finder misses), or remove the feature from 1.0.0?
   (D row 6.)
3. **Story-ring colour:** fund the field hunt inside the now-found
   `GradientSpinnerNode`, or accept the honest partial label as the 1.0.0
   scope? (D row 7.)
4. **Wrapper suggestions:** general hiding is inert by design (wrapper-form
   suggested posts show as normal posts, 2 of 3 observed). Research a
   reliable suggested-marker, or accept the trade-off? (D row 2.)
5. **Dark-only in-Instagram menu:** confirm dark-only for 1.0.0, or
   commission a light token set as a feature? (Plan decision V-8.)
6. **Minify/shrink:** keep the default (ship unminified), or override and
   fund narrow keeps + a full rerun on the minified file? (B; plan V-9.)
7. **Gesture mapping:** bless the documented gesture-name mapping
   (plan decision V-11) so that item can close.

### Sign-off

The plan's gate (§4): the word **"stable"** may be claimed only when zero
known P0/P1 items remain open. Jump-to-first-message FAIL, the story-ring
partial, and the inert general hiding are still open, so this report does
not claim stable. The sign-off line is:

> 1.0.0 CANDIDATE ready for owner verification; NOT yet declared stable - owner decisions above pending; push blocked until owner says yes.

---

*Evidence index: plan `docs/audit/master-fix-plan-1.0.0.md` (§§3, 4, 10.8) ·
baseline `docs/audit/master-baseline-build.md` · architecture
`docs/audit/master-architecture-audit.md` · hooks
`docs/audit/master-hooks-audit.md` · UI `docs/audit/master-ui-audit.md` ·
device `docs/audit/master-device-verify.md` (interim, CONTINUATION, FINAL
PASS B10b, MINI RETEST) · regression `docs/audit/b10-automated-regression.md`
· backend `docs/audit/b3-backend-spike.md` · counts
`docs/audit/b4-count-definition.md` · hook-check report
`tools/hook-verify/build/report.md` · unverified-installs manifest
`tools/hook-verify/UNVERIFIED.md` · screenshots
`docs/audit/screens/device-verify/` (01–122) and `docs/screenshots/README.md`.*

---

## ADDENDUM (post-candidate decisions and fixes)

**What this addendum is:** sections A–G above are the truth at the time they
were written and are unchanged. After that report, the owner made the seven
decisions in section G4, work continued in local commits, and device passes
RETEST-6 to RETEST-11 (in `docs/audit/master-device-verify.md`) gave final
verdicts on the open items. This addendum records those decisions, those
commits and those verdicts in one place. It changes no app code. Nothing
here was pushed, merged or tagged.

**Hash note (read first):** after the report above was written, one commit
message was rewritten to remove an old brand name. That rewrite changed
commit hashes (for example the delivery-report commit, `ffa26260` in the
old numbering, is `3e9948a3` in the fresh log below), but subjects and
trees are the same: the tree hash at HEAD `95d5b187` is
`5b4adefff1492f037781be9092617fbbeab4b835`, identical before and after the
scrub. Old hashes inside sections A–G are left as they were at writing
time; never mix the two numberings. All hashes in this addendum are the
fresh post-scrub ones.

### A1 — Owner decisions #1–#7, now recorded

| # | Decision | What it means in plain words |
|---|---|---|
| 1 | **Pill: accept (B), plus update-card height fix** | The companion bottom pill may cover the buttons' second line at rest; "scroll to reveal" is accepted as the design. Separately, the update card height was fixed to match the privacy card (see A3/A4). |
| 2 | **Jump to first message: C** | Clean-room implementation using the HushGram mechanism as reference, with GPL substantiation recorded; the mechanism was translated into this app's own code. |
| 3 | **Story ring: C** | Same reference route: the colour is applied at the tray producer (the `apply` method hook, "A05"), not by repainting finished ring views. |
| 4 | **Wrapper suggestions: C** | Hide only units positively identified by kind + marker, with a safety valve: after 8 consecutive suggestion nulls, units pass through untouched for 3 seconds (with a ⚠️ log line) so the feed can never skeleton-lock. |
| 5 | **In-Instagram menu: A (dark-only)** | The in-Instagram menu is dark-only for 1.0.0; no light token set is commissioned for this release. |
| 6 | **Minify: A (ship unminified)** | 1.0.0 ships with minify off, exactly as built and tested; the inert rules files are not protection and are labelled as such. |
| 7 | **Gesture mapping: A (blessed)** | The documented gesture-name mapping (`docs/GESTURE_HOOKS_MAPPING.md`) is owner-approved as the correct record for 1.0.0; no classes were renamed. |

### A2 — Push-plan decisions, now recorded (`docs/PUSH-PLAN-1.0.0.md`)

- **Remote branch name:** `dev/v1.0.0-candidate` is okay (the plan's Option A).
- **Master audit reports:** stay **OFFLINE** (local only) for this push.
- **Screenshots:** raw device screenshots **and** the curated set stay
  offline for this push; a new public showcase set will be made later.
- **Patcher design doc:** `docs/PATCHER_DESIGN.md` contains one local
  machine path (line 52). Scrubbing it is a separate pre-push step; this
  addendum only records that the scrub is still owed before any push.
- **Built-in patcher key risk: accepted.** The in-app patcher signs with a
  public-by-design built-in key (not the release signing key). Every APK it
  patches carries the same signature, so that signature proves only
  "patched by this app", not "patched by the owner".
- **History:** no rewrite, except the one message scrub noted above
  (tree-identical proof given). The push plan's trailer audit found no AI
  trailers; history otherwise goes up exactly as it stands.
- **Three separate yes signals:** (a) push the candidate branch, (b) later,
  merge the pull request, (c) later still, tag `v1.0.0`. Each needs its own
  owner yes, in that order. No direct push to `main`.

### A3 — New local commits since the delivery report (fresh log)

`git log 3e9948a3..HEAD` at HEAD `95d5b187` — 29 commits, newest first.
In plain words: update-card height, the Jump hunt and its landing-proof
fixes, the gesture blessing, companion polish, story-ring attempts ending
in the tray-producer hook, feed marker + safety valve, grid heights, the
in-app patcher and its keystore/verify fixes, CI on JDK 21, the push plan,
and the one message scrub.

```text
95d5b187 jump landing proof direction-aware progress
4a8338ad feed suggestion marker-positive predicate with safety valve
1e80373b jump landing proof requires travel and stamp change
198e72ff jump landing proof requires actual travel and stamp change
266f2b5c patcher verify accepts root classes.dex metaloader by size
65f8474d jump reversed layout target and stamp landing proof
32ba8d34 patcher runtime-matched keystore type and BC provider ensure
3cb1291a docs: scrub legacy name from agent instructions and audit note
cb2393ae patcher PKCS12 keystore asset, no runtime JKS conversion
2c46060c story ring tray producer hook via apply method
55b622c5 jump compose list hunt with count-free fallback
e2f1fb72 docs push plan for 1.0.0
dbbce410 patcher file-staged assets and surfaced failures
06981108 story ring shader layer hook and node diagnostics
3ad73231 jump count-free fallback and full diagnostic logging
a4278308 grid heights fixed caps and update card back-nav equalize
0c0769a2 story ring node-level colour replacement
30bb1772 jump list count sources and diagnostic logging
6d4062b6 ci: JDK 21 for LSPatch patcher jar bytecode
8fb27b07 in-app non-root patcher: embedded LSPatch patching with CloneTrust approval
5131ac89 story ring compose guard removal, replacement on structural factory
b5b04ed8 jump pager logging and list refind, no silent stalls
b2608ce8 grid height reduction and theme matched switch
4e6fcb33 feed suggestion positive kind identification fail-safe
b9e52197 story ring compose brush hook via structural descriptor search
6c5fffa8 companion visual polish spacing tokens and empty states
206cd0cb docs: owner-approved gesture hooks mapping
c5f818e9 jump to first message via translated list scroll
57718518 match update card height to privacy card
```

### A4 — Final device verdicts, RETEST-6 to RETEST-11 (consolidated)

Source: `docs/audit/master-device-verify.md`, RETEST-6 (HEAD `72002423`
pre-scrub numbering) through RETEST-11. Where a row was last measured
before RETEST-6, that is said plainly instead of implying a later re-check.

| Check | Final verdict | Evidence in short |
|---|---|---|
| Jump to first message | **PASS** (RETEST-11 scrolled landing proof) | `compose scrollToItem` invoked, identity ROW:1→ROW:16 with direction-aware progress toward the target, top-bound reached, terminal `compose landing proof` + `landing=proof`; landing frame differs from the newest-end baseline and shows the first message at the top. Repeated from ROW:0. Tap-again stop and already-at-first classification correct, with no false proof anywhere. **Caveat:** RETEST-10's `initialRow=21` scrolled-start shape was not reproduced in RETEST-11 (manual scrolling hits a hard newest-end limit there); the logic is proven on the `1→16` and `0→16` shapes actually exercised. Normal-mode thread still **NOT TESTED** (only the disappearing-mode thread exists on the test account). |
| Story ring colour (home tray) | **PASS** (RETEST-6 onward) | Tray-producer hook attaches every launch (`tray ring apply hook=1 (A05)`, `ring gradient hooks=2`); `tray ring colours applied via apply count=4` on every flag-set launch; unseen rings visibly red→green with the test colours set, and back to the Instagram gradient with the flag empty. Close-friends ring **NOT TESTED** (no close-friends user in the tray). |
| Wrapper suggestions / feed | **PASS** (RETEST-10/11 build) | Marker-positive hiding works (`hiding kind=EXPLORE_STORY marker=inventory_source=explore_story`, first-hit logged); the ⚠️ safety valve trips are logged (3× per cold launch in RETEST-10, ×6 in-window in RETEST-11) with posts rendering throughout; cold launches render posts with no skeleton (RETEST-10: 2/2 full-protocol cold launches; RETEST-11: quick check PASS). Suggested posts visible with the switch ON were low (≈1 first cold launch, ≈2 second) versus ≥4 distinct with it OFF in the RETEST-10 control — cause and effect hold. The shipped-state skeleton seen on intermediate builds in RETEST-7/8/9 did not recur on the RETEST-10/11 build. Marker-absent pass-through path **NOT TESTED** (no marker-negative unit was logged; the valve path was exercised instead). |
| Grid heights | **PASS, measured in RETEST-4; not re-measured in RETEST-6..11** | Companion tile 392 px / 160.8 dp (was 606 px / 248.6 dp); in-Instagram tile 507 px / 208.0 dp (was 717 px / 294.2 dp, ≈5% over the brief's expectation). The RETEST-6..11 sections contain no grid-bounds measurement, so the RETEST-4 numbers are the last measured evidence and are not claimed as re-proven later. |
| Custom Theme toggle | **PASS, measured in RETEST-4; not re-run in RETEST-6..11** | ON: purple track with the white thumb clearly visible (no white-on-white). OFF: grey track with dark thumb, unchanged. Pending-cancel restore verified in both prefs files. Later passes left flags untouched apart from the RETEST-10 feed control, so RETEST-4 is the last toggle evidence. |
| Update card height | **PASS cold + back-nav, measured in RETEST-4; not re-measured in RETEST-10/11** | Privacy and "Check now" bottoms flush at 1352 px on cold Home and after back-navigation ×2 (the RETEST-3 back-nav defect fixed). Honest caveat kept: the very first entry right after the temporary Glass style switch measured short (1207 px) before a cold relaunch. RETEST-10/11 sections record no update-card bottom measurement. |
| Companion pill at rest | **Accepted known** (decision #1B) | At rest the pill can still cover the Home buttons' second lines; scrolled to the end everything is visible. Recorded as accepted design, not re-scored as a failure in later passes. |
| In-app patcher (no root) | **PASS patch-only** (RETEST-8); install pending | Full patch run completes: runtime-matched BKS keystore staged, classpath assets found ×7, all patch stages, then `verify … rootClassesDexBytes=12020 expectedBytes=12020 accepted=true` → `verify entries=9155 missing=[]` → `patch ok … bytes=296918354`, output SHA-256 `3482658d0f8f3a2618691d9c05af5af017e78ec94b53d7f67556f05599887a88`. (RETEST-7's earlier output `bf11b288…` completed patching but failed that verify step; RETEST-8's size-based accept supersedes it.) **Install step NOT TESTED:** the patched APK carries the built-in patcher signature, so installing it over the official Instagram needs the official app uninstalled first (signature mismatch) — an owner-only action, deliberately not done in any retest. Split-bundle negative check: RETEST-4 PASS stands, not re-proven (skipped in RETEST-6/7/8 per brief). |
| Ghost cross-account | **NOT TESTED (inconclusive)** | Seen sync: with Ghost seen ON and OFF, no "Seen" update appeared in the observer's disappearing-mode thread within the window (RETEST-2/3/4) — inconclusive either way, never a pass. Typing: a transient indicator cannot be observed across two accounts on one virtual screen. Story views: no observer segment appeared in the test account's tray positions checked. RETEST-6..11 ran no observer batch (observer app untouched by brief), so this stays open exactly as before. |
| Chat export (load-all) | **PASS** (every retest) | Completes on the Jump landing-proof finish each pass (15 messages in RETEST-8..11, HTML + media on disk with this-run timestamps, `store=true` logged). |

Automated counts are unchanged by this addendum (docs only, no Gradle run
for it): 740 authored tests, 733 runnable on ARM, 620 passed, 111
ARM-blocked, 2 skipped, 0 ordinary failures — evidence in
`docs/audit/b10-automated-regression.md`. The 111 still need an
x86_64/CI run before any full-pass claim.

### A5 — Still open (not hidden by the verdicts above)

- Jump: the RETEST-10 `initialRow=21` start shape and normal-mode threads.
- Story ring: close-friends ring interaction.
- Feed: marker-absent pass-through path on device.
- Patcher: install step (owner action; official uninstall needed first).
- Ghost cross-account suite (seen / typing / story views) — needs a real
  two-account observer pass.
- From section G3, unchanged: hide-liked-posts and hide-Threads units,
  post-count editor and save-on-close, updater offline state,
  real-keyboard Back, menu-motion capture, legacy-framework cold start,
  and the x86_64/CI run for the 111 ARM-blocked tests.

### Sign-off (addendum)

The section-G sign-off above stands for its own point in time. For this
post-decisions build the sign-off line is:

> 1.0.0 CANDIDATE (post-decisions build) ready for owner verification; push blocked until owner says yes. Patcher install on own phone is owner action only.

No "stable" claim is made: the Jump shape caveat, the pending patcher
install step and the NOT TESTED ghost suite above are still open.
