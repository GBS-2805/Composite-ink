# Motion Lab 105-copy progress

## Batch: jobs 14 to 18 (and next applicable jobs in plan order)

- Job 14, branchable history DAG: done. Wired into `StudioViewModel` undo, redo, preview, step removal and restoration; tests in `HistoryDagTest` and `HistoryWiringTest`.
- Job 15, per-face shaping plan cache: skipped. The app has no OpenType shaping plan or feature-to-lookup map. It uses Compose text layout and a direct `TextOutliner` glyph walk (`FontFiles` + `TextOutliner`). Building a plan cache would be a toy with no lookup data to cache.
- Job 16, 192-bit glyph digest for lookups and subtables: skipped. The app has no GSUB/GPOS lookup or subtable tables to skip. Its only glyph access is direct FontBox glyph lookup in `TextOutliner`.
- Job 17, per-glyph 32-bit feature mask: skipped. The app has no per-feature lookup pass or OpenType feature map. Adding a mask without lookup passes would not affect real text drawing.
- Job 18, Rive state-machine bind in one pass: skipped. The app has no state machine instance, global view model, view model instance or data context. `PrototypePreviewOverlay` only follows artboard links and has no bindable data model.
- Job 19, text on a path: skipped. `SceneNode` has no path-text model, no handle-limited runs and no baseline path. `TextFlow` only lays text through rectangular frames.
- Job 20, artistic and frame text plus shape-to-frame: done. Added `TextFrames` type helpers and wired shape/artistic conversion in the inspector and view model; tests in `TextFramesTest`.
- Job 21, typed object stream through a temporary file: done. Board saves use `TypedSceneStream` with header, version, frame count, class tags, old-file `.bak` backup and atomic replace; old JSON still loads; tests in `TypedSceneStreamTest`.
- Job 22, keep unknown fields and unknown schema objects: done. `UnknownJson` preserves unknown board, project and typed-stream fields on round trip; tests in `UnknownFieldsTest`.
- Job 23, tween between captured state and a target frame: done. `MotionTween` and `MotionEngine.blendTransform` are wired into timeline scrubbing and canvas evaluation; tests in `MotionTweenTest`.

Batch applied jobs: 14, 20, 21, 22, 23 (five jobs).
