# Mockup plan: one-finger UI options for Ink Studio

Status: plan only. No mockup built, no app code changed.
Inputs: the Affinity iPad analysis, the one-finger research, the ranked UI lists, the closing-pass screens.
Related: [UI-REFERENCE-AFFINITY-IPAD.md](UI-REFERENCE-AFFINITY-IPAD.md), [UI-REFERENCE-ONE-FINGER.md](UI-REFERENCE-ONE-FINGER.md).

## 1. Goal

Give as many concrete visual options as possible for each idea, so one variant per idea can be picked
from a gallery and then built. Each variant is a static phone frame with a short card:

- **ID** (e.g. `S2-C`)
- **Idea line** (one sentence)
- **One-finger path** (`press → drag → lift`)
- **Fixes** (the user problem)
- **States shown** (selected block, sheet, toast, etc.)
- **Risks** (what can break: long labels, RTL, small screens)

## 2. Format and frame

- Canvas: **412 × 894 dp** phone (the 1032 × 2236 px emulator at 2.5×), exported at 2× = 824 × 1788 px.
- Board fixture: the closing-pass 4-node fixture (`Blur text`, `Grain text`, triangle, etc.) with `Grain text` selected,
  so the mockups show a real block and real values.
- Themes: every variant in dark first (current app), light optional for variants that touch chips/sheets.
- Build: one self-contained HTML gallery (`ink-native/mockups/one-finger/index.html`, CSS frames, inline SVG icons,
  system font + app's JetBrains Mono for values). Each variant is a `<section>` that can be screenshotted alone.
- Token baseline to keep frames honest: background `#0E0E11`, surface `#1C1C1F`, chip `#2C2C31`,
  accent blue `#4384F6` (sampled from the Affinity diagram), selected fill = accent, text `#EDEDF0`, muted `#918D97`.
- Every interactive element drawn at ≥ 48 dp hit size, with the hit box shown as a dotted overlay on a second copy (`-hit`).
- Deliverables per item: a **contact sheet** PNG (all variants in one row) and one detail PNG per selected variant.

## 3. Variant set

### A. Hold-drag menu on the selection (10 variants)

| ID | Variation | One-finger path | Notes |
|---|---|---|---|
| A1 | 6-wedge radial, Ø 220 dp, opens centred under the finger; icons + short labels; centre = cancel | press-hold → drag → lift | Procreate QuickMenu shape. Haptic per wedge. |
| A2 | 4-wedge fan (Edit up, Duplicate right, Wrap left, Delete down) + `•••` hub for the rest; Ø ~190 dp | press, then drag in a direction, lift | Fewer targets, bigger targets. |
| A3 | Vertical expanding list capsule (rows 48 dp with icon + label; drag highlights, lift runs) | press-hold, slide up/down, lift | Easiest to read; radial labels are hard on small screens. |
| A4 | Half-ring arc anchored to the selection bar (5 arcs sweeping up) | press the bar, sweep sideways, lift | Thumb-friendly, no finger travel to mid-screen. |
| A5 | Direction-only menu (no drawing): hold block, then flick up = Edit, right = Duplicate, left = Wrap, down = Delete | hold → flick | Fastest; needs the hint capsule to be discoverable. |
| A6 | Contextual chip row that slides up above the block: [Edit] [Duplicate] [Link] [Wrap] [Delete] [More] | long-press → slide to chip → lift | Familiar chip visual, matches current UI. |
| A7 | No hidden gesture: the selection bar gets a `•••` button that expands to an 8-item grid | tap → tap | Discoverable fallback for every radial above. |
| A8 | Radial with per-wedge preview value (e.g. Duplicate shows "×1", Wrap shows "Text") | as A1 | Adds information to the wheel. |
| A9 | Radial with centre action = Edit (primary), ring = secondary | press → drag to ring, or release in centre | One-gesture default action. |
| A10 | Radial with "hold again for second page" (2 pages × 4) | press → drag to `More` | Grows with the app. |

### B. Side sliders for the selected block's top two values (9 variants)

| ID | Variation | Notes |
|---|---|---|
| B1 | Two vertical capsules at the left edge over the canvas, value printed vertically at top, thumbdraggable along full height | Affinity's iPad04 columns, phone-sized. |
| B2 | One slim vertical slider + a value chip that switches target (tap value = next value: Grain → Blur) | Half the width, one more tap. |
| B3 | Horizontal slider strip pinned above the selection bar (thumb zone, full width) | Easiest reach for right-hand users; costs canvas height 56 dp. |
| B4 | Side sliders anchored to the block's own left edge inside the canvas, not the screen edge | Keeps controls next to what changes; can collide at screen edges. |
| B5 | Arc dial: a 90° knob at bottom-left, drag along the arc | Affinity uses radial knobs for 90° values; bigger finger target. |
| B6 | Collapsed sheet (peek 96 dp) containing only the two quick sliders + "More" | Reuses the sheet the user already knows. |
| B7 | Edge sliders with a "Fine" latch: drag away from the edge → badge "Fine ×0.1" and bar zooms | Procreate precision, made visible. |
| B8 | Edge sliders with snap detents at 0 / 25 / 50 / 75 / 100 % | Fast, round values; haptic tick. |
| B9 | Left/right mirror setting: whole control set (sliders + toolbar) flips for left-hand use | Lightroom left-handed mode. Show both sides. |

### C. Exact values: tap-side step, double-tap reset, typed entry (7 variants)

| ID | Variation | Notes |
|---|---|---|
| C1 | Tap left/right of the thumb = −1 / +1 step; double-tap label = reset to default | Fresco + Lightroom baseline. |
| C2 | Always-visible − / + steppers beside the value (48 dp each); press-hold repeats | Discoverable; costs row width. |
| C3 | Long-press the value opens an inline number field with the keypad and quick chips (0/25/50/75/100) | Exact entry; must survive the keyboard covering the sheet. |
| C4 | Reset arrow per row, visible only when the value differs from default; grey "default 50" hint | Recovery without gesture knowledge. |
| C5 | Drag horizontally on the value label to "scrub" the number; tap to type | Pro tools; hidden until taught. |
| C6 | Value pill jumps between preset values on tap (segmented: 25 · 50 · 75 · 100) for effects with few good values | Zero precision needed. |
| C7 | "Full" combination: C1 + C4 + C3 + step buttons | The complete option. |

### D. Press-hold compare and preview (6 variants)

| ID | Variation | Notes |
|---|---|---|
| D1 | Hold the block: effects off, small "Before" pill above it; release = back | Lightroom "hold photo". |
| D2 | Hold + drag sideways: split wipe with a line under the finger (before | after), like Affinity's ipad04 split | Adds comparing with one continuous gesture. |
| D3 | Hold a blend chip (Screen, Overlay…): the block previews live with that blend; release cancels, tap applies | Safe trial of blend modes. |
| D4 | Each blend chip carries a static 24 dp live preview tile of the block's effect | Affinity brush previews; readable without holding. |
| D5 | Tap-to-pin "Before/After" button in the selection bar (stays on until tapped again) | No gesture; for review on a big screen. |
| D6 | Hold the block = focus mode: other blocks dim and the held block shows the raw node/outline | Helps with wrap and link-heavy boards. |

### E. Selection toolbar + side choice (7 variants)

| ID | Variation | Notes |
|---|---|---|
| E1 | Floating capsule above the selected block: [Edit] [Effects] [Duplicate] [•••] | FigJam style; never covers the block. |
| E2 | Bottom thumb bar: [Edit] [Duplicate] [Link] [Wrap] [•••] (64 dp) | Fixed, predictable; hides with keyboard. |
| E3 | Slim side rail dock (48 dp wide) on the right edge with the current block's actions | Affinity's tool rail idea; always in reach. |
| E4 | "Context pill" left of the block inside the canvas: 9 tool options for the selected block only | Affinity's Context toolbar (E) moved to phone. |
| E5 | Icon + label vs icon-only A/B for E1/E2 (labels only on the first 3 actions) | Readability on small screens. |
| E6 | Smart 3: only the 3 most useful actions for that block type show; rest under `•••` | Grain block → Grain, Blend, Delete. |
| E7 | Selection bar states: single block, multi-select (n=2), linked pair, plus a side-switch setting | Shows the whole state family, not just one. |

### F. Sheet: tap handle, stops, header (6 variants)

| ID | Variation | Notes |
|---|---|---|
| F1 | Three stops: Peek 160 dp / Half / Full 88 %; tap handle cycles; scrim tap closes | Material 3 single-pointer rule. |
| F2 | Two stops: Peek ⇄ Full; tap handle toggles; drag anywhere in the header moves the sheet | Simplest. |
| F3 | Handle carries a label: "Effects · Texture 55 %" plus a chevron | Shows what the sheet holds while closed. |
| F4 | Edge-swipe-up from the bottom edge opens the sheet; no handle tap needed | Adds a gesture, keeps the tap. |
| F5 | Sticky header variants: title only / title + selected chips summary / title + current values | Fixes the cut LAYER EFFECTS header. |
| F6 | Board stays live in all stops: scrim opacity 0 % (peek) → 20 % (half) → 40 % (full), blocks still tappable at peek | Affinity "canvas is the hero". |

### G. Press-hold-drag reorder (3 variants)

| ID | Variation | Notes |
|---|---|---|
| G1 | Hold 300 ms → block lifts (grows 4 %, shadow), others spring aside, edge auto-scroll | CapCut pattern. |
| G2 | "Arrange" mode from G's `•••`: numbered blocks + up/down nudge buttons | No drag precision needed. |
| G3 | Reorder from a compact block list inside the sheet (drag rows) | Works when the board is zoomed out. |

### H. Hint capsule and teaching (5 variants)

| ID | Variation | Notes |
|---|---|---|
| H1 | Bottom capsule, one line, auto-hides after 4 s, returns once per feature: "Hold block: actions · Tap: edit" | Affinity status bar. |
| H2 | Hint anchored to the control (above the slider) for first use only | Points at the thing. |
| H3 | First-run coach marks, one per gesture, 3 total | Separate onboarding; only if H1/H2 fail. |
| H4 | Permanent small help row inside the selection toolbar ("Hold: actions") | Always visible. |
| H5 | Hint capsule shows a live gesture name while a finger is down ("Fine ×0.1", "Snap to 50") | Feedback during the gesture, not before it. |

### I. Carry-over fixes from the ranked lists (variants where they exist)

| ID | Variation | Notes |
|---|---|---|
| I1 | Whole-sheet scroll: drag anywhere in the body scrolls; only a thumb drag on a slider is captured | Fixes the "must start at x=67" problem. |
| I2 | Chip rows: fixed 48 dp height; 5-segment row with scroll / 2-row wrap / 3-column grid variants | Selected = filled accent + check, unselected = outline. |
| I3 | Mode capsule at top: "Ink Studio · Studio · Explore" as a 50 pt capsule with the active one filled (icon+label / label only variants) | Affinity Studios bar. |
| I4 | Find a control: search field at sheet top with results "Grain → Layer effects → Texture" | Affinity Feature Finder. |
| I5 | Block state visuals: selected / linked / wrapped / preflight-broken outlines and badges (4 states, dark + light) | Readable from a distance. |
| I6 | Remember state: reopening a block returns the sheet to the last stop, tab and scroll | Affinity panels reopen where left. |

Total: **about 60 variants** across 9 groups.

## 4. Production order

1. **Wave 1 (core, ~24 frames):** A1, A2, A3, A6, A7 · B1, B3, B6, B7, B9 · C1, C2, C3, C7 · D1, D3, D4 · F1, F3, F5, F6 · I1, I2, I3.
   These cover the one-finger core, the sheet fixes and the finding that matters most (sheet vs canvas).
2. **Wave 2 (~20 frames):** A4, A5, A8–A10 · B2, B4, B5, B8 · C4–C6 · D2, D5, D6 · E1, E3, E4, E7 · F2, F4.
3. **Wave 3 (~16 frames):** E2, E5, E6 · G1–G3 · H1–H5 · I4–I6, plus light-theme copies and RTL mirrors of the picked set.

Each wave: build the HTML frames → screenshot the contact sheet → review picks → record the chosen ID per group in a short `PICKS.md`.

## 5. Selection rules after review

- Pick **one** variant per letter group; the rest stay as alternates.
- A pick must not need a hidden gesture without a visible fallback (pair A1 with A7, B1 with a value chip, etc.).
- Any pick must pass: 48 dp targets, one-finger path, long-label stress ("Texture amount" + "Übergröße" in German), and must work with the sheet closed.
- If a pick and a carry-over fix overlap (e.g. F1 with I1), they are built together.

## 6. Not in this plan

- No Compose code, no app changes, no tests — mockups only, until picks are made.
- Real gesture feel (timing, haptics, spring curves) is specified in notes per variant and must be checked on the emulator later with `android-testing`.
- Findings from a live bug pass (`systematic-debugging`) are not included; add them as a group J when the bug list exists.
