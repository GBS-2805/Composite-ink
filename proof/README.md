# Phase 0–8 and gap-close proof

Device: Pixel 7 emulator, Android 15 (API 35), 1080×2400, app `com.aistudio.inkstudio.mlabkx`.
Build: `./gradlew assembleDebug testDebugUnitTest` — exit 0, 61 tests, 0 failures.
All shots are from the installed debug APK, driven by `adb`.

## PSD and Illustrator layer/vector import

PSD layers now open as separate image nodes in their Photoshop groups, with opacity, blend mode and visibility. PDF-compatible AI files open as native vector paths on one board per artboard. The old flat AI page path and the PSD rejection are gone; PDF remains a flat page image. Full evidence is in `import/`.

| Shot or file | What it shows |
|---|---|
| `import/psd-layer-stack.png` | `three-layers.psd` on the phone: `Red block` at 100% Normal, the `Shapes` group with `Blue overlay` at 50% Multiply, and `Hidden note` at 100% Screen with its eye off. |
| `import/ai-vector-paths.png` | `three-paths.ai` on a new 400 × 240 artboard: red, green and blue paths selected as separate vector nodes with their fills. |
| `import/unreadable-file-error.png` | A raw PostScript `.ai` rejected by name: no PDF-compatible vector data; re-save with Create PDF Compatible File or export SVG. |
| `import/README.md` | Fixtures, exact test assertions and the remaining limits. |

## Gap close — four smaller gaps

The four items left after Phase 8 are now in: saved style sets, the wheel-palette setting, block HTML/CSS export, and PDF/AI/PSD import. The wheel default remains Thermal. This section records the earlier flat AI page and PSD rejection; the later `PSD and Illustrator layer/vector import` section above replaces both with real layered/vector imports. Full evidence, files and shots are in `gaps/`.

| Shot or file | What it shows |
|---|---|
| `gaps/05-style-set-saved.png`, `gaps/06-style-set-applied.png`, `gaps/07-style-set-applied-canvas.png` | `Button blueprint` saved from one block, applied to `Tabs`; the second block renders the saved style. |
| `gaps/01-wheel-thermal.png`, `gaps/02-wheel-goo.png`, `gaps/03-wheel-goo-after-restart.png`, `gaps/04-settings-goo.png` | Thermal start, Goo palette in Settings, pink/violet wheels, and the setting after a cold restart. |
| `gaps/09-html-opened.png`, `gaps/10-css-opened.png`, `gaps/ml-button.html`, `gaps/ml-button.css` | The exported block HTML and CSS opened, plus the actual files. |
| `gaps/12-pdf-imported.png`, `gaps/13-ai-imported.png`, `gaps/14-psd-rejected.png` | PDF and AI imported as flat page images; PSD rejected with the PSD-decoder reason. |
| `gaps/evidence.txt`, `gaps/style-sets.json`, `gaps/app-settings.json`, `gaps/board-state.json` | Device evidence for the saved set, applied second block, wheel setting and imported layers. |

## Phase 8 — named boards, board link, poster, motion restart

Each board has its own file under `files/boards/`; the index is beside them. The final three boards are `Link study`, `Launch board` and `Loop study`. `board-files.txt` is the actual `adb` output for the index and the three board files.

| Shot or file | What it shows |
|---|---|
| `phase8/board-list-final-three.png` | The final Boards sheet: `3 boards · each name is a file on this phone`, with `Link study`, `Launch board` (active, check mark) and `Loop study`. |
| `phase8/board-rename-dialog-before.png` | Rename dialog with the old name `Untitled board 2` in the field and `Save name` ready. The same flow renamed it to `Poster study` and later `Link study`. |
| `phase8/board-duplicate-final.png` | After Duplicate on `Link study`: four boards, with `Link study copy` at the top. |
| `phase8/board-delete-confirm-final.png` | Delete asks first: `Delete board?`, `Delete “Link study copy”? This cannot be undone.`, `Keep board` and `Delete`. |
| `phase8/board-delete-done-final.png` | After confirming Delete: the copy is gone, three boards remain, and `Launch board` is still active. |
| `phase8/share-board-link.png` | Share sheet with the real `motionlab://board#board=...` link and `Copy board link`; the tab says `SHARED COPY`, not `NOT NATIVE`. |
| `phase8/board-link-dialog.png` | Boards → Open board link with a pasted link ready for `Open`. |
| `phase8/board-link-opened.png` | The link opened as a new board (`Launch board (link)`) with the real 10 layers, 2 artboards and the copied motion. |
| `phase8/board-link-deeplink-opened.png` | A cold-start `motionlab://board#board=...` intent opened `Deep link board (link)` as a new board. |
| `phase8/poster-1080x1350.png` | The actual poster PNG: 1080×1350, dark `#0D0D0F` field, the board fitted and centred, and the `INK STUDIO` word mark with the orange dot. |
| `phase8/poster-share-sheet.png` | Android share sheet opened by `Share poster` for `launch-board-poster-1080x1350.png`. |
| `phase8/motion-before.png` | Motion sheet before the restart: the board had Loop on and 2.4 s selected. |
| `phase8/motion-set.png` | Motion sheet after choosing 4.0 s and switching Loop off, with the playhead at about 1.1 s. |
| `phase8/motion-after-restart.png` | Canvas after force-stop and relaunch: `PLAYHEAD 1.1s` is still on the timeline. |
| `phase8/motion-after-restart-settings.png` | Motion sheet after the restart: `4.0s` is still selected, `Loop timeline` is still off, and `EASING & KEYFRAMES (1.1s)` proves the playhead survived. |
| `phase8/board-files.txt` | On-device index and per-board names, save times, artboards, node counts and motion values. `Link study` holds `durationMs 4000`, `currentTimeMs 1060`, `loop false`. |

Round-trip checks:

- `BoardStoreTest` writes and reads a `BoardFile` and asserts the name, id, artboards and motion survive; it also checks the index keeps its active id.
- `BoardLinkTest` encodes a native board with a keyframed node and motion, decodes it, and checks the keyframe value and all motion fields; a second test opens a web-shaped `#board=` hash; a third rejects bad input.
- The emulator proof above shows the active board staying `Launch board` after deleting the inactive `Link study copy`. The earlier delete bug (writing the active snapshot under every remaining file and changing the active id) was fixed in `deleteBoard` before the final build.

Cloud sync is not built. The web `boardCloud.ts` needs Firebase Auth (anonymous plus Google popup/redirect), a Firestore project with security rules for `users/{uid}/boards/{boardId}` and the board index, network access and an account/session. It also skips Firebase when `inApp()` is true. A native build would need a Firebase Android app, a Google client id, Auth and Firestore rules; the phone cannot reuse the web session. The request says to stop at the server requirement, so there is no fake sync, no sign-in and no auto-pin.

## Phase 7 — shell tabs and save/export/share menu

The final APK shows 16 tabs. The 15 web tabs are in web order, with the native Blocks tab after Kits. The eight web tabs that were missing are Import, Colors, Styles, Export, Icons, Share, States and Settings. Export links to the existing Export sheet; the other seven are new panels in the same sheet. The More menu has Save project, Export, Share board and Share code, plus the existing Undo, Redo, Layers, Motion Studio, timeline and zoom entries.

| Shot | What it shows |
|---|---|
| `phase7/import.png` | Import hub: links to the native Images picker and the Plug-ins JSON/SVG importer. It does not claim PDF, AI or PSD. |
| `phase7/colors.png` | Colors panel: board palette, the selected node's ink/fill and links to Inspector and Kits. |
| `phase7/styles.png` | Styles panel: real board tokens, gradient, text steps from real layers, Copy tokens, Apply tokens and links to Kits/Inspector. Saved sets are stated as not native. |
| `phase7/export.png` | Export tab: the existing Export sheet with PNG, SVG, GSAP, Lottie and all-board ZIP. |
| `phase7/icons.png` | Icons tab: 205 marks, search field, category chips and real vector previews. |
| `phase7/share.png` | Share tab: Share PNG/SVG opens Export, Share GSAP/Lottie opens Motion, Copy board summary, and the hosted-link limitation. |
| `phase7/states.png` | States tab: real empty, saved, local/offline and import-error cards. It does not fake a cloud read. |
| `phase7/settings.png` | Settings tab: dark theme, grid mode, snap rules, smart guides, timeline pocket, shortcuts and the missing wheel-palette note. |
| `phase7/menu-portrait.png` | Portrait More menu on the final APK: Save project, Export, Share board, Share code, Layers (10), Motion Studio, Hide Timeline Pocket, Zoom to Fit / Selection. |
| `phase7/menu.png` | Landscape More menu with Save project, Export, Share board and Share code. |

Tap checks: Save project showed the `Project saved` announcement and rewrote `files/project.json`; Share board opened the SHARE header; Share code opened Motion. Tapping Arrow Right in Icons added a real orange path before the final tab shots, so the board has 10 nodes in them.

## Phase 8 — PNG, SVG and ZIP export

The Export sheet has the web labels `PNG`, `SVG`, `GSAP` and `Lottie`, plus the all-board ZIP. The active board was `My first board` (390×700, four nodes). PNG and SVG were exported at 2x with the board background on unless a row says otherwise. The motion code paths were not changed: GSAP and Lottie still come from `MotionEngine.exportGsapCode` and `exportLottieJson` and use `timeline.ts` / `animation.json`.

| Shot or file | What it shows |
|---|---|
| `phase8/export-sheet.png` | Export sheet: `PNG`, `SVG`, `GSAP`, `Lottie`; active board 390×700 with four nodes; `PNG SIZE` 1x/2x/3x; Background switch; `Export PNG`; `Export all boards as PNGs (2 files)`; all-board ZIP action. |
| `phase8/png-on-emulator.png` | The exported `my-first-board-390x700@2x.png` decoded and opened in the app's viewer: filename, `PNG · 31 KB`, orange kicker, cream card and grey blob. |
| `phase8/my-first-board-390x700@2x.png` | The actual 780×1400 RGBA file pulled from the app cache. Kicker pixel is `(235, 99, 27, 255)` = `#EB631B`; the white background is `(255, 255, 255, 255)`. |
| `phase8/share-sheet.png` | Android share sheet opened by `Export PNG`, with the image thumbnail and share targets. |
| `phase8/svg-on-emulator.png` | `my-first-board-board.svg` opened in the in-app WebView viewer. The whole board fits: orange `M Y   D E S I G N   S Y S T E M` kicker with its spaces, cream card, grey blob. |
| `phase8/svg-share.png` | Share sheet opened by `Export SVG` for `my-first-board-board.svg`. |
| `phase8/my-first-board-board.svg` | The actual SVG: `<text>` with `font-family`, `font-size`, `font-weight` and `xml:space="preserve"`; path for the blob; rectangle for the card and background. |
| `phase8/all-pngs-share.png` | `Export all boards as PNGs` shares `Sharing 2 images` for the two artboards. |
| `phase8/zip-share.png` | All-board ZIP share sheet: `Sharing 1 file`, `inkstudio-all-boards.zip`. |
| `phase8/zip-contents.txt` | ZIP entries and byte sizes. |
| `phase8/inkstudio-all-boards.zip` | The actual archive: one PNG and one SVG per artboard. |

ZIP contents at 2x:

```
my-first-board-390x700@2x.png   32615 bytes
iphone-393x852@2x.png           35691 bytes
my-first-board-board.svg         1845 bytes
iphone-board.svg                 9853 bytes
```

The iPhone SVG contains one base64 image URI and three `<text>` elements, so the image and text survive as real SVG content, not a bitmap wrapper.

Round-trip checks:

- `ExportRoundTripTest` parses the exported SVG DOM, reads the `transform` on the node group and applies `translate`/`rotate`/`scale` matrices. The result matches `VectorMath.localToWorld` at the node's top-left and bottom-right within 0.02 px.
- The same test checks the rect fill `#EB631B`, text family/size/weight/colour, preserved spaces, an image `data:image/png;base64,...` URI and ZIP entry order.
- PNG dimensions from the emulator: 390×700 at 1x, 780×1400 at 2x, 1170×2100 at 3x. A background-off export has `(0, 0, 0, 0)` in the corner; the background-on file has opaque white.
- The exported PNG kicker colour `(235, 99, 27)` matches the SVG `fill="#EB631B"` and the canvas.

## Phase 6 — timeline parity

The pocket now has the web timeline's core behaviour: a nine-tick ruler, a visible draggable playhead with a timecode, tap-to-seek and drag-to-scrub on the ruler, and one expandable track row per keyframed node. Each row shows the node name, its colour and its keyframe diamonds at their times; the selected node's diamonds also sit on the ruler. `Tracks N` opens the rows. Scrubbing stops playback and writes only `MotionState.currentTimeMs`; autosave now drops equal `ProjectSnapshot`s, so the scene file is untouched.

`First board` carries Split Rise plus Elastic Pop: Y 184→148 at 0–650 ms, opacity 0→1 at 0–480 ms, scale 0.4→1 at 0–750 ms and rotation −12°→0° at 0–850 ms. `Muted Pebble Blob` carries scale 0.97→1.05→0.97. Those are the two rows in the shots.

| Shot | What it shows |
|---|---|
| `phase6/tracks.png` | Tracks 2 expanded at 0.4 s. `Muted Pebble Blob` and the selected `First board` each have a lane, playhead and keyframe diamonds; `First board` shows five diamonds from 0.0 s to 0.9 s, and the ruler shows the selected node's diamonds too. |
| `phase6/playhead-mid.png` | After dragging the playhead from near the start to 1.2 s (the middle). Timecode, ruler needle and both lane needles all read 1.2 s, and the preview is at the end of `First board`'s scale/rotation intro. |
| `phase6/playhead-near-zero.png` | After dragging back to 0.1 s. The playhead and timecode are at the start and the `MY DESIGN SYSTEM` heading is gone from the preview (its opacity is near zero), while the other nodes stay put. |
| `phase6/ruler-tap.png` | A tap at 75% of the ruler seeks to 1.8 s. The playhead, both lane needles and the timecode all move there, and the heading is back at its final position. |

The saved scene did not change: `project.json` SHA-256 was `0ec0eef584834838606f607be0f483276cbbb9a8115ab70d074ae54ccdeaa248` before the ruler tap, after the tap, after the drag and after the drag back. `TimelineMathTest` adds five unit tests for the fraction/time round-trip, clamping, beat snap, animated-node filtering and timecode format.

## Phase 5 — real block rendering

Every one of the 584 catalogue ids now maps to a native family renderer. The 11 families and their counts are TEXT 120, CONTROL 77, NAVIGATION 40, DATA 39, FORM 48, OVERLAY 20, SECTION 80, MEDIA 124, AGENT 30, TIMELINE 1 and NOT_FOUND 5. `BlockFamilyTest` loads the catalogue asset, asserts 584/584 have a non-UNKNOWN family and checks these exact counts.

The board shots drop one sample per family on the active iPhone board. The carried card is deleted after each shot, so the board stays clean. The canvas is zoomed to fit both frames, so the cards are small; each shot is the real family renderer, not the generic fallback.

| Shot | Family | Sample |
|---|---|---|
| `phase5/control.png` | CONTROL | Heat map (`bencho-heat-word`) |
| `phase5/text.png` | TEXT | Split Text (`reactbits-split-text`) |
| `phase5/navigation.png` | NAVIGATION | Sidebar Collapsible Sections (`blocksso-sidebar-01`) |
| `phase5/data.png` | DATA | Table with Accordion (`blocksso-table-01`) |
| `phase5/form.png` | FORM | Login with Email and Google (`blocksso-login-01`) |
| `phase5/overlay.png` | OVERLAY | Dialog Confirmation (`blocksso-dialog-01`) |
| `phase5/section.png` | SECTION | Add to Cart (`beui-add-to-cart`) |
| `phase5/media.png` | MEDIA | Bell Sound (`beui-bell-sound`) |
| `phase5/agent.png` | AGENT | Agent Activity (`beui-agent-activity`) |
| `phase5/timeline.png` | TIMELINE | Timeline (`beui-timeline`) |
| `phase5/not-found.png` | NOT_FOUND | 404 / Not Found Glitch (`beui-not-found-glitch`) |
| `phase5/blocks-top.png`, `blocks-mid.png`, `blocks-end.png` | Blocks tab | The 584-item list at the top, in the React Bits text rows, and at the last Bencho rows. The search field reports `Search 584 Catalogue blocks...` in all three. |

`BlocksQuickTabContent` used to cap the list at 40 rows with `take(40)`; that cap is gone, so the sheet scrolls the full 584 records. Icons come from the 205-mark `assets/web_icons.json` web set through `WebIcons.vector`; the family cards use `BlockIconBadge` to show the selected mark. The screenshots show the marks at canvas scale, not as a separate icon sheet.

## Phase 4 — import fixes

| Shot | What it shows |
|---|---|
| `phase4-svg-file.png` | An SVG picked with the file picker from Downloads. The three paths are separate nodes, centred on the iPhone board and selected. |
| `phase4-svg-layers.png` | Layers (3): SVG Path, SVG Path and SVG Rect, each with its own thumbnail. |
| `phase4-image-placed.png` | The photo placed below the SVG paths before the resize. |
| `phase4-image-resized.png` | Photo Layer selected with its corner resize handles and rotation stalk visible above the image. The top-left handle was dragged to enlarge it. |
| `phase4-image-restart.png` | After force-stop and relaunch, the resized image and the SVG paths are still on the iPhone board. The photo is a local copy in app storage and the project was reloaded from `project.json`. |
| `phase4-svg-error.png` | Choosing `not-svg.svg` from Downloads shows "That file is not a valid SVG." |

Fixtures: `proof/fixtures/phase4-vector.svg`, `proof/fixtures/phase4-poster.png`, `proof/fixtures/not-svg.svg`.

## Phase 3 — layers

| Shot | What it shows |
|---|---|
| `phase3-reorder-before.png` | Layers (2) in the old order: Star above Rectangle, with the star in front on the canvas. |
| `phase3-reorder-after.png` | The Star grip was dragged below Rectangle. The list order and the canvas stack both changed: Rectangle now covers the star's overlap. |
| `phase3-hidden.png` / `phase3-shown.png` | The eye on Star hides it, then shows it again. The row icon and the canvas change. |
| `phase3-locked.png` | Rectangle locked: the lock is closed and its drag grip is dimmed. |
| `phase3-locked-drag.png` | After a canvas drag on the locked rectangle, it stays in place. |
| `phase3-group-expanded.png` | Rectangle and Star grouped as Group 1, with both children indented under the group row. |
| `phase3-group-collapsed.png` | The same group collapsed: only the Group 1 row remains. |
| `phase3-search.png` | Search text filters the list to Group 1 and Star; Rectangle is gone. |
| `phase3-menu.png` | The long-press menu: Rename, Duplicate, Opacity…, Blend mode…, Hide, Lock, Delete. |
| `phase3-duplicate.png` | Star Copy added at the top; the header shows 3 layers and 1 selected. |
| `phase3-deleted.png` | Star Copy deleted; the list is back to Group 1 with its two children. |
| `phase3-rename.png` | Rectangle renamed in place to Card Back. |
| `phase3-per-layer.png` | Card Back at 61% opacity and Multiply blend; Star stays at 100% Normal. |

The search shot includes a floating system accessibility overlay from the emulator; the search field, the Group 1 row and the filtered Star row are still visible.

## Phase 2 — vector parity

| Shot | What it shows |
|---|---|
| `phase2-shapes.png` | Every drawing tool on one Desktop (1440×900) board: rectangle, ellipse, line, polygon, star, blob, card, text and a closed pen path. The polygon is selected, so its gold sides handle is visible. |
| `phase2-polygon-sides.png` | The gold polygon sides handle dragged on the canvas. The polygon changed from a 6-sided hexagon to a 3-sided triangle, still selected with its rotation and sides handles. |
| `phase2-rotate.png` | A rectangle turned with the rotation stalk and handle; the selection chrome follows the new angle. |
| `phase2-boolean-union.png` | Union: two overlapping rectangles become one L-shaped path. |
| `phase2-boolean-subtract.png` | Subtract: the overlap is cut out of the first rectangle. The union result is still visible above it. |
| `phase2-boolean-intersect.png` | Intersect: only the small shared rectangle remains. Union and Subtract are still above. |
| `phase2-boolean-exclude.png` | Exclude: only the non-overlapping ring remains. All four boolean results are visible together. |
| `phase2-snap.png` | Inspector → Canvas Grid & Snapping: grid mode Dots, Snap to Grid (8pt) ON, Snap to Pixel ON, Smart Guides & Spacing ON. |

The boolean pairs were selected with a marquee and each operation ran from the Shapes sheet. The proofs were taken after closing the sheet, except `phase2-snap.png`, which stays open to show the switches.

## Phase 1 proof

| Shot | What it shows |
|---|---|
| `phase0-boot.png` | Phase 0: the APK opens on the emulator. |
| `phase1-sheet.png` | Artboards sheet: My first board (390×700, PHONE, `#phone #board`), all four group headings, `ADD ARTBOARD · 12 PRESETS`, and the Phone/Tablet/Desktop rows. |
| `phase1-add-ipad.png` | After add: two boards, iPad active (820×1180, TABLET, `#tablet #ipad`), the board list keeps its tags. |
| `phase1-three-boards.png` | Canvas: three frames side by side — My first board 390×700, iPad 820×1180, Desktop 1440×900 (active, orange frame). |
| `phase1-clip.png` | Content clipping: a rectangle drawn across the Desktop frame's left edge. Its selection bounds start left of the frame, but its fill is cut exactly at the frame. The rectangle belongs to the active Desktop board. |
| `phase1-deleted.png` | Delete Desktop: the sheet lists 2 boards, iPad becomes active, and the Desktop frame and its rectangle are gone from the canvas. |
| `phase1-undo.png` | Undo (top-bar menu): 3 boards are back, Desktop active, with its group and `#desktop #web` tags. |
| `phase1-undo-canvas.png` | The restored Desktop frame and the clipped rectangle are back on the canvas, so undo restored the artboard and its content. |
| `phase1-presets.png` | Canvas & Print row scrolled to the end: Poster, Story, Feed post, A4 print, Banner. Together with `phase1-sheet.png` it shows all six Canvas & Print presets. |

## Preset list (12 in 4 groups)

- **Phone:** My first board 390×700, iPhone 393×852, Flip 412×915.
- **Tablet:** iPad 820×1180.
- **Desktop:** Laptop 1280×800, Desktop 1440×900.
- **Canvas & Print:** Square 512×512, Poster 1080×1080, Story 1080×1920, Feed post 1080×1350, A4 print 595×842, Banner 1500×500.

The rules are also checked without the UI in `app/src/test/java/com/example/inkstudio/ArtboardSceneTest.kt`: 12/4 preset counts, tags, add-to-the-right with unique names, delete refuses the last board, every node gets an owner, fit bounds, and frame intersection. The Phase 2 maths is checked in `VectorMathTest.kt`: insert anchor, toggle smooth/corner, normalize the node box, local-to-world with scale and rotation, grid snap, pixel snap, and the artboard centre guide. The Phase 3 layer tree is checked in `LayerTreeTest.kt`: top-first order, group indentation, collapse, nested groups, search, reorder, whole-group nesting, ungroup and pruning.
