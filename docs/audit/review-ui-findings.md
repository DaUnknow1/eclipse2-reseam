# Independent review of the companion UI audits

Reviewed reports: `docs/audit/companion-ui-slop.md`, `docs/audit/companion-resources-a11y.md`.
Scope: every P1 finding, plus P2 findings that recommend removal or redesign. Each claim was
re-checked against the current tree (branch `wip/atlas-9174-verify`); the audit snapshot was older
than HEAD, so several P1s describe code that has since been fixed.

Verdicts: **ACCEPT** = claim holds as written · **PARTIAL** = part of the claim holds, part is stale
· **REJECT** = stale, overstated, or the suggested change would harm the design if applied blindly.

## companion-ui-slop.md

| Finding | Verdict | Evidence | Note |
|---|---|---|---|
| P1-1 forced white status-bar icons on Home | REJECT | `MainActivity.java:267,1039` | Stale: the `darkTop` override is gone; both call sites now use `Appearance.applySystemBars()` (`Appearance.java:142-149`), which picks light/dark from `isNight`. |
| P1-2 white status-bar icons on secondary screens | REJECT | `ThemeCustomizerActivity.java:89`, `UpdateManagerActivity.java:55`, `LocationPickerActivity.java:111`, `VideoFramePickerActivity.java:116` | Stale: all four activities now call `applySystemBars()`. The static `windowLightStatusBar=false` is overridden at runtime. |
| P1-3 hue strip shows wrong colours | REJECT | `AdvancedColorPickerView.java:99` | Stale: the array is now `{RED, YELLOW, GREEN, CYAN, BLUE, MAGENTA, RED}`, matching HSV order. |
| P1-4 picker unusable by TalkBack / loses vertical drags | PARTIAL | `AdvancedColorPickerView.java:130,150,152,160-163` | Drag interception (`requestDisallowInterceptTouchEvent`) and `performClick()` are now implemented. Still no accessibility actions, range info or class name, so TalkBack still cannot change the colour. |
| P1-5 tile chevron visible at 0×0 | REJECT | `FeaturesFragment.java:852-853`; `item_feature_tile.xml:99-104` | Stale: visibility is now gated on `itemHolder.rowContent != null`, and the tile layout has no `row_content` id (`tile_content` instead), so the tile chevron stays GONE as intended. |
| P1-6 unlabelled clear button | REJECT | `activity_location_picker.xml:95-98` | Stale: `contentDescription="@string/clear_search"` and 48dp (`@dimen/touch_target_min`) are in place. |
| P1-7 v6 toggles have no name/state | REJECT | `fragment_home_glass_v6.xml:323,352,381,410`; `HomeFragment.java:945-946,1135-1138` | Stale: the circles are `importantForAccessibility="no"`, the column gets the label as `contentDescription`, and `setStateDescription` reports On/Off. |
| P1-8 eight TextViews act as buttons without a role | REJECT | `HomeFragment.java:954-959` | Stale: `markAsButton()` is applied to all eight ids. (The ripple/state suggestion is still open, but that is polish, not the stated bug.) |
| P1-9 light palettes keep dark error/glass tokens | PARTIAL | `themes_palettes.xml:609,656,…` (all 16 `*Light` overlays) | `ieOnError` is now overridden in every light overlay. `ieGlassRim`/`ieGlassSpecular`/`ieGlassSheen` are still only set in the base theme (`themes.xml:124-125,143`), so the white glass overlays remain. |
| P1-10 toast follows system night mode | PARTIAL | `IeToast.java:68-75,129-132` | The companion now uses `Appearance.isNight()` and the animation starts after `toast.show()`. The hardcoded hex palette (`:76-79`) remains; that is tracked as P2-7. |

Verified P2 removal/redesign findings:

| Finding | Verdict | Evidence | Note |
|---|---|---|---|
| P2-12 v6 pills have different heights / top-aligned labels | ACCEPT | `fragment_home_glass_v6.xml:55-69` vs `:114-127` | `glass_v6_edit` has `minHeight` and no `gravity`; `glass_v6_open` has neither, so the heights and text anchoring differ. |
| P2-14 26 unreferenced drawables | ACCEPT | e.g. `bg_mesh`, `ic_features`, `ic_logo_lsposed`, `ic_ui_lock`, `ic_ui_plus`, `nav_selector_help`, `nav_selector_home`, `ic_ui_x_circle_fill` | Spot-checked all of these: zero references outside their own files. Safe to delete. |
| P2-15 dead dimens + dashboard title | ACCEPT | `fragment_home.xml:84-91` (`visibility="gone"`), no Java reference; `dimens_glass.xml:16` | `home_dashboard_title` is never referenced from code, so it and its text size/string are dead. |
| P2-16 `FeatureItem.textColor` written but never read | ACCEPT | `FeaturesFragment.java:1488,2346,3766` writes; `:773` only a comment | No read site exists. |
| P2-17 dead `nightMode` field | ACCEPT | `BackdropBlurLayout.java:83,128` | Assigned from resources, never read. |
| P2-20 legacy dashboard inflated while hidden | ACCEPT | `HomeFragment.java:854-879` | Every child of the old tree is hidden and the v6 layout is added on top; the comment confirms the hidden binds keep running. |
| P2-25 weighted buttons capped at one line without ellipsize | ACCEPT | `activity_update_manager.xml:134,147` | `maxLines="1"` with no `ellipsize` on `0dp`+weight buttons. |
| P2-31 white-only ripple invisible on light surfaces | ACCEPT | `res/color/ie_ripple.xml:3` (`#1FFFFFFF`) | Single white item; used by glass circle buttons and three styles. |
| P2-35 dead `maxWidth` + hidden 440dp cap | ACCEPT | `activity_main.xml:165` (`480dp` on `GlassNavPill`), `MainActivity.java:991` (`440`) | `maxWidth` is a TextView attribute and `GlassNavPill` is a ViewGroup, so it is ignored; the real cap is the 440dp margin math. |
| P2-45 malformed nested Javadoc | ACCEPT | `HomeFragment.java:841-853` | A `/**` at `:841` is never closed before the second `/**` at `:848`. |

## companion-resources-a11y.md

| Finding | Verdict | Evidence | Note |
|---|---|---|---|
| P1-1 light palettes fail AA for secondary text | REJECT | `colors_palettes.xml:545,569,713,737,755,779` | Stale: recomputed contrast is now 4.51–4.62:1 (amber 4.55, porcelain 4.54, midnight 4.54, forest 4.62) and primary/bg is ≥4.5 in the spot-checked palettes. The palettes were regenerated since the audit. |
| P1-2 touch targets below 48dp | REJECT | `fragment_home.xml:158-160,633-635`, `activity_appearance.xml:21-22`, `contributor_card.xml:72-74`, `activity_theme_customizer.xml:254-255`, `activity_location_picker.xml:95-96` | Stale: all now use `@dimen/touch_target_min` (48dp). `update_back` is a 48dp literal. |
| P1-3 TalkBack reads a resource token as the label | REJECT | `strings.xml:63` | Stale: the string is now `Instagram status details` and translatable. |
| P1-4 `onPrimary` picked by brightness, not contrast | REJECT | `Appearance.java:499-502,519,523` | Stale: `bestOn()` now compares `Contrast.ratio()` of white vs black and is used for both `ieOnPrimary` and `ieOnSecondary`. |

Verified P2 removal/redesign findings:

| Finding | Verdict | Evidence | Note |
|---|---|---|---|
| P2-C4 splash glyph white on primary | REJECT | `activity_main.xml:128` | Stale: the glyph is now tinted `?attr/ieOnPrimary`. |
| P2-C6 dead `ie_light_bars` bool | REJECT | `values/bools.xml` no longer exists; no reference | Stale: the bool was removed, and bar handling is now the shared `applySystemBars()`. |
| P2-S6 duplicate Hebrew translations | ACCEPT | `diff -rq values-he values-iw` → identical | Byte-identical directories; keep one. |
| P2-T1 13 unused styles | ACCEPT | `MenuDivider`, `MenuRow`, `SubmenuCard`, `ToolbarTitleTextAppearance`, `Widget.IE.Button.Capsule`, … all have zero `@style/` references | Spot-checked styles are unreferenced; safe to delete. |
| P2-M3 two unused anim resources | ACCEPT | `anim/ie_fade_in.xml`, `anim/ie_fade_out.xml` | Zero references outside the anim files. |

## Summary

- P1 findings: 14 reviewed → 0 accepted, 3 partial (ui P1-4, P1-9, P1-10), 11 rejected as stale.
- P2 removal/redesign findings: 15 reviewed → 13 accepted, 2 rejected (P2-C4, P2-C6, both stale).
- Rejected P1s: P1-1, P1-2, P1-3, P1-5, P1-6, P1-7, P1-8 (ui-slop) and P1-1…P1-4 (resources-a11y) —
  each describes code that has already been fixed in the current tree.
- The three partial P1s are the only ones still worth acting on: picker accessibility actions
  (P1-4), the remaining light-mode glass rim/sheen tokens (P1-9), and the toast palette tokens (P1-10).
