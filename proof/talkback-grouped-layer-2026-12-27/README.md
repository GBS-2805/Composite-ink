# TalkBack check — grouped layer on the canvas (1.1.5)

Device: Pixel 7 emulator, Android 15 (API 35), 1032×2236.
App: debug build 1.1.5 (code 7), `com.aistudio.inkstudio.mlabkx`.
TalkBack: 15.0.0.639625893. Same method as `proof/talkback-2026-12-26/README.md`: real
touchscreen events on `/dev/input/event2` and a temporary debug TTS engine
(`com.example.ttsstub`, logcat tag `TTSTUB`).

This was the open item from `proof/talkback-fixes-2026-12-27/README.md`
("Selecting a grouped layer"). It works. No app code changed.

## Test group

The default board has no groups, so a group was put in the saved board on the device:
layers `Greeting` (TEXT) and `Weekly report` (CARD) both get `groupId = "grp_header"`,
and the project gets `{"id":"grp_header","name":"Header","parentGroupId":null,"collapsed":false}`.
The app was force-stopped, the board file replaced, and the app restarted on that board.

## Result

| Step | What TalkBack says |
| --- | --- |
| Touch `Hello, Alex` (grouped layer) | `Not selected. Greeting, TEXT layer. Button` `Double-tap to Select Greeting` |
| Touch `Weekly report` (same group) | `Not selected. Weekly report, CARD layer. Button` `Double-tap to Select Weekly report` |
| Double tap with `Greeting` focused | `Selected` |
| Touch `Hello, Alex` again | `Selected. Greeting, TEXT layer. Button` `Double-tap to Select Greeting` |
| Touch `Weekly report` | `Selected. Weekly report, CARD layer. Button` `Double-tap to Select Weekly report` |
| Touch `Amber Spark` (not in the group) | Not selected |

A double tap on one grouped layer selects the whole group, the same as a canvas touch.
The screen shows both members selected: one selection box around `Greeting` and
`Weekly report`, the bar says `2 SEL` and `2 LAYERS` with Edit / Repeat / Color / Fade /
Nudge / Copy / Delete / More. The Layers sheet row index confirms the two layers as
selected; no other layer was selected.

Screens: `00-grouped-layer-focus.png` (focus box on Greeting),
`01-group-selected.png` (both group members selected), `02-group-second-member-selected.png`.

## Done after the check

TalkBack off, TTS stub uninstalled, default TTS set back to `com.google.android.tts`,
app data reset to the fresh landing board, emulator stopped.
