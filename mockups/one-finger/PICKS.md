# Picked set (defaults in the gallery)

These 14 ticks are the default picks in `index.html`:

- A6, B9, C4, D4, E6, F6, G3, H3 (one per section A–H)
- I1, I2, I3, I4, I5, I6 (all of section I)

Section I takes more than one tick; every other section takes one.
Section J (wave 4, canvas chrome) has no default tick yet: pick one of J0–J6.
J0 is today for comparison; J1–J5 give the board more space; J6 combines J1 + J3 + J4.
L5 and R5 hold light and RTL copies of all J frames (J0–J6) for comparison.
Sections L and R have no tick of their own: L holds the light-theme copies
and R holds the RTL (right-to-left) copies of all 14 picks, so they follow
the A–H and I ticks. Change this list and the copies must be regenerated.

| Group | Pick | Why this one | Note |
| --- | --- | --- | --- |
| A | A6 contextual chip row | Matches the app's existing chip visual; actions stay above the block | — |
| B | B9 left / right mirror (B9b right hand shown in the copies) | The control side follows the hand that holds the phone | Copies use the right-hand layout: sliders at the right edge, Edit pill at the right of the bar |
| C | C4 reset arrow on changed rows | Shows which values changed and gives a per-row way back | — |
| D | D4 static live preview tiles in the blend chips | Shows the result before any tap | — |
| E | E6 Smart 3 capsule | Three most useful actions per block type; the rest is under ••• | The ••• grid (A7) must always hold the full list |
| F | F6 board stays live at every stop (F6b Half shown in the copies) | Scrim 0 % → 20 % → 40 %; visible blocks still take taps | H1/H4 remain the teaching fallback |
| G | G3 reorder from the sheet list | 52 dp rows keep the order readable on dense boards | Pairs with A6/E6 for actions |
| H | H3 first-run coach marks | Teaches tap, drag handle and hold once before first use | H1/H4 remain the fallback if the marks are skipped |
| I | I1 whole-sheet scroll | Bug fix: a drag scrolls the sheet from any row, not only a narrow strip | Fix, no choice |
| I | I2 fixed 48 dp chip rows | Bug fix: rows no longer change height; selected chip = filled + check | Three layouts: I2a scroll row, I2b wrap 3 + 2, I2c grid. Copies show all three until one is picked |
| I | I3 mode capsule at the top | Replaces the stacked top rows and shows the active area | Two styles: I3a label only, I3b icon + label. Copies show both until one is picked |
| I | I4 find a control | New: search field at the top of the sheet, results with their path | Feature |
| I | I5 block state visuals | New: selected, linked, wrapped and preflight-error outlines and badges | Feature; copies use the light frame (I5b) in L and the dark frame (I5a) in R |
| I | I6 remember sheet state | New: reopen a block at the last stop, tab and scroll | Feature |
| L | none | — | Light copies of all 14 picks — 17 frames; L5 adds J0–J6 — 10 frames |
| R | none | — | RTL copies of all 14 picks — 17 frames; R5 adds J0–J6 — 10 frames |
| J | none yet — pick one of J0–J6 | Wave 4: canvas chrome. Less chrome, more board space | J0 = today for comparison (do not tick). J1 actions in the bottom bar · J2 chrome hides while touching · J3 one top row · J4 pills at the bottom edge, page pill only for 2+ pages · J5 slim icon-only bar · J6 combined J1 + J3 + J4 (band 742 dp, 83 %). Options combine. Light and RTL copies are in L5 and R5 |

## Copies

- Light theme: L1 (A6, E6, H3), L2 (B9b, C4, D4), L3 (F6b, G3),
  L4 (I1, I2a, I2b, I2c, I3a, I3b, I4, I5b, I6) — 17 frames.
  L5 (J0, J1 ×2, J2 ×2, J3, J4, J5 ×2, J6) — 10 frames.
- RTL: R1 (A6, E6, H3), R2 (B9b, C4, D4), R3 (F6b, G3),
  R4 (I1, I2a, I2b, I2c, I3a, I3b, I4, I5a, I6) — 17 frames.
  R5 (J0, J1 ×2, J2 ×2, J3, J4, J5 ×2, J6) — 10 frames.
  - J copies: the chrome bars mirror in RTL (capsule and header at the right,
    Edit at the right end, ••• at the left, Add at the right); the band tag
    stays in LTR at the left as an annotation. Light copies use white pills
    and bars, a #6A4CC0 dashed band and #B3261E for the Delete icon.
  - B9 is copied as the right-hand layout (B9b), the same side the RTL
    control set uses.
  - F6 is copied as F6b (Half, 20 % scrim); F6a Peek and F6c Full stay in
    section F only.
  - I2 and I3 are copied as every sub-frame (I2a/b/c, I3a/b), because the
    layout is not picked yet. Drop the extra frames when one is picked.
  - I5 is copied as the light frame (I5b) in L4 and the dark frame (I5a) in
    R4, so each copy matches its theme.
- RTL mirroring in the R frames: directional icons (back, chevrons, reset
  arrow) flip with `scaleX(-1)`, horizontal slider fill and thumb use
  `inset-inline-start` so they grow from the right edge at every value,
  horizontal padding uses `padding-inline` (selection bar, tile chip), and
  directional margins use `margin-inline-start` / `margin-inline-end` (default
  label, caret). The A6 chip row, the E6 capsule, the D4 grid, the C4 value
  rows, the F6b sheet, the G3 list and the H3 coach text flow right to left.
  The G3 drag finger moves to the left grip in RTL, and the H3 coach bubbles
  and Next pill are placed at mirrored coordinates, with the number badge at
  the top right. The C4 default label and the G3 “3 BLOCKS” label keep their
  word order. The board fixture keeps fixed canvas coordinates.
  - R4 I1: the drag arrow and finger use mirrored x (arrow at 24, finger at 46).
  - R4 I2a: the row fade moves to the left edge (rule `.screen.rtl .fade`) and
    the finger sits on the Paper chip, which is second from the right.
  - R4 I2b / I2c: wrap rows and the 3-column grid fill from the right.
  - R4 I3a / I3b: the mode capsule anchors at the right (16 px) and the sun
    toggle moves to the left (12 px).
  - R4 I4: search icon and close x swap ends in the field and in the sheet
    header; the result paths stay LTR (`direction: ltr; unicode-bidi: isolate`).
  - R4 I5a: the state badge sits at the top right of each card (rule
    `.screen.rtl .scard .sb`); the card sentences and the state caption keep
    LTR word order with right alignment (rule `.screen.rtl .scard p,
    .screen.rtl .statecap`), so a full stop stays at the end of the line.
  - R4 I6: the restored pill keeps LTR text (`direction: ltr`) and sits at the
    right (44 px); the sheet header has back at the right and close at the left.

## Light-theme tokens added with the new picks

- A6 chip: white fill, line2 border, ink text; selected chip = dark fill
  (`--cream` #232128) with light text.
- E6 Delete label: #B3261E on white (dark #FF9C8C in the dark theme).
- C4 / G3 / H3: default label, hint line, peek line and preview value use the
  muted token #6F6A74; the hint pill uses #ECE8DF with #4A4652 text.
- I2a: the row fade goes to white on the card (rule `.screen.light .fade`).
- I5b: state cards use the light card, muted text and #B3261E for the
  preflight badge.
- I6: the restored pill becomes white with a line2 border and ink text.

## Token contrast (WCAG formula, computed)

| Pair | Ratio |
| --- | --- |
| accent `#6A4CC0` on white | 6.2:1 |
| accent `#6A4CC0` on `#F2EFE8` | 5.4:1 |
| muted `#6F6A74` on `#F2EFE8` | 4.6:1 |
| muted `#6F6A74` on white | 5.3:1 |
| text `#1C1B1F` on white | 17.1:1 |
| text `#1C1B1F` on `#F2EFE8` | 14.9:1 |
| `#F7F4EC` on dark pill `#232128` | 14.5:1 |
| `#B3261E` on white | 6.5:1 |

Borders, annotations and the dark theme were not measured.
