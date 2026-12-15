# Blocks live proof — round 3 (Dec 15, 2026)

APK: debug build from `ink-native` (`app/build/outputs/apk/debug/app-debug.apk`), installed on `emulator-5554` (1032×2236 @ 420 dpi = 393×852 dp). `./gradlew assembleDebug testDebugUnitTest --no-daemon` passed.

Every numbered PNG at the top of this folder is a full, uncropped pair (794×878): **web left (393×852)** and **installed APK right (393×852)**, separated by an 8 px dark gutter with a 26 px label bar. The unscaled native capture is kept in `native/nXX_*.png` at 1032×2236; the web half is kept at 393×852 in `web/wXX_*.png`. The previous round's pairs, web/native captures and README are in `archive/round2/`.

## Same-seed rule for every pair

All 11 pairs were re-shot from cleared app/browser storage on the same seed: **My first board** (390×700, dark theme, the 4 template nodes: System Kicker, First board, Weekly report, Muted Pebble Blob). Both sides are at **83% zoom** (web loaded at 393×741 so its fit zoom is 0.83; native drop zoom is 0.83). Web is the real mobile Studio (`/studio`, 393×852); `01`–`03` are no longer block-preview pages. Old web `10`/`11` were on "Untitled board"; they are now on My first board with the same nodes and pieces as native.

| # | Pair | Block and state on both halves | Node geometry (world) |
|---|---|---|---|
| 01 | `01_bencho_voice_note.png` | Voice note dropped, sheet closed, unselected | X 0 · Y 225 · W 300 · H 156 |
| 02 | `02_bencho_generate.png` | Generate dropped, sheet closed, unselected | X 14 · Y 138 · W 270 · H 330 |
| 03 | `03_reactbits_split_text.png` | Split text dropped, sheet closed, unselected | X 67 · Y 272 · W 164 · H 63 |
| 04 | `04_trash2_icon_slot.png` | AI Sidebar, icon atom selected (`button · icon`), Layer inspector scrolled to SWAP ICON | X 210 · Y 431 · W 420 · H 640 |
| 05 | `05_inspector_100pct.png` | Same state as 04, Layer inspector showing mini card, POSITION & SIZE and SWAP ICON; opacity 100% | X 210 · Y 431 · W 420 · H 640 |
| 06 | `06_kits_panel_drop_on_board.png` | Fresh board, Kits → Bencho → Voice note card → detail panel (no drop) | — |
| 07 | `07_kits_after_drop.png` | Voice note dropped from the detail panel, selected, sheet closed | X 0 · Y 225 · W 300 · H 156 |
| 08 | `08_sheet_top_position.png` | Fresh board, Kits sheet open on Reactbits, top edge at y=0 | — |
| 09 | `09_separate_before.png` | AI Sidebar selected, sheet closed, before Separate | X 210 · Y 100 · W 420 · H 640 |
| 10 | `10_separate_after.png` | Same state after Separate/Ungroup: 11 pieces, original gone, no selection | pieces stay in place |
| 11 | `11_separate_moved.png` | Piece `a0` (icon button) dragged to the lower-left below Weekly report; the other 10 pieces stayed put and the moved piece is selected | a0 ≈ X 106 · Y 516 |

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

- Preview JPGs in `app/src/main/assets/kits_previews/`: **584** (was 587).
- Removed the 3 extra, unreferenced previews: `beui-action-swap.jpg`, `beui-number.jpg`, `beui-text-animation.jpg`. No catalogue entry uses them.
- Icons in `web_icons.json`: **205**; `ARTBOARD_PRESETS`: **12**.
- Result: **PASS**.

## Fixed in this round

### 1. Block detail panel (pair 06)

- `KitsBlockDetailScreen` in `HtmlBlockCatalogueTab.kt` now **replaces the whole Kits sheet** (sheet header, tabs and grid are gone while detail is open; back/X returns to the sheet).
- The preview is no longer a white/gradient JPG. `BlockDetailPreview` loads the block's own bundled web page in a read-only transparent WebView; `BENCHO_DETAIL_PREVIEW_JS` moves the real `.vn-frame` Voice note card onto the light bench and fits it. The beige Voice note card, white pill, mic and "Hold to record" are rendered by the block's own code.
- **PROPS** comes from `app/src/main/assets/bencho_settings.json` (generated from web `BENCHO_SETTINGS`) and shows the real rows for Voice note: **BARS, GAIN, BOUNCE, CORNER RADIUS** — all `auto`. (The request named BASE/GAP/RADIUS/CORNER RADIUS, but the web spec and pair-06 screenshot use BARS/GAIN/BOUNCE/CORNER RADIUS, so the real web values are shown.)
- **CODE — MIT · 1 FILE** shows the block's real source/export name (`VoiceNote`, import + CSS + demo) from `bencho_settings.json`; **Copy code** copies it to the clipboard and sits beside **Drop on board**.
- **Drop on board** uses the web cream button with ink text (no blue), and **Copy code** uses the web dark/outlined button.

### 2. Inspector (pairs 04, 05)

- Mini block card: web overlapping-cards code icon, layer name, `CARD · 1 ITEM` row and `100%` badge.
- **POSITION & SIZE** grid is visible under the mini card with editable X, Y, WIDTH, HEIGHT, ROTATION, RADIUS boxes. In pair 05 both halves show **X 210, Y 431, W 420, H 640**.
- **SWAP ICON** is now its own card directly after the mini card + POSITION & SIZE grid, with the 2×8 grid (16 vectors) and the real Trash vector in slot 2 of row 2. The rest of the inspector details and the Block piece controls follow in the same scroll, so nothing is cut off below the fold.
- Order note: web DOM puts the Block piece controls + SWAP ICON before the mini card/POSITION & SIZE; native uses the order requested for this round (mini card → POSITION & SIZE → SWAP ICON → rest). Both sides are captured in the same selected-layer/icon-atom state and show the same sections and values.

### 3. Separate (pairs 09–11)

- `CanvasRenderer` no longer draws the source block's cached preview/white/stroke under nodes that have `pieceClip`. Each piece is drawn once by its own clipped live WebView; the original HTML block node is removed by `separateBlock()`.
- With the block at X 210, Y 100, pieces occupy only the right side of the board. Weekly report is untouched and there is no doubled "WORKSPACE / Agent workspace".
- Dragging piece `a0` moves only `a0` (to the lower-left below Weekly report); the other 10 pieces stay in place. Web (`Ungroup`) and native sheet-header `Separate` produce the same 11 pieces from the same block.

### 4. Same-state proof

- All 11 pairs were re-shot; the old web halves of `07`–`11` were desktop-width captures on different boards (including "Untitled board" in `10`), and `01`–`03` were fitted block-preview pages. Those are archived in `archive/round2/`.
- Web icon atom selection now works on the preview host, so `04`/`05` show the real web SWAP ICON grid instead of the old 403 fallback.
- Web 08 now opens Reactbits on the same fresh board as native; both sheets start at y=0.

## What matches now

- **06 detail panel**: full-screen detail replaces the Kits grid; beige live Voice note preview (white pill + mic + "Hold to record"); four real PROPS rows; CODE with real source; cream Drop on board + dark Copy code beside it; same board behind and same Voice note entry.
- **04 / 05 Inspector**: code-icon mini card, name, `CARD · 1 ITEM`, `100%`; POSITION & SIZE boxes with X 210 / Y 431 / W 420 / H 640 on both; SWAP ICON 2×8 grid with a real Trash vector on both; all inside the scroll.
- **08 sheet top**: both Kits Reactbits sheets start at y=0; same brand pills, category chips and card list.
- **09 / 10 / 11 Separate**: same board, same AI Sidebar at X 210 Y 100, same selected state before; after Separate the original render is gone on both, the 11 pieces draw once in place, Weekly report is clean, and moving the icon piece moves only that piece.
- **01 / 02 / 03 / 07 node state**: same board, same block, same X/Y/W/H and same selected/unselected state on both halves (07 selected after drop; 01–03 unselected).
- **Counts**: 584/584 entries, 584 preview JPGs, PASS.

## What still does not match

- **01 / 07 Voice note pixels**: native's bundled Bencho page renders the dark-theme variant (dark card with dark pill and pink "Hold to record"); web `/studio` mobile renders the white pill with no card. Node geometry is identical (0,225,300,156), but the block's theme styling differs. This comes from the bundled block page vs web page, not the panel/Inspector/Separate fixes.
- **02 Generate pixels**: native shows a dark card with a small dark Generate button; web shows a large white card with a "Generate" pill (and the web preview was at its 99% loading animation). Same node geometry (14,138,270,330), different bundled styling/state.
- **03 Split text pixels**: native's older bundled React preview shows the "Split Text" demo bar with a white strip; web shows the faint "Ink Studio" text at the same node geometry (67,272,164,63). This is the previously noted bundle-snapshot mismatch; the web bundle was not rebuilt.
- **05 Inspector ordering**: web shows Block piece (motion/text/fill/opacity + SWAP ICON) above the mini card/POSITION & SIZE; native follows the requested order (mini card/POSITION & SIZE → SWAP ICON → remaining details → Block piece). Both show the same sections and values, but the vertical order differs and the web half has to scroll further to bring both into view.
- **06 detail chrome**: the web detail panel keeps the sheet tab strip (Import / Board / Shapes … Export) above the detail content, while native replaces the whole sheet including tabs as requested. Web also prints the component name with a space (`import { Voice note } …`) while native prints the real export identifier `VoiceNote` from the block source.
- **Platform chrome**: web shows the Motion Lab global bar and pink bottom gradients; native shows the Android status bar, custom board header and rainbow corner orbs. Native sheets are 393×852 full-screen with hidden status bars; web keeps the browser scrollbar/global chrome.
- **Split text faint web render**: web `Split text` on the dark board is very low contrast (faint gray text); native shows a visible bar. Same block/state, different bundled build.
- No release build was produced this turn; only the debug APK was built, installed and captured.
