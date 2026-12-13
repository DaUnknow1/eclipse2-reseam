# B4 count definition — companion "switches on" vs in-Instagram hook health (item 4.13)

- **Branch / HEAD at writing:** `wip/atlas-9174-verify` (B4d changes on top of `6e4adbfe`).
- **Scope of this note:** companion side only. The in-Instagram side (`DialogUtils`
  health pill) is B5's scope (plan item 5.6); B5 mirrors the definitions below.
  `DialogUtils` was not touched by B4d.

## The three numbers and where each comes from

### 1. Companion Home: "46 switches on" (was "%d features enabled")

- **Code:** `HomeFragment.countEnabledFeatures()` (`fragments/HomeFragment.java`),
  displayed via plurals `home_features_enabled` in the v6 status line and the
  Material status card; the same count feeds the dock Features badge
  (`MainActivity.updateNavBadge` via `getEnabledFeatureCount()`).
- **Universe (disjoint, verified statically — no key appears in two sets):**
  1. `FEATURE_KEYS` — 112 hand-listed boolean pref keys mirroring the Features
     switches (quick-toggle menu config, Extreme Mode master and derived flags
     deliberately excluded per the array's own comment). Unset keys count at
     their `FeatureFlags.defaultOn(key)` default.
  2. `ExtrasFeatures.flags()` — 9 keys, counted at default-off.
  3. Top-level (`parent == null`) BOOL entries of `FeatureCatalog.ALL` — at
     writing exactly 1 key (`myinsta_glass`, default off; B5 item 5.1 removes
     the dead glass entries, after which this loop contributes 0 until new
     catalog BOOLs land).
- **Definition:** number of user-facing switches whose effective value
  (stored value, else default) is on. It says nothing about whether any hook
  attached inside Instagram. Label is now "%d switch(es) on"
  (`values/strings_home.xml`, default values only; locale copies are B7's).

### 2. Device flag dump: "52 booleans true"

- **Source:** `eclipse2_prefs.xml` inside Instagram (`master-device-verify.md`
  §Environment): every boolean entry physically stored as `true`, including
  internal/master keys that are not user switches.
- **Definition:** raw stored-true count over the whole prefs file — a superset
  of (1)'s universe, with two differences: (a) keys outside the companion
  universe are included; (b) unset-but-default-on keys are absent (no stored
  entry), whereas (1) counts them at their default.

### 3. In-Instagram pill: "Runtime 0 · Installed 44 · Pending 1 · Failed 0"

- **Code (B5-owned, read-only trace):** `DialogUtils.buildStatusChips()`
  (`utils/dialog/DialogUtils.java:882ff`) renders `menu_health_summary`
  (Runtime %1$d · Installed %2$d · Pending %3$d · Failed %4$d) from
  `FeatureStatusTracker.getHealthStatus()`.
- **Universe:** features registered as enabled by `FeatureManager.refreshFeatureStatus()`
  (`setEnabled` per named hook, per ExtrasFeatures flag, and per catalog
  **status id** — catalog entries sharing one hook are grouped into a single
  status, `FeatureManager.java:351-362`). This is a per-hook registry, not a
  per-switch registry.
- **Definition of each bucket** (`FeatureStatusTracker.HealthState`):
  Runtime = hook reported a successful runtime path; Installed = hook
  attached (`setHooked`) but not yet exercised; Pending
  (`NOT_EXERCISED`) = registered enabled, no install/runtime signal yet;
  Failed = marked broken with a reason. Only enabled-and-registered features
  appear at all.

## Reconciliation against the device dump (52 stored-true keys)

Static set computation over the dump list in `master-device-verify.md:34-47`:

| Bucket | Keys | Count |
|---|---|---|
| In `FEATURE_KEYS` | (45 listed below) | 45 |
| In `ExtrasFeatures.flags()` | `reelsAutoScroll` | 1 |
| In top-level catalog BOOL | — | 0 |
| **Companion count** | | **46** |
| Stored-true but outside the companion universe | `confirmFollow`, `confirmUnfollow`, `downloaderUseOriginal`, `isGhostModeEnabled`, `safePacing`, `themeLightMigratedV1` | 6 |
| **Dump total** | | **52** |

The 6 excluded stored-true keys are not switches counted by (1):
`confirmFollow`/`confirmUnfollow` are legacy singular/plural aliases (the
counted switch is `confirmFollows`); `downloaderUseOriginal` and `safePacing`
are default-on behaviours with no switch in `FEATURE_KEYS`;
`isGhostModeEnabled` is the ghost master derived from its sub-switches;
`themeLightMigratedV1` is a one-time migration marker. Default-on accounting:
`lockUseFingerprint` is both stored-true and in `FEATURE_KEYS` (counted once,
as stored); the other `FeatureFlags.defaultOn` keys (`downloaderUseOriginal`,
`safePacing`, `crashReports`) are outside the companion universe, so no
stored-vs-effective mismatch arises for this dump.

**Conclusion: the companion count source is correct** — 46 is exactly the
stored-true intersection with its defined universe; there is no double-count
(the three sets are disjoint) and no under-count. Only the label was wrong:
"features enabled" read like the in-Instagram installed count (3). B4d
therefore changes the companion label to "switches on" and leaves the
counting code unchanged apart from a definition comment.

The in-Instagram total for the same flag set was 45 registered enabled
(44 Installed + 1 Pending). The 1-difference vs 46 is definitional, not an
error on either side: registration in (3) is per hook/status-id (catalog
grouping, `FeatureManager.java:351`), and at least one counted switch has no
status registration of its own — `lockUseFingerprint` (stored-true in the
dump, counted in (1), absent from `FeatureManager`). An exact per-key mapping
of the remaining difference needs a device-side registration dump (B5/B10);
the mechanism above is sufficient to explain a small delta and neither
number is derivable from the other.

## Mirror obligation for B5 (item 5.6)

- Keep the pill's buckets labelled as hook-evidence states (Runtime /
  Installed / Pending / Failed), never as "features enabled".
- If B5 rewords `menu_health_summary`/`menu_health_note`, keep the note's
  distinction: companion Home counts switches that are on; this pill counts
  registered hooks by evidence state.
