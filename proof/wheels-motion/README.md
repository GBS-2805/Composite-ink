# Wheel motion proof — web vs native (393 × 852)

Source of truth for the wheel motion and shader: web `src/ink/components/GooeyToolWheel.tsx`
(`FRAG_SRC`, `computeBlobState`, render loop, pointer handlers) and
`src/ink/services/wheelSettings.ts`. Native is the debug build of Motion Lab
(`com.example.inkstudio`) on the 393 × 852 emulator (1032 × 2236 @2.625), dark
theme, same 15-node board, palette `GOO` or `THERMAL`.

No release was built. Only `ink-native` was changed; the root web repo was not
committed or pushed.

## Files

| File | PNG size (px) | Bytes | Content |
| --- | --- | --- | --- |
| `01-full-pair-goo.png` | 796 × 916 | 344,515 | 393 × 852 both sides, Goo, frozen clock t = 150 ms, web left / native right |
| `02-full-pair-thermal.png` | 796 × 916 | 415,573 | 393 × 852 both sides, Thermal, frozen clock t = 150 ms, web left / native right |
| `03-fling-mid-drag-web-vs-native.png` | 796 × 916 | 345,769 | Goo left wheel mid-drag, pointer still down, same drag path web vs native |
| `04-blob-grain-3x-web-vs-native.png` | 788 × 684 | 170,715 | 3× crop of the left blob interior (x 62–142, y 748–828 dp): Goo and Thermal, web vs native, 240 × 240 px per panel |
| `05-frame-strip-goo.png` | 3613 × 1468 | 639,100 | Goo wheel band y 642–852 dp at 3×, t = 0 / 150 / 400 ms, web row and native row |
| `06-frame-strip-thermal.png` | 3613 × 1468 | 2,469,225 | Thermal wheel band y 642–852 dp at 3×, t = 0 / 150 / 400 ms, web row and native row |
| `07-layers-chip-crop.png` | 994 × 696 | 91,969 | Native 3× crop around the layers chip (screen x 291–393, y 560–648 dp) plus 2× nearest zoom and measured numbers |
| `08-native-settled-after-fling.png` | 771 × 980 | 196,284 | Extra context: native Goo 1.8 s after the fling UP, settled and locked to rest |

Web captures: preview at 393 × 852 CSS px, DPR 3 (1179 × 2556 PNG), Goo
`palette = "goo"`, Thermal `palette = "heat"`, reduced-motion disabled. For
t = 0 / 150 / 400 ms the page render loop was frozen deterministically at that
time. The fling shot is a live mouse drag on the left wheel from dp (40, 690) to
(130, 760), pointer still down.

Native captures: debug APK on the emulator, normalized to 1179 × 2556 for 3×
crops and to 393 × 852 for full pairs. For t = 0 / 150 / 400 ms the debug build
is launched with `--es wheel_clock_ms {0,150,400}`; `MainActivity` honours that
extra only when `ApplicationInfo.FLAG_DEBUGGABLE` is set, and it freezes the
wobble/grain timestamp without changing timings or layout. The fling shot uses
`input motionevent` along the same dp path, captured while the pointer is still
down; `08` is 1.8 s after UP. Thermal pair uses `wheelPalette = THERMAL`, Goo
pair `wheelPalette = GOO`.

Web has no layers chip, so the chip is visible on the native (right) side of
`01` and `03` only.

## What changed

- **`ui/components/WheelGlView.kt` (new).** Draws the exact web fragment shader
  in OpenGL ES 2.0 into a 344 × 420 FBO — the web canvas backing store
  (172 × 210 dp × `min(dpr, 2)`) — then linearly blits it to the view, so the
  goo edge, Thermal edge and riso grain use the same sampling grid and filtering
  as web. The shader is `FRAG_SRC` verbatim with three software-GL-equivalent
  optimisations: the 34-blob loop is unrolled with constant uniform indexes,
  `exp(-t)` is a 6-term Taylor `exp(-t/16)^16` (relative error < 1e-4), and blob
  terms with `t = r²/(2σ²) ≥ 12` are skipped (tail < 2e-4 field, far below the
  0.40 edge and its 0.042 half width). The render thread only draws when the
  submitted state changed. On software GL (`GL_RENDERER` contains SwiftShader /
  emulator / translator / llvmpipe) it waits 1.2 s at startup and draws at most
  one frame per 220 ms so HWUI is not starved on the emulator; hardware GL has
  no extra cap (4 ms loop floor, vsync-driven).
- **`ui/components/GooeyToolWheel.kt`.** Replaced the static CPU bitmap with the
  GL view and ported the web motion loop 1:1: idle wobble, moving grain,
  pointer velocity, fling inertia, magnetic pull, snap/lock and heat easing. The
  loop steps at web's 60 Hz rAF cadence from real elapsed time (max 6 steps per
  frame, dt capped at 100 ms), so slow software-GL frames catch up without
  stretching the web timings; at 60 Hz it is one step per frame, identical to
  web. Icon positions use layer translation/scale so cached blurred shadows do
  not relayout each frame. Slot callbacks are normalised with `idx % itemCount`
  so repeated 3× slots map to the original item (previously a snap on a repeated
  slot could index past the 5-item list).
- **`MainActivity.kt`.** Debug-only `wheel_clock_ms` intent extra wired to
  `CornerThermalWheelsOverlay` / `WebCornerWheel` as the frozen proof clock.
- **`ui/components/EditorChrome.kt`.** Layers chip moved left: bottom padding
  stays 220 dp, end padding 12 dp → 28 dp.
- **`proof/wheels-motion/` (new).** These captures and this README.

Nothing else changed: no new panels, no redesign, no release.

## Motion copied from web (same constants)

| Behaviour | Web `GooeyToolWheel.tsx` | Native |
| --- | --- | --- |
| Reservoir blob wobble | `x = sin(t·1.1 + i·0.9)·1.0`, `y = cos(t·0.9 + i·1.3)·0.8` dp | same |
| Slot orb wobble | `x = sin(t·1.25 + idx·1.7)·1.0`, `y = cos(t·1.05 + idx·2.1)·1.0` dp | same |
| Bridge midpoint wobble | `sin(t·1.8 + i + j)·1.1`, `cos(t·1.5 + i + j)·1.1` dp | same |
| Satellite blob | crest ±28° + `sin(t·0.85)·10°`, radius `r − 26`, σ 8.8, weight 0.60, cool 0.55 | same |
| Speed deformation | `speedNorm = min(1, |vel|/6)`; `trailShiftRad = −vel·0.032`; `trailShiftRad·16` added to crest–corner bridge x; bridge σ `11.4 + 3.4·speedNorm`, weight `0.58 + 0.24·speedNorm`; crest–corner bridge σ `14.5 + 2.4·speedNorm`, weight 0.74 | same |
| Heat target | 1.0 with any active item; while dragging-and-moved `0.58 + 0.34·lockProximity`; else 0; `lockProximity = max(0, 1 − |nearestDistDeg|/16)` | same |
| Heat easing | `heat += (target − heat)·0.24` per 60 Hz frame | same; N catch-up steps fold to `1 − 0.76^N` |
| Drag | 12 dp travel threshold; angle from wheel-corner pivot; wrap Δ to ±180°; `dt = max(8, now − last)`; `velocity = (Δ/dt)·16` | same, pointer coordinates converted to dp |
| Release / fling | inertia `angle += velocity; velocity *= 0.85` while `|velocity| > 0.08`°/frame | same |
| Magnetic pull | below `|velocity| < 2.4`°/frame: `angle += bestDiff·0.26`; lock inside 0.18°; `onSnap` once when the nearest slot changes | same |
| Snap target | pull `angle += (snapTarget − angle)·0.28`; snap when `< 0.2°` | same |
| Active reveal disc | hot radius `33 dp`, `breath = 1 + 0.02·sin(t·2.2 + dh.x·0.06)` | same |
| Thermal edge | `edge = 0.40`, `fw = mix(0.085, 0.042, palette)` | same shader |
| Thermal grain | `gn = fract(sin(dot(px + vec2(t·13.0, t·7.0), vec2(12.9898, 78.233)))·43758.5453)`; `col *= 0.94 + 0.12·gn` | same shader, same `t` |
| Reduced motion | web honours it; captures use reduced-motion off | native always animates (emulator animator scale ignored) |

## Measured numbers (screen dp at 393 × 852; pixel counts at 3×, 1179 × 2556)

Wheel boxes: 172 × 210 dp at y 642–852; left wheel x 0–172, right wheel
x 221–393. Blob top edge (first saturated pixel in the corner columns, top-left
origin):

| Metric | Web | Native | Difference |
| --- | --- | --- | --- |
| Blob top edge, Goo t = 0 ms (left and right corners) | y 688.7 dp | y 687.7 dp | −1.0 dp |
| Blob top edge, Thermal t = 150 ms | y 689.0 dp | y 688.0 dp | −1.0 dp |
| Left silhouette x at row y = 730 dp, Goo | 56.7 dp | 59.0 dp | +2.3 dp |
| Left silhouette x at row y = 760 dp, Goo | 98.0 dp | 98.7 dp | +0.7 dp |
| Left silhouette x at row y = 790 dp, Goo | 110.0 dp | 110.3 dp | +0.3 dp |
| Left silhouette x at row y = 730 dp, Thermal | 56.0 dp | 58.7 dp | +2.7 dp |
| Left silhouette x at row y = 760 dp, Thermal | 97.7 dp | 98.3 dp | +0.6 dp |
| Left silhouette x at row y = 790 dp, Thermal | 109.7 dp | 110.3 dp | +0.6 dp |
| Fling rotation before release (left wheel) | +36.4° | +36.4° | 0 |

Silhouette edge row values are saturation-threshold crossings (saturation > 25);
at y = 730 dp the edge is shallow so antialiasing moves the threshold crossing
more than at y = 760/790 dp.

Frame-to-frame motion (pixels changed by > 8/255 in any RGB channel inside the
wheel band y 642–852 dp, 742,770 px at 3×):

| Pair | Web changed px | Native changed px |
| --- | --- | --- |
| Goo, t 0 → 150 ms | 2,791 | 2,953 |
| Goo, t 150 → 400 ms | 5,701 | 6,289 |
| Thermal, t 0 → 150 ms | 48,281 | 50,494 |
| Thermal, t 150 → 400 ms | 51,346 | 53,341 |

Thermal changes far more pixels because the moving riso grain changes every
interior pixel; Goo changes only the wobbling silhouette and icon layer.

Grain crop 80 × 80 dp (240 × 240 px at 3×, x 62–142, y 748–828 dp, 57,600 px):

| Metric | Web | Native | Difference |
| --- | --- | --- | --- |
| Goo changed px (> 8), t 150 → 400 ms | 400 | 407 | +7 (+1.8 %) |
| Goo mean absolute RGB change, t 150 → 400 ms | 0.22 / 255 | 0.22 / 255 | 0 |
| Thermal changed px (> 8), t 150 → 400 ms | 7,173 (12.5 %) | 7,427 (12.9 %) | +254 (+3.5 %) |
| Thermal mean absolute RGB change, t 150 → 400 ms | 2.39 / 255 | 2.44 / 255 | +0.05 |
| Web vs native mean absolute RGB diff at t = 150 ms, Goo crop | — | — | 3.95 / 255 |
| Web vs native mean absolute RGB diff at t = 150 ms, Thermal crop | — | — | 5.66 / 255 |

Fling mid-drag vs rest t = 0, left wheel region (0–172 × 642–852 dp = 325,080
px at 3×):

| Metric | Web | Native | Difference |
| --- | --- | --- | --- |
| Changed px (> 8) | 29,668 (9.1 %) | 30,900 (9.5 %) | +1,232 px (+0.4 pt) |
| Mean absolute RGB diff | 2.30 / 255 | 2.73 / 255 | +0.43 |

After UP, native inertia decays at 0.85/frame, magnetic pull takes over below
2.4°/frame at 0.26/frame, and the wheel locks inside 0.18°; `08` shows the
result 1.8 s later: left wheel back at rest with Stickers at the crest (the
same slot web's drag lands on).

Whole wheel band at t = 150 ms, web vs native (includes icon/shadow raster
differences outside the shader):

| Pair | Mean absolute RGB diff | Pixels with any channel diff > 16 |
| --- | --- | --- |
| Goo band (393 × 210 dp = 742,770 px) | 7.50 / 255 | 125,669 |
| Thermal band (742,770 px) | 8.78 / 255 | 122,189 |

## Layers chip measurements

`EditorChrome`: bottom padding 220 dp, end padding 12 dp → **28 dp**. Chip is
40 × 40 dp, badge 14 × 14 dp.

| Item | Before | After | Change |
| --- | --- | --- | --- |
| Chip box (x0–x1, y0–y1 dp) | 341–381, 592–632 | **325–365, 592–632** | −16 dp x |
| Badge box (code, x0–x1, y0–y1 dp) | 371–385, 588–602 | **355–369, 588–602** | −16 dp x |
| Badge right margin to 393 dp | 8 dp | **24 dp** | +16 dp |
| Badge measured orange bbox in native PNG (scaled to dp) | — | x 355.05–369.14, y 587.81–601.90 | right margin 23.86 dp |
| Chip box measured row scan in native PNG | — | x 324.95–364.95 (40.0 dp) | matches code |

Clearances after the move:

| Neighbour | Measurement | Gap |
| --- | --- | --- |
| Wheel box top (y 642 dp) | chip bottom 632 dp | 10.0 dp |
| Blob top edge (y 687.7 dp measured) | chip bottom 632 dp | 55.7 dp |
| Board content above chip (nearest bright low-saturation pixels end at y 582.5 dp) | chip top 592 dp | 9.5 dp vertical |
| Weekly report card right edge (x ≈ 228.6 dp measured) | chip left 325 dp | 96.4 dp horizontal |

The whole orange `15` badge is inside the chip crop in `07` with a 24 dp band of
empty canvas between its right edge and the screen edge.

## Checks

- `./gradlew assembleDebug testDebugUnitTest --no-daemon` → **BUILD SUCCESSFUL**
  (`assembleDebug` up to date, `testDebugUnitTest` executed; 85 tests, 0 failures,
  0 errors, 0 skipped).
- Native screenshots were captured from the installed debug APK built from
  these changes; the fling drag, release, snap and lock were exercised on the
  emulator and `ANR` checks after launch and after release were clear with the
  software-GL throttle in place.
