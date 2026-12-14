# Plan status

## Phase 0 — clone and map, APK opens — DONE

- **Done:** cloned `Composite-ink` (`23d97eb`) into `ink-native/`; wrote `FILE-MAP.md`; built the debug APK; installed and opened it on an Android 35 emulator.
- **Checked:** `./gradlew assembleDebug` exit 0; `adb install` said `Success`; `MainActivity` is `topResumedActivity`; boot shot at `proof/phase0-boot.png`.
- **Left:** Phase 1 (artboards and scene ownership).

## Phase 1 — artboards and scene ownership — DONE

- **Done:** 12 presets in 4 groups, each with a group and tags; `artboardId` on every node; add places a board to the right; delete removes the board and its layers and refuses the last board; active-board switching; every artboard is drawn and each board's shapes and image/component overlays are clipped to its frame; undo and redo snapshots hold the whole artboard list; an Artboards sheet lists boards, adds presets, deletes and fits all; Undo/Redo added to the top-bar menu.
- **Checked:** `./gradlew assembleDebug testDebugUnitTest` exit 0; 7/7 unit tests (12 presets/4 groups, tags, add/delete rules, node ownership, fit bounds, clipping); emulator flow with 3 boards (My first board 390×700, iPad 820×1180, Desktop 1440×900) and their tags; a rectangle clipped at the Desktop frame; delete Desktop → 2 boards; Undo → 3 boards and the clipped rectangle return. Shots and the evidence table are in `proof/`. The app stayed up through the flow (no fatal exceptions).
- **Left:** Phase 2 (not started).
