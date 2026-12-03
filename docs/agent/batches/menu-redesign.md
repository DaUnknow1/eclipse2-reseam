# Batch: in-Instagram menu redesign (2026-12-03)

Working tree only. Nothing committed or pushed. Not device tested.

## What changed
- **Full-page menu.** The long-press-on-Search menu now opens as a full-screen page instead of a bottom sheet. It has a back arrow (closes the menu), the title "Eclipse 2" with a version chip, a Support button (Telegram community link, `ExportBrand.TELEGRAM`) and the tagline (`about_tagline`). The status chips (version, Instagram version, build type, hook health counts) are unchanged. Section pages (`showSectionDialog`) are full pages too. Back, the section stack and system Back work as before. The Glass style still applies, because the page draws its own background and the window is transparent.
- **Layout.** A search field with List and Grid toggles beside it. The choice is kept in a new UI-only pref, `eclipse2_menu_ui` / `grid`, in the host process, not in settings or backup. Sections are grouped under PRIVACY, MESSAGES, BROWSING, MEDIA, PERSONAL and ECLIPSE:
  - List view: icon chip, title, one-line description, the live count (`onCount`) and a chevron.
  - Grid view: tiles laid out two per line, each with an icon chip, title, description and count, and no illustrations.
  - The "New" pills still come from `withNew`.
- **Pinned bottom bar:** Backup & Restore, About, and Advanced options (opens `showDevOptions`). These three rows were removed from the Eclipse group. They stay searchable: `tools/menu/gen_menu_index.py` now also reads `barButton(...)`. The regenerated index differs in one line, `showDevOptions` now titled `menu_advanced_options`.
- **Descriptions:** new `utils/dialog/MenuDescriptions` maps section keys to strings, with `MenuDescriptionsTest` (3 tests). There are 40 new English strings in `res/values/strings.xml` and no translations.
- **Companion:** the main feature list shows the same description ahead of the "N on" count (`FeaturesFragment.applyCategorySubtitle`).
- **Entry points:** `showEclipseOptionsDialog(Context)`, `openSection`, `showCatalogSection` and `showThreadUnsent` keep their signatures, so the crash-resume prompt, safe mode, search results, shortcuts and the per-feature menus are untouched.

## Icon bug: root cause (from code)
- `XModuleResources.createInstance` needs `AndroidAppHelper.currentApplication()`, which returns `Module.application`.
- `Module.java` (now line ~276) fills that field from the `Application.attach` hook's argument. That argument is the base `ContextImpl`: it is not an `Application`, and its `getApplicationContext()` is still null during attach. So the field stays null for the life of the process.
- Every module drawable load threw, and `loadModuleIcon` swallowed the error, so every icon chip and chevron came out blank.
- Strings still worked because `I18n.moduleResources` uses the caller's host context.

Fixes:
- `compat/AndroidAppHelper` falls back to `ActivityThread.currentApplication()` via reflection. This fixes every caller: icons, `IeToast` and the about launcher icon.
- `loadModuleIcon` has a second route through `I18n.moduleResources(hostContext)`, the same path the labels already use, and logs `module icons unavailable` once if both routes fail.
- If no icon can load, a chip shows an accent dot instead of an empty square, and chevrons and arrows fall back to text glyphs.
- Not changed, because `Module.java` belongs to the hook-loading batch: line ~276 should use `param.thisObject` as the `Application`.

## MyInsta drawings (OWNER_DECISIONS #15)
- I decoded the MyInsta menu icons from the uploaded APK into a temp directory outside the repo; the drawings sit under `res/drawable/myinsta_menu_*` and `myinsta_option_*_settings` as binary XML. No grid illustrations exist as drawables: the grid art is apparently drawn in code.
- The step that copies the drawings into `app/src/main/res/` was **denied by the session's permission classifier**, so **no MyInsta drawable is in the repo**. The menu uses our own icons, plus two new original toggle icons: `ic_ui_view_list.xml` and `ic_ui_view_grid.xml`.
- To add the drawings later, an approved session needs to copy the decoded XMLs under neutral names (`menu_ic_<section>.xml`) and list each one here with its APK path.

## Files touched
- `app/src/main/java/io/github/somilkhan/instaeclipse2/utils/dialog/DialogUtils.java`
- `.../utils/dialog/MenuDescriptions.java` (new)
- `.../utils/dialog/MenuSearchIndex.java` (generated)
- `.../compat/AndroidAppHelper.java`
- `.../fragments/FeaturesFragment.java`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/drawable/ic_ui_view_list.xml` and `ic_ui_view_grid.xml` (new)
- `app/src/test/.../utils/dialog/MenuDescriptionsTest.java` (new)
- `tools/menu/gen_menu_index.py` (regex accepts `barButton`)

Dead bottom-sheet helpers (`createBottomSheetDialog`, `createDragHandle`, `MaxHeightScrollView`, `createScrollableContainer`) were removed.

## Checks run (local, offline)
- `gen_menu_index.py --check`: OK (104 rows, 25 sections).
- `build_matrix.py --check`: OK (358 rows, 0 problems).
- `registry/generate.py --check --strict`: rc 0.
- `:app:compileDebugJavaWithJavac` and `assembleDebug`: OK.
- `testDebugUnitTest`: 980 tests ran, 2 skipped, 0 failures or errors in the result XMLs. The task still exits 1 because Gradle could not write the XML for `SecondaryScreensScreenshotTest` and `CompanionA11yAuditTest` (Kryo "Buffer underflow": `output.bin` was truncated to 0 bytes mid-run). Both classes pass when run alone (14 and 4 tests), together with `MenuDescriptionsTest` and `MenuSearchTest`. This looks like a Gradle or concurrent-build problem, not a test failure; re-check in CI.

## Not verified (needs a device, Instagram 457.0.0.55.73)
- Icons render in the menu. Check the Logs tab for `module icons unavailable`.
- The full-screen window sits below the status bar on edge-to-edge Android 15.
- The Glass style on a full page.
- Grid tile heights.
- Back and system Back through nested sections.
- The List/Grid choice persists.
- Companion: grid view on the feature screen is **not done**. It needs a RecyclerView `GridLayoutManager` and a tile row layout in `FeaturesFragment`. Only the descriptions were added there.

## Companion Grid view, tests and Back fixes (2026-12-03, later)
Working tree only. Nothing committed. Not device tested.

### What changed
- **List / Grid toggle on the Features tab.** Two 48dp toggles sit beside the search field (`ic_ui_view_list`, `ic_ui_view_grid`, our own icons). The choice is kept in the same UI-only pref as the in-Instagram menu, `eclipse2_menu_ui` / `grid` (`DialogUtils.MENU_UI_PREFS` / `MENU_GRID`, now public). It lives in the companion's own process, so the two apps keep separate choices. It is never broadcast and is not part of the settings backup.
- **Grid view:** the main-menu rows (sections plus the Tools rows) become tiles, two per row, using the new `item_feature_tile.xml`. Each tile is a standalone `GlassCardView` with an icon chip, a bold title with the "New" / "Risk" pills (`NewBadge`), the `MenuDescriptions` line (3 lines max) and the "N on" count. Tiles in one row share a height (`GridLayoutManager`).
  - Sections, search results and every switch stay a list.
  - The tile reuses `FeatureItem`, the `ItemViewHolder` ids and the same click `Runnable`, so section navigation is unchanged.
- **Descriptions:** `FeatureItem.description` holds the section description separately from the count. List rows still show "description · count" as before. Tiles show them on two lines.
- **Unchanged:** staging and Apply, the `ACTION_UPDATE_PREF` broadcasts, deep links and IPC.

### Bugs fixed (`FeaturesFragment` Back callback)
1. **Back stopped working in sections after you left the app from the main menu.** On the main menu with no search, Back disabled the callback for good. On API 31+ a root activity is only moved to the back, so after returning, Back inside a section skipped "back to main menu". Fix: the callback re-arms after passing Back on.
2. **The hidden Features tab took Back away from other tabs.** Tabs stay STARTED while hidden, so if Features was left inside a section, Back on Home, Logs or Help silently reset that hidden list instead of leaving the app. Fix: the callback passes Back on while the fragment is hidden.
Both are covered by tests that fail without the fix (checked by reverting it locally).

### Tests
- New `screenshots/CompanionFeaturesTest` (Robolectric, 4 tests):
  - A switch is staged without writing the pref, Apply persists it and goes through `CommonUtils.broadcastToInstagram` (checked by its `__ts_<key>` stamp), and nothing is broadcast to the untrusted fake Instagram.
  - Section navigation: the header and back button, the search row hidden in sections, system Back, Back clearing the search, and Back re-arming.
  - Back on another tab leaves the hidden Features list alone.
  - The Grid choice persists, tiles sit two per row at equal height, it survives activity recreation, sections stay a list, and List survives recreation too.
- `CompanionA11yAuditTest`:
  - Adds `gridLight` and `gridLargeFontDark`.
  - The audit now skips the contrast check for text that lies entirely under the floating nav pill. Such text is scrolled content behind the glass, and the check was sampling the pill itself: one tile subtitle was flagged, located inside the pill's rect.
- Limit: Robolectric cannot verify Meta's signer (`hasSigningCertificate` is not shadowed), so the test cannot see an actual delivered `ACTION_UPDATE_PREF` broadcast.

### Files
- `fragments/FeaturesFragment.java`
- `res/layout/fragment_features.xml`
- `res/layout/item_feature_tile.xml` (new)
- `utils/dialog/DialogUtils.java` (constants made public only)
- `test/.../screenshots/CompanionFeaturesTest.java` (new)
- `test/.../screenshots/CompanionA11yAuditTest.java`

### Needs a device
- Tile look on the glass background, light and dark.
- Toggle tint and ripple.
- Tile heights with long translations.
- Back from a section after the app was sent to the background from the main menu (API 31+).
- Back on Home while Features is left inside a section.
