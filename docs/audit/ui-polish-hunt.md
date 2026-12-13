# Companion app UI polish hunt

Branch: `wip/atlas-9174-verify` · read-only audit · no source files modified.
Scope: `MainActivity`, `fragments/`, `ui/`, `ui/glass/`, `ui/theme/`, `utils/ui/`, `utils/toast/`,
`mods/location/LocationPickerActivity`, `res/layout/`, `res/drawable/`. Views only.

Method: read every layout and the Java that builds/binds the UI, then re-opened each cited
location to confirm it. Line numbers below were taken from the working tree at audit time.
This complements `docs/audit/companion-ui-slop.md`; items already listed there are not repeated
unless a different root cause was found. No device render was available, so every finding is
derived from source and layout math. The two font-scale findings (N2, N5) are computed from sp
line heights, not screenshots, and are marked as such.

## Counts

| Priority | Findings |
|---|---|
| P1 (visible/functional bug) | 1 |
| P2 (polish a user notices) | 6 |
| P3 (minor/cosmetic) | 4 |

Severity: P1 = a primary surface is visibly wrong; P2 = noticeable polish/consistency defect;
P3 = small detail that is still objectively inconsistent.

---

# P1

### N1 · Glass Home has no large-title tag, so the compact title and the scroll-edge effect never appear
`HomeFragment.java:868-869` · `MainActivity.java:1044,1055,1229-1234,1246-1251`

`setupGlassV6Dashboard` hides the legacy dashboard and clears the tag from its title:

```java
View oldTitle = root.findViewById(R.id.home_large_title);
if (oldTitle != null) oldTitle.setTag(null);
```

The adjacent comment says the v6 "Eclipse" title takes that role, but nothing ever sets the tag on
`glass_v6_title` (grep over `app/src/main` finds the id only in
`fragment_home_glass_v6.xml:45-52`). `MainActivity.onContentView` then resolves:

```java
View title = view.findViewWithTag("ie_large_title");   // null on Glass Home
...
sink = wireScroll(s, scroller != null ? title : null);
```

and both `syncChrome` and `onScroll` update the compact bar and the edge effect only inside
`if (largeTitle != null)` (`MainActivity.java:1229,1246`). Consequences on Glass Home:

- The compact top bar never fades in while scrolling (it is left at alpha 0).
- The scroll-edge blur/fade stays at progress 0 for the whole screen.
- The compact title falls back to `app_name` ("Eclipse 2") while the visible v6 title is
  "Eclipse" (`strings_home.xml:56`), so even the fallback text disagrees with the page.

Fix: after inflating the v6 layout, assign the tag to its title, e.g. in
`setupGlassV6Dashboard` (Glass only):
`v6Root.findViewById(R.id.glass_v6_title).setTag("ie_large_title");`

---

# P2

### N2 · Nav labels are drawn with no width limit, so they overlap at large font scale or in long locales
`GlassNavPill.java:286,402,1002-1038`

The label paint uses an sp size (`glass_nav_label_text_size` = 12sp, `dimens_glass.xml:65`), so it
grows with the accessibility font scale, while each cell is a fixed fraction of the bar
(`cellWidth()`, `:402`). `drawTabs` draws the whole label centred with
`canvas.drawText(label, 0, label.length(), centerX, baseline, textPaint)` (`:1038`) and never
measures, ellipsizes or clips it. In the solid dock the theme cell makes five cells
(`cellCount()`, `:397`), so each cell is only ~58dp on a 360dp screen. "Features" is already
~53dp at 12sp; a 1.1× font scale or the German "Funktionen" makes neighbouring labels collide,
and at the Android 14 maximum (2.0×) they overlap by roughly a cell.

Fix: measure each label and either ellipsize to `segment - 2*padding`
(`TextUtils.ellipsize(label, textPaint, max, END)`) or shrink `textPaint` per label until it fits
the cell. Also cap at the cell width in the 5-cell solid dock.

### N3 · Palette swatch selection ring is painted underneath the mosaic, so it is invisible
`AppearanceActivity.java:734,758,774`

The selection ring is a stroke on the item background:

```java
item.setBackground(clipBg);           // :734
...
item.addView(mosaic, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)); // :758
...
clipBg.setStroke(Math.max(1, dp(2)), primary);   // :774, when selected
```

The mosaic is a full-size child with opaque colour cells, and children draw after their parent's
background, so the 2dp ring is completely covered. Only the 24dp check circle remains as a
selection cue, which defeats the purpose of the ring (it was added so the selected swatch stays
visible on light and dark mosaics).

Fix: draw the ring on top - e.g. add a `View` overlay with a 2dp `GradientDrawable` stroke as the
last child of the item, or give the mosaic a 2dp inset so the background stroke is visible.

### N4 · Appearance toggle rows only react on the switch; the row itself has no click or ripple
`AppearanceActivity.java:410-449` (compare `radioRow`, `:343-404`)

`radioRow` sets a selectable background and a row click listener (`:350`, `:401`). `toggleRow`
does neither: it only pads the row and adds the `IosSwitch` at `:447`. Tapping the title or the
description does nothing and shows no pressed state, although the row looks identical to the
radio rows above it. (Home's shortcut rows already treat the whole row as the target -
`HomeFragment.buildShortcutRow` sets the row listener and makes the switch non-focusable.)

Fix: give the row `selectableItemBackground`, set `row.setOnClickListener(v -> toggle.toggle())`,
and mark the switch `importantForAccessibility=NO` + non-focusable so the row stays one node.

### N5 · Restart / Download action pills clip their two-line text at moderate font scales
`fragment_home.xml:474-485,538-549` (heights) · `:520-534,584-598` (text)

Both secondary pills are exactly `56dp` tall (`:476`, `:541`), while their text stack is
`LabelSmall` eyebrow + `TitleSmall` label. The label column is only ~92dp wide (160dp pill minus
padding, 36dp icon and 10dp gap), so "Restart Instagram" already wraps to two lines. At the
default scale the stack is ~16sp + 2×20sp = 56dp - exactly the pill height - and at 1.3× it is
~73dp. The pill has a fixed height, `clipChildren` is default true and the TextViews have no
`maxLines`/`ellipsize`, so the text is clipped top and bottom.

Fix: replace the fixed heights with `wrap_content` + `minHeight`, or keep 56dp and set
`maxLines=1` + `ellipsize=end` (or `autoSizeTextType`) on both TextViews.

### N6 · FAQ rows without an answer are still clickable/focusable and announced as "expand"
`HelpFragment.java:298-303`

```java
boolean hasAnswer = answer.length() > 0;
if (!hasAnswer) chevron.setVisibility(View.INVISIBLE);
header.setContentDescription(question + ". " + getString(R.string.help_faq_expand));
header.setOnClickListener(v -> {
    if (!hasAnswer) return;
```

The header keeps `clickable`/`focusable` from `:252-254`, carries an action word it cannot perform,
and shows a ripple on tap that does nothing. The chevron is only invisible, so the row still looks
expandable in TalkBack.

Fix: when `!hasAnswer`, call `header.setClickable(false)`, `header.setFocusable(false)` and set the
content description to the question alone (no "expand").

### N7 · Section labels sit on five different leading edges
`fragment_help.xml:40,109,135,297,358,433` · `activity_update_manager.xml:160` ·
`activity_theme_customizer.xml:107,158` · `AppearanceActivity.java:319` · `styles.xml:254-263`

Measured from the screen edge, the same `IeSectionLabel` style starts at:

- 32dp on Help and Update Manager: 16dp page gutter + 16dp label margin;
- 28dp on Home: 20dp gutter + 8dp `IeHomeSection` padding;
- 24dp on Appearance: 16dp gutter + 8dp label padding;
- 20dp on Theme Customizer: 16dp gutter + 4dp header padding - the same edge as the page title.

The cards they label all start at the page gutter (16/20dp), so no screen actually aligns the
label with its card, and the four screens disagree by up to 12dp. Fix: one inset token (for
example label padding 0 inside the gutter, or a shared `@dimen/section_label_inset`) applied by
every screen.

---

# P3

### N8 · The feature-row chevron is the only chevron in the app drawn at alpha 0.6
`item_feature.xml:103`

`iv_chevron` has `android:alpha="0.6"` on top of `?attr/ieOnSurfaceVariant`. Every other chevron
is full-alpha with the same muted tint (`fragment_help.xml:207-212`,
`item_theme_color_slot.xml:52-53`). On a dark surface the extra
0.6 makes the navigation affordance read as disabled. Fix: remove the alpha attribute.

### N9 · FAQ divider is 2dp right of the Glass question text
`HelpFragment.java:242,372`

In Glass the row gutter is `dp(18)` (`:242`) and the question starts there, but the hairline between FAQ rows uses `lp.setMarginStart(dp(20))` (`:372`). In Material both are 20dp, so the offset only exists in the Glass style.

Fix: pass the same gutter to the divider (or `dp(18)` in Glass).

### N10 · Tab-reveal ring's sweep gradient has three identical colours, so the spin is invisible
`TabReveal.java:281-282,301-302`

```java
int[] b = {accent, accent, accent};
sweep = new SweepGradient(cx, cy, new int[]{b[0], b[1], b[2], b[1], b[0]}, null);
...
spin.setRotate(180f * t, cx, cy);
sweep.setLocalMatrix(spin);
```

The gradient is uniform, so rotating it by 180° changes nothing; the "liquid edge" spin described
in the comment never shows. Fix: give the sweep real stops (e.g. accent, transparent, accent) or
drop the matrix/spin.

### N11 · Map pin tip floats ~15dp above the selected centre
`activity_location_picker.xml:21-29` · `drawable/ic_pin.xml:2`

The layout comment says "Pin whose tip marks the map center". The ImageView is 48dp with
`translationY="-24dp"`, but `ic_pin` is a 24dp vector and the ImageView's default `FIT_CENTER`
draws it 24dp centred, i.e. 12dp inside each edge. The pin's bottom point is at y=840 of the 960
viewport, so the tip is at 12dp + 21dp = 33dp from the view top; the view centre is 24dp, so the
tip is already 9dp below centre and the −24dp translation puts it 15dp above the map centre.

Fix: use `translationY="-9dp"` (or make the ImageView 24dp, align its bottom to the centre and
translate by −12dp).

---

# Note on the older audit

Re-checking `companion-ui-slop.md` against this tree, several of its items are already fixed and
should not be re-opened: status-bar icon appearance (`Appearance.applySystemBars`, `MainActivity:1039`),
the hue order and drag interception in the colour picker (`AdvancedColorPickerView:99,130`), the
tile chevron guard (`FeaturesFragment:852`), the search clear label and 48dp size
(`activity_location_picker.xml:93-102`), the v6 toggle names/state and button roles
(`HomeFragment:943,1134,1146`), and the toast animation order (`IeToast:129-132`). These were
verified in the working tree, not taken from the old report.
