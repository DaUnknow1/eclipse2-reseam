# B3 backend spike (item 3.1) — written verdict

- **Branch / HEAD:** `wip/atlas-9174-verify` @ `b3d71cb5` (re-verified by `git log` at spike time).
- **Question:** can `compat.XposedBridge` be bridged onto the installed `HookBackend` in
  `LegacyEntry` genuinely small and tested, so the legacy entry keeps working?
- **Method:** static reading of the current entry/bridge code (`LegacyEntry`, `ModernEntry`,
  `compat/XposedBridge`, `compat/XC_MethodHook`, `compat/XC_MethodReplacement`,
  `compat/XposedHelpers`, `xposedcompat/{XposedBridge,HookBackend,LegacyBackend,ModernBackend,
  XC_MethodHook}`, `Xposed/Module.handleLoadPackage`) plus counted greps over `mods/`, plus
  device-availability checks on this phone (below). No code was changed for the spike, and no
  Gradle run belongs to this step.
- **Pre-merge source** is called "legacy source" throughout this file.

## 1. Compat surface actually used by the mods

Counted at HEAD `b3d71cb5` over the 150 `.java` files under `mods/` (import-based
classification; a file counts as compat when it imports `io.github.somilkhan.instaeclipse2.compat.*`,
dual when it imports `xposedcompat.*`):

| Group | Files |
|---|---|
| compat-only | 87 |
| dual-only (`xposedcompat`) | 11 |
| both | 1 (`mods/media/VoiceMessageDownloadHook.java`) |
| neither (no hook bridge import) | 51 |

`compat.XposedBridge` direct call sites (71 files import it; calls counted by
`XposedBridge.<method>(` in those files):

| Method | Call sites | Files |
|---|---|---|
| `hookMethod` | 167 | 60 |
| `hookAllMethods` | 16 | 6 |
| `hookAllConstructors` | 3 | 3 |
| `invokeOriginalMethod` | 3 | 3 (`GhostStorySeenHook`, `StoryDownloadHook`, `LikeUndoHook`) |
| `unhookMethod` | 0 production calls | — (definition + unit tests only) |
| `deoptimizeMethod` | 0 production calls | — (definition only; no remaining caller found by grep) |
| `log` | 0 via this bridge in mods | — |

On top of the direct calls, `compat.XposedHelpers.findAndHookMethod` (62 calls in
compat-importing mods) and `findAndHookConstructor` (1 call) funnel into the same
`compat.XposedBridge.hookMethod`, so they are covered by the rows above but widen the blast
radius. `compat.XC_MethodHook` is imported by 81 mod files; the returned
`XC_MethodHook.Unhook` object is almost never stored (1 mention across `mods/`), so most
callers only need `hookMethod` to *not throw* and to register the callback. Two edges still
exist in the public surface that a bridge must honour even with few callers today:

- `XC_MethodReplacement` (its `beforeHookedMethod` is final and translates a throw from
  `replaceHookedMethod` into `param.setThrowable(...)`): zero production subclasses under
  `mods/` at HEAD, but it is part of the compat API the bridge promises.
- `compat.XposedHelpers` pure-reflection methods (`findClass`, field accessors, `callMethod`,
  best-match lookups, additional fields): framework-independent Java, works on either backend
  with no bridging. Only `findAndHookMethod`/`findAndHookConstructor` cross into the bridge.

For contrast, the dual (`xposedcompat.XposedBridge`) surface actually used is the same four
methods (`hookMethod` 14 calls / 8 files, `hookAllMethods` 6 / 3, `hookAllConstructors` 1 / 1,
`invokeOriginalMethod` 2 in 1 dual file) — i.e. the dual layer is *not* a drop-in superset of
the compat calls; it is a differently-shaped subset (see §2.5).

## 2. What a bridge onto `HookBackend` would have to solve

Sketch of the straightforward design: a new adapter (necessarily inside the `compat` package,
because `compat.XC_MethodHook.callBefore/callAfter` are package-private) that registers an
`xposedcompat.XC_MethodHook` on the active `HookBackend`, translating `MethodHookParam`
objects both ways. That sketch hits five concrete problems, none of them one-liners:

### 2.1 The `Unhook` / handle type is libxposed-shaped

`compat.XC_MethodHook.Unhook` stores an `io.github.libxposed.api.XposedInterface.HookHandle`
field set through a package-private constructor, and `compat.XposedBridge` keeps a
`HANDLES` registry (`Map<Member, Map<XC_MethodHook, HookHandle>>`, identity-keyed per
callback) backing `unhookMethod` and `Unhook.unhook()`. A legacy handle
(`de.robv.android.xposed.XC_MethodHook.Unhook`, wrapped by `LegacyBackend` into the
`xposedcompat` `Unhook` interface) cannot be stored in either place without changing
`compat.XC_MethodHook.Unhook` to a generic unhook action. That edits the modern-path callback
class that `XposedBridgeContractTest` pins down (priority + `PASSTHROUGH` mode registration,
`Unhook.getHookedMethod()`, `unhookMethod` removing only the named callback, second removal a
no-op). Doable, but it is surgery on the supported path, not an addition beside it — and the
registry's existing overwrite-on-second-hook-of-same-callback behaviour would need its legacy
equivalent defined and tested.

### 2.2 Callback-exception semantics vs the legacy mirror/write-back

The modern compat bridge (`compat/XposedBridge.invoke`) implements deliberate legacy rules
and tests them (`XposedBridgeContractTest`): a *before* callback that throws is logged, any
early result it set is cleared, and the original runs with the args as mutated; an *after*
callback that throws restores the result/throwable seen just before it.

`LegacyBackend` does **not** implement those rules itself: it mirrors the real legacy param
into an `xposedcompat` param, calls the callback, and writes back — with no catch. So on a
real legacy framework, a callback exception propagates out of the adapter into the framework's
own before/after dispatch, whose handling (log-and-continue, mutations made before the throw
kept or dropped) is framework behaviour this spike cannot observe on the JVM. In particular:

- *Before throws after `setResult(...)`:* the modern bridge clears the early result and runs
  the original. Through the mirror, the adapter would have to catch *inside* the
  `xposedcompat` callback, reset its mirror param, and rely on `writeBack` doing nothing —
  then hope the real framework proceeds exactly like the modern interceptor chain. Unproven
  without a legacy device.
- *After throws after mutating the outcome:* the mirror is a copy; if the callback throws,
  `writeBack` never runs, so mutations made before the throw are lost — the opposite of the
  real legacy framework, where the callback edits the real param directly and a throw still
  leaves earlier edits in place. An adapter that catches and restores (modern rule) and an
  adapter that mimics the real legacy framework (keep edits) are *different semantics*; a
  bridge must pick one and prove it on device.
- *Equal-but-mutated subtlety* (`LegacyBackend.writeBack`, identity `!=` checks): an after
  callback that mutates the result object in place keeps the same identity, so `writeBack`
  writes nothing — correct only because the object is shared with the real param. The same
  identity test is wrong for the translated compat param in the opposite case: restoring the
  pre-after outcome after a throw must *suppress* a write, while a callback that re-sets the
  same instance via `setResult` sets `returnEarly` on the compat param and must *force* one.
  Reproducing both directions needs the adapter to track phase (before vs after), the
  `returnEarly` flag, and identity-vs-mutation per case — a semantics test matrix, not a
  translation loop.
- *Replacement throws:* `XC_MethodReplacement` translates its own throw into `setThrowable`,
  which the modern bridge delivers to the caller. The adapter must preserve that (catch inside
  the callback, translate to the mirror's `setThrowable`) — if it instead let the throw reach
  the legacy framework, the framework would log it, run the original, and silently change a
  replacement into a pass-through.

### 2.3 `invokeOriginalMethod` dispatch differs per bridge

`compat.XposedBridge.invokeOriginalMethod` sets the invoker type to `ORIGIN` and dispatches
instance *methods* with `invokeSpecial` (non-virtual: skips overrides and every hook), static
or null-self methods with `invoke`, and constructors with `newInstance` (null self) or
`invokeSpecial` (existing instance). `HookBackend.invokeOriginal` is not that contract:
`ModernBackend` uses `invoke(...)` for methods (virtual dispatch), and `LegacyBackend`
delegates to `de.robv.android.xposed.XposedBridge.invokeOriginalMethod`, whose
constructor-with-instance behaviour is whatever the legacy framework implements. Bridging
compat callers (3 files, §1) onto `HookBackend.invokeOriginal` therefore *changes* dispatch
for them, and there is no legacy-device evidence here to say which dispatch those callers
depend on.

### 2.4 `deoptimizeMethod` has no backend equivalent

`compat.XposedBridge.deoptimizeMethod` delegates to libxposed `XposedInterface.deoptimize`.
`HookBackend` has no deoptimize operation and the legacy backend cannot offer one. A bridge
would have to return `false` (silent no-op) — a behaviour change for any future/reflective
caller, with no test possible beyond "returns false".

### 2.5 `hookAll*` enumeration differs

Compat `hookAllMethods`/`hookAllConstructors` iterate `type.getDeclaredMethods()` /
`getDeclaredConstructors()` directly and hook everything found (abstract included — the
framework then decides). Dual `xposedcompat.XposedBridge.hookAll*` walks
`SafeReflect.methods/constructors` (never-throw declared-member lists) and *filters abstract
methods out*. The returned `Set<Unhook>` sizes and the hooked sets therefore differ between
the bridges today; a compat-to-backend bridge must choose one enumeration and re-prove the
callers in §1 (6 + 3 files) against it.

### 2.6 Size estimate

Adapter + `Unhook` refactor + param-translation exception matrix (§2.2) + `invokeOriginal`
decision (§2.3) + enumeration decision (§2.5), with semantics tests at JVM level for the
adapter logic (a fake backend can prove translation, never the real legacy framework's
exception handling) and device proof still owed for every framework-behaviour question above.
That is more than the ≤1-day spike bar on its own, before any device time — and the 87
compat-only mod files mean an adapter mistake regresses most of the module at once.

## 3. PASS bar vs evidence

Bar from the master plan (item 3.1): **≤1 day, semantics tests, and a legacy framework +
device available for B10 — all three.**

| Bar | Verdict | Evidence |
|---|---|---|
| Fits ≤1 day | **FAIL** | §2.1–§2.5: five separate semantic gaps, one of which (2.1) edits the supported modern callback class. Estimate only; no implementation was attempted, per the time-box. |
| Semantics tests achievable | **FAIL** | JVM tests can pin the adapter's own translation (as `XposedBridgeContractTest` pins the modern bridge against a fake framework), but the load-bearing unknowns in §2.2/§2.3 are the *real legacy framework's* before/after exception handling and `invokeOriginalMethod` constructor dispatch. Those are only testable on a legacy-framework device, which is not available (next row). |
| Legacy framework + device available for B10 | **FAIL** | Checked on this phone, not assumed: Xiaomi POCO `2602BPC18I`, Android 16. An `org.lsposed.manager` app (label "LSPosed") is installed, and its `classes.dex` contains the string `Vector` — consistent with a libxposed-era fork, but this environment cannot prove a legacy-API-82-only framework is installed, and no legacy-only device/emulator is reachable (`adb` from this shell: "no devices/emulators found"; no second device exists here). The device-verify batches run on this phone exercised the modern hooks live, i.e. this phone is evidence *for the modern path*, not a legacy-only test bed. A legacy cold-start proof (B10) therefore cannot be produced here. |

## 4. Verdict

**FAIL on all three bars → proceed with the default (plan item 3.2): loud unsupported legacy.**
`LegacyEntry` stays as the `assets/xposed_init` target so the message fires; an explicit
unsupported flag is set where the backend is selected; the `Module` bootstrap checks it before
any feature install and returns after exactly one error log line; `compat.framework()`
fast-fails under the flag instead of burning the shared 8-second attach retry. Modern path
unchanged.

Companion note (found while implementing 3.2): the existing `MainActivity` warning at the
plan's cited sites is **not** a framework-version warning — it fires when the previous
module's package is installed next to this one, and its action opens that package's app info.
Rewording that dialog to framework wording would therefore misfire (wrong trigger, wrong
action) and would never reach users actually on a legacy framework. The companion change kept
to the in-memory once-per-cold-start flag only; a truthful framework-unsupported companion
warning needs a real framework signal from the hooked process and belongs with the B4
companion-warning item, not here. `module.prop` already declares the supported path
(`minApiVersion=101`, `targetApiVersion=102`) and the manifest description makes no legacy
support claim, so neither file changes; the manifest `xposedminversion` value is deliberately
left as the load-enabler that lets `LegacyEntry` run and fire the message. README wording is
B9's item and is untouched here.

Item 3.3 (world-readable settings-cache mechanism) stays **DEFERRED**: deleting it
needs a modern remote-prefs cold-start device proof that does not exist yet, so the mechanism
and its `setReadable` copies are left untouched by this change.
