# Editor panels A — web vs native at 393 × 852

Source of truth: the web editor (`GBS-2805/motion-lab`, `src/ink`) rendered at 393 × 852
with the sheet open in the dark theme. Native: `com.example.inkstudio` debug build on a
Pixel-class emulator set to 393 × 852 dp (1032 × 2236 px at 420 dpi, `wm size 1032x2236`),
dark theme, clean board (no selection, 0 saved styles) for 01–04 and 06; 05 has the Bencho
"Wake slider" block selected, as on web.

Captures: web at 1179 × 2556 (3×) and native at 1032 × 2236, both resampled to 393 × 852
for the pairs. All six panels open in the web editor; none were skipped. Each `NN-*.png`
pair is 796 × 916: header band + web left (x 0–392) / native right (x 403–795).
Each `NN-*-crop3x.png` is the header and top row of both sides at 3×.

## Changes in this pass

1. **Kits previews.** Added eight 480 × 258 PNG frames captured from web's live Motion Lab
   bench page at DPR 3 (`app/src/main/assets/kits_frames/`), cropped 1 CSS px inside the
   live bench border: `beui-button-base`, `beui-tabs`, `beui-timeline`,
   `beui-command-palette`, `reactbits-split-text`, `reactbits-blur-text`,
   `reactbits-shiny-text`, `reactbits-dock`. `KitsCard.benchFrame` is set when the asset
   exists, and `MotionLabCardView` loads `benchFrame ?: previewAsset` with `Fit` scaling;
   `KitsBlockDetailScreen` still uses the old `previewAsset`. Card frames, widths, labels
   and rows were not changed. Button, Tabs, Timeline, Command Palette, Split Text, Blur
   Text, Shiny Text and Dock now show the same art as web at the same scroll position,
   sharp at card size.
2. **Tab strip.** Matched web's `.ns-tabs` layout: the 16 px outer inset is a `Row`
   padding, the `LazyRow` fills the remaining 361.6 dp scrollport with zero content padding,
   and the gap is `3.9.dp`. At 420 dpi `4.dp` rounds to 11 px (4.19 dp) and pushed Export
   +2.4 px right by the end of the strip; `3.9.dp` rounds to 10 px and keeps every tab box
   within ~0.6 px of web. The scroll effect now follows web's
   `scrollIntoView({block:'nearest', inline:'nearest'})`: it subtracts no pad and scrolls
   only when the active tab is clipped by the scrollport (x 16–377.6), so
   Shapes/Kits/Images/Colors stay at 0, Icons scrolls left to reveal itself flush right
   (~10.9 dp vs web 11.67 dp), and Styles clicked from Icons keeps that offset.
3. **Colors swatches.** `ColorRow` now draws a transparent 32 dp box (0.8 dp `lineStrong`
   border, radius 8) with a centred 26.4 × 22.4 dp chip, 1 dp corner radius, fill colour,
   and a 0.8 dp `#777777` inner ring. Measured against web at 393 × 852: outer border
   colour rgb(54,54,55) on both, gutter rgb(10,10,12) on both, ring rgb(119,119,119) on
   both, Ink fill rgb(23,24,26) on both.
4. **Shapes footnote.** Added `letterSpacing = 0.2.sp` to the Shapes footnote so Android's
   narrower advances match web line widths and break after "Select" and after "vertex or".

## 0. Zoom pill and undo/redo

The y values quoted in the older request (web pill 785–808, native 816–840) did not match
a fresh capture of the web source at 393 × 852. Re-measured live DOM and pixels on web:

| Control | Web DOM / pixels (393 × 852) | Native (uiautomator / pixels) |
|---|---|---|
| Zoom pill container | x 133.5, y 727.8, w 126, h 38 → y 727.8–765.8 | cols 134–258, rows 728–764 (bottom inset 87 dp, height 38 dp) |
| Zoom buttons | 18 × 18, y 737.8–755.8 | 18 × 18, y 738–756 |
| Undo / redo buttons | 40 × 40, x 148.5 / 204.5, gap 16, y 808.8–848.8 | 40 × 40, x 148.6 / 204.6, gap 16, bottom 4 dp → y 808–848 |
| Undo / redo icons | 22 × 22, x 157.5 / 213.5, y 817.8–839.8 | 22 × 22, x 157.7–179.8 / 213.7–235.8, y 816.8–838.9 |

`00-controls-web-vs-native.png` shows the bottom band (y 700–852) of both sides at 3×.
The native icon row (816–840) was already at web's y; the pill was the control that moved.

## Files

| File | Size (px) | Bytes |
|---|---|---|
| `00-controls-web-vs-native.png` | 2430 × 580 | 271420 |
| `01-shapes.png` | 796 × 916 | 212583 |
| `01-shapes-crop3x.png` | 2430 × 1144 | 311849 |
| `02-kits.png` | 796 × 916 | 196102 |
| `02-kits-crop3x.png` | 2430 × 1564 | 450184 |
| `03-images.png` | 796 × 916 | 124801 |
| `03-images-crop3x.png` | 2430 × 1129 | 350392 |
| `04-icons.png` | 796 × 916 | 219723 |
| `04-icons-crop3x.png` | 2430 × 874 | 265852 |
| `05-colors.png` | 796 × 916 | 74356 |
| `05-colors-crop3x.png` | 2430 × 889 | 198659 |
| `06-styles.png` | 796 × 916 | 188712 |
| `06-styles-crop3x.png` | 2430 × 964 | 262989 |

Crop windows: Shapes y 0–340, Kits y 0–480, Images y 0–335, Icons y 0–250,
Colors y 0–255, Styles y 0–280 (screen px at 393 × 852).

## Typography

Web ships one 400-weight face per family (`public/fonts/*.ttf`) and lets Chromium
synthesise bold for runs at weight 600+. Native does the same: `Jakarta` and `Mono`
each declare only the bundled 400 face, so Compose's `FontSynthesis.Weight` thickens
weights ≥ 600 while keeping the 400 advances. `InkTypography.bodyLarge` has
`letterSpacing = 0` and no fixed 24 sp line-height, so panel labels no longer inherit
Material's 0.5 sp tracking or a 24 sp line box. Label widths are within 0–2 px of web
(e.g. "Polygon Default Sides" web x 29–152, native x 29–150), and the header title/sub
block sits at web's y (title glyph top y 17 vs web 16).

Residual: Chromium's synthetic bold is slightly heavier than Android's fake bold at
11–12 px, so small bold labels look marginally lighter and measure 1–3 px narrower;
body copy is ~1 % narrower per glyph.

## Tab strip measurements (393 × 852)

Web button geometry from live DOM (`x 16`, `gap 4`, `padding 0 9`, `font 8.5px`); pill
boxes below are measured from the 3× reference/captures (threshold edges, 0.1 px):

| Panel | Web scroll | Native scroll | Web active pill x | Native active pill x | Right-edge clip |
|---|---|---|---|---|---|
| 01 Shapes | 0 | 0 | 112.0–160.3 | 111.7–160.0 | both cut "Icons" after "Icon" + part of s |
| 02 Kits | 0 | 0 | 211.3–244.3 | 211.0–243.7 | both cut "Icons" after "Icon" + part of s |
| 03 Images | 0 | 0 | 249.0–296.3 | 248.0–296.0 | both cut "Icons" after "Icon" + part of s |
| 04 Icons | 11.67 dp | ≈10.9 dp | 337.7–377.3 | 337.0–376.7 | left clips "Import" to "mport" on both; Icons ends at right edge |
| 05 Colors | 0 | 0 | 123.3–167.7 | 123.3–167.0 | Export starts x 370.0 web / 369.7 native; both show cut "Ex" |
| 06 Styles | 11.67 dp | ≈10.9 dp | 153.0–194.7 | 152.7–195.3 | left clips "Import" to "mport" on both; Icons full at right |

The rightmost ink ends at x 377.3 web and 376.7 native (0.6 px). Labels in the scrolled
panels sit 0.5–0.7 px right of web (e.g. Board x 63.7 vs 63.0, Kits x 209.3 vs 209.0,
Export x 298.7 vs 298.0); the clipped Import text starts at x 16.7 vs 16.0 web, so the
"m" loses 0.7 px less ink than web.

## Panels

### 01 Shapes (`01-shapes.png`, `01-shapes-crop3x.png`)

Matched: full-height sheet (mobile web sheet is `inset: 0`, radius 0), 56 px top row,
36 px back circle with 2.15/24 chevron (bbox x 30–36, y 22–33 on both), 34 px close
circle with Lucide X (bbox x 357–364, y 24–31 on both), 38 px tab strip with active
pill, section heading "UNIFIED VECTOR SHAPES" + "REAL PATH NODES" right, range card
radius/height, slider track width x 29.2–362.2, purple fill and 15 px thumb
(bbox x 30–89, y 182–196 on both), label/value row (y 161–173), 2 × 3 grid of
176.3 px cards, icon chips, Drop / Draw buttons (36 px, radius 8), "Start Freehand Pen
Path" row (44 px), footnote 11/17.875.

Footnote now wraps like web into 3 lines:

| Line | Web ink y / x / width | Native ink y / x / width |
|---|---|---|
| 1 "…Double-tap Select" | y 621–631, x 17–368, 352 px | y 623–633, x 17–368, 352 px |
| 2 "on the right wheel … vertex or" | y 639–649, x 16–348, 333 px | y 641–651, x 16–349, 334 px |
| 3 "handle." | y 657–665, x 17–53, 37 px | y 659–667, x 17–50, 34 px |

Remaining px differences:
- Footnote block sits 2 px lower than web; line 3 "handle." is 3 px narrower.
- Slider groove bevel: native highlight sits on the top edge (row 185 lum 89, row 186
  lum 70); web has outer row 185 lum 80 then highlight row 186 lum 96. Bottom edge
  matches (row 193: 95 vs 93). Thumb and fill match exactly.
- "Polygon Default Sides" 1–2 px narrower (x 29–150 vs 29–152); "UNIFIED VECTOR SHAPES"
  2 px narrower and baseline 1–2 px lower (ink y 114–124 vs 112–123).
- Tab strip within 0.3 px; clipped "Icons" ends at x 376.7 vs 377.3.

### 02 Kits (`02-kits.png`, `02-kits-crop3x.png`)

Matched: title "Kits" / "ASSETS / BLOCK KITS", tabs (Kits active), ecosystem pills
(Motion Lab, Bencho, Reactbits, Blocks.so, beUI; first row y 226 h 28, second row
y 264 h 29.8), "BLOCK KIT // MOTION LAB" + "584 / 584", search field y 176 h 40 with
⌘K chip, category pills, count line y 304, 2-column grid (cards 176.3 × 130.06 at
x 16 and 201.3, gap 9, y 308.25), bench preview area and meta row y 403.

Visible preview art now matches web's live render for all eight cards in view:
Button (centred "Button" pill on cream panel), Tabs ("Tabs / Details" slim tab block
with copy), Timeline (fan lines, "26", day card), Command Palette ("Open command
palette" bar + shortcut copy), Split Text (dark strip + split words), Blur Text
(blurred strip), Shiny Text and Dock (visible tops). Frames are 480 × 258 PNGs,
i.e. 3× the ~162 × 87 px displayed bench, so they stay sharp at card size.

Remaining px differences:
- Row 1 bench top is at y 315 on both. Native grid rows settle slightly higher below
  that: row 2 bench top y 453 vs web 454 (−1 px), row 3 y 592 vs 593 (−1 px), row 4
  y 730 vs 732 (−2 px). The bench box is ~1.5 px wider than web's (cream spans x 23–184
  vs 25–183 at y 318, existing card frame), so the fitted art is ~1 % wider.
- Frame content vs web reference after ~1 px alignment: mean absolute pixel delta
  ≈2–4 / 255 for the static rows (Button, Tabs, Timeline, Command Palette); ≈6–8 / 255
  for row 3–4 animated previews (Split Text, Blur Text, Shiny Text, Dock) because web's
  live reference was captured at a different animation phase.
- Tab strip: active pill x 211.0–243.7 vs web 211.3–244.3; right clip shows the same
  partial "Icons" (text 360.3–376.7 vs web 360.7–377.3).
- Card name labels ~1 px narrower (synthetic bold).

### 03 Images (`03-images.png`, `03-images-crop3x.png`)

Matched: title "Assets" / "LIBRARY / ALL MEDIA", tabs (Images active), segmented
ALL / ICONS / MEDIA (h 44, ALL active light pill), search field, "MEDIA" + "3 ITEMS",
3 media cards (Thermal Bloom, Grid Blueprint, Studio Mono; 116 px wide, radius 10,
SVG badge, name row), Upload / URL / Insert row (30 px, radius 8); disabled Insert uses
web's full-opacity text/border/background (no dimming). "ICONS" + "205 MARKS" grid
(6 columns, 56 px cards) and footer match.

Remaining px differences:
- Media thumbnails: Thermal Bloom heat-map hotspot/white ring is shifted ~3–5 px right
  and slightly larger; Grid Blueprint ring ~3 px lower/right and grid lines ~1 px
  lighter; Studio Mono bars ~2 px longer. Names, order and cards match.
- Icon glyph strokes ~0.2–0.4 px heavier.
- Tab strip (scroll 0 on both): active Images pill x 248.0–296.0 vs web 249.0–296.3;
  right clip shows the same partial "Icons" ending at x 376.7 vs 377.3.

### 04 Icons (`04-icons.png`, `04-icons-crop3x.png`)

Matched: title "Icons" / "ASSETS / MONOLINE 24 GRID", tabs (Icons active), lead copy
(8.6/1.5, wraps the same way into 2 lines), "CURRENCY" section head + 18 count,
4-column grid of 60 px cards, labels (Dollar Sign, Dollar Circle, Euro, Pound
Sterling…), card gap and section spacing.

Remaining px differences:
- Monoline glyph strokes are ~0.2–0.4 px heavier; inner details differ by ~1–2 px on
  a few marks (Dollar Circle's inner ring/bars, Euro crossbars, Pound loop).
- Tab strip scrolled like web: left clips "Import" to "mport" (ink starts x 16.7 vs
  16.0 web); Board x 63.7 vs 63.0; Shapes x 110.0 vs 109.7; Kits x 209.3 vs 209.0;
  Export x 298.7 vs 298.0; active Icons pill x 337.0–376.7 vs web 337.7–377.3
  (native scroll offset ≈10.9 dp vs web 11.67 dp, 0.7 px less).

### 05 Colors (`05-colors.png`, `05-colors-crop3x.png`)

Opened with the Bencho "Wake slider" block selected (in both web and native the Colors
tab exists only for a Bencho block that has colour swatches). Matched: title "Colors" /
"STYLES / COLOR", tab set (Import, Edit Item, Colors, Shapes, Styles, Kits, Images,
Export), heading "Wake slider colors" + "SLIDE", rows Ink #17181A, Surface #FFFFFF,
Lit color #17181A (row height 32, label 11 px, hex right 10 px mono).

Swatch chip measured at 393 × 852:

| Metric | Web `<input type="color">` | Native |
|---|---|---|
| Outer box | 32.0 px, radius 8, border rgb(54,54,55) | 32 dp, radius 8, border rgb(54,54,55) |
| Gutter fill | rgb(10,10,12) | rgb(10,10,12) |
| Chip incl. ring | 26.3 × 22.3 px (x 19.0–45.3, y 141.3–163.7) | 26.4 × 22.4 dp (x 19.0–45.0, y 142.9–165.0) |
| Inset in box | ≈2.8 px horizontal, ≈4.7 px vertical | 2.8 px horizontal, 4.8 px vertical |
| Ring | 0.8 px rgb(119,119,119) | 0.8 dp rgb(119,119,119) |
| Ink fill | rgb(23,24,26) | rgb(23,24,26) |
| Surface fill | white, 24.7 × 20.3 px | white, 24.8 × 20.8 dp |

Remaining px differences:
- The whole swatch box sits ~1.2 px lower than web (outer border y 137.9–169.5 vs web
  136.7–168.7), same row offset as the color name/hex rows.
- Chip width/height are within 0.3 px of web; native corners use 1 dp radius
  (web's Chromium swatch is nearly square-cornered) and the ring edge antialias is
  ~0.1 px thicker.
- Label/hex glyphs are ~1 px narrower (synthetic bold).
- Tab strip (scroll 0): active Colors pill x 123.3–167.0 vs web 123.3–167.7; Export
  text starts x 369.7 vs 370.0 and ends cut at x 376.7 vs 377.3; both show cut "Ex".

### 06 Styles (`06-styles.png`, `06-styles-crop3x.png`)

Matched: header and tabs (Styles active), "INDUSTRIAL STEEL" (18 px uppercase,
y 112–124) + sub line, "SAVED STYLES" + "0 SETS", saved-styles card (input "Industrial
Steel" + Save style button, empty-state line), "COLOR" + "5 TOKENS", five 55.35 px
swatches (PRIMARY, second, INK, PAPER, fifth) with hex captions, 6-row token card
(y 375.46, h 81.6), "GRADIENT" + "180° · 2 STOPS", 52 px gradient bar with handles and
captions, note line, "TYPE" + "PLUS JAKARTA SANS", type specimen card (y 619.5,
h 65.8) with Aa, "Plus Jakarta Sans" and "FROM 2 REAL TEXT LAYERS" + "2 STYLES", type
rows card (Body 13 / 600, Display 42 / 700), footer dot + "INDUSTRIAL STEEL" /
"5 COLORS · 1 GRADIENT".

Aa glyph matches web: web bbox x 28–88, y 632–674; native x 29–88, y 632–674
(1 px left bearing). All type sizes and weights in the specimen rows match.

Remaining px differences:
- Tab strip scrolled like web: left clips "Import" to "mport" (ink starts x 16.7 vs
  16.0 web); Board x 63.7 vs 63.0; Kits x 209.3 vs 209.0; Export x 298.7 vs 298.0;
  active Styles pill x 152.7–195.3 vs web 153.0–194.7; Icons x 349.0–367.3 vs web
  348.7–367.7 (native offset ≈10.9 dp vs web 11.67 dp).
- Body/caption glyphs are 1–2 px narrower per run (synthetic bold).
- Footer home indicator is the Android system gesture bar (solid white, ~112 × 4);
  web draws `.ns-home` at 30 % opacity, which looks grey in the pair.

## Tap checks

Checked on the emulator in the dark theme. On the final v8 build, tab taps were
exercised across Shapes, Kits, Images, Icons, Styles and Colors while opening the six
captured panels (including the auto-scroll from Icons to Styles). The remaining handler
checks below were done on the v7 build; their click handlers were not changed after
that (Kits `benchFrame` only changes which asset is drawn, `ColorRow` keeps the same
`onClick`, and footnote tracking is text-only).

- Kits: wheel Kits → Bencho → Wake slider card → detail → "Drop on board" placed the
  Wake slider block and closed the sheet; opening the wheel again with it selected
  showed the Colors tab.
- Colors: tapping the Ink swatch opened "Choose Ink color"; choosing #EB631B changed
  Ink and Lit color to #EB631B and showed Reset; Reset restored #17181A and removed
  Reset.
- Shapes: tapping Drop under Rectangle added a layer (layer count 5 → 6) and closed
  the sheet.
- Images: tapping the Thermal Bloom card added it as a layer (6 → 7) and closed the
  sheet.
- Icons: tapping Dollar Sign added it as a layer (7 → 8) and closed the sheet.
- Styles: "Save style" changed 0 SETS → 1 SET with a saved card (Apply / ×); ×
  removed it back to 0 SETS. "Apply to board" was tapped; its snackbar is drawn behind
  the sheet, so it was not visible in the capture (not counted as visually proven).

## Build and tests

```
cd ink-native
JAVA_HOME=/tmp/jdk21 ANDROID_HOME=/tmp/android-sdk ./gradlew assembleDebug testDebugUnitTest --no-daemon
```

`assembleDebug` BUILD SUCCESSFUL; `testDebugUnitTest` BUILD SUCCESSFUL; 85 unit tests,
0 failures, 0 errors. Debug APK only; no release build. Only `ink-native` was changed.
The root web repo was not modified or committed.
