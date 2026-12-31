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

## Loose ends from batch 14 to 23

- Job 14 UI caller: the app has no history panel. It has only undo and redo buttons in the timeline pocket and bottom bar. Branch preview, step removal and restoration stay as view-model API only.
- Job 23 emulator recheck: final build launched on the emulator. Timeline bar opened, slide-up preset added keyframes to a text layer, and a 6-second drag moved the playhead from 0.0s to 2.2s. Canvas followed the scrub. Screenshots: `proof/batch-14-23/05-launch-final.png`, `07-timeline-open.png`, `08-scrub-start.png`, `09-mid-drag-2s.png`, `10-mid-drag-4s.png`.

## Batch: next jobs after job 23 (plan order)

- Job 24: skipped. The app has no stack of time-ranged clips with gaps to flatten. Layers are not clips with start and end ranges.
- Job 25: skipped. No transition object or clip cursor exists.
- Job 26: skipped. No animation data completion pipeline with colour arrays, absolute tangents and linked precomp layers.
- Job 27: skipped. No per-element shape and bitmap cache keyed by element id on replacement.
- Job 28: skipped. No OpenType kerning pair records or class matrices.
- Job 29: skipped. No level reference object with DPI, gamma and other per-level settings.
- Job 30: skipped. The app has no server, archive or multi-instance page API.
- Job 31: skipped. The app has no collaboration room or relay.
- Job 32: skipped. No gaussian splat renderer or GPU splat cache.
- Job 33: skipped. No node-graph compiler or built-node pool.
- Job 34: skipped. No mesh deformer column or stage-object parent link.
- Job 35: skipped. No mesh level builder from raster transparency.
- Job 36: skipped. Canvas drawing is direct Compose drawing; no state-key sorted instanced draw batches.
- Job 37: done. Viewport animation uses geometric zoom and pan weight derived from the zoom blend, with exact end values. Wired into fit and zoom-to-selection.
- Job 38: skipped. No cluster light, decal or probe buffer.
- Job 39: skipped. No HDR tonemap stage or environment settings.
- Job 40: skipped. No tonemap stage without environment.
- Job 41: done. Sharp, Smooth and Smart node conversion plus keep-geometry and fit-curve node delete, wired into the anchor inspector.
- Job 42: skipped. No left tool panel or per-workspace editable tool list; the app toolbar is fixed.
- Job 43: skipped. No mesh warp deformer or As-Rigid-As-Possible solver.
- Job 44: skipped. No parallel loop helper or large parallel CSG workload.
- Job 45: skipped. No multi-output renderer that shares one machine across outputs.
- Job 46: skipped. No xsheet frame column with cell runs.
- Job 47: skipped. No level file sequences with frame-id addressing.
- Job 48: skipped. No nested child xsheet or sub-scene level.
- Job 49: skipped. No Skeleton tool, bone list or parent chain stored as a rig.
- Job 50: done. One playback advance routine handles wrap, completion, bounce direction, finite loop counts and queued segments. Wired into playback, preview time and motion sampling.
- Job 51: skipped. No gaussian splat or SOG image format.
- Job 52: skipped. The keyframe model stores one value and has no Lottie end-value field to normalise.
- Job 53: skipped. No lazy layer objects with in and out frame windows; scene nodes are always active.
- Job 54: skipped. No book or series metadata records to vote or aggregate.
- Job 55: skipped. The app timeline uses plain milliseconds and per-export frame rates; it has no rational time value or multiple timeline rates.
- Job 56: skipped. No GPU resource free list or fence ring.
- Job 57: skipped. No persistent mapped GPU upload buffers.
- Job 58: skipped. No OpenType cmap subtables or glyph getter cache.
- Job 59: skipped. No OpenType shaping buffer clusters or safe-break flags.
- Job 60: skipped. No OpenType shape plan key.
- Job 61: skipped. No OpenType lookup stages to sort and merge.
- Job 62: skipped. No OpenType shaping operation budget or output length cap.
- Job 63: done. Named layer states save visibility and effects; rule-based queries match name, regex, type, lock and colour tag with document, selection or artboard scope. Wired into the Layers sheet and project file.
- Job 64: skipped. No insertion-target, solo, outline-view or select-by-attribute selection model; the app has single, marquee and group selection only.
- Job 65: done. Based-on paragraph and character styles, group styles, Next Style and sequence apply, keep/drop override choice, and clear local formatting. Wired into styles sheet and project file.

Applied jobs from this range: 37, 41, 50, 63, 65 (five jobs).

Post-audit fixes for this batch:
- Job 63: on-device check found Android bytecode verifier rejected the oversized SceneStackSection after the inline layer-states UI was added. The UI now lives in LayerStatesSection.kt; Layers sheet opens without crash. Query UI has Document/Artboard/Selection scope chips and does not run on an empty query.
- Job 65: updating a base paragraph or character style now re-renders every text node whose style chain uses it. Override diffs resolve the parent chain and keep untouched inherited fields inherited.
