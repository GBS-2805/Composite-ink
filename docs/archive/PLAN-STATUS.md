# Plan status

## Round-2 emulator run, fixes and gap close — DONE (2026-12-22)

- **Emulator:** debug APK installed on `emulator-5554` at 393 × 852 dp (1032 × 2236 px, 420 dpi). Shots are in `proof/round2/` with `proof/round2/README.md`: dark 01–30 and light 01–16 cover the coach, canvas, Add/Tools pop-ups, pen bar, Shapes sheet and grid, Layers rows, vector and card Inspector, selection bar, colour picker, nudge pad, Export (formats, options, AI result), Motion, Settings, prototype player, flow map, Frame sheet.
- **Fixed on screen:** the rotate HUD was drawn over the nudge pad footer and over the Add pop-up. It now hides while the nudge pad or an Add/Tools pop-up is open (`MainActivity.kt`, `showRotateHud`). Verified in `dark-28-nudge-measured.png`, `light-02-add-popup.png`, `light-16-nudge.png`.
- **Gaps closed from the earlier stage list:**
  - Coach ring and nudge pad anchor to the measured Tools / pill row (`onGloballyPositioned` → `boundsInWindow`, `CanvasToolPop.kt`, `OnCanvasNudgePad.kt`, `FirstRunTipsOverlay.kt`). Ring was (751,1845,1003,1987) px against pill (759,1853,995,1979) px, i.e. ±3 dp. Nudge pad top at y = 1106 px, pill row top at 1853 px.
  - Haptics preference is now live: `hapticsEnabled` in `StudioUiState`, saved in `AppSettingsStore` with `snapToGuides`, `snapToGrid`, `snapToPixel`; provided through `LocalHapticsEnabled` and read by `rememberGatedHaptic()` (`Haptics.kt`) at the haptic call sites; Settings switch uses `vm.setHapticsEnabled`.
  - Colour picker: OPACITY slider (`alpha` / `onAlphaChange`) wired to layer opacity in the quick-bar fill picker and the Inspector fill picker (30 % set on the card, Fade cycle restored 100 %); `Pick` pill (`onStartPick`) arms the canvas eyedropper (`ToolId.EYEDROPPER`).
- **Device exports:** AI → Android share sheet "Sharing 1 file my-first-board.ai"; file `cache/exports/my-first-board.ai` (42 176 bytes, header `%PDF-1.4`). PSD (this board, 2×) → share sheet; `my-first-board.psd` (7 644 184 bytes, header `8BPS`, version 1, 780 × 1400, 8-bit RGB). ZIP (all boards, 2 artboards: Social poster 1080 × 1350 and iPhone 16 393 × 852) → share sheet "Sharing 1 file inkstudio-all-boards.zip"; 136 471 bytes, header `PK\x03\x04`, 4 valid entries (2 PNG @2× and 2 SVG). Copies at `proof/round2/exports/`; shots `dark-26-export-psd-result.png`, `dark-27-export-all-boards-zip.png`, `dark-27b-export-zip-result.png`.
- **Export PSD (all boards) at 2× — fixed and verified on device (23:24):** the earlier build threw `OutOfMemoryError` after a 12 s main-thread stall. Now `ExportFiles.psdFile` runs on `Dispatchers.Default` (file write on `Dispatchers.IO`) and streams with `PsdWriter.writeTo`; the writer holds one layer plane, one canvas channel and the caller's pixels at a time (records, section lengths are computed first). Result: `iphone-16-all-boards.psd` (53 897 722 bytes, `8BPS` v1, 3042 × 2700, 2 layers: Social poster 2160 × 2700 and iPhone 16 848 × 1748), share sheet opens, no OOM in logcat, exact-size check (section length → composite → end of file) passes. `iphone-16.psd` (this board, 786 × 1704, 1 layer) also re-exported and checks out. The old whole-array `PsdWriter.write` still exists for tests and now has an exact-size unit test (`psdSectionLengthsPointAtTheComposite`, 245 tests total). Copies in `proof/round2/exports/`.
- **Checks (final source):** `JAVA_HOME=/tmp/jdk21 ./gradlew assembleDebug --no-daemon` passed after the last edit, then `./gradlew testDebugUnitTest lintDebug --no-daemon` — BUILD SUCCESSFUL, 244 tests, 0 failures, 0 lint errors.
- **Not fixed (known limits):** a live HTML block (AndroidView/WebView) draws above Compose overlays, so its text shows faintly through the nudge pad (`light-16-nudge.png`); board content keeps its own colours, so the cream heading is faint on the light canvas; the sheet viewport is 312 dp, so several sheets need scrolling.
- **All-boards exports from the mockup board (2026-12-23, 00:11–00:30; "My first board" 390 × 700, First board starter with 5 layers, + iPhone 16 393 × 852 artboard added from More → Artboards):** scope row `All boards · 2`, share sheet opened for all six, files in `proof/round2/exports/`, shots `dark-31`…`dark-36`. PNG 2× → `my-first-board-all-boards@2x.png` (75 221 B, `\x89PNG`, 1662 × 1704 RGBA); SVG → `my-first-board-all-boards.svg` (4 207 B, 831 × 852, groups `board-my-first-board`, `board-iphone-16`, valid XML); AI → `inkstudio-2-boards.ai` (67 064 B, `%PDF-1.4`, 2 pages, MediaBox 390 × 700 and 393 × 852); PDF → `inkstudio-2-boards.pdf` (same bytes as the `.ai`); PSD 2× → `my-first-board-all-boards.psd` (18 793 666 B, `8BPS` v1, 1662 × 1704 RGB, layers "My first board" 780 × 1400 at (0,0) and "iPhone 16" 848 × 1748 at (876,0), exact-size check passes); ZIP → `inkstudio-all-boards.zip` (70 822 B, `testzip()` OK, 4 entries: 2 PNG @2× + 2 SVG). The earlier 23:30–23:38 all-boards run was on the "Social poster" board and was replaced.
- **All-boards canvas now includes device-frame margins — fixed and re-exported (2026-12-23, 00:50–01:10):** `ExportLayout.layout` sizes each board by its outer box (artboard + `DeviceFrames.margins`: bezel, buttons, hinge, base), so the canvas is 862 × 874 (1724 × 1748 at 2×) for the mockup board run; before it was 831 × 852 and cut the iPhone 16 frame. New unit tests `layoutBoxIsTheDeviceFrameOuterRect`, `layoutSingleDeviceBoardIsTheFrameBox`; `testDebugUnitTest assembleDebug` BUILD SUCCESSFUL, 247 tests, 0 failures. Fresh install on `emulator-5554`; all six all-boards exports re-run with `All boards · 2`, share sheet each time, files refilled in `proof/round2/exports/`: PNG `my-first-board-all-boards@2x.png` 86 731 B, 1724 × 1748 (viewed: full frame in view); SVG `my-first-board-all-boards.svg` 4 207 B, 862 × 874, phone group `translate(438 0) translate(-454.5 11)` ends at 862/874; AI `inkstudio-2-boards.ai` 67 051 B, 2 pages, MediaBox 390 × 700 + 393 × 852, images 780 × 1400 and 848 × 1748; PDF `inkstudio-2-boards.pdf` 67 064 B, same pages/images (differs from the `.ai` only in the blob pose on page 1); PSD `my-first-board-all-boards.psd` 19 338 178 B, 1724 × 1748, layers "My first board" 780 × 1400 at (0,0) and "iPhone 16" 848 × 1748 at (876,0) → right 1724, bottom 1748 = canvas edge, exact-size check passes, composite decoded and viewed; ZIP `inkstudio-all-boards.zip` 70 822 B, 4 entries (`iphone-16-393x852@2x.png` 848 × 1748, `iphone-16-board.svg` 424 × 874). Shots `dark-31`…`dark-36`.
- **AI page picking up Export-sheet text — fixed and verified on device (2026-12-23, 02:21):** the first AI export of the 00:50 run (76 139 B) had page 1 drawn with the sheet title "Take it with you." over the board and the kicker missing. Cause: the export ran on `Dispatchers.Default` with the Compose `TextMeasurer` the Export sheet created on the main thread (its layout cache is not thread-safe). Fix: `ExportFiles` now creates its own `TextMeasurer` inside each export with the cache off (`cacheSize = 0`, `exportTextMeasurer(fontResolver)`), and the callers pass `fontResolver` instead of a shared measurer (`MainActivity.kt`, `WebPanelsBAssets.kt`, `WebPanelsB.kt`, `WebPanelsBShared.kt`). `testDebugUnitTest assembleDebug` BUILD SUCCESSFUL, 247 tests, 0 failures. Reinstalled on `emulator-5554`; AI all-boards export `inkstudio-2-boards.ai` 67 051 B, 2 pages, images 780 × 1400 + 848 × 1748; page 1 image extracted and viewed: kicker "INK STUDIO" present (842 orange px, same as the PDF), no sheet text; pixel diff vs the clean PDF page 1 only inside the blob box (552, 686)–(765, 1074). Two more AI exports while the sheet was scrolled: byte-identical page 1. Sample of the old corrupt page: `proof/round2/corrupt-page1-ai-sample.png`; shot `dark-33` retaken.
- **Earlier finding (fixed):** all-boards canvas clipped the device frame `ExportLayout` sums artboard sizes only (390 + 48 + 393 = 831 × 852), but the iPhone 16 frame is drawn 31 px right and 22 px below its artboard. In the PNG, the SVG viewBox and the PSD composite the right side and bottom of the phone frame are cut (PSD layer ends at 1724, 1748 against a 1662 × 1704 canvas). AI/PDF pages and ZIP per-board files are not clipped. Seen in `exports/my-first-board-all-boards@2x.png`.
- **Boards → New board check (2026-12-23):** no overwrite. `createBoardFromTemplate` saves the active board first, then adds the new file to the index; device `files/boards/index.json` holds both "My first board" (1 artboard, 5 layers intact after reopening) and "Social poster" (2 artboards). No code change.
- **Not checked this run:** AI/PSD import on this build, widths 320/343/430, font scale, RTL, TalkBack. PSD files were checked by header and layout parse in Python and by the unit-test round trip with `PsdParser`, not opened in Photoshop. PDF/AI/SVG/PNG files were checked by header and structure parse only, not rendered in a viewer.
- **Not pushed:** `feat/round2-screens` stays local.

## Round-2 screens plan — stages 1-14 implemented on `feat/round2-screens` (2026-12-22)

Branch `feat/round2-screens` cut from `origin/main` (`a938690`). Mockups and plan live on `design/ui-mockups` (commit `23f32c7`). 14 stages, one or more commits each: Stage 1 (`6ecd8b0`), Stage 3 (`822be3a`), Stages 5-6 (`cdfa91a`), Stage 8 (`2af343e`), Stages 13-14 + 1e (`dd67d5e`), Stages 2/4/11/12 + 1f (`a5ffd79`), Stages 9-10 (`295f32d`), Stage 7 (`6062c5b`).

- **Checked:** `JAVA_HOME=/tmp/jdk21 ./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon` — BUILD SUCCESSFUL after Stage 7; 244 unit tests, 0 failures; lint 0 errors; debug APK builds.
- **Not checked:** no emulator or device run in this session, so no dark/light shots, no touch checks, no `wm size` width checks (320/343/430). No proof shots were taken for these stages. Items left by the agents: the coach ring and nudge pad use a computed pill rect, not a measured `onGloballyPositioned` rect; haptics pref is not yet consulted by haptic calls; the colour picker has no opacity slider and no eyedropper Pick; Haptics/Snap prefs are persisted only; scans on device are needed for AI/PSD/one-file exports.
- **Risks/notes:** Stage 13 rows actually live in `ui/components/SceneStackSection.kt`; Stage 3 shape controls live in `WebVectorInspector` (shapes route there); Stage 1e `WHEELS_ENABLED` is in `WebPanelsB.kt`; `MobileGuide.kt` was deleted and `GuidePrefs` key is `mobile_guide_v2`.
- **Not pushed:** the feature branch stays local until asked.

## Sheet sweep (dark + light) and color picker tests — DONE (2026-12-22)

- Swept every top tab (Edit, Layers, Styles, Library + Kits/Shapes/Images/Icons/Plug-ins/Frame, Motion, Timeline, More -> Export/Share/Import/States/Settings) in dark and light on emulator-5554; shots in `proof/sheet-redesign/sweep/`.
- Fixed 6 defects: Separate pill squeezing the tab row (moved to header); active More-page chip cut at the right edge (scroll effect keys on label + Separate, 8 dp end padding); Motion player row overflow clipping "TIMELINE" to "TIME" (pills on own row, 34 dp); timeline track labels clipped ("OPACIT"/"ROTATI", label column 52 -> 72 dp); Plug-ins header collision + truncated URL placeholder; fixed-height titles clipping descenders in `WebPanelTitle`/`MockTitle`/Styles token title (height caps removed, subtitle 9.5 -> 13 sp).
- Added `SheetColorPickerTest` (9 tests) for HEX/RGB/CMYK/HSV conversions; picker math is pure Kotlin (no AndroidColor) so it runs on the JVM.
- Checks: `./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon` BUILD SUCCESSFUL. Notes: `proof/sheet-redesign/README.md`.
- Not covered: Edit -> Colors sub-tab (no Bencho block on this board), vector inspector, Kits detail, atom piece card, font scale > 1, localized labels, RTL.


## Bottom sheet redesign — DONE (2026-12-22)

- **Top tabs:** removed the Design/Assets/Motion/File group row and the second tab strip; one row now: Edit · Layers · Styles · Library · Motion · More. Library holds Kits/Shapes/Images/Icons/Plug-ins/Frame as an in-page filter row; More is a 48 dp menu (Export, Share, Import, States, Settings) and shows the active page name. Kits brands are one source dropdown instead of seven pills; Motion Lab's duplicate brand row is gone.
- **Type scale:** every sheet font below 13.6 sp remapped up (5–6 sp → 10.5–11, 7 sp → 11.5–12, 8–9 sp → 12–13, 10–12 sp → 13.5–14) in `ui/sheets/*.kt`, `theme/MockupUi.kt`, `ColorContrastBar.kt`, `TextTypographyCard.kt`; line heights scale with the font. Header 19 sp, tabs 13–13.5 sp, footer 11 sp.
- **Inputs:** Inspector/Vector number boxes are 60 dp with − / + steppers; image Fit/Fill is a segmented control; pills 36 dp, buttons 44 dp, switches 46×28, segmented controls 46 dp; Fill & Stroke card has Fill / Opacity slider + value / Stroke / Stroke width rows that open the picker.
- **Colour picker:** new `ui/sheets/SheetColorPicker.kt` — HSV wheel (bitmap, no gradient seam), brightness slider, HEX / RGB / CMYK switch with synced editable fields, presets, pinned Cancel/Apply. `ColorPickerDialog` now wraps it, so Colors, Styles tokens, Vector inspector and Layer inspector all use it.
- **Checked:** `./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon` BUILD SUCCESSFUL. Emulator 393×852 dark: single tab row, Library sub-tabs, source dropdown, layer inspector stepper fields, Fill/Opacity/Stroke card, wheel picker; `#18181B` showed RGB 24/24/27 and CMYK 11/11/0/89; wheel + Apply changed Fill to `#1B011A`, persisted after relaunch. Shots and notes: `proof/sheet-redesign/README.md`.
- **Not checked:** light theme of the new sheet/picker on screen; Vector inspector top, Timeline, Export body, Share, States, Import, Plug-ins, Shapes, Frame; atom piece card; font scale > 1, long/localized labels, RTL.


## Combined plan (AI snapshot + block touch) — DONE (latest)

- **Plan:** `docs/superpowers/plans/2026-12-21-ink-native-combined-plan.md`, 11 phases. Phases 1–5 ported the AI Studio snapshot by hand on our mobile base (kept one-finger UI, Gradle/AGP, `SheetMetrics`, `FRAME` tab in Assets, `SelectionActionBar`, `MobileGuide`, WCAG colours).
- **Block touch (Phases 6–10):** new `data/BlockFitClasses.kt` (`LAYOUT` / `COMPACT`, curated `fit` in `block_catalogue.json`, runtime safety net); live page measured to `contentBox` (JS computes visible content box, `ScaledBlockContainer` scales/offsets by it, height derives from width); whole block rectangle belongs to the live page; editor chrome sits outside it (corner handles, 48 dp move grip above the top edge drawn as `block_move_grip`, 20 dp outer band, ATOMS pill); multi-pointer touch forwarded to the WebView in its own pixel space; tap and double-tap no longer enter atoms mode (ATOMS pill only, Back exits); LAYOUT blocks fill the board on drop; COMPACT blocks land centred then settle at natural size; resize snaps to board / 75% / 50% (LAYOUT) or natural / board (COMPACT); fit actions in `SelectionActionBar` and Inspector (Fit to board, or Fit content + Fill board width), Inspector width editable with −/+ steps and read-only derived height.
- **Note:** on a selected live block the move grip takes priority over the old rotate knob in the same spot; rotate from the Inspector or the rotate HUD.
- **Checked:** `./gradlew testDebugUnitTest --no-daemon` — 168 tests, 0 failures (includes new `BlockTouchTest` and updated live-touch gesture test). `./gradlew lintDebug assembleDebug --no-daemon` — BUILD SUCCESSFUL. APK copied to `ink-one-finger-debug.apk`.
- **Not checked:** no emulator or device run in this session (no `adb`/emulator in the VM). Live WebView multi-touch, content-box scaling and the new overlay drawings were not seen on screen.

## Phone layout audit — 393 × 852 — DONE

- **Captured:** every screen at 393 × 852 dp (1032 × 2236 px, density 420) with a board loaded. The 25 before shots are in `proof/screens/`; the same 25 names are in `proof/screens/after/`.
- **The truth about tabs:** all 16 tabs (Import, Inspector, Colors, Shapes, Styles, Kits, Blocks, Images, Export, Icons, Plug-ins, Motion, Layers, Share, States, Settings) are tabs inside one shared `ModalBottomSheet`, not full pages. The phone sheet is 72% high, keeps the board visible at the top, has a drag handle, rounded top, scrim and swipe-down close.
- **Fixed:** status and navigation-bar insets on canvas, Bench, Catalogue and every sheet; the wrapped tab strip and brand/category chips no longer clip labels; canvas fit follows the active artboard, uses density-correct text and hides the board label on a phone; the tool-wheel orbs are a non-overlapping ring above the home bar; the timeline pocket sits above the wheels and keeps Undo/Redo in its header; Catalogue category filters collapse behind `Filter (n)` so blocks are visible immediately; wide Bench/Catalogue previews fit the card instead of cropping a headline; explicit buttons and layer controls under 48 dp are raised to 48 dp; artboard presets wrap.
- **Checked:** `JAVA_HOME=/tmp/jdk21 ./gradlew assembleDebug testDebugUnitTest --no-daemon` — BUILD SUCCESSFUL, 61 tests, 0 failures. The debug APK was installed on `emulator-5554` at 393 × 852 and every shot was taken from that install.
- **Not fixed:** none known on the audited screens. 600/768/1280 block stages are previewed fitted to the card; the stage selector still controls the block's real stage size when dropped.

> The phase notes below are historical. Where an older phase says a tab or feature is missing, the current build has all 16 tabs and the screens captured above are the current state.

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

## Phase 5 — real block rendering — DONE

- **Families:** 11 visual families cover all 584 catalogue ids — TEXT 120, CONTROL 77, NAVIGATION 40, DATA 39, FORM 48, OVERLAY 20, SECTION 80, MEDIA 124, AGENT 30, TIMELINE 1, NOT_FOUND 5. `BlockFamilyTest` asserts 584/584 map to a real family, no UNKNOWN, and these exact counts.
- **Real rendering now:** 584/584 blocks render through a native family renderer (the 10 existing widgets are kept, 8 new family renderers are added); the generic card is no longer a fallback for any family. The Blocks tab cap was removed so its list scrolls all 584 records, and the 205 web marks (198 new) are exposed through `WebIcons.vector` and `BlockStyle.iconId`.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 33/33 tests. Emulator proof: one dropped sample per family on the board with its icon (`proof/phase5/*.png`), plus Blocks tab top/mid/end and the `Search 584 Catalogue blocks...` header. The board is fit to both frames, so the cards are small in the shots; each is the real renderer. The app stayed up through the flow.
- **Left:** none in Phase 5.

## Phase 6 — timeline parity — DONE

- **Done:** `TimelinePocket` now has a nine-tick ruler with 0–duration labels, tap-to-seek and drag-to-scrub, a visible playhead with a timecode, and an expandable `Tracks N` lane for every keyframed node. Each row shows the node colour/name and its keyframe diamonds at their times, with its own playhead; tapping a lane seeks. The scrub maths is in `engine/TimelineMath.kt`, including beat snap at the existing BPM. `setTimelineScrub` stops playback and changes only `MotionState.currentTimeMs`; autosave now filters equal `ProjectSnapshot`s through `distinctUntilChanged`, so scrubbing cannot write a scene. The preview already reads `MotionEngine.evaluateNodeAtTime(currentTimeMs)`. Existing easing, keyframes, presets, stagger, playback and GSAP/Lottie export are unchanged. The pocket sits above the corner wheels so both remain usable.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 38/38 tests (five new `TimelineMathTest` cases: fraction/time round-trip, clamping, beat snap, animated-node filtering and timecode). Emulator proof in `proof/phase6/`: `tracks.png` (two rows and their diamonds), `playhead-mid.png` (dragged to 1.2 s), `playhead-near-zero.png` (dragged to 0.1 s; heading preview hidden) and `ruler-tap.png` (tap seeks to 1.8 s). `project.json` hashed identically before the tap, after it and after both drags, so scrubbing changed no saved scene.
- **Left:** none in Phase 6.

## Phase 7 — shell — DONE

The web sheet has eight tabs that native did not expose. This table lists them in the web order, what each does in the web, the nearest native screen that already covers part of it, and the native version built below. This mapping was written before the Phase 7 code.

| Web tab | What the web does | Nearest native today | Native version |
|---|---|---|---|
| **Import** | Picks JSON, SVG, PDF, AI or PSD files, or maps pasted JSON/SVG, and lands the result on the board. | `ImagesTabContent` has the Android photo picker and the SVG file picker; `FigmaTabContent` imports pasted Figma JSON/SVG. | An Import hub that links to Images and Plug-ins; it does not add a second picker. |
| **Colors** | Appears when a Bencho block is selected; edits that block's color props, swatches and palette. | `InspectorTabContent` edits fill, stroke, gradient and opacity; Kits has the colour systems; the Bench editor edits block styles. | A Colors panel with the board palette, the selected node's ink/fill and links to Inspector and Kits. |
| **Styles** | Shows colour tokens, a gradient, real text type steps, saved style sets, copy tokens and apply. | Kits has the colour systems and `applyTokens`; Inspector has the type, fill and gradient fields. Native has no saved style-set store. | A Styles panel that reads the board's real tokens, type steps and gradient, applies the existing tokens and links to Kits and Inspector. Saved sets are not claimed. |
| **Export** | Poster, SVG, GSAP, Lottie and board file. | `ExportTabContent` already has PNG, SVG, GSAP, Lottie and ZIP. | The new tab opens the existing Export sheet instead of a copy. Board-file output is not native yet. |
| **Icons** | Browses the 205 monoline marks and drops one as a real vector path. | `WebIcons` already loads the same 205 records, but there was no browser. | An Icons browser that filters by category and name and inserts a real path node from the icon anchors. |
| **Share** | Shares the poster and shows a board link plus embed code. | `ExportTabContent` shares PNG/SVG; `MotionTabContent` shares GSAP/Lottie code. Native has no hosted board link. | A Share hub that opens Export and Motion and copies a local board summary. The hosted board link is not claimed. |
| **States** | Shows four UI states: empty, loading, offline and error, using real board/cloud/link reads. | The canvas shows the empty board; autosave writes `project.json`; the SVG picker has a real error. | A States panel with real board layer count, autosave copy, a local/offline card and the current import error. It does not fake a cloud read. |
| **Settings** | Theme, wheel palette, grid mode, three snap rules and shortcuts. | Top bar toggles the theme; Inspector sets grid and snap; Motion sets the timeline. | A Settings panel with the existing theme, grid, snap, guide and timeline controls plus the shortcut list. Native wheels are fixed thermal, so there is no wheel-palette setting. |

The final sheet shows 16 tabs: the 15 web tabs in web order, plus the native Blocks tab after Kits. All eight web tabs that were missing are now reachable. Export opens the existing `ExportTabContent`; Import, Colors, Styles and Share link to the screens above where the real work already lives, so there is no second picker, token editor or file sharer.

- **Added:** `SheetTab.IMPORT`, `COLORS`, `STYLES`, `ICONS`, `SHARE`, `STATES` and `SETTINGS`; tab branches in `StudioSheetContainer.kt`; the new panels in `ShellTabs.kt`; a sixth left-wheel slot for Icons; Save/Export/Share board/Share code in the top-bar More menu.
- **Icons:** reads the same 205 `WebIcons` records as the web, filters by category and name, and drops a tapped mark as a real `NodeType.PATH` with the icon anchors, transparent fill and the active stroke colour. It is not a picture or a fake preview.
- **Menu:** Save project calls `ProjectStore.save` with the same snapshot as autosave and announces `Project saved`; Export opens the existing Export tab; Share board opens Share; Share code opens Motion. Undo, Redo, Layers, Motion Studio, timeline and zoom entries stay.
- **Small screens:** on a phone the artboard name becomes a dashboard icon, and the name button hides while a selection is active, so the More menu stays inside the screen. The name is still on the artboard sheet and in landscape.
- **Native-only surfaces kept:** Canvas/Bench/Catalogue switcher, Blocks tab, artboard sheet and the six-slot asset wheel.

**Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 42/42 tests. On the final installed debug APK, all eight tab headers opened: Import, Colors, Styles, Export, Icons, Share, States, Settings. The More menu opened in portrait and landscape with Save project, Export, Share board and Share code; Save showed `Project saved` and rewrote `files/project.json`; Share board opened the Share tab; Share code opened Motion. Tapping Arrow Right in Icons inserted an orange vector path and raised the layer count from 9 to 10. Proof is in `proof/phase7/`.

**Not native, and why:** saved style-set store (no native store; Kits palettes and token apply are the real path); hosted board link and embed code (native has no web host or board-hash encoder); board-file save/open (still an open Phase 8 gap); PDF, AI and PSD import (native has the Android image picker, SVG picker and Figma JSON/SVG paste, but no parser for those three formats); wheel-palette setting (native wheels are fixed thermal). None of these is faked.

## Phase 8 — export — DONE

- **Already there:** autosave to app-private `project.json` with a cold-start load; GSAP and Lottie export in `MotionEngine.exportGsapCode`/`exportLottieJson` with Copy/Share dialogs in `MotionTabContent`; Figma plugin package export; artboard add/switch/delete. I read the web export source first: `src/ink/services/posterExport.ts` (fixed 1080×1350 poster, SVG clone, `slug()` names like `slug-board.svg`) and `src/ink/components/StudioSheet.tsx` (the `Poster`, `SVG`, `GSAP`, `Lottie` labels and `timeline.ts`/`animation.json`).
- **Added:** one Export sheet (`SheetTab.EXPORT`, opened from More → Export) with web-style `PNG`, `SVG`, `GSAP` and `Lottie` chips plus an all-artboards ZIP action. PNG uses the same `CanvasRenderer.drawSceneNode` as the canvas through an offscreen `CanvasDrawScope`; 1x/2x/3x; background on gives the artboard colour, off writes RGBA transparency; active board writes `{slug}-{w}x{h}@{scale}x.png` and shares through `FileProvider` (`cache/exports`, authority `${applicationId}.fileprovider`); “Export all boards as PNGs” shares one file per artboard. SVG is a pure-JVM `SvgExporter`: real `<rect>`, `<ellipse>`, `<path>`, gradient defs, `<text>` with family/size/weight, and images as base64 data URIs; active board writes `{slug}-board.svg`. ZIP (`ExportArchive`) holds one PNG at the selected scale plus one SVG per artboard. Motion export still uses the unchanged `MotionEngine` code and keeps `timeline.ts` / `animation.json`; the Export sheet only adds entry points and previews.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 42/42 tests. New `ExportRoundTripTest` parses the SVG DOM and compares the rect's SVG transform to `VectorMath.localToWorld` at the top-left and bottom-right (0.02 px), checks fill `#EB631B`, checks `<text>` family/size/weight/colour and preserved spaces, checks an image data URI, and checks ZIP entry names. On the emulator: exported 780×1400 @2x PNG opened in the in-app viewer and Android share sheet; 390×700 @1x and 1170×2100 @3x dimensions; transparent export has alpha 0 at the corner; SVG opened in the WebView viewer with all four nodes; SVG share sheet; all-PNG share sheet says “Sharing 2 images” for the two artboards; ZIP share sheet and `inkstudio-all-boards.zip` holds `my-first-board-390x700@2x.png`, `iphone-393x852@2x.png`, `my-first-board-board.svg`, `iphone-board.svg`. The iPhone SVG contains its image as `data:image/...;base64`. PNG kicker pixel is `(235, 99, 27, 255)` = `#EB631B`, matching the SVG fill. Proof is in `proof/phase8/`.
- **Fixed during proof:** the canvas had been drawing text with no `textColorHex` as black because `parseHexColor(null)` returns `Color.Transparent`; the renderer now uses the node fill, so canvas, PNG and SVG all use `#EB631B` for that kicker. SVG text lost its spaces in a browser without `xml:space="preserve"`; the exporter now stamps it on every `<text>` and the test asserts it. The SVG preview scales the root `width`/`height` inside its `viewBox`, so the whole board fits the viewer.
- **Left:** closed in the Phase 8 board close below.

## Phase 8 — named boards, board links, poster and motion persistence — DONE

- **Read first:** `src/ink/services/boardLink.ts` (base64url JSON in the `#board=` hash), `boardFile.ts` (`motionlab.json` envelope and validation), `boardCloud.ts` (Firebase Auth + Firestore REST), `posterExport.ts` (fixed 1080×1350, centred fit, `#F7F7F8`/`#0D0D0F` field, `{slug}-poster-1080x1350.png`), and `components/BoardsScreen.tsx` / the board handlers in `App.tsx`.
- **Named board files:** `data/BoardStore.kt` keeps `files/boards/index.json` plus one JSON file per board (`files/boards/<id>.json`). Each file stores its own name and full project; the index stores the names, active id, size and artboard count. Existing `project.json` is migrated once into a named board; `project.json` is still written as a legacy backup. The Boards sheet in `ui/sheets/BoardsSheet.kt` opens, creates, renames, duplicates and deletes boards; delete opens a confirm dialog first. Delete of the last board creates a fresh blank 1080×1080 board. Rename also updates the first artboard name so the canvas title and the file agree.
- **Board link:** `data/BoardLink.kt` is the native codec. It uses the same base64url JSON payload fields as the web (`nodes`, `artboard`, `artboards`, `tokens`) and adds `motion` and `activeArtboardId`. It accepts `#board=`, `?board=` and `&board=` markers, so a web link opens here. `motionlab://board#board=...` links are copied from the Share tab and pasted into Boards → Open board link; the app makes a real new board from the payload and never edits the source board. The manifest also accepts a cold-start `motionlab://board` VIEW intent.
- **Poster share:** `engine/ScenePngExporter.renderPoster` uses the same 1080×1350 size, background colours, centred fit and filename rule as the web poster. It adds the small `INK STUDIO` word mark and orange dot required for the app's mark. `ExportTabContent` has a `Share poster` action and a preview dialog; the generated file is shared through the existing `FileProvider` path.
- **Motion persistence:** `MotionSnapshot` is now part of `ProjectSnapshot`. Duration, paused playhead, BPM, beat snap, cut-on-motion and loop survive a cold start. Playback is never restored as running (`MotionSnapshot.from` writes 0 while playing); keyframes were already stored on nodes and are unchanged. The Motion sheet has the Loop switch wired to `setMotionLoop`.
- **Cloud sync — not built, on purpose:** the web `boardCloud.ts` uses Firebase Auth (anonymous + Google popup/redirect) and Firestore REST under `users/{uid}/boards/{boardId}` and an index document. It also skips Firebase when `inApp()` is true. Native would need a Firebase Android project, Auth (Google client id / SHA), Firestore security rules, network permission and an online account model; a local-only phone cannot reuse the web session or hosted link. Per the request, this stops at documentation.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 48/48 tests, 0 failures. New `BoardLinkTest` covers native round-trip (including keyframes and motion), web-shaped `#board=` links and invalid links. New `BoardStoreTest` covers a named board file round-trip (name + motion) and the index active id. On the installed debug APK: three named boards (`Link study`, `Launch board`, `Loop study`); rename from `Untitled board 2` to `Poster study` and later `Link study`; duplicate made `Link study copy`; delete showed the confirm dialog and removed the copy while keeping the active board; a link copied from Share opened as `Launch board (link)`; a cold-start `motionlab://board` intent opened `Deep link board (link)`; the poster is a real 1080×1350 PNG with the mark; motion was set to 4.0 s with Loop off, playhead about 1.1 s, then force-stopped and relaunched — the playhead, duration and Loop state were still there. Proof is in `proof/phase8/`.
- **Not native now:** cloud board sync, Google sign-in, poster auto-pin and the web-hosted board URL/embed. These need the Firebase project, accounts and a web host. The native board link carries a local copy and is not a hosted URL. Web `.motionlab.json` board-file import/export is also not exposed; the native store uses app-private named files instead. PDF/AI/PSD import, saved style sets and the wheel-palette setting remain outside the board-link/board-file scope as listed in the earlier gap check.

## Four smaller gaps — DONE

I read the web source before I built each one:

- `styleStore.ts` stores named `DesignTokens` in localStorage and replaces a set with the same name. The Styles UI applies the tokens to the board.
- `wheelSettings.ts` stores `WheelPalette = 'goo' | 'heat'`; the web Settings sheet shows a Goo card and a Thermal card.
- `htmlExport.ts` captures live DOM markup and computed CSS, then downloads HTML, CSS and a ZIP.
- `fileImport.ts` reads PDF with `pdfjs-dist`, accepts AI only when it is PDF-compatible, and uses `ag-psd` for PSD layers.

**1. Saved style sets.** `data/StyleSetStore.kt` writes `files/style-sets.json`. A set stores the board tokens and, when a component block is selected, that block's real `BlockStyle`; the same name replaces the old set. The Styles panel has a name field, Save, Apply and Delete. Apply uses the block style on a selected component block, or the tokens when there is no block-style target. This covers the web token sets and the requested reuse on a second block. Proof: a set named `Button blueprint` saved from the `Button` block and applied to `Tabs`; `Tabs` then saved with `style.title=Button` and `accent=#4F46E5`.

**2. Wheel palette.** `data/AppSettingsStore.kt` writes `files/app-settings.json` with `WheelPalette.GOO` or `THERMAL`. Settings has a `WHEEL PALETTE` section with both choices. `CornerThermalWheelsOverlay` now gets the palette from state; Goo draws pink/violet glow, crest and label colours, while Thermal keeps the old orange/blue shader. Thermal is still the default. Proof: Thermal start, Goo selected in Settings, Goo wheels on the canvas, and Goo still active after a force-stop and relaunch.

**3. Block HTML/CSS export.** `engine/BlockHtmlExporter.kt` writes a standalone HTML5 card and a separate CSS file from the selected component block's real `BlockStyle` and Catalogue record. HTML and CSS share the same rules; HTML text is escaped and hex colours are validated. The Export sheet has a `BLOCK HTML / CSS` section with Export, Open HTML and Open CSS. This is a real static block export, not the web's live-DOM capture, because native has no DOM. Proof: `ml-button.html` and `ml-button.css` opened in the app; the HTML shows the real `BEUI · NAVIGATION`, title, body, accent and CTA.

**4. PDF, AI and PSD import.** `engine/DocumentImporter.kt` copies the chosen URI to a seekable cache file and uses the platform `PdfRenderer` to render page 1 at up to 1400 px, then saves a PNG under `files/images/` and adds a flat `NodeType.IMAGE` layer. PDF and AI both require `%PDF-`; an AI file without PDF compatibility gets a clear message. PSD is rejected with the reason that Android has no built-in PSD layer decoder and that a PNG composite is needed. No PSD parsing is faked. The Import tab has a real `Choose PDF, AI or PSD` picker. Proof: PDF and AI page 1 imported as image layers; PSD rejected with the exact reason and no new layer.

**Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 55/55 tests, 0 failures. New tests: `BlockHtmlExporterTest` (real colours, title, body, embedded CSS, escaped HTML, safe base), `StyleSetStoreTest` (set round-trip, invalid JSON, settings wheel round-trip). On the installed debug APK: the saved style set applied to a second block; Thermal to Goo changed both wheels and survived a cold restart; block HTML and CSS opened and shared; PDF and PDF-compatible AI imported; PSD was rejected with its library reason. Proof and the pulled files are in `proof/gaps/`; the index is `proof/gaps/README.md`.

**Not built at that time:** editable PDF/AI vector extraction, full PSD layers, and a one-to-one React DOM capture. The first two are closed below; native has no DOM, so it exports a real static card instead of a live DOM capture.

## PSD and Illustrator import — DONE

The old import path was read before anything changed: `FigmaBridge.importSvgString` already makes real path nodes, `DocumentImporter` already had a seekable-cache and `PdfRenderer` path for PDF, and `SceneNode` / `LayerGroup` / `BlendModeType` already had the fields this work needed. The SVG parser was not rebuilt.

**PSD.** `engine/psd/PsdParser.kt` is an in-repo Kotlin reader for the public Adobe PSD format. It handles the 8BPS header, layer records, `luni` names, `lsct` section dividers, opacity, visibility flags, `norm`/`mul `/`scrn`/`over`/`dark`/`lite` blend keys, raw/RLE/ZIP/ZIP-prediction channels and RGB or grayscale 8-bit pixels. `engine/PsdImporter.kt` writes each layer to a PNG under `files/images/` and inserts an `IMAGE` node at the layer's position and size, in the correct bottom-to-top order, inside the PSD group tree. The PSD canvas is centred on the active board and only scaled down when it cannot fit. Hidden layers stay hidden; layer opacity and blend mode reach the native image renderer. Text (`TySh`) and smart-object layers that carry pixels arrive as image nodes and are named in the report. A layer with a mask, clipping mask, vector mask, unsupported blend mode or decoding failure is skipped by name; the rest of the file still opens. PSB, CMYK, 16/32-bit files and huge canvases get a clear rejection rather than a fake import.

**Illustrator.** `com.tom-roush:pdfbox-android:2.0.27.0` supplies the PDF content engine (Apache-2.0). `engine/IllustratorParser.kt` reads `m`, `l`, `c`, `re`, `h`, fill, stroke, fill-and-stroke, `sh` and `Do` operators. Fills and strokes become native `PATH` nodes with their real colours and widths. Each PDF page becomes a native artboard in `engine/IllustratorImporter.kt`, added to the right and made active; the selected paths are then focused in the view. Placed images become `IMAGE` nodes. Axial gradient fills become `LinearGradientFill` stops sampled from the PDF function; radial and other non-axial shading types are skipped with a named report note. Outlined text is just path operators and stays a path. Live PDF text, clipping masks that native cannot store yet, and pattern fills are reported, not faked.

**Reachable from the app.** The Import tab keeps its Android document picker (`Choose PDF, AI or PSD`), and the Images tab now has the same picker next to the photo and SVG pickers. The selected file is copied through the content resolver, so no server is involved. A persistent `ImportReportCard` shows the imported/skipped counts and named reasons; the old flat AI/PSD rejection is gone. PDF still uses the honest flat page-1 image path.

**Tests.** Real fixtures: `app/src/test/resources/fixtures/three-layers.psd` (3 drawable layers, group, hidden layer, 50% multiply), `three-paths.ai` (3 filled paths on a 400 × 240 artboard), `gradient.ai` (clipped axial gradient) and `placed-image.ai` (placed raster image). `PsdParserTest` checks count, stacking order, positions, sizes, group, opacity, blend and visibility. `IllustratorParserTest` checks 3 vector nodes and their positions, sizes and fill colours, plus the gradient fill. `ImporterAndroidTest` runs the real Android importers and checks PSD image nodes, AI artboard creation, world positions and the placed image node. Fixtures are generated by `tools/generate_import_fixtures.py`. `./gradlew assembleDebug testDebugUnitTest` exit 0, 61 tests, 0 failures.

**Proof.** `proof/import/psd-layer-stack.png` (layer stack with `Shapes`, 50% Multiply, Screen and a hidden layer), `proof/import/ai-vector-paths.png` (three filled paths as selected vectors on a new artboard), and `proof/import/unreadable-file-error.png` (raw PostScript `.ai` rejected by name). The index is `proof/import/README.md`.

**Still not readable:** PSD layer masks, clipping masks, adjustment/fill layers, vector masks, PSB and 16/32-bit depth; AI live text, clipping masks, pattern fills and true radial gradients; PDF is still flattened. These are listed in the report instead of being guessed.

## Gap check 2026-12-14

> This is the read-only snapshot taken before the board close and the four-gap close above. Its named-board, board-link, poster, motion, style-set, wheel-palette, HTML/CSS and PDF/AI/PSD items are now closed in those sections; cloud remains server-dependent. The rest of the snapshot is kept for history.

Read-only comparison of the web editor (`src/ink/...`) with `ink-native/...` on `main` (`1781b0a`). Web = `src/ink`; native = `ink-native/app/src/main/java/com/example/inkstudio`. No source file was changed in this turn; no build or commit was run.

### Phase 5 — blocks and icons

**Already in native**

- **Kits panel:** 8 kits in 5 categories (Hero, Metrics, Pricing, Controls, Shapes), plus All as a filter — `data/KitsRepository.kt` (`KitCategory`, `KitDefinition`, `KIT_CATALOG`), drawn and inserted by `ui/sheets/AssetsMotionSheet.kt` (`KitsTabContent`) and `StudioViewModel.insertKit`. The kits are `ind-hero`, `ind-split`, `ind-metrics`, `ind-pricing`, `ind-command`, `ind-tabs`, `shape-starburst`, `shape-blob`. Web `services/kitsData.ts` (`KIT_CATALOG`) has the same 8, so no kit is native-only.
- **584 catalogue records and 4 sources:** `assets/catalogue_items.json`, `data/CatalogueRepository.kt`, `ui/sheets/AssetsMotionSheet.kt` (`BlocksQuickTabContent`), and the Add Block picker in `ui/studio/BenchEditorScreen.kt` (`state.catalogueItems.size` is 584). Sources are beUI, React Bits, blocks.so and Bencho (`BrandId` in `model/StudioModels.kt`).
- **Bench editor:** `ui/studio/BenchEditorScreen.kt` (`BenchEditorScreen`, `TokenBreakdownEditor`) has three stage widths (375, 768, 1280), add/remove/move/duplicate of bench blocks, the token editor, and `onPromoteToCanvas`.
- **Block style controls:** `model/StudioModels.kt` (`BlockStyle`, `BlockFont`, `BlockShadow`, `BlockIconName`) provides title, body, background, surface, ink, accent, font, size, weight, tracking, radius, border, shadow, icon, show-icon and poster preset. There are 3 fonts (Sans, Serif, Mono), 3 shadows (None, Soft, Lifted) and 8 icon names: Sparkles, Zap, Layers, Arrow, Play, Heart, Star, Pointer. `ui/studio/EditableBlockRenderer.kt` (`blockIconVector`) maps the 8 names to Material icons.
- **Live native widgets:** `ui/studio/BenchoInteractiveWidgets.kt` (`BenchoHeatWordBlock`, `BenchoDragBallBlock`, `BenchoLiquidToggleBlock`, `BenchoLikeAndSliderBlock`, `BenchoSignatureBlock`) and `ui/studio/EditableBlockRenderer.kt` (`SpringButtonBlock`, `SpringTabsBlock`, `AnimatedTextBlock`, `TelemetryMetricBlock`, `AgentActivityBlock`, `StructuredSurfaceBlock`).

**Missing from native**

- **584 blocks in the Kits panel.** Web shows 584 blocks from 4 sources in Kits — `components/StudioSheet.tsx` (meta: `584 BLOCKS / 4 SOURCES`) and `components/LabCatalogue.tsx` (mounts the 584 installed components). Native Kits shows only the 8 shared `KIT_CATALOG` kits, so all 584 are absent from the panel. The 584 records do exist in native's Blocks tab and Catalogue, so this is a Kits-panel gap, not missing data.
- **Real block kinds.** Web mounts each of the 584 components. Native has only 10 dedicated widgets — heat-word, drag-ball, liquid-toggle, signature, like/slider, animated text, button/CTA, tabs/dock/navigation, chart/metric/stat, agent/chat. The other 574 component kinds have no native widget of their own; when an id/category does not match one of the 10 branches it falls through to the generic `StructuredSurfaceBlock`. The 10 are the `Bencho*`, `Spring*`, `AnimatedTextBlock`, `TelemetryMetricBlock` and `AgentActivityBlock` functions named above.
- **198 of 205 icons have no native match, and there is no Icons tab.** Web has 205 vector marks in 11 sets — `services/iconCatalog.ts`; its sheet reports `205 MARKS / 11 SETS` in `components/StudioSheet.tsx`. Native exposes only the 8 Material names above. Seven match web ids exactly (`sparkles`, `zap`, `layers`, `arrow-right`, `play`, `heart`, `star`); `pointer` has no exact web id (closest `mouse-pointer`). So 198 of the 205 have no matching native icon.
- **Per-block props, atoms, source and CSS.** Web edits each block's own props, atoms and source in `components/LabInspector.tsx` and `components/StudioSheet.tsx` (`BenchoPropRow`, atom edits). Native gives every catalogue item the same `BlockStyle` schema and token editor; it has no per-block props, atoms or source editor.

**In native but not in the web editor**

- **Dedicated full-screen Bench destination:** `StudioDestination.BENCH` and `ui/studio/BenchEditorScreen.kt`, with fixed 375/768/1280 stages and a "Drop Edited Block onto Canvas" action. Web's bench lives inside the Kits block detail (`LabCatalogue`/`LabInspector`); it has no separate destination.
- **Separate Blocks tab:** `SheetTab.BLOCKS` and `BlocksQuickTabContent` list all 584 records as a drop grid. Web has no Blocks tab; Kits is the 584 surface.
- **One shared style-token set for every catalogue item:** `BlockStyle` with 3 fonts, 3 shadows and 8 icons. Web keeps each block's own styles and does not offer this shared 3-font/8-icon override.
- **Generic fallback:** `StructuredSurfaceBlock` can draw any catalogue record as a simple card. Web has no equivalent because it always mounts the real component.

### Phase 6 — motion

**Already in native**

- **Five easing curves:** `engine/MotionEngine.kt` (`evalEasing`) — Expo Out, Quint Out, Overshoot, Spring, Elastic. These match `services/motionEngine.ts` (`evalEasing`).
- **Keyframes per property:** `engine/MotionEngine.kt` (`sampleTrack`, `evaluateNodeAtTime`) and `model/StudioModels.kt` (`Keyframe`, `KeyframeProperty`) support X, Y, Scale, Rotation, Opacity and Morph, with path-anchor interpolation.
- **Spring and kinetic presets:** `applySpringBreathingPreset` and `applyKineticPreset` (`SPLIT_RISE`, `THERMAL_PULSE`, `ELASTIC_POP`, `WAVE_STAGGER`), exposed as buttons in `ui/sheets/AssetsMotionSheet.kt` (`MotionTabContent`). Web has the same four presets in `services/motionEngine.ts`.
- **Stagger:** `evaluateNodeAtTime` offsets each node by `staggerMs * indexInScene`; the presets set 45ms or 60ms. Web has the same rule.
- **GSAP and Lottie export:** `exportGsapCode` and `exportLottieJson` in `engine/MotionEngine.kt`, shown in `MotionTabContent` with Copy/Share. Web has the same two exporters in `services/motionEngine.ts`.
- **Preview playback:** `StudioViewModel.togglePlayback` runs a 16ms/83ms tick; `ui/canvas/VectorCanvasView.kt` calls `MotionEngine.evaluateNodeAtTime` while drawing. Web also previews on the canvas.
- **Timeline basics:** `ui/components/TimelinePocket.kt` (`TimelinePocketAndHistory`) has play/pause, a scrub slider, add-keyframe, up to five keyframe-time chips and undo/redo. `MotionTabContent` edits duration, BPM, beat snap, cut-on-motion and loop.

**Missing from native**

- **Track rows per object.** Web `components/TimelinePocket.tsx` expands to one row per layer with its own keyframe lane and seeks on tap. Native `TimelinePocket` has no rows; it shows the selected node's unique times as up to five chips.
- **Playhead and ruler.** Web has a ticked ruler, a needle with a thumb, a progress fill and keyframe diamonds on the ruler. Native has only the Material slider thumb; no separate playhead or ticks.
- **Ruler and per-track scrubbing.** Web drags the ruler or a track lane to scrub, with beat snap (`scrubFromClientX`). Native scrubs only through the slider; no per-track scrub and no beat-snapped drag.
- **Add and remove a keyframe at the playhead.** Web's diamond both adds and removes all property keys at the current time (`toggleDiamondAtPlayhead`); the Motion sheet also has per-property add buttons. Native only adds (`onAddKeyframe`); it has no remove-at-playhead action.
- **Per-property timeline lanes.** Web `components/StudioSheet.tsx` (Motion, `allTracks`) shows Position, Scale, Opacity, Rotation and Morph lanes with a playhead. Native `MotionTabContent` has add buttons per property but no lanes.
- **Separate in/out easing per keyframe — not a web feature.** Web `types.ts` (`Keyframe`) has one `easing` field; native `model/StudioModels.kt` has the same. Both apply the incoming keyframe's single curve. There is no in/out pair to port.
- **Timeline zoom — not a web feature.** `components/TimelinePocket.tsx` has a fixed-width ruler and no zoom state; native has none either. Only canvas zoom exists (`VectorCanvas.tsx`, `VectorCanvasView.kt`). Do not count timeline zoom as a missing native feature.

**In native but not in the web editor**

- **Compact keyframe chips and history in one pocket:** native `TimelinePocketAndHistory` shows the first five keyframe times and keeps Undo/Redo in the same floating pocket. Web has expanded rows in `TimelinePocket` and puts history elsewhere.
- **Android share sheet for code:** `MotionTabContent` opens `Intent.ACTION_SEND` for GSAP/Lottie with Copy/Share. Web downloads the generated code instead.
- **Native code-preview dialog:** `MotionTabContent` shows the generated code in an `AlertDialog` with Copy and Share. Web uses an export-output panel and a file download.

### Phase 7 — shell

**Already in native**

- **Two gooey wheels:** `ui/components/GooeyToolWheel.kt` (`CornerThermalWheelsOverlay`, `CornerArcWheel`) has five left asset slots and four right tool slots, drag rotation, tap selection and double-tap sub-modes. Web has the same wheel mechanics in `components/GooeyToolWheel.tsx` and `App.tsx` (`leftWheelItems`, `rightWheelItems`).
- **Right tools:** Select/Direct Select, Pen/Curvature Pen, Text, Picker — native `ToolId` and `rightItems`; web `rightWheelItems` has Select, Pen, Text and Color Picker.
- **Core top bar:** board/artboard menu, delete selection, Inspector, theme and overflow — native `ui/components/TopBar.kt` (`StudioTopBar`); web `components/TopBar.tsx` (`boardMenuOpen`, `moreMenuOpen`).
- **Shared sheets:** Shapes, Kits, Images, Plug-ins, Inspector, Layers and Motion exist in both. Native `ui/sheets/StudioSheetContainer.kt` (`SheetInnerContent`) and web `components/StudioSheet.tsx` both render them as one tabbed sheet.

**Missing from native**

- **Eight web tabs:** Import, Colors (only when a Bencho block is selected), Styles, Export, Icons, Share, States and Settings. They are in the web tab list in `components/StudioSheet.tsx`; native's list has none of them.
- **Web menu actions:** Save, Save as…, Fit Board, Grid Mode, Layers, Motion & Export, Export poster, Export SVG, Save board file, Open board file, Wheel settings, Self-test and Google sign-in — `components/TopBar.tsx`. Native's overflow has Undo, Redo, Layers, Motion Studio, Show/Hide Timeline Pocket, Duplicate Selection and Zoom to Fit / Selection — `ui/components/TopBar.kt`.
- **Icons wheel slot:** web's left wheel is Shapes, Kits, Images, Icons, Plug-ins (`App.tsx`). Native's left wheel is Shapes, Kits, Blocks, Images, Plug-ins (`GooeyToolWheel.kt`). Native has no Icons slot.
- **Web's Export and Share sheets:** native has an Export tab for PNG, SVG, GSAP, Lottie and the all-artboard ZIP; it has no Share tab. Web's Export tab also covers its fixed poster and board file; its Share tab covers poster share and the board link (`StudioSheet.tsx`).

**Order the sheets and tabs open in**

- **Native:** left wheel opens Shapes, Kits, Blocks, Images, Plug-ins in that order; right wheel arms Select/Direct, Pen/Curve, Text, Picker; top-bar More opens Layers or Motion Studio; tapping the timeline time opens Motion. The sheet strip is fixed as Shapes, Kits, Blocks, Images, Plug-ins, Inspector, Layers, Motion.
- **Web:** left wheel opens Shapes, Kits, Images, Icons, Plug-ins in that order; right wheel arms Select/Direct, Pen, Text, Picker; top-bar More opens Layers or Motion & Export, then Export poster, Export SVG, Save board file, Open board file, Wheel settings, Self-test, Theme and Sign in. The sheet strip is fixed as Import, Edit Item/Board, Colors (conditional), Shapes, Styles, Kits, Images, Export, Icons, Plug-ins, Motion, Layers, Share, States, Settings.

**In native but not in the web editor**

- **Canvas / Bench / Catalogue destinations:** `ui/components/TopBar.kt` and `StudioDestination` switch the whole app between the canvas, the full-screen Bench and the Catalogue. Web has no equivalent destination switcher; Kits and the block detail live inside the editor sheet.
- **Blocks tab:** native has a separate Blocks tab; web has no Blocks tab.
- **Artboards sheet:** native `ArtboardsSheetContent` lists every board and adds from 12 presets, deletes a board and fits all. Web's top-bar board menu switches the 12 `ARTBOARD_PRESETS`; its multi-board delete is per board on the Boards screen, not an artboard sheet.
- **Show/Hide Timeline Pocket:** native has a menu item for it; web's timeline strip is always present (hidden only while the sheet is open on small screens).
- **Expanded sheet pane:** native `StudioSheetOverlay` has an `isExpandedPane` side panel for tablets; web uses a portal sheet at all sizes.
- **Undo/Redo in the overflow menu:** native has them in `StudioTopBar`; web relies on keyboard shortcuts and the timeline pocket, not top-bar menu rows.

### Phase 8 — save and export

**Already in native**

- **Autosave to `project.json`:** `viewmodel/StudioViewModel.kt` collects UI state with a 250ms debounce and calls `ProjectStore.save(context, snapshotOf(s))`; `data/ProjectStore.kt` (`encode`, `decode`, `save`, `load`) writes the file atomically to app storage.
- **Saved content:** `data/ProjectStore.kt` (`ProjectSnapshot`) stores nodes, artboards, active artboard id, tokens and layer groups. This survives a cold start.
- **Code export and share:** `ui/sheets/AssetsMotionSheet.kt` (`MotionTabContent`) calls `MotionEngine.exportGsapCode`/`exportLottieJson` and shares the text with `Intent.ACTION_SEND`.
- **Figma plugin export:** `engine/FigmaBridge.kt` (`exportFigmaPluginPackage`) and `ui/sheets/AssetsMotionSheet.kt` (`FigmaTabContent`) build a manifest + `code.ts` and share it. Web also has this in `services/figmaBridge.ts`, so it is not a native-only feature.
- **Artboard and layer management:** `ui/components/TopBar.kt` (`ArtboardsSheetContent`) adds, switches and deletes artboards; `ui/sheets/InspectorLayersSheet.kt` renames, duplicates and deletes layers.

**Missing from native**

- **Named board file save and open.** Web `services/boardFile.ts` (`downloadBoardFile`, `parseBoardEnvelope`, `buildBoardEnvelope`, `boardFileName`) writes and validates a `.motionlab.json` envelope; `App.tsx` (`handleSaveBoardFile`, `handleOpenBoardFile`) wires it. Native has no user-facing save/open and no file picker for a project.
- **Save as / duplicate board.** Web `App.tsx` (`handleSaveAs`) clones the board under a new name and opens the copy; `components/TopBar.tsx` exposes "Save as…". Native has no board duplicate. Only layers can be duplicated.
- **Rename and delete board.** Web `services/boardCloud.ts` (`renameBoard`, `deleteBoard`) plus `App.tsx` (`handleRenameBoard`, `handleDeleteBoard`) and the Boards screen do this. Native has no board list or project-level name; deleting an artboard is not deleting the project.
- **Cloud sync, Google sign-in and multi-board.** Web `services/boardCloud.ts` (`save`, `load`, `listBoards`, `upsertBoard`, `ensureIndex`, `signIn`, `signOut`) keeps a local snapshot and syncs a Firestore document. Native has one local `project.json` and no account or board index.
- **Share board link.** Web `services/boardLink.ts` (`encodeBoard`, `decodeBoard`) and `components/StudioSheet.tsx` (`SharedLink`) put the board JSON in the URL hash with copy actions. Native has no board link.
- **Share poster — closed in Phase 8.** Web `App.tsx` (`handleSharePoster`) and `services/posterExport.ts` (`exportPosterBlob`) use the system share sheet with a PNG file. Native now exports PNGs and opens the Android share sheet with them; it does not reproduce web's fixed 1080×1350 poster preset.
- **PNG export — closed in Phase 8.** Web `services/posterExport.ts` (`exportPoster`, `renderPosterBlob`) renders a fixed 1080×1350 poster and downloads it; this is also the source for share. Native now renders the active artboard (or all artboards) at 1x/2x/3x with optional background and shares the PNG files.
- **SVG export — closed in Phase 8.** Web `services/posterExport.ts` (`exportSvg`) clones the board SVG, removes editor chrome, converts card subtitles to text and downloads a real `.svg`. Native now writes a real SVG with paths, gradients, text and embedded image data.
- **HTML/CSS/ZIP block export.** Web `services/htmlExport.ts` exports a self-contained block page, CSS and zip. Native has no equivalent.
- **Motion settings in `project.json`.** Web board files and cloud snapshots include `motion` (`App.tsx` `handleSaveNow`: `durationMs`, `loop`, `cutOnMotion`). Native `ProjectSnapshot` has no `MotionState` at all, so duration, BPM, beat snap, loop, cut-on-motion and playhead are lost on restart. Keyframes on nodes do survive.
- **Export/Share UI — Export closed in Phase 8.** Native now has an Export tab (PNG, SVG, GSAP, Lottie, ZIP); the Motion tab's GSAP/Lottie buttons and the Figma tab's plugin package remain. It still has no separate Share tab.

**In native but not in the web editor**

- **App-private `project.json` autosave:** native writes to `context.filesDir` with a temp file and rename (`ProjectStore.save`). Web uses `localStorage` plus Firestore (`boardCloud.ts`), not an app-private file.
- **Android share intents for code:** native shares GSAP, Lottie and the Figma plugin text through `Intent.ACTION_SEND` (`MotionTabContent`, `FigmaTabContent`). Web downloads those generated files.
- **Artboard-level delete:** native can delete one artboard from the artboards sheet while keeping the project. Web's delete path is per board (`deleteBoard`); its board menu only switches presets.

### Real work left, smallest first

1. **Save `MotionState` in `project.json`** — rebuild of the existing save path (`ProjectSnapshot`, `ProjectStore`, `StudioViewModel`); one data class change plus load/save.
2. **Add the Icons tab with the 205 marks** — genuine gap; native has no icon library or Icons sheet.
3. **Add web-style timeline tracks, playhead and ruler scrub** — rebuild of the existing `TimelinePocket`; the engine and preview playback already exist. Do not add in/out easing or timeline zoom: neither is in the web source.
4. **Add board file save/open and the Share tab** — Export (PNG, SVG, GSAP, Lottie, ZIP) is done in Phase 8; the remaining gap is the web board file and board link. Native still has no board file save/open.
5. **Expose all 584 blocks in Kits and replace the generic fallback with real block renderers** — rebuild of the existing Kits/Bench renderer. The list part is small; the renderer part is the largest engineering item.
6. **Add board rename, duplicate, delete and cloud/multi-board** — genuine gap; native has one `project.json` and no board list.


### Round 2 - live-block bugs and recolor/image fixes (2026-12-21)
- Atom hit test and atom overlay now map page CSS through `blockContentBox` (`ux = box.x + fx * box.w`).
- ATOMS pill: when the tag guard pushes it onto a top-of-board block it moves to the tag row right after the left MY/+ chips, not the right edge under the artboard switcher "+".
- Content jump: engine `contentBox` is scroll-stable (adds back inner scroller offsets), so a horizontal drag in a block row no longer rescales the page or changes block height.
- Colour: shared `ColorPickerDialog` (hex field + presets, `internal`); vector Inspector has a COLOR section with FILL/STROKE rows (stroke-only paths recolour the stroke); layer Inspector swatches open the same picker; Styles tab has editable tokens + 4 COLOR SYSTEMS palettes (`vm.updateTokenColor`, `vm.applyTokens`); Colors tab falls back to the token palette when no Bencho block is selected.
- Images: `insertImageUri` decodes bounds, keeps aspect ratio inside the board and sets `imageFit = "fit"`; Inspector has FIT/FILL for IMAGE nodes; the per-board overlay Box uses `wrapContentSize(TopStart, unbounded = true).requiredSize(...)` so zooming in no longer clips images/live overlays.
- Verified on emulator (proof/live-test round 2, files 36-65); `testDebugUnitTest lintDebug assembleDebug` passes, 170 tests.

### Round 3 - Animated Breadcrumb atoms (2026-12-21)
- Round 2 note about a Breadcrumb atom offset was a measurement error (WebView a11y bounds differ from the pixels on that page); boxes and taps match the drawn atoms at 281 and 390 wide (proof/live-test 66-72).
- `blockAtoms.js` / `blockAtoms.ts`: keep an `<a>` that has its own text node even when it wraps a kept icon, so the "Workspace" crumb gets a box and a text atom.
- Tabs re-check after the link rule (proof/live-test 73-75): boxes and taps match the drawn tabs; no `<a>` in the Tabs page, so the rule does not touch it. Pre-existing: clipped off-screen tab ("Billing") still gets an atom box over empty canvas; doubled label text ("HomeHome") for the icon row.

### Round 4 - Tabs atom gaps fixed (2026-12-21)
- `blockAtoms.js` / `blockAtoms.ts`: skip candidates fully outside, or whose centre falls outside, a clipping scroll ancestor (overflow hidden/clip/auto/scroll) - removes the empty box for the clipped "Billing" tab.
- `blockAtoms.js` / `blockAtoms.ts`: dedupe an exact doubled label ("HomeHome" -> "Home") in atom text, and clear the text of a button whose label was promoted to its own piece.
- Verified on emulator (proof/live-test 76): no empty box right of the OVERFLOW row; "Home" and "Stats" open the editor with single labels. Build passes, `npx tsc --noEmit` passes.

### Round 5 - sheet sweep 2: Colors, vector inspector, Kits detail, piece card (2026-12-22)
- Kits catalogue: all four Bencho sections use one `CatalogueGrid` with a full-span `header` item, so the grid has height and scrolls; pills, tagline and search scroll with the cards (`HtmlBlockCatalogueTab.kt`).
- Edit -> Colors: sub-tabs now show whenever `hasBenchoColors` (were gated on `activeTab == COLORS`); block meta/footer read `INSPECTOR / COLORS`, `BLOCK COLORS`, `BENCHO` (`WebStudioSheet.kt`).
- Piece card: weight row is a `FlowRow` ("700" no longer clipped), TEXT/FONT/LINE HEIGHT/MOTION fields 42 dp, swatch 36 dp, UNDO/REDO/DONE >= 40 dp (`WebStudioSheet.kt`).
- Colors rows 44 dp with 44 dp swatch tap target; vector HUD chips 12.5 sp on 32 dp chips, stat and boolean labels 12 sp, values 14 sp, tiles 66 dp (`WebPanelTabs.kt`, `WebPanelsBAssets.kt`); Kits detail title line height 20 sp and action buttons 44 dp (`HtmlBlockCatalogueTab.kt`).
- Verified on emulator in dark and light theme (proof/sheet-redesign/sweep `dark-*`/`light-*` colors, vector, kits-bench-slider, piece-card); 38 new shots, 124 in `sweep/`; `testDebugUnitTest lintDebug assembleDebug` passes.

### Round 6 - preview capture, vector tool labels, Kits detail Source row (2026-12-22)
- "Bencho loading forever": the canvas behind an open sheet draws the cached preview bitmap; `BlockPreviewEngine` captured the page's React fallback (`data-preview-pending`) as "ready". Poll now requires no pending element (pending waits ~18 s), the 8 s fallback re-polls, preview dir is `block_previews_v3` (`BlockWebEngine.kt`, `HtmlBlockCatalogue.kt`). Debug builds enable WebView remote debugging (`MainActivity.kt`).
- Vector inspector: HUD chip highlight follows `state.activeTool` (NODE/DIRECT/PEN) and the sheet meta reads `BOARD / NODE`, `BOARD / DIRECT SELECT` or `BOARD / PEN` (`WebPanelsBAssets.kt`, `WebStudioSheet.kt`).
- Kits detail `KitDetailInfoRow`: label keeps its width, value is weighted + right-aligned + ellipsis, so long Source paths no longer squeeze the label or run past the card (`HtmlBlockCatalogueTab.kt`).
- Swept and captured in dark and light: vector NODE/DIRECT/PEN modes; Kits detail for beUI, blocks.so and React Bits. 36 new shots (proof/sheet-redesign/sweep), 160 total.

### Round 7 - vector colour picker, Edit points, Open path sweep (2026-12-22)
- Swept in dark and light: sheet colour picker opened from the vector FILL / STROKE `EDIT` rows (HEX, RGB and CMYK models, preset pick, Apply), the `Edit points` action (closes sheet, sets Direct Select, anchors shown), and `Open path` / `Close path` (button label flips, open outline on canvas). No clipped text or squeezed controls found; no code change in this round.
- 20 proof shots added (`proof/sheet-redesign/sweep`, 180 total): `{dark,light}-vector-color-*`, `{dark,light}-vector-openpath-{sheet,canvas}.png`, `{dark,light}-vector-editpoints.png`.
- Open observations: dark-theme first preset swatch (#17181A) is nearly invisible on the dark card; the canvas pen-draft bar overlaps the artboard tag row.

### Round 8 - review of rounds 5-7 and follow-up fixes (2026-12-22)
- Review: kept the preview poll pending-check, the tool-aware vector labels and `KitDetailInfoRow`; reverted the debug-only `WebView.setWebContentsDebuggingEnabled(true)` in `MainActivity.onCreate`.
- Fixed: near-black preset swatch outline in the dark colour picker (`SheetColorPicker.kt`); pen-draft bar now sits under the artboard tag row using the text-HUD guard (`VectorCanvasView.kt`); "Zoom to Fit" menu item reads "Zoom to Selection" when a layer is selected (`WebBoardChrome.kt`, `TopBar.kt`).
- Verified on emulator in dark theme; 4 proof shots added (184 total). `./gradlew testDebugUnitTest lintDebug assembleDebug` -> BUILD SUCCESSFUL.

### Round 9 - ink-native Phase B follow-ups and Phase C smart guides (2026-12-24)
- Logo grid builder (Phase B, commit 778e412) follow-ups: one drag handle on the construction circle, drawn and touchable only while the Grid card is open (guides are still never layer-picked); a "Shape centre" button next to CX/CY in the Radial and Circles tabs that copies the selected shape's centre in; spokes stop at one full turn (kept); one centre for radial grid and rotation copies (kept).
- **To retire:** the old wheel "Snap & Grid" popup (`Snap and grid controls` floating button). Left untouched for now. The Grid card holds the logo grid and the two toggles (Smart guides, Snap to grid); retire the popup when the remaining layout-grid options have moved.
- Phase C smart guides and snapping: `engine/touch/SmartGuides.kt`. Candidates: other objects' edges and centres, board edges and centre, grid lines, Phase 0 guides; hidden and locked objects and the selection itself are ignored. 8 dp tolerance, exact snapped value. Line styles per match kind by SmartGuide id prefix (`sg-edge`, `sg-centre`, `sg-gap`, `sg-equal`, `sg-grid`, `sg-guide`, `sg-artboard`). Equal spacing shares `SpacingMath.nearestGaps`. Drag, corner resize and draw/pen start-end points all snap. Near-finger filter: 1.5 screens, at most 24 other objects and 160 candidates. Toggles "Smart guides" and "Snap to grid" live in the Grid card and keep the existing app settings store.
