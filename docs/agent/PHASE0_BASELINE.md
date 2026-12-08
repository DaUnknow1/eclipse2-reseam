# Phase 0 — Baseline report (agent)

Date: 2026-12-02. Branch: `agent/phase0-baseline` (from `main`). No production code changed.

## A1. Capability check

| Capability | Y/N | Detail |
|---|---|---|
| Physical Android device or emulator | N | Cloud sandbox, no adb, no KVM |
| LSPosed with API 102 support | N | — |
| Instagram 457.0.0.55.73 APK in hand | N | Owner must supply APK + SHA-256 (report used `956023e1…d2803653a3844e19e0cc76aa6de60152d6`, arm64, vc 386314291) |
| Outbound network (GitHub API, Maven Central) | Y | `repo1.maven.org` HTTP 200; `gh` works |
| GitHub write access | Y | `viewerPermission=ADMIN`. Agent only writes `agent/*` branches |
| Gradle build + unit tests runnable | Y (via CI only) | No local JDK/SDK. Builds and tests run in GitHub Actions `Build Debug APK`, which triggers on every PR |

Consequence: every RUNTIME-OBSERVED / BEHAVIOR-VERIFIED / DEVICE-TESTED item is `NOT RUN (no device)`. The legacy hook-verify harness is `NOT RUN (no APK)`.

## Live state vs. snapshot

| Item | Snapshot | Live (2026-12-02) | Evidence |
|---|---|---|---|
| `main` | `7307e404` | `7307e404076d31c5288965dd30b101a342fe6722` (same) | `git log -1 origin/main` |
| PR #24 head | `fb29182e` | `fb29182ee8778368e381101e1c1ccebba4681b32` (same), Draft, MERGEABLE | `gh pr view 24` |
| PR #24 CI | "no statuses" | **`build_debug_apk` SUCCESS** (run 46739368087) | `gh run list` |
| PR #24 vs main | — | merge-base `aaf42c20`; branch +14 commits, main +3 (PR #25); 141 files, +1742/−373 | `git rev-list`, `git diff --stat` |
| Tags | v0.9.1 latest | v0.8.4, v0.9.0, v0.9.1 | `git tag` |
| `versionName`/`versionCode` (main) | — | `0.9.1` / `24` | `app/build.gradle:14-15` |
| Xposed API (main) | api-82.jar | `compileOnly files('libs/api-82.jar')`, `assets/xposed_init` present | `app/build.gradle:121` |
| Xposed API (PR #24) | 102.0.0 | `compileOnly 'io.github.libxposed:api:102.0.0'`, `META-INF/xposed/{java_init.list,module.prop,scope.list}` | `git show` on branch |
| Open issues | — | none | `gh issue list` |

## Release automation (A6) — read, not triggered

`release.yml` runs **only on tag push** `v*.*.*`. It builds a signed APK with repo secrets, publishes a GitHub Release, then (PR #25) publishes the same APK to `Xposed-Modules-Repo/io.github.somilkhan.instaeclipse2` as tag `<versionCode>-<version>` using `XPOSED_REPO_TOKEN` (skips with a warning if unset). For stable tags it then **pushes a `version.json` bump directly to `main`**.

Phase 5 interaction: the new Releases-API update manager must not coexist with `version.json` long-term (A7 Q3). Until the owner decides, the workflow's `version.json` push must be kept, or removed in the same PR that makes the Releases API the single source. This engagement creates no tags, so none of this runs.

## Baseline tests

| Suite | Result | Evidence |
|---|---|---|
| Unit + Robolectric/screenshot (`testDebugUnitTest`) on main-equivalent code | Pending CI on this PR (adds a step that writes pass/fail/skip counts to the job summary) | `.github/scripts/test-summary.py` |
| Legacy hook-verify on 457 | NOT RUN (no APK). Committed report: 93 steps, OK 86 / PARTIAL 1 / FAIL 1 / NO-HOOK 5; features HOOKED 90 / BROKEN 1 (`ChatTranslate`) / SILENT 8 | `docs/hook-verify/report-457.0.0.55.73-386314291.md` |
| Instrumentation tests | NOT RUN (no device) | — |

## Feature registry (A12)

Created by `tools/registry/generate.py` → `docs/features/registry.yaml` and `docs/features/REGISTRY_REPORT.md`. It uses evidence only: 94 feature IDs from `FeatureManager`, pref keys from `SettingsManager`, hook classes found by flag reference, 457 offline results from the committed report. Fields with no evidence are `UNKNOWN` (description, source, 457 target mapping, limitations).

`--check` reports 30 consistency problems, all listed in `REGISTRY_REPORT.md`:
- 13 registered hook classes are installed inside another step (e.g. `MediaMenuFeatures`, `ConversationMenuHook`, `IgThemeEngine`), so they are not separate verify-inventory steps.
- 17 hook-named classes have no feature-status entry (e.g. `AccountLimitHook`, `AirplaneModeHook`, `HighResolutionImageHook`, `SwipeToCameraHook`). Some are helpers (`ViewHookUtil`, `LifecycleHookUtil`, `BottomSheetHookUtil`).

These are not wired into CI yet. That waits until the list is resolved, so CI does not go red on known gaps.

## Confirmed bugs (source level, PR #24)

1. **Callback exceptions are not isolated.** `compat/XposedBridge.invoke()` calls `callback.callBefore(p)` / `callAfter(p)` with no try/catch, and `XC_MethodHook.callBefore` rethrows. A throwing feature callback propagates into Instagram. Legacy Xposed logged it and continued. Level: SOURCE. Evidence: `compat/XposedBridge.java:39-44`, `compat/XC_MethodHook.java:15-16` on `fb29182e`.
2. **`unhookMethod(Member, XC_MethodHook)` is an empty body.** It has no call sites in `app/src/main` outside `compat/`. The only shipped unhook is `setterHook.unhook()` in `DisableDoubleTapLikeHook.java:279`, which uses the handle path. It still needs to be checked that `Unhook.unhook()` really calls `HookHandle.unhook()`. Level: SOURCE.
3. **Exception mode is not selected explicitly** for the interceptor (A9 requires an explicit choice and a test).

## Suspected risks (unproven)

- The `XSharedPreferences` wrapper returns defaults when `PROP_CAP_REMOTE` is absent. Settings would silently be off (release blocker per brief).
- `p.args` mutation in a before-callback is passed to `chain.proceed(p.args)`. Mutation in an *after*-callback, and multi-callback ordering, are untested.
- `wip/ui-liquid-snapshot` (5d8b3d8b, 2026-11-27, 52 files): an iOS switch, a liquid-glass view and a scroll edge effect. It may be relevant to Phase 4 UI. Only read, not modified.

## Next batch (Phase 1, first slice)

Branch `agent/api102-complete` = PR #24 head + merge of current `main` (no force-push). Then:
1. Exception isolation in `invoke()`, matching legacy semantics (before-throw → original runs; after-throw → restore prior result), plus an explicit exception mode.
2. JVM unit tests for the callback contract, using a fake `XposedInterface`/`Chain`: setResult, setThrowable, arg mutation, static, constructor, priority order, unhook.
3. A Gradle APK-scan task that fails on `de.robv.android.xposed`, `api-82.jar`, `assets/xposed_init`, or missing `module.prop` keys.

## Owner questions (A7)

1. Instagram builds in scope: default 457 = gate, 458 = non-regression?
2. Clone packages: default out of scope, behavior preserved?
3. Update source: default Releases API single source, `version.json` kept one release as fallback?
4. Is `https://t.me/Eclipse2discussion` the official community?
5. Please supply the Instagram 457.0.0.55.73 APK (+SHA-256) and the MyInsta APK. Upload them, or say where to get them.
