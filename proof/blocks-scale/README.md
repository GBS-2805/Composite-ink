# Board blocks scale and clip proof — web vs native

Source of truth for the blocks: web `src/ink/components/LKLayer.tsx`,
`src/ink/components/VectorCanvas.tsx` (TEXT and CARD rules), and the live block
HTML (AI Sidebar `beui-ai-sidebar`, 520 × 325 CSS viewport). No release was built.

## Files

| File | Size | Content |
| --- | --- | --- |
| `01-both-wheels-closed-goo.png` | 796 × 896 | 393 × 852 dp both sides, both wheels closed, Goo style, 15-node board, web left / native right |
| `02-both-wheels-closed-thermal.png` | 796 × 896 | Same board, both wheels closed, Thermal style, web left / native right |
| `03-review-resource-crop-web-vs-native.png` | 958 × 869 | 3× crop, 471 px wide panels (≥ 400 px): Selected resource → Review resource → paragraph → Interaction notes → 3 rows, web left / native right |
| `04-weekly-report-card-crop-web-vs-native.png` | 1336 × 566 | 3× crop, 660 px wide panels: full Weekly report card, web left / native right |

All pairs are 393 × 852 dp, dark theme, same board name (`My first board`),
both wheels closed. Web fit zoom is `0.948718`; native's zoom pill shows `94%`
(0.94) — the same fit zoom up to the 0.9 % rounding difference. All captures
except the thermal pair use the Goo palette; the thermal pair uses web
`wheelSettings` palette `heat` and native `wheelPalette=THERMAL`.

## Same board on both sides

The board has 15 nodes: 4 base nodes (`kicker_12e4c55`, `heading_15ab5ec`,
`card_43d21ce`, `blob_991873a`) plus 11 exploded AI Sidebar pieces
(`umxpcq1l20`–`umxpcq1l210`, each `htmlBlockId=beui-ai-sidebar`, original block
at x 210, y 100, w 420, h 640, blockW 420, blockH 640). The web preview
originally held only the 4 base nodes; the same 11 pieces were written into its
localStorage board (`ink-studio-board-v1`, `buId:'ai-sidebar'`,
`pieceClip:{x,y,w,h}`) so the comparison is the same 15-node state, not the
old 4-node web board.

Piece nodes extend past the right edge of the 390-wide artboard
(pieces start at world x 252.8 with w 334, plus `Draft` at x 554.9). Three row
pieces have `clip.y` 342, 378 and 414, below the 325 CSS px iframe height.
Web therefore paints those three rows as blank white pills, and native now
matches that blank-pill state instead of drawing the row text.

## What changed

- **`BlockAtomsEngine.kt` — web 520 × 325 viewport scale.**
  `ScaledPieceContainer` now lays the WebView out at the fixed web iframe size
  520 × 325 CSS px (× density), scales uniformly by `w / (clip.w × density)`
  from the top-left pivot, and translates by
  `(-clip.x × density × scale, -clip.y × density × scale)`. `ScaledBlockContainer`
  does the same fixed 520 × 325 layout with non-uniform
  `scaleX = w / 520`, `scaleY = h / 325`.
  Before this change the child was laid out at 520 × (520 × h / w) and clipped
  with the raw `clip.x` / `clip.y` numbers as world coordinates, so the HTML
  rendered about 520 / 420 ≈ 1.24× too large and cropped at the wrong place.
  It now uses the same transform as web `LKLayer.tsx`
  (`translate(-clip.x·s, -clip.y·s) scale(s)`, origin `0 0`).
- **`VectorCanvasView.kt` — node and board clipping.** Added `.clipToBounds()`
  to the board overlay Box and to the block inner Box. Blocks are clipped to
  their node bounds and the board clips everything at the artboard edge.
- **`CanvasRenderer.kt` — text and card parity.**
  TEXT nodes now use Jakarta/Mono, collapsed whitespace, web tracking
  (`0.08em` under 16 px, `-0.025em` above), and baseline `fs × 0.95`.
  CARD nodes now use the web card rules: `#18181B` / `#52525B` / `#EB631B`
  by fillHex, 17 world px Jakarta Bold title at y 34 with `-0.02em`, 11.5 world
  px subtitle with 15.525 world px line-height, 11 world px JetBrains Mono Bold
  action at `h - 15` with `->` normalised to `→`, padX 18 (12 when w < 130),
  eyebrow and compact-button rules.
  The bundled `plus_jakarta_sans.ttf` and `jetbrains_mono.ttf` are static
  Regular (weight 400). `CanvasJakarta` / `CanvasMono` are single-weight
  families so Compose synthesizes bold for 600/700 the way the browser does.
  Action tracking was set to 0 and subtitle tracking to 0.15 world px so the
  rendered pixel widths land within 2 px of web.
- **Web `src/ink/components/LKLayer.tsx` (root repo, uncommitted, not deployed).**
  Web previously clipped LK nodes only to the viewport, so web pieces could draw
  past the artboard. An artboard-sized `overflow:hidden` wrapper at
  `(artboard.x, artboard.y)` now clips them, and nodes are offset by
  `-artboard.x / -artboard.y`. The root web repo was not committed or pushed.

## Measured sizes of the three elements (px at 393 × 852)

Both sides were measured in the 393 × 852 frame. Web is the 1179 × 2556
capture (`DPR 3`, reduced motion) downscaled with LANCZOS, plus DOM boxes;
native is the 1032 × 2236 emulator capture resized with LANCZOS. Pills are
measured as white boxes (min channel ≥ 235); text lines are glyph bounding
boxes (title and action dark/orange threshold). Native board content sits
29 px higher on screen than web because of the different top chrome, so native
y values are shown after that offset; widths are direct.

| Element | Web (393 px wide) | Native (393 px wide) | Δ width | Δ height |
| --- | --- | --- | --- | --- |
| **Review resource pill** (white heading node, clipped at board right edge) | 130 w × 21 h px (x 252–381, y 326–346) | 129 w × 21 h px (x 252–380, y 297–317) | 1 px | 0 px |
| **Weekly report line** — title `Weekly report` glyphs | 103 w × 16 h px (x 52–154, y 469–484) | 101 w × 16 h px (x 52–152, y 440–455) | 2 px | 0 px |
| Weekly report subtitle, 2 lines (supporting) | 142 w × 25 h px (x 52–193, y 494–518) | 141 w × 26 h px (x 52–192, y 465–490) | 1 px | 1 px |
| Weekly report action `View report →` (supporting) | 86 w × 11 h px (x 52–137, y 576–586) | 88 w × 10 h px (x 52–139, y 547–556) | 2 px | 1 px |
| **Interaction notes row** (blank white row pill, clipped at board right edge) | 130 w × 17 h px (x 252–381, y 480–496) | 129 w × 17 h px (x 252–380, y 451–467) | 1 px | 0 px |

All three required elements are within 2 px of web in both width and height.
The same holds for the other two blank row pills (web 17–18 px tall, native
17 px tall, all ending at the board clip edge) and for the Interaction
notes label box (web 15 px tall, native 14 px tall: 1 px).
The card itself is 193 × 148 px on web and 192 × 148 px on native.

## What matches

- All 11 AI Sidebar pieces render at the web content scale: Selected resource,
  Review resource heading, the wrapped paragraph, Interaction notes and the
  three blank row pills have the same size, same wrap points and the same
  crop at the artboard right edge (x ≈ 381 web, x ≈ 380 native).
- No block content draws outside the board frame or over other nodes; the
  white pills end at the board edge on both sides.
- No piece reaches the card or the "First board" heading on either side.
- TEXT and CARD nodes match web sizes and weights: title, subtitle and action
  pixel sizes are within 2 px; the action arrow is `→`.
- The wheel port was not touched; Thermal wheels read rainbow on both sides.

## What still differs

- **Board chrome not added.** The web top bar (Motion Lab / Studio / Explore
  tabs, toolbar row) and the MY accent chip do not fall out for free, so they
  were left out as instructed. Native keeps its phone status bar, the
  "My first board" header with zoom pill, and its floating layers button
  (dark circle with a layers glyph and an orange "15" badge). That chrome is
  why native board content is 29 px higher on screen than web; horizontally
  the card and node x positions match.
- **Overlay buttons differ.** Native's floating layers button overlaps the
  right end of the Review resource heading; web's floating image button sits
  lower, over the paragraph's right side. This is app chrome, not block HTML.
- **Zoom difference.** Web fit scale 0.948718 vs native 0.94 (0.9 %); this is
  why native pills are about 1 px narrower and the card 1 px narrower.
- **Synthetic bold.** Native Jakarta title uses Compose synthetic bold from the
  static Regular TTF. Measured title glyphs are 2 px narrower and the stroke
  looks slightly lighter than web at 3× zoom. Subtitle and action are within
  1–2 px.
- **Blank lower rows.** The three lower row texts are not visible on either
  side because their `clip.y` values (342 / 378 / 414) sit below the 325 CSS
  px iframe viewport. Native now matches web's blank white pills; this is web
  iframe behaviour, not a native omission.
- **Card attachment button.** Native shows a small layers glyph in the white
  button under the card; web's button renders as a plain white rounded square.
- **Thermal accents.** Web uses cyan accents (MY chip and toolbar icons) in
  heat palette; native has no MY chip and its board accents stay as designed.
- **Motion.** Web captures use `prefers-reduced-motion: reduce`; native has a
  static frame. Both are settled resting states.

## Checks run

- `cd ink-native && JAVA_HOME=/tmp/jdk21 ANDROID_HOME=/tmp/android-sdk ./gradlew assembleDebug testDebugUnitTest --no-daemon` — BUILD SUCCESSFUL, exit 0
- `cd /workspace/chats/e9ee122671db3b1c011c85e1 && npx tsc --noEmit` — exit 0 (this includes the uncommitted web `LKLayer.tsx` edit)
