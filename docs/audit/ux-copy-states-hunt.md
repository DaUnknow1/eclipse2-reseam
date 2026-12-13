# Companion app UX audit — copy, states, flows

Branch: `wip/atlas-9174-verify` · read-only audit · no source files modified.
Snapshot: `8e3dd0d8` (HEAD while this audit was written). The tree is moving: another commit
(`state: keep staged feature changes and pending color slot across rotation`) landed during the
audit and its fixes are reflected here. Line numbers were re-checked against this tree.

Scope: the companion app (`MainActivity`, `fragments/`, `ui/`, `utils/update`,
`mods/location`, `mods/devops/config`, `mods/media/VideoFramePickerActivity`, `share/`) and the
string resources those screens read. This complements `companion-code-bugs.md`,
`companion-ui-slop.md` and `companion-resources-a11y.md`; findings already covered there are
skipped (a few are referenced where they share a root cause).

Method: read the lifecycle-sensitive screens end to end (`MainActivity`, the four fragments,
`AppearanceActivity`, `ThemeCustomizerActivity`, `UpdateManagerActivity`, `LocationPickerActivity`,
`AdvancedColorPickerDialog`, `LoggingFragment`, `IeToast`, the small picker/share/config
activities), then walked every user-facing flow for: labels, terminology, empty/error/loading
states, dead ends, destructive actions, success feedback, dialog cancel paths, copy tone,
concatenated strings and rotation/process-death state loss.

## Counts

| Severity | Findings |
|---|---|
| P1 (wrong outcome / irreversible surprise) | 4 |
| P2 (confusing, misleading or dead-end UX) | 23 |
| P3 (copy, i18n, polish) | 12 |

What came back clean: almost every dialog has an explicit cancel (logs clear, unsent clear,
extreme mode, staged-change discard, tab order, timestamps, share domain, clone trust, colour
picker); Logs, shortcuts and the v6 detected-apps list all have empty states; Location search and
the update screen have real loading states; the focus-lock and extreme-mode confirmations exist.
The problems are concentrated in feedback that claims more than happened, labels that invert
their meaning, and state that is not saved.

---

# P1 — wrong outcome or irreversible surprise

### P1-1 · Dashboard privacy toggles are labelled with the opposite of what they do
`res/layout/fragment_home_glass_v6.xml:333,362,391,420` + `fragments/HomeFragment.java:937-950`

The four v6 columns are labelled **“DM seen”, “Typing”, “Stories”, “Ads”** and toggle
`isGhostSeen`, `isGhostTyping`, `isGhostStory`, `isAdBlockEnabled`. ON means the *hiding/blocking*
feature is enabled: “DM seen” ON hides read receipts, “Stories” ON hides story views, “Ads” ON
blocks ads. The Features tab calls the same settings “Hide DM Seen”, “Hide Typing Indicator”,
“Hide Story Views”, “Block Ads”.

**Impact:** a user cannot tell whether ON shows or hides; for read receipts the wrong
interpretation leaks (or needlessly hides) seen state. The dashboard and the settings list use
contradicting vocabulary for one switch.

**Fix:** label the effect, not the object (“Hide seen”, “Hide typing”, “Hide story views”,
“Block ads”), reuse the Features strings, and keep the on/off state in `stateDescription`.

### P1-2 · Restoring a backup replaces every setting immediately, with no confirmation, summary or undo
`fragments/FeaturesFragment.java:169-215` · `fragments/HomeFragment.java:1214-1258`

After the file picker returns, the JSON is parsed and applied at once: prefs are written and each
key is broadcast to Instagram, then a plain “Settings restored successfully.” toast is shown.
There is no “restore N settings and replace the current ones?” step, no list of what will change
and no way back. Extreme Mode silently filters locked keys out (`filterLocked`) and the toast
still claims success. The Home v6 path additionally `apply()`s the editor after broadcasting
(same ordering bug already logged for older lines in `companion-code-bugs.md` P1-4).

**Impact:** one wrong file (e.g. a dev config picked from the same folder) wipes a tuned setup;
the user is told it worked even when part of the file was skipped.

**Fix:** parse first, show a confirmation with a count/summary (“Restore 42 settings? This
replaces your current ones, 3 locked ones will be skipped”), then apply on confirm; commit before
broadcasting in the Home path, and report skipped keys.

### P1-3 · “Reset to Default” destroys a custom theme with one tap
`ui/theme/ThemeCustomizerActivity.java:138-145`

Tapping the reset row replaces `workingPalette` with preset 1, sets custom mode and calls
`persist()` (broadcast + “Theme saved”). No dialog, no undo.

**Impact:** all hand-picked colours are gone; the toast even frames it as a successful save.

**Fix:** confirm (“Reset all custom colours to the default theme?”) or apply only on a later
Apply, with an undo/snackbar.

### P1-4 · The chosen Instagram install is forgotten on rotation and relaunch
`fragments/HomeFragment.java:225,540,570,2153-2190`

“Detected Instagram apps → Use this” only assigns fragment fields (`activePackage` and the version
text). Nothing is persisted, and `pickActivePackage()` always prefers `com.instagram.android`.
MainActivity has no `configChanges`, so a rotation recreates the fragment and the choice silently
flips back; a relaunch does the same.

**Impact:** with the official app and a clone installed, the user keeps opening/restarting/
configuring the wrong app and believes the choice stuck. Download folder and root actions follow
the wrong package too.

**Fix:** store the chosen package in the companion cache, read it in `pickActivePackage()` with
the official package only as a fallback, and confirm the switch with a short toast.

---

# P2 — confusing, misleading or dead-end UX

### P2-1 · “Edit” on the dashboard opens the global Appearance page
`fragment_home_glass_v6.xml:67` + `fragments/HomeFragment.java:969-976`

There is no dashboard edit surface, so Edit opens `AppearanceActivity`. The label promises editing
the card the user is looking at.

**Fix:** rename it to “Appearance”/“Look & feel”, or move the entry to settings.

### P2-2 · Dashboard toggles apply instantly while the same switches in Features are staged
`fragments/HomeFragment.java:945-948,1154-1170`

`putV6BoolPref` commits the pref, broadcasts it and refreshes the ring with no toast and no undo,
whereas Features stages the identical keys behind “Apply (N)” and a review. Shortcut rows even say
“Changes are sent to Instagram instantly.” while the four big toggles say nothing.

**Impact:** two mental models for the same setting; an accidental tap changes a privacy switch.

**Fix:** stage from Home too, or show a toast with undo and state “applies instantly” next to the
toggles.

### P2-3 · Update screen offers “Check now” when the only useful action is the Releases page
`utils/update/UpdateManagerActivity.java:133-136,156-159`

In `AVAILABLE` with `!target.installable()` the status says “This release has no verified in-app
download; open the Releases page”, but the primary button is “Check now”, which just re-checks
and returns to the same state. The Releases page is only the secondary button.

**Fix:** hide/disable the primary button, or label it “Open releases page” and route it there.

### P2-4 · After process death the update screen returns empty and never checks
`utils/update/UpdateManagerActivity.java:95-97`

The initial check is gated on `savedInstanceState == null`, assuming the `UpdateController`
singleton survived. It does not survive process death: the controller is `IDLE`, so no check
runs, the status line is empty and the changelog card says “No release notes.”.

**Fix:** also check when `controller.state == IDLE`, independent of saved state.

### P2-5 · Notification-permission dialog contradicts its own copy and can dead-end
`fragments/FeaturesFragment.java:990-992,4051-4067` + `res/values/strings_features.xml:20-21`

The body says “You can still manage downloads without allowing notifications”, but the download
switch is forced back off and the setting is not changed. After two denials Android no longer
shows the prompt; the dialog repeats forever with no route to app settings.

**Fix:** either allow the feature without notifications, or fix the copy; on permanent denial add
“Open app settings”.

### P2-6 · Disabled switches never explain why
`fragments/FeaturesFragment.java:937-949,2345-2371,2658-2668`

Rows disabled by `requiresAnyOf` / `disabledWhenTrue` are only dimmed to 0.4 alpha. The Extreme
Mode switch is disabled until a distraction switch is on, and all distraction switches are locked
once Extreme Mode is on (irreversible until reinstall), with no subtitle or info.

**Impact:** the controls read as broken, and the invisible irreversibility is dangerous.

**Fix:** add a subtitle (“Turn on Reels first”, “Locked by Extreme Mode until <time>”) and an info
action.

### P2-7 · Extreme Mode copy contradicts Focus Lock behaviour, and two names are used for one mode
`res/values/strings.xml:478,486` + `fragments/FeaturesFragment.java:2893-2898`

The switch is “Extreme Mode”, the dialog talks about “Distraction-Free Mode”, and both say it is
“Irreversible until reinstall”. But `expireFocusLockLocal()` silently turns `isExtremeMode` off
when a Focus Lock ends.

**Fix:** one name, and copy that says Focus Lock can end it (or stop auto-clearing).

### P2-8 · The Features sub-menu is lost on rotation
`fragments/FeaturesFragment.java:454` (and no saved `currentMenu`)

`onCreateView` always calls `loadMainMenu()`. A rotation inside e.g. Downloader or Ghost jumps
back to the main list; only staged changes and the search text survive.

**Fix:** save `currentMenu` (and the main-list scroll pair) in `onSaveInstanceState` and reopen it.

### P2-9 · Location picker keeps the search text after rotation but drops its results
`mods/location/LocationPickerActivity.java:95-188` (text watcher `:133-141`)

There is no saved state. The `EditText` restores its text, but the result card/list is rebuilt
empty and the map label restarts from “Finding place…”.

**Fix:** save the query and the result list (or re-run the search when restored), plus the map
centre and locked label.

### P2-10 · Colour picker loses the picked colour on rotation and swallows invalid hex
`ui/theme/AdvancedColorPickerDialog.java:141-154` (no `onSaveInstanceState`)

The dialog is recreated from its original arguments, so the in-progress colour is lost even
though the pending slot is now restored. A hex that is not 6/8 digits or not parseable is ignored
with no error state.

**Fix:** keep the working colour in saved state; validate hex inline (error text, Apply disabled).

### P2-11 · FAQ rows collapse on rotation, and the “still stuck” Telegram URL is not tappable
`fragments/HelpFragment.java:224-322` · `res/values/strings_faq.xml:5`

Expanded answers are plain view visibility, lost on recreate. FAQ 9 embeds
`https://t.me/Eclipse2discussion` in a non-selectable, non-linkified TextView.

**Fix:** save expanded ids; make the URL a link or a button.

### P2-12 · “Follow the setup guide” opens a Telegram chat
`fragments/HelpFragment.java:49,99` (`LSPATCH_GUIDE_URL = https://t.me/Eclipse2discussion`)

The label promises a guide; the destination is the discussion group.

**Fix:** link the real LSPatch guide, or rename the button to “Ask on Telegram”.

### P2-13 · A log timeout is reported as “Instagram not running”
`fragments/LoggingFragment.java:398-404,743-756`

After the 3 s reply timeout the status falls through to “Saved log · Instagram not running”,
even when Instagram is running and simply did not answer. The accurate string
`logging_instagram_timeout` (“Instagram did not respond in time…”, `strings.xml:205`) already
exists but is unused.

**Fix:** show the timeout state/message instead of “not running”.

### P2-14 · Logs empty state contradicts the status when Instagram is not installed
`fragments/LoggingFragment.java:729-736` · `res/values/strings_logs.xml:21-23`

The status says “No supported Instagram app installed” while the empty body says “Open Instagram
once with Eclipse 2 enabled in LSPosed, then come back here and tap Refresh”.

**Fix:** branch the empty copy on `noTargetInstalled` (“Install Instagram first”).

### P2-15 · Config import and data restore claim success without knowing the result
`mods/devops/config/JsonImportActivity.java:66` · `DataImportActivity.java:64`

“✅ Sent to Instagram.” is shown as soon as `sendBroadcast` returns. If Instagram is stopped the
broadcast reaches nobody, and no reply ever reports success or failure.

**Fix:** use an explicit reply (ordered broadcast) or say “Sent — restart Instagram to apply” and
surface the host's result.

### P2-16 · Data import stacks a second file picker after rotation
`mods/devops/config/DataImportActivity.java:25-35`

Unlike `JsonImportActivity`/`JsonExportActivity`, it has no `savedInstanceState != null` guard,
so recreating the activity while the system picker is open launches another picker on top.

**Fix:** `if (savedInstanceState != null) return;`.

### P2-17 · Share download and “set passcode” hard-code the official Instagram package
`share/ShareDownloadActivity.java:33,38` · `fragments/FeaturesFragment.java:2818-2824`

`.setPackage("com.instagram.android")` and `getLaunchIntentForPackage(IG_PACKAGE_NAME)` fail on
clone-only installs, and the user is told “Instagram is not installed” although it is.
`CommonUtils.activeInstagramPackage` already exists for this.

**Fix:** resolve the active/available supported package (iterate like `broadcastToInstagram`).

### P2-18 · The legacy-module warning appears on every cold start with no “don't show again”
`MainActivity.java:117-121,352-370`

Shown whenever the old package is installed, even if it is disabled, and Cancel only dismisses it
for this launch.

**Fix:** add a persisted “Don't show again”, or only warn when the old module is actually enabled.

### P2-19 · Restart Instagram force-stops the app with no confirmation
`fragments/HomeFragment.java:1311-1328` · `fragments/FeaturesFragment.java:3705-3706`

The in-Instagram restart path asks (“⚠️ Clear app cache and restart?”); the companion restarts
immediately, which can kill an in-flight upload or draft.

**Fix:** confirm, or mention what will be interrupted.

### P2-20 · The install-permission grant is forgotten on rotation
`utils/update/UpdateManagerActivity.java:46,107-110,205-208`

`awaitingPermission` is a plain field. Rotate while in the system settings screen and, on return,
the permission is granted but nothing continues: no install, no message.

**Fix:** save it, or re-check `UpdateInstaller.canInstall` on every resume when state is READY.

### P2-21 · The old “InstaEclipse” name is still user-visible
`fragments/LoggingFragment.java:844,1089` (clipboard labels) · `fragments/HomeFragment.java:1205`
and `fragments/FeaturesFragment.java:3690` (default export filename
`instaeclipse_settings.json`) · `DataImportActivity.java:33` (`Download/InstaEclipse`) ·
module log lines shown in the Logs tab such as `Xposed/Module.java:994` (“(InstaEclipse) Sync: …”).

**Impact:** the app calls itself Eclipse 2 everywhere else; the mismatch looks like a different
product and points users at a folder that may not exist.

**Fix:** rename to Eclipse 2 (migrating the old folder/alias where needed).

### P2-22 · “Module unconfirmed” is never explained
`fragments/HomeFragment.java:741-747` · `res/values/strings_home.xml:15`

An amber pill says “Unconfirmed”; it actually means Instagram is not running or has not answered
the ping. Nothing tells the user that or what to do.

**Fix:** “Instagram not running” (or a tap that explains the state and offers Launch).

### P2-23 · The theme switch is silently turned on, and there is no discard path
`ui/theme/ThemeCustomizerActivity.java:345,354` (plus `persist()` on every change)

Picking a preset or a colour force-enables the theme switch without telling the user, and every
edit is written immediately: there is no Cancel/undo to experiment.

**Fix:** do not auto-enable (or say so with a toast) and add Apply/Discard or an undo.

---

# P3 — copy, i18n, polish

### P3-1 · Changelog says “No release notes.” before anything was loaded
`utils/update/UpdateManagerActivity.java:120-121`

**Fix:** hide the card or say “Loading release notes…” until the first check finishes.

### P3-2 · Cancelling a download gives no feedback
`utils/update/UpdateManagerActivity.java:137-138` · `utils/update/UpdateController.java:108`

**Fix:** a “Download cancelled” status when the cancelled state arrives.

### P3-3 · “Instagram is not installed” when it is installed but has no launcher activity
`fragments/HomeFragment.java:606-614`

**Fix:** “Couldn't open Instagram” plus the package name.

### P3-4 · One concept, several names
`strings.xml:212` (“Restart App”) vs “Restart Instagram” · `strings.xml:653-654` (“Backup
Settings”/“Restore Settings”) vs `strings_home.xml:7` (“Backup & restore”) · “Features” tab vs
“Search settings” in the in-app search hint.

**Fix:** one vocabulary per concept.

### P3-5 · A button labelled “GitHub” opens the issue tracker
`fragments/HelpFragment.java:119` · `res/values/strings_help.xml:8`

**Fix:** label it “Report an issue”, or link the repository.

### P3-6 · Profile photo picker fails silently
`ui/ProfilePhotoPickerActivity.java:30-32`

If the picker cannot open, the activity just finishes.

**Fix:** show a toast before finishing.

### P3-7 · Hard-coded “Share” in the diagnostics dialog
`fragments/FeaturesFragment.java:1592`

**Fix:** move it to `@string`.

### P3-8 · Sentences built by concatenating translated fragments
`fragments/HomeFragment.java:649,1075` · `fragments/HelpFragment.java:300,331` ·
`fragments/FeaturesFragment.java:822-827,1844`

Examples: `getString(label) + ". " + …`, `state + " · " + quantityString(…)`,
`header.setContentDescription(question + ". " + …)`.

**Fix:** format strings with placeholders so translators can reorder.

### P3-9 · IeToast cuts long errors at four lines
`utils/toast/IeToast.java:112-114` (`maxLines 4` + ellipsize)

Long restore/import errors (paths, exception text) become unreadable with no way to expand.

**Fix:** shorter user-facing text, or an expandable/details surface.

### P3-10 · Raw exception text in toasts (new locations)
`fragments/FeaturesFragment.java:3693,3856` · `fragments/HomeFragment.java:1209,1256` ·
`mods/location/LocationPickerActivity.java:284` · `mods/devops/config/JsonExportActivity.java:59`

`e.getMessage()` can be null (invisible toast) or technical. Same anti-pattern as the already
logged lines in `companion-code-bugs.md` P2-31, but on new screens.

**Fix:** a friendly message plus a logged exception; a generic fallback when the message is null.

### P3-11 · Video frame picker: no retry after a failure, duplicate bar call
`mods/media/VideoFramePickerActivity.java:203-238` (`failMessage`), `:116-117` (identical
`Appearance.applySystemBars` twice)

**Fix:** offer Retry when the request is still valid; remove the duplicate call.

### P3-12 · Backup chooser has no explicit Cancel
`fragments/HomeFragment.java:1175-1188`

The list dialog is dismissible by back/outside tap, but there is no visible cancel path.

**Fix:** add a negative button.

---

# Suggested order

1. P1-1 (toggle labels), P1-4 (persist the chosen app).
2. P1-2 and P1-3 (confirm irreversible restores/resets).
3. P2-3/P2-4/P2-13/P2-14 (update + logs states), P2-5 (permission dead end).
4. P2-8/P2-9/P2-10/P2-11/P2-20 (rotation state), P2-16 (double picker).
5. P2-1/P2-2/P2-6/P2-7/P2-22 (labels and explanations), P2-17 (clone package).
6. P2-15/P2-18/P2-19/P2-21/P2-23, then P3 copy and i18n.
