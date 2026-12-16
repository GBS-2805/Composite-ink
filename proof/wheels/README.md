# Corner wheel proof — web vs native

Source of truth: web `src/ink/components/GooeyToolWheel.tsx`, wheel settings in
`src/ink/services/wheelSettings.ts`, wheel items and handlers in `src/ink/App.tsx`,
CSS in `src/ink/ink.css`. No release was built.

## Files

| File | Content |
| --- | --- |
| `01-both-wheels-closed-goo.png` | 393 × 852 dp, dark theme, default Goo style, both wheels closed, web left / native right |
| `02-left-wheel-open-goo.png` | Left ASSETS wheel rotated to Images (drag-locked, sheet not opened) |
| `03-right-wheel-open-goo.png` | Right TOOLS wheel rotated to Text (drag-locked) |
| `04-thermal-amber-style.png` | Thermal wheel style; native accent switches to amber/orange. Web keeps its own cyan heat accent |
| `05-left-wheel-crop-web-vs-native.png` | 600 × 600 px crop (200 × 200 dp at 3×), bottom-left 200 dp, web left / native right |
| `06-right-wheel-crop-web-vs-native.png` | 600 × 600 px crop, bottom-right 200 dp, web left / native right |

All pairs are 393 × 852 dp on both sides, dark theme, same board name
(`My first board`). Web fit scale measured in the DOM is `0.948718`; native's
zoom pill shows `94%` fit (0.94), a 0.9 % scale difference in the board behind
the wheel. The wheel itself is a fixed 172 × 210 dp overlay on both sides.

## Capture method

- **Web:** Vite dev server, Chromium viewport 393 × 852, DPR 3, `prefers-reduced-motion: reduce`;
  screenshots taken through CDP `Page.captureScreenshot` at 1179 × 2556, then
  downscaled to 393 × 852 for the pairs and cropped at native 3× for the crops.
  Goo states use the default palette; thermal uses `wheelSettings` palette `heat`.
  Left open = wheel dragged to Images (active, "ASSET LOCKED: IMAGES");
  right open = wheel dragged to Text ("TOOL LOCKED: TEXT").
- **Native:** debug APK (`app-debug.apk`) on the Android 15 emulator, physical
  resolution 1032 × 2236 at density 420 (2.625×), i.e. 393 × 852 dp. Same board,
  Goo palette for 01/02/03/05/06 (`app-settings.json` `wheelPalette=GOO`) and
  Thermal for 04. Left wheel rotated to Images and right wheel rotated to Text
  with drag gestures; both locked without opening a sheet. Native has a static
  frame (no reduced-motion setting needed).
- The native 1032 × 2236 frames were resized to 393 × 852 for the pairs and to
  1179 × 2556 (LANCZOS) before the 600 × 600 crop for 05/06.

## What matches

- **Structure and placement:** both wheels occupy the same 172 × 210 dp corner
  boxes at the bottom-left and bottom-right, 4 dp from the edges. The silhouette
  is generated from the ported web blob math (33 blob reservoir, 3 visible orbs,
  orbit radius, crest at −50 / −130 dp, same corner order), not redrawn.
- **Items and counts:** left = 5 carousel slots (Shapes, Kits, Images, Icons,
  Plug-ins), 3 visible at rest (Kits, Shapes, Images); right = 4 slots (Select,
  Pen Tool, Text, Color Picker), 3 visible at rest (Pen Tool, Select, Color
  Picker). Order modulo the visible window matches web.
- **Icons:** exact `lucide-react@1.88.0` SVG geometry converted to Compose
  vectors (Shapes/LayoutGrid/Image rounded rects, Sticker, MousePointer,
  MousePointer2, PenTool, Pipette, Type, FileCode). Idle icons use stroke 2.1,
  active icons stroke 2.5, with web `orbScale` sizing (≈1.30 at the crest),
  idle alpha 0.60 / active white, and blurred drop shadows approximating the web
  CSS drop-shadow (active 4 dp / 0.75, idle 2 dp / 0.39, y +1 dp).
- **Active state:** in 02 the Images icon sits at the left crest, white, larger
  and with the stronger shadow, while Kits and Shapes fade down the body; in 03
  Text is at the right crest. This matches the web screenshots.
- **Labels:** `ASSETS` / `TOOLS`, monospace SemiBold 9 sp, letter spacing
  1.4 sp, start/end inset 10 dp, bottom 122.5 dp, `#E3B4F5` at 85 % on dark,
  matching the web label boxes.
- **Palette and default:** default wheel palette is now Goo (web default), body
  core `#FFC4D2` sampled identically in web and native crops; lilac rim and the
  soft pink glow follow the ported shader ramp.
- **Thermal ramp:** 04 shows the same blue → cyan → green → yellow → orange →
  red radial ramp, same orientation and red cores on both sides.
- **Keep-out and chrome spacing:** the trimmed wheel edge around the native
  undo/redo buttons uses the live-measured web button centres (168.8 / 224.8 dp,
  186 dp above the screen bottom, 27 dp half extents).
- **Crop measurements (05/06):**
  - Silhouette boundary at sample rows y = 150…595 px: left wheel differs by
    1, 3, 1, 2, 1, 0 px; right wheel by −3, −5, −2, −3, −1, 0 px (≤ 5 px = 1.7 dp
    at 3×; bottom edge exact).
  - Active Shapes glyph box: web 62 × 64 px and native 62 × 64 px; active Select
    box: web 64 × 63 px and native 63 × 63 px (≤ 1 px size difference).
  - Active icon positions differ by ≤ 4 px (1.3 dp), the native glyphs sitting
    about 4 px higher; this tracks the web wheel box landing at 393.6 × 852.8
    in the DOM versus 393 × 852 dp native.
  - Captions land on the same baseline within 1–2 px (≤ 0.7 dp) and have
    comparable widths; `ASSETS` and `TOOLS` are not clipped.
- **Accent wiring:** `InkStudioTheme` switches `colorScheme.primary` and
  containers by wheel palette: Goo → lavender (`#E2B6F6` dark / `#B583CE`
  light), Thermal → amber/orange (`#F59E0B` dark / `#B45309` light). Sheets and
  controls that use the Material primary (e.g. selected artboard row, active
  Inspector icon, Kits category chips) follow the wheel style. Web's heat accent
  remains cyan as in the web source, so the accent colour differs by design.
- **Behaviour (ported from web):** tap, drag, spring snap, lock-on-snap, double-tap
  on the right wheel (Select ↔ Direct Select, Pen ↔ Curvature Pen), and the
  matching 12-slot nearest-copy snap when the active item changes. A single tap
  on any left-wheel orb now selects it and opens its sheet immediately; the
  ViewModel also toggles the sheet closed when the same active orb is tapped
  again, matching web (on a phone the full-screen sheet covers the wheel, so
  the visible close paths are the sheet's X and the `BackHandler`). On a fresh
  native launch, one tap on Kits (inactive) opened the Kits sheet ("ASSETS /
  BLOCK KITS", 584 blocks) — verified on the emulator this round. Web toast
  announcements are not shown as native toasts in the proof frames.

## What still does not match

- **Motion and thermal raster detail:** the ported CPU bitmap still lacks
  web's live WebGL motion: the ±1 dp blob wobble, heat breath, and moving
  full-resolution riso grain are frozen at t = 0. In 04 the native thermal core
  is slightly smoother and a bit larger, the grain is coarser, and the diffuse
  outer edge is slightly wider/softer than web's WebGL frame.
- **Flings:** web adds momentum/fling inertia before snapping. Native snaps
  immediately with the spring on release; a drag that starts on an icon does not
  spin the wheel (only the goo body starts a drag), and the wheel cannot be
  flicked past multiple slots.
- **Icon micro-detail:** shadow blur is an Android blurred duplicate layer, so
  it is a little tighter than CSS `drop-shadow`; label rasterisation differs
  slightly in weight and tracking (1.4 sp native vs 1.8 px web), and labels are
  offset by the 1–2 px noted above.
- **Board behind the wheel:** native's saved board has extra nodes on the right
  (Workspace / Agent workspace / Selected resource / Interaction notes) that the
  fresh web board does not, and native's top chrome is the phone header with the
  status bar and navigation pill, whereas web shows the Motion Lab / Studio /
  Explore header, the `MY` artboard chip and no system bars. Native fit is 94 %
  versus web fit 0.9487. These are board/chrome differences, not wheel geometry.
- **Accent visibility on canvas:** native's main-canvas chrome uses fixed muted
  tokens, so in the 393 × 852 frames the palette switch is visible in the wheel
  art itself and in sheets/selected controls (Kits chip, selected artboard row),
  not in a top-bar chip; web shows its accent in the `MY` chip (lavender for
  Goo, cyan for heat). Native does not draw an equivalent `MY` chip in this view.
- **Sheet dismissal verification gap:** the Kits sheet's close `X` and
  `BackHandler` (`StudioSheetContainer.kt` → `vm.openSheet(null)`) are unchanged,
  but on the low-memory 2.5 GB emulator closing the sheet triggered a full wheel
  bitmap redraw and repeated ANR dialogs, so this round's evidence covers the
  open via single tap and the sheet contents, not a clean return-to-canvas
  dismissal frame.
- **Performance:** native wheel bitmap rendering takes roughly 18–20 s per frame
  in this debug ART/software-GPU emulator (and draws ANRs when combined with
  sheet open/close), while icons and labels update instantly. Real-device speed
  is not measured.

## Checks run

- `cd ink-native && JAVA_HOME=/tmp/jdk21 ANDROID_HOME=/tmp/android-sdk ./gradlew assembleDebug testDebugUnitTest --no-daemon` → `BUILD SUCCESSFUL`.
- Proof PNGs re-generated and inspected at 796 × 896 (pairs) and 1210 × 644
  (crops with 600 × 600 panels).
- No release build, no root web repo commit.
