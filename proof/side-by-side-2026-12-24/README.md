# Side-by-side check, 2026-12-24

Native Ink Studio Android against the web editor and the two approved mockup pages.
Each image in this folder is 834 px wide: the reference is on the left, the native
emulator capture is on the right, and a one-line note is at the bottom.
Every image has the same names as before. The raw captures are in `_src/`.

## References used

- **WEB**: `GBS-2805/motion-lab`, commit `85b67a2`, editor source `src/ink`.
  Ran from its Vite dev server and opened at
  `https://pv-e9ee122671db-agent37-e8912633-1e7a-4c85-83f3-d37d0cbe2979.freebuff.site/studio`
  (page `/studio`, board "My first board": added a Rectangle, opened Edit Item,
  Layers and Shapes, then closed the panel for the selection state).
  Captured at 393 × 852 in the web light theme.
- **MOCKUP**: the two mockup pages approved by Alfredo, rendered with the app's
  Jakarta and JetBrains Mono fonts: `bottompanel.html` and `wheels.html`.
- **NATIVE**: Ink Studio Android on the Android 15 emulator (1032 × 2236 px,
  393 dp wide). Light theme for the web pairs, dark theme for the mockup pairs.
  The native captures come from the proof folders `ui-check9` to `ui-check14`
  and one new capture taken after the selection bar fix.

## What the check found

One fix was needed, and it is in commit `39426c4`:

- **Selection action bar overflow.** The bar was wider than a 393 dp screen,
  so `Delete` was cut at the right edge and `More` was off screen.
  `SelectionActionBar` in `EditorChrome.kt` now fills the width and gives each
  action an equal share. All items from `PATH` to `More` are visible.

No other fix was made. Differences that remain are the settled native reskin
(see the notes below the table).

## Images

| File | Left reference | What it shows | Fix or reason it stays different |
| --- | --- | --- | --- |
| `tool-rows.png` | WEB `/studio` | Web: ASSETS and TOOLS corner wheels (Select, Pen Tool, Color Picker; Direct Select is a double-tap on Select). Native: Tools pill pop-up rows. | No fix. Settled reskin: the web uses gooey corner wheels; native uses pill pop-up rows. Tool names match, plus the new H1 tools. |
| `bottom-panel.png` | WEB `/studio` | Web bottom panel: Shapes tab with the tab row Import, Edit Item, Shapes, ... Motion. Native bottom panel: sheet header, tabs Edit, Layers, Styles, Library, Motion, More, tab content. | No fix. Settled reskin: tab names and sheet header (round back/close, "Vector / BOARD / NODE"). Sheet grab handle, tab row, rounded cards and section labels match. |
| `edit-tab-cards.png` | WEB `/studio` | Web Edit Item tab: RECT card, Corner Radius, Fill Color, Stroke Weight, Transform, Opacity, Blend Mode. Native Edit tab cards: CORNER / SIDES / POINTS / INNER / ROTATE steppers, CORNERS card. | No fix. Settled reskin: native uses the compact stepper cards and a Layout / Style / Flow / Motion sub-tab row. Mono uppercase labels, steppers, chips and the radius slider match the web language. |
| `layers-panel.png` | WEB `/studio` | Web Layers tab: Artboard Frame presets and Scene Stack rows (name, type, opacity, blend). Native Layers tab: filter chips and rows with drag handle, type icon, name, type, opacity, eye, lock. | No fix. Settled reskin: native rows add a drag handle, a type icon and round eye/lock buttons, and group rows add Ungroup. Row text order (name, type, opacity) matches. |
| `selection-bar.png` | WEB `/studio` | Web selection: corner brackets and a rotate dot, action bar with Edit, Duplicate, Delete. Native: corner dots, rotate wheel, action bar PATH, Edit, Repeat, Color, Fade, Nudge, Copy, Delete, More. | **Fix in `39426c4`**: the bar used to be wider than the screen (Delete cut, More off screen). It now gives each action an equal share of the width. Native keeps more actions than the web's three; that is the settled reskin. |
| `rotation-wheel.png` | WEB `/studio` (zoom on the selection box and handle) | Web: rotate handle is a dot on a stem above the selection box. Native: rotate wheel HUD above the selected triangle, with the shape and its corner dots visible. | No fix in this pass. The web has no rotation wheel, so there is no web twin. The HUD placement was fixed in `7b2e5f6`. |
| `wrap-card.png` | MOCKUP `bottompanel.html` (shape panel, colour open) | Native WRAP card in the Edit tab. | No web twin. Mockup card language: 24 radius card, mono uppercase label, chips, stepper. Native matches. |
| `links.png` | MOCKUP `bottompanel.html` (shape panel 01) | Native LINKS card with the file name row and the red MISSING state, plus the MISSING LINK badge on the board. | No web twin. Mockup card and row language; native matches. |
| `preflight.png` | MOCKUP `bottompanel.html` (animation panel 03) | Native PREFLIGHT sheet: Missing link with Embed copy / Ignore, Missing font with Use Sans / Ignore, Cancel export. | No web twin. Mockup row, toggle and slider language; native matches. |
| `lasso.png` | MOCKUP `wheels.html` (left column 01) | Native LASSO OPTIONS card: Freehand, Polygon, New, Add, Subtract. | No web twin. Mockup chip and card language; native matches. |
| `pencil.png` | MOCKUP `wheels.html` (left column 01) | Native PENCIL OPTIONS card: width, taper. | No web twin. Mockup chip and card language; native matches. |
| `brush.png` | MOCKUP `wheels.html` (left column 01) | Native BRUSH OPTIONS card: width, taper. | No web twin. Mockup chip and card language; native matches. |
| `magic-wand.png` | MOCKUP `wheels.html` (left column 01) | Native WAND OPTIONS card: tolerance stepper. | No web twin. Mockup chip and card language; native matches. |
| `paint-bucket.png` | MOCKUP `wheels.html` (left column 01) | Native BUCKET OPTIONS card: tolerance stepper and fill note. | No web twin. Mockup chip and card language; native matches. |
| `photo-card.png` | MOCKUP `bottompanel.html` (colour-open panel 02) | Native PHOTO card with the crop frame and adjustments. | No web twin. Mockup shape and colour card language; native matches. |
| `layer-effects.png` | MOCKUP `wheels.html` (left column 01) | Native LAYER EFFECTS card: Blur radius, Grain amount, Grain size, TEXTURE chips, blend chips, Texture amount. | No web twin. Mockup toggle and pill-slider cards; native sliders use the same pill track, fill and thumb. |
| `boolean-card.png` | MOCKUP `bottompanel.html` (animation panel 03) | Native BOOLEAN card: Unite, Subtract, Intersect, Exclude, Trim, Divide. | No web twin. Mockup chip and card language; native matches. |
| `all-corners.png` | MOCKUP `wheels.html` (left column 01) | Native CORNERS card: TL / TR / BR / BL, ALL CORNERS with Mixed and +/-, Link, Round, Smooth, RADIUS slider. | No web twin. Mockup stepper and slider language; native matches. |
| `group-rows.png` | MOCKUP `bottompanel.html` (animation panel 03) | Native group row: chevron, group icon, name, GROUP · 2 LAYERS, Ungroup, lock, eye. | No web twin. Native keeps the group row inside the native Layers tab (see `layers-panel.png`). |

## `_src/` raw captures

- `web_selection_bar.png` — web selection box, rotate handle and action bar (the board at rest).
- `web_edit_item.png` — web bottom panel, Edit Item tab, scrolled a little.
- `web_layers.png` — web bottom panel, Layers tab, scrolled to the Scene Stack row.
- `web_shapes_panel.png` — web bottom panel, Shapes tab (the default bottom panel).
- `mockup_bottompanel_01.png` to `mockup_bottompanel_04.png` — the four phone frames of `bottompanel.html`.
- `mockup_wheels_01.png` to `mockup_wheels_04.png` — the four phone frames of `wheels.html`.
- `nat_selection_bar.png` — native capture after the selection bar fix (triangle selected, rotate wheel above the shape, light theme).

## Limits

- The new controls (wrap card, links, preflight, lasso, pencil, brush, wand, bucket, photo card, layer effects, boolean card, all corners, group rows) have no web twin. The mockup pages draw only the shape bottom panel, the open colour wheel and the animation panel. For those controls the left image is the mockup language, not a mockup of the same control.
- The native captures are emulator captures, not a real phone.
- The native image on the right is a full phone screen; the web and mockup panels are 393 × 852 frames.

## Closing pass 2: sheet peek, toast, live board

Three faults from the phone review are fixed in the app (branch `feat/round2-screens`, 649 unit tests):

1. **The sheet hides the board.** A sheet opens at Peek or Half (never Full) and the height is remembered per tab. While a sheet is open, the single selected node and its corner dots are panned into the band of board above the sheet; the canvas zooms out only when the node cannot fit. Drag the handle up for Full.
2. **Toast over the top bar.** The toast sits above the open sheet, but never above the bottom of the 57 dp header, so Ink Studio / Studio / Explore stay visible even when the sheet is at Full.
3. **Corner dots while the CORNERS card is open.** The dim scrim over the board is removed, so the canvas above the sheet stays live and a corner dot can be dragged with the card open. An empty-canvas tap still closes the sheet.

Re-captured in this pass: `photo-card.png` (new raw capture `_src/nat_photo_card.png`: photo selected with its dots above the Half sheet, PHOTO card in view, no toast over the top bar).

Not yet re-captured: `all-corners.png`, `pencil.png`, `brush.png`, `links.png`, `wrap-card.png`, `preflight.png`, `layer-effects.png`, `boolean-card.png`. Those eight still show the previous build (sheet at Full, toast over the top bar). Re-capturing them is the next step.
