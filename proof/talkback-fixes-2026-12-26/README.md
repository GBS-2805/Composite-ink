# TalkBack re-check — fixes for the 2026-12-26 gaps (1.1.4)

Device: Pixel 7 emulator, Android 15 (API 35), 1032×2236.
App: debug build 1.1.4 (code 6), `com.aistudio.inkstudio.mlabkx`.
TalkBack: 15.0.0.639625893, turned on for the check with
`settings put secure enabled_accessibility_services`.
Same method as `proof/talkback-2026-12-26/README.md`: real touchscreen events on
`/dev/input/event2` so TalkBack handles them, and a temporary debug TTS engine
(`com.example.ttsstub`, logcat tag `TTSTUB`) to read the exact words TalkBack speaks.
TalkBack was turned off, the stub was uninstalled, the default TTS was set back to
`com.google.android.tts`, and the app data was reset to the fresh landing board after the check.

## 1. Unlabelled controls (gap 1) — fixed

| Control | Was | Now |
| --- | --- | --- |
| Top-nav theme button (sun, 943,159) | `Unlabelled` | `Switch to light mode` `Double-tap to activate` |
| Right-edge asset tab (980,1037) | `Unlabelled` | `Open asset yard` `Double-tap to activate` |

Screens: `00-chrome-nav-theme.png`, `01-chrome-asset-tab.png`.

## 2. Doubled labels (gap 2) — fixed

| Control | Was | Now |
| --- | --- | --- |
| Add pill | `Add, Add` | `Add, open assets` `Double-tap to activate` |
| Tools pill | `Tools, Tools` | `Tools, open tools` `Double-tap to activate` |
| Artboard strip chip | `Switch to artboard My first board, 41 layers, My first board, 41` | `Switch to artboard My first board, 41 layers` `Double-tap to activate` |
| Page pill | `Page 1 of 1. Open pages sheet, 1 / 1` | `Page 1 of 1. Open pages sheet` `Double-tap to activate` |
| Filter chips | `Filter layers by All, All` (×5) | `Filter layers by All` / `Text` / `Shape` / `Block` / `Media`, each `Double-tap to activate` |
| Rotate -15 | `Rotate -15 degrees, -15°` | `Rotate -15 degrees` `Double-tap to activate` |
| Rotate +15 | `Rotate +15 degrees, +15°` | `Rotate +15 degrees` `Double-tap to activate` |
| Delete | `Delete selection, Delete` | `Delete selection` `Double-tap to activate` |
| Blend | `Blend selection, Blend` | `Blend selection` `Double-tap to activate` |
| Edit | `Edit selection, Edit` | `Edit selection` `Double-tap to activate` |
| More | `More selection actions` | `More selection actions` `Double-tap to activate` (unchanged) |

Screens: `02-artboard-chip.png`, `03-page-pill.png`, `04-add-pill.png`, `05-tools-pill.png`,
`06-filter-chips-all.png`, `07-selection-rotate-minus.png`, `08-selection-blend.png`,
`09-selection-more-menu.png`.

## 3. G3 grip reorder (gap 3) — fixed with TalkBack actions

The grip now gives two custom actions: `Move <name> up` and `Move <name> down`. Each one
is one undo step and announces the new place.

How it was run on the Layers tab (Scene Stack, half sheet):

1. Focus the grip on the `Nav Boards` row (900,1960). TalkBack says
   `Reorder Nav Boards` `Actions available, use Tap with 3 fingers to view`.
2. Three-finger tap opens the TalkBack menu. The first item is `Actions. In list`.
3. Double-tap `Actions`. The list shows `Move Nav Boards up. In list` and
   `Move Nav Boards down. In list`.
4. Double-tap `Move Nav Boards up`. TalkBack says `Moved Nav Boards to 1 of 41`, then
   returns to `Reorder Nav Boards` `Actions available…`. The Layer list now shows
   `Nav Boards` above `Nav Profile` (it was below before).

Screens: `10-grip-talkback-menu-actions.png`, `11-grip-actions-move-up-down.png`,
`12-grip-moved-result.png`.

## Not changed (still open from the first check)

- Library category chips still do not announce selected state (gap 4).
- The canvas still exposes no accessibility nodes, so a layer is selected from the
  Layers sheet row for TalkBack (gap 5).

## Not checked in this re-run

- `Move … down` by TalkBack (shown in the Actions list, not activated).
- Multi-select bar (`SelectionActionItem` also moved to a single label, not spoken checked).
- TalkBack at 1.5 font scale and other sheet tabs; the earlier list still applies.

## Source changes

- `ui/components/WebBoardChrome.kt`: label for the top-nav theme button and `AssetYardTab`.
- `ui/components/CanvasToolPop.kt`: `DockPill` takes a `description` and clears the child text.
- `ui/components/ArtboardSwitcherStrip.kt`, `ui/components/PageChrome.kt`: one label per chip.
- `ui/components/SceneStackSection.kt`: filter chip labels; grip custom actions.
- `ui/components/EditorChrome.kt`: selection bar and `SelectionActionItem` single labels.
- `ui/canvas/CanvasRotateHud.kt`: rotate buttons single labels.
- `viewmodel/StudioViewModel.kt`: `reorderLayer` announces the new place.
- `app/build.gradle.kts`: 1.1.4, code 6.
