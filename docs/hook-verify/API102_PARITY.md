# API 102 hook-install parity on Instagram 457.0.0.55.73

Evidence level: **LOOKUP-RESOLVED** (offline harness, no device). Not RUNTIME-OBSERVED.

| | Legacy (`report-457.0.0.55.73-386314291.md`) | API 102 (`report-457.0.0.55.73-386314291-api102.md`) |
|---|---|---|
| Branch | legacy XposedBridge | `agent/api102-complete` (PR #27) |
| Steps | 93 | 94 (+`CopyProfileUsernameHook`, new on main) |
| OK / PARTIAL / FAIL / NO-HOOK / ERROR | 86 / 1 / 1 / 5 / 0 | 87 / 1 / 1 / 5 / 0 |
| Feature tracker HOOKED / BROKEN / SILENT | 90 / 1 / 8 | 91 / 1 / 9 |

Per-step status and hook count are identical for all 93 shared steps (`diff` of the sorted
status/hook-count columns shows only the added step). The two feature-tracker differences are both
features merged from `main` after the legacy report: `CopyProfileUsername` (HOOKED) and
`LockWholeApp` (SILENT, runtime-installed).

APK: base split of Instagram 457.0.0.55.73, versionCode 386314291, signer verified (v3/v3.1),
SHA-256 `231847e87963bf891052f0e32d7f52b820728b0b226d298811beec8de8bf6fca`. This hash differs from
the one in the legacy report (`956023e1…60152d6`); see `docs/agent/APK_EVIDENCE.md`. The APK is not
committed.

## How the harness tests API 102

- `tools/hook-verify/src/runner/hookverify/runner/Api102Shim.java` attaches a recording
  `XposedInterface` to `compat.XposedBridge`, so every hook goes through the module's real adapter
  (`hook(...).setPriority(...).setExceptionMode(...).intercept(...)`). It rejects interface and
  abstract targets the way the framework does. `getFrameworkProperties()` returns 0 (no remote
  prefs), so the fallback paths run.
- `run.sh` fetches `io.github.libxposed:api` (the version comes from `app/build.gradle`) from Maven
  Central because it is compileOnly.
- `Runner` builds the module's `compat` `LoadPackageParam` when one is present. On legacy `main`,
  the shim is skipped and the de.robv stubs are still used, so both branches can be checked.

## Reproduce

```
IG_APK=/path/to/base.apk tools/hook-verify/run.sh
```

## What this does not prove

Callbacks are not executed. Before/after ordering, exception passthrough and `invokeOriginalMethod`
are covered by `XposedBridgeContractTest` (JVM). Real behavior on a device is `HANDED OFF`
(see the device test scripts).
