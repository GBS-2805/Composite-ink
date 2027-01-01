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

## Batch: jobs 66 to 105 (next five applicable jobs)

### Hand checks from the previous batch (build 6d87e98)

Screenshots are in `proof/handchecks-65/`.

- Query scope chips: Layers sheet with search "Roboto" shows the Document / Selection / Artboard scope chips and the smart query actions. Screenshot `03-query-scope-chips.png` (a notification banner covers the top edge; chips and list are visible).
- Style editing: long-press on a paragraph style row opens the editor with Based on ID, Next style ID, Save style and Cancel. Screenshot `05-style-edit.png`.
- Anchor conversion and delete: Direct Select on a path shows Sharp, Smooth, Smart, Delete anchor 1 and Fit curve delete. Screenshot `13-anchor-ops.png`.
- Playback bounce and segments: Motion tab with Bounce selected shows "Playback: Bounce". Screenshot `14-playback-bounce.png`. Segments have no UI controls (engine and API only, `PlaybackAdvanceTest`).
- Viewport animation: before and fit end states differ in scale and position (`16-viewport-before.png`, `18-viewport-fit.png`). A mid-frame screenshot was missed, so the animation interpolation itself rests on `ViewportAnimationTest`, not on an emulator frame.

### Jobs 66 to 105

- Job 66: skipped. One-entry memo keyed by input hash. Nearest real caches are `TextFlowCache` and `RenderCacheManager`; they already key results by input signatures, so a smaller one-entry memo adds no value.
- Job 67: skipped. No node-graph executor or graph object to diff. Nearest real place is the per-frame `MotionEngine` / `RenderDirtyTracker` path; it is not an executor graph, so no honest smaller version fits.
- Job 68: skipped. No nested timeline items with start times; the timeline is flat milliseconds. Nearest real place is `PlaybackAdvance` / `TextStory`; no nested time model exists.
- Job 69: done. Send only boards whose saved version changed since the last send, plus a forced full board resync every 20 s. Wired into `BoardCloud` upload and pull; test in `BoardCloudTest`. This is the board-level version of the per-element sync because cloud sync stores whole board files.
- Job 70: skipped. No compiled IR node graph. Nearest real place is `RenderCacheManager` / `LottieTrackCache`; no IR nodes exist to intern.
- Job 71: skipped. No viewport tile renderer. Nearest real place is `RenderCacheManager` and dirty-region redraw; a tile cache would need a tiled renderer that the app does not have.
- Job 72: skipped. No per-element cloud merge; nearest real place is `BoardCloudMerge` (whole-board LWW by `savedAt`). A board-level version/nonce tie-break would be a smaller honest version, but it would not be per-element LWW, so it is left as a follow-up.
- Job 73: skipped. No task chain with priority values. Nearest real place is sequential export and coroutine IO in `ExportFiles`; it has no queued task objects.
- Job 74: skipped. No node graph to content-address. Nearest real place is `RenderCacheManager` hash keys; no graph nodes exist.
- Job 75: skipped. No offset speed curve. Nearest real place is keyframe easing in `MotionEngine`; it has no offset curve to differentiate.
- Job 76: skipped. No old type-name aliases in stored files or migration code. Nearest real place is `BoardStore.migrate`; an alias registry would fit only if historical names existed, and none are present.
- Job 77: skipped. No EDL or channel-code model. Nearest real place is the timeline track list; it has no channel codes to map.
- Job 78: skipped. No metadata patch providers or locks. Nearest real place is `SceneNode.locked` and style/token stores; they are not patchable metadata records.
- Job 79: skipped. No reading library or book catalog. Nearest real place is Explore / catalogue; it has no KOReader, Kobo or Tachiyomi data.
- Job 80: skipped. No state-machine instance or pool list rows. Nearest real place is saved `LayerState` values; they are static visibility/effect presets, not restartable state machines.
- Job 81: skipped. No state-machine actions or listeners in a graph. Nearest real place is prototype link triggers; they are not state-machine actions.
- Job 82: skipped. No state-machine transition flags. Nearest real place is `PrototypeTransition`; it is a single style enum, not flag bits.
- Job 83: skipped. No state-machine layers to settle or freeze. Nearest real place is `LayerState` / locked layers; no state-machine runtime exists.
- Job 84: skipped. No book library to restore. Nearest real place is `AssetLinks` relink for missing images; a smaller size+checksum search for moved image files could fit, but not for books.
- Job 85: skipped. No reading server or read lists. Nearest real place is Explore saved assets; they are not sorted map or CBL reading lists.
- Job 86: skipped. No page API server. Nearest real place is `ExploreFetch` / Drive image loading; an HTTP cache would be a different client feature, not page API caching.
- Job 87: skipped. No book covers to mosaic. Nearest real place is board thumbnails; no cover composition exists.
- Job 88: skipped. No gaussian splat renderer or CPU splat sort. Nearest real place is canvas path drawing; no splats exist.
- Job 89: done. Unknown fields on each saved object are kept across project and board decode and encode. Wired into `ProjectStore` and `BoardStore`; test in `ProjectObjectFieldsTest` (plus `UnknownFieldsTest`).
- Job 90: skipped. Nearest real place is the persisted model serializers in `ProjectStore` / `BoardStore` and `BoardStore.VERSION`. A smaller honest version (a generated schema/version map with a drift test) would fit, but it is developer metadata with no runtime user path, so it is left as a follow-up.
- Job 91: skipped. No 3D light or cascaded shadow map. Nearest real place is `shadowBlur` and layer FX; they are 2D effects.
- Job 92: skipped. No list item model with side attributes. Nearest real place is `SceneNode`; typed per-item attributes would duplicate the object fields added for job 89.
- Job 93: skipped. No node-graph framework or function-signature UI metadata generator. Nearest real place is block catalogue metadata in `WebBlocks`; it is static, not generated from signatures.
- Job 94: done. Imported SVG objects keep their raw tag and attributes in `SceneNode.sourceProps`, saved with the project. Wired into `FigmaBridge.importSvgString`; test in `FigmaBridgeSvgImportTest`.
- Job 95: skipped. No EDL comments or EDL model. Nearest real place is timeline/motion data; it has no comment channel.
- Job 96: done. One-pass media linking after read/import with explicit policies (link all, skip existing links, skip blank name). Wired into image placement and document import in `StudioViewModel`; test in `LinksG6Test`.
- Job 97: skipped. No EDL transitions tied to incoming clip starts. Nearest real place is prototype transitions; they are not clip transitions.
- Job 98: skipped. No EDL writer. Nearest real place is the export bundle; it does not write EDL files.
- Job 99: skipped. No splat decimation or moment matching. Nearest real place is image trace / vector simplify; not splats.
- Job 100: skipped. No clip transitions to expand into pre/transition/post triples. Nearest real place is keyframe interpolation; it has no clip transition object.
- Job 101: done. Zip export puts placed images in one flat `media/` folder with unique base names, no overwrite, and explicit missing-media policy. Wired into `ExportFiles.zipFiles`; test in `FlatMediaFolderTest`.
- Job 102: skipped. No EDL timecode parser or writer. Nearest real place is timeline milliseconds; no reject/repair mode exists.
- Job 103: skipped. No scene hierarchy matrix flags. Nearest real place is direct transform computation in the canvas renderer; there is no cached matrix pass to update.
- Job 104: skipped. No gaussian splat sort keys. Nearest real place is canvas draw ordering; it uses layer order, not splat depth keys.
- Job 105: skipped. No precomp layers. Nearest real place is `RenderCacheManager` sharing; there is no precomp layer list.

Applied jobs from this range: 69, 89, 94, 96, 101 (five jobs).

Commits:
- Job 69: `472db80`
- Job 89: `5c219e8`
- Job 94: `a61850a`
- Job 96: `38f2f9b`
- Job 101: `bd02fb0`

Post-audit fixes for this batch:
- Job 69: delta planning now uses the post-merge board set, so remote-winning boards record the saved version; a background resync loop calls pull every 20 s while signed in.
- Job 89: per-object extra-field merge and extract live in shared `UnknownJson` helpers; malformed node entries return null instead of throwing in `BoardStore.decodeBoard`.
- Job 101: zip media entries now include only exported boards (plus master images); flat media names no longer reserve root bundle names; wiring test in `ExportMediaZipTest`.
- Scope notes: job 89 covers `SceneNode` objects (top-level project/board fields were already covered by job 22); job 94 covers SVG imports (other importers do not expose source XML properties).

Motion Lab native batch 1 (copy-allowed medium ideas):
- Job 143: done. Playback frame ticks come from a dedicated timer thread (`engine/PlaybackTicker.kt`, port of OpenToonz FlipConsole) and missed ticks collapse while the last picture is drawn. Wired into `StudioViewModel.togglePlayback` and the playback stop points; test in `PlaybackTickerTest`.
- Job 371: done. Canvas context wrapper with its own state stack, absolute transforms and change-only native calls (`engine/CanvasContext.kt`, `ui/canvas/AndroidCanvasNative.kt`, port of lottie-web CVContextData). Wired into the world layer and node draw path in `CanvasRenderer`/`VectorCanvasView`; tests in `CanvasContextTest` and `CanvasContextRenderTest` (pixel parity).
- Job 363: done. The active page render collects per-layer metadata (transform, footprint, click target, outline, group, text frame, clip target, vector source, appearance, effects reach, frame) and gesture hit testing uses the drawn click targets (`engine/RenderMetadata.kt`, `VectorCanvasView`, `CanvasGestures.routerNodes`, port of Graphite RenderMetadata). Wired into the placed-layer loop; test in `RenderMetadataTest`.
- Job 110: done. Block preview image cache has a last-access history and shared ids (`engine/ImageEvictionCache.kt`, port of OpenToonz TImageCache) and `MainActivity.onTrimMemory` drops the oldest unreferenced previews first. Wired into `BlockPreviewStore`; test in `ImageEvictionCacheTest`.
- Job 468: done. Moving keyframe cursor in `FlatKeyframeProperty.sample` and `PreparedTrack.indexAt` (port of lottie-web PropertyFactory): resumes forward, resets only on a backward move. Wired into keyframe sampling used by `MotionEngine`; test in `KeyframeCursorTest`.

Motion Lab native batch 2 (copy-allowed medium ideas):
- Job 1 (row 522, lottie-web AnimationItem/SVGRendererBase/CanvasRendererBase): done. `engine/FramePosition.kt` keeps the raw floating frame apart from the displayed frame, adds first-frame and segment offsets, clamps to animation and segment limits, truncates by default with a subframe switch, and skips a render request for the frame already shown. Wired into `StudioViewModel.togglePlayback`; test in `FramePositionTest`.
- Job 2 (row 529, lottie-web PropertyFactory/bez.js): done. `SpatialBezier` in `engine/LottieInterpolation.kt` checks at construction whether the controls lie on the straight line between the endpoints (or the endpoints coincide), then drops the tangents and uses linear interpolation with the chord length. No 3D rotation tracks exist in the app, so quaternion slerp was not added; test in `SpatialSimplifyTest`.
- Job 3 (row 462, lottie-web pooling/ShapeProperty/TrimModifier): done. `engine/EnginePool.kt` is a small pool that doubles when exhausted; `StyleDrawList` releases replaced, removed and dropped shape paths and reuses them, wired into `CanvasRenderer` path building. No curve-length table exists in the app. Test in `EnginePoolTest`.
- Job 4 (row 331, Excalidraw shape.ts/export.ts): done. `engine/ElementShapeCache.kt` caches one generated shape per element object and theme in a weak identity map; regeneration deletes and releases the old shape. `CanvasRenderer` uses it for node path generation. The native PNG export renders one bitmap per page and has no tile loop, so no per-export tile scope exists. Test in `ElementShapeCacheTest`.
- Job 5 (row 81, OpenToonz tstageobject.cpp): done. `engine/PlacementCache.kt` multiplies parent placement by local placement, caches the result and local placement by frame, and invalidates the entry and descendants on a change. Wired into `CanvasRenderer.drawSceneNode` through `VectorCanvasView` so the actual drawn node transform uses page placement times node local placement; the active-page metadata uses the same cache entries. The app has no nested layer transform tree. Test in `PlacementCacheTest`.
