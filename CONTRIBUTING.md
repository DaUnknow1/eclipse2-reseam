# Contributing a port

Each Eclipse-2 feature is ported in four steps. Keep the original Java file open next to the new
Kotlin patch; most hook bodies survive with mechanical edits.

## 1. Turn the runtime query into a static target

Eclipse-2 finds code at runtime with DexKit. Reseam finds it at patch time with a query that must
match exactly one method or class.

```java
// Eclipse-2
bridge.findMethod(FindMethod.create().matcher(MethodMatcher.create()
        .usingStrings("mark_thread_seen-")));
```

```kotlin
// Reseam
val dmSeen = method("dmSeen") {
    strings("mark_thread_seen-")
    returns(Type.Void)
}
```

Rules:

- Anchor every query on a string or numeric literal. Structural-only queries drift on every IG
  release and match siblings.
- Never call `first()` on a weak query. If it matches more than one method, add a constraint.
- Declare targets as top-level `val`s in the patch file, named after the behaviour.
- If no literal exists, use a class name Eclipse-2 already relies on (they are stable where the
  upstream module relies on them) plus a distinctive call, field, parameter list, or return type.

### Strings that live in a table (IG 457+)

On 457 many literals are no longer `const-string` in their user. They sit in one static
`(int) -> String` table with a huge `packed-switch`, and users load a number then call the table.
`strings("literal")` matches the table, not the feature. Resolve the number first:

```bash
python tools/string_table_index.py <dex_dir> <dump_dir> "the literal"
# the literal  classes.dex  LX/0000;->A00(I)Ljava/lang/String;  0x322 (802)
```

Then query the users by number and call:

```kotlin
val table = method("table") { strings("the literal"); params(Type.Int); returns(Type.String) }
val users = methods("users") { literals(0x322L); calls(table); returns(Type.Boolean) }
```

`<dex_dir>` holds the `classes*.dex` from the target APK; the tool writes `dexdump -d` output next
to it (set `DEXDUMP` to the build-tools binary).

## 2. Port the body

Use the shim in `apps/instagram/extensions/shim` for reflection. It mirrors the Xposed helpers at
the same call sites.

| Eclipse-2 | Reseam / shim |
|---|---|
| `XposedHelpers.getObjectField / setObjectField` | `Fields.get(obj, "name")` / `Fields.set(obj, "name", value)` |
| `XposedHelpers.callMethod / callStaticMethod` | `Calls.invoke(obj, "name", args)` / `Calls.invokeStatic(...)` |
| `XposedHelpers.findClass` | `Classes.find(name)` |
| `param.args[0] = v` | `args[0].set(v)` |
| `param.setResult(x)` | `returnValue(x)` / `alwaysReturn(x)` |
| `param.setResult(null); return;` | `returnNull()` |
| `getResult()` | `result` |
| `invokeOriginalMethod` | `call(target, args)` / `thisObject.callSuper(...)` |
| `XposedBridge.log` | `Shim.log(...)` or `Log.i` |
| `if (!FeatureFlags.isX) return;` | wrap the whole hook in `gate(XSettings.isX) { … }` |

A feature that reads a setting on every call should keep the gate at the hook level so the stock
code path is untouched while the toggle is off. Extension functions that need to keep state use
`@Export`, exactly like `extensions/ghost/GhostMode.kt`.

## 3. Declare the setting

Add the toggle to the right object in `apps/instagram/settings` and its title/summary to
`apps/instagram/settings/src/main/strings/values/strings.xml`. Use the Eclipse-2 string as the
title, and say what it does in the summary. Ban-risk features get a summary that says so and stay
`default = false`.

## 4. Verify

```bash
./gradlew bundle
reseam patch <IG 457 xapk> --bundle build/reseam/eclipse2.reseam \
  --trust <pubkey> --output /tmp/patched.apks
```

The run must report every enabled patch as applied. Then install it, toggle the setting on and off,
and confirm the off state behaves exactly like stock. Update `docs/eclipse2-parity.md`.

## Ported files

Keep the original copyright line and add the SPDX header for the port:

```kotlin
// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later
```

Do not copy Eclipse-2's translations in bulk; add English now, translations later.

## Naming

- One patch per Eclipse-2 area, named after the behaviour, not the class.
- One `method { }` per target, top level, in the same file as the patch that uses it.
- Settings keep their keys stable after the first release.
