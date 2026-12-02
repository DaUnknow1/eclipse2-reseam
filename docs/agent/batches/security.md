# Security batch notes

Rows: biometric_app_grace, biometric_device_credential, biometric_settings, myinsta_glass,
restore_merge_experiments, restore_mergeoverwrite_experiments, extract_decrypted_names,
extract_decrypted_names_new, myinsta_resume. Code: `app/src/main/java/.../mods/security/`.

| Row | Status id | Implementation |
|---|---|---|
| biometric_app_grace | LockGrace | LockSession (shared foreground epoch for app/DM/collections/settings/companion locks) |
| biometric_device_credential | LockDeviceCredential | BiometricAuth (BIOMETRIC_WEAK \| DEVICE_CREDENTIAL on API 30+, setDeviceCredentialAllowed on 29) |
| biometric_settings | SettingsLock | LockGate.require around the Eclipse menu; CompanionLock in the companion MainActivity |
| myinsta_glass | GlassDialogs | GlassStyle on DialogUtils bottom sheets and IeDialog; RenderEffect blur (API 31+), tint fallback |
| restore_merge_experiments / restore_mergeoverwrite_experiments | ExperimentRestore | ExperimentMerge applied inside ConfigManager.importConfigFromJson; Security menu actions arm a one-shot mode, the "Experiment import mode" choice sets the default |
| extract_decrypted_names / extract_decrypted_names_new | (menu action) | ResolvedNamesExport: DexKit cache to JSON through the companion JsonExportActivity |
| myinsta_resume | ResumePrompt | ResumePrompt (core part of CrashReporter, runs in safe mode) on top of HookLoader safe mode + quarantine |

Reusable API for other batches: `LockGate.require(context, areaKey, onOk)` (runs `onOk` at once when
the area switch is off or the area is already unlocked in this foreground session).

## Changelog lines

- Locks: "Ask again only after a while" grace period (15 s to 15 min) shared by the app, Direct, collection and settings locks.
- Locks: "Allow device screen lock" unlocks Eclipse locks with the device PIN, pattern or password (Android 10+).
- Locks: "Protect Eclipse settings" asks for the passcode or biometrics before the Eclipse menu opens and locks the companion app.
- Glass dialogs: translucent Eclipse sheets with a blurred background (Android 12+, tint fallback), adjustable opacity and blur.
- Developer tools: import experiment configs with "merge without overwrite" or "merge with overwrite"; extract all resolved names or the name list.
- Crash guard: after safe mode or paused features Eclipse offers to resume them on the next start; the feature batches now honor safe mode too.

## README lines

- Lock grace period, device screen lock, settings and companion lock
- Glass dialogs with background blur
- Experiment import merge modes and resolved-name export (developer tools)
- Resume prompt after crash-loop safe mode

## Device test script

1. Security > enable "Protect the whole app" with a passcode. Enable "Ask again only after a while", 30 s. Leave Instagram for 10 s and return: no prompt. Leave for 45 s: prompt. Hook health shows LockGrace hooked.
2. Rotate the device while unlocked: no prompt (configuration change is not a background).
3. Enable "Allow device screen lock" (Android 10+). Trigger a lock with biometric enabled: the system prompt offers PIN/pattern; unlock with the PIN. LockDeviceCredential stays hooked.
4. Enable "Protect Eclipse settings". Open the Eclipse menu (search-bar long press): passcode dialog first; wrong code shows the failure text; correct code opens the menu. Re-open within the session: no prompt. Background past the grace: prompt again. SettingsLock shows hooked.
5. Open the companion app (after Instagram synced prefs): black lock overlay + system prompt; cancel, then tap Unlock; unlock. Device without biometrics uses the screen lock.
6. App > enable "Glass dialogs". Open any Eclipse sheet: translucent with the Instagram screen blurred (Android 12+); change opacity to 40 and blur to 40 and reopen. On Android 11 the sheet is a dark, nearly opaque tint. Close all sheets: blur removed from the Instagram window.
7. Developer options > export the current config, edit one value and add one key. Security > "Import experiments: merge without overwrite" and pick it: existing value kept, new key added (log shows counts). Repeat with "merge with overwrite": value replaced. Set "Experiment import mode" to Full restore and import from the dev menu: file replaced.
8. Security > "Extract all resolved names": companion save dialog with eclipse2-resolved-names JSON (count, resolving, lookups). "Extract name list": eclipse2-name-list JSON.
9. Force a crash loop (e.g. kill Instagram 3x within seconds after start) until safe mode: on the next start the "Resume Eclipse 2" dialog appears; "Keep paused" stays quiet until the state changes; "Resume and restart" exits safe mode and restarts with all features. Quarantined hooks: dialog lists them and resets the quarantine.

## 457 lookups

No obfuscated Instagram lookup is needed by this batch (framework APIs and Eclipse's own UI only).
Evidence checked in the 457 APK (`/home/user/ig/smali`):

- `com.instagram.modal.ModalActivity` exists (`smali/classes4/com/instagram/modal/ModalActivity.smali`); the lock session tracking is activity-agnostic.
- The `mobileconfig` directory name used by `mc_overrides.json` is still a literal (`smali/classes/X/02kc.smali:33 const-string "mobileconfig"`), so ConfigManager's override file path is unchanged.
- Resolved-name export reads Eclipse's own DexKit cache (`eclipse2_dexkit_cache`), no Instagram symbols.

## Shared-file edits

- `mods/BatchHooks.java`: ResumePrompt installed as core `CrashReporter.resume`; batches skipped in safe mode (they bypassed HookLoader before).
- `mods/ui/UIHookManager.java`: Eclipse menu open wrapped in `LockGate.require(..., "biometric_settings", ...)`.
- `mods/ui/LockDirectMessagesHook.java`, `mods/ui/LockedCollectionsHook.java`: session state uses `LockSession.epoch()`, biometric prompt via `BiometricAuth`.
- `mods/devops/config/ConfigManager.java`: import writes `ExperimentRestore.apply(...)`.
- `utils/dialog/DialogUtils.java`, `utils/dialog/IeDialog.java`: one `GlassStyle.attach(...)` line each.
- `utils/feature/FeatureCatalog.java` + `FeatureFlags.java`: `defaultOn` also covers default-on catalog BOOLs (companion shows the same default).
- `MainActivity.java`: `CompanionLock.attach(this)`; `AndroidManifest.xml`: `USE_BIOMETRIC` permission.
