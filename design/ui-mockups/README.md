# Ink Studio — Android UI mockups (round 2)

Design proposals for the Ink Studio screens. They are plain HTML and CSS, on branch
`design/ui-mockups`, rebased on AI Studio's `origin/main` at `a938690`
("feat: add animation loop modes, PDF export, and gradient controls").
No file under `app/` is changed.

## Files

| File | What it is |
|---|---|
| `index.html` | The mockup board. A small inline script builds the thirty phones from one `SCREENS` array; the toolbar switches theme and width for all of them. |
| `mockup.css` | Shared styles. Dark and light tokens follow `ui/theme/Theme.kt` (Plus Jakarta Sans, JetBrains Mono; dark bg `#0A0A0C`, ink `#F2EEE6`, lavender `#E2B6F6`; light bg `#EFECE4`, ink `#121211`, lavender `#B583CE`; orange `#FF6A2B` / `#E75911`; cobalt `#638BFF` / `#2457D6`). |
| `fonts/` | Copies of `public/fonts/plus-jakarta-sans.ttf` and `jetbrains-mono.ttf` so the page works offline. |

## Variants

Every screen is the same screen at every setting. The page switches all thirty at once.

| Setting | Values |
|---|---|
| Theme | `dark` (default), `light` — toolbar switch or `html[data-theme]` |
| Width | `320`, `343`, `393` (default), `430` px — toolbar switch or `html[data-w]`; height stays 852 px |
| Artboard scale | 238 px base scaled with `--k`: 320 → .80, 343 → .87, 393 → 1, 430 → 1.03 |

Deep links: `index.html?theme=light&w=320` (also `?theme=dark`, `w=343`, `w=430`).

Width rules that matter:

- **Tabs:** smaller padding and type at 343 and 320 so all six tabs stay on one row.
- **Board strip:** the strip is right-aligned like `ArtboardSwitcherStrip`; board names
  cap at 124 px and tighten to 96 / 74 px at 343 / 320 so the strip fits next to the play button.
- **Library:** sub-chips wrap at every width; the source chip drops its "7 sources"
  count at 343 and 320; quick tiles drop from 50 to 46 px at 343 and 320.
- **Export:** the board preview becomes a stacked strip (boards row above the meta line)
  at 343 and 320; the sheet starts at 148 px, and at 128 px for 343 and 320.
- **Inspector / Motion sheets:** start at 232 / 148 px, and Motion drops to 132 px at 343 and 320.
- **Pen mode:** mode buttons tighten at 343 and 320; `PEN`, point count, Open, Close and
  Done fit in one bar at 320.
- **Nudge pad:** 188 px wide, 178 px at 320; it floats over the artboard on purpose.
- **Player / Flow map:** the player bar tightens its gaps at 343 and 320; the 320 player
  screen zooms up 6% to keep the stage readable.
- **First run:** the spotlight hole follows the Tools pill with `--hx`, so the ring and
  the dim hole stay on the pill at every width.
- **Pop-ups with more chrome:** screens 15–17 stack the pop-up above the quick bar, the
  pills and the dock. The pop-up and the nudge pad never show together (screen 17).
- **Text editing:** the keyboard is 296 px tall; keys share the row width with 4 px gaps
  at every width, and the artboard shrinks to 74% above the keyboard.
- **Round-3 sheets:** Layers, Settings, the colour picker and the text Inspector start at
  148 px (128 px at 343 and 320). The text Inspector starts at 160 px (140 px) to fit the
  typography card.
- **Round-4 sheets:** the boards manager starts at 148 px (128 px at 343 and 320); the
  frame picker and Shapes use the Library sheet frame. Frame cards drop their mini phone
  outline at 320 so the real frame name fits. Export (08) has no preview strip, so the
  format pull-down fits at every width. The updated Export sheet (28) drops its preview
  strip to 56 px at 343 and 320. Pull-down rows are 34 px, 32 px at 343 and 30 px at 320.
  Shapes fits at 393 with a 52 px scrub card and an 8 px footer gap.

## Viewing it

Open `index.html` in any browser. While the Motion Lab Vite dev server runs on port 3000,
the file is served through Vite's `/@fs/` path:

`http://localhost:3000/@fs/<absolute path to ink-native/design/ui-mockups/index.html>`

Vite returns its SPA fallback for `/ink-native/...`, so use the `/@fs/` path until the
mockups are copied under `public/` or opened from disk.

## Screens (in order)

1. **Canvas — the calm studio.** App bar (Ink Studio, theme, share, more), then AI Studio's
   board switcher strip: `My first board 7` (active), `Launch flow 4`, a `+` circle and a
   lavender play circle for the prototype. The quick bar names the layer (`CARD`) and
   offers Duplicate, Group, Nudge pad and Delete. One dock: Undo, Redo, Fit, Layers, Frame.
   The old `MY` chip is gone.
2. **Pen mode — never hide the exit.** Mode bar `PEN · 2 pts` with Open, Close and one
   filled Done. The Tools pill stays visible in a lavender Pen state. Answers the
   "can't exit vector mode" bug (code fix in `StudioViewModel.kt` and `VectorCanvasView.kt`).
3. **Inspector · Layout — scrub, do not type.** Tabs with Edit on, then the new
   Layout / Style / Flow / Motion sub-tabs. Layer summary row, 2 × 2 scrub chips
   (X 24, Y 214, Width 148, Height 92, each with − / +), then six align buttons.
4. **Inspector · Style — fill, gradient, repeat.** Fill & Stroke card (fill swatch, hex,
   opacity slider, stroke), gradient card with a three-stop bar and stop chips
   (`#171614 0%`, `#FF6A2B 64%` selected, `#E2B6F6 100%`), then Style & Repeat:
   Copy style, Paste style, Grid ×3, Radial ×6.
5. **Inspector · Flow — link a layer to a board.** Target tiles (`Launch flow` Board 2,
   `← Back`), trigger chips (Tap, Swipe L, Swipe R, Auto), transition chips (Instant,
   Fade, Slide), auto-delay stepper (1200 ms) and the "Start prototype here" switch.
6. **Library — quick start and symbols.** Kits / Shapes / Images / Icons / Plug-ins /
   Frame filter row, Quick start with six tiles (Card, Button, Pill, Heading, Badge,
   Divider) and a "Stay open" pin, a Saved row with two symbol chips (Nav pill, Tag row),
   source + search, and four kit rows with preview, name, family chips, size and `+`.
7. **First run — coach marks, not a text modal.** A ring and "TOOLS" tag on the Tools
   pill, a card anchored below it, one idea per step, Skip / Next tip, 1 / 3 dots. The
   copy now covers the pills, the board strip and the Inspector tabs.
8. **Export — twelve formats in one pull-down.** Format field on PNG (`Still · 2×`), open
   pull-down list with all twelve formats (Poster, PDF, MP4, GIF, SVG, PNG, ZIP, AI, PSD,
   GSAP, Lottie, Board), each row with icon, name, kind and a check on PNG. No grid.
9. **Canvas · Nudge pad.** The selection quick bar is replaced by a floating D-pad:
   header with layer name and live `X 24 · Y 214`, up/down/left/right 44 px buttons with a
   `4 px step` centre chip, and Center / Layers buttons.
10. **Prototype player.** Full-screen player: close, board name and "Prototype · 1 of 3",
    Restart and hotspot toggle; three progress segments; the board with a TAP hotspot ring
    on the linked button; hint pill; bottom bar with play/pause, `0:00.6 / 0:02.0`, scrub
    slider and a Flow map chip.
11. **Flow map.** "3 boards, 2 links": START board, link chip rows (`Tap on Card`,
    `Slide →`), BOARD 2, `Swipe L on Hero` / `Fade →`, BOARD 3, a back-link row, a hotspot
    note, and "Test from start".
12. **Motion.** Playback chips (Loop on, Bounce, Once), Canvas overlays (Paths, Onion skin
    on, Links on), four one-tap presets (Rise & fade, Pop in, Slide left, Pulse), and a
    compact timeline with the LOOP chip, onion and paths toggles, a ruler, two keyframe
    lanes and a playhead.
13. **Canvas · Add pop-up (left side).** The `Add` pill opens a small floating menu of
    options right above it, with only the five asset sources that replace the left wheel:
    Shapes, Kits, Images, Icons and Plug-ins (icon and name per row). No title, no close
    button, no bottom panel. One tap opens the existing full sheet on that tab. The pill
    shows the accent state and an up chevron; the canvas stays at full brightness.
14. **Canvas · Tools pop-up (right side).** The `Tools` pill opens the same options-only
    menu above it, with the six tools that replace the right wheel: Select, Direct Select,
    Pen, Curvature Pen, Text and Picker. The current tool (Select) has the accent row and a
    check. The old double-tap sub-modes are now their own rows, so each takes one tap. The
    pill shows the active tool name.

15. **Canvas · Tools pop-up, Pen on.** The Tools pop-up rises above the pills while the
    Pen mode bar stays at the top. Pen is checked in the list and the pill shows `Pen` in
    the hot state; picking another tool swaps the bar.
16. **Canvas · Add pop-up, layer selected.** The Add options list stacks above the quick
    bar, the pills and the dock, so the selection stays in view. The selection box and
    `CARD` label stay on the board.
17. **Canvas · Tools pop-up, pad was open.** Settles the corner: a pop-up and the nudge
    pad never stack. Tapping Add or Tools while the pad is open closes the pad first; the
    selection, pills and dock stay.
18. **Canvas · Blank board.** An empty board: one board pill (`First board 0`), a dashed
    placeholder that names Add and Tools, no quick bar, dimmed Undo / Redo / Layers and an
    off play button.
19. **Canvas · No selection.** No quick bar; a small hint pill (`Tap a layer to select`)
    sits in the quick-bar slot above the pills. Add, Tools and the dock stay active.
20. **Canvas · Text editing.** Keyboard up: a `TEXT` bar with `Editing title` and one
    filled Done, the edited title with a caret in a dashed accent box, and the keyboard
    instead of the pills and dock.
21. **Inspector · Text layer.** The same pinned Layout sub-tabs for a text layer: layer
    summary, 2 × 2 scrub grid, a Typography card (font, size and line, change) and a
    three-way text align row.
22. **Layers sheet.** Seven layer rows, each with a drag handle, type icon, name, type
    tag and eye / lock buttons. The selected row has the accent border and icon.
23. **Canvas · Nudge pad, multi-select.** The pad header reads `2 LAYERS` with shared
    X / Y; the card keeps its box and the second layer (the tab row) gets a dashed accent
    outline.
24. **Settings sheet.** Appearance (theme Dark / Light, dot grid), Editing (snap to
    guides, haptics), Help (replay first-run guide) and a dashed note that the wheel
    palette row is hidden while the corner wheels are off.
25. **Colour picker sheet.** Current colour with hex and `Pick`, a shade pad, a hue bar,
    an opacity slider, ten Ink preset swatches and `Apply fill`.
26. **Boards manager.** `Boards` sheet with `Workspace · 2 boards`: one card per board
    (thumbnail, name, size and layer count, `START` / `OPEN` badges, one `…` menu button),
    five template chips (Blank, Starter, Mobile app, Social poster, Dashboard), one filled
    `New board` and a ghost import button.
27. **Frame picker.** `Library · Frame`: the board name field with `Rename`, a Recent row
    (iPhone 15 Pro, iPhone 16), a Phone group (iPhone 15 Pro, iPhone 15 Pro Max, Google
    Pixel 8, Samsung Galaxy S24) and a Tablet group (iPad Pro 11-inch (M4), Galaxy Tab S9),
    each with its real size.
28. **Export · All boards.** The updated Export sheet: board preview, closed format field
    on PNG, PNG options (2× and Transparent), the scope row on `All boards · 2`, no
    playback chips for PNG, a busy line (`Writing one PNG · board 2 of 2`) and a dimmed
    `Exporting…` button. The footer names the scope. No format grid.
29. **Library · Shapes.** Shapes active in the filter row, its own Quick start and Saved
    rows, a `Basic shapes 12` source chip with `Search shapes`, the six real live shapes
    (Rectangle, Polygon, Ellipse, Star, Line, Organic Blob, Star picked) and an
    `Adjust · Star` card with scrub chips: Points 5, Inner 44%, Corner 8, Rotate 0°.
30. **Inspector · Shape.** A selected Star in the Layout sub-tab: layer summary with a
    star preview, the 2 × 2 X / Y / Width / Height scrub grid, then a `Shape · Live shape`
    card with the same scrub chips as screen 29: Corner 8, Sides 6, Points 5, Inner 44%
    and a full-width Rotate 0° chip. It is the Stage 3b target for shape layers.

Screens 13 and 14 show the Add / Tools quick pop-ups from the combined plan (Stage 1);
screens 15–17 show how the pop-up stacks with the Pen bar, the quick bar and the nudge
pad; screens 18–25 cover the canvas and sheet states listed under round 3; screens 26–30
close the set (boards manager, frame picker, updated Export, Shapes, Inspector · Shape).
They use `tray-add`, `tray-tools`, `pop-pen`, `pop-select`, `pop-nudge`, `blank`, `noselect`,
`text-edit`, `inspector-text`, `layers`, `nudge-multi`, `settings`, `picker`, `boards`,
`frames`, `export-all`, `shapes` and `inspector-shape` as their phone ids.

## Where each screen maps in Compose

| Mockup | Real files |
|---|---|
| 01 Canvas, 02 Pen mode, 09 Nudge pad | `MainActivity.kt`, `VectorCanvasView.kt`, `ui/components/TopBar.kt`, `ArtboardSwitcherStrip.kt`, `OnCanvasNudgePad.kt`, `GooeyToolWheel.kt`, `TimelinePocket.kt` |
| 03–05 Inspector (Layout, Style, Flow) | `ui/sheets/WebStudioSheet.kt`, `Pass6InspectorCards.kt`, `WebPanelsBAssets.kt`, `SheetColorPicker.kt` |
| 06 Library | `ui/sheets/HtmlBlockCatalogueTab.kt`, `WebPanelTabs.kt`, `WebPanelsBShared.kt` |
| 07 First run | `ui/components/FirstRunTipsOverlay.kt` |
| 08 Export | `ui/sheets/WebPanelsB.kt` (Export panel) |
| 10 Prototype player, 11 Flow map | `ui/components/PrototypePreviewOverlay.kt`, `PhoneFlowComponents.kt`, `engine/QuickFlowMath.kt` |
| 12 Motion | `ui/sheets/WebPanelsBAssets.kt` (motion controls), `TimelinePocket.kt` |
| 13 Add pop-up, 14 Tools pop-up | `MainActivity.kt`, `ui/components/EditorChrome.kt`, new `CanvasToolPop.kt` (anchored pop-up); asset picks open `WebStudioSheet.kt` (`SheetTab.SHAPES / KITS / IMAGES / ICONS / FIGMA`) |
| 15–17 Pop-up states (Pen, selection, pad) | `MainActivity.kt`, `EditorChrome.kt`, `CanvasToolPop.kt`, `OnCanvasNudgePad.kt` (pad and pop-up close each other) |
| 18 Blank board, 19 No selection, 20 Text editing | `MainActivity.kt`, `VectorCanvasView.kt`, `EditorChrome.kt` (text bar and keyboard insets) |
| 21 Text layer Inspector | `ui/sheets/WebPanelsBAssets.kt` (`WebLayerInspector`), `ui/components/TextTypographyCard.kt` |
| 22 Layers sheet | `ui/sheets/WebPanelsB.kt` (`WebLayersTab`) |
| 23 Multi-select nudge pad | `ui/components/OnCanvasNudgePad.kt` |
| 24 Settings sheet | `ui/sheets/WebPanelsB.kt` (`WebSettingsTab`, wheel palette row behind `WHEELS_ENABLED`) |
| 25 Colour picker sheet | `ui/sheets/SheetColorPicker.kt` (`SheetColorPickerDialog`) |
| 26 Boards manager | `ui/sheets/BoardsSheet.kt` (`BoardsSheetContent`), `data/KitsRepository.kt` (templates) |
| 27 Frame picker | `ui/sheets/WebPanelsB.kt` (`WebFrameTab`), `data/DeviceFrames.kt` |
| 28 Export · All boards | `ui/sheets/WebPanelsBAssets.kt` (`WebExportTab`), `data/ExportFiles.kt`, `engine/SvgExporter.kt` |
| 29 Shapes sheet | `ui/sheets/WebPanelTabs.kt`, `ui/sheets/HtmlBlockCatalogueTab.kt` |
| 30 Inspector · Shape | `ui/sheets/WebPanelsBAssets.kt` (`WebLayerInspector` LAYOUT branch), `model/StudioModels.kt` (`SceneNode`: `cornerRadius`, `sides`, `pointsCount`, `innerRadius`, `rotation`) |

## Merge plan with AI Studio

AI Studio pushes to `Composite-ink` `main` (latest seen: `a938690`). This branch was
rebased onto that commit, so the mockup commits sit directly on top of it. Mockup work
stays in `design/ui-mockups/` only. When a direction is agreed, implementation goes on a
feature branch, rebased on the latest `origin/main`, and only then pushed to `main`.

## Checked / not checked

Checked in Chromium from this page, 240 renders (30 screens × 2 themes × 4 widths):

- Each phone was scripted at desktop viewport (so the page's narrow-screen zoom does not
  skew rects) for: any control past the phone edge; any control past its sheet or pop-up
  edge, above it or below its bottom; sheet content taller than its frame; any leaf
  element with clipped vertical or horizontal text under hidden overflow; a `.tabs` row
  wider than its box; the Flow map note touching the action bar; and pairwise overlap of
  every control (buttons, tabs, chips, tiles, cards, switches, steppers, D-pad keys, flow
  links, pop-up rows, pop-ups, pills, keyboard keys, layer rows and layer buttons, board
  cards, frame cards, shape tiles and the busy line). Round 4 adds one more rule: any leaf
  text element that reaches past the phone edge, or past its sheet, is a failure even when
  nothing hides the overflow. After the pull-down and parametric Shapes change the control
  list also covers `.select-field` and `.drop-row`. Result: `[]` at all 8 theme × width
  settings, 30 screens, 649 controls per setting.
- Overlaps kept on purpose: the first-run coach card over the dimmed artboard, the coach
  ring on the Tools pill, and the nudge pad over the artboard. These are excluded from the
  control overlap list; their own buttons are still checked for overlap.
- Fixed during the round-2 pass: Inspector · Style sheet was 17–25 px taller than its frame
  (rows-card rows 51 → 45 px, gradient card tightened); Library was 21 px over at 343
  (sub-chip, quick-start, card and search gaps tightened; quick tiles 46 px at 343);
  Export was 67 px over at 393/430 (sheet top 190 → 148 px, narrow top 156 → 128 px,
  preview strip 108 → 94 px, format tiles 56 → 52 px, section gaps tightened);
  "Get started" wrapped to two lines in the player CTA (now `white-space: nowrap`);
  the Flow map link dot sat under the first chip (link rows now indent 50 px);
  timeline keyframe diamonds covered the lane labels (first key moved 6% → 16%).
- Looked at: dark 393 shots of Canvas, Inspector Layout, Library, Export, Nudge pad,
  Prototype player, Flow map, Motion, all eleven round-3 screens and all four round-4
  screens (boards manager, frame picker, updated Export, Shapes); light 393 Canvas,
  Prototype player, Export, text editing, Layers and first run; light 320 colour picker,
  board manager, frame picker, updated Export and Shapes; light 430 Motion; light 343
  Library; and the two pop-up screens at dark 430 and 320 and light 320, 343, 393 and
  430. After the pull-down and parametric Shapes change: dark 393 and light 320 shots of
  Export, Export · All boards and Shapes again. For screen 30: dark 393 and 320, light
  320 and 430.
  Proof images: 240 PNGs at
  `proof/ui-mockups/variants/{dark,light}-{320,343,393,430}-{editor,pen,inspector,inspector-style,inspector-flow,library,firstrun,export,nudge,prototype,flowmap,motion,tray-add,tray-tools,pop-pen,pop-select,pop-nudge,blank,noselect,text-edit,inspector-text,layers,nudge-multi,settings,picker,boards,frames,export-all,shapes,inspector-shape}.png`
  in the workspace root (gitignored there). All 240 shots are checked by PNG size
  (432–433 at 320, 463–464 at 343, 531 at 393, 581 at 430, all 1151 px tall): 240 ok,
  0 bad. A capture call must set the 1700 px viewport first, or the page's
  narrow-screen rule scales the phone and the shot is cropped.

### Round 2 addendum: Add / Tools quick pop-ups (2026-12-22)

- Added screens `13 tray-add` and `14 tray-tools`: a small pop-up menu of options that
  rises from the Add or Tools pill, and picks on one tap. Three drafts: a full-width
  slide-up tray, then a pop-up card with a title and close button, then the final one —
  only the options, a plain floating list above the pill. No title, no close button, no
  bottom panel. Close: tap an option, the pill again, the canvas outside, or Back. The
  artboard copy now names Add and Tools instead of the corner wheels.
- Added `.quick-dock`, `.pop`, `.pop-left`, `.pop-right`, `.pop-grid`,
  `.pop-tile` (`.on`), `.pop-ico`, `.pop-name`, `.pop-check`, `.tray-pills`,
  `.tool-pill.open` and narrow rules for 343 and 320.
- Rows are icon + name, one per line: 5 for Add, 6 for Tools. The active tool has the
  accent row and a check. Fixed along the way: grid tiles shortened `Direct Select` and
  `Curvature Pen` to `Direct S…` and `Curvatu…`; the list shows both names in full at 320,
  343, 393 and 430 (seen in the shots).
- Check extended with `.pop`, `.pop-tile`, a "past pop-up" box rule, a horizontal-clip
  rule, and rules that the row text stays inside its tile and clear of the check; all 14
  screens at 8 settings returned `[]`.
- Proof: the 16 pop-up PNGs were taken again after the list change; the other 96 shots
  are unchanged (the artboard copy did not change in this pass).
- Toolbar: exercised earlier in round 1 (Light and 320 clicked; `data-theme`, `data-w`
  and the phone width updated). In round 2 the same listeners and `?theme=&w=` deep link
  code are unchanged; the check set `dataset.theme` / `dataset.w` directly.

### Round 3 addendum: canvas states, text editing, Layers, Settings, picker (2026-12-22)

- Added eleven screens: `15 pop-pen` (Tools pop-up over Pen mode), `16 pop-select` (Add
  pop-up over the selection quick bar), `17 pop-nudge` (Tools pop-up after the nudge pad;
  a pop-up and the pad never stack), `18 blank` (empty board), `19 noselect` (no
  selection), `20 text-edit` (typing with keyboard), `21 inspector-text` (text layer
  Layout tab), `22 layers` (Layers sheet), `23 nudge-multi` (multi-select nudge pad),
  `24 settings` (Settings sheet with the hidden wheel palette row), `25 picker` (colour
  picker sheet).
- Rules now drawn: a pop-up and the nudge pad are exclusive; the keyboard replaces the
  pills and dock; an empty board has no quick bar, dimmed Undo / Redo / Layers and an off
  play button; no selection shows a hint pill in the quick-bar slot.
- Screen 07 label changed from "Corner wheels" to "Add & Tools pills", and its copy
  names the options pop-up.
- Fixed in this pass: the text Inspector sheet was 29 px too tall at 393 and 430 (tall
  sheet top 196 → 160 px, narrow 180 → 140 px); the drag-handle icon had a stray `/>`
  in its attribute list and drew as `>` (seen in the Layers shot, fixed, then all shots
  were retaken).
- Check extended with `.key`, `.l-act`, `.layer-row`, `.kb-chip` and the new boxes
  (`.kb-row`, `.color-top`, `.note-line`, `.canvas-hint`, `.artboard-empty`, `.sv-pad`,
  `.hue-bar`, `.swatch-grid`). Result: `[]` at all 8 theme × width settings, 25 screens,
  524 controls each.
- All 200 proof PNGs were retaken after the fixes.

### Round 4 addendum: boards manager, frame picker, updated Export, Shapes (2026-12-22)

- Added four screens that close the set: `26 boards` (boards manager: board cards with
  thumbnail, size, layer count, START / OPEN badges and one menu; five template chips;
  New board), `27 frames` (frame picker: board name field, Recent row, Phone and Tablet
  groups with real device names and sizes), `28 export-all` (4 × 3 format grid with ZIP,
  AI and PSD, scope row on All boards · 2, PNG options, busy line, dimmed Exporting…
  button) and `29 shapes` (Shapes tab with its own Quick start and Saved rows, a source
  chip, search and a 3 × 2 grid of basic shapes).
- Names come from the app: templates from `KitsRepository` (Blank, Starter, Mobile app,
  Social poster, Dashboard card); frames from `DeviceFrames` (iPhone 15 Pro, iPhone 16,
  iPhone 15 Pro Max, Google Pixel 8, Samsung Galaxy S24, iPad Pro 11-inch (M4), Galaxy
  Tab S9).
- Fixed in this pass: the frame card name inherited uppercase and letter spacing from its
  wrapper, so every name read in capitals and "iPad Pro 11-inch (M4)" was cut with an
  ellipsis at 320 and 393 (rule scoped to the size line; real names now fit in full);
  the updated Export footer ran past the phone edge at 320 (right side now reads
  `PNG · 2 boards`).
- Check extended with `.board-card`, `.f-chip`, `.f-field`, `.shape-tile`, `.busy-line`
  and the new boxes, plus the leaf-text edge rule. Result: `[]` at all 8 theme × width
  settings, 29 screens, 656 controls each.
- All 232 proof PNGs were retaken after the fixes.
- Follow-up on the same day: Export format is now one pull-down list instead of a grid.
  `08 export` shows the field on PNG with the open list (12 rows: icon, name, kind, check);
  `28 export-all` shows the closed field with preview, PNG options, scope row, busy line
  and dimmed button. `29 shapes` now uses the six real shapes from `WebShapesTab`
  (`WEB_SHAPES`) and adds an `Adjust · Star` scrub card for the picked shape: Points,
  Inner radius, Corner, Rotate. Those map to the real `SceneNode` fields `pointsCount`,
  `innerRadius`, `cornerRadius` and `rotation` (plus `sides` for Polygon).
- Fixed in the follow-up: the Shapes sheet was 2 px taller than its frame at 393 and 430
  (scrub card 52 px, footer gap 8 px); the AI row used the AI glyph as its icon next to
  the name `AI`, so it now uses the pen icon.
- Check after the follow-up: `[]` at all 8 settings, 29 screens, 621 controls each. The 24
  proof shots for `export`, `export-all` and `shapes` were retaken (232 PNGs in total,
  0 missing); the other 208 shots did not change.
- Follow-up 2: added `30 inspector-shape` (Inspector · Shape). A selected Star in the
  Layout sub-tab: summary with a star preview, the 2 × 2 scrub grid, then a `Shape · Live
  shape` card with the same scrub chips as the Shapes sheet — Corner, Sides, Points,
  Inner and a full-width Rotate. These are the five Stage 3b parameters. The screen uses
  the tall Inspector sheet (top 160 px, 140 px at 343 and 320), like screen 21.
- Check after screen 30: `[]` at all 8 settings, 30 screens, 649 controls each. The 8
  proof shots for `inspector-shape` were added (240 PNGs in total, 0 missing).

Not checked: font scale above 1, long or translated labels, RTL, a real Android device,
and Android system bars. Those need a Compose pass on a device.
