# Ink Studio — Android UI mockups (round 2)

Design proposals for the Ink Studio screens. They are plain HTML and CSS, on branch
`design/ui-mockups`, rebased on AI Studio's `origin/main` at `a938690`
("feat: add animation loop modes, PDF export, and gradient controls").
No file under `app/` is changed.

## Files

| File | What it is |
|---|---|
| `index.html` | The mockup board. A small inline script builds the twelve phones from one `SCREENS` array; the toolbar switches theme and width for all of them. |
| `mockup.css` | Shared styles. Dark and light tokens follow `ui/theme/Theme.kt` (Plus Jakarta Sans, JetBrains Mono; dark bg `#0A0A0C`, ink `#F2EEE6`, lavender `#E2B6F6`; light bg `#EFECE4`, ink `#121211`, lavender `#B583CE`; orange `#FF6A2B` / `#E75911`; cobalt `#638BFF` / `#2457D6`). |
| `fonts/` | Copies of `public/fonts/plus-jakarta-sans.ttf` and `jetbrains-mono.ttf` so the page works offline. |

## Variants

Every screen is the same screen at every setting. The page switches all twelve at once.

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

## Merge plan with AI Studio

AI Studio pushes to `Composite-ink` `main` (latest seen: `a938690`). This branch was
rebased onto that commit, so the mockup commits sit directly on top of it. Mockup work
stays in `design/ui-mockups/` only. When a direction is agreed, implementation goes on a
feature branch, rebased on the latest `origin/main`, and only then pushed to `main`.

## Checked / not checked

Checked in Chromium from this page, 96 renders (12 screens × 2 themes × 4 widths):

- Each phone was scripted at desktop viewport (so the page's narrow-screen zoom does not
  skew rects) for: any control past the phone edge; any control past its sheet edge, above
  the sheet or below its bottom; sheet content taller than the sheet; any leaf element with
  clipped vertical text (`scrollHeight > clientHeight` under hidden overflow); a `.tabs`
  row wider than its box; the Flow map note touching the action bar; and pairwise overlap
  of every control (buttons, tabs, chips, tiles, cards, switches, steppers, D-pad keys,
  flow links). Result: `[]` at all 8 theme × width settings.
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
  editor. Proof images: 96 PNGs at
  `proof/ui-mockups/variants/{dark,light}-{320,343,393,430}-{editor,pen,inspector,inspector-style,inspector-flow,library,firstrun,export,nudge,prototype,flowmap,motion}.png`
  in the workspace root (gitignored there).
- Toolbar: exercised earlier in round 1 (Light and 320 clicked; `data-theme`, `data-w`
  and the phone width updated). In round 2 the same listeners and `?theme=&w=` deep link
  code are unchanged; the check set `dataset.theme` / `dataset.w` directly.

Not checked: font scale above 1, long or translated labels, RTL, a real Android device,
and Android system bars. Those need a Compose pass on a device.
