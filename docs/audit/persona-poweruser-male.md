# Persona review — power user, 34, rooted Android, many mods

**Reviewer stance:** I run LSPosed modules, Magisk, a pile of tweaks, and I keep Instagram on a leash. I'm the person who will actually open every screen, flip every switch, and notice when a button lies to me. I'm reviewing the Eclipse 2 companion app as a daily driver, from the screens and layouts (`docs/audit/screens/{home,appearance,theme,update}.png`, `app/src/main/res/layout/`, `res/values/strings*.xml`).

---

## First impression, all four screens

This does **not** read as generic AI slop at the surface level. The glass cards, the ring, the pill buttons, the palette names (Eclipse OLED, Midnight, Porcelain, Verdant…) show someone made deliberate choices. It looks like a product with a point of view.

The problem is underneath the surface: it's a **mood board that forgot I have to live in it**. Big decorative numbers, gradients and a "privacy ring" that only counts four switches. Cute for a screenshot, thin for a tool I'll open every day.

Two structural complaints that apply everywhere:

1. **Inconsistent navigation.** Three secondary screens, three different chromes: Appearance has a 60dp header with a circular back button and a centered title; Theme has a large scrolling title, a compact blur bar *and* a floating back button; Update has a large title with a floating back button. Same app, three mental models. Pick one.
2. **No search, anywhere.** Features are many, settings are many, and the only way to find a knob is to scroll and squint. A power user's first instinct is to type "ads" or "typing" and jump there. There is no such thing.

---

## 1. Home

**Clarity: 6/10 · Beauty: 8/10**

What's here: header + "Edit" pill, a white Instagram card (Open pill, version, a progress track, "Checked on", module status, "Detected Instagram apps ›"), a "x of 4 / Privacy on" ring beside an accent Updates card, a row of four icon toggles (DM seen, Typing, Stories, Ads), three identical grey pills (Backup & restore, Restart Instagram, Get APK), a "How to use" card and a Contributors card.

**What works:** the Instagram card is clearly the hero; "Check now" on the accent card is findable; the four toggles are the things I actually flip daily; the "How to use" hint (long-press the search icon) is exactly the kind of instruction a new user needs.

**What fails me:**

- **"4 of 4 privacy on" is a lie of omission.** There are dozens of hooks in this module, and this ring counts exactly four. It reads as a global privacy score and it isn't. Either make it explicitly "Quick toggles" or make it honest.
- **Toggle state is color-only.** The four toggles are icon circles with a label. I can't tell on/off at a glance except by hue, and a color-blind user can't tell at all. Give me an explicit ON/OFF or a switch thumb, not a vibe.
- **Destructive and harmless actions look identical.** "Restart Instagram", "Backup & restore" and "Get APK" are three identical grey pills. Restarting Instagram kills what I'm doing; downloading an APK doesn't. Restart needs a confirmation (or at least an undo toast), and it should not sit at the same weight as "Get APK".
- **"Backup & restore" is one button for two opposite actions.** I have to tap it to discover it's a choice dialog. Split it, or label it "Settings backup".
- **Fake affordances.** "Checked on …" and "Detected Instagram apps ›" are clickable text that looks like static metadata. If it's a link, style it as one; if it's a label, stop making it tappable.
- **The progress track under the version has no label.** A bar with no legend is decoration. What fraction is it? Compatibility? Update? I shouldn't have to guess.
- **Contributors card on the home screen** is prime real estate spent on credits. Move it to About/Help. I'd rather have Module logs there.

**What I'd add:** an entry point to logs, a "panic" switch to disable all hooks when Instagram bootloops, and a per-toggle long-press for "why is this here".

---

## 2. Appearance

**Clarity: 6/10 · Beauty: 7/10**

What's here: App style (Glass UI / Material 3), Interface, Color (a long palette grid: Eclipse OLED, Midnight, Forest, Ocean, Porcelain, Amber, Slate, Pastel Dark, Verdant, Violet, Azure, Emerald, Crimson, Rose, Mauve, Teal, Wallpaper), Glass blur, nav labels, Dynamic color, Theme (System/Light/Dark), hero animations, hide status bar, Glass clarity (Tinted ↔ Clear), animation speed, interface size, glass outlines, AMOLED, Features default view (List/Grid).

**What works:** the range is genuinely good; Material 3 *or* Glass is a real choice; List/Grid for Features is the kind of control power users want.

**What fails me:**

- **The vocabulary is muddled.** "Glass blur", "Glass clarity", "Glass outlines" and "AMOLED black" are four knobs that all describe the same visual soup. I cannot predict what any one does without dragging it and looking. Group them as one "Glass" section with a preview, not four scattered rows.
- **Dynamic color vs. the palette grid is an unexplained conflict.** If dynamic color is on, what do the 16 palettes do? Nothing? Override? Say so inline or disable one of them.
- **It's one endless scroll with no find.** Same search complaint. This is the screen that needs it most.
- **No "reset appearance".** If I make it ugly, I have to remember every default. A "restore defaults" at the bottom (with confirmation) is basic hygiene.
- **No live preview of consequence.** I'm choosing palettes and clarity blind; a small preview card (there's even a `appearance_preview_cd` string for it) that shows a card, a switch and a pill in the chosen style would cut the trial-and-error in half.

---

## 3. Theme

**Clarity: 5/10 · Beauty: 6/10**

What's here: "Custom Theme" large title + subtitle, an "Enable Custom Theme" master switch, a collapsible **Presets** grid, and a collapsible **Custom Colors** section with fifteen slots (Background, Surface, Primary Text, Secondary Text, Accent, Button, Icon, Glyph, Divider, Border, Status Bar, Navigation Bar, Link, Error, Destructive) and a "Reset to Default" tonal button.

**What works:** the slot list is the right level of granularity for someone who actually wants to theme; collapsible sections keep it from being a wall.

**What fails me:**

- **No preview.** I'm editing abstract slots with names like "Glyph" and "Surface" and I don't see the result on anything resembling a screen. This is the single biggest miss. Show a mock chat card, a button, a dialog.
- **"Reset to Default" looks like a normal action but is destructive.** It's a tonal button with a restart icon and no confirmation, no undo. I'd expect a confirm dialog listing what resets, or at minimum an undo snackbar. Same for every preset tap that silently overwrites my custom colors.
- **What happens when the master switch is off?** If presets and sliders still look editable, I'll edit for five minutes and wonder why nothing changed. Dim and disable the sections, or show a clear "disabled" state.
- **No hex input / copy / paste / import / export.** I have a specific `#0B0B0F` I want and I have to fish it out of a color wheel? Power users want to paste hex, and want to share a theme file with someone else.
- **No contrast warnings.** Fifteen slots means I can easily make text invisible. Flag low-contrast pairings as I go.
- **No per-slot reset and no saved custom themes.** One "default" bucket only. I want "My OLED" and "My Warm" side by side.

---

## 4. Update

**Clarity: 7/10 · Beauty: 6/10**

What's here: "Updates" title, a card with Installed / Latest / status text, an "Include pre-releases" row + switch, a hidden download progress bar, "Check now" and "Releases page" buttons, and a "What's new" changelog card.

**What works:** this is the best thought-through screen of the four, mostly because the copy is honest. "Downloaded and verified (checksum and signature). Tap Install; Android will ask you to confirm." is exactly how you earn trust for an out-of-store update. Error strings are specific (checksum mismatch, wrong package, downgrade, wrong signer, blocked host). Whoever wrote that cared.

**What fails me:**

- **Icon/verb mismatch on the primary button.** It says "Check now" with a *download* icon. Then the same button becomes Download, then Install, so its meaning changes under my finger. Separate "check" from "download/install" or at least swap the icon with the verb.
- **Flat hierarchy.** Installed, Latest and status are three same-weight text lines. "You have the latest version" should be the loud thing; version numbers should be secondary.
- **The changelog is an unbounded markdown dump.** For a big release it'll be a wall inside a card with no collapse and no per-release navigation. Give it "what changed in this version" only, collapsed by default after the first paragraph.
- **No controls around updates.** No auto-check toggle, no "remind me later", no last-checked timestamp visible at rest, no update history.
- **"Releases page" is a dead end** that throws me into a browser. It's fine as a fallback, but it shouldn't be a co-primary button at equal weight with Check now.

---

## Destructive actions: do they feel safe?

Not enough.

| Action | Where | What it does now | What I expect |
|---|---|---|---|
| Restart Instagram | Home pill | Fires (toast "Instagram restarted") | Confirm dialog: "Instagram will close and reopen. Unsaved drafts may be lost." + a way to cancel |
| Reset to Default (theme) | Theme | Immediate tonal action | Confirmation listing affected slots, or an undo snackbar |
| Restore settings | Home "Backup & restore" | Hidden behind a choice | File picker, "this overwrites current settings", and an automatic backup before restoring |
| Apply preset | Theme | Overwrites custom colors silently | Undo, or "save current as custom first" |
| Install update | Update | Android installer confirm | This one is actually good: verification is explained before install. Keep it. |

The update flow is the model: it tells me what will happen, what was verified, and that Android will ask me. The other three should copy that tone.

---

## Missing things I'd actually want

- **Search** across features and settings (global, and on Appearance at minimum).
- **A panic / safe mode** toggle that disables all hooks when Instagram won't boot. For an Xposed module this is not a nice-to-have.
- **Logs reachable from Home**, not buried.
- **Bulk actions and settings import/export** (a file I can diff and version).
- **Undo** for theme changes and setting restores.
- **Explicit on/off state** on every toggle, not just color.
- **Status honesty**: "Module active" vs "Unconfirmed" is good wording, but if it's unconfirmed I want a "what to check" link, not a dead label.

---

## Top 5 things to fix (in my words)

1. **Give me a search and a single consistent navigation chrome.** Four screens, three back-button styles, no find. Make it one pattern and let me jump to a setting by name.
2. **Make toggle state readable without color.** The four Home toggles are hue-only circles. Add explicit ON/OFF or switch thumbs everywhere, and stop calling four switches a "privacy score".
3. **Treat destructive actions like they matter.** Confirm Restart Instagram, confirm/undo theme reset and preset overwrite, and back up before restoring settings. The Update screen already does this well; copy it.
4. **Stop hiding the consequence of appearance/theme edits.** Add a live preview (card + switch + button) on both Appearance and Theme, explain how Dynamic color interacts with palettes, and merge the four overlapping glass knobs into one section.
5. **Fix the Update screen's hierarchy and button semantics.** Separate check from download/install, swap the misleading download icon, make "up to date" the loud status, and collapse the changelog so it can't become a wall.

**Bottom line:** it looks like a designed app. It doesn't yet behave like one I'd trust with my daily driver. The visual language is real; the information design and the safety rails are what's missing.
