# Board chrome proof — web vs native (393 × 852)

Source of truth for the chrome: web `src/components/SiteChrome.tsx`,
`src/ink/components/TopBar.tsx` (phone variant), `src/ink/components/VectorCanvas.tsx`
(artboard tags), `src/ink/App.tsx` (asset yard tab), `src/styles.css` (dark/light
tokens), and `src/ink/services/wheelSettings.ts` (`WHEEL_ACCENTS`). The web
preview was captured at 393 × 852 CSS px, DPR 3, with scrollbars hidden and
`prefers-reduced-motion: reduce`, after all 11 AI Sidebar iframes finished
loading. Native is the debug build on the 393 × 852 emulator (1032 × 2236
@2.625), dark theme, same 15-node board.

No release was built. The root web repo was not committed or pushed.

## Files

| File | Size | Content |
| --- | --- | --- |
| `01-full-pair-goo-web-vs-native.png` | 796 × 896 | 393 × 852 both sides, both wheels closed, Goo style, web left / native right |
| `02-full-pair-thermal-web-vs-native.png` | 796 × 896 | Same board, both wheels closed, Thermal style, web left / native right |
| `03-top-third-crop-web-vs-native.png` | 2376 × 1034 | 3× crop, screen y 0–330: top bars, MY chip, `MYDESIGNSYSTEM`, `First board` heading; panels 1179 px wide |
| `04-review-resource-crop-web-vs-native.png` | 958 × 869 | 3× crop, web x 236–393 y 300–575 (same region native): Selected resource → Review resource side → paragraph → Interaction notes → 3 rows; panels 471 px wide |

Thermal pair: web `wheelSettings.palette = "heat"`, native `wheelPalette = THERMAL`.
Goo pair: web `palette = "goo"`, native `wheelPalette = GOO`.

## Measured numbers (screen px at 393 × 852)

| Metric | Web | Native | Difference |
| --- | --- | --- | --- |
| Site bar (Motion Lab / Studio / Explore + theme) | y 0–56.8 (56 row + 1 px border) | y 0–57.0 (56 row + 1 dp border) | +0.2 |
| Phone artboard bar (back, name, theme/export/mode/share/more) | y 56.8–108.8, h 52 | y 57.0–109.0, h 52 | +0.2 |
| Board top y (artboard frame) | 122.75 (DOM rect) | 123.35 (57 + 795/2 − 350 × 0.946154) | +0.60 |
| Board bottom y | 786.85 | 785.65 | −1.19 |
| Board left edge x | 12.0 | 12.0 | 0 |
| Board right edge x | 382.0 (white pill clip ends 382.67 px) | 381.0 (white pill clip ends 381.0 px) | −1.0 |
| Heading baseline y (`First board`, 42 px) | 301.01 (`getStartPositionOfChar`); glyph rows 270.33–302.0 | 301.13 (123.35 + 187.9 × 0.946154); glyph rows 269.67–301.33 | +0.12 |
| MY chip x / y / size | x 12.0, y 130.75, 28.4 × 24, rx 7 | x 12.0 (pixel 12.3), y 131.3 (pixel 131.0), 28.4 × 24, rx 7 | x 0–0.3, y +0.3–0.6 |
| + button x / y / size | x 46.4, y 130.75, 24 × 24, rx 7 | x 46.4 (pixel 46.5), y 131.3, 24 × 24, rx 7 | x +0.1, y +0.6 |
| Accent lines inside + button (pixel bbox) | 51.33–65.33 × 135.67–149.67 | 51.33–65.33 × 136.0–150.0 | x 0, y +0.33 |
| Layers button x / y / size | none on web | chip x 341, y 592, 40 × 40; badge x 371, y 588, 14 × 14 | n/a |
| Asset yard tab x / y / size | x 361.6, y 359.3, 32 × 36 | x 361.0, y 359.1, 32 × 36 | −0.6, −0.2 |

Chrome type and boxes match web: Motion Lab 15 px / 500 / −0.15 px tracking with
a 10 px ink dot; Studio 13.5 px / 500 on `#1E2024`, ring `rgba(255,255,255,.1)`,
radius 7, px 10; Explore 13.5 px / 400 `#A4A4A8`; site theme Sun 16 px. Phone row:
back button 44 × 44 at x 12 with 22 px arrow (stroke 1.7); board name 14.5 px,
tracking 0.145 px, `#A4A4A8`, truncating to the available 95 px; right cluster
36 / 36 / 14 / 36 / 36 at gap 14, end padding 4, icons 21 px stroke 1.7; mode track
4 × 15 with 5 × 5 dot (goo `rgba(242,166,200,.55)` / `#C9A6E8`, heat
`rgba(255,50,60,.5)` / `#78D7FF`).

MY chip: accent fill (Goo `#C9A6E8`; Thermal amber `#F59E0B` per request), text
`MY` JetBrains Mono 10 px / 500 / 0.4 px tracking, `#13151A`, x 8 px inside the
chip, vertically centred. Plus chip: `#2C2C31`, 1 px `rgba(255,255,255,.12)`
stroke, 2 px round accent lines 6→18 px inside. Both hang 26 px above the board
and use the web 74 px canvas-local header guard (tagPush = 34).

## What changed

- **New `WebBoardChrome.kt`.** Draws `SiteChromeBar` (56 dp row + 1 dp border,
  web canvas/ink/muted/surface tokens, exact web SVG paths for Sun, arrow,
  download/upload, share, more dots) and `BoardPhoneHeader` (52 dp, exact web
  boxes and type). `WebBoardChromeTopBar` owns the board-name/artboards sheet
  (now shared with the MY chip), boards sheet, phone more dropdown, export/
  share sheet callbacks and the theme toggle. `TopBar.kt` now sends the CANVAS
  destination to this bar; `ArtboardsSheetContent` is shared instead of private.
- **`MainActivity.kt`.** Hides the Android status bar on the canvas so the site
  row starts at y 0; reserves 57 dp for the site row and hosts the board, block
  layers, wheels, bottom controls, MY chip row and tabs in the 393 × 795 area
  below it. The canvas background now uses the web canvas token (`#0E0E10` dark
  / `#F9F9F9` light). Adds `ArtboardTagRow` and `AssetYardTab` above the canvas.
  Old native header (status bar + "My first board" + zoom % + two circles) is
  gone.
- **`EditorChrome.kt` — layers chip moved.** The 40 × 40 layers control with its
  orange count badge keeps its glyph, count, click and test tag, but sits at
  `BottomEnd`, 220 dp above the bottom (top y 592, bottom y 632) and 12 dp from
  the right edge (x 341–381), 10 dp above the wheel box (top 642). It no longer
  overlaps the `Review resource side` pill, the heading or the paragraph.
- **Artboard tags + asset yard tab.** `ArtboardTagRow` copies web's SVG chips
  (accent MY chip + 6 px gap + `#2C2C31` add chip, add chip immediately adds a
  default artboard). `AssetYardTab` copies web's right-edge tab (`App.tsx`,
  `top-[38%]`, 32 × 36, rounded-l-xl, 15 px image icon); because Compose has no
  backdrop blur over a sibling, its dark fill is painted opaque with the same
  blurred colours measured on web (`#2B2C2E` over the white pill → `#1D1E21` at
  the right edge). It is wired to open the Images sheet.
- **Review resource paragraph (item 4) — cause found, block untouched.**
  The block viewport was already correct. Web DOM paragraph box: x 52.8,
  y 180.8, w 414.4, h 72, 14 px / 24 px line-height, letter-spacing normal;
  native WebView: same box and the same three wraps (`…files move between` /
  `…around the current` / `selection.`). Measured line-1 text width is 371.81 px
  on web and 372.11 px in the native WebView (Δ0.3 px), so no box-width or
  letter-spacing change was needed. The visible difference in the old crop was
  web's right-edge asset-yard tab covering the right end of line 1 from
  x 361.6 (`backdrop-blur` hides `predictable…`), while native had no tab and
  its old layers chip sat higher. With the asset-yard tab copied at the same
  position (and opaque fill on native so glyphs do not bleed through 90 % alpha),
  both crops show `Keep the resource tree …` cut at the same tab edge and the
  same line breaks.
- **Card attachment button (item 5) — no native change needed.** The white
  button under Weekly report is piece `umxpcq1l20` (AI Sidebar, iframe
  x 52.8 / y 56.4). On a fully loaded web page it renders the same
  `lucide-panel-left` 16 px icon as native; the old proof's plain white square
  was the web iframe not finished when that capture ran. The new web capture
  waits until all 11 iframes are complete and that icon exists, so both sides
  show the icon in `01`–`04`.
- **Two supporting parity fixes.** (1) `CanvasRenderer.drawArtboard` now matches
  web's frame (`fill="none"` when background is `transparent`, `stroke="none"`,
  rx 16) instead of drawing a visible border/tint, so the grid runs across the
  board like web. (2) `VectorCanvasView` applies keyframes only when playing or
  `currentTimeMs > 0`, matching web `VectorCanvas.tsx` line 1794; paused at t=0
  the heading uses base y 148 instead of keyframe y 160, which moves native's
  baseline from 312.3 to 301.13. Block scale, card/text rules, wheels and the
  bottom controls were not changed.

## What still differs

- **Fit zoom / 1 px width.** Web fit scale is `0.948718` (web layout width
  393.6 gives 370.0 px board width); native is `(393 − 24) / 390 = 0.946154`
  (369.0 px). Left edge and chips match within 0.6 px; native's right edge is
  1.0 px left (381 vs 382) and bottom is 1.2 px higher (785.65 vs 786.85).
- **Thermal accent.** Web `heat` palette uses cyan `#78D7FF` for the MY chip,
  add chip and mode dot. Native uses amber `#F59E0B` for the MY/add chips as
  requested ("thermal wheels = amber/orange"); the top bar mode dot follows web
  (`#78D7FF` dot, `rgba(255,50,60,.5)` track). Web thermal MY is cyan, native
  thermal MY is amber in `02`.
- **Layers button.** Web has no layers button over the board. Native keeps the
  40 × 40 control (orange `15` badge) at bottom-right above the wheels, so it
  appears only on the native side of `01`/`02`.
- **Asset yard tab.** Copied because it is part of web's chrome and the actual
  cause of the paragraph line-1 crop; native opens the Images sheet, while web
  opens its asset-yard panel.
- **Grid dots.** Native's dot field is slightly bolder (radius/alpha) and has a
  different phase than web's pattern; this was already the case before this
  job and the block scale was not touched.
- **Text weight.** Kicker `MYDESIGNSYSTEM` is ~3 px narrower on native
  (160.7 px vs 164.0 px) and heading glyphs sit 0.7 px higher at the pixel
  threshold; both use the same accepted synthetic-bold Jakarta text rules.
- **Android gesture bar** remains visible at the bottom centre on native; web
  has none.
- **Web modal/dropdown styling.** The copied phone bar opens the existing
  native Material sheets (Boards, Artboards, Export, Share, Images) and dropdown
  menu; their panels are not part of this closed-wheels proof.

## Checks run

- `cd ink-native && JAVA_HOME=/tmp/jdk21 ANDROID_HOME=/tmp/android-sdk ./gradlew assembleDebug testDebugUnitTest --no-daemon` — BUILD SUCCESSFUL, exit 0
- `cd /workspace/chats/e9ee122671db3b1c011c85e1 && npx tsc --noEmit` — exit 0
- Native API 35 emulator (393 × 852): installed debug APK, launched Goo and
  Thermal from saved profile, waited 46 s for live blocks and wheels, captured
  with `adb exec-out screencap -p`.
