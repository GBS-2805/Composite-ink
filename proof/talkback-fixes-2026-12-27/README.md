# TalkBack re-check — Library chips and canvas layers (1.1.5)

Device: Pixel 7 emulator, Android 15 (API 35), 1032×2236.
App: debug build 1.1.5 (code 7), `com.aistudio.inkstudio.mlabkx`.
TalkBack: 15.0.0.639625893, turned on for the check with
`settings put secure enabled_accessibility_services`.
Same method as `proof/talkback-2026-12-26/README.md`: real touchscreen events on
`/dev/input/event2` so TalkBack handles them, and a temporary debug TTS engine
(`com.example.ttsstub`, logcat tag `TTSTUB`) to read the exact words TalkBack speaks.
After the check: TalkBack off, stub uninstalled, default TTS set back to `com.google.android.tts`,
app data reset to the fresh landing board, emulator stopped.

## 1. Library category chips now say when they are selected (gap 4)

Open Layers sheet → Library tab. The sub-tabs are Kits, Shapes, Images, Drive, Icons, Plug-ins, Frame.

| Chip | What TalkBack says |
| --- | --- |
| Kits (active tab) | `Selected. Kits` `Double-tap to toggle` |
| Shapes | `Not selected. Shapes` `Double-tap to toggle` |
| Images | `Not selected. Images` `Double-tap to toggle` |
| Drive | `Not selected. Drive` `Double-tap to toggle` |
| Icons | `Not selected. Icons` `Double-tap to toggle` |
| Plug-ins | `Not selected. Plug-ins` `Double-tap to toggle` |
| Frame | `Not selected. Frame` `Double-tap to toggle` |

Activating `Frame` (double tap) switches the panel to Frame, TalkBack says `Selected`, and the
chips now read `Selected. Frame`, `Not selected. Kits`, `Not selected. Shapes`.

Screens: `03-library-chip-frame-selected.png`, `04-library-chip-kits-not-selected.png`.

## 2. Layers are selectable on the canvas with TalkBack (gap 5)

Every visible layer on the active board now has an accessibility node in its on-screen bounds.
Nodes follow the draw order, so a touch on a spot focuses the top layer there. The node reads the
layer name, kind and selection state, and a double tap selects the layer the same way a canvas tap
does (one layer, or the whole group when the layer is grouped).

| Step | What TalkBack says |
| --- | --- |
| Touch `Hello, Alex` on the canvas | `Not selected. Greeting, TEXT layer. Button` `Double-tap to Select Greeting` |
| Touch `Weekly report` | `Not selected. Weekly report, CARD layer. Button` `Double-tap to Select Weekly report` |
| Double tap with `Greeting` focused | `Selected`; the selection bar (Delete / Blend / Edit) and the rotate controls appear |
| Touch `Hello, Alex` again | `Selected. Greeting, TEXT layer. Button` `Double-tap to Select Greeting` |

The accessibility tree lists all 41 layers of the default board (for example `Status Time, TEXT
layer`, `Signal 1, RECT layer`, `Weekly report, CARD layer`, `Nav Profile, TEXT layer`).
Hidden layers are not exposed on the canvas (they stay in the Layers sheet), and the nodes are
not created while a sheet is open or in focus mode.

Screens: `00-canvas-layer-focus.png`, `01-canvas-layer-selected.png`,
`02-canvas-layer-selected-refocus.png`.

## Not checked

- Selecting a grouped layer or a layer that is partly off-screen.
- TalkBack linear swipe order across all 41 canvas nodes (only touch exploration was checked).
- Other Library sub-tab rows (the Edit sub-tabs, Inspector / Colors, share the same chip code).

## Source changes

- `ui/sheets/WebStudioSheet.kt`: sub-tab chip semantics now include `selected = on`.
- `ui/canvas/VectorCanvasView.kt`: one semantics-only selectable node per visible active-board layer,
  clipped to the canvas, with `selected` state and a `Select <name>` click action.
- `app/build.gradle.kts`: 1.1.5, code 7.
