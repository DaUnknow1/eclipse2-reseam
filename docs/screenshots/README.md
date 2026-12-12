# Screenshot reference set (1.0.0)

Current reference captures for the 1.0.0 presentation surface. Every file
below names its build commit and capture date; nothing here was taken from a
build whose commit is unconfirmed.

| File | Shows | Build commit | Date |
|---|---|---|---|
| `31-menu-motion-base.png` | In-Instagram Eclipse menu, main page (motion base frame) | `ec9a48a9` | 2026-12-13 |
| `32-section-settled.png` | In-Instagram menu section, settled state | `ec9a48a9` | 2026-12-13 |
| `33-quicktoggle-subpage.png` | In-Instagram menu deep sub-page (Customize Quick Toggle) | `ec9a48a9` | 2026-12-13 |
| `40-companion-home-fresh2.png` | Companion app Home (fresh install, `1.0.0` / code 27) | `ec9a48a9` | 2026-12-13 |
| `41-companion-features-fresh.png` | Companion app Features (grid) | `ec9a48a9` | 2026-12-13 |
| `53-menu-main-b10b.png` | In-Instagram Eclipse menu, main page in Grid view (borders + full tile titles) | `50c81a11` | 2026-12-13 |
| `55-search-ghost-kbd.png` | In-Instagram menu search results for "ghost" (clear button, focused field) | `50c81a11` | 2026-12-13 |
| `78-appearance-b10b.png` | Companion app Appearance screen (Glass UI + Midnight selected) | `50c81a11` | 2026-12-13 |

Source session: the CONTINUATION device session appended to
`docs/audit/master-device-verify.md` (§CONTINUATION, 2026-12-13,
~02:21–02:37 IST, cooled and temperature-logged, virtual screen stopped
afterwards, final temp 41.5 °C — never 42 °C). The two companion defects
visible in `40`/`41` at that time (nav-pill clipping, grid ellipsize) and the
46-vs-44 count difference are recorded there as then-open; the companion
fixes landed afterwards (see `git log`), so treat `40`/`41` as the dated
`ec9a48a9` evidence, not as current-HEAD behaviour claims. Originals live in
`docs/audit/screens/device-verify/` (files 31–41) and are untouched audit
evidence; these are copies.

## Deliberately not promoted

- **In-Instagram grid view, search, and companion Appearance:** promoted
  from the FINAL PASS (B10b) session on named build `50c81a11`
  (2026-12-13) as `53`/`55`/`78` above (cooled, temperature-logged, virtual
  screen stopped afterwards; see `master-device-verify.md` §FINAL PASS
  (B10b)). The earlier interim captures of those surfaces (audit files
  `03`, `05`/`06`, `13`) come from a build whose commit could not be
  confirmed equal to a known HEAD and stay audit evidence only.
- **`0.8.4/` subfolder:** pre-existing historical captures from the 0.8.4
  era. Kept for history; not part of the 1.0.0 reference set above.

## Historical audit screenshots

`docs/audit/screens/home.png` (and `appearance.png`, `theme.png`,
`update.png` beside it) predate later fixes and are **historical audit
evidence only** — do not use them as the current reference set. They are
kept in place, unmodified and undeleted, and marked historical by this note
and by `docs/audit/screens/HISTORICAL_NOTE.md`. The current set is the
`ec9a48a9` table above plus the app's own screenshot-test images in
`docs/images/` (sample-data renders, as labelled in the main README).
