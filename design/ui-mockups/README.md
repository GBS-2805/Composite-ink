# Ink Studio — Android UI mockups (round 1)

Design proposals for the most used Ink Studio screens. They are plain HTML and CSS,
on branch `design/ui-mockups`. No file under `app/` is changed.

## Files

| File | What it is |
|---|---|
| `index.html` | The mockup board: six 393 × 852 phones, each with a short "why" and change list. |
| `mockup.css` | Shared styles. Colours and fonts follow `ui/theme/Theme.kt` (Plus Jakarta Sans, JetBrains Mono, lavender `#E2B6F6`, orange `#FF6A2B`, cobalt `#638BFF`, bg `#0A0A0C`). |
| `fonts/` | Copies of `public/fonts/plus-jakarta-sans.ttf` and `jetbrains-mono.ttf` so the page works offline. |

## Viewing it

Open `index.html` in any browser. While the Motion Lab Vite dev server runs on port 3000,
the file is served through Vite's `/@fs/` path:

`http://localhost:3000/@fs/<absolute path to ink-native/design/ui-mockups/index.html>`

Vite returns its SPA fallback for `/ink-native/...`, so use the `/@fs/` path until the
mockups are copied under `public/` or opened from disk.

## Screens (in order)

1. **Canvas — the calm studio.** One top bar (board name, theme, share, more), one dock
   (Undo, Redo, Fit, Layers, Frame), one quick bar for the selected layer (named `CARD`,
   Duplicate, Group, Lock, Delete).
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

- **Checked:** all six phones rendered in Chromium at 393 × 852 (screenshots taken at 1.5×)
  in dark theme. A script checked each phone for controls past the frame edge and for
  clipped scroll boxes: none, except the artboard's own decorative orange blob, which is
  clipped on purpose by `overflow: hidden`.
- **Not checked:** light theme, widths 320 / 343 / 430, font scale above 1, long or
  translated labels, RTL, real Android system bars, and touch targets on a device.
