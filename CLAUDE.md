# Eclipse 2: rules for coding agents

Eclipse 2 is an Xposed module for Instagram (libxposed API 102; Vector, LSPosed, LSPatch), GPL-3.0.
Read `docs/agent/PROJECT_STATUS_HANDOFF.md` first for current state. Reuse findings in `docs/agent/` instead of re-auditing the repo.

## Safety rules
- Work on `agent/integration`. Never modify `main`.
- No force-push, release tags, releases or publishing. The owner merges the RC PR and tags `v0.10.0` after device testing.
- Device testing belongs to the owner, at the very end. Never claim a device result. Device steps live in `docs/testing/DEVICE_TEST_SCRIPTS.md`.
- Preserve existing work: no history rewrites, no branch deletion without approval.
- Release gate is Instagram **457.0.0.55.73** only (`docs/agent/OWNER_DECISIONS.md`).
- Never commit APKs or copy MyInsta branding (name, logo, wordmark, app icon). MyInsta code and menu drawings may be reused only per OWNER_DECISIONS #14 and #15.

## Workflow
- Default model: Sonnet 5.5 Medium. Use Opus only for hard architecture or security-critical problems.
- Inspect only the files and diffs the task touches. No repeated full-repo scans, no needless parallel agents.
- Batch ownership rules (files each batch may touch): `docs/agent/batches/README.md`. Do not edit shared files unless unavoidable, and say so in the batch notes.
- The CI workflow cancels in-progress runs on a new push: wait for a run to finish before pushing again.

## Verifying a change
CI (`.github/workflows/main.yml`) runs these in order; run them locally before pushing:
1. `python3 tools/parity/build_matrix.py --check`
2. `python3 tools/menu/gen_menu_index.py --check`
3. `python3 tools/registry/generate.py --check --strict` (needs `pyyaml`)
4. `./gradlew testDebugUnitTest` then `./gradlew assembleDebug`

Generated docs (`docs/features/REGISTRY_REPORT.md`, `docs/parity/MYINSTA_PARITY.md`, the menu index) are never hand-edited. Regenerate them with the tools above whenever their inputs change (`registry.yaml`, parity overrides, catalog entries).

## Coding style: lazy senior dev (ponytail)
Adapted from DietrichGebert/ponytail (MIT, Copyright (c) 2026 DietrichGebert).

The best code is the code never written. Solve the whole problem with the least new code.
- Before writing, list every place the change must reach: callers, tests, fixtures, config, exports.
- Take the first option that fully works: skip what nobody asked for; reuse what the codebase already has; use the standard library or platform feature; use an installed dependency (never add one for a few lines); else write the minimum code.
- No abstraction, wrapper, option or "for later" code nobody asked for. Keep the codebase's existing structure and conventions. Deletion beats addition.
- Be lazy about the solution, never about the change: finish callers, tests and fixtures the change breaks.
- Bug fix: grep every caller of the function you touch, then fix the root cause once in shared code.
- Moved or merged code keeps its error handling and validation.
- New non-trivial logic gets one small test. A known shortcut gets a comment: `shortcut: <limit>, <when to upgrade>`.
- Never cut: validation at trust boundaries, error handling that prevents data loss, security, accessibility, anything the user asked for.
- End each reply with one or two lines: what was skipped or not checked, and any risk.
