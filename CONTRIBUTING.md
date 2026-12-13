# Contributing to Eclipse 2

Thanks for helping. Eclipse 2 is maintained at
[somilkhan/Eclipse-2](https://github.com/somilkhan/Eclipse-2) as the continuation of the
project created by [ReSo7200](https://github.com/ReSo7200).

## Reporting bugs

1. Search [existing issues](https://github.com/somilkhan/Eclipse-2/issues) first.
2. Use the bug report template and include:
   - Eclipse 2 version, Instagram version and framework + version (Instagram build matters:
     hooks are found per build, and 1.0.0 needs libxposed API 102 — Vector 2.2+, LSPosed 2.1+
     or LSPatch 1.0+).
   - Root (LSPosed) or no-root (LSPatch), Android version and device.
   - For security issues, do not open a public issue — follow [SECURITY.md](SECURITY.md).
   - The log: companion app -> Logs -> **Save to storage**, then attach the `.txt` file. It already
     contains a header with app, Instagram and Android versions. Remove anything private first.

## Proposing features

Open a feature request. Features that need device fingerprint spoofing, "anti-ban" evasion, or
automating actions at scale will not be accepted. Bulk tools must keep safe pacing on by default.

## Development setup

- JDK 17, Android SDK (compileSdk 34), no extra tooling.
- Build and test:

  ```sh
  ./gradlew assembleDebug testDebugUnitTest
  ```

- Install the debug APK, enable it in LSPosed for Instagram (or patch with LSPatch), force-stop
  Instagram and reopen it.
- Hooks locate Instagram classes with DexKit at runtime. Prefer string/structure matchers over
  obfuscated class names, and log a clear "not found" line instead of crashing when a match fails.

### Serialized builds and the temperature gate

Heavy jobs (Gradle builds/tests/lint, hook-verify, device passes) run **one at a time** —
never two Gradle jobs in parallel, and never a build in parallel with a device/virtual-screen
pass. On a shared box, serialize with a lock (for example `HOOKVERIFY_LOCK=$TMPDIR/ie-gradle.lock`
where the tool supports it).

Check battery temperature before every heavy batch (for example `dumpsys battery`, value ÷ 10
= °C, via your owner-approved channel):

- While charging, start heavy work only below **40 °C**.
- At **42 °C** or above, or if the device is noticeably hot/throttling: stop immediately, stop
  the virtual screen, wait 10–15 minutes to cool, then resume. A batch stopped for heat is
  reported as **BLOCKED-heat**, never forced through.
- Space screenshot/tap bursts with short gaps (no continuous spam), and stop the virtual
  screen at the end of a device batch and before any long pause to free RAM/battery.

### Per-hook verification

An offline attach PASS is not a behaviour claim. For a hook change, run the filtered check
against the exact Instagram APK and record the result; behaviour claims additionally need a
cooled device pass:

```sh
IG_APK=<ig457.apk> tools/hook-verify/run.sh --filter '<Key>'
python3 tools/registry/generate.py --check --strict   # exit 0, never masked by a pipe
python3 tools/parity/build_matrix.py --check
python3 tools/menu/gen_menu_index.py --check
```

### Test-count honesty

State test counts exactly as measured on the machine that ran them. Current honest baseline:
750 authored `@Test` methods; 743 runnable on aarch64 after the build's own 7 exclusions
(`app/build.gradle`); baseline run on ARM: 632 passed, 109 ARM-blocked
(Robolectric/conscrypt `UnsatisfiedLinkError: libc.so.6`), 2 skipped. A full-pass claim
requires an x86_64/CI machine where the Robolectric native helper loads — do not claim one
from an ARM/emulated run, and counts must not regress on a machine where they can run.

## Hook-maintenance rules

These are condensed from the audits that reconstructed them from code; follow them for any
new or touched hook:

1. **One-line own-try installs.** Add each install as exactly one parsable line
   (`if (!skip("<Key>")) new XHook().install(…);`) inside its **own** try/catch in
   `Module.installFeatureHooks`, with a distinct log line. Never share a try with another
   install and never split an install across lines — multi-line installs silently disappear
   from hook-verify and the isolation test.
2. **Bridge choice first.** `compat.*` = modern libxposed 102 only (the 1.0.0 supported
   path); `xposedcompat.*` = dual legacy+modern. No new hook may silently assume the other
   bridge. On a legacy framework 1.0.0 logs one unsupported message and installs nothing.
3. **Callback contract.** Before-throw → original still runs; after-throw → prior outcome
   restored. Posted `Handler`/`View.post` bodies and layout listeners are outside that
   protection: give them their own try/catch and attached/finishing/destroyed checks.
   After-hooks that `setResult` must check `param.hasThrowable()` first.
4. **Hot-path rules.** Never hook `TextView.setText`/`ImageView.setImage*`/`View.performClick`
   without a cheap id/class/text pre-filter before any posting or tree walk. **No file IO and
   no collection/BFS walks on the main thread** — snapshot on main, work on a background
   executor, post results back (bulk actions via `SafePacer`/`PacedRun`, always `finish()`).
   Resolve ids via cached `ResIds` (not raw `getIdentifier` per call); layout listeners must
   debounce and self-remove on detach; tree walks need a visited budget.
5. **State/lifecycle.** No static `Activity`/`Dialog` refs — use `WeakReference`/`WeakHashMap`
   and clear on destroy. Delayed/replayed actions must re-check
   `isAttachedToWindow`/`isFinishing`/`isDestroyed` first. Retry loops need a pending-set + cap.
6. **Status honesty.** Call `FeatureStatusTracker.setHooked` only after a hook actually
   attached, `setBroken` with a reason otherwise. Prefer `ModuleLog.probe` for per-event
   lines; pre-build strings only on cold paths.
7. **DexKit discipline.** Check `DexKitCache` first, then `DexKitQueryCache.findMethod/findClass`
   (not raw `bridge.find*`), save descriptors, log ❌ on every failed lookup. **Cache-clear
   note:** a transient empty DexKit result is persisted as truth — a "not found" on a new
   Instagram build may heal with an Instagram version change or a manual cache clear
   (Features → Root → Clear DexKit cache), not a code change.
8. **Reflection discipline.** Use `SafeReflect.methods/fields/constructors` for Instagram
   classes; direct `getDeclared*` on framework classes (View/TextView/…) is a hot-path
   exception that must be justified.
9. **Threads.** Install runs on the attach/background init thread — never block it. Runtime
   file IO and collection stay off the main thread (rule 4).
10. **Settings sync has three paths** (companion broadcast receivers, remote-prefs mirror,
    pull-on-resume). A preference change must be updated and tested on all three, in both
    processes, dead and frozen.
11. **Gesture names.** There is no `GestureHooks` class; the mapping lives in
    [docs/GESTURE_HOOKS_MAPPING.md](docs/GESTURE_HOOKS_MAPPING.md). Document, never rename
    for tidiness.

## Pull requests

- Branch from `main`, keep each PR focused on one change.
- Put pure logic in small classes without Android/Xposed dependencies and cover it with JUnit
  tests under `app/src/test`. CI runs `testDebugUnitTest` and `assembleDebug` on every PR.
- Keep user-facing strings in `res/values/strings*.xml`; translations are welcome in the
  matching `values-xx` folders.
- Describe what you tested and on which Instagram version.
- Do not bump `versionCode`/`versionName` or edit `CHANGELOG.md` release headings; maintainers
  do that when releasing (see [RELEASING.md](RELEASING.md)).

## License

Eclipse 2 is licensed under the GNU General Public License v3.0 (see [LICENSE](LICENSE) and
[NOTICE](NOTICE)). By opening a pull request you agree that your contribution is released under
GPL-3.0-only. Do not copy in code that has an incompatible license. If you adapt code from another
project, say where it came from in the pull request and keep its copyright header.
