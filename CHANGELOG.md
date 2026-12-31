# Changelog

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
