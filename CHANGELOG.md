# Changelog

## 1.1.36 (versionCode 38) — 2026-12-31

Build: `ink-studio-1.1.36-debug.apk` (debug, arm64-v8a + armeabi-v7a + x86 + x86_64).

Motion Lab native batch 2 (job 1 / row 522, job 2 / row 529, job 3 / row 462, job 4 / row 331, job 5 / row 81). No UI change.

- Job 1: playback keeps a floating raw frame plus first-frame and segment offsets
  (`FramePosition`, port of lottie-web `AnimationItem`). The displayed frame is
  truncated by default, a subframe switch keeps the fraction, limits clamp, and a
  request for the frame already shown returns early without a redraw. Wired into
  `StudioViewModel.togglePlayback`.
- Job 2: `SpatialBezier` drops tangents at construction when the controls lie on
  the straight line between endpoints or the endpoints coincide, and then uses
  linear interpolation and the straight chord length. Curved segments keep their
  tangents.
- Job 3: shape paths come from a small `EnginePool` that doubles when exhausted;
  `StyleDrawList` releases replaced, removed and dropped paths back to the pool and
  reuses them when a new geometry arrives. Wired into the canvas renderer.
- Job 4: generated node shapes are cached per node object and theme in a weak,
  identity-keyed `ElementShapeCache`; regeneration deletes the old entry and
  releases the old shape. Wired into the canvas renderer path build.
- Job 5: parent placement times local placement is cached per frame in
  `PlacementCache`; a local, parent or frame change invalidates that entry and
  everything below it. Wired into the canvas node draw transform and the
  active-page render metadata.

## 1.1.35 (versionCode 37) — 2026-12-31

Build: `ink-studio-1.1.35-debug.apk` (debug, arm64-v8a + armeabi-v7a + x86 + x86_64).

Motion Lab native batch 1 (job 143, 371, 363, 110, 468). No UI change.

- Job 143: playback frame ticks come from a dedicated timer thread (`PlaybackTicker`,
  port of the OpenToonz FlipConsole idea). A tick only moves the playhead; ticks that
  arrive while the last picture is still being drawn collapse into the newest one, so
  playback follows elapsed time and drops frames instead of slowing down.
- Job 371: a canvas context wrapper (`CanvasContext`, port of lottie-web `CVContextData`)
  keeps its own stack of transform, opacity and style values, applies absolute
  transforms, and sends only changed values to the native canvas. Used for the world
  layer and node transforms; pixels are unchanged (parity test).
- Job 363: the active page render collects per-layer metadata (transform, footprint,
  click target, outline, group, text frame, clip target, vector source, appearance,
  effects reach, frame) and hit testing uses the click targets that were drawn.
- Job 110: block preview images now have a last-access history (`ImageEvictionCache`,
  port of the OpenToonz image cache idea); the Android memory callback drops the
  oldest previews that are not in use on the active board first.
- Job 468: keyframe sampling keeps a moving cursor (`FlatKeyframeProperty`,
  `PreparedTrack.indexAt`) and resumes forward from the last bracket; it resets only
  when the frame moves backwards.

## 1.1.34 (versionCode 36) — 2026-12-31

Build: `ink-studio-1.1.34-debug.apk` (debug, arm64-v8a + armeabi-v7a + x86 + x86_64).

- Fix: after moving a large layer (a page background card) and tapping Undo, the page
  content stayed hidden until the app was restarted. The live Offset preview copy of
  the selected layer was drawn on top of every other layer, so when the layer was a
  background card the preview covered the whole page. The preview now draws in the
  stacking slot of the layer it previews, and only while the Inspector sheet is open.
- The Offset and Blend previews now follow the layer after a move, and are rebuilt
  after Undo and Redo.

## 1.1.33 (versionCode 35) — 2026-12-31

Build: `ink-studio-1.1.33-debug.apk` (debug, arm64-v8a + armeabi-v7a + x86 + x86_64).

Fixes for the slow startup, slow page switching and dot-matrix UI icons:
- Startup: board files are decoded without full-size JSON copies (this crashed the
  old build with OutOfMemoryError on a 192 MB heap), the active board is read once
  instead of twice, and the canvas draws nothing until the board and viewport are
  ready, then fits once from the measured canvas box.
- Save: the typed board stream is compact (defaults omitted; 7.6 MB to 4.36 MB for
  the 14-page sample board), the old 7.6 MB file is renamed to `.bak` instead of
  copied, and the duplicate 7.5 MB `project.json` write is gone.
- Viewport: pan and zoom are saved with the board and restored on the next open;
  rotation/resize refits from the new measured canvas.
- Canvas: off-screen pages and layers are culled, node groups and master placements
  are cached, and per-frame work no longer deep-hashes or deep-compares 1,628 nodes.
- Icons: all 99 UI icons are now Pixelarticons vectors (24x24, MIT, Gerrit Halfmann)
  instead of 11x11 dot grids. The old dot masks remain only as canvas art data.

## 1.1.32 (versionCode 34) — 2026-12-31

Build: `ink-studio-1.1.32-arm64-v8a-debug.apk` (debug, arm64-v8a).

### Jobs in this build

Applied jobs: 1–9, 11–14, 20–23, 37, 41, 50, 63, 65, 69, 89, 94, 96, 101.

Recent features in this build:
- Job 37: viewport animation for fit and zoom-to-selection.
- Job 41: anchor conversion (Sharp, Smooth, Smart) and anchor delete.
- Job 50: playback bounce, finite loops and queued segments.
- Job 63: named layer states and rule-based layer queries with scope chips.
- Job 65: based-on paragraph/character styles, group styles, Next Style and override choices.
- Job 69: board-level cloud delta sync with a full resync every 20 s.
- Job 89: unknown fields on saved `SceneNode` objects survive project and board round trips.
- Job 94: imported SVG objects keep their raw tag and attributes.
- Job 96: one-pass media linking after import with explicit skip policies.
- Job 101: zip export puts placed images in one flat `media/` folder with unique names.

### Skipped jobs (not in this build)

Skipped jobs: 10, 15–19, 24–36, 38–40, 42–49, 51–62, 64, 66–68, 70–88, 90–93, 95, 97–100, 102–105.

Job 10 (deformer cache) has no mesh/deformer model in the app. Full per-job
reasons and nearest real app places are in `progress.md` (batch sections for
jobs 14–23, 24–65 and 66–105).
