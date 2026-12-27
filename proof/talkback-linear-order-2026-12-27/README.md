# TalkBack linear swipe order on the canvas layers (1.1.6)

Device: Pixel 7 emulator, Android 15 (API 35), 1032×2236.
App: debug build 1.1.6 (code 8), `com.aistudio.inkstudio.mlabkx`.
Default board ("My first board"), 41 layers, nothing selected.
TalkBack 15.0.0.639625893. Same method as `proof/talkback-2026-12-26/README.md`: real
touchscreen events on `/dev/input/event2` (one-finger swipe right = next item, swipe left =
previous item) and a temporary debug TTS engine (`com.example.ttsstub`, logcat tag `TTSTUB`).

## What changed in 1.1.6 (canvas layer TalkBack nodes, `VectorCanvasView.kt`)

The 41 layer nodes are now one traversal group with a `traversalIndex` per layer, so linear
swipe reads them in the Layers panel order (top layer first). Each layer gets a box of at least
48dp × 48dp grown from its top-left corner (it was the layer rect, and rects under 2dp were
dropped). Compose removes a focus node whose box is fully covered by the box of a layer above
it; with the old code that removed `Nav Active Pill` (under `Nav Home`). With top-left grown
boxes every layer keeps a strip of its own.

## Result

`linear-sweep-1.1.6.txt` is the raw sweep: one swipe per line, text spoken by TalkBack.

- All 41 layers are reached by linear swipe. They form one block (swipes 14–54) with no other
  control in between.
- The order is the exact reverse of the layer list, that is the Layers panel order:
  `Nav Profile, Nav Boards, Nav Home, Nav Active Pill, Nav Bar, Tip Meta, Tip Title,
  Tip Eyebrow, Tip Banner, Lilac Pebble, Row Two Meta, Row Two Title, Row Two Icon, Row Two
  Row, Row One Meta, Row One Title, Row One Icon, Row One Row, See All, Recent Heading,
  Tasks Delta, Tasks Value, Tasks Label, Tasks Tile, Focus Delta, Focus Value, Focus Label,
  Focus Tile, Amber Spark, Weekly report, Avatar Initial, Amber Avatar, Greeting, Date,
  Battery Tip, Battery, Signal 4, Signal 3, Signal 2, Signal 1, Status Time`.
- Before the block: top bar and artboard chips (`Studio … Play interactive prototype preview`).
  After the block: `Open asset yard`, `Snap and grid controls`, the `Tap a layer to select`
  hint, then `Add`, page pill, `Tools`, and the bottom bar.
- The item just before the block is `Play interactive prototype preview` (swipe 13) and the
  item just after it is `Open asset yard` (swipe 55).
- Each layer reads: `Not selected, <name>, <TAG> layer, Button`, `Double-tap to Select
  <name>`.
- The two layers that were missing before are now in the sweep: `Battery Tip` (swipe 48)
  and `Nav Active Pill` (swipe 17).

## Checks after the change

| Check | Result |
| --- | --- |
| Accessibility node dump (TalkBack on) | 41 layer nodes |
| Touch on `Hello, Alex` | `Not selected, Greeting, TEXT layer, Button`; double tap says `Selected` |
| Touch on the top-right tip box | `Not selected, Battery Tip, RECT layer, Button` |
| Linear swipe to `Nav Active Pill` | `Not selected, Nav Active Pill, RECT layer, Button`; double tap says `Selected`, the pill gets a selection box and the selection bar opens (Edit / Blend / Delete) |

Screens: `01-nav-active-pill-focus.png` (focus ring on Nav Active Pill after linear swipe),
`02-nav-active-pill-selected.png` (Nav Active Pill selected), `03-greeting-focus.png`,
`04-battery-tip-focus.png`.

## Not checked

- Touch exploration on the `Nav Active Pill` strip itself picks `Nav Home`, because `Nav Home`
  is drawn on top of the pill. The pill is reached by linear swipe and by its Layers row.
- Swipe left (previous item) on this build was not repeated for every layer. The sweep above
  used swipe right (next item) only.

## Done after the check

TalkBack off, TTS stub uninstalled, default TTS set back to `com.google.android.tts`, app data
reset to the fresh landing board, emulator stopped.
