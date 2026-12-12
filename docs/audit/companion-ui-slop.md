# Companion app UI audit — visual/UX slop & small visible bugs

Branch: `wip/atlas-9174-verify` · read-only audit · no source files modified.
Snapshot: `2e2e3028` (HEAD while this audit was written). Line numbers were re-checked against
that tree; two commits landed during the audit and their fixes are already reflected here.

Scope: the companion app only (`MainActivity`, `fragments/`, `ui/`, `ui/glass/`, `ui/theme/`,
`utils/ui/`, `utils/toast/`, `mods/location`, `mods/media/VideoFramePickerActivity`, `utils/update`,
and `app/src/main/res/`). Views only, no Compose. The in-Instagram menu (`mods/ui`, `DialogUtils`
menu screens) is out of scope per project rules.

Method: read every layout and the Java UI builders; parsed the layouts for missing
`contentDescription`, duplicate ids, `0dp` without weight, `match_parent` inside scrolling
containers, weighted children with fixed text limits, and RTL/absolute margins; counted dimension
and colour literals; cross-referenced drawables/dimens against all Java + XML references; checked
palette overlays against the `ie*` attributes actually used. This complements
`docs/audit/companion-resources-a11y.md` (resource/theme/a11y inventory); findings already covered
there are cross-referenced, not re-litigated.

## Counts

| Priority | Findings |
|---|---|
| P0 (crash/blocker) | 0 |
| P1 (functional/visible bug) | 10 |
| P2 (polish) | 48 |

Checks that came back clean: no duplicate `android:id` inside any layout; every id used from Java
is defined (menu/`android.R.id` tags aside); all 20 layouts are referenced; no `match_parent`
child directly inside a `ScrollView`; the only `0dp`-without-weight view is the tile chevron below;
RTL is mostly handled with `start/end` (exceptions listed).

---

# P0 — crash/blocker

None found. The companion UI has no reproducible crash path in the audited files: `findViewById`
chains are on ids present in the inflated layout, layout-param casts are guarded or on known
parents, and palette/anim division is clamped.

---

# P1 — functional / visible bug

### P1-1 · Glass Home forces white status-bar icons even in Light theme
`MainActivity.java:1039-1043`

```java
boolean darkTop = !materialStyle && currentTab == R.id.nav_home;
...setAppearanceLightStatusBars(!darkTop && !Appearance.isNight(this));
...setAppearanceLightNavigationBars(!darkTop && !Appearance.isNight(this));
```

The comment assumes the dashboard top is always dark, but the v6 gradient is
`GlassDashboardTheme.backgroundGradient()` (`GlassDashboardTheme.java:107-114`), whose top colour is
`ieBackground` — `#F9F8FF` in the Midnight light palette (`colors_palettes.xml:586`). In Light mode
the status-bar icons are therefore forced light (white) on a near-white background: invisible.
The navigation-bar icons are forced white over the accent end of the gradient as well.

Fix: drop the `darkTop` override (use `!Appearance.isNight(this)` like the other tabs), or compute
the icon appearance from the luminance of the top gradient colour.

### P1-2 · White status-bar icons on every secondary screen in Light theme
`app/src/main/res/values/themes.xml:9` (`<item name="android:windowLightStatusBar">false</item>`)

Only `MainActivity` (`:268`) and `AppearanceActivity` (`:84`) override this. `ThemeCustomizerActivity`,
`UpdateManagerActivity`, `LocationPickerActivity` and `VideoFramePickerActivity` all use
`Theme.InstaEclipse` (`AndroidManifest.xml:49,54,114,125`) with no light-bar handling, so in a light
palette their status-bar icons stay white on a light background. The bare `Theme.Translucent` screens
are unaffected (no UI).

Fix: move the light/dark bar logic into a shared helper called from every activity's
`onCreate`/`onApplyWindowInsets` (the existing unused `ie_light_bars` bool was presumably meant for
this), or set `windowLightStatusBar` from a theme overlay per theme mode.

### P1-3 · Hue strip shows the wrong colours, so the picked hue ≠ the shown colour
`ui/theme/AdvancedColorPickerView.java:99`

```java
int[] hueColors = {Color.RED, Color.MAGENTA, Color.GREEN, Color.CYAN, Color.BLUE, Color.YELLOW, Color.RED};
```

Android distributes gradient colours evenly, but `hue` is mapped linearly to the strip
(`:118`, `hue / 360 * width`). HSV hue order is red → yellow → green → cyan → blue → magenta → red;
the array puts magenta at 60°, green at 120°, yellow at 300°. Touching a point of the strip selects
a different hue than the one drawn there, and the SV box (`updateShaders`, `:95`) then uses the
wrong base colour.

Fix: `{Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED}` (or a
`SweepGradient`/`HSVToColor` loop for exactness).

### P1-4 · Colour picker cannot be operated by TalkBack and loses vertical drags
`ui/theme/AdvancedColorPickerView.java:122-144`

`onTouchEvent` never calls `performClick()` and the view exposes no accessibility actions or class
name, so TalkBack/Switch Access cannot change the colour. It also never calls
`getParent().requestDisallowInterceptTouchEvent(true)`; the picker sits inside a dialog body whose
parent can intercept vertical drags, so dragging the SV box vertically can be stolen by the
scroll container.

Fix: call `performClick()` on `ACTION_UP`, override `performClick`, add `contentDescription` plus
`AccessibilityNodeInfo` actions/ranges, and disallow parent interception while a pointer is inside
`hueRect`/`svRect`.

### P1-5 · Grid-tile chevron is made VISIBLE while still 0×0 dp
`res/layout/item_feature_tile.xml:99-104` + `fragments/FeaturesFragment.java:844,867-877`

`iv_chevron` is `0dp × 0dp` and `gone` in the tile layout. `onBindViewHolder` sets it
`VISIBLE` whenever `item.isNav`, but the size is only assigned in the branch
`!material3 && tvCount == null && rowContent != null` (`:845`), which is never true for tiles.
Main-menu rows are both `isCategory` and `isNav` (`:1464,1776`), so grid tiles hit this path.
Result: nav tiles in Material mode (and any Glass tile) have a visible-but-zero-size chevron, so the
affordance silently disappears.

Fix: either give the tile chevron a real size (e.g. `@dimen/glass_row_chev_size`) or only set it
visible for list rows: `itemHolder.ivChevron.setVisibility(item.isNav && itemHolder.rowContent != null ? VISIBLE : GONE)`.

### P1-6 · Functional clear button is unlabelled for screen readers
`res/layout/activity_location_picker.xml:93-101` (`search_clear`, `contentDescription="@null"`)
+ `mods/location/LocationPickerActivity.java:141`

The button becomes visible as soon as the search field has text and clears it, but TalkBack announces
only “button”. (It is also 40dp, below the 48dp target.)

Fix: `android:contentDescription="@string/clear"` (or a dedicated “Clear search” string) and make it
48dp.

### P1-7 · The four v6 privacy toggles have no accessible name or state
`res/layout/fragment_home_glass_v6.xml:310-419` + `fragments/HomeFragment.java:934-942`

Each column (`glass_v6_toggle_0..3`) is `clickable=true focusable=true` with no
`contentDescription`, no `stateDescription`, and the inner `ImageView` circles
(`:320,348,376,404`) have neither a description nor `importantForAccessibility="no"`. TalkBack gets
an unnamed clickable node (or a duplicate focus on the icon) and cannot report on/off. The
checked state is only drawn.

Fix: mark the circles `importantForAccessibility="no"`, give each column a
`contentDescription` from its label and a `stateDescription` (“On”/“Off”) updated in
`bindV6Toggle`, or replace the column with an actual `IosSwitch`.

### P1-8 · Eight TextViews act as buttons without a button role
`res/layout/fragment_home_glass_v6.xml:56,115,177,195,278,431,449,467`

`glass_v6_edit`, `glass_v6_open`, `glass_v6_checked_on`, `glass_v6_detected_apps`,
`glass_v6_check_now`, `glass_v6_backup`, `glass_v6_restart`, `glass_v6_get_apk` are clickable
TextViews. TalkBack reads them as plain text; there is no `android:background` ripple/state on most
of them, so there is also no visual pressed feedback.

Fix: give them `android:accessibilityTraversalBefore`-independent button semantics via an
`AccessibilityDelegate` (`info.setClassName("android.widget.Button")`) or convert to
`MaterialButton`; add a ripple/`stateListAnimator` (or `GlassPress.attach`).

### P1-9 · Light palette leaves error/glass tokens on their dark values
`res/values/themes_palettes.xml` (all 16 `ThemeOverlay.IE.Palette.*Light` styles)

Cross-referencing the `ie*` attrs used by layouts + Java against the light overlays shows
`ieOnError`, `ieTertiary`, `ieOnTertiary`, `ieTertiaryContainer`, `ieOnTertiaryContainer`,
`ieGlassRim`, `ieGlassSpecular`, `ieGlassSheen` and `ieGlassEffects` are never overridden. They fall
back to the dark base theme. Concretely:

- `GlassNavPill.java:254` badge background is `ieError`; the text is `colorOnError` → `ieOnError`.
  The light palette sets `ieError` to `#99403A` (`colors_palettes.xml:589`) but `ieOnError` stays
  `#2A0603` (`values/colors.xml:48`): **2.80:1** contrast (dark mode is 6.68:1).
- `ieGlassRim/#17FFFFFF`, `ieGlassSpecular/#00FFFFFF` and `ieGlassSheen/#00FFFFFF` are white
  overlays: the glass rim/sheen disappears on light surfaces.

Fix: add the missing items to every `*Light` overlay (regenerate with
`tools/gen_appearance_palettes.py`), and pick a readable `on_error` for each light error colour.

### P1-10 · Toasts use the system night mode instead of the app theme
`utils/toast/IeToast.java:66-70`

```java
boolean dark = (uiMode & UI_MODE_NIGHT_MASK) == UI_MODE_NIGHT_YES;
int bg = dark ? 0xF21C1C1E : 0xF7FFFFFF;
```

The companion lets the user pick System/Light/Dark independently of the system (`Appearance.themeMode`).
With “Dark” selected on a light system (or the reverse) the toast is the wrong colour, and it uses
hardcoded hexes instead of the palette tokens. The fade/slide is also started before `toast.show()`
attaches the view (`:119-122`), so on some devices the animation never runs and the toast can stay at
alpha 0 for its first frames.

Fix: use `Appearance.isNight(ctx)` and `ie*` colours; call `toast.show()` first, then start the
animation (or drop the animation).

---

# P2 — polish

## Design tokens / hardcoded values

**P2-1 · 626 dp/sp literals in layouts vs 108 `@dimen` references.**
`app/src/main/res/layout/*.xml`. `dimens_glass.xml` is declared as the single source (“never
duplicate them as literals”, `dimens_glass.xml:2-5`) but only the newest `fragment_home_glass_v6.xml`
really uses it; `fragment_home.xml`, `fragment_help.xml`, `activity_theme_customizer.xml`,
`activity_location_picker.xml` etc. are almost entirely literal (`16dp` ×71, `12dp` ×51,
`20dp` ×47, `8dp` ×39 across the app). Fix: add a spacing scale (`space_2/4/8/12/16/20/24`) and
replace literals incrementally, starting with the repeated 16/20 gutters.

**P2-2 · `AppearanceActivity` builds its whole UI with 146 `dp(n)` literals.**
`ui/glass/AppearanceActivity.java:193-1151` (e.g. `:349-350`, `:416-417`, `:533`, `:635`, `:980`,
`:1072`). The page that customises the design is the least tokenised screen. Fix: read
`R.dimen.*` (many values already exist in `dimens_glass.xml`).

**P2-3 · 157 inline accent hex strings in `FeaturesFragment`, two greens for one meaning.**
`fragments/FeaturesFragment.java` (`#5E5CE6` ×44, `#FF9F0A` ×32, `#30D158` ×22, `#64D2FF` ×13,
`#32D74B` ×13, `#FF453A` ×10, `#0A84FF` ×9, `#FF375F` ×7, `#FFD60A` ×3, `#BF5AF2` ×2, `#8E8E93` ×2).
`#30D158` and `#32D74B` are visually the same green used interchangeably. Fix: 11 semantic
`@color` entries (or one array), collapse the greens, and reference them from code.

**P2-4 · `HomeFragment` duplicates the same accent palette as ints.**
`fragments/HomeFragment.java:142-159` (`0xFF5E5CE6`, `0xFFFF9F0A`, …) and a stray indigo fallback
`:1831` (`0xFF5856D6`, not the brand `#FF5F45`). Fix: share the colour tokens with P2-3.

**P2-5 · Custom widgets hardcode their geometry.**
`ui/glass/IosSwitch.java:39` (`TRACK_W=51, TRACK_H=31, KNOB=27, INSET=2`), `utils/ui/NewBadge.java:63,69,71,73,77`
(`12/4/6/2` dp paddings). Fix: dimens resources.

**P2-6 · Motion durations/curves are inline literals, not resources.**
`ui/glass/Motion.java:16-27` (curves), `TabReveal.java:159` (900), `GlassSheet.java:219,252` (550),
`GlassSegmentedControl.java:182,239` (300/450), `GlassPress.java:57,68` (180),
`AppearanceActivity.java:125,135,145` (340/220/200), `FeaturesFragment.java:1919,2015,3950,3953,3960,4091`,
`HelpFragment.java:206,299,313`, `CompanionEntrance.java:25` (1080). Fix: `res/values/integers.xml` read through `Motion`.

**P2-7 · Two toast implementations with hardcoded dark colours.**
`utils/toast/IeToast.java:68-71,79-80,102` and `utils/toast/CustomToast.java:92,99,115`
(`0xFF0E0E10`, `0xFFF5F5F7`, `0xFFFF5F45`). `CustomToast.showCustomToast` just delegates to
`IeToast` (`CustomToast.java:42-48`) while the health banner draws its own. Fix: one toast, palette tokens.

## Consistency

**P2-8 · Six different card corner radii.**
`fragment_home.xml:100` 18dp · `item_theme_preset.xml:8` 20dp · `contributor_card.xml:9` 22dp ·
`activity_location_picker.xml:113` 24dp · `activity_location_picker.xml:47` 28dp ·
`activity_location_picker.xml:151` 30dp. The default `Widget.IE.Card` style is 18dp
(`values/styles.xml:294-296`) while `dimens_glass.xml:8` says the glass card is 28dp. Fix: pick 2–3
semantic radii (card / sheet / pill) and use them everywhere.

**P2-9 · Back button sizes and header heights differ per screen.**
40dp `activity_appearance.xml:21`, 44dp `activity_theme_customizer.xml:254`, 48dp
`activity_update_manager.xml:186`, 48dp `fragment_features.xml:29`, 40dp
`activity_location_picker.xml:59`. Headers: 60dp `activity_appearance.xml:17`, 56dp
`activity_theme_customizer.xml:247`, 48dp min `fragment_features.xml:20`. Fix: one
`@dimen/icon_button` + one header height.

**P2-10 · Screen gutters disagree (16 / 20 / 28dp).**
20dp: `fragment_home.xml:22-24`, `fragment_features.xml:22-24,143`, `fragment_logging.xml:15-17`.
16dp: `fragment_help.xml:16-18`, `activity_appearance.xml:53-55`, `activity_theme_customizer.xml:26-28`,
`activity_update_manager.xml:22-24`. 28dp effective: the Features title is at
`header_layout paddingStart 20 + tv_header_title marginStart 8`
(`fragment_features.xml:22,54`; margin re-applied at `FeaturesFragment.java:1980-1983`) while its
list is at 20dp. Fix: one gutter constant, and align the Features title at 20dp.

**P2-11 · Icon sizes are ad-hoc.**
Chevrons 18dp (`dimens_glass.xml:141`), 20dp (`item_feature.xml:100`), 21dp
(`dimens_glass.xml:142`), 24dp (`fragment_help.xml:208,275`, `activity_theme_customizer.xml:120,171`).
Home row icons 18dp (`fragment_home.xml:848`), 20dp (`:730,784`), 30dp (`:842`), 36/56 header.
Shortcut separator inset is 60dp (`HomeFragment.java:1336`) but in Glass the title starts at
16 + 36 + 14 = 66dp, so the divider is 6dp off (Material 16+30+14 = 60 is correct). Fix: size tokens,
and derive the divider inset from the actual icon box.

**P2-12 · v6 pill buttons have different heights and top-aligned labels.**
`fragment_home_glass_v6.xml:56-70` (`glass_v6_edit`, `minHeight=48dp`, no gravity),
`:278-292` (`glass_v6_check_now`), vs `:115-128` (`glass_v6_open`, no minHeight → 39dp). A TextView
with `minHeight` and no `gravity` draws its text at the top, so Edit/Check now look off-centre
relative to Open. Fix: `android:gravity="center"` and one pill height token.

**P2-13 · Decimal dimension literals.**
`item_theme_preset.xml:7,9,16,22` (`6.0dp`, `0.0dp`, `12.0dp`, `40.0dp`) and `:23` `8.0dp`. Sloppy
formatting of otherwise plain values. Fix: `6dp`, `0dp`, `12dp`, `40dp`.

## Dead / duplicate resources and code

**P2-14 · 26 unreferenced drawables, including exact duplicates.**
Script over all res + Java references: `bg_chip_error`, `bg_chip_installed`, `bg_chip_warn`,
`bg_home_hero`, `bg_home_hero_strip`, `bg_home_logo_tile`, `bg_mesh`, `ic_features`,
`ic_launcher_background`, `ic_launcher_foreground`, `ic_logo_lsposed`, `ic_splash_mark`,
`ic_ui_app_window`, `ic_ui_arrow_down`, `ic_ui_github`, `ic_ui_hash_counts`, `ic_ui_home_back`,
`ic_ui_lock`, `ic_ui_map_pin`, `ic_ui_plus`, `ic_ui_share`, `ic_ui_trash`, `ic_ui_x_circle_fill`,
`nav_selector`, `nav_selector_help`, `nav_selector_home`. Byte-identical pairs:
`ic_ui_delete == ic_ui_trash`, `ic_ui_features == ic_ui_tune`, `ic_ui_check == ic_ui_save`
(the “save” icon is literally a checkmark). The launcher foreground/background vectors are
shadowed by the mipmap/adaptive-icon versions (`mipmap-anydpi-v26/ic_launcher.xml:3-4`). Fix: delete
the unused ones and keep one name per glyph.

**P2-15 · Dead dimens and a dead dashboard title.**
13 unused `dimens_glass.xml` entries (the whole KPI panel set plus `glass_segmented_margin_bottom`,
lines 45-79): `glass_kpi_label_icon_size`, `glass_kpi_label_icon_gap`, `glass_kpi_entrance_offset`,
`glass_kpi_panel_padding_top/bottom`, `glass_kpi_panel_num/delta/link_margin_top`,
`glass_kpi_panel_label/num/delta/link_text_size`, `glass_segmented_margin_bottom`.
`fragment_home.xml:84-92` (`home_dashboard_title`) is `gone`, never referenced in Java, and is the
only user of `glass_dashboard_title_text_size` (`dimens_glass.xml:16`) and
`@string/home_dashboard_title`. Fix: delete.

**P2-16 · `FeatureItem.textColor` is written but never read.**
Writes at `FeaturesFragment.java:1479,2337,3757`; the only reference afterwards is a comment
(`:763-767`) saying the accent title colours are no longer applied. Fix: remove the field and writes,
or use it.

**P2-17 · Dead field `nightMode`.**
`ui/glass/BackdropBlurLayout.java:83,128-130` is assigned from the resource config and never read
(and would disagree with `Appearance.isNight` anyway). Fix: delete.

**P2-18 · Two toast systems.**
`IeToast` and `CustomToast` (which wraps `IeToast` for the simple case and reimplements a banner for
the health summary). Fix: fold the banner into `IeToast`.

**P2-19 · Copy-pasted layout blocks.**
`fragment_home_glass_v6.xml:310-419` (four identical toggle columns), `dialog_advanced_color_picker.xml:70-143`
(three identical R/G/B rows), `contributor_card.xml:71-113` (three social buttons). Fix: `<include>` with
different ids or build once in code.

**P2-20 · The whole legacy Home dashboard is inflated and bound while hidden in Glass.**
`HomeFragment.java:851-876` hides every child of `fragment_home` and adds the v6 dashboard; the
comment at `:846-848` confirms the hidden 66-id tree keeps its binds running. That is ~900 lines of
layout plus listeners on every Home creation. Fix: inflate one dashboard per style, or move the
shared bindings (status/version) into a small controller used by both.

## Accessibility

**P2-21 · Ten ImageViews without `contentDescription`.**
`fragment_home_glass_v6.xml:319,347,375,403` (real: inside clickable columns, see P1-7);
`fragment_help.xml:66,96,207,274` and `item_log_entry.xml:29` (decorative but only some are marked
`importantForAccessibility="no"`). Fix: mark decorative ones `no`, describe meaningful ones.

**P2-22 · Alpha slider has no label while the RGB sliders do.**
`dialog_advanced_color_picker.xml:155-162` has no `contentDescription`; `:85-92,110-117,135-142` have
`R`/`G`/`B`. Fix: add “Opacity” and a `%` state description.

**P2-23 · Two tappable text links have ~20dp touch targets.**
`fragment_home_glass_v6.xml:177-184` (`glass_v6_checked_on`) and `:195-204`
(`glass_v6_detected_apps`) are clickable TextViews with no `minHeight`/padding; their height is the
text line (~17–20dp). Fix: wrap in a 48dp touch target (`minHeight` + `gravity`).

**P2-24 · Java-built segmented control uses TextViews as buttons.**
`ui/glass/GlassSegmentedControl.java:100-111`: `TextView` + `setClickable(true)` + listener, no
button role and no `stateDescription`. Fix: expose `setClassName("android.widget.Button")` and
selected state, or use `MaterialButtonToggleGroup`.

## Text / truncation / RTL / i18n

**P2-25 · Weighted buttons capped at one line without ellipsize.**
`activity_update_manager.xml:134-135,147-148` (`update_primary`/`update_secondary`,
`maxLines="1"`, no `ellipsize`, `0dp`/weight). Long translations clip mid-word. Fix: `ellipsize="end"`
or let them wrap to 2 lines.

**P2-26 · Log level label cannot ellipsize.**
`item_log_entry.xml:43-44` (`maxLines="1"`, no `ellipsize`, 72dp minWidth pill). Currently the labels
are the untranslated English “ERROR/WARN/OK/INFO”, so it only bites once they are localised. Fix:
`ellipsize="end"` and move the labels to `@string`.

**P2-27 · v6 text in fixed-width weighted columns has no line limits.**
`fragment_home_glass_v6.xml:169-175` (`glass_v6_version_full` weight 1, no `maxLines`, next to the
`checked_on` chip), `:328-335,356-363,384-391,412-419` (toggle labels), `:430-478` (three pills
`0dp`+weight with `wrap_content` height but no `maxLines`/`ellipsize`). At large font scales or in
German these wrap unpredictably and the pill row becomes ragged. Fix: `maxLines`/`ellipsize` (or
`autoSizeTextType`) on each.

**P2-28 · Physical left/right margins in Java.**
`AppearanceActivity.java:1061` (`badgeLp.rightMargin` while the badge gravity is `END` → wrong corner
in RTL), `GlassSegmentedControl.java:84-85` (`thumbLp.leftMargin/rightMargin`). Fix:
`setMarginEnd` / `MarginLayoutParamsCompat`.

**P2-29 · Locale-sensitive hex formatting and hardcoded channel letters.**
`ThemeCustomizerActivity.java:255-258` and `AdvancedColorPickerDialog.java:178` use
`String.format` without `Locale.ROOT`; in locales with non-Latin digits the hex field becomes
unparseable. `strings.xml:245` (`theme_rgba_format`) is `R %1$d  G %2$d  B %3$d  A %4$d` with double
spaces and untranslated letters. Fix: `String.format(Locale.ROOT, …)` and a proper format string.

**P2-30 · Hex field ambiguity.**
`AdvancedColorPickerDialog.java:71,145-147` accepts 8 digits as `#AARRGGBB` while the hint
(`dialog_advanced_color_picker.xml:44`) says `#RRGGBB`; a user typing CSS-style `#RRGGBBAA` silently
gets the wrong colour. Fix: state the accepted format(s) in the hint or parse AA last.

## Theme

**P2-31 · Ripple is white-only, invisible on light surfaces.**
`res/color/ie_ripple.xml:3` (`#1FFFFFFF`) is the ripple for `bg_glass_circle`
(`drawable/bg_glass_circle.xml:2`) and three button styles (`styles.xml:299,355,369`). In light mode a
12%-white ripple on near-white is imperceptible. Fix: a state-aware selector, e.g.
`?attr/colorOnSurface` at ~10% alpha.

**P2-32 · Sticker artwork bakes iOS accent colours.**
`res/drawable/sticker_cat_*.xml` and `sticker_search_empty.xml`/`sticker_ghost_empty.xml` hardcode
`#5E5CE6`, `#FF375F`, `#FF9F0A`, `#BF5AF2`, `#FFFFFF`, … so the illustrations keep one palette no
matter which palette the user picks (and white glyphs vanish on light surfaces). Fix: tint the
vector layers from theme attributes, or provide a light/dark variant.

**P2-33 · Baked channel colours in the picker.**
`dialog_advanced_color_picker.xml:91-92,116-117,141-142` (`#FF453A`, `#30D158`, `#0A84FF`). These are
iOS system colours, not palette tokens; they ignore the user's palette and the light/dark variants.
Fix: semantic `@color/ie_channel_*` or derive from the current colour.

**P2-34 · The “light Instagram card” becomes a dark card in light mode.**
`fragment_home_glass_v6.xml:79,98,137,173,182,191,202` use `glass_v6_card_light` (= `ieOnSurface`)
as the card fill and `ieSurface` for its text. In dark mode that is a white card with black text;
in light mode it inverts to a near-black card with white text, contradicting the comment at `:72`
(“Instagram card (white)”). Fix: use fixed inverse tokens (`ieSurface` card + `ieOnSurface` text) or
accept and document the inversion.

**P2-35 · Nav pill max width: a dead XML attribute and a hidden 440dp cap.**
`activity_main.xml:165` sets `android:maxWidth="480dp"` on the `GlassNavPill`, but `maxWidth` is a
TextView attribute and `GlassNavPill` is a custom `ViewGroup`, so it is ignored. The real cap is
`Motion.dp(this, 440)` applied as side margins in `MainActivity.applyChromeInsets`
(`MainActivity.java:989-995`). Two values, one dead, neither in a resource. Fix: one dimen, applied
in the view's `onMeasure`.

## Motion / jank

**P2-36 · Spring/easing math is implemented twice.**
`ui/glass/Motion.java:57-65` and `ui/glass/HyperSpringIcons.java:112-129` both implement the same
damped-spring (and `rubber`/`bump`) formulas with slightly different clamping. Fix: one shared helper.

**P2-37 · Typefaces are recreated on every bind.**
`ui/glass/Fonts.java:15-21` calls `ResourcesCompat.getFont` + `Typeface.create` with no cache; used in
RecyclerView binds (`FeaturesFragment.java:771,775,778,784`), `GlassSheet.java:100,144,160`,
`GlassSegmentedControl.java:141`. Fix: cache per (font, weight).

**P2-38 · `NewBadge` allocates a `Paint` in both `getSize` and `draw`.**
`utils/ui/NewBadge.java:52-58,62-78` (also no `fm` output, so the pill's extra 4dp height can overlap
the line above/below on tight line spacing). Fix: reuse a single `Paint`, set `fm` in `getSize`.

**P2-39 · `IosSwitch` allocates a shader and resets a shadow every frame while pressed.**
`ui/glass/IosSwitch.java:289-305`: `new LinearGradient(...)` inside `onDraw` whenever `press > 0.02`,
plus `setShadowLayer` per frame. Fix: build the shader once when the rect changes, or drop it.

**P2-40 · Avatars are decoded at full size.**
`utils/ui/AvatarLoader.java:63-74` uses `BitmapFactory.decodeStream` with no `inSampleSize`, then stores them in a 6 MB cache for 56dp views. Fix: bounds-decode + downsample to the target size.

**P2-41 · Search rebuilds every category on each keystroke.**
`FeaturesFragment.java:386-392,2074-2104`: every character calls `cat.builder.build()` for all
categories and `showMenu` → `notifyDataSetChanged`. Fix: debounce ~150ms and/or build the search
index once.

**P2-42 · Full-list refreshes instead of diffing.**
`notifyDataSetChanged` at `FeaturesFragment.java:566,1851,2038`, `LoggingFragment.java:1009`,
`ThemeCustomizerActivity.java:139-140,149-150,332-333,343-344`. `AppearanceActivity.applyAppearance`
also rebuilds the entire page (`AppearanceActivity.java:154-158,74-151`) and then animates every check
circle and swatch (`:119-146`). Fix: `DiffUtil`, and animate only the changed row.

**P2-43 · Long durations / over-eager frame loops.**
`TabReveal.java:159` (900ms page transition), `GlassSheet.java:219,252` (550ms in and out),
`HyperSpringIcons.java:25` (1400ms icon gesture) and its self-schedule every 8ms
(`:66,266`), `CompanionEntrance.java:25` (1080ms). Fix: shorten to the Material 300–400ms range and
schedule on the next frame, not every 8ms.

**P2-44 · Wavy loader uses a hardware layer and animates while hidden.**
`ui/glass/WavyProgressView.java:72` (`LAYER_TYPE_HARDWARE` for a simple stroked path) and
`:85-98` starts the animator on attach without checking visibility. Fix: no hardware layer; start/stop
with visibility.

## Code quality / formatting

**P2-45 · Malformed nested Javadoc.**
`HomeFragment.java:838-850`: an unterminated `/**` at `:838` swallows the following `//` comment and
the second `/**` at `:845`; the method's Javadoc is only valid by accident of the closing `*/`.

**P2-46 · Mixed comment languages.**
Spanish comments in an English codebase: `TabReveal.java:134-235` (“La página nueva…”, “Fuerza de la
ola…”), `BackdropBlurLayout.java` and others. Fix: one language (English) for consistency.

**P2-47 · Negative-margin alignment hacks.**
`fragment_help.xml:514` (`-12dp` on `source_button`), `activity_theme_customizer.xml:140-141`
(`-6dp` to cancel the preset card margin), `fragment_home.xml:876-877,903-904` (`-20dp` to bleed the
carousels). Each silently breaks if the parent padding changes. Fix: use proper container padding or
`clipToPadding=false` with a matching inset.

**P2-48 · Misindented XML.**
`fragment_features.xml:55` (extra spaces before `android:accessibilityHeading`),
`fragment_logging.xml:125-163` (the four toolbar buttons are indented one level deeper than their
parent). Cosmetic, but it makes the layouts read like generated output.

---

# Suggested order

1. P1-1/P1-2 (status-bar icons in Light), P1-3 (hue order), P1-5 (tile chevron).
2. P1-6/P1-7/P1-8 (labels/roles), P1-9 (light error token), P1-4 (picker a11y), P1-10 (toast palette).
3. P2-8/P2-9/P2-10/P2-11/P2-12 (one radius, one gutter, one icon scale, one back button).
4. P2-1/P2-2/P2-3/P2-5/P2-6 (tokenise layouts, `AppearanceActivity`, accents, widget geometry, motion).
5. P2-37…P2-44 (bind-time allocations, debounce, durations).
6. Resource sweep P2-14/P2-15/P2-18/P2-19 and formatting P2-45…P2-48 last.
