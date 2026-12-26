# TalkBack check — one-finger chrome, chips, selection bar, sheet rows (2026-12-26)

Device: Pixel 7 emulator, Android 15 (API 35), 1032×2236.
App: debug build 1.1.3 (code 5), `com.aistudio.inkstudio.mlabkx`.
TalkBack: 15.0.0.639625893 (system package `com.google.android.marvin.talkback`), turned on for the
check with `settings put secure enabled_accessibility_services`.

## How the check was run

- A plain `adb shell input tap` goes straight to the app and skips TalkBack. So every focus and
  double tap in this check was a real touchscreen event written to `/dev/input/event2`
  (`sendevent`, type B, `ABS_MT_TRACKING_ID` / `ABS_MT_POSITION_X` / `ABS_MT_POSITION_Y`, SYN).
  Double taps (activate) were two touch events 70 ms apart.
- TalkBack speaks through the default TTS engine. To read the exact words, a small temporary engine
  (`com.example.ttsstub`, debug-signed, built with aapt2 / javac / d8 / apksigner) was set as
  `tts_default_synth`. It logs each `onSynthesizeText` text to logcat tag `TTSTUB`, plays 100 ms of
  silence and completes the callback. It was uninstalled after the check and the default engine was
  set back to `com.google.android.tts`.
- Each entry below is the text of the utterance TalkBack sent to the engine after one focus tap, in
  order. Fragments are joined with `|`.
- Sheets were scrolled with `input swipe` (which the app receives directly) to bring the rows on
  screen; every row was then focused with a real touch event.
- A selected layer for the selection bar was made from the Layers sheet row (the canvas itself has no
  accessibility nodes, see "Gaps").

## 1. One-finger chrome (editor, no selection)

| Control | What TalkBack says |
| --- | --- |
| Nav: Ink Studio | `Ink Studio` |
| Nav: Studio | `Studio` |
| Nav: Explore | `Explore` |
| Nav: theme button (sun) | `Unlabelled` `Double-tap to activate` |
| Top bar: back | `Back` |
| Top bar: board name | `My first board` |
| Top bar: light mode | `Switch to light mode` |
| Top bar: export | `Export poster` |
| Top bar: import | `Toggle import mode` |
| Top bar: share | `Share poster` |
| Top bar: more | `More studio actions` |
| Artboard strip chip | `Switch to artboard My first board, 41 layers, My first board, 41` `Double-tap to activate` |
| Artboard strip: add boards | `Manage or add boards` `Double-tap to activate` |
| Artboard strip: play | `Play interactive prototype preview` `Double-tap to activate` |
| Right edge: asset tab (picture icon) | `Unlabelled` `Double-tap to activate` |
| Right edge: snap and grid | `Snap and grid controls` `Double-tap to activate` |
| Hint pill | `Tap a layer to select` |
| Add pill | `Add, Add` `Double-tap to activate` |
| Tools pill | `Tools, Tools` `Double-tap to activate` |
| Page pill | `Page 1 of 1. Open pages sheet, 1 / 1` `Double-tap to activate` |
| Thumb bar: Undo (no history) | `Undo, disabled` |
| Thumb bar: Redo (no history) | `Redo, disabled` |
| Thumb bar: Fit | `Fit` `Double-tap to activate` |
| Thumb bar: Layers | `Layers` `Double-tap to activate` |
| Thumb bar: Grid | `Grid` `Double-tap to activate` |
| Thumb bar: Frame | `Frame` `Double-tap to activate` |

Screens: `01-chrome-focus-grid.png` (TalkBack focus box on Grid), `02-chrome-nav-theme-unlabelled.png`
(focus box on the theme button), `03-chrome-asset-tab-unlabelled.png` (focus box on the asset tab),
`04-chrome-focus-fit.png`, `05-chrome-focus-frame.png`.

## 2. Sheet header and tabs (Layers sheet, half height)

| Control | What TalkBack says |
| --- | --- |
| Resize handle | `Resize sheet: Half. Tap or drag to adjust` |
| Header back | `Back` |
| Title | `Layers` (then `BOARD / SCENE STACK` is plain text) |
| Find | `Find a control` |
| Close | `Close sheet` |
| Tab Edit | `Edit` |
| Tab Layers | `Layers` |
| Tab Styles | `Styles` |
| Tab Library | `Library` |
| Tab Motion | `Motion` |
| Tab More | `More` |

Screens: `06-sheet-layers-half.png`.

## 3. Chips

Layer filter chips (Scene Stack):

| Chip | What TalkBack says |
| --- | --- |
| All | `Filter layers by All, All` `Double-tap to activate` |
| Text | `Filter layers by Text, Text` `Double-tap to activate` |
| Shape | `Filter layers by Shape, Shape` `Double-tap to activate` |
| Block | `Filter layers by Block, Block` `Double-tap to activate` |
| Media | `Filter layers by Media, Media` `Double-tap to activate` |

Screen: `08-chips-filter-all.png` (focus box on All).

Library panel category chips (Library → Frame): `Kits`, `Shapes`, `Images`, `Drive`, `Icons`,
`Plug-ins`, `Frame` — each reads its label and `Double-tap to activate`. The selected `Frame` chip
reads only `Frame` (no selected state). Screen: `07-chips-library-frame.png`.

Layer Effects texture chips (Edit inspector → Layout → Texture, the I2 48 dp chips):

| Chip | What TalkBack says |
| --- | --- |
| Paper | `Not selected, Paper texture, Paper, Radio button` `Double-tap to toggle` |
| Canvas | `Not selected, Canvas texture, Canvas, Radio button` `Double-tap to toggle` |
| Halftone | `Selected, Halftone texture, Halftone, Radio button` |
| Speckle | `Not selected, Speckle texture, Speckle, Radio button` |

Screen: `14-chips-texture-halftone.png` (Halftone chip with the check mark; the focus box was on the
top nav in that frame).

## 4. Selection bar (Smart 3, one text layer selected)

| Control | What TalkBack says |
| --- | --- |
| Rotate -15 | `Rotate -15 degrees, -15°` `Double-tap to activate` |
| Rotation slider | `50 percent., Rotation angle, Slider` `"Swipe up" or "Swipe down" to adjust` |
| Rotate +15 | `Rotate +15 degrees, +15°` `Double-tap to activate` |
| Delete | `Delete selection, Delete` `Double-tap to activate` |
| Blend | `Blend selection, Blend` `Double-tap to activate` |
| Edit | `Edit selection, Edit` `Double-tap to activate` |
| More | `More selection actions` `Double-tap to activate` |

More menu: opening it announces `Pop-Up Window`. Items read `Repeat`, `Fade · 100%`,
`Arrange in Layers`, each with `Double-tap to activate`.

Screens: `11-selection-bar.png`, `12-selection-blend.png` (focus box on Blend),
`13-selection-more-menu.png`.

## 5. Sheet rows (Scene Stack, Layers tab)

| Row part | What TalkBack says |
| --- | --- |
| Row name + type (Weekly report) | `Weekly report, CARD · 100%` `Double-tap to activate` |
| Eye (visible) | `Hide Weekly report` `Double-tap to activate` |
| Lock (unlocked) | `Lock Weekly report` `Double-tap to activate` |
| G3 grip | `Reorder Weekly report` (no activate hint) |
| Hint line | `Hold the grip · drag the row · rows are 52 dp` |
| Board preset row (Artboard Frame) | `My first board, 402×874` `Double-tap to activate` |
| Phone preset row | `iPhone 15 Pro, 393×852` `Double-tap to activate` |

Screens: `09-sheet-row-name.png`, `10-sheet-row-grip.png`.

## Gaps and things to fix (found, not changed)

1. **Two unlabelled controls**: the theme button in the top nav and the right-edge asset tab
   (`AssetYardTab`) both announce `Unlabelled`.
2. **Label read twice** where `contentDescription` sits on a merged clickable that also holds visible
   text: Add (`Add, Add`), Tools (`Tools, Tools`), artboard strip chip, page pill, the five layer
   filter chips (`Filter layers by All, All`), and the selection bar buttons (`Delete selection,
   Delete`, `Blend selection, Blend`, `Edit selection, Edit`, `Rotate -15 degrees, -15°`).
3. **G3 reorder is not reachable with TalkBack**: the grip reads `Reorder <name>` but has no click
   action or custom accessibility action, and the hint tells the user to hold and drag. A TalkBack
   user has no way to move a row up or down.
4. **Library category chips do not announce selection**: the selected `Frame` chip reads only
   `Frame`.
5. **Canvas layers are not reachable by touch exploration**: the canvas exposes no nodes, so a
   TalkBack user cannot select a layer on the canvas. Selection was made from the Layers sheet row
   (which opens the inspector) for this check.

Not checked: the wrapped I5 badge, the remaining sheets (Styles / Motion / More tabs beyond the
texture chips, Boards sheet, Frame options, Find a control panel), multi-select bar and 1.5 font scale
with TalkBack.

Temporary tools were removed after the check: `com.example.ttsstub` uninstalled, default TTS set back
to `com.google.android.tts`, TalkBack service disabled (`enabled_accessibility_services` empty,
`accessibility_enabled` 0), app data reset to the fresh landing board.
