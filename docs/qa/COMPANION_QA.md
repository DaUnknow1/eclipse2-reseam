# Companion app QA (Phase 4)

Scope: the Eclipse 2 companion app (the launcher UI, not the Instagram hooks).
Evidence levels follow the handoff ladder. Nothing here is DEVICE-TESTED yet:
every device row is `NOT RUN (no device)` and `HANDED OFF` to
[`docs/testing/DEVICE_TEST_SCRIPTS.md`](../testing/DEVICE_TEST_SCRIPTS.md) (added in the Phase 5 PR).

## Screen and flow inventory

| Screen / flow | Entry point | Main actions |
|---|---|---|
| Home | Launcher, tab 1 | Module status, Launch / Restart Instagram, Get APK, quick shortcuts (edit dialog) |
| Features | Tab 2 | Search, sections, toggles, per-feature sub-menus, color picker |
| Logs | Tab 3 | Live log, filter, copy/share (redacted), clear |
| Help | Tab 4 | Get help (GitHub Issues), Community (Star, Telegram, Phase 5), About (version, source, updates in Phase 5) |
| Backup / restore | Features → settings | Export / import JSON |
| Update prompt | App start | Phase 5 replaces VersionCheckUtility with the update manager |

## Test matrix

| Check | Method | Result | Evidence |
|---|---|---|---|
| Touch targets ≥ 48dp (A10) on all four tabs, light / dark / 1.3x font | `CompanionA11yAuditTest` (Robolectric, native graphics, STRICT) | PASS after fixes | commit 8b630704 |
| Text contrast ≥ 4.5:1 against the rendered background (pixel-sampled) | same | PASS | commit 8b630704 |
| No vertically clipped text at 1.3x font | same | PASS | commit 8b630704 |
| Large-font screenshots of all tabs | `ScreenshotTest` (`-Pie.screenshots`) | Rendered locally, not committed (only `final/` renders are tracked) | ScreenshotTest |
| Shortcut rows announced as one Switch with state | HomeFragment AccessibilityDelegate + audit | PASS (SOURCE + Robolectric) | HomeFragment.java |
| TalkBack walk-through | Device | NOT RUN (no device), HANDED OFF | DEVICE_TEST_SCRIPTS.md §A11y |
| Real 200% system font + display size | Device | NOT RUN (no device), HANDED OFF | DEVICE_TEST_SCRIPTS.md §A11y |

### Fixes made by the audit (8 findings per mode, all on Home)

- `Widget.IE.Button.Capsule` minHeight 40dp → 48dp (Launch / Restart / Get APK).
- `Widget.IE.Button.PlainIcon` 44dp → 48dp (shortcut edit).
- Quick-shortcut rows: the ≥52dp row is the single target; the 31dp switch is visual only.

## Static audit findings

| Area | Finding | Status |
|---|---|---|
| `VersionCheckUtility` | Holds the Activity through a WeakReference; result is dropped if the Activity is gone or finishing. No leak. | OK; removed in Phase 5 (replaced by `UpdateChecker`) |
| `LoggingFragment` | Background executors are shut down in `onDestroy`. | OK |
| Network on main thread | None found (grep of `HttpURLConnection` / `openConnection` / `URL(` call sites; all run on executors or worker threads). | OK |
| Log output | All lines pass through `LogRedact` (URLs, ids). Phase 5 adds a test for the new update log lines. | OK |

## Device definition-of-done items

All `HANDED OFF`: TalkBack order and labels, 200% font, dark-mode contrast on a
real OLED screen, and rotation / process death on each tab.
