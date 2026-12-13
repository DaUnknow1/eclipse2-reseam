# Review: Eclipse 2 companion app, as a privacy-cautious non-technical user with large text

Reviewer persona: 47-year-old woman, not an engineer, careful about privacy,
phone text size set to the largest comfortable setting (about 200%).
Screens reviewed: Home, Appearance, Theme, Updates
(`docs/audit/screens/{home,appearance,theme,update}.png`), cross-checked with
`app/src/main/res/layout/*.xml`, `values/styles.xml`, `values/colors.xml` and
`values/strings*.xml`.

A note on the screenshots: they are almost entirely black. On an OLED black
background the cards are `#0E0E10` against `#000000` (contrast about 1.06:1), so
the "glass" cards have no visible edge at all and the text is a thin grey
`#8E8E96` on black. I could barely read them at normal size. That is itself my
biggest finding, and I checked the rest against the layout files.

---

## 1. Do I understand what the app protects, and whether it is on?

Partly. The Home screen shows an Instagram logo with a status line and a small
pill ("Module active" / "Unconfirmed" / "Not installed"), which is the right
idea: one place that tells me if the thing is working. But:

- "The module is active and working" tells me it is running, not *what it does
  to my account*. I still don't know whether it only changes how Instagram
  looks or whether it can read my messages, my login, my photos.
- "Module status unconfirmed" / "Unconfirmed" is the most frightening string
  in the app. It sounds like "we are not sure whether your account is being
  tampered with". I would want plain words: "Eclipse 2 is on but Instagram is
  not open yet" or "Eclipse 2 could not check. Open Instagram once."
- "Get APK" is ambiguous. Is it downloading Instagram, or a copy of this app?
  I would not tap it, because I don't know what I'd be installing on a phone
  that already has my bank, my photos and my Instagram on it.
- "Restart" next to it, with no sentence, makes me think it will log me out of
  Instagram or restart my phone. A one-line subtitle ("Closes and reopens
  Instagram so changes apply. You stay logged in.") would remove that fear.
- "Backup & restore" with the subtitle "Settings backup lives in Features"
  sends me somewhere else. If I came here to make a backup, that is a dead end.

Which toggles are ambiguous/frightening: "Include pre-releases" is explained
well ("Test builds can have bugs") and I like that. "Enable Custom Theme" is
fine. The ones I would hesitate at are "Dynamic color" (what am I agreeing
to?), "Glass blur" (is that expensive? will it drain the battery?) and the many
color slots in the Theme screen, which look like a professional design tool,
not something for a person like me.

## 2. Large text: what clips, overlaps or becomes unreadable

Checked in the layouts, with the system font at about 200%:

- **Home, top row** (`fragment_home.xml` line 52): the "Eclipse 2" title is
  `26sp`, `maxLines="1"` and sits in the same row as the version chip. At large
  text it truncates to "Ecli…". The app name should never be cut.
- **Home, the three action pills**: the big Launch pill is a fixed `68dp`
  tall, the Restart and Get APK pills are fixed `56dp` tall, each with a 36dp
  icon and a two-line stack (small eyebrow over a label). Fixed height plus two
  lines of text means the second line gets clipped at large font, and the two
  side-by-side pills become so narrow that "Get APK" wraps or is cut.
- **Home, "Check for updates"** is a `MaterialButton` with a fixed `48dp`
  height. At large text the label is clipped inside the pill.
- **Home, the version chip and the "Multiple versions detected" segment** are
  `maxLines="1"` with ellipsis. These are exactly the messages I would need
  most when something is wrong, and they are the first to disappear.
- **Theme screen** (`activity_theme_customizer.xml` line 223): the compact
  title bar is a fixed `56dp` height with `maxLines="1"`; at large text the
  title is cut.
- **Updates screen** (`activity_update_manager.xml` lines 127-151): "Check
  now" and "Releases page" are two buttons in one row, each `maxLines="1"`.
  At large text one or both get cut, and they are the only way forward on that
  page.
- **Section labels** everywhere are `11.5sp`, ALL CAPS, with letter spacing
  `0.14` (`IeSectionLabel` in `styles.xml`). They do scale, but all-caps with
  wide spacing at small size is the hardest combination for me to read, and
  worse for anyone with low vision or dyslexia.

Nothing overlaps, which is good, but "clipped" is just as bad: at large text I
lose the words that tell me what a button does.

## 3. Contrast and color

- Secondary text is `#8E8E96` on `#000000` (about 6.4:1). Technically that
  passes the guideline, but at 11.5sp all-caps it still looks faint and grey,
  and grey on black in a dark room is hard work.
- The cards are `#0E0E10` on black. I cannot see where a card begins or ends;
  the sections melt together. Some outline or a slightly lighter card would
  help a lot.
- The primary color is orange-red `#FF5F45` with **black** text on it
  (`ie_on_primary`). Black on orange is readable but looks harsh; the bigger
  problem is that the accent is used for small icons, so at a glance I see
  dots of orange and not much else.
- Nothing is invisible because it is white-on-white, which is the usual
  mistake, but a lot is nearly invisible because it is dark-on-dark.

## 4. Do I trust it with my Instagram account?

Not yet, and it is mostly about *explanations*, not the app itself.

Reasons to trust it: it is local, it shows me a status instead of pretending,
there is a Logs screen ("See what the hooks are doing"), a backup, and the
wording is calm rather than salesy. It does not ask for my password.

Reasons I hesitate:
- It plugs into Instagram itself. I need one plain paragraph on Home saying:
  "Eclipse 2 only changes how Instagram looks and behaves on this phone. It
  does not send your account, messages or photos anywhere." Right now nothing
  says that.
- "Module logs" could contain my usernames or conversations. Does it? Is it
  kept on my phone? I have no way to know.
- "Unconfirmed" sounds like a warning light with no manual.
- The permissions story is invisible. A privacy app that is itself a black box
  makes me nervous.

## 5. Polished product, or generic AI slop?

Honest answer: it looks like a *stylish* app made by someone who loves design
more than someone who loves clarity. It is not slop: the layout is consistent,
the wording has a voice, there are real empty states and the same chrome on
every screen. But it is over-styled in exactly the way that makes a
non-technical user feel stupid: an all-black interface where the structure is
invisible, tiny grey all-caps labels, three different "glass" treatments, and
buttons named "Get APK" and "Restart" with no sentence under them. The design
is confident; the explanation is missing. That is the gap between "pretty" and
"trustworthy", and for an app that hooks into Instagram, trustworthy matters
more.

## Scores (1-10)

| Screen      | Clarity | Beauty | Why |
|-------------|---------|--------|-----|
| Home        | 6       | 7      | Status card is a good idea; "Get APK"/"Restart"/"Unconfirmed" are unclear or scary; title clips at large text |
| Appearance  | 7       | 7      | Simple choices with subtitles ("Glass UI" / "Material 3"); mostly plain language |
| Theme       | 5       | 8      | Beautiful color work, but 15 color slots is a designer's tool; "Custom Colors" means nothing to me |
| Updates     | 7       | 6      | Clear and honest; but the two buttons clip at large text and I don't know what "pre-release" changes |

## Top 5 things to fix, in my words

1. **Tell me what it touches.** One plain-language line on Home: what Eclipse 2
   changes in Instagram and, explicitly, what it never sends anywhere. I will
   not trust a hook into my account without that.
2. **Fix the large-text clipping.** No fixed heights on rows that contain text
   (the 68dp/56dp action pills, the 48dp update button, the 56dp compact
   title), and no `maxLines="1"` on the app title or on messages like
   "Multiple versions detected". Use `wrap_content` and `minHeight` instead.
3. **Rename or explain the scary words.** "Unconfirmed" → a sentence about
   what happened. "Get APK" → "Download Instagram APK" or "Update Instagram".
   "Restart" → add "you stay logged in". "Dynamic color" and "Glass blur" get
   one-line subtitles like the ones in Appearance.
4. **Make the structure visible.** The cards are nearly the same color as the
   background; give them a border or a lighter fill, and stop using 11.5sp
   ALL-CAPS grey labels for section headings. Bigger, mixed-case, slightly
   brighter.
5. **Clean up the dead ends and the noise.** "Backup & restore" that sends me
   to another screen, the Theme screen's 15 color slots (put them behind
   "Advanced"), and the version chip squeezed next to the title. Fewer things
   on the first screen, each one explained.
