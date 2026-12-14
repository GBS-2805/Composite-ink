# Ink native — file map (Phase 0)

Source: `https://github.com/GBS-2805/Composite-ink`, commit `23d97eb`.
Package: `com.example.inkstudio`; app id `com.aistudio.inkstudio.mlabkx`.
Build: JDK 21, Gradle 8.11.1, compileSdk 36, minSdk 26.
Build command: `JAVA_HOME=/tmp/jdk21 ./gradlew assembleDebug`.
APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Entry and shell

| File | What it does |
|---|---|
| `app/src/main/AndroidManifest.xml` | One activity, `MainActivity`. |
| `app/src/main/java/com/example/inkstudio/MainActivity.kt` | `InkStudioApp`: Canvas, Bench and Catalogue destinations; top bar; bottom sheets; theme. |
| `app/src/main/java/com/example/inkstudio/ui/theme/Theme.kt` | Ink Studio colours, type and the light/dark scheme. |

## Canvas and scene

| File | What it does |
|---|---|
| `model/StudioModels.kt` | `SceneNode`, `Artboard`, `EditorSnapshot`, tools, node types, keyframes, tokens, catalogue models. |
| `viewmodel/StudioViewModel.kt` | All state: one active artboard, nodes, selection, tools, viewport, motion, undo/redo, catalogue, bench, plug-ins. |
| `ui/canvas/VectorCanvasView.kt` | Pointer input: select, move, resize, rotate, pan, pinch, pen, marquee, draw, text edit. Draws one artboard and every node. |
| `ui/canvas/CanvasRenderer.kt` | Grid, artboard background/label, node paint, selection handles, guides. |
| `engine/VectorMath.kt` | Geometry, snapping, anchors, boolean ops, hit tests. |
| `engine/MotionEngine.kt` | Keyframe evaluation, kinetic presets, Lottie export. |
| `data/KitsRepository.kt` | Starter tokens, artboard presets, starter scene, kit definitions. |

## UI panels

| File | What it does |
|---|---|
| `ui/components/TopBar.kt` | Destination pill, artboard menu, inspector, theme, more menu. |
| `ui/components/GooeyToolWheel.kt` | Left asset wheel and right tool wheel. |
| `ui/components/TimelinePocket.kt` | Timeline, play/scrub, undo/redo. |
| `ui/sheets/StudioSheetContainer.kt` | Bottom sheet and its tabs: Shapes, Kits, Blocks, Images, Plug-ins, Inspector, Layers, Motion. |
| `ui/sheets/InspectorLayersSheet.kt` | Inspector fields, grid/snap settings, artboard size chips, layers list. |
| `ui/sheets/AssetsMotionSheet.kt` | Export and motion panels. |

## Other surfaces

| File | What it does |
|---|---|
| `ui/studio/BenchEditorScreen.kt` | Stacked block bench. |
| `ui/studio/CatalogueScreen.kt` | Catalogue of blocks. |
| `ui/studio/EditableBlockRenderer.kt` | Block renderer used by canvas, bench and catalogue. |
| `engine/FigmaBridge.kt` | SVG/Figma import, plug-in fetch and Figma export. |
| `data/CatalogueRepository.kt` | Loads the bundled catalogue JSON. |
| `assets/catalogue_items.json`, `assets/catalogue_brands.json` | Catalogue data. |

## State before Phase 1

- One active `Artboard`. The preset list has 3 entries, and picking one replaces the active artboard.
- `SceneNode` has no `artboardId`. All nodes belong to the one board by position.
- `EditorSnapshot` holds one artboard. Undo and redo never restore an artboard list.
- The canvas draws one artboard and every node. There is no per-frame clipping.

## Phase 1 target files

| File | Phase 1 change |
|---|---|
| `model/StudioModels.kt` | Artboard group and tags; `artboardId` on every node; snapshots hold the artboard list. |
| `data/KitsRepository.kt` | 12 presets in 4 groups, each with tags. |
| `data/ArtboardScene.kt` | Pure add, delete, assign and bounds rules, so the rules can be tested. |
| `viewmodel/StudioViewModel.kt` | Select, add and delete artboards; assign new nodes; undo covers artboards. |
| `ui/canvas/VectorCanvasView.kt` | Draw every artboard and clip each board's nodes to its frame. |
| `ui/canvas/CanvasRenderer.kt` | Artboard label shows the group tags. |
| `ui/components/TopBar.kt` | Artboards sheet: list, tags, add 12 presets, delete. |
| `MainActivity.kt` | Wire the artboard callbacks. |
| `proof/` | Phase 0 boot shot and Phase 1 proof shots. |

## What is real

The canvas, gestures, inspector, layers, selection, motion, undo, catalogue and block bench are real code with real state. There is no server and no saved board file. The APK is a local editor.
