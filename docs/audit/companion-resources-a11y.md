# Companion app resource & theme audit

Branch: `wip/atlas-9174-verify` · read-only audit · no source files modified.

Scope: the companion app UI only (`MainActivity`, `fragments/`, `ui/`, `ui/glass/`, `ui/theme/`, `utils/dialog/`, `utils/ui/`, `share/`) plus `app/src/main/res/`. The in-Instagram menu (`mods/`, `IeDialog`, `DialogUtils` menu screens) is intentionally out of scope: the project rules keep it Coldberg-functional and forbid glass/motion there.

Method: parsed every layout with the XML parser (missing `contentDescription`, touch targets), computed WCAG contrast for the base palette and all 31 generated palettes, cross-referenced every string/drawable/color/dimen/style/anim against Java + XML references, and inspected the Java UI builders for literals.

## Counts

| Finding | Count |
|---|---|
| Palettes whose secondary text (`onSurfaceVariant` on `background`) is below WCAG AA 4.5:1 | 16 of 16 light palettes |
| Palettes whose `primary` on `background` is below 4.5:1 | 4 light palettes |
| Interactive controls smaller than 48dp | 6 |
| `dp`/`sp` literals in layouts | 254 |
| Inline accent hex strings in `FeaturesFragment.java` | 157 (11 distinct values) |
| Hard-coded text sizes (`sp`) in companion Java | 71 |
| Unused string resources | 236 |
| Unused drawables | 25 |
| Unused colors | 17 |
| Unused dimens (`dimens_glass.xml`) | 15 |
| Unused styles | 13 |
| Unused anims | 2 (`anim/ie_fade_in.xml`, `anim/ie_fade_out.xml`) |
| Duplicate English string values under different names | 80 |
| Duplicate translation directories | 1 pair (`values-he` ≡ `values-iw`) |

---

## P1 — visible bug / accessibility blocker

### P1-1 · Light palettes fail WCAG AA for secondary text
`app/src/main/res/values/colors_palettes.xml` (16 `*_light` palette blocks; e.g. `ie_amber_light_on_surface_variant` line 773, `ie_porcelain_light_on_surface_variant` line 732)

`onSurfaceVariant` on `background` measures 3.84–4.10:1 in **every** light palette (amber 3.89, azure 4.03, crimson 4.07, eclipse 4.10, forest 3.91, porcelain 3.84, slate 3.93, verdant 3.90 …). This color is used for almost all secondary text, captions and subtitles (`?attr/colorOnSurfaceVariant` / `?attr/ieOnSurfaceVariant` across every layout). `primary` also fails in 4 palettes (amber 4.29, forest 4.26, porcelain 4.02, verdant 4.46) and primary doubles as link/text color.

Fix: regenerate the light palettes in `tools/gen_appearance_palettes.py` so `on_surface_variant` has ≥ 4.5:1 against `background` (darken it ~8–12%), and the same for `primary` in those four palettes. Re-run the generator; do not hand-edit the generated file.

### P1-2 · Touch targets below 48dp
| file:line | control | size |
|---|---|---|
| `app/src/main/res/layout/fragment_home.xml:158` | `instagram_info_icon` (ImageButton) | 36×36dp |
| `app/src/main/res/layout/fragment_home.xml:633` | `home_shortcuts_edit` (clickable FrameLayout) | 36×36dp |
| `app/src/main/res/layout/activity_appearance.xml:21` | `appearance_back` (ImageButton) | 40×40dp |
| `app/src/main/res/layout/activity_location_picker.xml:94` | `search_clear` (ImageButton) | 40×40dp |
| `app/src/main/res/layout/contributor_card.xml:72,86,101` | github / linkedin / telegram (ImageButton) | 40×40dp |
| `app/src/main/res/layout/activity_theme_customizer.xml:254` | `theme_back` (ImageButton) | 44×44dp |

The back buttons are also inconsistent (40dp here, 44dp there, `activity_update_manager.xml:186` uses 48dp) for the same purpose.

Fix: give each control `android:minWidth`/`android:minHeight` of `@dimen/touch_target_min` (add `48dp` to a shared dimens file), or wrap the icon in a 48dp container while keeping the visual glyph at its current size. Unify all back buttons on one dimen.

### P1-3 · TalkBack reads a resource token as the label
`app/src/main/res/values/strings.xml:63` → used by `fragment_home.xml:164` and `fragment_home_glass_v6.xml:106`

```xml
<string name="instagram_info" translatable="false">instagram_info</string>
```

Every info icon announces “instagram_info”.

Fix: make it human text, e.g. `Instagram status details` (translatable), and delete the `translatable="false"` token.

### P1-4 · `onPrimary` picked by brightness, not contrast
`app/src/main/java/io/github/somilkhan/instaeclipse2/ui/glass/Appearance.java:512,516` (helper at 486–489)

```java
map.put(R.attr.ieOnPrimary, luminance255(primaryL) < 0.45f ? W : B);
```

`luminance255()` is BT.601 perceived brightness, not WCAG relative luminance, and the 0.45 threshold is arbitrary. A primary whose brightness lands just under 0.45 (e.g. a medium blue like `#0A84FF`, brightness ≈ 0.43) gets **white** text at ≈ 3.2:1, while black would score ≈ 6.5:1. This is the dynamic-wallpaper palette path, so users with a mid-tone wallpaper accent get unreadable button labels.

Fix: pick `onPrimary` by comparing actual contrast ratios (relative luminance) and choose the better of black/white, or reuse `utils/ui/Contrast.java`. The same fix applies to `ieOnSecondary` on line 516.

---

## P2 — polish

### Colors

- **P2-C1 · 157 inline accent hex strings in one file.** `fragments/FeaturesFragment.java` e.g. `1649` (`A_APPEARANCE = "#FF375F", A_PRIVACY = "#5E5CE6", …`), `1498`, `1757–1761`, `2114–2159`, `2656`. Values repeat (`#5E5CE6` ×44, `#FF9F0A` ×32, `#30D158` ×22) and two near-identical greens are used for the same meaning: `#30D158` and `#32D74B` (22 vs 13 occurrences). `HomeFragment.java:142–159` repeats the same ints (`0xFF5E5CE6`, `0xFFFF9F0A`, …).
  Fix: move the 11 accents into `res/values/colors.xml` as semantic names (`ie_accent_ghost`, `ie_accent_media`, …) or one `R.array` of accents; collapse the two greens to one token; reference `R.color.*` from both fragments.
- **P2-C2 · Palette re-implemented in Java with duplicated literals.** `ui/glass/Appearance.java:367` (`seed = 0xFF8B7CFF` = midnight primary), `437–440`, `549–553` (`0xFF4CC38A`, `0xFFE5A84B`, `0xFFFF6B60` duplicate `ie_ok`/`ie_warn`/`ie_error` from `colors.xml:69–70,47`). `ui/glass/AppearanceActivity.java:707` falls back to `0xFF8E8E96` = `ie_on_surface_variant`.
  Fix: read the semantic colors from `R.color.*` instead of re-declaring them; keep only the mixing math in Java.
- **P2-C3 · Hard-coded color in a layout.** `app/src/main/res/layout/contributor_card.xml:37` `android:textColor="#FFFFFF"` (avatar initials). Use `?attr/ieOnSurface` or a new `@color/...`.
- **P2-C4 · Splash glyph is white on the primary blob.** `app/src/main/res/layout/activity_main.xml:128` `app:tint="@color/white"` while the blob behind it is `?attr/iePrimary` (`:123`). White on primary measures 3.0:1 (`#FF5F45`), 3.3:1 (`#8B7CFF`), 4.4:1 (`#997125`) — fails AA in every palette. Use `?attr/ieOnPrimary`.
- **P2-C5 · `values-night/colors.xml` duplicates `values/colors.xml`.** All 56 colors in the night file are redefined with byte-identical values to the 71 in `values/colors.xml`, and `values-night/themes.xml` is empty. Since the design is fixed, one of the two should go (or the night file should only override what actually changes); otherwise every palette edit has to be made twice.
- **P2-C6 · Dead bool.** `values/bools.xml` defines `ie_light_bars` (and `values-night/bools.xml` sets it false) but nothing reads it; system-bar icon appearance is set imperatively in `MainActivity.java:268–269` and `AppearanceActivity.java:86`. Three activities (`ThemeCustomizerActivity`, `UpdateManagerActivity`, `LocationPickerActivity`) never set light bars at all, so in a light palette their status-bar icons stay white on a light background. Either wire the bool into a shared helper used by every activity, or delete it.

### Dimens / spacing

- **P2-D1 · No spacing scale; 254 dp/sp literals in layouts.** Repeated values: `16dp` ×71, `12dp` ×51, `20dp` ×47, `8dp` ×39, `24dp` ×31. `dimens_glass.xml` only covers glass-specific tokens. The same conceptual values differ between files (title size 26sp at `fragment_home.xml:64` vs 34sp token elsewhere; splash block 192/120/96dp at `activity_main.xml:107,114,123`).
  Fix: add a small `dimens.xml` spacing scale (`space_2/4/8/12/16/20/24`), a `touch_target_min`, and `icon_*` sizes; replace literals incrementally.
- **P2-D2 · Java dp() literals instead of dimens.** `MainActivity.java:985–1032` (nav height `66`/`80`, `44 + 26`, `12`, `24`), `ui/glass/AppearanceActivity.java:301–716` (`dp(4)`, `dp(8)`, `dp(14)`, `dp(16)`, `dp(12)` …), `fragments/HomeFragment.java:1353,1476`, `fragments/HelpFragment.java:238`, `fragments/FeaturesFragment.java:3869,3983`.
  Fix: read `getResources().getDimensionPixelSize(R.dimen.*)`; `dimens_glass.xml` already declares many of these values.
- **P2-D3 · 15 unused dimens** in `dimens_glass.xml` (e.g. `glass_sticker_width`, `glass_kpi_panel_*`, `glass_segmented_margin_bottom`, `glass_v6_card_radius`). Remove or use them.

### Strings

- **P2-S1 · 236 unused strings.** Examples verified unreferenced anywhere (Java, layouts, tests): `module_status`, `ghost_mode`, `screen_shot`, `home_action_check_updates`, `logging_clear`, `issues_button`, plus most of the unused `cat_*` catalog strings in `strings_catalog.xml` (`cat_hide_composer_camera`, `cat_confirm_refresh`, `cat_disable_pull_to_refresh`, …) which are not referenced from `CatalogEntries.java` or anywhere else. Full list reproducible with the script in this audit's method.
  Fix: delete them (or move the catalog leftovers into the catalog only when an entry is added).
- **P2-S2 · Hard-coded user-visible text in Java.**
  - `fragments/HomeFragment.java:2169` `.setTitle("Detected versions")`
  - `fragments/FeaturesFragment.java:2481` `input.setHint("ddinstagram.com")`
  - `fragments/LoggingFragment.java:1056–1059` level labels `"ERROR"`, `"WARN"`, `"OK"`, `"INFO"`
  - `utils/dialog/RingColorPicker.java:162` `hex.setHint("#RRGGBB")` (format hint, acceptable but still a literal)
  Fix: add `R.string` entries; the project ships 19 translations, so every English literal left in Java is untranslatable.
- **P2-S3 · Text built by concatenation instead of format strings.**
  `HomeFragment.java:1060` `state + " · " + getQuantityString(...)`, `FeaturesFragment.java:1833` `subtitle + " · " + getString(...)`, `3080/3083` `getString(...) + ": " + label`, `3300`. Concatenated separators cannot be reordered for RTL and cannot be translated. Use `%1$s · %2$s` format resources.
- **P2-S4 · 80 duplicate English values under different names.** e.g. `Cancel` → `ig_dialog_cancel`, `update_cancel`; `GitHub` → `github`, `ig_dialog_about_github`, `help_github_issues`; `Developer Options` → 3 names. Consolidate where the meaning is identical.
- **P2-S5 · Hard-coded text in layouts.** `dialog_advanced_color_picker.xml:81,106,131` `android:text="R"/"G"/"B"` (use `@string` or mark `translatable="false"` deliberately).
- **P2-S6 · Duplicate Hebrew translations.** `values-he/` and `values-iw/` are byte-identical (16 files each). Keep one (`values-he` is canonical; `iw` is the legacy alias).

### Themes / styles

- **P2-T1 · 13 unused styles.** `MenuDivider`, `MenuRow`, `ShapeAppearance.App.Circle`, `SpinnerPopup`, `SubmenuCard`, `SubmenuSwitch`, `TextAppearance.IE.Callout`, `TextAppearance.IE.NavLabelActive`, `TextAppearance.IE.NavLabelInactive`, `TextAppearance.IE.RowTitle`, `ToolbarTitleTextAppearance`, `Widget.IE.Button.Capsule`, `Widget.IE.Button.PlainIcon`. Delete, or use them instead of the inline text sizes below.
- **P2-T2 · `SpinnerPopup` is a light-theme style in a dark app.** `values/styles.xml:14` `parent="Theme.AppCompat.Light"` with only `android:textAppearance` + `android:background` overridden. If it is ever used, popup items inherit light defaults. Currently unused; delete or reparent to the app theme.
- **P2-T3 · Incomplete text appearances.** `TextAppearance.IE.Title1`, `Title2`, `Title3`, `Headline`, `Body`, `Subhead`, `Footnote`, `Label`, `Caption`, `Caption2` (`styles.xml`) set size/weight/lineHeight but no `android:textColor`, unlike every other IE appearance. They rely on the Material parent's default, which is not the IE palette. `TextAppearance.IE.NavLabelInactive` is an empty style (only a parent).
- **P2-T4 · Two activities bypass the app theme.** `AndroidManifest.xml:64` (`ShareDownloadActivity`) and `:128` (`ProfilePhotoPickerActivity`) use `@android:style/Theme.Translucent.NoTitleBar`, so no IE palette, no status-bar handling. If they show any UI, give them a `ThemeOverlay` on top of `Theme.InstaEclipse` with a transparent window background.
- **P2-T5 · `Theme.IE.Splash` differs between base and v31.** `values/themes.xml` sets `windowBackground` to `?attr/ieBackground`; `values-v31/themes.xml` sets it to `@android:color/transparent` plus `windowSplashScreenAnimationDuration 120` (a raw ms literal in a theme). Fine on 12+, but the 120 is another hard-coded motion value.

### Accessibility (beyond P1)

- **P2-A1 · Font-scale ignored by canvas text.** `ui/glass/GlassNavPill.java:286` `textPaint.setTextSize(12f * density)` uses density (dp), not `scaledDensity` (sp), so the drawn nav text never grows with the user's font size. Use `getResources().getDisplayMetrics().scaledDensity` (and a dimen).
- **P2-A2 · 10sp text.** `item_log_entry.xml:44` level label 10sp, `:57` log text 12sp; `AppearanceActivity.java:1053` badge 11f, `:1153` label 10f. Below the 12sp readability floor. Raise to ≥12sp and use the type scale.
- **P2-A3 · Decorative icons not marked in the v6 toggles.** `fragment_home_glass_v6.xml:320,348,376,404` (`glass_v6_toggle_circle_0..3`) have no `contentDescription` and no `importantForAccessibility="no"`, unlike the same pattern in `fragment_help.xml:70,99` and `item_log_entry.xml:33`. Add `android:importantForAccessibility="no"` (the label TextView already carries the text).
- **P2-A4 · Symbol glyphs as text.** `IeDialog.java:76` (`"✕"`), `DialogUtils.java:3275,3548,3868` (`"✓"`, `"⤓ Save"`, `"‹"`). TalkBack reads them as characters, and `backBtn` (`DialogUtils.java:3868`) sets `minWidth(0)` with 6dp padding, giving a < 48dp target and no contentDescription. Use vector icons + `contentDescription` (these are in the in-Instagram menu, but `IeDialog` is also reachable from companion flows).

### Motion

- **P2-M1 · Motion curves and durations live in Java, not resources.** `ui/glass/Motion.java:16–27` defines `PathInterpolator`s (`FAST_OUT_SLOW_IN`, `EMPHASIZED`, `POWER3_OUT`, `POWER4_OUT`, `BACK_OUT`) as code constants; `res/anim` only has two unused fades. Durations are literals: `AppearanceActivity.java:125,135,145` (340/220/200), `GlassPress.java:57,68` (180), `GlassSegmentedControl.java:182,239` (300/450), `GlassSheet.java:219,252` (550), `FeaturesFragment.java:1917,3948–3959,4089`, `HelpFragment.java:299–313`, `TabReveal.java:159` (900), `CompanionEntrance.java:25` (1080).
  Fix: move curves to `res/interpolator/*.xml` and durations to `res/values/integers.xml`, read them through `Motion`.
- **P2-M2 · One animation ignores the motion-speed setting.** `HomeFragment.java:1573` `launchBlobAnimator.setDuration(14000)` is not wrapped in `Motion.scaledDuration(...)` (and does not check `Motion.reduceMotion()`), unlike the identical blob animation in `FeaturesFragment.java:2013` and `HelpFragment.java:206`.
- **P2-M3 · Two unused anim resources.** `anim/ie_fade_in.xml` (220/260ms) and `anim/ie_fade_out.xml` (140ms) are referenced nowhere.

---

## Verified clean / not issues

- **Placeholders:** no `%`-placeholder mismatch between English and any translated `values-*/strings*.xml`.
- **Plurals:** the single `<plurals>` (`home_features_enabled`) is used through `getQuantityString` at `HomeFragment.java:781,1060`; no plural is fetched with `getString`.
- **Layout colours:** the only colour literal in `res/layout` is `contributor_card.xml:37` (P2-C3); everything else resolves through `?attr/`.
- **Icon tinting:** every `ic_*` drawable placed in a layout is tinted either at the use-site or in Java (checked all 13 untinted cases).
- **Base palette contrast:** default (Eclipse OLED) palette passes AA for `onSurface` 19.3:1, `onSurfaceVariant` 6.5:1, `primary` 7.0:1, `ok`/`warn`/`error` 7.5–10:1.
- **`contentDescription` in layouts:** all clickable `ImageButton`s have one; the four `ImageView`s without one in `fragment_help.xml` are marked `importantForAccessibility="no"`.
- **`GlassNavPill`:** custom `AccessibilityNodeProvider` + collection info are implemented (`GlassNavPill.java:1115–1135`), so the custom-drawn nav is exposed to TalkBack.
- **Brand/illustration drawables** with literal colours (`ic_logo_*`, `ic_vector_statue`, `ic_launcher_foreground`) are intentional artwork, not theme tokens.

## Suggested order

1. P1-1 (regenerate light palettes) and P1-2 (touch targets) — user-visible today.
2. P1-3, P1-4, P2-C4, P2-A1 — small, self-contained a11y fixes.
3. P2-C1/C2 + P2-M1/M2 + P2-D1/D2 — the structural “nothing hard-coded” debt.
4. Unused-resource sweep (P2-D3, P2-S1, P2-S6, P2-T1, P2-M3) last, as it is mechanical.
