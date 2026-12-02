# Project status handoff

Incremental log. Append new entries at the top of "Log"; do not rewrite older ones.

## Branch stack (all PRs are drafts)
`main` (untouched since 0.9.1) <- #34 `agent/phase6-rc` <- #39 `agent/parity-complete` <- #49 `agent/integration` (lead branch).
#47 Browse and #48 Like Protection are merged into `agent/integration` (via #51, #50).

## Open items
1. **Restore `docs/parity/MYINSTA_PARITY.md`.** It was dropped on `agent/integration` (commits `9b08d71c`, `52359ed2`, `1f5af2c0`) to avoid merge conflicts and never regenerated. `build_matrix.py --check` passes without it, so CI is green, but folding up the stack would delete the tracked file. Fix: `python3 tools/parity/build_matrix.py` (writes the file, 358 rows, 0 problems) and commit it. About 100 KB, so do it from a local checkout, not through the API.
2. **Stale 457 hook-verify report.** `docs/hook-verify/report-457.0.0.55.73-386314291-api102.md` was last regenerated at `3fea5d6` (parity batch 1) and does not cover later batches. Regenerate with `IG_APK=<apk> tools/hook-verify/run.sh` (needs the reference APK, see `docs/REFERENCE_APKS.md`).
3. **Deferred Like Protection areas:** stories, notes, DM reactions. Blocked on a device trace (script LP6 in `docs/agent/batches/likeprotect.md`).
4. **Build environment:** the cloud container has no JDK or Android SDK, so Gradle tests only run in CI.
5. **Fold-up:** after #49 is green and reviewed: #49 into #39, #39 into #34, #34 into `main` (owner decision, then device testing, then tag `v0.10.0` per `RELEASING.md`).
6. **Device testing:** 0% done; reserved for the owner at the very end.

## Log
### 2026-12-02
- PR #49 CI was failing at the registry gate in 12 s (job 143665260968): commit `c83267c0` changed `registry.yaml` but `docs/features/REGISTRY_REPORT.md` was not regenerated.
- Fixed in `40e30546` (one-line report change, byte-identical to generator output). CI run 46957170639 on that head: **success** (2m34s, tests and `assembleDebug` included).
- PR #39's earlier failure (Analyzer risk-label test contradiction) is fixed by `d8abc31f`, already in `agent/integration`.
- Open issues: none. GitHub's "6 open issues" count is the 6 open draft PRs.
- Added `CLAUDE.md` with project rules and the ponytail coding-style rules.
