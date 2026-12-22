# Round-2 mockups → app: combined staged implementation plan (all 30 screens)

Status: **started.** Stages run on `feat/round2-screens`; each stage adds a DONE block to `PLAN-STATUS.md`. Design branch: `design/ui-mockups`.
Base: `origin/main` at `a938690` ("feat: add animation loop modes, PDF export, and gradient controls"). Re-fetched 2026-12-22: still `a938690`.
Mockup source: `design/ui-mockups/index.html` (30 screens: 01–12 round 2, 13–14 pop-ups, 15–25 canvas and sheet states, 26–29 boards manager, frame picker, updated Export and Shapes, and 30 Inspector · Shape, all added 2026-12-22), proof shots in `proof/ui-mockups/variants/`.
This file replaces the two earlier drafts (`IMPLEMENTATION-PLAN.md` and `IMPLEMENTATION-PLAN-2.md`).

Line numbers are from `a938690` and will move as code changes. File names and key symbols were checked on `a938690` on 2026-12-22. Corrections found: `WebSettingsTab` is in `WebPanelsB.kt` (`:2063`), `WebLayersTab` is in `WebPanelsB.kt` (`:1275`), board management is `BoardsSheetContent` in `BoardsSheet.kt`, the text layer typography card already renders at `WebPanelsBAssets.kt:1057` (`TextTypographyCard.kt`), the text edit HUD is `CanvasTextEditHud` at `VectorCanvasView.kt:1617`, and the colour picker is `SheetColorPickerDialog` at `SheetColorPicker.kt:233`.

## 1. Coverage: 30 mockup screens (12 round-2 + 2 pop-ups + 11 states + 4 round-4 + 1 Inspector shape), 14 stages

| # | Mockup screen | Stage | What already exists on `a938690` | Main gap |
|---|---|---|---|---|
| 01 | Canvas | Stage 1 | Board strip (`ArtboardSwitcherStrip.kt:46`, used `MainActivity.kt:569`); old "MY" tag row (`WebBoardChrome.kt:769`, used `MainActivity.kt:544`); selection bar; corner wheels | Two board rows; wheels instead of Add / Tools pills; no layer-type lead label |
| 02 | Pen mode | Stage 2 | Draft pill only after 1 point (`VectorCanvasView.kt:1487–1545`); Back exits Pen | No always-on pen bar; no Done |
| 03 | Inspector · Layout | Stage 3 | `InspectorSubTabBar` (`PhoneFlowComponents.kt:78`), `ScrubMetricChip` (`:131`), `vm.alignSelection` (`StudioViewModel.kt:2745`, single-layer align only in multi-select card) | Sub-tab row scrolls; no 2 × 2 X/Y/W/H grid; no single-layer align card |
| 04 | Inspector · Style | Stage 3 | `StyleAndRepeatCard` present in both Style and Flow (`WebPanelsBAssets.kt:907, 1638`) | Card in two tabs; needs one clear Style order |
| 05 | Inspector · Flow | Stage 3 | `PrototypeLinkCard` (`WebPanelsBAssets.kt:1627`) | Flow also carries Style & Repeat and saved symbols |
| 06 | Library | Stage 8 | Library filter row (`WebStudioSheet.kt:173–213`); Kits with 7-source menu and real preview cards (`HtmlBlockCatalogueTab.kt:145`); search only in Motion Lab section (`:438`); `QuickItemsStrip` and `SavedSymbolsStrip` live in Shapes (`WebPanelTabs.kt:225, 234`) | No quick start / saved rows in Kits; no working source search |
| 07 | First run | Stage 11 | Live guide is `MobileGuide.kt:51` (centre card, show once, `GuidePrefs`); `FirstRunTipsOverlay.kt:77` is dead code | Anchored coach with spotlight is not built or called |
| 08 | Export | Stages 9–10 | 3 × 3 format grid (`WebPanelsBAssets.kt:2099–2108`); poster preview; MP4/GIF/Poster options; multi-page PDF, per-board SVG/PNG, ZIP exist in `ExportFiles.kt`; no all-boards single file; PNG scale fixed at 2; no AI or PSD export | One pull-down with all 12 formats; PNG options, scope row, all-boards single file, ZIP/AI/PSD |
| 09 | Canvas · Nudge pad | Stage 4 | `OnCanvasNudgePad.kt:60`, wired `MainActivity.kt:670–685` | Step chip in header; Center in the middle; no Layers button; quick bar stays on |
| 10 | Prototype player | Stage 5 | `PrototypePreviewOverlay.kt:107`: 5 top buttons, hotspots, swipe, auto-delay bar, hint pill, flow-map sheet | Crowded top row; no progress segments; no play/pause, time or scrub |
| 11 | Flow map | Stage 6 | Flow map sheet inside the player (`PrototypePreviewOverlay.kt:540–630`); `PrototypeMath.computeFlowSummary` | Lists boards only, no per-link rows, no "Test from start" |
| 12 | Motion sheet | Stage 7 | `WebMotionTab` (`WebPanelsBAssets.kt:2478`): loop chips, overlay toggles, presets, beat track, easing, keyframes, export; `WebTimelineTab` (`:3069`); `TimelinePocket.kt` | Controls are scattered and styled differently; no section order or compact timeline card; preset has no picked highlight |

### Extra mockup screens 13–30 (2026-12-22)

| Screen | Mockup id | What it settles | Stage |
|---|---|---|---|
| 13 Add pop-up, 14 Tools pop-up | `tray-add`, `tray-tools` | Options-only floating list above the pill | Stage 1 |
| 15 Tools pop-up, Pen on | `pop-pen` | Pop-up sits above the pills while the Pen bar stays at the top; picking a tool swaps the bar | Stage 1b, 2 |
| 16 Add pop-up, layer selected | `pop-select` | Pop-up, quick bar, pills, dock stack in one column; selection stays live | Stage 1b |
| 17 Tools pop-up, pad was open | `pop-nudge` | **Pop-up and nudge pad never stack.** Opening one closes the other; they do not fit side by side at 320 | Stage 1b, 4 |
| 18 Blank board | `blank` | Empty board: no quick bar, dimmed Undo / Redo / Layers, off play button, one board pill with 0 | Stage 1f |
| 19 No selection | `noselect` | Quick bar hides; a small hint pill sits in its slot; dock and pills stay | Stage 1f |
| 20 Text editing | `text-edit` | `TEXT` top bar with one filled Done; **keyboard replaces pills and dock**; board shrinks to 74% | Stage 12 |
| 21 Text layer Inspector | `inspector-text` | Same Layout sub-tabs; Typography card (font, size, line, three-way align); sheet starts 72 px higher | Stage 3b |
| 22 Layers sheet | `layers` | Rows with drag handle, type icon, name, type tag, eye and lock; selected row marked | Stage 13 |
| 23 Multi-select nudge pad | `nudge-multi` | Header reads `N LAYERS` with shared X / Y; every arrow and Center moves all selected layers | Stage 4 |
| 24 Settings sheet | `settings` | Theme, dot grid, snap, haptics, replay guide; wheel palette row hidden behind the flag with a note | Stage 1e, Stage 14 |
| 25 Colour picker sheet | `picker` | Current colour + Pick, shade pad, hue bar, opacity, ten presets, Apply fill | Stage 14 |
| 26 Boards manager | `boards` | Board cards with thumbnail, size, layer count, START / OPEN badges and one menu; five real templates; New board | Stage 1a |
| 27 Frame picker | `frames` | Board name field, Recent row, Phone and Tablet frames with real names and sizes; tapped frame gets the accent | Stage 1a |
| 28 Export · All boards | `export-all` | Closed format field; scope row on All boards · 2; PNG options only; busy line and dimmed Exporting… | Stages 9–10 |
| 29 Shapes sheet | `shapes` | Shapes filter active; its own Quick start + Saved copies; source chip + search; six real live shapes; Adjust scrub card (Points, Inner, Corner, Rotate) | Stage 8 |
| 30 Inspector · Shape | `inspector-shape` | Selected Star in Layout: summary with star preview; 2 × 2 scrub grid; Shape card with Corner, Sides, Points, Inner and full-width Rotate scrub chips | Stage 3b |

## 2. Approved decisions

1. Branch `feat/round2-screens` cut from `origin/main` (`a938690`). One commit per stage. Nothing goes to `main` without a separate ask.
2. **Wheels removed for now, replaced by Add / Tools pills and a quick pop-up each** (details in Stage 1). The wheel code stays in the repo behind no canvas call, so it can return later.
3. Selection bar keeps Edit, Color and Fade, and adds a layer-type lead label.
4. Pen bar has `Open`, `Close Path`, `Done` only; no Cancel. Done on an empty draft leaves pen mode.
5. Library keeps its 2-column cards with real preview images.
6. Shapes keeps its own copies of Quick start and saved symbols when the same rows are added to Kits.
7. Quick start and Saved rows in Kits show only for the Ink Studio and Saved sources.
8. Kits search filters only the active source, with that source's real card count.
9. **All-boards export is one file with every artboard** in the picked format: **PDF, SVG, PNG, ZIP**, plus **AI** and **PSD** as extras. One file, not one file per board. (Details in Stages 9–10.)
10. Playback chips in Export show only for MP4 and GIF; PNG is static.
11. Flow map stays a slide-up sheet inside the player, with link rows added.
12. First run: replace `MobileGuide` with the anchored coach from the mockup; bump the show-once key so it appears once more.
13. **A pop-up and the nudge pad never show together** (mockup 17). Tapping Add or Tools while the pad is open closes the pad; opening the pad closes a pop-up. The quick bar returns when the pop-up closes.
14. **The keyboard replaces the pills and the dock** while text is edited, and the top `TEXT` bar holds one filled Done (mockup 20).

## 3. Ground rules (every stage)

- Before editing a screen, read the project skills named in `AGENTS.md`: `android-mobile-frontend-design`, `visual-fidelity`, `reference-fidelity`.
- Use app theme colours and type: `MaterialTheme.colorScheme`, `WebSheetPalette`, `Pass6CardColors`, `Jakarta`, `Mono`. Never copy mockup hex values.
- Text and counts come from live state, not mockup samples ("Weekly report", "584 blocks" for every source).
- Keep existing `testTag`s. Touch targets stay at 48 dp or more.
- Check per stage: `JAVA_HOME=/tmp/jdk21 ./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon` must pass. Then install the debug APK, take dark and light shots at 393 × 852 into `proof/round2/stage-N/`, and add a `DONE` block to `PLAN-STATUS.md` with what was seen and what was not.
- If the emulator is not available in the session, say so in the status note. A build alone does not close a stage.
- Width variants (320 / 343 / 430): re-check with `adb shell wm size` / `wm density` overrides only for bars and pop-ups that carry many chips; list the rest as not checked.
- Each stage names the unit tests to add or update. New pure logic (rules, layout helpers, file names) gets tests in `app/src/test/java/com/example/inkstudio/`.

## 4. Stages

### Stage 1 — Canvas: Add / Tools pills and quick pop-ups (mockup 01, 13, 14)

Files: `MainActivity.kt`, `ui/components/EditorChrome.kt`, `ui/components/WebBoardChrome.kt`, new `ui/components/CanvasToolPop.kt`, and the Settings wheel palette row in `ui/sheets/WebPanelsB.kt` (`WebSettingsTab`, see 1e).

**1a. Remove the corner wheels from the canvas**
- Remove the `CornerThermalWheelsOverlay(...)` call at `MainActivity.kt:476` and its imports and callbacks (`onLeftAssetSnap`, `onRightToolSnap`, `wheelClockOverrideMs`). Keep `GooeyToolWheel.kt` and `WheelChrome` in the repo (unused by the canvas) so `ChromeContrastTest` and the colour helpers keep compiling and the wheels can return.
- Remove the old "MY" board tag row: drop the `ArtboardTagRow` call at `MainActivity.kt:544` (confirm no other caller). The board strip at `:569` becomes the only board control: pills with layer counts, `+` opens the boards manager, play opens the player. A tap on the active pill opens the frame picker; tapping another pill switches board. `+` and board management already live in `BoardsSheetContent` (`ui/sheets/BoardsSheet.kt`), called from `WebBoardChrome.kt:651` and `TopBar.kt:392, 631`; keep those entry points. Mockup 26 shows the board cards (thumbnail, size, layer count, START / OPEN badges, one menu) and the five real templates; match it only where it is cheap, do not rewrite the sheet. Tapping the active pill opens the frame picker (`WebFrameTab`, `WebPanelsB.kt:898`); mockup 27 shows the board name field, the Recent row and the Phone / Tablet groups with real names and sizes.
- Check the canvas overlays that depended on wheel clearance: `SnapGridToolbar` placement, `CanvasAtomsPill`, text-edit HUD, pen draft bar, and the bottom dock. Adjust bottom paddings so the pills row and dock sit above the navigation bar without overlap.

**1b. Two pills and two quick pop-ups**
- Above the dock, in the `EditorBottomControls` area: `Add` on the left, `Tools` on the right (same shape and height as the mockup's pills, 48 dp targets, tags `canvas_add_pill`, `canvas_tools_pill`). The Tools pill shows the active tool name (e.g. `Pen`) and uses the accent "hot" state when a drawing tool (Pen, Curvature Pen, shapes) is active, as in mockup 02.
- Tapping `Add` opens a **quick pop-up above the left pill**: the asset options that the left wheel used to hold — `Shapes`, `Kits`, `Images`, `Icons`, `Plug-ins` — as a small floating list of rows (icon + name). The pop-up shows only the options: no title row, no close button, no bottom panel. One tap on a row picks it: it opens the existing full sheet on that tab (`vm.openSheet(SheetTab.SHAPES / KITS / IMAGES / ICONS / FIGMA)`) and closes the pop-up. This keeps every existing sheet, its search and its content unchanged.
- Tapping `Tools` opens a **quick pop-up above the right pill**: the tool options the right wheel used to hold — `Select` and `Direct Select`, `Pen` and `Curvature Pen`, `Text`, `Picker` — as the same floating list of rows, with the current tool marked by the accent row and a check. One tap on a row picks it at once: it calls the same `vm.selectTool(...)` the wheel used (Select/Direct Select toggle, Pen/Curvature Pen toggle keeping `lastPrimaryPenTool`, Text, Eyedropper) and closes the pop-up (quick selection on opening, no second confirm). `Pen` and `Curvature Pen` are two rows so the old double-tap sub-mode stays reachable in one tap.
- Both pop-ups: a small floating menu card (about 178 dp wide, 18 dp corners, hairline border, shadow), anchored just above the pill it came from. It holds the rows only. It rises from the pill and fades in with `AnimatedVisibility` (`slideInVertically` + `fadeIn`), and goes back down on close. No scrim: the canvas stays at full brightness so the pop-up stays quick. Tapping an option, the pill again, the canvas outside the card, or `Back` closes it. Opening the Inspector or another sheet closes it. `BackHandler` closes the pop-up first.
- The pills stay visible below the open pop-up; the open pill shows the accent state with an up chevron. They hide while a full sheet is open and while focus mode is on, same as the other canvas chrome. (Mockup screens 13 and 14 show both pop-ups; 15–17 show the states with Pen mode, a selected layer and the nudge pad; 18–19 show the blank board and the no-selection canvas.)
- A pop-up and the nudge pad are exclusive (decision 13): tapping a pill while the pad is open closes the pad first. Nothing else moves; the quick bar returns when the pop-up closes.
- While Pen or Curvature Pen is active, the Tools pop-up still opens above the pills and the Pen bar stays at the top (mockup 15); picking another tool swaps or closes the bar at once.
- New file `CanvasToolPop.kt` holds one composable used by both pop-ups (side, items, selected id, close and pick callbacks). Tag `canvas_tool_pop`, rows `pop_asset_<id>` and `pop_tool_<id>`.
- Canvas edge states (mockups 18–19): a board with zero layers shows the dashed empty placeholder, no quick bar, dimmed Undo / Redo / Layers and an off play button; with layers but nothing selected, the quick bar is replaced by a short hint pill in the same slot so the layout does not jump.

**1c. Selection bar lead label** — `EditorChrome.kt`
- At the start of `SelectionActionBar`, add a mono lead label naming the selected layer type (`CARD`, `TEXT`, `PATH`, or `N LAYERS` for multi-select), matching the mockup's `CARD` lead. Keep every existing action (Edit, Color, Fade, Nudge, Copy, Delete, More) and every tag. The bar already scrolls horizontally.

**1d. Tests**
- Pure helper for the pop-up model: given the active tool and selection, return the row list with the active row id (e.g. `CanvasPopModel.items(tool)`), and a helper for the selection lead label (`leadLabel(nodes)` → `CARD` / `TEXT` / `PATH` / `N LAYERS`). Add tests in a new `CanvasToolPopTest.kt` (or `Pass6FeaturesTest.kt`): each tool maps to the right checked row; empty, single, and multi selection labels.

**1e. Wheel palette setting**
- The Settings sheet has a Wheel palette row (Goo · Thermal) that only styled the wheels. Hide that row while the wheels are off-screen (keep the stored value so it returns with the wheels). Do not delete the pref. Find the row in `WebPanelsB.kt` (`WebSettingsTab` at `:2063`; the `WHEELS` section and `wheelPalette` row are around `:2106–2175`) and guard it with a constant `WHEELS_ENABLED = false` next to the pop-up code, so one flag brings the wheels back later. The full Settings layout is Stage 14.

**1f. Blank board and no-selection canvas** (mockups 18, 19)
- A board with zero layers shows the dashed empty placeholder on the artboard ("Nothing here yet · Tap Add to place a block, or Tools to draw a shape"), no quick bar, dimmed Undo / Redo / Layers in the dock, and the strip play button off (no layers or links).
- With layers but an empty selection, `SelectionActionBar` hides and a small hint pill (`Tap a layer to select`) sits in its slot above the pills, so the bottom layout does not jump. Any selection or tool change clears the hint.
- Tests: pure helper `canvasBottomState(state)` → `EMPTY_BOARD` / `NO_SELECTION` / `SELECTION`, used to pick the bar that shows.

**Acceptance for Stage 1**
- No wheels on the canvas. `Add` opens the left pop-up; each row opens the right sheet tab. `Tools` opens the right pop-up; each row selects the real tool, the pill label and highlight update, and drawing works. Back closes the pop-up first. A pop-up and the nudge pad close each other. One board row only (the strip). Selection bar shows the type label and all previous actions still work on single and multi selection. A blank board shows the empty placeholder with the dimmed dock and off play; no selection shows the hint pill. Dark and light shots.

### Stage 2 — Pen mode bar (mockup 02)

Files: `ui/canvas/VectorCanvasView.kt`, `MainActivity.kt`, tests in `CanvasToolPopTest.kt` or `CanvasGestureMachineTest.kt`.

**2a. Always-on pen bar**
- Show a compact bar whenever `state.activeTool == ToolId.PEN || ToolId.CURVATURE_PEN`, not only when `penDraftAnchors` is non-empty. Replace the existing draft-only pill.
- Content: `PEN` badge with a dot, `N pts`, `Open`, `Close Path`, and a filled `Done`. `Open` is enabled at ≥ 2 points; `Close Path` at ≥ 3; both look dimmed when disabled. The Tools pill shows `Pen` and the hot state (from Stage 1b).
- The Tools pop-up still opens while Pen is active (mockup 15): it sits above the pills and this bar stays at the top; picking another tool calls `vm.selectTool` and swaps or closes the bar at once.
- Placement: same top rule as the old pill (avoid the board strip and header) so it does not cover the artboard title or the first anchors. 48 dp height. At 320 px it must fit: drop to `N` beside the badge or reduce button padding if needed.
- Back keeps the same behaviour as Done.

**2b. Done behaviour**
- Draft with ≥ 2 points: commit as an open path, return to Select. Draft with fewer: drop the draft, return to Select. Keep the announce messages and the existing handlers (`onCommitPenDraft`, `onCancelPenDraft`, `onToolReturnSelect`).
- No Cancel button.

**2c. Tests**
- Pure helper `PenBarState(anchorCount)` with `canOpen`, `canClose`, `hasDraft`; test 0, 1, 2, 3 anchors.

**Acceptance for Stage 2**
- With Pen on and 0 points the bar is visible, Open and Close dimmed, Done exits to Select. Points update the count and enable the buttons at 2 and 3. Done with 2 points creates an open path and switches to Select. Back behaves like Done. Bar does not overlap the strip or title. Dark and light shots.

### Stage 3 — Inspector: pinned sub-tabs, Layout, Style, Flow (mockups 03–05, 21, 30)

Files: `ui/sheets/WebPanelsBAssets.kt`, `ui/components/PhoneFlowComponents.kt`, tests in `Pass7FlowTest.kt`.

**3a. Pin the sub-tab row** — `WebInspectorTabB` (`:358`)
- Put `InspectorSubTabBar` in a non-scrolling `Column` at the top of the body (directly under the sheet tabs, above the layer title), with the rest in the existing vertical scroll. Keep `TrueSourceCard` and `BlockPieceCard` in the scroll area. Show the bar only for a single selection, as today. Keep tags `inspector_subtab_bar`, `inspector_subtab_<name>`.

**3b. Layout pane** — `WebLayerInspector` LAYOUT branch (`:1053`)
- First after the title: a 2 × 2 scrub grid — X, Y, Width, Height. For other layers Rotation and Radius follow as the next row; for a shape layer the Shape card below replaces that row. Keep all existing controls (typography card, image fit, constraints, Center / Full W, live-block fit buttons).
- Shape layers: below the scrub grid show the parametric controls for the shape and bind them to the real `SceneNode` fields (no new model fields needed): `Corner radius` (`cornerRadius`, Rectangle and all shapes), `Sides` (`sides`, Polygon), `Points` (`pointsCount`, Star), `Inner radius` (`innerRadius`, Star and Organic Blob), plus `Rotate` (`rotation`). Use the same scrub chip look as mockup 29's Adjust card. Mockup 30 is the layout target: layer summary with a star preview, the 2 × 2 scrub grid, then a Shape card with Corner / Sides / Points / Inner in two columns and Rotate full width. Show all five chips for a shape layer, as the mockup does.
- Text layers: `TextTypographyCard` already renders in the LAYOUT branch for `NodeType.TEXT` (`WebPanelsBAssets.kt:1057`). Keep it, use the mockup 21 order (summary → scrub grid → typography → align) and the taller sheet start (72 px more at 393, 40 px at 343 / 320) so the card fits without scrolling.
- Add a six-button align card (Left, Center X, Right · Top, Center Y, Bottom) calling the existing `vm.alignSelection(AlignMode)`. Extract the align row from `MultiSelectBatchCard` (`PhoneFlowComponents.kt`, around `:430–470`) into a shared `AlignCard(colors, onAlign)` and use it in both places.
- No "Changes apply live" line inside the scroll body; the sheet already has a footer row.

**3c. Style and Flow panes**
- Move `StyleAndRepeatCard` from the FLOW branch (`:1638`) to the STYLE branch (around `:1401`) in `WebLayerInspector`; same check in `WebVectorInspector` (`:907` is in STYLE already — confirm no duplicate after the move). Flow keeps `PrototypeLinkCard` only, plus the existing `SavedSymbolsStrip` (decision 5 of the first draft: leave saved symbols where they are).
- Style order: Fill & Stroke card → gradient → `StyleAndRepeatCard`. Do not rebuild the gradient editor.

**3d. Tests**
- Only if a helper is added (for example an ordered `AlignMode` list); add a one-line test in `Pass7FlowTest.kt`. Existing `InspectorSubTab.entries` test must pass.

**Acceptance for Stage 3**
- Inspector for a card block, a text layer, a vector path, a multi-selection and nothing selected: the sub-tab row stays pinned, the 2 × 2 scrub grid fits at 393, all six align buttons move a real layer, Style shows Copy style / Paste style / Grid ×3 / Radial ×6 once, Flow shows only the link card and saved symbols. Shape layers show the parametric controls and each one changes the live shape. Dark and light shots.

### Stage 4 — Nudge pad (mockup 09)

Files: `ui/components/OnCanvasNudgePad.kt`, `MainActivity.kt`, `StudioViewModel.kt`.

**4a. Component layout**
- New `onOpenLayers: () -> Unit` parameter.
- Header: layer label (mono, accent), live coords (`X 24 · Y 214`) right-aligned, 48 dp close button.
- D-pad: same 3 × 3 grid and press-and-hold repeat. Centre becomes the step chip (`4 px` + `STEP`), tap cycles 1 / 4 / 8 / 16 through `onCycleStep`. Keep `nudge_step_chip`.
- Footer: `Center` and `Layers` buttons. Remove the two text lines at the bottom.
- Keep tags `nudge_pad_overlay`, `nudge_pad_close`, `nudge_up`, `nudge_down`, `nudge_left`, `nudge_right`; move `nudge_center` to the footer Center button. Accent only on the step chip and Center.

**4b. Wiring**
- Hide the selection bar while the pad is open: `showSelectionBar = thumbChromeVisible && selectedIds.isNotEmpty() && editingTextNodeId == null && !state.nudgePadVisible` (`MainActivity.kt:180`). Keep the Add / Tools pills and dock.
- `onOpenLayers`: close the pad, then `vm.openSheet(SheetTab.LAYERS)`.
- View model: when selection becomes empty, set `nudgePadVisible = false` (in the selection-clearing path near `clearSelection`). Multi-selection keeps the pad and shows "N layers" with the shared X / Y of the selection box, and every arrow and Center moves all selected layers (mockup 23).
- Opening Add or Tools while the pad is open closes the pad first (decision 13, mockup 17).

**Acceptance for Stage 4**
- Select one block: Nudge opens the pad, quick bar hides, pills and dock stay. Arrows move by 1 / 4 / 8 / 16 px, hold repeats, step chip cycles, Center re-centres, Layers closes the pad and opens Layers, close brings the quick bar back. Multi-select label and coords are right. Dark and light shots.

### Stage 5 — Prototype player (mockup 10)

Files: `ui/components/PrototypePreviewOverlay.kt`, `engine/PrototypeMath.kt`, `Pass8FeaturesTest.kt`.

**5a. Top and bottom chrome**
- Top row: close at left (same `navigateBack()` logic), title `board.name`, sub `Prototype · i of N`, Restart, Hotspots eye. Remove the arrow-back icon and the top flow-map button.
- Under the top row: one progress segment per board (done = before current, active = current, rest = after). The active segment fills with `autoProgress` when the board has an auto link; otherwise solid. Remove the old 3 dp bar drawn on the stage.
- Bottom control bar: play/pause (44 dp, accent), elapsed time, scrub track, total time, and a `Flow map` chip that toggles the existing `showFlowMap` sheet. The hint pill moves above the bar and keeps tap-to-open-map.

**5b. Player clock**
- Local state: `isPlaying` (starts true), `clockMs`, start timestamp. While playing, sample with `MotionEngine.sampleMotionTime(elapsed, durationMs, state.motion.loopMode)` so Loop, Bounce and Once match the canvas. Pause freezes time. Scrub pauses and seeks; play resumes from there. Total time is `state.motion.durationMs` (min 400 ms), never a fixed 2.0 s.

**5c. Helpers and tests** — `PrototypeMath.kt`
- `formatPlayerTime(ms)` → `"0:00.6"`.
- Pure progress-segment state helper and a clamped `scrubTime(x, width, durationMs)`. Tests next to the existing `prototypeMath_*` tests.

**Acceptance for Stage 5**
- Player opens on the start board with correct segments. Pause freezes the animation, play resumes, scrub moves time and animation, Flow map chip opens and closes the sheet, jumping boards updates title and segments, tap and swipe still navigate, auto-delay still fires and fills the active segment, last-board close exits. New tests pass. Dark and light shots.

### Stage 6 — Flow map: per-link rows (mockup 11)

Files: `engine/PrototypeMath.kt`, `ui/components/PrototypePreviewOverlay.kt`, `Pass8FeaturesTest.kt`. Run after Stage 5 (same file).

**6a. Link data**
- Add a pure function (e.g. `flowLinks(artboards, nodes)`) returning every prototype link in board order: source board id, layer id and name, trigger (Tap / Swipe L / Swipe R / Auto), transition (Instant / Fade / Slide), target board id or `BACK_TARGET`, delay for auto links. Blank target = no link. Use the same visibility rule as `visibleBoardNodes`.
- Tests: tap, swipe, auto with delay, back link, missing target board, empty board, multi-board order.

**6b. Sheet body** — `PrototypePreviewOverlay.kt:540–630`
- Keep the slide-up sheet, now opened from the bottom `Flow map` chip (Stage 5). Keep tags `prototype_flow_map_sheet`, `prototype_jump_<boardId>`.
- Per board: board card (name, `N layers · W × H`, START badge on the start board, LIVE on the current board, tap to jump), then its outgoing link rows — dot on a connector line plus chips `Tap on <layer>` and `Slide →` (or `Back`, or `Auto 1.2s`). A board with no links shows one quiet "No links" line.
- Inside the sheet: primary `Test from start` (jump to the start board, close the sheet) and a ghost close button. Back closes the sheet first.
- Let the sheet grow to about 85% of the screen with a scrollable list; never cover the whole top bar.

**Acceptance for Stage 6**
- Every board and its links show in order with real trigger, layer name and transition; tapping a board jumps and closes the sheet; `Test from start` restarts from the start board; empty-link boards show the quiet line; start and current badges are right; the list scrolls with many links. Tests pass. Dark and light shots.

### Stage 7 — Motion sheet: four sections and a compact timeline (mockup 12)

Files: `ui/sheets/WebPanelsBAssets.kt` (`WebMotionTab`), `engine/TimelineMath.kt`, `TimelineMathTest.kt`.

**7a. Section order** (move existing blocks; do not delete controls)
1. Title (unchanged).
2. **Playback** — label with hint `Loop · Bounce · Once`; the three `PlaybackLoopMode` chips as rounded pills, accent when active. Keep tags `motion_loop_<mode>`.
3. **Canvas overlays** — label with an "N on" count; three pill chips with icons (eye = Paths, rings = Onion skin, link = Links). Keep tags `motion_overlay_paths`, `motion_overlay_onion_skin`, `motion_overlay_links`.
4. **One-tap presets** — 2 × 2 grid of the four `KineticPresetId` presets (`Split Rise`, `Thermal Pulse`, `Elastic Pop`, `Wave Stagger`) with a one-line meta read from `MotionEngine` preset data (duration/easing; show only what exists, add a constant if a duration is missing). `OneTapAnimationPresetsCard` (simple presets + Clear) stays below as the secondary row. **Picked preset stays highlighted**: local `remember` state with the last applied preset, accent style, one chip lit at a time, cleared on selection change or Clear. This is a "last picked" marker, not saved state.
5. **Timeline** — compact card replacing the beat track block: header `Timeline · <current time>`, a `LOOP` chip (cycles loop mode via `vm.cyclePlaybackLoopMode`), onion and paths icon toggles; ruler `0.0s … <duration>`; up to two lanes (selected layer plus the next animated layer, same rule as `TimelineMath`); diamonds at keyframe times; playhead at `currentTimeMs / durationMs`; tap or drag seeks with `vm.setTimelineScrub`. A `Full timeline` text button calls `onOpenTimeline()`.
6. Below the four sections keep today's order: CUT-ON-MOTION pill, beat grid (BPM / beat snap), easing card, keyframes editor, export buttons. `WebTimelineTab` and `TimelinePocket` are not redesigned here.

**7b. Helper and tests**
- Reuse `TimelineMath`. If lanes need a selector ("first two animated layers with keyframe fractions"), add it to `TimelineMath` and test it in `TimelineMathTest.kt`.

**Acceptance for Stage 7**
- Motion with a layer with keys on X and Y, a second animated layer, and no selection: loop chips and the LOOP chip agree; overlay toggles flip and the count updates; presets apply and the picked one stays lit until selection change or Clear; dragging the ruler or a lane moves `currentTimeMs` and the canvas; `Full timeline` opens `WebTimelineTab`; export buttons work. Dark and light shots.

### Stage 8 — Library: quick start, saved symbols, working search (mockup 06)

Files: `ui/sheets/HtmlBlockCatalogueTab.kt`, `ui/sheets/WebStudioSheet.kt` (only if a tag or palette needs plumbing).

**8a. Rows at the top of Kits**
- Under the source menu row, when the source is Ink Studio or Saved: `QuickItemsStrip` (Card, Button, Pill, Heading, Badge, Divider + Stay open pin) and, when `state.savedComponents` is not empty, `SavedSymbolsStrip`. Reuse the existing composables (`PhoneFlowComponents.kt:241`, `Pass6InspectorCards.kt:742`) with the Kits palette. Shapes keeps its copies unchanged (decision 6).

**8b. Search that filters**
- Add a search field under the source row for Kits (tag `kits_search`), filtering the cards of the **active source** by name (reuse the pattern from `MotionLabSection`'s `SearchField`, `:438`). The count shown is the real number of cards in the active source; never hard-code 584 for other sources.
- Switching source clears the query. Empty result shows a one-line "No blocks match" message.
- Keep the 2-column preview cards (decision 5).
- Shapes (mockup 29): the Shapes source keeps its own Quick start and Saved rows (decision 6), a source chip that names the shape set, the same search rule as Kits, and a 3-column grid of the six real `WEB_SHAPES` (Rectangle, Polygon, Ellipse, Star, Line, Organic Blob) with live previews. Shapes are parametric: a picked shape shows an Adjust card with scrub chips bound to the real `SceneNode` fields — Points (`pointsCount`), Inner radius (`innerRadius`), Corner (`cornerRadius`) and Rotate (`rotation`), with Sides (`sides`) for Polygon. Tapping a shape inserts it with its current parameters; the Inspector keeps the same controls after insert (Stage 3b).

**Acceptance for Stage 8**
- Library → Kits: quick tiles insert a real node and follow Stay open; saved symbols insert; search filters the active source, clears on source change and on clear; empty state message shows; removing the query restores the list. Other sources show no quick/saved rows. Dark and light shots.

### Stage 9 — Export: options, scope, and one file for all boards (mockup 08)

Files: `ui/sheets/WebPanelsBAssets.kt` (`WebExportTab`), `data/ExportFiles.kt`, `engine/SvgExporter.kt`, `engine/MultiPagePdfExporter.kt`, `engine/ExportArchive.kt`, tests.

**9a. PNG options**
- When the format is PNG: scale chips `1×` / `2×` / `3×` (default 2×) and a `Transparent` chip. Pass the chosen `scale` and `includeBackground = !transparent` to the existing exporter path. Tags `export_png_scale_1/2/3`, `export_png_transparent`.

**9b. Scope row**
- Add `This board` / `All boards · N` picks. For PDF, SVG, PNG, ZIP, AI and PSD the `All boards` pick produces **one file with every artboard**. For Poster, MP4, GIF, GSAP, Lottie and Board the scope row is hidden (single-board formats). `All boards` is disabled when there is only one board.
- Playback chips stay inside the MP4 and GIF option blocks (decision 10).

**9c. One file, all artboards** — new pure layout rule + exporters
- **Layout rule:** `AllBoardsLayout` (in `engine/`, e.g. `ExportLayout.kt`): given the artboards, a gap and a scale, compute the single canvas size and each board's offset, ordered start board first (`MultiPagePdfExporter.orderedArtboards` already does that order). Boards sit left to right in one row (wraps to rows only if the row would exceed a sane max width — pick one rule, test it). Unit tests: sizes, offsets, order, one board.
- **PDF:** already multi-page, one file (`ExportFiles.pdfFile`); wire the `All boards` scope to it (today it always uses all boards; keep start-first order). No new exporter.
- **SVG:** new `SvgExporter.buildAll(artboards, nodes, options)` — one `<svg>` using the layout rule, each board in a `<g id="board-<slug>" transform="translate(x y)">` with its real content. Tests: one root, right canvas size, board groups present, text/images intact in one board.
- **PNG:** new all-boards path in `ExportFiles.pngFiles` (or a sibling `pngAllFile`) — one bitmap at the layout canvas size, each board rendered with `ScenePngExporter` at the chosen scale, background on or transparent, saved as one `*-all-boards@<scale>x.png`.
- **ZIP:** one archive (existing `zipFiles`) holding one PNG + one SVG per board, with a real name list; make sure it is reachable from the new scope row for the ZIP. ZIP is added to the format pull-down (9d).

**9d. Format pull-down**
- Replace the 3 × 3 format grid with one pull-down field plus its option list. The field shows the picked format's icon, name and a short kind (for example `PNG` / `Still · 2×`). The list holds all 12 formats in short rows with icon, name, kind and a check on the picked row (mockup 08): Poster, PDF, MP4, GIF, SVG, PNG, ZIP, AI, PSD, GSAP, Lottie, Board. Keep existing tags `export_fmt_<id>` on the rows; new `export_fmt_zip`, `export_fmt_ai`, `export_fmt_psd`, plus `export_format_field` for the field and `export_format_list` for the drop list. ZIP uses the archive path. AI and PSD are implemented in Stage 10; in this stage they appear only if Stage 10 lands in the same release (see Stage 10 note).
- After a pick the list closes and the sheet shows only that format's options. Mockup 28 is the closed-state layout target: format field, PNG options only (no playback chips for PNG), scope row with All boards on, then the busy line and a dimmed `Exporting…` button; the footer names the picked scope. It has no format grid.
- Footer/filename rule: `{board-slug}` for This board, `{board-slug}-all-boards` for All boards; add a small pure filename helper and test it.

**Acceptance for Stage 9**
- PNG 1× / 2× / 3× give 390 / 780 / 1170 px widths for a 390-wide board; Transparent gives alpha 0 at a corner; This board shares one file; All boards shares one file for PDF (multi-page), SVG (one file with all board groups), PNG (one image, every board visible), ZIP (one archive with per-board files). Scope row hidden for MP4/GIF/Poster/GSAP/Lottie/Board. New layout and SVG tests pass. Dark and light shots.

### Stage 10 — Export extras: AI and PSD (mockup 08 extras)

Files: new `engine/AiExporter.kt` (small) and `engine/psd/PsdWriter.kt` (new), `data/ExportFiles.kt`, `WebExportTab`, tests with real byte checks.

**10a. AI (PDF-compatible)**
- One `.ai` file per export scope, holding PDF content that Illustrator opens as PDF-compatible AI: reuse `MultiPagePdfExporter.renderPdf` (This board = one page; All boards = all pages in start-first order) and save with the `.ai` extension and a clear announce ("Exported PDF-compatible AI"). Do not claim native Illustrator paths.
- Test: file starts with `%PDF-`, page count matches board count for All boards, filename ends `.ai`.

**10b. PSD writer**
- New `engine/psd/PsdWriter.kt`: write an 8BPS PSD (version 1, 8-bit RGB, raw or RLE channels — raw is simpler and valid) with a merged composite image plus layer records. One PSD file per export scope:
  - This board = one layer named after the board.
  - All boards = one top-level layer per board, placed at the layout offsets from Stage 9's `AllBoardsLayout`, on the single canvas; layer names = board names.
  - Each layer is the board rendered as RGBA (use the same renderer as PNG, at the chosen scale); PSD layer order = top-most last, matching the PSD spec.
- Keep `PsdParser` unchanged; round-trip test: write a PSD, read it back with the existing `PsdParserTest`-style parser (`engine/psd/PsdParser.kt`) and check layer count, names, positions, opaque pixels and composite size. Fixture: two boards, one red one blue, different offsets.
- Limits stated in UI copy and notes: raster layers only, 8-bit RGB, no smart objects or editable type; text stays pixels.

**10c. Wiring**
- In `WebExportTab`, the AI and PSD rows in the format pull-down use the same scope row and primary button as the other formats; progress and errors reuse the existing `encodingMp4`-style busy state and announce pattern.
- If Stage 10 slips, hide the AI and PSD rows behind a flag rather than showing dead options.

**Acceptance for Stage 10**
- Export → AI → All boards: one `.ai` file opens as a multi-page PDF (verify header and page count in a test and with the app's viewer). Export → PSD → All boards: one `.psd` file shows every board as a named layer at the right position; round-trip parser test passes; This board gives a one-layer PSD. Dark and light shots of the updated pull-down and options.

### Stage 11 — First run: anchored coach on the Tools pill (mockup 07)

Files: `ui/components/FirstRunTipsOverlay.kt`, `ui/components/MobileGuide.kt`, `data/GuidePrefs.kt`, `MainActivity.kt`, tests in `GuidePrefsTest.kt` (exists).

**11a. One guide**
- Make `FirstRunTipsOverlay` the only guide, rebuilt as the anchored coach, and call it from `MainActivity` where `MobileGuide` is called (`:1032`). Remove the `MobileGuide` call; delete `MobileGuide.kt` if nothing else references it (or keep it unused only if a test needs it — check first). Bump the stored key (`GuidePrefs`: `mobile_guide_v1` → `mobile_guide_v2`, or a new key name) so the new guide shows once to existing users. Skip, Done and Back mark it done.
- `BackHandler` closes the guide.

**11b. Spotlight on the Tools pill**
- The ring and dim hole sit on the real Tools pill (Stage 1b gives it a real rect). Pass the pill's on-screen rectangle into the overlay (measured in the canvas layout with `onGloballyPositioned` or computed from screen size, insets and the pill's placement constants; pick the measured route so it stays right at all widths and insets).
- Pure helper `coachCardPlacement(pillRect, screen, cardSize)` returns card position and arrow side, tested at 320 / 343 / 393 / 430 widths: the card sits above the dock, arrow points at the pill, never leaves the screen.
- The dim layer does not block the ringed pill; only the card, Skip, Next and close are interactive. The dim uses the theme's scrim idea, not a flat black (dark and light versions).

**11c. Copy for the real controls**
- Three steps, one idea each: (1) `Tools` pill and its options pop-up, (2) the board strip and the selection bar, (3) Pen bar, Flow links and Export. Only name controls that exist after Stages 1–10. Step 1 rings the Tools pill; steps 2 and 3 may keep the card in the same place without a ring, or ring the board strip and the dock — pick one and keep it simple (recommended: ring on step 1 only, as the mockup shows one anchored tip). Keep `Step 1 of 3`, Skip, Next / Done; card readable at 320 px. Tags `first_run_tips_card`, `tips_close_button`, `tips_skip_button`, `tips_next_button` kept.

**11d. Tests**
- `GuidePrefs` key bump and show-once test (done for v1, not done for v2). `coachCardPlacement` tests.

**Acceptance for Stage 11**
- Fresh data: guide shows on first canvas open, ring sits on the Tools pill at 393 × 852, three steps advance, Skip and Done close it, reopening does not show it again, clearing data shows it again. Dark and light shots.

### Stage 12 — Text editing top bar and keyboard (mockup 20)

Files: `ui/canvas/VectorCanvasView.kt` (`CanvasTextEditHud`, around `:1617`), `MainActivity.kt`, `ui/components/EditorChrome.kt`, tests in a new `CanvasTextEditTest.kt`.

**12a. Top bar**
- Replace the small HUD card with a full-width top bar under the board strip (the `mode-bar` look): `TEXT` badge, the edited layer name (`Editing title`), and one filled `Done`. No Cancel. Keep the `text_edit_hud` tag on the bar and the existing `BackHandler` (Back = Done).
- Keep the commit and cancel callbacks (`onCommitTextEdit`, `onCommitAtomTextEdit`, `onCancelAtomTextEdit`) and the focus behaviour unchanged.

**12b. Chrome while typing**
- While `editingTextNodeId != null` (or an atom inline edit is active): hide the pills, the dock, the selection bar and the quick bar, so the keyboard replaces the bottom chrome. Done or Back closes the keyboard and brings them back.
- Keep `imePadding` on the bar and the canvas; shrink or pan the board so the edited line stays above the keyboard, as in the mockup. Block atom inline edits follow the same rule.

**12c. Tests**
- Pure helper `textBarLabel(node)` → `Editing title` / `Editing text`, and `showsBottomChrome(state)`; test editing on and off.

**Acceptance for Stage 12**
- Tap a text layer to edit: the top `TEXT` bar shows the layer name and one filled Done; pills, dock and quick bar are hidden; the edited line stays above the keyboard. Done and Back close the keyboard and restore the chrome. Atom inline edit does the same. Dark and light shots.

### Stage 13 — Layers sheet (mockup 22)

Files: `ui/sheets/WebPanelsB.kt` (`WebLayersTab`, around `:1275`), `ui/sheets/WebStudioSheet.kt`, `data/LayerTree.kt`, `LayerTreeTest.kt`.

**13a. Rows**
- Each row: drag handle (20 dp), type icon (30 dp), name, mono type tag (`CARD`, `TEXT`, `CTA`, `TABS`, `GLOW`, `GRID`), eye and lock buttons (32 dp). The selected row gets the accent border and icon. Tag rows `layer_row_<id>`; keep existing tags and actions.
- Reorder by dragging the handle (reuse the existing reorder path; if rows already reorder another way, add the handle to that path).
- Type tag hidden at 320 px, as in the mockup.

**13b. Tests**
- If the drag needs a pure ordering helper, add it to `LayerTree` and cover it in `LayerTreeTest.kt` (move up/down, hidden row keeps order).

**Acceptance for Stage 13**
- Layers opens from the dock and from the nudge pad. Every layer shows one row with handle, icon, name, tag, eye and lock; the selected row is marked. Dragging the handle reorders; eye hides and lock locks; a long list scrolls. Dark and light shots, plus 320 for the hidden tags.

### Stage 14 — Settings sheet and colour picker (mockups 24, 25)

Files: `ui/sheets/WebPanelsB.kt` (`WebSettingsTab` at `:2063`), `ui/sheets/SheetColorPicker.kt` (`SheetColorPickerDialog` at `:233`), `data/AppSettingsStore.kt`, `data/GuidePrefs.kt`, `SheetColorPickerTest.kt`, `GuidePrefsTest.kt`.

**14a. Settings layout**
- Group rows as in the mockup: **Appearance** (Theme segmented Dark / Light — exists; Dot grid switch — maps to `gridMode`), **Editing** (Snap to guides, Haptics — new small prefs in `AppSettingsStore.kt`), **Help** (Replay first-run guide — resets the show-once key from Stage 11). The `WHEELS` section stays hidden by `WHEELS_ENABLED` (Stage 1e) and a dashed note explains why.
- Keep the existing grid size / opacity controls below, or fold them under Dot grid; do not delete them.

**14b. Colour picker as a bottom sheet**
- Move `SheetColorPickerDialog` from the centred dialog to the bottom-sheet layout of the mockup: header `Fill colour` + target label, current swatch + hex + `Pick` (reuse the canvas eyedropper if it can sample a layer; otherwise leave that row out), shade pad (saturation × brightness), hue bar, opacity slider, ten Ink preset swatches, `Apply fill` + close. Close or Back cancels.
- Keep the colour maths and `SheetColorPickerTest.kt`; keep tags `color_picker_dialog`, `color_picker_live_hex`, `color_picker_close`. Keep the HEX input at the top and keep the RGB / CMYK inputs below the presets (for example behind a small "More values" row) so no input is lost.

**Acceptance for Stage 14**
- Settings: sections match the mockup; theme, dot grid, snap, haptics and replay guide work and persist; the wheel palette row is hidden with the note. Picker: opens as a bottom sheet on a fill or stroke swatch; shade pad, hue bar, opacity, presets and hex all change the colour; Apply sets it, Close and Back cancel; RGB / CMYK still reachable; tests pass. Dark and light shots.

## 5. Order, commits and dependencies

Run the stages in number order. Stage 2 and Stage 11 rely on Stage 1 (Tools pill). Stage 6 relies on Stage 5 (same file, bottom Flow map chip). Stage 10 relies on Stage 9 (`AllBoardsLayout`, format pull-down rows). Stage 12 relies on Stage 1 (pills, dock) and Stage 2 (mode bar look). Stage 13 relies on Stage 1 (dock Layers button) and Stage 4 (Layers button on the pad). Stage 14 relies on Stage 1e (wheel flag) and Stage 11 (guide key).

| Stage | Commit message (suggested) | Main files |
|---|---|---|
| 1 | `feat(canvas): replace corner wheels with Add/Tools pills and quick pop-ups` | `MainActivity.kt`, `EditorChrome.kt`, `WebBoardChrome.kt`, `CanvasToolPop.kt` (new), `WebPanelsB.kt` (settings row) |
| 2 | `feat(pen): always-on pen mode bar with Done and point-aware Open/Close` | `VectorCanvasView.kt`, tests |
| 3 | `feat(inspector): pin sub-tabs, 2x2 scrub grid, align card, one place per card` | `WebPanelsBAssets.kt`, `PhoneFlowComponents.kt` |
| 4 | `feat(nudge): pad header, centre step, Center/Layers foot, hide quick bar` | `OnCanvasNudgePad.kt`, `MainActivity.kt`, `StudioViewModel.kt` |
| 5 | `feat(prototype): player top/bottom bars, progress segments, play and scrub` | `PrototypePreviewOverlay.kt`, `PrototypeMath.kt`, `Pass8FeaturesTest.kt` |
| 6 | `feat(flowmap): per-link flow data and link rows in the flow map sheet` | `PrototypeMath.kt`, `PrototypePreviewOverlay.kt`, `Pass8FeaturesTest.kt` |
| 7 | `feat(motion): sectioned Motion sheet, picked-preset highlight, compact timeline` | `WebPanelsBAssets.kt`, `TimelineMath.kt`, `TimelineMathTest.kt` |
| 8 | `feat(library): quick start and saved rows in Kits, working source search` | `HtmlBlockCatalogueTab.kt`, `WebPanelTabs.kt` |
| 9 | `feat(export): PNG options, This board/All boards scope, one-file PDF/SVG/PNG/ZIP` | `WebPanelsBAssets.kt`, `ExportFiles.kt`, `ExportLayout.kt` (new), `SvgExporter.kt`, tests |
| 10 | `feat(export): PDF-compatible AI and layered PSD export` | `AiExporter.kt` (new), `psd/PsdWriter.kt` (new), `ExportFiles.kt`, `WebPanelsBAssets.kt`, tests |
| 11 | `feat(onboarding): anchored first-run coach on Tools pill, show once` | `FirstRunTipsOverlay.kt`, `MobileGuide.kt`, `GuidePrefs.kt`, `MainActivity.kt` |
| 12 | `feat(text): top TEXT bar while editing, keyboard replaces bottom chrome` | `VectorCanvasView.kt`, `MainActivity.kt`, `EditorChrome.kt`, tests |
| 13 | `feat(layers): layer rows with handle, type tag, eye and lock` | `WebPanelsB.kt` (`WebLayersTab`), `LayerTree.kt`, `LayerTreeTest.kt` |
| 14 | `feat(settings): sectioned Settings sheet and bottom-sheet colour picker` | `WebPanelsB.kt` (`WebSettingsTab`), `SheetColorPicker.kt`, `AppSettingsStore.kt`, `GuidePrefs.kt`, tests |

After each commit: add a `DONE` block to `PLAN-STATUS.md` with the check result, shots looked at and the not-checked list. Push the branch only when asked.

## 6. Risks and open points

- **Stage 1 is the largest UI change.** Removing the wheels removes one-tap access to 5 asset slots and 4 tools; it becomes pill → pop-up → tap (or pill → pop-up → sheet tab), two taps for tools as well as assets. Keep the wheel file and the `WHEELS_ENABLED` flag so a return is one switch. Watch the bottom area: pills row + selection bar + dock must not overlap the nudge pad, the timeline pocket or the pen bar at 320.
- **Pop-up vs sheets.** Asset rows open the existing full sheets; the pop-up is a launcher, not a second catalogue. It shows names and icons only. If the user later wants previews or more options inline in the pop-up, that is a new stage.
- **PSD export is a new writer.** Start with raster layers only (stated in UI copy). Do not promise editable text, vector masks or smart objects. Validate files with the in-repo parser and, if possible, an external viewer; the plan's tests check the binary structure.
- **AI export is PDF-compatible only.** That is what Illustrator opens as AI; do not claim native Illustrator objects.
- **All-boards one PNG/SVG can be wide.** The layout rule caps the row width and wraps; tests fix the rule. Very large boards at 3× can hit memory limits; fall back to a clear error message and keep the per-board path available under This board.
- **Show-once key bump** shows the guide again to existing users once. That is intended.
- **"584 blocks"** is true only for the Ink Studio source; other sources show their own count.
- **Streaming risk on tall sheets**: the Motion sheet and Export sheet both scroll; after Stages 7 and 9 re-check that the first screen of each sheet still shows the important controls.

## 7. Not in this plan

- Bringing back the corner wheels (kept behind a flag, no canvas call).
- Nothing in Stages 1–14 is left without a mockup; no screen is dropped: 01–12 in Stages 1–11, 13–17 in Stage 1 with Stages 2 and 4, 18–19 in Stage 1f, 20 in Stage 12, 21 in Stage 3b, 22 in Stage 13, 23 in Stage 4, 24–25 in Stage 14 (with Stage 1e), 26–27 in Stage 1a, 28 in Stages 9–10, 29 in Stage 8, 30 in Stage 3b (with 21).
- New export codecs beyond AI (PDF-compatible) and PSD (raster layers).
- Timeline zoom, new easing curves, new prototype triggers or transitions.
- A separate full-screen flow-map screen; a hosted share link; cloud sync.
- Redesigning `TimelinePocket`, `WebTimelineTab`, Images, Icons, Plug-ins or Frame. (Shapes is in Stage 8.)
- Rewriting `BoardsSheetContent` or `WebFrameTab`: mockups 26 and 27 exist, but Stage 1a only names the entry points; the sheets keep their current logic.

## 8. Not checked yet

Nothing in this plan has been built or run. Checked on 2026-12-22: `git fetch origin main` is still `a938690`; the files and symbols named above exist at the stated lines. Not checked: emulator availability, real per-source card counts, PSD/AI viewer behaviour, and whether every control named in Stages 12–14 has an existing callback (the stages say "check first" where that is unknown).
