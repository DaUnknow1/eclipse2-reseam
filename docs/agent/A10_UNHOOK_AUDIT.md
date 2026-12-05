# A10 unhook audit

Requirement (handoff A10): every `unhook` path is implemented or proven unused. Before this change,
`compat.XposedBridge.unhookMethod` was an empty stub.

## Call sites (`rg -n unhook app/src/main`)

| Path | Where | Status |
|---|---|---|
| `XC_MethodHook.Unhook.unhook()` | `compat/XC_MethodHook.java` | Implemented: calls the API 102 `HookHandle.unhook()` and drops the registry entry |
| `XposedBridge.unhookMethod(Member, XC_MethodHook)` | `compat/XposedBridge.java` | **Implemented now**: a per-member identity map of live `HookHandle`s is filled by `hookMethod`, and `unhookMethod` removes and unhooks that one callback. A second call, or a callback that isn't hooked there, is a no-op |
| `setterHook.unhook()` | `mods/misc/DisableDoubleTapLikeHook.java:279` | The only module caller: it rolls back a half-installed pair when the second hook fails. Goes through `Unhook.unhook()` |
| `IXUnhook.unhook()` | `compat/callbacks/IXUnhook.java` | Interface implemented by `Unhook` |

No module code calls `XposedBridge.unhookMethod` today, but it is implemented anyway, so legacy code
ported later behaves correctly.

## Evidence
- `XposedBridgeContractTest.unhookRemovesInterceptor` (handle path) and
  `unhookMethodRemovesOnlyThatCallback` (legacy path; the other callback stays, removal is idempotent).
  19/19 pass locally against `libxposed-api-102.0.0.jar`. Level: BEHAVIOR-VERIFIED (unit, fake framework).
- Device: NOT RUN (no device).
