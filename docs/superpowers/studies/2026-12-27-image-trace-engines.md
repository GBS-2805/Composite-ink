# Study: image trace engines (vtracer 1.1.0 + DrPTrace 2.0.0)

Date: 2026-12-27. Author: Freebuff (Motion Lab / Ink Studio native app).
This document exists before the engine code. It records what was read, what we take, and the
licence position.

## 1. Target and bar

Target: replace the fixed, capped tracer in `engine/ImageTrace.kt` (colours 1/2/3/4/8, 1.0 px
simplify, smooth-only Catmull-Rom anchors, 4000-point cap per colour with whole-trace failure)
with a real tracing stack for the new Trace sheet:

- **Colours**: any colour count 1..=256, speckle filter, simplify tolerance, keep sharp corners,
  high detail (1600 px working grid), smooth edges.
- **Line art**: centreline strokes (one stroke path per line, with a stroke width).
- **B&W**: threshold, invert ink and paper, speckle, simplify, keep sharp corners, high detail;
  one colour, vector shapes, no white box (background is not emitted).
- Real colours (no fixed palette), real point counts reported, progress state, no silent clamp,
  no point cap. The existing `ImageTrace.kt` stays as the safety net for the old callers.

Failing bar before this work (brief, "What exists now"): colours stop at 8; any colour above 4000
points fails the whole trace; simplify is fixed; anchors are all smooth (no corner keeping);
no B&W binary mode; no line-art centreline mode.

Passing evidence: unit tests on synthetic images (colour count, binary mask excludes background,
hole handling, corner retention, determinism, point counts, no-cap on a dense 1600 px trace);
an emulator trace of a real museum object in each mode; before/after side-by-side proof.

Out of scope: 3D extrude, GPL tracers (Potrace, AutoTrace), the web app.

## 2. Sources and licences

| Source | Licence | What it contributes | Use |
|---|---|---|---|
| vtracer 1.1.0, visioncortex, Chris Tsang (crate `vtracer` 1.1.0, deps `visioncortex` 0.9.3, `flo_curves` 0.8) | MIT OR Apache-2.0 | Region forming (hierarchical colour cluster, binary threshold, watershed), curve fitters (pixel, polygon, spline, line-art), mosaic/stacked compositing, curve simplification, optimisers, progress + cancel | Compiled as-is into the Android native library `libvtracer_jni.so`; called over JNI |
| DrPTrace 2.0.0, Chris Hall / DrPlantabyte, commit `f35bc4d3` | MIT | Pure-Java cubic Bezier fitting with a parameter solver (hill-climb), closed/open patch tracing (`Tracer.traceAllShapes`) | Core package `net.plantabyte.drptrace` copied as Java source (MIT notice kept). Used for corner-keeping refit of vtracer outlines, and as the pure-Java fallback tracer when the native library is not loadable |
| Potrace, AutoTrace | GPL | — | Not read, not used |
| `ImageTrace.kt` (existing, in-repo) | project code | k-means quantiser, grid resample, majority filter | Safety net only; its quantiser/seam helpers are not used by the new path |

What was read (2026-12-27): the vtracer 1.1.0 crate source (`src/lib.rs`, `config.rs`, `pipeline.rs`,
`ir.rs`, `ir/vector.rs`, `frontend/binary.rs`, `frontend.rs`, `progress.rs`, `Cargo.toml`, test
`tests/pipeline.rs`) and the DrPTrace 2.0.0 repository (`README.md`, `LICENSE`, `Tracer.java`,
`geometry/BezierCurve.java` header + API, `geometry/BezierShape.java` API, `trace/Corner.java`,
`IntMap.java`). No GPL source was read.

Caveat: the Rust engine is compiled unchanged, so this is integration rather than a re-implementation;
the study boundary matters for the glue and for the DrPTrace post-pass, which are ours.

## 3. The method in prose and maths

### 3.1 vtracer pipeline (as observed in 1.1.0)

The crate is a pipeline: `image -> Frontend -> ColorFitters -> Compositing -> CurvePasses ->
OptimizerPasses -> VectorDoc (-> SVG)`. Entry: `Config::build()` then
`Pipeline::run_with_progress(&ColorImage, &CancelToken, &mut on_progress)`; progress carries a
`Phase` (Segment, Compose, Optimize) and a fraction within the phase.

- `ColorImage` is RGBA8 pixels, `4 * w * h` bytes, row-major.
- **Colours** (`Clustering::ColorCluster`): hierarchical colour clustering over the pixel map.
  `color_precision` = significant bits per channel (1..=8; 8 = lossless), `layer_difference` =
  colour step between layers (default 16), `filter_speckle` = side length whose square is the
  minimum kept region area. Colour count is capped by `Config::max_colors` (auto-quantise by vote
  + merge adjacent). `Hierarchical::Stacked` paints layers bottom-to-top independently (no holes
  cut out of lower layers: the mockup caption "stacked shapes · no holes"); `Cutout` builds a
  gapless mosaic. `FitMode::Spline` does corner detection + least-squares cubic fitting per
  region outline, driven by `corner_threshold` (deg), `length_threshold` (px),
  `splice_threshold` (deg), `max_iterations`. Optional `simplify` (px) re-fits smooth cubic runs.
- **B&W** (`Clustering::Binary`): grayscale intensity = mean of R, G, B. A pixel is foreground
  when intensity < `binary_threshold` (fixed cut), or with the Bradley–Roth adaptive option when
  it is more than `t` percent below the local window mean. Foreground clusters below
  `filter_speckle^2` px are dropped. Every emitted layer is painted black and only foreground
  clusters become layers, so no background and no white box is emitted. Holes are simply not
  part of the cluster mask.
- **Line art** (`FitMode::LineArt`, needs `Clustering::Binary`): the binary foreground is turned
  into centreline strokes; each shape is a stroked path (`stroke = Some(width)`, round caps/joins)
  instead of a filled outline. `simplify` is the stroke-fitting tolerance (default 0.5 px).
- `VectorDoc` is in full-canvas coordinates: a list of `Shape { paint (solid colour), path
  (subpaths of MoveTo/LineTo/CubicTo/Close), stroke: Option<f64> }` in paint order (first = bottom).

Parameters we expose and their mapping to the UI:

| UI control | Config field | Range used |
|---|---|---|
| Colours count | `max_colors` (with `color_precision = 8`, `layer_difference` kept) | 1..=256 |
| Remove specks | `filter_speckle` (px side) | 0..=32 |
| Simplify | `simplify` (px tolerance) | 0..=4 (0 = off) |
| Keep sharp corners | `corner_threshold` (deg) + our DrPTrace corner refit | 30..=120 |
| High detail | working grid long side in Kotlin (1600 vs 1200) | boolean |
| Smooth edges | 3x3 blur before tracing in Kotlin | boolean |
| Threshold (B&W) | `binary_threshold` 0..=255 | 1..=254 |
| Invert ink and paper | pixel inversion before tracing (255 - v) | boolean |
| Colours / Line art / B&W | clustering + fit mode | 3 modes |

Why these values: `color_precision = 8` keeps real source colours (no 6-bit posterisation);
`layer_difference = 16` is vtracer's own default gradient step; `corner_threshold` default 60 deg
is vtracer's default; `filter_speckle` is a side length in px so 4 px means speckles under 16 px
area go; simplify above 4 px visibly rounds museum ornaments; 1200/1600 px keeps trace time on a
phone reasonable (same grids as the current app).

### 3.2 DrPTrace 2.0.0 (as observed)

Pure Java, no `java.awt` in the core package. A raster `IntMap` is flood-filled patch by patch;
for each patch the outer edge is followed on pixel corners (`TraceMachine.followEdge`) giving a
closed lattice polyline, which `IntervalTracer` resamples at a fixed pixel interval and fits with
cubic Beziers. `BezierCurve(origin, dest).fitToPoints(points)` solves for the two control points:
it parameterises the point run along the chord and minimises a least-squares error between the
run and the cubic, refining by hill-climbing (`math/HillClimbSolver`, `math/Solver`). A patch
with an unsupported corner is split (corner detection inside the tracer). `BezierShape` is a list
of cubic curves with a colour and `toSVGPathString()`.

Our use:
1. **Corner-keeping refit ("Keep sharp corners", "DrPTrace Bezier fit")**: after vtracer fits an
   outline, flatten its cubic/line subpath into points at ~1 px spacing, find corners (turn angle
   at a vertex above the corner threshold, measured over an 8 px chord on each side), split the
   loop at corners (or at the two farthest points when a closed loop has none), and fit every
   run with one DrPTrace cubic; runs that collapse are kept as line segments. Corners stay exact
   vertices; smooth runs lose surplus nodes. Output is emitted as anchors with in/out handles.
   This is why the toggle gives cleaner, more point-frugal paths with sharp corners kept.
2. **Fallback engine** when `libvtracer_jni.so` cannot be loaded (e.g. an ABI we did not build):
   colour mode quantises with the existing `ImageTrace.quantize` and masks per label; B&W masks
   by threshold; then `IntervalTracer(pixelsPerNode = 2).traceAllShapes(IntMap)` gives filled
   Bezier shapes in paint order. Line art has no centreline fallback; it falls back to B&W-style
   filled outlines and says so in the message.

## 4. Edge cases

- Empty or fully transparent image: error "Could not trace this image", not a crash.
- Colour count above the number of distinct colours: vtracer returns fewer layers; the count shown
  is the real layer count.
- 1 colour: one layer of the dominant colour.
- Inverted B&W: the luminance-mean threshold is applied to inverted pixels, so ink is the dark
  set after inversion; the output colour stays ink black (one colour).
- All-white or all-dark B&W input: zero foreground shapes is reported as "Nothing to trace in
  this threshold", not an empty saved asset.
- `simplify = 0`: curve simplification off; DrPTrace refit still runs when sharp corners are on.
- No point cap: a dense 1600 px trace may produce tens of thousands of points; the message shows
  the real count.
- Very large source image: decoded with `inSampleSize` and area-averaged to the working grid in
  Kotlin before it reaches Rust; the original node is untouched.
- Offline fetch: clear message "No network: connect and try again", no partial asset saved.
- Native library missing: `VtracerNative.available` is false, the DrPTrace fallback runs and the
  result says "DrPTrace fallback" in the engine line.

## 5. Implementation notes (our structure)

- `rust/vtracer_jni/` — Cargo crate `vtracer_jni` (`crate-type = ["cdylib"]`), pinned
  `vtracer = "=1.1.0"`. One JNI export `Java_com_example_inkstudio_engine_VtracerNative_trace`
  taking ARGB pixels, width, height and an int config array, returning a line protocol:
  `OK <width> <height> <shapeCount>` then per shape `S <fillHex|none> <strokeWidth>` and one
  `P ...` line per subpath with absolute `M/L/C/Z` commands, or `ERR <message>`. Progress is
  written to an `IntArray(3)` (phase, per-mille) shared with the Kotlin caller, and a cancel flag
  is checked so a running trace can stop.
- `scripts/build-vtracer-android.sh` — sets NDK clang linkers for `aarch64-linux-android` and
  `x86_64-linux-android` (API 26), runs `cargo build --release --target ...`, copies the `.so`
  into `app/src/main/jniLibs/<abi>/`.
- `engine/VtracerNative.kt` — `System.loadLibrary("vtracer_jni")` in a `runCatching`;
  `available`, `version`, and `trace(...)` converting the protocol into `TraceDoc`.
- `engine/TraceDoc.kt` — `TracedShape(fillHex: String?, strokeWidth: Float, subpaths:
  List<List<PathAnchor>>)`, `TraceDoc(width, height, shapes, engineLabel, elapsedMs)`.
- `engine/DrPTraceFit.kt` — Kotlin facade over `net.plantabyte.drptrace` for the corner refit and
  the fallback tracer.
- `engine/TraceEngine.kt` — picks vtracer (native) or fallback, applies mode settings, builds the
  `TraceDoc`, computes palette + point count.
- The existing `engine/ImageTrace.kt` is not modified.

## 6. How it will be measured

- JVM unit tests (Robolectric not needed for pure Kotlin): synthetic 2-band image with the native
  library is not loadable on the host, so host tests cover `TraceDoc` parsing, anchor mapping,
  DrPTrace corner refit, fallback tracer, settings encoding, palette extraction and SVG export.
- On the emulator (x86_64, API 36): trace real museum objects from `assets/explore_cc0.json` in
  Colours, Line art and B&W; check layer count, point count, elapsed time, and a side-by-side
  screenshot of the source photo and the traced vector.
- Bar check: colour counts above 8 accepted (e.g. 12, 32), a 1600 px trace with more than 4000
  points in one colour completes (no cap message).

## 7. Licence position

- vtracer 1.1.0 (+ visioncortex 0.9.3, flo_curves 0.8): MIT OR Apache-2.0 — compiled unmodified
  into the native library; notices kept in `third_party/`.
- DrPTrace 2.0.0: MIT — core package source copied with its MIT header kept; notice in
  `third_party/`.
- Potrace / AutoTrace: GPL — not used, not read.

## 8. Open questions

- Whether to ship armv7 (`armeabi-v7a`) native builds or let those devices use the DrPTrace
  fallback. Decision: build arm64-v8a and x86_64 now; fallback covers the rest.
- Whether vtracer's `Cutout` (mosaic) mode should be offered in the UI later; the mockups show
  "stacked shapes · no holes", so Colours uses `Stacked` now.
