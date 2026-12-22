# Ink Studio — Android UI mockups (round 2)

Design proposals for the Ink Studio screens. They are plain HTML and CSS, on branch
`design/ui-mockups`, rebased on AI Studio's `origin/main` at `a938690`
("feat: add animation loop modes, PDF export, and gradient controls").
No file under `app/` is changed.

## Files

| File | What it is |
|---|---|
| `index.html` | The mockup board. A small inline script builds the fourteen phones from one `SCREENS` array; the toolbar switches theme and width for all of them. |
| `mockup.css` | Shared styles. Dark and light tokens follow `ui/theme/Theme.kt` (Plus Jakarta Sans, JetBrains Mono; dark bg `#0A0A0C`, ink `#F2EEE6`, lavender `#E2B6F6`; light bg `#EFECE4`, ink `#121211`, lavender `#B583CE`; orange `#FF6A2B` / `#E75911`; cobalt `#638BFF` / `#2457D6`). |
| `fonts/` | Copies of `public/fonts/plus-jakarta-sans.ttf` and `jetbrains-mono.ttf` so the page works offline. |

## Variants

Every screen is the same screen at every setting. The page switches all fourteen at once.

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
8. **Export — nine formats, one finish.** 3 × 3 format grid (Poster, PDF, MP4, GIF, SVG,
   PNG selected, GSAP, Lottie, Board), PNG options (1× / 2× / 3×, Transparent), Playback
   chips (Loop, Bounce, Once), scope picks (This board / All boards · 2) and Share PNG.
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

Screens 13 and 14 show the Add / Tools quick pop-ups from the combined plan (Stage 1).
They use `tray-add` and `tray-tools` as their phone ids.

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

## Merge plan with AI Studio

AI Studio pushes to `Composite-ink` `main` (latest seen: `a938690`). This branch was
rebased onto that commit, so the mockup commits sit directly on top of it. Mockup work
stays in `design/ui-mockups/` only. When a direction is agreed, implementation goes on a
feature branch, rebased on the latest `origin/main`, and only then pushed to `main`.

## Checked / not checked

Checked in Chromium from this page, 112 renders (14 screens × 2 themes × 4 widths):

- Each phone was scripted at desktop viewport (so the page's narrow-screen zoom does not
  skew rects) for: any control past the phone edge; any control past its sheet or pop-up
  edge, above it or below its bottom; sheet content taller than its frame; any leaf
  element with clipped vertical or horizontal text under hidden overflow; a `.tabs` row
  wider than its box; the Flow map note touching the action bar; and pairwise overlap of
  every control (buttons, tabs, chips, tiles, cards, switches, steppers, D-pad keys, flow
  links, pop-up rows, pop-ups and pills). Result: `[]` at all 8 theme ×
  width settings, including the two pop-up screens.
- Overlaps kept on purpose: the first-run coach card over the dimmed artboard, the coach
  ring on the Tools pill, and the nudge pad over the artboard. These are excluded from the
  control overlap list; their own buttons are still checked for overlap.
- Fixed during the pass: Inspector · Style sheet was 17–25 px taller than its frame
  (rows-card rows 51 → 45 px, gradient card tightened); Library was 21 px over at 343
  (sub-chip, quick-start, card and search gaps tightened; quick tiles 46 px at 343);
  Export was 67 px over at 393/430 (sheet top 190 → 148 px, narrow top 156 → 128 px,
  preview strip 108 → 94 px, format tiles 56 → 52 px, section gaps tightened);
  "Get started" wrapped to two lines in the player CTA (now `white-space: nowrap`);
  the Flow map link dot sat under the first chip (link rows now indent 50 px);
  timeline keyframe diamonds covered the lane labels (first key moved 6% → 16%).
- Looked at: dark 393 shots of Canvas, Inspector Layout, Library, Export, Nudge pad,
  Prototype player, Flow map and Motion; light 393 Canvas, Prototype player and Export;
  dark 393 Flow map; light 320 Motion; light 430 Motion; light 343 Library; light 393
  editor; and the two pop-up screens at dark 393, 430 and 320, light 320, 343, 393 and
  430.
  Proof images: 112 PNGs at
  `proof/ui-mockups/variants/{dark,light}-{320,343,393,430}-{editor,pen,inspector,inspector-style,inspector-flow,library,firstrun,export,nudge,prototype,flowmap,motion,tray-add,tray-tools}.png`
  in the workspace root (gitignored there). All 112 shots were retaken for this addendum
  and checked by PNG size (expected 432 / 463 / 531 / 581 × 1150 px): 112 ok, 0 bad. A
  capture call must set the 1700 px viewport first, or the page's narrow-screen rule
  scales the phone and the shot is cropped.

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

Not checked: font scale above 1, long or translated labels, RTL, a real Android device,
and Android system bars. Those need a Compose pass on a device.
