# Full web catalogue proof (Dec 15, 2026)

APK: `app/build/outputs/apk/debug/app-debug.apk` (76 MB, debug, installed on emulator-5554).
All pairs are 393×852: web left, installed APK right (native captures are 1032×2236 @ 420 dpi, resized to 393×852).

## Counts (bundled assets verified)

- Catalogue total: **584** (`catalogue_items.json`): beUI 237, Reactbits 223, blocks.so 81, Bencho 43.
- Web Kits loaders: Motion Lab 584; beUI 136 (Components 58, Blocks 25, Charts 17, Agents 14, Micro 22); blocks.so 81; Reactbits 16; Bencho shelf 260.
- Bundled previews: 584 real JPGs (`kits_previews/`), 584 real source copies (`web_sources/`).
- Standalone HTML pages: 220 (136 beUI + 81 blocks.so + shared); shared React build renders the other 364 entries and Bencho.
- Icons: **205** (`web_icons.json`). Artboard presets: **12** (`KitsRepository.ARTBOARD_PRESETS`).

## Pairs

1. `01_kits_motionlab.png` – source pills, 584/584, search, brand + family counts, 2-column real previews.
2. `02_kits_bencho.png` – Inputs 19 / Feedback 9 / Navigation 8 / Ambient 224, 260 Bencho tagline, real previews.
3. `03_kits_reactbits.png` – Text effects 8 / Backgrounds 6 / Feedback 2, 16 tagline, real previews.
4. `04_kits_blocksso.png` – category pills, 81 tagline, real previews.
5. `05_kits_beui.png` – Components 58 / Blocks 25 / Charts 17 / Agents 14 / Micro 22, no extra All pill (web order), real previews.
6. `06_drop_motionlab_tabs.png` – Tabs dropped at X -15, Y 65, W 420, H 640; whole block visible (native 83% drop zoom).
7. `07_drop_bencho_generate.png` – Generate dropped from Bencho shelf.
8. `08_drop_reactbits_splittext.png` – Split text dropped from Reactbits.
9. `09_drop_blocksso_aichat.png` – AI Chat with Voice Input dropped from blocks.so standalone page.
10. `10_drop_beui_aisidebar.png` – AI Sidebar dropped from beUI standalone page.
11. `11_inspector_icon_grid.png` – icon atom Inspector: Separate after divider in tab row, SWAP ICON label, All libraries + 2×8 grid.

## What matches

- All 584 entries, 205 icons, 12 presets are bundled with real assets and source copies; no phone-invented blocks.
- Kits order, section headings, family/shelf labels and counts match the web.
- Kits metrics were reduced to web sizes: 32dp brand pills (all five fit), 27dp small pills, 25dp screen pills, 7–9.5sp labels, 40dp search, 176×130dp cards with 92dp previews.
- Every card shows its real rendered JPG preview; no "Rendering real block..." placeholder.
- Drops use the real HTML page or shared React component page. Tabs, Generate, Split text, AI Chat and AI Sidebar render and land at top 65, X -15, W 420, H 640; whole card sits between top bar and wheel bar.
- Live surface uses uniform aspect scaling (no stretch). Atom overlay/hit test now use 520-wide natural coordinates, so the icon atom is pickable and aligns with its box.
- Inspector shows Separate pinned at the right of the tab row; SWAP ICON shows All libraries + 16 real WebIcons.
- `npx tsc --noEmit`, `assembleDebug`, `testDebugUnitTest` pass.

## What does not match yet

- Native has the Android status bar above the sheet; web capture starts at y=0, so every sheet label sits ~30dp lower.
- Web drops at zoom 1 on a 393px canvas clip the 420-wide block left/right; native caps drop zoom at 0.83 so the whole block fits. Native world position is identical; screen position is slightly different.
- Web Kits cards have a detail panel with "Drop on board"; native cards drop on first tap. Native skips that panel.
- Bencho `Voice note` renders its 156px frame but the pill/text stays blank in the Android WebView (Generate and other Bencho cards render). Bencho Generate height measured smaller than web and clips its lower content.
- Reactbits Split text dropped height is compact and its text can look clipped at the bottom edge. MotionLab/React block background strip can still show WebView white at the right edge because the preview page is 520 CSS wide inside a 420 card.
- Inspector pair uses the web Inspector capture from the previous proof run (crop `web_05_inspector.png`); the native side is fresh. The native icon grid screenshot was taken after an accidental opacity swipe (49%).
- Native icon grid shows "Tr" text instead of the Trash 2 vector.
- Separate only exits atom mode and announces "Separate keeps the live block whole in native"; it does not split pieces natively.
- Kits card previews for Reactbits/Bencho/React entries are 132×92 JPGs and look softer than web live previews; beUI/blocks.so use high-res web JPGs.
- Web motion/atoms differ slightly in sheet font rendering (JetBrains Mono vs system monospace on device).
- Bencho Voice note and some Bencho/React blocks may still show loading frames briefly or clip; full 584-block runtime sweep was not done.
