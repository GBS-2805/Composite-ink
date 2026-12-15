# Blocks live: web editor vs native APK

Proof for the native block editor. The editor is native Kotlin. The block itself is the real
web block page in a WebView. The WebView only renders the block; it is clipped to the block
rectangle and never draws over the sheet, tool row or wheels.

## How to read the pairs

Each `web_*.png` is a side-by-side image: web editor on the left, installed APK on the right,
both at 393 x 852. The native screenshots are 1032 x 2236 (393 x 852 dp at 420 dpi) scaled to
393 x 852. The native screenshot includes the Android status bar; the web screenshot does not.

The web reference was captured from the real editor at `http://127.0.0.1:3000/studio` in a
393 x 852 Chromium context, dark theme, fresh board, then Kits -> beUI -> AI Sidebar. The APK
was driven only with real taps (`adb shell input tap/swipe`) on the installed debug build.

## Steps and values read on screen

1. Open Kits: two real taps on the Kits orb. Sheet title `Kits`, subtitle
   `ASSETS / BLOCK KITS`, tabs `Import`, `Board`, `Shapes`, `Styles`, `Kits`, `Images`,
   `Export`, `Icons`. Brand pills `beUI` (active, cobalt) and `Blocks.so`.
2. Tap the beUI AI Sidebar card. The sheet closes and the block lands on the board.
   Inspector POSITION & SIZE read: `X -15`, `Y 35`, `WIDTH 420`, `HEIGHT 640`,
   `ROTATION 0°`, `RADIUS 10`, fill `#FFFFFF`.
   Web DOM read for the same drop: `left -15.2108`, `top 65.4054`, `width 420`,
   `height 640`, radius `10`, fill `#FFFFFF`.
3. Tap the block once: atom mode opens. Dashed atom rectangles are drawn over the visible
   text. Tap `Agent workspace`: Inspector opens with tabs `Import`, `Edit Item`, `Shapes`,
   `Styles`, `Kits`, `Images`, `Export`, `Icons` and the web `Block piece` card:
   `p · Agent workspace`, `TEXT Agent workspace`, `FONT SIZE 14px`, `WEIGHT 500`,
   `LINE HEIGHT 143%`, `TRACKING 0px`, `MOTION None`, `TEXT COLOR`, `FILL`, `RADIUS`,
   `BORDER`, `OPACITY`, `SWAP ICON`.
4. Change text: tap the TEXT field, clear it, type `Hello world`, press Done. The live block
   shows `Hello world` in place of `Agent workspace`.
5. Change colour: scroll to TEXT COLOR, type `ff2d55`, press Done. The live block shows
   `Hello world` in red `#ff2d55`.
6. Drag: real swipe on the block. The block moves and keeps its atom edits.
7. Resize: real swipe on the bottom-right handle. The block gets smaller and stays clipped.
8. Rotate: real swipe on the top-centre handle. The block rotates and stays clipped.
9. Recents: the app card is shown in recents. The emulator did not register the swipe-up
   dismissal, so the process was force-stopped after the recents screenshot. Reopen shows the
   rotated, resized block with `Hello world` still red.

## Pixel differences found and fixed

- Phase 2 sheet look (white surface, grip, orange Material pills) replaced by the web
  full-screen dark sheet: `#0A0A0C`, 56 dp header, 36/34 dp circles, 38 dp tab row, web tab
  labels and order, 15/16 dp body, 95 dp bottom margin, mono footer.
- Block overflow: the live WebView drew outside its node and over the chrome. It is now inside
  an outer clipped layer with the node shape, and it is mounted only when the board is resting
  and no sheet is open.
- Block size/background: dropped block is 420 wide, height follows the web natural height
  (`round(natH * width / 520)`), white fill, radius 10, clipped to its rectangle.
- Atom overlay: the web overlay maps atoms with the natural height (792) while the live page is
  stretched into 325; its dashes sit above the visible text. Native maps the actual 520 x 325
  viewport, so dashes and real taps hit the visible element.
- Tab row: auto-scroll clipped `Import`; it now scrolls only when the active tab is clipped.
- Piece labels: `TEXT COLOR` and `LINE HEIGHT` wrapped or clipped; labels are now 9 sp mono,
  single line, 0.4 sp tracking.
- Sliders: Material sliders replaced by thin 4 dp web-like ranges with a 14 dp lavender thumb.
- Kits tab: orange Material pills replaced by the web cobalt brand pill, lavender family pills,
  `Block Kit // beUI`, `beui.dev`, the tagline, 86 dp bench previews, source badge and web meta.
- Atom pick: after an edit the stored pick kept the old atom text; it now refreshes from the
  fresh atom list.
- Tap to edit: a tap on an already selected block enters atom mode. The native top bar is taller
  than the web header, so the web ATOMS badge sits under it; this keeps the real-tap flow
  working without a hidden control.

## Faults that remain

- Drop Y differs: native `35`, web `65.4054` at 393 x 852. X, width, height, radius and fill
  match. Cause: native uses the full-screen canvas height for the web drop band; the web uses
  the board SVG area and its own `placeClearOf` result. Not fixed.
- The ATOMS badge is under the native top bar. Use one tap on the selected block (or a double
  tap) to enter atom mode.
- No `Separate` button and no piece clipping. The web tab row shows `Separate`; native does not.
- Native Kits has two sources (`beUI` 139, `Blocks.so` 81). Web Kits has Motion Lab, Bencho,
  Reactbits, Blocks.so and beUI with 584 items. Native family chips are count-sorted; web uses
  a fixed family order and title case.
- Native Inspector is taller than web because of the status-bar inset and card spacing; the
  SWAP ICON icon grid is below the fold and needs a scroll. Web shows it without scrolling.
- Web tap on a text atom starts inline editing; native opens the Inspector text field. This is
  the phone editing path requested for the native app.
- Native editor chrome (top bar, wheels) is the existing native chrome, not the web editor
  chrome. It was not reskinned.
- After drag/resize/rotate the live WebView remounts and needs about 5-7 s to reload and apply
  `atomEdits`. A screenshot taken sooner shows the source text until the reload finishes.

## Build

```
cd ink-native
JAVA_HOME=/tmp/jdk21 ./gradlew assembleDebug testDebugUnitTest --no-daemon
```

`BUILD SUCCESSFUL`. APK: `app/build/outputs/apk/debug/app-debug.apk`, 46,242,592 bytes.
