# Editor panels B — web vs native at 393 × 852

Source of truth: the web editor (`GBS-2805/motion-lab`, `src/ink`) rendered at 393 × 852
with the sheet open in the dark theme. Native: `com.example.inkstudio` debug build on an
emulator set to 393 × 852 dp (override 590 × 1278 px at 240 dpi, i.e. 1.5×), dark theme,
same clean board as on web (`b971c02f3b1154e0f`, 5 layers: Weekly report, Muted Pebble
Blob, Wake slider, and two more).

Captures: web at 1179 × 2556 (3×) and native at 590 × 1278 (1.5×), both resampled to
393 × 852 for the pairs. Every remaining web editor panel is here, in web's tab order:
Import, Board, Edit Item (layer inspector), Vector, Export, Plug-ins, Motion (with
keyframes and without), Layers (plain and with a selection), Share, States, Settings,
Timeline. Each `NN-*.png` pair is 796 × 916: header band + web left (x 0–392) / native
right (x 403–795). Each `NN-*-crop3x.png` is the header and top rows of both sides at 3×;
the web side is a native 1179 px (3×) capture; the native side is resampled 2× from 590 px so it is
softer than the web side at 3×.

## Changes in this pass

1. **New panel code, ported from web.** `ui/sheets/WebPanelsB.kt` (Import, Plug-ins,
   Layers, Share, States, Settings), `WebPanelsBAssets.kt` (layer inspector, Vector,
   Motion, Timeline, Export poster preview with `Canvas`), `WebPanelsBShared.kt` (shared
   palette, glyphs, section rows, `WebPanelTitle`, poster renderer). `WebSheetTabBody`
   routes to them. The old web inspector is no longer shown.
2. **Inspector = web's active layer inspector.** Order, copy and controls follow
   `StudioSheet.tsx`: selected layer card (icon, name, type, opacity), POSITION & SIZE
   fields (X, Y, WIDTH, HEIGHT, ROTATION, RADIUS), CONSTRAINTS pins (FIXED/LEFT/RIGHT/
   CENTER, FIXED/TOP/BOTTOM/CENTER), Strides note, POSITION / LOCKED / VISIBLE row with
   On/Off pills, EFFECTS card, FILL & STROKE card with editable fields and swatches;
   above it TrueSource and the Block piece card for live block atoms.
3. **Tabs.** Same order and labels as web: `Board` when nothing is selected, `Edit Item`
   for one selected layer, `Vector` for one selected vector layer, `Timeline` when the
   timeline is open, `Colors` for a selected Bencho block. Active pill and scroll port
   match web's `.ns-tabs`.
4. **Web CSS truth for `--ns-line-strong`.** Web's `ink.css` uses `var(--ns-line-strong)`
   in a few rules but never defines it, so those borders and backgrounds compute to
   nothing in the browser. Native had added them; removed to match web pixels: dashed
   border on the Import drop zone, dashed box around the Strides note, border on the
   Share POSTER chip, dashed circle on States `+`, circle around the States ✓ marks and
   the dashed box around the States note, dot grid in the Vector stage, and the loading
   spinner (invisible on web). The Import upload circle glow
   (`box-shadow: 0 0 26px rgba(181,131,206,.3)`) was added with a radial gradient.
5. **Live blocks, ATOMS and SWAP ICON.** The Vector overlay no longer clips the live
   block's ATOMS pill (offset 30, −30 dp), so it shows and takes taps. Atom pick opens
   the Block piece card; the icon atom opens SWAP ICON. `WebIcons.iconPaths()` now feeds
   an `iconPaths` map through `BlockAtomsEngine` into the web block runtime
   (`applyDirectEdits`), so an icon swap repaints the live block itself and survives
   reload (`atomEdits.<node>.<atom>.icon`).
6. **Smaller fixes.** `WebPanelTitle` forces web's line boxes so the hero title and
   sub-line land on web's baselines; Export poster wrap border is `pal.ink`
   (`rgb(242,239,230)` on web at y 169); `snapToPixel` defaults to `true` (web default);
   Board link payload is web's `{ artboards, artboard, nodes, tokens }` shape.

## Per-panel measurements (393 × 852 pixels)

Header band and tab strip geometry match on all 14 pairs: tab-strip content row
y 61–87 on both sides, footer-left text y 820–825 web / 820–824 native.
"Header" is the first glyph row of the top-bar title (y 8–36 dp); "Body" is the first
bright row of panel content (y 100–190 dp). Δ columns compare the two 393 × 852
resampled sides (mean absolute RGB difference and percentage of pixels with channel
difference > 30).

| Pair | Panel | Web title / sub | Header web/native | Body web/native | Mean Δ | px > 30 Δ |
|---|---|---|---|---|---|---|
| `01-import.png` | Import | Import / IMPORT / BOARD | 17 / 18 | 113 / 113 | 4.05 | 3.5% |
| `02-board.png` | Board (no selection) | Board / INSPECTOR / BOARD | 16 / 17 | 117 / 120 | 2.12 | 1.9% |
| `03-edit-item.png` | Edit Item (Weekly report) | Layer inspector / INSPECTOR / BOARD | 16 / 17 | 117 / 120 | 4.29 | 3.6% |
| `04-vector.png` | Vector (Muted Pebble Blob) | Vector / BOARD / DIRECT SELECT | 16 / 17 | 112 / 115 | 5.64 | 4.7% |
| `05-export.png` | Export | Export / EXPORT / POSTER | 16 / 17 | 113 / 113 | 5.12 | 4.4% |
| `06-plugins.png` | Plug-ins | Plug-ins / ASSETS / PLUG-INS | 16 / 17 | 112 / 114 | 7.69 | 6.7% |
| `07-motion.png` | Motion | Motion / MOTION / BOARD | 16 / 17 | 113 / 113 | 5.14 | 4.7% |
| `08-motion-empty.png` | Motion (no keyframes) | Motion / MOTION / BOARD | 16 / 17 | 113 / 113 | 4.58 | 3.8% |
| `09-layers.png` | Layers | Layers / BOARD / SCENE STACK | 19 / 20 | 113 / 115 | 8.58 | 7.9% |
| `10-layers-selected.png` | Layers (selected) | Layers / BOARD / SCENE STACK | 19 / 20 | 113 / 115 | 9.17 | 8.5% |
| `11-share.png` | Share | Share / BOARD / LINK & ACCESS | 16 / 17 | 112 / 113 | 7.67 | 7.6% |
| `12-states.png` | States | States / SYSTEM / EMPTY TO ERROR | 16 / 17 | 112 / 113 | 6.83 | 5.2% |
| `13-settings.png` | Settings | Settings / STUDIO / PREFERENCES | 16 / 17 | 126 / 128 | 4.21 | 3.3% |
| `14-timeline.png` | Timeline | Timeline / MOTION / KEYFRAMES | 16 / 17 | 112 / 115 | 8.71 | 6.0% |

## What still differs (pixels)

- **Small downward drift on the back-arrow header panels.** Top-bar title glyphs sit
  1 px lower on native (web 16–19, native 17–20). Content headings then start 0–3 px
  lower (Plug-ins +2, Vector +3, Timeline +3, Inspector +3, Layers +2, Settings +2;
  Import, Export, Motion are 0). Inside the States panel the card grid starts 6 px
  lower even though the footer still ends within 1 px. Cause: native line heights round
  up by a fraction of a pixel per text block; positions were not forced with offsets.
- **Tab strip scroll position.** Order, labels, pill size and selected style match.
  On 9 pairs the strip lines up with web within 1 px horizontally (01, 02, 03, 04, 07,
  09, 10, 13, 14) and 12-states is 55 px right of web with the same labels. On 4 pairs
  the horizontal scroll offset differs because the capture taps reached the panel along
  a different path: 05-export (+16 px), 06-plugins (different position), 08-motion-empty
  (different position), 11-share (different position). The strip is vertical ±1 px
  everywhere.
- **Share link text.** Native shows the canonical host
  `https://motionlab.studio/studio#board=…`; the web capture was taken on the preview
  host (`https://pv-…freebuff.site/studio#board=…`). The payload after `#board=` uses
  the same base64url JSON shape on both sides; native omits null fields, so the code
  block wraps to 5 lines on native vs 6 on web.
- **Smaller items.** Constraints pin borders read slightly dimmer on native; the Share
  board thumbnail is the 390 × 700 placeholder on both sides with slightly lighter
  borders on web; text antialiasing differs (native 1.5× capture vs web 3×); some
  monospace captions are ±1 px wider/narrower because of font advance rounding. The
  native screenshots include the Android gesture bar at y ≈ 841; web has no browser
  status area because the sheet hides it.
- **Layers drift.** Inside the Layers panel native rows sit 1–4 px lower than web
  (artboard preset rows +1…+4 px, Scene Stack rows +2…+5 px); the title and footer stay
  within 1 px. The 09/10 tab strip now matches web's position (Styles clipped at the
  left, active Layers pill flush right; horizontal offset 0, vertical −1 px).
- Native captures were retaken after the `--ns-line-strong` fixes above for 01, 02, 03,
  04, 11 and 12. 09 and 10 were retaken again with the final APK and with the tab strip
  scrolled to web's position (pair and 3× crop regenerated). The other pairs are
  unchanged from the pass above.

## Real tap checks on device

All taps are `adb shell input tap` on the installed debug APK; state changes were read
back from the board file (`run-as … cat files/boards/b971c02f3b1154e0f.json`) or from the
written export file. The clean board was restored afterwards (identical contents except
`savedAt`).

| Control | Tap | Result |
|---|---|---|
| All 14 panel tabs | tap each tab / Layers button | every pair's native side is the screen after that tap |
| Layers row → selection | tap "Muted Pebble Blob" row, then "Weekly report" row | opened Vector (04) and Edit Item (03); tab 2 reads Edit Item |
| Inspector LOCKED pill | On → Off, Off → On | board JSON `card_22825b7.locked` false then true; pill follows |
| Inspector VISIBLE pill | On → Off, Off → On | board JSON `card_22825b7.visible` false then true; pill follows; card hides and returns |
| Inspector X field | tap field | field takes focus and the numeric keyboard opens; typing through `adb shell input` keyevents did not change the value on this emulator, so **field text entry was not verified end to end** |
| Motion → Timeline | tap TIMELINE | Timeline panel opens (14) |
| Live block ATOMS | tap ATOMS pill on Wake slider, pick a text atom | Block piece card opens with UNDO / REDO / DONE, font, weight, size; DONE closes and persists (15, shot 1) |
| SWAP ICON | temporary Asset swap block: ATOMS → icon atom → tap Star in SWAP ICON grid | `atomEdits.p3.icon = "Star"` saved; Star highlighted; live block icon repainted as a star after the `iconPaths` fix (15, shots 2–4). Board restored afterwards |
| Export poster | tap Export poster | `cache/exports/my-first-board-poster-1080x1350.png` rewritten (49,846 bytes, 1080 × 1350, mtime 17:33) — shown in 16 |
| Settings SNAP TO PIXEL | tap pill On → Off → On | pill switched Off and back; screenshots checked |

Not exercised with taps (layout and state match web, behaviour not checked here):
Inspector number/color entry from the keyboard, Layers eye/lock toggles and row
reorder, Share Copy link / Copy embed / Share poster, States Read board / Check now /
Open share, other Settings rows, Plug-ins Fetch, Import file picker, Motion easing and
keyframe chips, Timeline scrub and add/remove keyframe, SVG/GSAP/Lottie export buttons.

## Native-only extras

- `15-native-atom-swap-icon-flow.png` — four consecutive native screens from the real
  taps above: Wake slider → Edit Item atom, ATOMS icon atom → SWAP ICON, Star tapped,
  live block icon is a star. No web capture exists for these transient states: the clean
  web board's only live block (Wake slider) has no icon atom, so the SWAP ICON grid is
  not reachable on that board.
- `16-native-export-poster.png` — the actual 1080 × 1350 PNG written by tapping
  "Export poster", shown at 393 × 491. It matches web's poster rules: dark background,
  MY/+ HUD pills top-left, the cream Weekly report card and grey blob, and the live
  Wake slider block skipped.

## Files

| File | Size (px) | Bytes |
|---|---|---|
| `01-import-crop3x.png` | 2430 × 1129 | 304533 |
| `01-import.png` | 796 × 916 | 144354 |
| `02-board-crop3x.png` | 2430 × 1144 | 268988 |
| `02-board.png` | 796 × 916 | 83687 |
| `03-edit-item-crop3x.png` | 2430 × 1144 | 278893 |
| `03-edit-item.png` | 796 × 916 | 129891 |
| `04-vector-crop3x.png` | 2430 × 1144 | 302701 |
| `04-vector.png` | 796 × 916 | 138418 |
| `05-export-crop3x.png` | 2430 × 1249 | 303513 |
| `05-export.png` | 796 × 916 | 136839 |
| `06-plugins-crop3x.png` | 2430 × 1129 | 435863 |
| `06-plugins.png` | 796 × 916 | 148134 |
| `07-motion-crop3x.png` | 2430 × 1144 | 362181 |
| `07-motion.png` | 796 × 916 | 165522 |
| `08-motion-empty-crop3x.png` | 2430 × 1264 | 407709 |
| `08-motion-empty.png` | 796 × 916 | 135076 |
| `09-layers-crop3x.png` | 2430 × 1144 | 269427 |
| `09-layers.png` | 796 × 916 | 189894 |
| `10-layers-selected-crop3x.png` | 2430 × 1144 | 269864 |
| `10-layers-selected.png` | 796 × 916 | 191647 |
| `11-share-crop3x.png` | 2430 × 1144 | 557651 |
| `11-share.png` | 796 × 916 | 265235 |
| `12-states-crop3x.png` | 2430 × 1144 | 331163 |
| `12-states.png` | 796 × 916 | 146934 |
| `13-settings-crop3x.png` | 2430 × 1129 | 272640 |
| `13-settings.png` | 796 × 916 | 121456 |
| `14-timeline-crop3x.png` | 2430 × 1144 | 282577 |
| `14-timeline.png` | 796 × 916 | 142584 |
| `15-native-atom-swap-icon-flow.png` | 1668 × 974 | 351306 |
| `16-native-export-poster.png` | 860 × 591 | 39189 |

Crop windows (screen px at 393 × 852): Import y 0–335, Board y 0–340, Edit Item y 0–340,
Vector y 0–340, Export y 0–375, Plug-ins y 0–335, Motion y 0–340, Motion (empty) y 0–380,
Layers y 0–340, Layers (selected) y 0–340, Share y 0–340, States y 0–340, Settings
y 0–335, Timeline y 0–340.

## Checks

- `./gradlew assembleDebug` — passes; APK built from this tree and installed on the
  emulator for the captures.
- `./gradlew testDebugUnitTest` — 85 tests, 0 failures. One test was updated in this
  pass: `BoardLinkTest.nativeLinkRoundTripsTheBoardInWebPayloadShape` now checks web's
  payload shape (`artboards, artboard, nodes, tokens`, no motion) because the native
  link was changed to match web's board link; motion is still decoded when a hash
  carries it (`webShapedHashStillOpens`).
- No release build was run.
