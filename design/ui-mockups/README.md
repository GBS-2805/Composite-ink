# Ink Studio — Android UI mockups (round 1)

Design proposals for the most used Ink Studio screens. They are plain HTML and CSS,
on branch `design/ui-mockups`. No file under `app/` is changed.

## Files

| File | What it is |
|---|---|
| `index.html` | The mockup board: one toolbar (theme + width), then six phones, each with a short "why" and change list. |
| `mockup.css` | Shared styles. Dark and light tokens follow `ui/theme/Theme.kt` (Plus Jakarta Sans, JetBrains Mono; dark bg `#0A0A0C`, ink `#F2EEE6`, lavender `#E2B6F6`; light bg `#EFECE4`, ink `#121211`, lavender `#B583CE`; orange `#FF6A2B` / `#E75911`; cobalt `#638BFF` / `#2457D6`). |
| `fonts/` | Copies of `public/fonts/plus-jakarta-sans.ttf` and `jetbrains-mono.ttf` so the page works offline. |

## Variants

Every screen is the same screen at every setting. The page switches all six at once.

| Setting | Values |
|---|---|
| Theme | `dark` (default), `light` — toolbar switch or `html[data-theme]` |
| Width | `320`, `343`, `393` (default), `430` px — toolbar switch or `html[data-w]`; height stays 852 px |
| Artboard scale | 238 px base scaled with `--k`: 320 → .80, 343 → .87, 393 → 1, 430 → 1.03 |

Deep links: `index.html?theme=light&w=320` (also `?theme=dark`, `w=343`, `w=430`).

Width rules that matter:

- **Tabs:** smaller padding and type at 343 and 320 so all six tabs stay on one row.
- **Library:** sub-chips wrap at 343; at 320 they tighten to stay on one row. The source
  chip drops its "7 sources" count at 343 and 320 to keep search on the same row.
- **Export:** the board preview becomes a stacked strip (boards row above the meta line)
  at 343 and 320, and the sheet starts higher (156 px).
- **Pen mode:** mode buttons tighten at 343 and 320; `PEN`, point count, Open, Close and
  Done fit in one bar at 320.
- **First run:** the spotlight hole follows the Tools pill with `--hx`, so the ring and
  the dim hole stay on the pill at every width.

## Viewing it

Open `index.html` in any browser. While the Motion Lab Vite dev server runs on port 3000,
the file is served through Vite's `/@fs/` path:

`http://localhost:3000/@fs/<absolute path to ink-native/design/ui-mockups/index.html>`

Vite returns its SPA fallback for `/ink-native/...`, so use the `/@fs/` path until the
mockups are copied under `public/` or opened from disk.

## Screens (in order)

1. **Canvas — the calm studio.** One top bar (Ink Studio, theme, share, more), one board
   row with a `+ Board` add button and one active board switcher pill, one dock
   (Undo, Redo, Fit, Layers, Frame), one quick bar for the selected layer (named `CARD`,
   Duplicate, Group, Lock, Delete). Round 1 first had a `MY` group chip next to the board
   pill; it read as a second board name, so it is gone.
2. **Pen mode — never hide the exit.** A mode bar shows `PEN · 2 pts` with Open, Close and
   one filled Done. The Tools pill stays visible in a lavender Pen state. Answers the
   "can't exit vector mode" bug: the code fix is in `StudioViewModel.kt` and
   `VectorCanvasView.kt`; this makes the state obvious.
3. **Inspector sheet — property cards.** Title "Weekly report" with "Inspector · Card"
   context, one tab row, layer summary row, 2 × 2 position/size fields and one
   Fill & Stroke card (swatch, opacity slider, stroke width).
4. **Library — blocks you can see.** Kits, Shapes, Images, Icons, Plug-ins, Frame filter
   row; one source selector and search field; big rows with a preview, name, family chips,
   size and a lavender `+`.
5. **First run — coach marks, not a text modal.** An alternative to the centred
   `FirstRunTipsOverlay` card: a ring and "TOOLS" tag on the Tools pill, a card anchored
   below it, one idea per step, Skip / Next tip, 1 / 3 dots.
6. **Export — one clear finish.** Board preview strip, format tiles (PNG, SVG, MP4,
   Lottie) with real options inside each tile, scope chips (This board / All boards /
   2× · 780 × 1400), one primary Share button. MP4 has a home for AI Studio's planned
   1080p export work.

## Where each screen maps in Compose

| Mockup | Real files |
|---|---|
| 01 Canvas, 02 Pen mode | `MainActivity.kt`, `VectorCanvasView.kt`, `ui/components/TopBar.kt`, `GooeyToolWheel.kt`, `TimelinePocket.kt` |
| 03 Inspector | `ui/sheets/WebStudioSheet.kt`, `WebPanelsBAssets.kt`, `SheetColorPicker.kt` |
| 04 Library | `ui/sheets/HtmlBlockCatalogueTab.kt`, `WebPanelTabs.kt`, `WebPanelsBShared.kt` |
| 05 First run | `ui/components/FirstRunTipsOverlay.kt` |
| 06 Export | `ui/sheets/WebPanelsB.kt` (Export panel) |

## Merge plan with AI Studio

AI Studio pushes to `Composite-ink` `main` (latest seen: `294e00f`, Gradle upgrade plus
`FirstRunTipsOverlay.kt`). This branch was cut from that commit. Mockup work stays in
`design/ui-mockups/` only. When a direction is agreed, implementation goes on a feature
branch, rebased on the latest `origin/main`, and only then pushed to `main`.

## Checked / not checked

Checked in Chromium from this page, 48 renders (6 screens × 2 themes × 4 widths):

- Each phone was scripted for: any element past the phone edge; any sheet element past
  the sheet bottom or right edge; sheet content taller than the sheet; any box with
  `scrollWidth`/`scrollHeight` larger than its client box (clipped text or tiles); overlap
  between the artboard and the bottom controls; overlap between the export preview text
  and the mini boards; and pairwise overlap of every control (buttons, tabs, chips, fields,
  cards). Result: no issues at any of the 8 theme × width settings. The only overlap kept
  on purpose is the first-run coach card over the dimmed artboard, which is a modal.
- Fixed during the pass: sheet titles clipped 2 px of descenders at every width (line
  height raised); the Library preview tile overflowed by 3 px; at 320/343 the Export sheet
  was taller than its frame (preview strip restacked, section gaps tightened; at 320 the
  Library sub-chips now fit one row); at 430 the artboard touched the quick bar (scale
  1.08 → 1.03).
- Looked at: light and dark shots for 393, plus 320, 343 and 430 shots of the screens
  that reflow most (Library, Export, Pen, First-run, Inspector, Canvas). Proof images:
  `proof/ui-mockups/variants/{dark,light}-{320,343,393,430}-{screen}.png` in the workspace
  root (gitignored there).
- Toolbar: clicked Light and 320; `data-theme`, `data-w` and the phone width updated.

Not checked: font scale above 1, long or translated labels, RTL, a real Android device,
and Android system bars. Those need a Compose pass on a device.
