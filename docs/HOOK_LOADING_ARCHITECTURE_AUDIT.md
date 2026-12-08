# Eclipse 2 Hook-Loading Architecture Audit

Date: 2026-12-02

## Scope and current work state

The beta Instagram build is intentionally out of scope. The only active Manus work item found for this repository is **Complete Eclipse 2 libxposed API 102 Migration**. GitHub PR #24 remains open and draft. No open GitHub issues were returned. The working branch is `fix/remove-deprecated-xposedsharedprefs`; `main` was not modified.

The current branch contains 90 hook classes, approximately 70k Java source lines, 101 test sources, and the recent API-102/downloader fixes through commit `fb755b0c`. Existing feature testing must remain the source of truth for behavior; architecture changes must not silently replace or reset those tests.

## Confirmed architecture

1. `onModuleLoaded()` obtains the module APK and native-library paths.
2. `onPackageReady()` creates the compatibility load-package object and enters `handleLoadPackage()`.
3. `Application.attach()` initializes settings, companion synchronization, logging, DexKit cache, and diagnostics.
4. A process-local `HookInstallCoordinator` prevents duplicate full-sweep workers.
5. The full sweep runs off the Instagram main thread and uses `isolatedInstall()` for failure containment.
6. The critical media phase currently precedes the noncritical sweep and installs feed, post, Story, and Reel hooks first.
7. DexKit descriptors are cached by Instagram version plus module build identity. Cache validity is discovery evidence only; hooks still need to be reinstalled in every process.
8. `FeatureStatusTracker` distinguishes `INSTALLED`, `RUNTIME_OBSERVED`, and `FAILED`. `DiagnosticTracker` currently records installation return status and explicitly does not claim runtime UI success.

## Confirmed risks

### 1. Unnecessary main-loop start race

The worker is currently created during `Application.attach()` and then its `start()` call is posted to the main looper. Starting a Java thread is cheap and does not perform DexKit work on the main thread. Posting the start adds an avoidable scheduling window in which Instagram can create its first UI before even the critical phase begins.

**Action:** start the worker directly from the attach callback after the worker is configured. Keep all hook discovery inside the worker.

### 2. Discovery, installation, and runtime evidence remain separate contracts

A cached method or a successful `hookMethod()` call is not evidence that Instagram executed the active UI path. The current media diagnostics now log builder/row execution, but this contract should remain explicit and should be extended only after runtime evidence is collected from the user’s next session.

**Action:** do not rewrite Reel/Story resolvers solely from install logs. Use runtime callback evidence to choose the next resolver change.

### 3. The full sweep has a single terminal status, while phases are not independently represented

`HookInstallCoordinator` prevents duplicate workers, but it only exposes the whole sweep state. The critical media phase is logged, yet its completion is not represented as a first-class state. This makes it harder for in-app diagnostics to answer whether critical hooks are ready while optional hooks are still scanning.

**Action:** after the direct-start fix is verified, add a small phase status model or equivalent diagnostic entries. Do not redesign every hook around a new framework in the same change.

### 4. Cache validity is correctly conservative but cache failures are mostly implicit

A version/module-build mismatch clears the cache. Individual descriptor decode failures become cache misses. This is safe, but the reason a warm path falls back to DexKit is not consistently visible per feature.

**Action:** add bounded cache-path evidence only where it helps distinguish warm restore from discovery. Do not broaden cache invalidation or introduce speculative beta profiles.

### 5. Settings are mutable while hooks are installed

Companion broadcasts reload volatile feature flags after installation. This is intentional: hooks stay installed and feature behavior is gated at runtime. Architecture work must preserve this behavior and must not treat a flag update as a request to install a second copy of a hook.

**Action:** keep installation process-scoped and idempotent; keep feature enablement runtime-scoped.

## Sequencing policy

The loader should use this order:

1. API-102 lifecycle and module/native paths.
2. Application attach: logging, settings, sync, cache, diagnostics.
3. Start one worker immediately, without main-loop deferral.
4. Critical media phase: media resolver dependencies, post menu, Story menu, Reel menu, and their click paths.
5. Model/class discovery shared by noncritical hooks.
6. Noncritical hooks, each isolated and recorded independently.
7. Mark the whole sweep complete only after all phases return.

A feature currently under manual testing is not reassigned, reset, or refactored based only on installation evidence. Any feature-specific change requires a fresh runtime log showing the failure state and a test that distinguishes the proposed cause.

## Execution gates

- Gate A: direct worker start compiles and all unit tests pass.
- Gate B: APK build and branch cleanliness are verified.
- Gate C: a fresh Instagram log proves whether critical callbacks execute before any further Reel/Story resolver change.
- Gate D: only then implement the next narrowly scoped hook fix, with a regression test where practical.

## Out of scope for this phase

- Instagram beta support.
- Full rewrite of all 90 hooks.
- A new generic hook framework without a demonstrated failure it resolves.
- Reassigning or changing features currently undergoing manual testing.
- Claiming UI success from installation-only diagnostics.
