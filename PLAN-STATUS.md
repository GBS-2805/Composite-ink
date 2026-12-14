# Plan status

## Phase 0 — clone and map, APK opens — DONE

- **Done:** cloned `Composite-ink` (`23d97eb`) into `ink-native/`; wrote `FILE-MAP.md`; built the debug APK; installed and opened it on an Android 35 emulator.
- **Checked:** `./gradlew assembleDebug` exit 0; `adb install` said `Success`; `MainActivity` is `topResumedActivity`; boot shot at `proof/phase0-boot.png`.
- **Left:** Phase 1 (artboards and scene ownership).

## Phase 1 — artboards and scene ownership — DONE

- **Done:** 12 presets in 4 groups, each with a group and tags; `artboardId` on every node; add places a board to the right; delete removes the board and its layers and refuses the last board; active-board switching; every artboard is drawn and each board's shapes and image/component overlays are clipped to its frame; undo and redo snapshots hold the whole artboard list; an Artboards sheet lists boards, adds presets, deletes and fits all; Undo/Redo added to the top-bar menu.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 7/7 unit tests (12 presets/4 groups, tags, add/delete rules, node ownership, fit bounds, clipping); emulator flow with 3 boards (My first board 390×700, iPad 820×1180, Desktop 1440×900) and their tags; a rectangle clipped at the Desktop frame; delete Desktop → 2 boards; Undo → 3 boards and the clipped rectangle return. Shots and the evidence table are in `proof/`. The app stayed up through the flow (no fatal exceptions).
- **Left:** Phase 2.

## Phase 2 — vector parity — DONE

- **Done:** insert an anchor at a segment and toggle corner/smooth from Direct Select; polygon sides handle on the canvas; gradient editing with angle and start/end stops; blend mode chips; `groupId` group and ungroup, group selection expansion and whole-group drag; align (left/centre/right/top/middle/bottom) and distribute (horizontal/vertical); layer search; text on the canvas with a five-font picker (Sans, Serif, Mono, Cursive, Default); image fit "fill" (`ContentScale.Crop`) and "fit" (`ContentScale.Fit`). The Kotlin ports of `insertAnchorAtSegment`, `toggleAnchorCornerSmooth`, `normalizeNodeFromAnchors`, `computeSnap` and `localToWorld` are in `engine/VectorMath.kt` with KDoc references to `src/ink/services/vectorMath.ts`.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 15/15 unit tests — the 7 Phase 1 tests plus 8 `VectorMathTest` cases (insert anchor, ignore the open end, smooth/corner toggle, normalize, local-to-world with scale and rotation, grid snap, pixel snap, artboard centre guide). Emulator proof on the installed debug APK: all eight drawing tools on one board, a 6→3-sided polygon via its gold handle, a rotated rectangle, all four boolean ops from marquee-selected pairs, Snap to Grid and Snap to Pixel both ON in the Inspector. Shots are in `proof/phase2-*.png`; the APK opened and stayed up through the flow. Group/ungroup, align/distribute, the font picker, gradient and image fill are built and compiled, but were not captured in the final proof shots.
- **Left:** Phase 3.

## Phase 3 — layers — DONE

- **Done:** the Layers panel lists the active artboard top-first with a type icon, name, opacity and blend per row. Drag the grip to reorder; the canvas stack changes with the list. Tap rows for multi-select; long-press for a keyboard-less menu with Rename, Duplicate, Opacity…, Blend mode…, Hide/Show, Lock/Unlock and Delete. Rename edits in place. Groups have a folder row, indentation, a child count and a collapse chevron; a group made from two layers nests, and a selected group can be grouped again. Group visibility/lock/opacity/blend apply to all descendants. The search field filters nodes and keeps their group rows. Layers state is in undo snapshots, and locked nodes are skipped by the canvas hit test.
- **Checked:** `./gradlew assembleDebug` exit 0; 26/26 unit tests (7 artboard, 8 vector maths, 11 layer tree: order, group indentation, collapse, nested groups, search, reorder, nesting, ungroup and pruning). Emulator proof: Star dragged below Rectangle with the stack changed; hide/show; Rectangle locked and a canvas drag left it in place; two layers grouped as Group 1, expanded and collapsed; search filtered out Rectangle; Star Copy duplicated then deleted; Rectangle renamed Card Back; Card Back set to 61% Multiply. Shots are in `proof/phase3-*.png`; the APK opened and stayed up.
- **Left:** none.

## Phase 4 — import fixes — DONE

- **Already there:** the Images tab's Android photo picker (`PickVisualMedia`), `insertImageUri` adding a `NodeType.IMAGE` node named "Photo Layer", `UriImageLayer` drawing it, the IMAGE CROP fill/fit control, and `FigmaBridge.importSvgString` turning SVG rect, circle, ellipse, path, polygon and text into vector nodes.
- **Added:** an SVG file picker (`OpenDocument`, `image/svg+xml`) beside the photo picker. It reads the file, runs it through `FigmaBridge.importSvgString`, centres the paths on the active artboard, and shows "That file is not a valid SVG." for a bad file. Picked photos are copied into app storage, and the scene is saved to `project.json` and loaded on start, so a saved image survives a cold start. Selection handles now draw above the image overlay, so an image has the same corner resize handles and rotation stalk as a vector shape.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 30/30 tests (7 artboard, 8 vector maths, 11 layer tree, 1 project store round-trip, 3 SVG file checks). Emulator proof: SVG picked from Downloads with 3 separate path layers; photo enlarged with visible handles; force-stop and relaunch still shows the resized image and the SVG paths; invalid SVG shows the red error. Shots are in `proof/phase4-*.png`.
- **Left:** none.
