# Companion app Android UI / accessibility hunt

Branch: `wip/atlas-9174-verify` · read-only audit · no source files modified.

Scope: the companion app UI (`MainActivity`, `fragments/`, `ui/glass/`, `ui/theme/`,
`utils/dialog/` as reached from companion flows) and `app/src/main/res/layout/`. Views only.
The in-Instagram menu (`mods/`) is out of scope per project rules.

Method: read the Views/XML UI code against the Android accessibility contracts (accessible
name, role, state, focus order, touch target, text scaling, RTL, contrast), then cross-checked
every candidate against the two existing audits so nothing is re-litigated:
`docs/audit/companion-resources-a11y.md` and `docs/audit/companion-ui-slop.md`. Items already
reported there are listed at the end as skipped, with the reason.

## Counts

| Severity | New findings |
|---|---|
| P1 (accessibility blocker) | 2 |
| P2 (significant friction / wrong semantics) | 5 |
| P3 (polish) | 5 |

---

## P1

### P1-1 · Appearance toggles are unlabeled switches
`ui/glass/AppearanceActivity.java:437-442` (inside `toggleRow`, `:407-444`); used for dark mode
(`:229`), dynamic color (`:201`), glass effects (`:209`), motion (`:243`), layout (`:268`) and
header style (`:279`).

```java
IosSwitch toggle = new IosSwitch(ctx);
toggle.setChecked(checked);
toggle.setEnabled(enabled);
...
row.addView(toggle);
```

The row is not clickable and the title/subtitle `TextView`s are not focusable, so the switch is
the only accessibility node in the row. It has no `contentDescription` and no text, so TalkBack
announces only “Switch, off / on” with no indication of what it controls. A blind user cannot
tell dark mode from reduce-motion from glass effects.

Why it matters: these are the primary appearance settings; the control is operable but
meaningless without a name.

Fix: `toggle.setContentDescription(title);` (and keep the checked state, which the switch
already exposes), or reuse the single-node pattern from
`HomeFragment.buildShortcutRow` (`HomeFragment.java:1425-1437`): hide the switch from
accessibility, make the whole row the switch node with `setCheckable/setChecked`.

### P1-2 · Shortcut-picker switches are unlabeled
`fragments/HomeFragment.java:1522-1539` (`showEditShortcutsDialog`).

```java
IosSwitch sw = new IosSwitch(ctx);
sw.setChecked(checked[i]);
...
row.addView(label);
row.addView(sw);
```

Same contract as P1-1: the label `TextView` is not focusable and the switch carries no name, so
TalkBack reads “Switch, off” for every row of the pinned-shortcut list.

Fix: `sw.setContentDescription(ctx.getString(CATALOG.get(i).labelRes));` (or make the 52dp row
the single switch node, as in `buildShortcutRow`).

---

## P2

### P2-1 · Feature rows expose two focusable nodes for one setting
`fragments/FeaturesFragment.java:944-953, 974-979` + `res/layout/item_feature.xml:8-9, 90-96`.

`item_feature.xml` makes `card_view` `clickable=true focusable=true`, and `sw_toggle`
(`IosSwitch`) is focusable too. The code then sets `itemView.setOnClickListener(v ->
swToggle.toggle())` and gives the switch a `contentDescription` (“Title, on/off”). TalkBack stops
twice per row: first the card (“Title, subtitle, double tap to activate”), then the switch
(“Title, on, switch”). Activating either changes the same pref.

Why it matters: doubles the swipe count through the whole Features list and makes it unclear
which node is authoritative, especially for master switches and staged changes.

Fix: keep one node. Either set `itemHolder.itemView.setImportantForAccessibility(NO)` and let the
switch be the control, or set `swToggle.setImportantForAccessibility(NO)` and attach the
checkable/checked state to the card via an `AccessibilityDelegate` (the pattern already used in
`HomeFragment.java:1430-1437`).

### P2-2 · Theme section chevrons are separate nodes with action labels but no action
`res/layout/activity_theme_customizer.xml:118-126` and `:169-177`;
`ui/theme/ThemeCustomizerActivity.java:204-208`.

The header row is the real clickable control, but the 32dp `ImageView` beside it has
`contentDescription="Collapse section"` (updated to “Expand section” at `:207`) and no click
listener. TalkBack focuses it and announces an action that cannot be performed.

Why it matters: a blind user hears “Collapse section” twice (header + icon) and the second one
does nothing.

Fix: `android:importantForAccessibility="no"` on both icons, and put the state on the header
with `ViewCompat.setStateDescription(header, expanded ? "Expanded" : "Collapsed")` (or
`info.setExpanded`). If the icon should stay a target, make it 48dp and give it the click
listener.

### P2-3 · Log entry copy is long-press only and unannounced
`fragments/LoggingFragment.java:1086-1096`.

```java
holder.itemView.setOnLongClickListener(copyEntry);
holder.text.setOnLongClickListener(copyEntry);
holder.pill.setOnLongClickListener(copyEntry);
```

There is no visible affordance, no `contentDescription` and no custom accessibility action.
TalkBack can only reach it through “double-tap and hold”, which is not discoverable, and the
row never says that copying exists.

Why it matters: copying a log line is the main reason to long-press a log; a TalkBack user has
no way to know it is there.

Fix: add a custom action in `onInitializeAccessibilityNodeInfo`:
`info.addAction(new AccessibilityAction(R.id.action_copy_log, getString(R.string.logs_copy)))`
and handle it in `performAccessibilityAction`, plus a visible copy icon in the row header.

### P2-4 · Radio rows do not expose radio/checked semantics
`ui/glass/AppearanceActivity.java:340-401` (`radioRow`), used for style (`:175`) and color mode
(`:179`).

`row` is a clickable `LinearLayout` with `contentDescription = title + (selected ? ", Selected" :
"")`. It never sets `isCheckable`/`isChecked`, and the class stays `LinearLayout`. TalkBack
therefore cannot report the group as a radio set or say “selected” as a state; the suffix is
just part of the name and goes stale until the screen is rebuilt.

Fix: `info.setClassName("android.widget.RadioButton"); info.setCheckable(true);
info.setChecked(selected);` in an `AccessibilityDelegate`, and wrap the rows in a container with
`CollectionInfo` (or use a real `RadioGroup`/`MaterialRadioButton`).

### P2-5 · `onPrimary` still chosen by brightness at another call site
`ui/glass/AppearanceActivity.java:762-765`.

```java
int lum = (299 * Color.red(primary) + 587 * Color.green(primary) + 114 * Color.blue(primary)) / 1000;
onPrimary = lum > 140 ? Color.BLACK : Color.WHITE;
```

This is the same BT.601-brightness heuristic that
`companion-resources-a11y.md` P1-4 flagged in `ui/glass/Appearance.java:512,516`, repeated here
for the palette-swatch check mark. A mid-tone primary (e.g. `#0A84FF`, brightness ≈ 111) gets
white at ≈ 3.2:1 where black would be ≈ 6.5:1.

Fix: use `utils/ui/Contrast.ratio(...)` and pick the better of black/white, as P1-4 suggests.

---

## P3

### P3-1 · FAQ header uses absolute padding instead of relative padding
`fragments/HelpFragment.java:238`.

```java
header.setPadding(gutter, pad, glassFaq ? dp(18) : dp(12), pad);
```

In RTL the 18dp gutter stays on the physical left (the end) and the 12/18dp side lands on the
start, so the question text is misaligned by 6dp in Glass mode.

Fix: `header.setPaddingRelative(gutter, pad, glassFaq ? dp(18) : dp(12), pad);`

### P3-2 · Fixed-height compact titles clip at large font scale
`res/layout/activity_main.xml:37-48` (`toolbar_title_name`, `44dp`);
`res/layout/activity_theme_customizer.xml:223-233` (`theme_compact_title`, `56dp`).

Both are `maxLines="1"` TextViews with a hard `layout_height`, so at 200% font scale the single
line is taller than the view and is clipped vertically. They are marked
`importantForAccessibility="no"`, so TalkBack is unaffected, but large-font users still see a
chopped title.

Fix: `layout_height="wrap_content"` with `minHeight` (44dp/56dp) and
`android:gravity="bottom|center_vertical"`, or `autoSizeTextType`.

### P3-3 · Palette swatch selection lives only in the content description
`ui/glass/AppearanceActivity.java:780-782`.

```java
item.setContentDescription(getString(palette.label) + (isSelected ? ", " + getString(R.string.appearance_selected) : ""));
```

The 64dp swatch is clickable but never `setSelected`/`setChecked`, so services cannot query the
selection and it is only re-announced when the description is rebuilt.

Fix: `item.setSelected(isSelected)` and `info.setCheckable(true); info.setChecked(isSelected)` in
a delegate (the theme preset cards already do `holder.card.setSelected(selected)` at
`ThemeCustomizerActivity.java:394`).

### P3-4 · Instagram hero logo is a non-actionable image node
`res/layout/fragment_home.xml:122-128`.

The `ImageView` has `contentDescription="@string/instagram_logo"` but no click handler, and the
adjacent text already names Instagram and the version. TalkBack stops on it and announces a
label that adds nothing.

Fix: `android:importantForAccessibility="no"` (it is decorative next to the status text).

### P3-5 · Sheet root is clickable with no action
`ui/glass/GlassSheet.java:78`.

`content.setClickable(true)` is used to swallow outside touches, but it turns the sheet root into
a clickable accessibility node with no listener, no label and no action. Depending on TalkBack's
label-from-children heuristic the whole sheet can be announced as one “double tap to activate”
node that does nothing.

Fix: keep the touch-swallowing with `content.setOnTouchListener((v, e) -> true)` (returning true
for the sheet area) instead of `setClickable(true)`, or override
`onInitializeAccessibilityNodeInfo` to clear the clickable flag.

---

## Skipped as already covered

These were found again but are already in the existing audits, so they are not counted here:

- Alpha `SeekBar` missing `contentDescription` (`dialog_advanced_color_picker.xml:155-162`) —
  `companion-ui-slop.md` P2-22.
- `AdvancedColorPickerView` is touch-only / no accessibility actions
  (`ui/theme/AdvancedColorPickerView.java:122-144`) — `companion-ui-slop.md` P1-4.
- `GlassSegmentedControl` uses TextViews as buttons with no role/state
  (`GlassSegmentedControl.java:98-115`) — `companion-ui-slop.md` P2-24.
- `AppearanceActivity.java:1061` `rightMargin` in RTL and `GlassSegmentedControl.java:84-85` —
  `companion-ui-slop.md` P2-28.
- Light-palette contrast, touch targets below 48dp, `instagram_info` token as a label,
  `onPrimary` in `Appearance.java:512,516`, canvas text using dp not sp, 10sp log text,
  decorative v6 toggle icons and symbol glyphs as text —
  `companion-resources-a11y.md` P1-1…P1-4, P2-A1…P2-A4.

## Checked and clean

- `IosSwitch` (glass branch) enforces a 48dp minimum touch height
  (`IosSwitch.java:101-107,140`) and reports `android.widget.Switch` with the real checked state
  (`:255-258`).
- `GlassNavPill` implements a full `AccessibilityNodeProvider` with collection info and
  click/focus actions (`GlassNavPill.java:1115-1204`).
- The v6 dashboard toggles now have `contentDescription` and `stateDescription`
  (`HomeFragment.java:943-944,1132-1136`), and the dashboard TextViews are exposed as buttons
  (`markAsButton`, `:1138-1148`).
- Layout XML uses `start`/`end` (and `marginStart`) throughout; no physical left/right attributes
  remain in `res/layout`.
- Hidden tabs use Fragment `hide()`/`show()` (`MainActivity.java:449-456`), so hidden fragments
  do not stay in the accessibility tree.
- `WavyProgressView` is marked `IMPORTANT_FOR_ACCESSIBILITY_NO`
  (`WavyProgressView.java:70`) and is purely an indeterminate decoration.
