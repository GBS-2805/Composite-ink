# Open items — proof (2026-12-26)

Device: Pixel 7 emulator, Android 15 (API 35), 1032×2236, debug build `com.aistudio.inkstudio.mlabkx`.
Build: `./gradlew :app:assembleDebug :app:testDebugUnitTest` — exit 0, 665 tests, 0 failures, 0 errors, 0 skipped.
Release build: `./gradlew :app:assembleRelease` — exit 0. Version 1.1.3 (code 5).

## 1. Landing board slide timing (fixed)

Before the fix the saved default board on the device had the two `Recent boards` rows at
`staggerMs` 200 and 250. `MotionEngine.evaluateNodeAtTime` uses `timeMs - staggerMs * indexInScene`,
and the rows sit at layer index 23–30, so their delays were 4.6 s and 6.8 s — past the 2.4 s timeline.

The fix (`KitsRepository.createInitialScene`) moves the delay into the keyframe itself:

- `slideIn(from, to, delayMs = 0L)` writes keyframes at `delayMs` and `delayMs + 650`.
- Greeting 0–650 ms, Weekly report card 60–710 ms, Row One 200–850 ms, Row Two 250–900 ms.
- All landing-board layers now have `staggerMs = 0`.

Evidence:

| File | What it shows |
| --- | --- |
| `21-landing-preview-settled.png` | New debug build, interactive preview of the default board: status bar, greeting, hero card, both stat tiles, both Recent boards rows at rest, tip banner, nav bar. |
| `ArtboardSceneTest.landingBoardRowsSlideInOnTime` | Row/card `staggerMs` 0; rows sit 14 px below rest at t = 0; hold until 200 / 250 ms; land at 850 / 900 ms; rest at 2400 ms. |
| saved board JSON after fresh launch | Row One Y keyframes (200, 516) → (850, 502), Row Two (250, 594) → (900, 580), card (60, 152) → (710, 136), `staggerMs` 0 on all. |

## 2. G3 drag reorder

Layers sheet → Scene Stack. Before: `Tip Banner` sat above `Lilac Pebble`. Held the `Tip Banner` grip
(`Reorder Tip Banner`, 48 dp box at x 859–985) with a real touch DOWN, waited 1 s, moved down 258 px in
steps, then lifted.

| File | What it shows |
| --- | --- |
| `08-g3-before.png` | Rows before the drag: Tip Eyebrow, Tip Banner, Lilac Pebble. |
| `09-g3-dragging.png` | Row lifted under the grip while the finger is down. |
| `10-g3-after.png` | After drop: Lilac Pebble is above Tip Banner. |
| UI dump after the drag | `Reorder Lilac Pebble` at y 1624–1750, `Reorder Tip Banner` at y 1788–1914 (order swapped). |
| saved board JSON after the drag | `Tip Banner` at node 31, `Lilac Pebble` at node 32 (before: blob 31, Tip Banner 32). |

## 3. I5 linked and preflight badges

To get both states on a real board, two fields of the saved board were set on the device before a
force-stop and relaunch: `Greeting` (TEXT, frame 280×42) got a long text that overflows, and
`Amber Avatar` (ELLIPSE) got `linkTargetArtboardId = "ab-first"`.

| File | What it shows |
| --- | --- |
| `11-i5-dark.png` | Dark: red dashed outline and red alert pill on the Greeting frame; lavender link pill on the avatar. |
| `12-i5-light.png` | Light: same two badges with the light colours (#B3261E alert pill, #6A4CC0 link pill). |

The wrapped badge was not checked on the device (not asked).

## 4. Rows at 1.5 font scale

`adb shell settings put system font_scale 1.5`, force-stop and relaunch (later set back to 1.0).

| File | What it shows |
| --- | --- |
| `13-font15-launch.png` | Editor at 1.5 font. Top chips and bottom controls reflow without overlap. |
| `14-font15-layers.png` | Layers sheet rows: 52 dp rows hold the layer name and the `RECT · 100%` / `TEXT · 100%` line; eye, lock and grip stay inside the row; footer fits. |
| `15-font15-edit-top.png` | Edit tab, no selection: "No layer selected / BOARD · 402 × 874", LINKS card, POSITION & SIZE row all fit. |
| `17-font15-selected.png` | Layer rows at 1.5 font again after the sheet scrolls back; rows show name and type without clipping. |
| `19-font15-edit-selected.png` | Layer inspector: tab row, Outline text row, MASTER card fit. |
| `20-font15-selection-bar.png` | Selection (Smart 3) bar: Delete, Blend, Edit and the ••• button are all readable and not clipped. |

Small things seen at 1.5 font, not clipped rows: the sheet subtitle shortens with an ellipsis
(`BOARD / SCENE S…`, `INSPECTOR / BOA…`) and the footer line `1 LAYER SELECTED · BOARD · FRAME 01` is
tight. No sheet row cuts its label.

## 5. Web app (Vite dev server, `/`, 360 px viewport)

The web app is the Ink Studio screen in `src/ink` inside Motion Lab. Checked in the cloud browser
against the dev server (not a build).

| File | What it shows |
| --- | --- |
| `30-web-editor-360.png` | Board "My first board" opened; the QUICK TOUR card (Step 1 of 3) appears on first open. |
| `31-web-editor-clean-360.png` | After Skip: header, board poster, Add / Tools, and Undo / Redo / Fit / Layers / Frame all render. |
| `32-web-layers-360.png` | Layers sheet opens: tab strip and `Scene Stack (4)` with 4 rows and the `4 LAYERS · REORDER · HIDE · LOCK` footer. |
| `33-web-layer-selected-360.png` | Tapping the "First board" row opens the Layer inspector (Edit Item tab, position/size, constraints, fill). |

- Page errors: 0. Console errors: 0. Console warnings: the Canvas2D `getImageData` hint on first load only.
- No horizontal overflow at 360 px (`scrollWidth` = 360 on the board list and editor, 345 while the sheet is open).
- The web app keeps its own desktop-style UI: it does not have the one-finger picks (no G3 drag grip, no I5 badges, no 1.2 sheet rows with check marks). Reorder on the web is still the up/down arrow buttons.
