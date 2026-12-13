# B10a — Automated regression (final measured counts)

- **Branch:** `wip/atlas-9174-verify` @ `7493c9bc` (local only; no push/merge/tag).
- **When:** 2026-12-13, ~04:11–04:17 IST. ARM (aarch64) phone, device charging.
- **Scope:** plan B10 items 10.1–10.6 only. Device rows (10.7) are B10b and are
  **not** claimed here; the CHANGELOG device-status line stays automated-evidence-only.
- **Serialization:** every heavy job ran alone, in order: unit tests → assembleDebug →
  assembleRelease → lintDebug → hook-verify. No parallel Gradle/device work.

## Temperature gate (before every heavy run)

Channel: `su -c 'cat /sys/class/thermal/thermal_zone0/temp'` ÷1000 = °C.
Gate: plugged <40 °C to start; ≥42 °C would be BLOCKED-heat. Max seen: 37.6 °C.

| Step | Before | After |
|---|---|---|
| 10.1 preflight (light) | 36.6 °C | — |
| 10.2 test run 1 | 36.5 °C | — |
| 10.2 test run 2 (after fixes) | 36.6 °C | 36.5 °C |
| 10.3 assembleDebug | 36.4 °C | 36.4 °C |
| 10.3 assembleRelease | 36.4 °C | 36.7 °C |
| 10.5 lintDebug | 37.2 °C | 37.4 °C |
| 10.6 hook-verify (proot) | 37.5 °C | 37.5 °C |

No BLOCKED-heat. No step reached 40 °C.

## 10.1 Preflight — all exit 0 (real exit codes, not pipe-masked)

| Check | Command | Exit | Output |
|---|---|---|---|
| Parity | `python3 tools/parity/build_matrix.py --check` | **0** | `PARITY: 358 rows, 0 problems` |
| Menu index | `python3 tools/menu/gen_menu_index.py --check` | **0** | `MENU-INDEX: OK (99 rows, 23 sections)` |
| Registry | `python3 tools/registry/generate.py --check --strict` | **0** | (clean, no output) |

### Parity stale entry found and fixed (LoopStories)

The parity check itself passed, but inspection found a stale live claim:
`tools/parity/mapping.py` still mapped `loop_story` →
`("existing", "LoopStories", "keep", "")`, and the rendered matrix doc said
HOOKED/keep. In reality the loop-stories stub was removed in commit `ee24a0d2`
(flag + settings key + string deleted; no hook class ever existed behind it —
`grep LoopStories app/src/main` = 0 hits). The 457 registry snapshot JSON still
lists the old entry; that file is a historical snapshot of what the 457 offline
report said, so it was left unchanged.

Fix applied (only parity files touched): mapping row →
`("missing", "-", "defer", "stub flag removed for 1.0.0 (no hook behind it); re-add only with a hook-verify PASS plus device replay proof")`,
matrix doc regenerated, `--check` re-run exit 0 (358 rows, 0 problems).

## 10.2 Unit tests — 620 passed / 111 ARM-blocked / 2 skipped / 0 ordinary failures

Command: `./gradlew :app:testDebugUnitTest --offline` (107 test classes in XML results).

| | Baseline @`355f6650` | Run 1 (before fixes) | **Final run 2** |
|---|---|---|---|
| Authored `@Test` (`grep -c "@Test" app/src/test`) | 750 | 740 | **740** |
| Runnable on aarch64 (authored − 7 filter exclusions) | 743 | 733 | **733** |
| Passed | 632 | 619 | **620** |
| ARM-blocked (`UnsatisfiedLinkError`, Robolectric native) | 109 | 109 | **111** |
| Skipped | 2 | 2 | **2** |
| Ordinary failures | 0 | 3 | **0** |

Gradle task verdict is FAILED in both runs solely because of the ARM-blocked
Robolectric set (`UnsatisfiedLinkError … libc.so.6` at `NativeLibraries.java:-2`).
That is an environment verdict, not app failures and not passes. A full-pass
claim still requires an x86_64/CI machine where the Robolectric native loads.

### Authored-count delta (−10) — explained per file (`355f6650` → HEAD)

| File | Δ | Why |
|---|---|---|
| `utils/hooks/HookGuardPolicyTest.java` | −11 (deleted) | Dead crash-guard system deleted in B1 (delete branch) |
| `utils/core/HookInstallCoordinatorTest.java` | −4 (deleted) | Same deletion |
| `mods/security/GlassPolicyTest.java` | −3 (deleted) | In-Instagram glass deleted in B5 |
| `compat/LegacyUnsupportedTest.java` | +2 (new) | B3 legacy-unsupported tests |
| `Xposed/ModuleInstallIsolationTest.java` | +5 | B1 installer-isolation coverage |
| `utils/update/UpdatePolicyTest.java` | +1 | Builder-added |
| **Net** | **−10** | 750 → 740; runnable 743 → 733 |

The 7 aarch64 filter exclusions are unchanged: `InsetOverlapTest.locationPicker` (1),
`SecondaryScreensScreenshotTest.location*` (2), `CompanionA11yAuditTest` whole class (4).

### Ordinary failures found in run 1 — both trivial, fixed, rerun shows 0

1. **`ReleaseVersionTest.versionIs1StableAboveOriginalBeta`** — ordinary
   `ComparisonFailure`: expected `1.0 stable`/26, was `1.0.0` (B0 item 0.1 changed
   the release identity in `app/build.gradle` but this test was never updated).
   *Fix (test only):* expected `"1.0.0"` / `27`.
2. **`LinkSettingsActionsTest` (2 tests)** — `ExceptionInInitializerError` caused by
   `RuntimeException: Method getMainLooper in android.os.Looper not mocked` at
   `DialogUtils.<clinit>` (`DialogUtils.java:487`, the static search-debounce
   `Handler`). Introduced by B5 commit `df9477b3` (post-baseline): the class can no
   longer initialise under the plain not-mocked android.jar. Production behaviour is
   unaffected (a real Looper exists on device). *Fix (test only):* run the test under
   `RobolectricTestRunner` (`@Config(sdk=34)`, same pattern as `LoggingRedactionTest`).
   Consequence on this ARM machine: these 2 tests move from ordinary-fail to
   ARM-blocked (111 = 109 + 2), and pass on x86_64/CI. **Follow-up note (not done in
   B10):** lazy-initialising that static `Handler` in `DialogUtils` would remove the
   fragility at the source; that file is B1/B5-owned and was not touched here.

### ARM-blocked classes (no execution evidence on this machine — 111 tests)

Robolectric sets reporting `UnsatisfiedLinkError`: `ScreenshotTest` (22),
`SecondaryScreensScreenshotTest` (12, of its runnable set), `AppearanceThemeTest` (11),
`SettingsBackupManagerTest` (10), `HyperSpringNavigationTest` (10),
`CompanionFeaturesTest` (7), `InsetOverlapTest` (6, of its runnable set),
`GlassNavPillDirectTest` (5), `FeatureCatalogTest` (5), `LegacyMediaSaveTest` (5),
`LoggingRedactionTest` (4), `CompanionEntranceTest` (3), `GlassComponentsTest` (3),
`ShareProofTest` (3), `CloneTrustHostTest` (3), `LinkSettingsActionsTest` (2, new).

Skipped (2): `Mp4JoinTest.ffmpegReadsAndDecodesTheJoinOfRealTracks`,
`Mp4JoinTest.ffmpegVerifies1080PortraitVideoWithAudioWithoutChangingEncodedPackets`
(ffmpeg absent on ARM — environment, unchanged from baseline).

Final counts were written into `AGENTS.md` (Verification section) and
`CHANGELOG.md` (1.0.0 "Testing status", automated evidence only).

## 10.3 Builds + APK gates

| Build / gate | Result |
|---|---|
| `./gradlew :app:assembleDebug --offline` | **BUILD SUCCESSFUL** (mandatory gate PASS) |
| `./gradlew :app:assembleRelease --offline` | **BUILD SUCCESSFUL** (unsigned, 17,975,758 bytes) |
| `check-api102-apk.py` (debug) | **FAIL exit 1** — see below |
| `scan-apk.py` (debug) | **FAIL exit 1** — see below |
| `check-api102-apk.py` (release) | **FAIL exit 1** — see below |
| `scan-apk.py` (release) | **FAIL exit 1** — see below |
| `check-native-alignment.sh` (release) | **PASS exit 0** — all 64-bit `.so` LOAD segments ≥16 KB |
| `apksigner verify` | **SKIPPED** — no signed release artefact exists (release built unsigned; signing env is owner-only) |

APK hashes: debug `ee722324…ac4ed` (21,474,962 bytes);
release-unsigned `c2525a7c…276ba6` (17,975,758 bytes).

**Release verdict (Arch P1-4):** the compileSdk 34 × targetSdk 36 combination on
AGP 8.7.0 **builds fine** — no toolchain bump was made in B10 and none is needed
for the build itself.

**APK-gate FAILs — root cause (not hidden):** both api102 gates fail on the same
two findings in both APKs: `assets/xposed_init` is packaged, and DEX files
reference `de.robv.android.xposed` (9 occurrences). This is the deliberate B3
decision (plan 3.2): `assets/xposed_init` → `LegacyEntry` is kept so legacy
frameworks get one loud "unsupported" line instead of a silent no-op, and the
legacy entry necessarily references the API-82 classes. The gates predate that
decision and were not updated with it; CI (`.github/workflows/main.yml:106,113`)
runs both gates on the debug APK, so CI would be red on this point independent
of B10. **B10 does not forward-fix packaging or gates.** Open owner decision:
update the two gates to allowlist exactly the `LegacyEntry` legacy surface
(entry list + its API-82 references), or drop the legacy entry and accept
silence on legacy frameworks. Until then: **APK gates = FAIL (decision-caused,
unresolved)**. Everything else in the gates (module.prop/java_init.list/scope
checks) reported no additional problems beyond those two findings.

## 10.4 Minify decision — ship 1.0.0 unminified (default, flag untouched)

- `app/build.gradle` release block keeps `minifyEnabled false`; a comment now
  states the rules are inert while minify is off and must not be trusted, and
  that enabling shrink needs narrow keeps + a full gate rerun on the minified
  artefact.
- `app/proguard-rules.pro` header now says the same above the existing
  `-dontobfuscate` / `-dontoptimize` / keep-all rules.
- No flag flip, no rule changes. Evidence: `minifyEnabled false` at
  `app/build.gradle` release block; release APK built above is unminified.

## 10.5 Lint — BUILD SUCCESSFUL, baseline delta 0

`./gradlew :app:lintDebug --offline` → **BUILD SUCCESSFUL**.

| | Count |
|---|---|
| Pinned in `app/lint-baseline.xml` (MissingTranslation only) | 471 (unchanged) |
| New/unpinned MissingTranslation reported | **0** |
| Errors | **0** |
| Warnings reported | 397 (+ 7 Information = 404 issues in `lint-results-debug.xml`) |

No new string was added untranslated and the baseline was not regenerated:
delta = 0, no FAIL condition. Warnings are reported, not gated (largest groups:
`UnusedResources` 58, `PluralsCandidate` 43, `VectorPath` 41, `Untranslatable` 29).

## 10.6 Hook-verify (full, once, serialized) — 82/1/1/5/0, zero delta

Method (per device-continuation doc): proot-Ubuntu glibc JDK 21,
`--skip-gradle` against fresh debug classes (assembleDebug above), IG APK
457.0.0.55.73 (`base.apk`), `HOOKVERIFY_LOCK` set.
Host-Java path was not retried (documented `UnsatisfiedLinkError` for the
host-built DexKit native lib; proot is the documented working path).

**Result: `TOTAL: 89 steps OK=82 PARTIAL=1 FAIL=1 NO-HOOK=5 ERROR=0`** —
identical totals to the 82/1/1/5 baseline. Report:
`tools/hook-verify/build/report.md` (this run overwrote the 02:32 continuation run).

Per-step diff against that previous run's report: **zero deltas** — no step
changed status bucket and no step changed hook count. The 7 non-OK steps:

| Status | Step | Reading |
|---|---|---|
| PARTIAL | `VoiceMessageDownloadHook` (hooks=7) | `!!` lines read: compose-row lookup hit the offline harness stub (`hook-verify stub: Instagram code does not run on the host JVM`), translate row unavailable (`labelField=false`); main path resolved (`lookups=1 factories=1 dispatchers=4 mapper=true`). Harness limitation, not a 457 lookup miss for the hooked members. |
| FAIL | `LocationSpoofHook (harness)` | Every failure line is a known harness gap; lookups resolved. Confirm on device (B10b). |
| NO-HOOK | `NotificationRegistrationHook` | Lazy/runtime install expected; offline artifact class. |
| NO-HOOK | `JumpToFirstMessageHook` | Known bucket; device evidence says the menu entry exists (list-finding is the separate device FAIL tracked in B10b). |
| NO-HOOK | `ReadReceiptChatHook` | Device evidence says the chat-menu entry renders; offline artifact. |
| NO-HOOK | `ExternalBrowserHook` | Runtime-only install class. |
| NO-HOOK | `FeedVideoDownloadHook` (first entry) | Its second entry is OK with hooks=2 in the same run. |

Note: vs the original December visible-in-one-place comparison, `instagramUI`
was hooks=5 then and is hooks=6 now (still OK; totals unchanged) — already
recorded by the continuation run, unchanged since.

Hook-verify proves hooks attach against this one IG build; it does not prove
runtime behaviour. Ungated installs remain outside this proof by design.

## Files changed by B10a

- `docs/audit/b10-automated-regression.md` (this report, new)
- `tools/parity/mapping.py` + `docs/parity/MYINSTA_PARITY.md` (stale loop-story row fix, 10.1)
- `app/build.gradle`, `app/proguard-rules.pro` (minify inert-comments only, 10.4; flag untouched)
- `app/src/test/.../ReleaseVersionTest.java`, `.../LinkSettingsActionsTest.java` (trivial test fixes, 10.2)
- `AGENTS.md`, `CHANGELOG.md` (final measured counts, automated-evidence wording)

No other source edits. No push/merge/tag.

## Open items carried out of B10a

1. **APK gates FAIL as written** (api102 ×2 scripts, debug+release) vs the
   deliberate B3 legacy-entry decision — owner scoped decision needed
   (allowlist the `LegacyEntry` surface in the gates, or drop the entry).
   CI `main.yml` runs these gates on debug.
2. **Full unit-pass evidence still needs x86_64/CI** — 111 Robolectric tests
   (16 classes listed above) have no execution evidence on ARM. Not a pass claim.
3. **`DialogUtils` static-Handler fragility** (B5 `df9477b3`): plain-JUnit tests
   touching the class now need Robolectric; test-side workaround applied,
   production lazy-init is the real follow-up (B1/B5-owned file, not B10).
4. **Release artefact unsigned** locally by design (owner signing env only);
   `apksigner` gate pending a signed build.
5. **Device rows (10.7) pending B10b** — nothing in this report claims device
   behaviour; CHANGELOG device-status lines are unchanged in substance.

## APK gates resolution

Both api102 gates (`check-api102-apk.py`, `scan-apk.py`) now allowlist exactly
the B3 legacy-entry surface; everything else legacy still fails. Gate CLIs and
the CI workflow are unchanged (only the scripts' internal legacy logic
changed). No app code or build files touched.

**Enumeration evidence** (debug + release APKs from the 10.3 builds; HEAD
`69565f20` touched docs/tests/comments only, so the 04:14 APKs match HEAD
code — no rebuild needed):

- `assets/xposed_init` in both APKs is exactly
  `io.github.somilkhan.instaeclipse2.Xposed.LegacyEntry\n` (one line).
- 9 `de.robv.android.xposed` type descriptors exist in the DEXes
  (`IXposedHookLoadPackage`, `IXposedHookZygoteInit`,
  `IXposedHookZygoteInit$StartupParam`, `callbacks.XC_LoadPackage$LoadPackageParam`,
  `XC_MethodHook`, `XC_MethodHook$MethodHookParam`, `XC_MethodHook$Unhook`,
  `XSharedPreferences`, `XposedBridge`); **no** de.robv class is *defined* in
  either APK.
- Exactly 4 classes reference them (identical in debug and release,
  cross-checked with an independent DEX parser):
  `Xposed/LegacyEntry`, `xposedcompat/LegacyBackend`,
  `LegacyBackend$1` (anonymous `XC_MethodHook` subclass) and
  `LegacyBackend$2` (anonymous `Unhook` wrapper holding a de.robv `Unhook`).
  `ModernEntry` and every other class are clean.

**Allowlist design:** `xposed_init` passes only when its content is exactly
the one allowlisted entry line (extra lines/entries fail). DEX legacy
references are attributed per referencing class — hierarchy, field/method
signatures, code operands (type/field/method/proto/string/call-site/method-
handle), annotations, static values and catch types — and pass only for the
4 allowlisted classes. Legacy type ids attributed to no class, unparseable
DEX content and unattributed legacy byte patterns fail closed.

**Verification** (temp 35.3–35.5 °C, charging gate <40 °C; light Python only):

| Run | Result |
|---|---|
| `check-api102-apk.py` + `scan-apk.py` on debug APK | PASS, exit 0 (both) |
| `check-api102-apk.py` + `scan-apk.py` on release APK | PASS, exit 0 (both) |
| Synthetic fake APK (extra bogus `xposed_init` entry) | FAIL exit 1 (both gates name the non-allowlisted content) |
| Real debug APK copy, extra bogus `xposed_init` line | FAIL exit 1 (both gates, 1 problem each) |
| Real release APK copy, `ModernBackend` superclass patched to a de.robv type | FAIL exit 1 (both gates name `ModernBackend` as outside the allowlist) |

Open item 1 above is resolved by this change.
