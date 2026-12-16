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

## Review fixes in this pass

1. **06 Plug-ins.** The disabled Fetch button now fades as a whole: `Modifier.alpha(0.4f)`
   is applied before `clip` / `background`, so the 0.4 layer blends the lavender fill and
   the dark label with the sheet background. Native pixel readback of the disabled
   button: fill `rgb(86, 72, 100)`, label `rgb(16, 16, 18)`; web: fill `rgb(86, 72, 100)`,
   label `rgb(15, 15, 18)`. The field icon now uses web's Lucide `Link2` geometry (two
   5-unit links with a centre bar) instead of the diagonal two-loop path that read as a
   paperclip. The placeholder is drawn with `softWrap = false` and `TextOverflow.Clip`,
   so it clips at the field edge with no ellipsis, as on web. `06-plugins.png` and
   `06-plugins-crop3x.png` recaptured.
2. **12 States.** The States grid's top padding is 10 dp (was 11 dp). Measured at card
   border rows in the 3× resamples (web px → native px): card row 1 top border 464 → 467
   (+1.0 px; was 471, +2.3 px), row 1 bottom 1080 → 1082 (+0.7), row 2 top 1107 → 1109
   (+0.7), row 2 bottom 1621 → 1626 (+1.7), note box top 1656 → 1662 (+2.0), title
   +1.0 px, sub-line +1.3 px. `12-states.png` and its crop recaptured.
3. **09 / 10 Layers.** The Layers column is offset −1.33 dp and the four preset groups
   use 9.2 dp spacing (was 10 dp). Measured card border rows (web → native, 3× px):
   Phone cards 463 → 465/466 (+0.7/+1.0 px), Flip 600 → 604 (+1.3), iPad 801 → 806
   (+1.7), Desktop/Laptop 1005 → 1008 (+1.0), Canvas cards 1207/1346/1483 →
   1210/1348/1486 (+0.7…+1.0), Scene Stack row 1 top 1735 → 1740 (+1.7), row 2 top
   1915 → 1916 (+0.3), row 3 top 2095 → 2094 (−0.3); card bottoms are +0.7…+1.3 px and
   Scene row bottoms −1.2…−0.7 px. All Layers card and row edges are now within 1.7 px
   of web. `09-layers.png`, `10-layers-selected.png` and their crops recaptured.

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
| `06-plugins.png` | Plug-ins | Plug-ins / ASSETS / PLUG-INS | 16 / 17 | 112 / 114 | 6.49 | 5.7% |
| `07-motion.png` | Motion | Motion / MOTION / BOARD | 16 / 17 | 113 / 113 | 5.14 | 4.7% |
| `08-motion-empty.png` | Motion (no keyframes) | Motion / MOTION / BOARD | 16 / 17 | 113 / 113 | 4.58 | 3.8% |
| `09-layers.png` | Layers | Layers / BOARD / SCENE STACK | 19 / 20 | 113 / 115 | 6.46 | 6.1% |
| `10-layers-selected.png` | Layers (selected) | Layers / BOARD / SCENE STACK | 19 / 20 | 113 / 115 | 7.24 | 6.9% |
| `11-share.png` | Share | Share / BOARD / LINK & ACCESS | 16 / 17 | 112 / 113 | 7.67 | 7.6% |
| `12-states.png` | States | States / SYSTEM / EMPTY TO ERROR | 16 / 17 | 112 / 113 | 5.96 | 4.3% |
| `13-settings.png` | Settings | Settings / STUDIO / PREFERENCES | 16 / 17 | 126 / 128 | 4.21 | 3.3% |
| `14-timeline.png` | Timeline | Timeline / MOTION / KEYFRAMES | 16 / 17 | 112 / 115 | 8.71 | 6.0% |

## What still differs (pixels)

- **Small downward drift on the back-arrow header panels.** Top-bar title glyphs sit
  1 px lower on native (web 16–19, native 17–20). Content headings start 0–3 px lower
  (Plug-ins +2, Vector +3, Timeline +3, Inspector +3, Settings +2; Import, Export,
  Motion 0). Layers and States are within 1.7 px after the fixes above (see Review
  fixes). Cause: native line heights round up by a fraction of a pixel per text block;
  positions are not forced with offsets except on Layers.
- **Tab strip scroll position.** Order, labels, pill size and selected style match.
  On the recaptured 06, 09, 10 and 12 pairs the visible tabs and active pill line up
  with web within ~8 dp (font advance rounding shifts the strip a few px; the leftmost
  and rightmost labels are cut at the same place). On the older pairs the horizontal
  scroll offset differs because the capture taps reached the panel along a different
  path: 05-export (+16 px), 08-motion-empty, 11-share. The strip is vertical ±1 px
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
- **States inner art box.** Inside each States card the art box sits ~1 px higher and is
  ~1.3 px shorter on native than web (web `.stt-art` height 86 px; native 86 dp box with
  its border drawn inside), while the card borders themselves are within 1.7 px and the
  grid, copy and buttons line up.
- Recapture note: 06, 09, 10 and 12 were retaken with the final APK (the review fixes
  above); the other pairs are unchanged from the previous pass.

## Real tap checks on device

All taps are `adb shell input tap` on the installed debug APK; text was entered by
tapping the on-screen keyboard. State was read back from the board file
(`run-as … cat files/boards/b971c02f3b1154e0f.json`), cache export files,
`files/app-settings.json`, or the screen where the state is display-only (selected chip,
pill label, footer). The clean board was restored afterwards. The emulator's system ANR
dialog appeared between some steps (the debug build is slow under emulation); it was
dismissed with Wait before each tap and is not part of any proof capture.

| Control | Tap | State read back |
|---|---|---|
| All 14 panel tabs | tap each tab / Layers button | every pair's native side is the screen after that tap |
| Layers row name | tap "Weekly report" row | layer selected (row border accent) and Edit Item opens; tab 2 reads Edit Item |
| Inspector LOCKED pill | tap On → Off → On | board JSON `card_22825b7.locked` false then true; pill label follows |
| Inspector VISIBLE pill | tap On → Off → On | board JSON `card_22825b7.visible` false then true; card hides and returns |
| Inspector field typing | tap X field in Edit Item, tap 3× backspace and 2, 0, 0 on the numeric keyboard | field X reads 200; board JSON `SVG Rect.x` 135.0 → 200.0; shape moved on canvas. (`adb shell input keyevent` text injection did not reach Compose's numeric field on this emulator; real key taps did.) |
| Layers eye | tap eye icon on Weekly report row | row icon eye → eye-off; board JSON `card_22825b7.visible` true → false → true after second tap |
| Layers lock | tap lock icon on Muted Pebble Blob row | lock icon closes; board JSON `blob_03e285b.locked` false → true → false |
| Layers reorder | tap up arrow on Weekly report row, then down arrow on the moved row | board JSON node order swapped Weekly report / Muted Pebble Blob, then restored |
| Share Copy embed | tap Copy embed on Share | clipboard held the `<iframe src="https://motionlab.studio/studio#board=…" …></iframe>`; pasted into the Plug-ins URL field (Ctrl+V) and the field showed it ending `— Ink Studio board"></iframe>` |
| Share Copy link | tap Copy link | clipboard held `https://motionlab.studio/studio#board=…` (Gboard clipboard chip showed `https://motion…`); tapping the chip pasted the link into the Plug-ins field and enabled Fetch |
| Share Share poster | tap Share poster | `cache/exports/my-first-board-poster-1080x1350.png` rewritten (49,846 bytes); Android chooser `com.android.intentresolver/.ChooserActivityLauncher` opened showing the poster preview; Back returned to Share |
| States Read board | tap Read board | loading state read "Loading board / Reading 5 layers and the 390 × 700 square / Cancel" with skeleton; after 0.9 s "Board is ready / 5 layers read from the saved copy. / Read again" with ✓ |
| States Check now | airplane mode on → tap Check now; airplane mode off → tap Check now | card read OFFLINE / "You are offline" (pink) while detached, then ONLINE / "You are online" |
| States Open share | tap Open share | sheet switched to the Share panel ("Send the board."); Share pill active |
| Plug-ins Fetch | type `https://example.com` in the URL field, tap Fetch | network fetch succeeded: "Installed Plug-ins (1)" with `example.com · SCRIPT · Fetched from example.com` and Run on Board; field cleared; back on the empty field Fetch is the muted disabled state again |
| Import file picker | tap Upload file, DocumentsUI picker (`PickActivity`) opened, tap `import-test.svg` in Downloads | sheet closed; canvas layers 5 → 6 with the new lavender rect selected; board JSON nodes 5 → 6, new node `SVG Rect` |
| Motion easing chip | tap Expo-Out chip | selected chip highlight moved Spring → Expo-Out (screenshot) |
| Motion stagger chip | tap 30ms then 50ms | board JSON `card_22825b7.staggerMs` 60 → 30 → 50 |
| Motion keyframe chip | tap scale chip | board JSON `card_22825b7.keyframes.SCALE` 0 → 1; chip label +0 → +1 |
| Motion kinetic chip | tap Elastic Pop | board JSON keyframes changed (MORPH 1, SCALE 2, ROTATION 2) and playback started |
| Timeline Play/Pause | tap Pause while playing | transport switched to Play; footer time stopped |
| Timeline scrub | tap the SCALE keyframe diamond at 0.75 s | footer read `0.75s / 2.40s`, playhead at 0.75 s; board JSON `motion.currentTimeMs` 750 |
| Timeline add keyframe | tap Add keyframe at 0.75 s | board JSON `card_22825b7.keyframes` gained X 1 and Y 1 at 750 ms; new diamond visible on the POSITION track at the playhead |
| Timeline remove keyframe | **no control exists** | Neither web (`StudioSheet.tsx` Timeline tab: diamonds only seek, plus "Add keyframe") nor native has a remove-keyframe control. Nothing to tap; it cannot work because the feature is absent in the web reference too. |
| Export SVG | tap SVG format chip, tap Export SVG | `cache/exports/my-first-board-board.svg` written (2,048 bytes, 19:33); share chooser opened |
| Export GSAP | tap GSAP chip, tap Export GSAP; in the code dialog tap Download timeline.ts | dialog showed "GSAP 3 Timeline Code" with the live keyframes; `cache/exports/timeline.ts` written (763 bytes, 19:36); share chooser opened |
| Export Lottie | tap Lottie chip, tap Export LOTTIE; in the dialog tap Download animation.json | dialog showed "Lottie JSON (v5.7)" (v 5.7.14, fr 60, ip 0, op 144, 390 × 700); `cache/exports/animation.json` written (3,710 bytes, 19:38); share chooser opened |
| Export poster | tap Export poster (earlier pass) | `cache/exports/my-first-board-poster-1080x1350.png` rewritten (49,846 bytes, 1080 × 1350) — shown in 16 |
| Settings THEME MODE | tap Dark → Light → Dark | sheet went light (bg `rgb(247, 246, 242)`), pill read "Light", footer `LIGHT · GOO · DOTS`; second tap restored dark (bg `rgb(20, 20, 21)`, footer `DARK · …`) |
| Settings WHEELS | tap Thermal card, then Goo card | selection border moved; footer `DARK · THERMAL · DOTS` then `DARK · GOO · DOTS`; `files/app-settings.json` `{"wheelPalette":"THERMAL"}` then `{"wheelPalette":"GOO"}` |
| Settings GRID | tap Lines, then Dots | button highlight Dots → Lines → Dots; footer `DARK · GOO · LINES` then `DARK · GOO · DOTS` |
| Settings SNAP TO GRID | tap pill On → Off → On | pill read On → Off → On |
| Settings SNAP TO PIXEL | tap pill On → Off → On | pill read On → Off → On |
| Settings SMART GUIDES | tap pill On → Off → On | pill read On → Off → On |
| Live block ATOMS / SWAP ICON | earlier pass (15) | `atomEdits.p3.icon = "Star"` saved; live block repainted as a star |

The only requested control that could not work is **Timeline remove keyframe**: no
such control exists in the web editor or the native port. Everything else in the list
took the tap and changed the state shown above.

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
| `06-plugins-crop3x.png` | 2430 × 1129 | 435791 |
| `06-plugins.png` | 796 × 916 | 148048 |
| `07-motion-crop3x.png` | 2430 × 1144 | 362181 |
| `07-motion.png` | 796 × 916 | 165522 |
| `08-motion-empty-crop3x.png` | 2430 × 1264 | 407709 |
| `08-motion-empty.png` | 796 × 916 | 135076 |
| `09-layers-crop3x.png` | 2430 × 1144 | 270075 |
| `09-layers.png` | 796 × 916 | 188760 |
| `10-layers-selected-crop3x.png` | 2430 × 1144 | 270513 |
| `10-layers-selected.png` | 796 × 916 | 190382 |
| `11-share-crop3x.png` | 2430 × 1144 | 557651 |
| `11-share.png` | 796 × 916 | 265235 |
| `12-states-crop3x.png` | 2430 × 1144 | 332513 |
| `12-states.png` | 796 × 916 | 146143 |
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
