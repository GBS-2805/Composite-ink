# Phase 1 proof

Device: Pixel 7 emulator, Android 15 (API 35), 1080×2400, app `com.aistudio.inkstudio.mlabkx`.
Build: `./gradlew assembleDebug testDebugUnitTest` — exit 0, 7 tests, 0 failures.
All shots are from the installed debug APK, driven by `adb`.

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

The rules are also checked without the UI in `app/src/test/java/com/example/inkstudio/ArtboardSceneTest.kt`: 12/4 preset counts, tags, add-to-the-right with unique names, delete refuses the last board, every node gets an owner, fit bounds, and frame intersection.
