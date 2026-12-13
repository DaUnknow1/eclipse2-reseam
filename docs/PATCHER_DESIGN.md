# In-app non-root patcher — research & design

Owner request: a proper non-root patcher inside the companion app, like the original
InstaEclipse 0.8.3 — pick a stock Instagram/clone apk, embed Eclipse 2, install the
result, all without root and without a separate manager app afterwards.

Implemented in this change (embedded mode, see §3). Device patch run is **not** part of
this task (a device retest on official Instagram was running in parallel); checklist in §7.

## 1. Research

### 1a. Original InstaEclipse 0.8.3 (found on device)

Found: `/sdcard/Download/Nagram/InstaEclipse-0.8.3.apk` (29 MB, version 0.8.3).
Deep name-based search: `find /sdcard` and home with maxdepth up to 6 for
`*instaeclipse*8.3*` / `*eclipse*8*` — only this file (plus unrelated
`eclipse2-local-repo-v8.zip` upload). No deeper digging into unrelated folders.

Structure relevant to patching (zip listing + dex strings only; nothing copied):

| Entry | Size | Note |
|---|---|---|
| `assets/iepatch/dexes/loader.dex` | 3,646,112 | LSPatch loader dex |
| `assets/iepatch/dexes/metaloader.dex` | 12,020 | metaloader |
| `assets/iepatch/so/arm64-v8a/liblspatch.so` | 477,320 | native loader |
| `assets/iepatch/so/armeabi-v7a/liblspatch.so` | 313,408 | native loader |
| `assets/iepatch/keystore.jks` | 2,198 | signing keystore |
| `assets/iepatch/loader-version.txt` | 20 | `lspatch-loader 1.2` |
| `assets/new_keystore` | 2,185 | second keystore copy |

Dex classes (package `ps.reso.instaeclipse.patcher`): `ApkPatcher`,
`PatchInstagramActivity`, `PatchInstaller`, `PatchInstallReceiver`,
`PatchLogger`, `AppLinkFixer`, `ShizukuLinks`, `SignatureReader`.
Strings show the same well-known built-in credentials as upstream LSPatch
(`key0`, `123456`), an embedded flow (`…(IE|Patch) install succeeded`), trust
fields (`lspatchTrusted`, `lspatchOriginalSigner`), and a help link to
`https://github.com/JingMatrix/LSPatch/releases/latest`.

Approach understood: vendor the LSPatch loader assets + signing keystore inside the
module apk, embed the module apk into a copy of Instagram at patch time, sign with
the bundled key, install via the system installer. No separate manager needed
because the module is embedded ("integrated" mode upstream).

License of 0.8.3 itself: the apk contains no project LICENSE file (only androidx
third-party licenses under `META-INF`). So 0.8.3 could not be treated as a licensed
source to copy from — and nothing was copied. The vendored loader assets above are
byte-size-identical to upstream LSPatch v1.2 assets (loader.dex 3,646,112 both,
`.so` sizes equal per arch), which confirms 0.8.3 vendored upstream LSPatch v1.2.

### 1b. Local project Myinsta2 (reference only, not copied)

Path checked: a local Myinsta2 reference project (machine-local path omitted).

- It is a **Morphe** patch set (`app.morphe:morphe-patches-library` 1.6.0,
  `morphe-patcher` 1.12.1-dev.1), not an LSPatch integration. Grep hits for
  "lspatch" were false positives on `…ControlsPatch` / `…ToolsPatch` identifiers.
  There is no `PatchHelper`/`PatchOptions`/`ApkPatcher` usage and no LSPatch
  dependency in its `gradle/libs.versions.toml`.
- LICENSE: GPLv3 (full text at repo root).
- Verdict: useful as licence/provenance reference only (GPLv3 project embedding a
  GPLv3 patcher is compatible), but it contains no patcher approach to reuse.
  Nothing was copied from it.

### 1c. Current repo inventory (before this change)

- `CloneTrust.java` (utils/ipc): pins a clone's (or re-signed official IG's) signing
  certificate SHA-256 in companion-private prefs after one user approval;
  `CompanionBridge.isTrustedHost` consults it so settings sync accepts the approved
  signer. **No live UI caller existed**: `installedClones()` and
  `FeaturesFragment.showCloneTrustDialog()` had zero call sites (dead dialog).
  This change wires it from the patcher screen (§3).
- `CompanionBridge.java`: authenticated capability client; trusted-host check =
  Meta signer for `com.instagram.android`, or CloneTrust pin for clones / re-signed
  official builds. Unchanged.
- `HelpFragment` before: LSPatch row only opened the external JingMatrix releases
  page; guide button opened Telegram. No in-app guidance for non-root.
- Gradle: no LSPatch dependency; `gradle/libs.versions.toml` had no lspatch entry.
  JitPack repo was already declared in settings.gradle.
- Supported packages for validation: `CommonUtils.SUPPORTED_PACKAGES` (18 packages,
  official `com.instagram.android` + clones).

### 1d. LSPatch library — current version & API (verified online)

Upstream: `JingMatrix/LSPatch` (fork of LSPosed/LSPatch), latest release **v1.2**
(assets `lspatch-v1.2-487-release.jar`, `lspatch-v1.2-487-debug.jar`,
`manager-v1.2-487-*.apk`). License: **GPLv3** — this project is also GPLv3, so
embedding is licence-compatible (with source/provenance documented here).

Published coordinates: **none exist.**
- Maven Central search for `lspatch`: 0 results.
- JitPack `com.github.JingMatrix:LSPatch:v1.2`: build status `Error`,
  "No build artifacts found"; POM request returns 404.

So the only official distribution of the patch engine is the GitHub release fat jar
(12 MB) containing `org.lsposed.patch.*`, apkzlib, manifest-editor/axml, gson,
commons-io, BouncyCastle, JCommander, and classpath assets
(`assets/lspatch/loader.dex`, `metaloader.dex`, `so/<arch>/liblspatch.so`,
`assets/keystore`). Class files are Java 21 bytecode (v65) — building this project
therefore requires **JDK 21** (see §5).

Current API (v1.2, replaces the old `PatchHelper`/`PatchOptions`):
- `new ApkPatcher(Logger logger, PatchSpec spec).patch()` → `List<File>` outputs;
  `Logger.stage(Stage, index, total)` reports READING/SIGNING/PACKING_SPLIT/
  REWRITING/INJECTING/EMBEDDING/WRITING/DONE for progress UI.
- `PatchSpec.builder().apk(f).outputDir(d).useManager(b).modules(list)
  .keystore(KeystoreSpec).sigBypassLevel(n).forceOverwrite(b).verbose(b).build()`
  — manager mode and embedded modules are mutually exclusive (build() rejects both).
- `KeystoreSpec.builtIn()` — keystore bundled in the jar, password/alias password
  `123456`, alias `key0` (same defaults the CLI uses).
- `Constants.SIGBYPASS_LV_*`: 0 disable (CLI default), 1 PM, 2 PM+openat, 3 +svc.
- Assets are loaded via `getResourceAsStream("assets/lspatch/…")` (classpath).
- Min SDK 28 (matches this project). No Shizuku needed for patching; install goes
  through the system installer.

## 2. Dependency decision

No Maven/JitPack module exists (§1d), so the official release jar is vendored the
same way every in-app LSPatch integration ships it:

- Source (exact): `https://github.com/JingMatrix/LSPatch/releases/download/v1.2/lspatch-v1.2-487-release.jar`
- SHA-256 (original download): `d238fdc414d121b7fa454d8b4ccf420df3a8c97d563761861ff92bd9c5da2165`
- Vendored file: `app/libs/lspatch-v1.2-487-patcher.jar`, SHA-256
  `02117a3c18203ac0f527de6e1b181cda64d8291ab36c0db45ccea4a13bb785e1`
  (12 MB). Difference from the original: gson classes, ErrorProne annotation
  classes and `ListenableFuture` stripped because this project already carries them
  (gson 2.10.1, androidx listenablefuture/error-prone) and duplicates fail
  `:app:checkDebugDuplicateClasses`. Everything else is byte-identical.
- Catalogue pin: `lspatch = "v1.2-487"` in `gradle/libs.versions.toml` (documentary;
  file dependencies cannot be catalogue modules) + `implementation
  files('libs/lspatch-v1.2-487-patcher.jar')` in `app/build.gradle`.
- The four `liblspatch.so` loaders are additionally copied into
  `app/src/main/assets/lspatch/so/<arch>/` because AAPT drops `.so` entries that
  arrive inside a jar dependency (verified: they were absent from the built apk).
  `loader.dex`/`metaloader.dex`/`keystore` from the jar do arrive at the apk root as
  classpath resources (verified in the built apk).

Not copied from 0.8.3 or Myinsta2 — provenance is the upstream GitHub release only.

## 3. Design decisions

- **Mode: embedded (integrated), default and only mode.** `useManager=false`,
  `modules=[this app's own apk]`. No LSPatch manager app is needed after patching,
  and no LSPosed database/scope is involved (scope-free by construction — the
  loader runs the embedded module inside the patched app itself).
- **Signing: the library's built-in keystore** (`key0`/`123456`, cert
  `CN=xiawanli`…), exactly like upstream and 0.8.3. Owner-visible truth, also shown
  in-app (`patcher_signing_note`): patched Instagram will **not** update over the
  official app (signature mismatch — Android asks to remove the official app first),
  and official updates later won't install over the patched one. This is inherent
  to non-root patching.
- **Sig bypass level 0** (library CLI default). If the patched app misbehaves on
  device retest, level 2 (PM+openat) is the documented next knob — one-line change
  in `ApkPatchWorker`.
- **Scope of this change:** single base apk only. Split bundles (`.apkm`/`.xapk`/
  `.zip`/`.apks`) rejected by name; package must be in
  `CommonUtils.SUPPORTED_PACKAGES` (official + clones, so CloneTrust packages work).
- **CloneTrust wiring:** after a successful patch, the patcher screen offers
  "Approve patched app for settings sync" when the patched package is installed and
  pinnable (`CloneTrust.installedClones()` contains it and it is not yet trusted).
  Approving calls `CloneTrust.trust()`; from then on `CompanionBridge` accepts that
  signer for settings sync, exactly as CloneTrust was designed. This gives the
  previously dead CloneTrust dialog a live, reachable caller in the right flow.
- **Install:** system installer via a dedicated non-exported FileProvider
  (`${applicationId}.patched`, `cache/patcher/` only), gated on
  `canRequestPackageInstalls()` with the existing permission explainer flow.

## 4. Flow (as implemented)

Help → LSPatch row (or Features patch entry point) → `PatcherActivity`:
1. Pick Instagram apk (SAF OpenDocument) → name shown.
2. Optional: pick output folder (SAF tree, persisted grant); patched apk is also
   written there. Default keeps it in app cache, installable from the same screen.
3. Patch → background worker: copy input → parse & validate package → embed this
   app's apk via `ApkPatcher` (progress per `Logger.Stage`, cancellable during
   copy/stages) → verify (same package parsed back + `assets/lspatch/origin.apk`
   and `loader.dex` present in output zip) → copy to chosen folder if any.
4. Install → system installer. Then Approve (CloneTrust) → settings sync works.
5. Open patched Instagram → menu via its normal entry (long-press/entry flow).

All user-visible text is in `res/values/strings_patcher.xml` (+ Help strings);
no hard-coded UI strings, no old brand names, Views only, tokens from the
existing glass theme (`@dimen/space_*`, `?attr/...`, `GlassCardView`).

Files: `utils/patcher/PatcherActivity.java`, `ApkPatchWorker.java`,
`PatchTargetValidator.java` (pure, unit-tested), `activity_patcher.xml`,
`strings_patcher.xml`, `patcher_paths.xml`, manifest activity/provider,
HelpFragment row + FAQ 10, gradle pin + vendored jar + `.so` assets.

## 5. Verification done here

- JVM smoke (JDK 21, stripped jar + gson 2.10.1 + listenablefuture on classpath):
  patched the current debug apk with itself as module → output contains
  `origin.apk`, `loader.dex`, embedded module apk, per-arch `.so`; signed by the
  built-in key (apksigner: SHA-256 `c081890c…e433be1d`). Proves engine + stripped
  jar + resources work.
- `JAVA_HOME=<jdk21> ./gradlew --no-daemon :app:assembleDebug` — **BUILD SUCCESSFUL**
  (JDK 21 required because the jar is bytecode v65; JDK 17 javac cannot read it.
  CI/release builds must use JDK 21 — noted risk).
- Built apk inspected: `assets/lspatch/{loader.dex,metaloader.dex,so/*/liblspatch.so}`,
  `assets/keystore`, patcher classes/dex refs, layout and provider paths present.
- `:app:testDebugUnitTest --tests …PatchTargetValidatorTest` — 5/5 pass
  (extension/bundle rejection, allowlist, output naming).
  `CloneTrustHostTest` (Robolectric) fails on this ARM host with
  `UnsatisfiedLinkError` — known ARM-blocked, not a regression claim.
- Temps (termux-battery-status, unplugged): 40.2 → 40.5 → 40.9 → 42.3 °C across
  runs; builds started under the <43 °C gate, nothing ran at ≥44 °C.

## 6. Risks / open items

- Device behaviour unproven until retest (§7): JDK-21 bytecode through D8,
  classpath-resource loading from the apk (`getResourceAsStream` on
  `assets/lspatch/…`), ART loading the Java-21-compiled patch classes inside the
  companion. Mitigation if resource loading fails on device: read loader assets
  via AssetManager instead of classpath (assets already mirrored under
  `assets/lspatch/so/`; loader dexes would need the same treatment).
- Release builds must run on JDK 21 (or the vendored jar must be recompiled).
  Documented here; CI JDK needs updating when this lands.
- Apk size grows by the patcher (~12 MB jar → dex/assets). Acceptable for the
  feature (0.8.3 shipped the same payload), but worth an owner gut-check.
- Sig bypass level 0 may be insufficient for some Instagram builds; level 2 is
  the one-line fallback (§3).

## 7. Device retest checklist (lead, separate from this task)

1. Install Eclipse 2 build containing the patcher (non-root profile fine).
2. Download a **single** base Instagram apk (e.g. the 457 base apk used by the
   parallel retest), keep official Instagram as-is first.
3. Help → LSPatch row → Pick Instagram apk → Patch. Expect stage progress
   (Reading → Rewriting → Injecting → Embedding → Signing → Writing), no crash.
4. Verify step passes; tap Install → system installer shows patched Instagram.
   (Remove official app first if Android demands due to signature mismatch.)
5. Open patched Instagram, log in. Long-press / menu entry opens Eclipse 2 menu.
6. Spot-check hooks: menu opens, a few toggles (e.g. download, ghost) take effect.
7. Back in Eclipse 2 → Approve patched app for settings sync → change a setting
   in patched Instagram → confirm it syncs (CloneTrust pin accepted).
8. Negative checks: picking a `.apkm` split bundle shows the split-bundle error;
   picking a non-Instagram apk shows the unsupported-package error.
