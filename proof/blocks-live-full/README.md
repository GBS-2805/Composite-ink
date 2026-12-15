# Blocks live proof — gaps fixed (Dec 15, 2026)

APK: debug build from `ink-native` (`app/build/outputs/apk/debug/app-debug.apk`), installed on `emulator-5554` (1032×2236 @ 420 dpi = 393×852 dp).

Each numbered PNG at the top of this folder is a full, uncropped pair (794×878): **web left (393×852)** and **installed APK right (393×852)**, separated by an 8 px dark gutter with a 26 px label bar. The right side is the full native frame scaled uniformly from 1032×2236 to 393×852; the unscaled native capture is kept in `native/` at 1032×2236, and the web half is kept at 393×852 in `web/`.

- Web halves for `01`–`03` are fresh 393×852 captures of the web React preview page (`/block-preview.html?id=<block>&w=420`, the same page the WebView loads) fitted to 393 px wide on the studio's dark backdrop.
- Web halves for `04`–`11` are fresh 393×852 captures of the web Studio app.
- Native halves are fresh real-tap captures on the installed APK. No previous-turn screenshots are reused.
- `archive/` keeps the earlier-turn composites and README for reference. `counts.txt` is the output of `python3 ink-native/scripts/verify_counts.py`.

## Counts (command output, `counts.txt`)

`python3 ink-native/scripts/verify_counts.py`

| Source | Web | App | Status |
|---|---:|---:|---|
| Motion Lab | 584 | 584 | ok |
| beUI | 136 | 136 | ok |
| blocks.so | 81 | 81 | ok |
| Reactbits | 16 | 16 | ok |
| Bencho | 260 | 260 | ok |
| **total** | **584** | **584** | **ok** |

- Preview JPGs in `app/src/main/assets/kits_previews/`: **587**
- Icons in `web_icons.json`: **205**
- `ARTBOARD_PRESETS`: **12**
- Result: **PASS** (no source has app < web).

## Pairs

1. `01_bencho_voice_note.png` — Bencho **Voice note**: the pill, mic and "Hold to record" text render in the WebView; height measured at 201 CSS px (no blank pill, no white strip).
2. `02_bencho_generate.png` — Bencho **Generate**: dynamic height remeasure (375 CSS px) shows the full card including the lower rounded panel; nothing clipped at the bottom.
3. `03_reactbits_split_text.png` — Reactbits **Split text**: 520 CSS page in the 420 card scales to full width; the bar is complete with no bottom-edge clipping and no white strip at the right.
4. `04_trash2_icon_slot.png` — **Trash 2 icon slot**: native `SWAP ICON` grid (right) shows the Trash vector in the slot that used to fall back to "Tr". The fresh web half (left) is the scrolled web Inspector; the preview host returned 403 for the web iframe atom agent (`/ink-studio/ink-atom-agent.js`), so a fresh web icon-grid capture was not possible here. The web source one-line fix (`'Trash 2'` → `'Trash'` in `src/ink/components/StudioSheet.tsx`) is in the workspace.
5. `05_inspector_100pct.png` — **Inspector**: fresh web Layer inspector and fresh native Layer inspector, both clean, opacity at **100%** (no accidental swipe).
6. `06_kits_panel_drop_on_board.png` — **Kits card tap flow (panel)**: tapping the Bencho Voice note card opens the detail panel with the title, description, `bencho.dev` preview, info rows and **Drop on board**; it does not drop on the first tap.
7. `07_kits_after_drop.png` — **Kits card tap flow (drop)**: after tapping **Drop on board**, the block lands on the board and renders.
8. `08_sheet_top_position.png` — **Status bar**: the sheet starts at y=0 on both sides; the Android status bar no longer pushes sheet content down. Native hides the status bars while the Phase 2 sheet is open and removes the sheet's `statusBarsPadding`.
9. `09_separate_before.png` — **Separate (before)**: whole AI Sidebar block selected on the board (web shows its Ungroup bubble; native shows the selected 420 card).
10. `10_separate_after.png` — **Separate (after)**: Separate really splits the block into its atoms. Each piece is a clone of the same web block page clipped to its atom rect (web `Ungroup` / native sheet-header `Separate`, then close the sheet).
11. `11_separate_moved.png` — **Separate (pieces moved)**: the paragraph piece is dragged away; other pieces stay in place, showing independent parts on the board.

Native Separate path: select block → open sheet (Kits/Inspector) → tap **Separate** in the top tab row → close the sheet → drag a piece.

## Fixed in this commit

- **Bencho Voice note / Generate / Split text**: removed the WebView reload loop (`liveKey` no longer includes node bounds), scaled 520 CSS into the 420 card with `requiredSize` (no artboard constraint clipping), removed artboard clipping, measured natural height without `scrollHeight` feedback, added ResizeObserver / MutationObserver / font-load remeasure so heights settle (Voice note 201, Generate 375, Split text 70 CSS px). No white strip at the right.
- **Trash 2**: native `POPULAR_ICONS` now uses `"Trash"` (the existing vector key in `web_icons.json`) instead of the missing `"Trash 2"` label; web source uses the same `"Trash"` label.
- **Inspector**: fresh clean pair at 100% opacity.
- **Status bar**: sheet top matches the web at y=0 (status bars hidden while sheet open; `.statusBarsPadding()` removed from the sheet); Kits detail panel header sits at the top.
- **Separate**: new `PieceClip` model and `separateBlock()` in `StudioViewModel`; clones the source block per atom with `pieceClip`, renders each clone through `ScaledPieceContainer` in a live WebView, hides Separate on pieces; pieces drag independently.
- **Kits card tap flow**: every native Kits card opens the detail panel first (`kit_detail_panel`, back, preview, info, sticky `kit_detail_drop` "Drop on board"); `onDrop` runs only from "Drop on board", which closes the sheet.
- **Counts**: `ink-native/scripts/verify_counts.py` reads app assets and web catalogue side by side and prints the table above plus preview/icon/preset counts; exits non-zero on app < web.
- Removed the temporary `BlockDbg` geometry logging.

## What still does not match

- **Trash 2 web grid**: fresh web icon-grid half could not be captured on the preview host (403 for `/ink-studio/ink-atom-agent.js`), so `04` shows the scrolled web Inspector instead. Native shows the Trash vector in the `SWAP ICON` grid; the web label fix is applied locally in `src/ink/components/StudioSheet.tsx`.
- **Reactbits Split text bundled build**: native's bundled React preview build displays the Split Text bar with its demo subtitle ("Scroll sideways to see the whole block…"), while the current web dev `/block-preview.html?id=reactbits-split-text&w=420` renders the single-line "Split Text" bar. Height/clipping/white-strip issues are fixed; content wording differs because the native web bundle was built from an earlier web snapshot. The web bundle was not rebuilt this turn.
- **Kits card flow scope**: native now opens the detail panel on first tap for every Kits card (Motion Lab, Bencho, Reactbits, Blocks.so, beUI), while the web still drops Motion Lab catalogue cards and Reactbits/beUI/blocks.so shelf cards on first tap; web opens the detail panel for Bencho shelf cards. Proof `06` uses Bencho Voice note, where both match.
- **Native white wrapper corners**: the node wrapper is white (`Color.White`, matching web LKLayer) and clipped to the node radius; with the block's own rounded corners it leaves tiny white slivers at the card's outer corners on a dark board.
- **Native vs web zoom/size**: native drops 420 world at 83% drop zoom (348 dp wide on a 393 dp screen); web preview pages were fitted to 393 px for the proof pair, so the web block appears slightly larger than the native card in `01`–`03`.
- **Web Inspector atom selection**: on the preview host the web iframe atom agent is unavailable, so web Inspector shows the body piece (`body · box`) in `05`; native shows the icon button atom (`button · icon`). Both are clean at 100% opacity.
- **Kits detail preview image**: native detail panel preview JPG for Voice note shows a white top / dark bottom in the panel (`06`), while the web detail preview is the full cream card. The panel structure and Drop button match.
- **Separate sheet position**: native Separate is in the sheet header (as designed), so it required opening the sheet and closing it again before the pieces are visible; web has the on-board Ungroup bubble. The before/after/moved pairs show both boards with pieces.
