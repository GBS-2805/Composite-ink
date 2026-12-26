# UI reference analysis: Affinity for iPad at tablet size

Mode: `improve` (reference analysis only — no app screen changed).
Requirements: R1–R3 in [`.references/affinity-ipad/REQUIREMENTS.md`](../.references/affinity-ipad/REQUIREMENTS.md).
Fixtures: [`.references/affinity-ipad/`](../.references/affinity-ipad/README.md) (5 images, hashes in `SHA256SUMS`).

Skills used: `reference-fidelity` (fixture + hashes + requirements quotes, numbers instead of adjectives),
`android-mobile-frontend-design` (`improve` audit; overflow / touch / inset stress), `working-agreements`.

## 1. What the reference is

- Official annotated workspace diagram (`ref-interface-diagram.png`, 2752×2064 px, 2 px = 1 pt → a 1376×961 pt iPad screen).
- Four marketing screenshots of the real UI (`ipad01`..`ipad04`), dark and light themes, four studios.
- The Affinity download page itself redirects to the App Store; the usable UI facts come from the
  Help Center page "Interface Visual Reference (iPad)" and the Canva newsroom article (URLs in the fixture README).

The iPad layout is the **smallest** layout Affinity ships (it also has a larger desktop layout). So this is a
dense, touch-first pro tool squeezed to tablet size — which makes it the right ceiling for us, not a target to copy 1:1.

## 2. Measured layout (diagram, 2 px = 1 pt, screen 1376×961 pt)

| Element | Measured | Share / note |
|---|---|---|
| Top bar capsules | y 26..125 → **50 pt tall**, fully rounded ends (25 pt radius) | Floating: inset 13 pt from top, starts 75 pt from left. Canvas art shows above and below it. |
| Top bar, two pills | Studios bar ≈ 295 pt wide; Design aids ≈ 180 pt wide | Two capsules, not one long bar. 6 px gap. |
| Active studio chip | **91 × 31 pt** filled pill (Layout orange `#EF926C`; Sketch yellow, Pixel purple, Canva AI blue seen in `ipad02`–`ipad04`) | Only the active studio gets a fill and a color. The others are icon + label in grey. |
| Left tool rail | x 26..123 → **49 pt wide**; tiles ≈ 36–40 pt; selected tile filled `#4384F6` | Full-height capsule, inset 13 pt from the left edge, from y 26 down to y ~1890. |
| Right panel rail | x ≈2627..2727 → **50 pt wide**; icon rows 26 pt tall, **41 pt pitch** | Icon-only panel launchers. Thin dividers group them; color swatch tile on top; `•••` and help at the bottom. |
| Context toolbar (E) | Floating vertical capsule, ≈50 pt wide, left of canvas inside the art | Same width as the tool rail, separate object. Top drag handle. Options change with the selected tool. |
| Quick menu (K) | **Ø 385 pt** radial wheel, centred at (1375, 1031) | 8 wedges + center button; commands are customizable. |
| Command controller (J) | ≈ 182 × 170 pt pad, bottom-right | Four direction keys + center; replaces Shift/Cmd/Opt/Ctrl. One key highlighted blue. |
| Status toast (I) | **464 × 35 pt** capsule, bottom-centre, 20 pt above the bottom edge | Shows tool hints; hidden by default. |
| Floating panel (Curves / Graph / Brushes / Pages) | ≈ **185 pt wide** on the 1366 pt marketing capture = 13.5 % of screen width | Rounded ≈ 12–14 pt; capsule grabber on top; panels reopen where you left them and snap to each other. |
| Bottom text bar (`ipad03`) | Full-width capsule along the bottom with font, weight, size stepper, B/I/U, colour, alignment | Replaces a top toolbar while the keyboard is down. |

## 3. What they do right (and the phone translation)

**1. The canvas stays the main surface.**
Every bar is a floating capsule over the art: top bar 50 pt, rails 49–50 pt, toast 35 pt. Nothing spans edge to edge except the bottom text bar, and that is temporary. On the diagram the art is visible behind all four corners.
→ *Phone:* keep the board visible at all times. A bottom sheet that covers 92 % of the screen (our Full state) is the opposite of this. Use peek as the default, and make Full a deliberate, dismissible state.

**2. One job per surface, and each surface has a fixed width.**
Tools go in the left rail, panels in the right rail, tool options in the context toolbar, document commands in the Quick menu. No surface mixes two jobs. The rails are only 50 pt wide, so the loss of canvas is bounded and predictable.
→ *Phone:* do not put tabs, subtabs, chips and sliders in one scrolling stack (our current sheet). Split: tab row sticky at the top of the sheet, one scrolling area below, and a single action row pinned at the bottom.

**3. Only the active mode is colored.**
The active studio is a filled 91×31 pt chip in the studio's own colour. Selected tools are filled `#4384F6`. Everything else is grey on dark `#2E2E2E`. At a glance you see where you are and what is selected without reading labels.
→ *Phone:* one accent per state. Our chips (None/Paper/Canvas/Halftone/Speckle; Overlay/Multiply/Screen/Lighten) all look alike until one is picked. Selected = filled, unselected = outline.

**4. Touch targets are large and far apart.**
Rail icons are 36–40 pt with 41 pt pitch on the right rail. Studio chips are 91×31 pt inside a 50 pt bar. Rail tiles have real gaps, and group separators do the visual grouping instead of packing icons.
→ *Phone:* 48 dp minimum per tap target, 8–12 dp between rows of chips. Our blend chip row sits at y≈1858 of a 2236 px screen with the texture slider already clipping at the bottom — rows need fixed height and spacing, not content-driven height.

**5. Every panel is built the same way.**
Grabber capsule on top, title, then either (a) a list with stroke/thumbnail preview and a `< Category >` stepper + search, or (b) labelled rows with small steppers and radial knobs (Curves: RGB `< >`, Master `< >`, ring knob 0–90). Same panel = same anatomy everywhere.
→ *Phone:* make one bottom-sheet component with fixed parts: grabber (drag to Half/Full), title with current value, search (when the list is long), rows. Today our LAYER EFFECTS card changes shape per effect, so controls land at different y positions each time.

**6. Values are shown next to the control.**
Every slider or knob prints its number (`70 %`, `0 pt`, `12 pt`, `90`). In `ipad04` the floating sliders are separate narrow columns, each with its value on top and a `+`/`−` stepper.
→ *Phone:* show the value inline on the chip row label (e.g. "Texture amount 55%"), not only at the slider knob. This also helps when the slider is partly off-screen.

**7. A quick-command layer for repeat actions.**
The Quick menu wheel (Ø 385 pt) and the Command controller (≈182×170 pt) keep frequently used commands one gesture away without leaving the canvas. Both are opt-in overlays, customizable, and do not occupy permanent space.
→ *Phone:* do **not** copy the wheel at 385 pt (it is 93 % of a 412 dp screen width). Copy the idea with a long-press radial or a compact 4-item quick bar above the selection, sized ≤ 220 dp.

**8. Hints and feedback live at the bottom, briefly.**
The status bar is a 464×35 pt capsule at the bottom centre, hidden by default. It never covers the top controls.
→ *Phone:* keep our Undo toast at the top (we already moved it below the top bar for phone) but keep it out of the sheet header area. The Affinity position works because their bottom is free; ours is not while a sheet is open.

## 4. What not to copy at phone size

- **385 pt wheel and 182 pt command pad** — combine to overflow a 412 dp wide phone. Scale down or drop.
- **Two side rails at once** (100 pt total) — fine at 1366 pt; on 412 dp it would be 24 % of width. Use one edge rail at most, or our existing selection bar.
- **185 pt floating panels** — 45 % of a phone width and leave 227 dp of canvas; the bottom sheet is the right phone form for the same content.
- **iPad information density** (three panels open at once in `ipad01`) — the tablet hides it by size; on a phone it becomes clutter.

## 5. Where Ink Studio stands against these (from the closing pass, not re-checked now)

| Pattern | Affinity | Our app now | Gap |
|---|---|---|---|
| Canvas always visible | Floating bars, ≤50 pt | Edit sheet Half ≈ peek (~266 px), Full 92 % | Full hides the board → fix height options |
| Sticky header | Fixed top bar capsule | LAYER EFFECTS header + blend chips got cut at the edges | **Fix first**: sticky card header inside the sheet |
| One scroll area | Panel list scrolls only | Drag must start at x=67 inside the scroller; drags on chips/sliders do nothing | Make the whole sheet body drag-to-scroll except on active sliders |
| Selected state | Filled chip, colour | Chips differ only when selected | Filled vs outline chips; keep the row height fixed |
| Value inline | Every control prints its value | Value at slider only (partly clipped in the proof) | Print value in the row label |
| Repair for panels | Panels reopen where left | Sheet reopens at Half each time | Remember sheet state |

## 6. Suggested next step (small, checkable on the emulator)

1. Sticky card header + one scrolling area in the Edit sheet (fixes the cut header/chips from the closing pass).
2. Fixed 48 dp chip rows with filled selected state, values printed in row labels.
3. Board stays live in Full too: add a 60–70 % sheet height stop between Half and Full.

Each step is checked on the emulator at 1032×2236 with a screenshot before/after, as in the closing pass.

## 7. What was not verified

- The iPad app was not run. Facts come from the official diagram, the marketing screenshots and three pages; no video was watched.
- Panel behaviour ("reopens where you left it", snapping) comes from a tutorial transcript and the Help Center text, not from a measurement.
- Our app's current numbers in section 5 are from the previous closing pass, not re-measured in this turn.
- iPad width 1376 pt and 2 px/pt is an assumption that matches the measured 2752 px diagram; the marketing captures measure 1366 pt equivalent.
