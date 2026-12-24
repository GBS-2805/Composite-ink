# Ink native — file map

Source: `https://github.com/GBS-2805/Composite-ink`, branch `feat/round2-screens`.
Package: `com.example.inkstudio`; app id `com.aistudio.inkstudio.mlabkx`.
Build: JDK 21, Gradle 9.3.1 (wrapper), compileSdk 36, minSdk 26.
Build command: `JAVA_HOME=/tmp/jdk21 ANDROID_HOME=/tmp/android-sdk ./gradlew assembleDebug`.
Tests: `JAVA_HOME=/tmp/jdk21 ANDROID_HOME=/tmp/android-sdk ./gradlew testDebugUnitTest --no-daemon`.
APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Entry and shell

| File | What it does |
|---|---|
| `app/src/main/AndroidManifest.xml` | One activity, `MainActivity`; the `motionlab://board` link handler. |
| `MainActivity.kt` | `InkStudioApp`: Studio (Canvas, Bench, Catalogue) destinations; top bar; sheets; theme. |
| `ui/theme/Theme.kt`, `StudioFonts.kt`, `MockupUi.kt` | Colours, type, light/dark scheme, sheet kit. |

## Canvas and scene

| File | What it does |
|---|---|
| `model/StudioModels.kt` | `SceneNode`, `Artboard`, `LayerGroup`, snapshots, tools, keyframes, tokens, catalogue models. |
| `viewmodel/StudioViewModel.kt` | All editor state: artboards, nodes, groups, selection, tools, viewport, motion, undo/redo, import, export, catalogue, cloud. |
| `data/ArtboardScene.kt` | Pure artboard add, delete, owner, bounds rules. |
| `data/LayerTree.kt` | Layer list rules: filters, rows, group, ungroup, reorder, prune. `build` is used by tests. |
| `ui/canvas/VectorCanvasView.kt`, `CanvasRenderer.kt`, `CanvasGestures.kt` | Pointer input, drawing, selection handles, guides, gestures. |
| `engine/VectorMath.kt`, `MotionEngine.kt`, `LayoutMath.kt`, `LayoutGridMath.kt` | Geometry, snapping, booleans, keyframes, layout and grid maths. |

## Imports and exports

| File | What it does |
|---|---|
| `engine/FigmaBridge.kt` | SVG and Figma JSON import, https-only link fetch with host allowlist and total time limit, plugins, Figma export. |
| `engine/imports/ImportGrouping.kt`, `ImportTypes.kt` | Wrap imported layers in a group; import report and artwork types. |
| `engine/PdfVectorImporter.kt`, `PsdImporter.kt`, `IllustratorImporter.kt`, `DocumentImporter.kt` | PDF, PSD, AI and flat PDF page imports. |
| `data/ImportLimits.kt`, `SvgImport.kt` | File size limits and SVG picker helpers. |
| `engine/SvgExporter.kt`, `ScenePngExporter.kt`, `MultiPagePdfExporter.kt`, `AiExporter.kt`, `psd/PsdWriter.kt`, `AnimatedGifExporter.kt`, `SceneVideoExporter.kt` | Board and multi-board exports. |
| `engine/ExportLayout.kt`, `ExportArchive.kt`, `data/ExportFiles.kt` | Export layout, ZIP archive, file write and share. |

## Persistence and cloud

| File | What it does |
|---|---|
| `data/BoardStore.kt`, `ProjectStore.kt`, `AppSettingsStore.kt`, `ImageStore.kt`, `StyleSetStore.kt`, `GuidePrefs.kt` | Local boards, settings, images, style sets, guide flag. |
| `data/BoardCloud.kt`, `BoardCloudMerge.kt`, `BoardLink.kt` | Firebase Firestore sync and board link handling. |

## UI panels and components

| File | What it does |
|---|---|
| `ui/sheets/WebStudioSheet.kt`, `WebPanelsB.kt`, `WebPanelsBAssets.kt`, `WebPanelsBShared.kt`, `WebPanelTabs.kt` | Sheet tabs: Import, Inspector, Layers, Export, Motion, Settings, Blocks, Style. |
| `ui/components/SceneStackSection.kt` | Flat Layers list with search, filters, batch actions and drag reorder. |
| `ui/components/EditorChrome.kt`, `TopBar.kt`, `TimelinePocket.kt` | Selection bar, top bar, timeline. |
| `ui/components/GooeyToolWheel.kt`, `WheelGlView.kt` | Left asset wheel and right tool wheel (kept). |
| `ui/studio/BenchEditorScreen.kt`, `CatalogueScreen.kt`, `EditableBlockRenderer.kt`, `BlockWebEngine.kt`, `BlockAtomsEngine.kt` | Block bench, catalogue, live block rendering. |
| `data/HtmlBlockCatalogue.kt`, `CatalogueRepository.kt`, `KitsRepository.kt`, `KitsCatalogue.kt`, `BenchoSettings.kt`, `BlockFitClasses.kt` | Bundled catalogue, kits, block metadata. |
| `assets/blocks/`, `assets/kits_previews/`, `assets/web_sources/`, `assets/*.json` | Bundled block pages, previews, sources and catalogue data. |

## State of this branch

- Boards are real saved files (`files/boards/index.json`), and cloud sync is optional through Firestore.
- Every node belongs to an `Artboard`. Groups live per board (`LayerGroup`); Ungroup is in the selection actions menu and works when a group is selected. The Layers sheet list is flat and does not show group rows yet.
- Imports (SVG, Figma/SVG text, link, PDF, PSD, AI) wrap their layers in one group named after the file. A single layer is not grouped.
- Link import accepts only https links from GitHub, raw JSON/SVG and Figma hosts, blocks local addresses and non-443 ports, and stops after 15 s.
- `proof/` screenshots and zips are local only (ignored by Git). README, JSON and small fixtures stay tracked.
- Older stage notes are in `docs/archive/PLAN-STATUS.md`.
