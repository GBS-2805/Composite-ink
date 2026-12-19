# Emulator check — repeatable real-input run

Tool: `tools/emulator_check.py` (real `adb input tap`, `swipe` and `text` on the
installed debug APK; no test hooks).

Latest run: 2026-12-18 on `emulator-5554` (AVD `apk`, 1080 x 2400, Android 16),
debug APK md5 `3e889197dfadfa45ec47a0bed32cd24b`. Commands:

```
python3 tools/emulator_check.py --serial emulator-5554 --out-dir proof/emulator-check
python3 tools/emulator_check.py --serial emulator-5554 --out-dir proof/emulator-check --only-flow flow_drop_paths
```

Result: **ALL PASS**. Flows 1-3 passed in the full run and Flow 4 passed in the
`--only-flow flow_drop_paths` run on the same APK. The active board is backed
up at the start and restored in a `finally` block at the end (the board content
stayed identical; the app rewrote only derived `pieceIds` on launch).

## What the script checks

1. **Swipeable list — drag and Undo.** Swipe the unselected block: board JSON
   x/y move (15,20 -> 40,40); More > Undo restores x=15 y=20
   (`01-launch.png` ... `03-after-undo.png`).
2. **ATOMS pill on a top-of-artboard block.** ATOMS text is `[946,495,1025,523]`:
   inside the screen, no overlap with the CANVAS / + chips, above the block
   WebView (top 597), and its tap enters ATOMS mode (`04-selected.png`,
   `05-atoms-mode.png`).
3. **Swipeable list icon atom (hidden-atom fix).** A tap on the visible mail
   icon opens Inspector > Block piece > SWAP ICON. Tapping Star saves
   `p4.icon = "Star"` in `atomEdits`, replaces the row icon in the DOM, and
   survives a force-stop and restart in both DOM and board JSON
   (`06-icon-inspector.png`, `07-icon-star-applied.png`, `11-after-restart.png`).
4. **Inline text edit.** Tap the heading atom: HUD "Edit block text" top 631 is
   below CANVAS bottom 527, so the tag row does not cover it. Append " 2" and
   tap Done; `atomEdits` text becomes `"Priority queue 2"`, DOM heading changes,
   and both edits persist after restart (`09-text-hud.png`, `10-text-done.png`).
5. **AI Sidebar icon atom.** Toggle-sidebar icon atom opens the piece card; SWAP
   ICON Heart saves `Heart` and changes the button icon in the DOM
   (`13-ai-sidebar-icon-inspector.png`, `14-ai-sidebar-heart-applied.png`,
   `15-ai-sidebar-after-close.png`).
6. **ATOMS pill cases.** Rotated -45 (y=60), right-edge (x=300) and right-fit
   (x=200, w=190, h=173) blocks: pill text `[946,495,1025,523]` (tag row right
   edge) stays inside the screen and clear of the chips; for the unrotated
   cases it is above the WebView; every pill tap enters ATOMS mode
   (`16-pill-*-selected.png`, `17-pill-*-tapped.png`).
7. **Every block drop is a live HTML node (Flow 4, `flow_drop_paths`).** On an
   empty 390 x 560 board, Explore opens Kits, search "Button" and tap the
   Button card. The saved node is `htmlBlockId=beui-button-base` with
   `blockStyle=None`; it has no standalone page and loads the shared bundled
   React preview page. In ATOMS mode a real tap on the Button atom opens the
   "Edit block text" HUD; appending " 2" saves `atomEdits.p1.text="Button 2"`
   and the DOM button reads "Button 2" (`18-drop-kits-button.png` ...
   `20-drop-kits-button-edited.png`). Then More > Bench > "Drop on board" adds
   `htmlBlockId=bencho-heat-word`, `blockStyle=None`, no `STATIC - NOT LIVE`
   badge, ATOMS pill visible, and the live page measures its own height
   (640 -> 173 dp) (`21-bench-drop-button.png`, `22-bench-dropped-live.png`).
   The changed `dropCatalogueItemOnCanvas` path is also covered by the unit
   test `DropRoutingTest` (Catalogue drop and Bench promote both create a
   live HTML node; `HtmlBlockCatalogueTest` proves all 584 catalogue items
   resolve to a live HTML record).
8. **Wheel panels and tools (Flow 5, `flow_wheel_panels`).** Tapping the
   visible ASSETS wheel orbs opens the Shapes ("ASSETS / SHAPES"), Kits
   ("ASSETS / BLOCK KITS") and Images ("LIBRARY / ALL MEDIA") sheets.
   On the TOOLS wheel, double-tap Select switches to Direct Select and back,
   and a tap on Pen Tool selects it and snaps the wheel. See the 2026-12-19
   run in `proof/emulator-setup-2026-12-19/`.

## Limits of this script

- Color and font edits are not in this script. They were checked by hand on the
  previous build (text color `#FF6A2B`, weight 700, Mono font, persisted after
  restart).
- The script assumes a portrait phone whose board-header More dots sit at
  `(0.905 * width, 0.185 * width)`; the board-header glyph buttons have no
  accessibility label, so the script taps that position.
- The 584 catalogue items split into 217 with their own standalone page and
  367 on the shared bundled React preview page (`web/block-preview.html`);
  `tools/block_check.py --catalogue shared` sweeps those 367. The 220 standalone
  files include 3 page ids that are not in the 584 item list.
- Flows 1-3 and Flow 4 were run in separate invocations on the same APK; a
  single combined re-run of all four flows was not made after the Flow 4 probe
  fix.

## Fixes covered by this run

- **ATOMS pill over the heading.** When the tag-row guard would push the pill
  onto a block at the top of the artboard, `atomsPillPlacement()` now puts the
  pill on the tag-row line at the right canvas edge, above the block and clear
  of the CANVAS/+ chips. Gesture hit box uses the same placement.
- **Hidden swipe buttons winning the atom tap.** `collectBlockAtoms` in
  `assets/blocks/blockAtoms.js` now skips elements covered by other content at
  all three sample points (the Done/Pin/Later/Trash buttons behind each
  swipeable row). The visible row icons (mail, file, user, flag) become icon
  atoms; tapping mail opens its icon piece card.
