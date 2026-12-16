# Editor panels A — web vs native at 393 × 852

Source of truth: the web editor (`GBS-2805/motion-lab`, `src/ink`) rendered at 393 × 852
with the sheet open in the dark theme. Native: `com.example.inkstudio` debug build on a
Pixel-class emulator set to 393 × 852 dp (1032 × 2236 px at 420 dpi, `wm size 1032x2236`),
dark theme, clean board (no selection, 0 saved styles).

Captures: web at 1179 × 2556 (3×) and native at 1032 × 2236, both resampled to 393 × 852
for the pairs. All six panels open in the web editor; none were skipped. Each `NN-*.png`
pair is 796 × 916: header band + web left (x 0–392) / native right (x 403–795).
Each `NN-*-crop3x.png` is the header and top row of both sides at 3×.

## 0. Zoom pill and undo/redo

The y values quoted in the request (web pill 785–808, native 816–840) do not match a fresh
capture of the current web source at 393 × 852. Re-measured live DOM and pixels on web:

| Control | Web DOM / pixels (393 × 852) | Native (uiautomator / pixels) |
|---|---|---|
| Zoom pill container | x 133.5, y 727.8, w 126, h 38 → y 727.8–765.8 | cols 134–258, rows 728–764 (bottom inset 87 dp, height 38 dp) |
| Zoom buttons | 18 × 18, y 737.8–755.8 | 18 × 18, y 738–756 |
| Undo / redo buttons | 40 × 40, x 148.5 / 204.5, gap 16, y 808.8–848.8 | 40 × 40, x 148.6 / 204.6, gap 16, bottom 4 dp → y 808–848 |
| Undo / redo icons | 22 × 22, x 157.5 / 213.5, y 817.8–839.8 | 22 × 22, x 157.7–179.8 / 213.7–235.8, y 816.8–838.9 |

Native was moved from its old pill padding to web's y; `00-controls-web-vs-native.png`
shows the bottom band (y 700–852) of both sides at 3×. The old native icon row
(816–840) was already at web's y; the pill was the control that moved.

## Files

| File | Size (px) | Bytes |
|---|---|---|
| `00-controls-web-vs-native.png` | 2430 × 580 | 271420 |
| `01-shapes.png` | 796 × 916 | 212327 |
| `01-shapes-crop3x.png` | 2430 × 1144 | 313100 |
| `02-kits.png` | 796 × 916 | 209287 |
| `02-kits-crop3x.png` | 2430 × 1564 | 484678 |
| `03-images.png` | 796 × 916 | 124974 |
| `03-images-crop3x.png` | 2430 × 1129 | 351548 |
| `04-icons.png` | 796 × 916 | 220002 |
| `04-icons-crop3x.png` | 2430 × 874 | 266554 |
| `05-colors.png` | 796 × 916 | 74551 |
| `05-colors-crop3x.png` | 2430 × 889 | 199186 |
| `06-styles.png` | 796 × 916 | 188945 |
| `06-styles-crop3x.png` | 2430 × 964 | 263850 |

Crop windows: Shapes y 0–340, Kits y 0–480, Images y 0–335, Icons y 0–250,
Colors y 0–255, Styles y 0–280 (screen px at 393 × 852).

## Typography

Web ships one 400-weight face per family (`public/fonts/*.ttf`) and lets Chromium
synthesise bold for runs at weight 600+. Native now does the same: `Jakarta` and `Mono`
each declare only the bundled 400 face, so Compose's `FontSynthesis.Weight` thickens
weights ≥ 600 while keeping the 400 advances. The earlier native mapping (all weights
pointing at the 400 file) prevented synthesis. `InkTypography.bodyLarge` now has
`letterSpacing = 0` and no fixed 24 sp line-height, so panel labels no longer inherit
Material's 0.5 sp tracking or a 24 sp line box. Result: label widths are within 0–2 px
of web (e.g. "Polygon Default Sides" web x 29–152, native x 29–150), and the header
title/sub block sits at web's y (title glyph top y 17 vs web 16).

Residual: Chromium's synthetic bold is slightly heavier than Android's fake bold at
11–12 px, so small bold labels look marginally lighter and measure 1–3 px narrower;
body copy is ~1 % narrower per glyph.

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

Remaining px differences:
- Slider groove bevel: native highlight sits on the top edge (row 185 lum 89, row 186
  lum 70); web has outer row 185 lum 80 then highlight row 186 lum 96. Bottom edge
  matches (row 193: 95 vs 93). Thumb and fill match exactly.
- Footnote wraps to 2 lines; web wraps to 3 ("…Select" / "…vertex or" / "handle.").
  Native line 1 ends x 370 and fits "on"; web line 1 ends x 368 and breaks before "on".
  Same text, size and 17.875 line height.
- "Polygon Default Sides" 2 px narrower (x 29–150 vs 29–152); "UNIFIED VECTOR SHAPES"
  2 px narrower and baseline 1–2 px lower (ink y 114–124 vs 112–123).

### 02 Kits (`02-kits.png`, `02-kits-crop3x.png`)

Matched: title "Kits" / "ASSETS / BLOCK KITS", tabs (Kits active), ecosystem pills
(Motion Lab, Bencho, Reactbits, Blocks.so, beUI; first row y 226 h 28, second row
y 264 h 29.8), "BLOCK KIT // MOTION LAB" + "584 / 584", search field y 176 h 40 with
⌘K chip, category pills, count line y 304, 2-column grid (cards 176.3 × 130.06 at
x 16 and 201.3, gap 9, y 308.25), bench preview 162.7 × 88 at x 22.8, meta row y 403.

Remaining px differences:
- Preview art is not live in native: cards use captured preview frames. Button preview
  is scaled/cropped tighter and blurrier than web; Tabs shows a "PILL / Overview /
  Activity / Settings" frame instead of web's compact tabs block; the next row
  (Command Palette, Timeline) differs in visible content. Card frames, labels,
  categories and tags match.
- Tab strip is cumulatively ~8 px narrower: native shows "Icons" uncut and clips
  "Pl…" at the right edge; web cuts "Icon…" at the right edge.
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
- Icon glyph strokes ~0.2–0.4 px heavier; tab strip shows Import fully where web's
  captured strip is scrolled/clipped.

### 04 Icons (`04-icons.png`, `04-icons-crop3x.png`)

Matched: title "Icons" / "ASSETS / MONOLINE 24 GRID", tabs (Icons active), lead copy
(8.6/1.5, wraps the same way into 2 lines), "CURRENCY" section head + 18 count,
4-column grid of 60 px cards, labels (Dollar Sign, Dollar Circle, Euro, Pound
Sterling…), card gap and section spacing.

Remaining px differences:
- Monoline glyph strokes are ~0.2–0.4 px heavier; inner details differ by ~1–2 px on
  a few marks (Dollar Circle's inner ring/bars, Euro crossbars, Pound loop).
- Tab strip scroll offset: web scrolls its strip so "Import" clips to "mport" and
  "Icons" is fully visible with "P…" at the right; native shows "Import" fully and
  clips "Pl…" at the right.

### 05 Colors (`05-colors.png`, `05-colors-crop3x.png`)

Opened with the Bencho "Wake slider" block selected (in both web and native the Colors
tab exists only for a Bencho block that has colour swatches). Matched: title "Colors" /
"STYLES / COLOR", tab set (Import, Edit Item, Colors, Shapes, Styles, Kits, Images,
Export), heading "Wake slider colors" + "SLIDE", rows Ink #17181A, Surface #FFFFFF,
Lit color #17181A (row height 32, swatch 32 × 32 radius 8, label 11 px, hex right
10 px mono).

Remaining px differences:
- Web renders a native `<input type="color">`: the colour chip is inset ~2 px inside
  the 32 px box with an inner ring. Native fills the 32 dp box to its 0.8 dp border, so
  colour swatches look ~2 px larger (Surface white chip is the clearest case).
- Tab strip ~8 px narrower: native shows "Export" fully; web clips it to "Ex…".
- Label/hex glyphs ~1 px narrower (synthetic bold).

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

Aa glyph now matches web: web bbox x 28–88, y 632–674; native x 29–88, y 632–674
(1 px left bearing). All type sizes and weights in the specimen rows match.

Remaining px differences:
- Tab strip: web's captured strip is scrolled ~7 px right ("mport" clipped); native is
  at scroll 0, so "Import" is visible and "Pl…" clips at the right edge.
- Body/caption glyphs are 1–2 px narrower per run (synthetic bold).
- Footer home indicator is the Android system gesture bar (solid white, ~112 × 4);
  web draws `.ns-home` at 30 % opacity, which looks grey in the pair.

## Tap checks

Checked on the emulator in the dark theme; handlers are unchanged in the final build
(only the Aa letter-spacing changed after the last tap check).

- Kits: wheel Kits → Bencho → Wake slider card → detail → "Drop on board" placed the
  Wake slider block and closed the sheet; opening the wheel again with it selected
  showed the Colors tab. Re-checked on the final v6 build.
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

BUILD SUCCESSFUL; 85 unit tests, 0 failures, 0 errors. Debug APK only; no release build.
Only `ink-native` was changed. The root web repo was not modified or committed.
