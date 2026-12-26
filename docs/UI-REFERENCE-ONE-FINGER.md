# One-finger mobile flow: research and recommendations

Mode: research only. No app code changed.
Builds on [UI-REFERENCE-AFFINITY-IPAD.md](UI-REFERENCE-AFFINITY-IPAD.md) and the ranked UI lists.
Status of the app facts: from the closing-pass screens; not re-measured in this pass.

## 1. What the research found (with sources)

| App | Mechanism | Fingers | Source |
|---|---|---|---|
| Procreate (iPad) | Sliders sit at the left edge. Grab the slider, move the finger away from the sidebar, then drag up/down for finer steps — the further away, the finer. | 1 | https://help.procreate.com/procreate/handbook/interface-gestures/gestures |
| Procreate Pocket | Brush sliders on the left. Hold the slider, drag sideways, then drag up/down for smaller increments. | 1 | https://help.procreate.com/pocket/handbook/interface-gestures/interface |
| Procreate / Pocket QuickMenu | 6-button radial. On iPad: tap to open, or touch-drag toward an option and release (no second tap). Dismiss by tapping off, continuing to paint, or picking. Pocket: double-tap to open. Shortcut is assignable. | 1 (iPad); double-tap (Pocket) | https://help.procreate.com/procreate/handbook/interface-gestures/quickmenu · https://help.procreate.com/pocket/handbook/interface-gestures/quickmenu |
| Procreate | Tap-and-hold actions: hold the active colour to swap with the previous colour; hold an unselected Paint/Erase/Smudge icon to carry the previous tool's brush settings over. | 1 | https://procreate.com/insight/2022/gestures |
| Adobe Fresco | A movable Touch Shortcut circle (lower left by default): press and hold while using a brush to switch to an alternate action (e.g. erase); double-tap locks it. Sliders: drag, tap either side of the thumb, double-tap to reset. | 1 | https://helpx.adobe.com/fresco/desktop/introduction/getting-started-with-user-interface.html |
| Lightroom mobile | Double-tap a slider to reset. Tap to either side of the thumb to step. Select and hold a tool to mute a group of edits; hold the photo to see before. iPad has a Left Handed Editing setting (edit controls on the left). | 1 for all listed; clipping preview needs 2 | https://helpx.adobe.com/lightroom/mobile/get-started/gesture-controls-in-lightroom-for-mobile.html · https://helpx.adobe.com/lightroom/help/work-with-lightroom-mobile-ios.html |
| Concepts | Tool Wheel: size, opacity and smoothing in a ring; tap a symbol or drag to adjust. Stroke-input behaviour per finger/stylus is configurable. Pan/zoom uses 2 fingers. | 1 for the wheel | https://concepts.app/en/manual · https://concepts.app/en/manual/settings |
| LumaFusion | Press-and-hold the Play button opens an incremental scrubber (finer/slower or faster). Swipe down/up on the preview marks In/Out. | 1 | https://lumatouch.clickhelp.co/articles/lumafusion-reference-guide-publication/gestures-table/a/h3_1836561690 |
| CapCut mobile | Select a clip, drag its edge to trim. Press and hold a clip, then drag to reorder. Zoom the timeline when cuts are close. | 1 (zoom is pinch = 2) | https://www.capcut.com/resource/how-to-edit-a-video-on-your-phone |
| FigJam for iPad | Tap an object → its toolbar appears. Long-press with one finger, then drag, to select many. Toolbar options can be placed left or right. Pinch zoom (2 fingers); undo/redo are 2/3-finger taps. | 1 for toolbar and long-press select | https://help.figma.com/hc/en-us/articles/4502073572247-FigJam-for-iPad |
| Figma (tablet concept) | Floating toolbars and a dock; 56 % more canvas space; enlarged controls for touch. | 1 | https://bw-figpad.webflow.io/ |
| Linea Sketch | 2-finger tap undo, 3-finger tap redo; a held finger while drawing toggles snapping. | 2 / 3 | https://linea-app.com/tips |
| Material 3 bottom sheets | Drag handle needs a 48dp hit target. With several stops, the handle must be tappable to cycle stops; scrim tap closes. Width full up to 640dp; 28dp top corners. Touch targets ≥48×48dp. | 1 | https://m3.material.io/components/bottom-sheets/guidelines · https://m3.material.io/components/bottom-sheets/specs |
| Affinity for iPad (previous pass) | Floating bars (49–50 pt), active studio filled chip (91×31 pt), values printed next to every control, panels reopen where left, Context toolbar changes with tool, Quick menu Ø385 pt, Command controller 182×170 pt. | 1 for panels and quick menu | https://affinity.studio/help/workspace-interface-ipad/ |

Not verified: Procreate Pocket gesture set beyond QuickMenu and sliders; DaVinci Resolve for iPad; Shapr3D's detailed touch model; any Linea "tool wheel" (reported as unverified, so not used here).

## 2. What this means for a phone (one finger, one hand)

The tablet references rely on three things we do not have: a wide canvas, a second hand, and a stylus. The patterns that still work on a 412 dp phone with one finger:

- **Sliders at the screen edge, with drag-away fine control.** Procreate and Lightroom both put the frequent adjustments at the thumb side and give fine control by moving the finger, not by opening a panel.
- **Hold-then-slide menus.** Procreate QuickMenu and Concepts Tool Wheel let one continuous press-drag-release pick an option. No open, move, tap sequence.
- **Tap-side step and double-tap reset.** Fresco and Lightroom make every value exact and recoverable with one finger.
- **Hold to compare or preview.** Lightroom and Fresco hold one element to see the "other" state while the finger stays down.
- **Hold-drag to reorder or select.** CapCut and FigJam use press-hold-drag on the thing itself.
- **Object toolbar that appears on selection.** FigJam shows a small toolbar only after selection, and lets the user choose its side.
- **Handle that also taps.** Material 3 requires a single-pointer alternative for every drag stop.

Multi-finger gestures (pinch zoom, 2-finger undo) are fine as shortcuts, but every action must also be reachable with one finger.

## 3. Ranked recommendations for Ink Studio

Ordered by value for the native app. "Fixes" names the user-visible problem; "why" says why the evidence supports it.

### 1. Hold-drag menu on the selection (compact radial or fan, ≤ 220 dp)
Press and hold the selected block (or the selection bar) → a 4–6 item radial opens under the finger → drag to a wedge → lift. Items: Edit effects, Duplicate, Link, Wrap, Delete, (Preflight). Release on the centre or outside = cancel.
- Fixes: every repeat action today is a trip to the selection bar or the Edit sheet; two-step open-then-tap flows.
- Why: Procreate's QuickMenu and Concepts' Tool Wheel prove the press-drag-release pick works with one finger; FigJam shows a selection toolbar can appear on selection. Affinity's version is 385 pt wide, so ours must be capped at about half the phone width.

### 2. Side sliders for the selected block's two most-used values (value visible on the track)
Two slim vertical sliders at the thumb edge over the canvas: e.g. Grain amount and Blur radius. Drag up/down to set; drag sideways first, then up/down, for fine steps (Procreate); tap the track to step; double-tap to reset (Fresco / Lightroom). Mirror the side for left-hand users (Lightroom Left Handed Editing).
- Fixes: opening the sheet for one tweak; sliders that jump past 50 %; no way back to default.
- Why: it removes the sheet from the most common edit, keeps the board visible (Affinity), and matches three sources in the same pattern.

### 3. Tap-side step, double-tap reset, long-press exact entry on every slider and value label
Tap left of the thumb = −1 step, right = +1 step (visible step: 1 % or 0.1). Double-tap the label = default. Long-press the number = inline keyboard entry.
- Fixes: values like 50 % that a finger slider cannot hit; "I lost my setting".
- Why: cheapest change in this list (every control already prints its value in our sheet) and documented in Fresco and Lightroom.

### 4. Press and hold to compare or preview
Hold the selected block = show it with effects off; release = back. Hold a blend chip (Screen, Overlay…) = temporary preview with the bounds clamped; tap = apply.
- Fixes: users cannot try an effect or compare before/after without Undo; accidental applies.
- Why: Lightroom (hold the photo = before; hold a tool = mute that group) and Fresco (hold the Touch Shortcut = alternate action) both use the hold gesture as a safe, one-finger "peek". Affinity's Brushes list gives the same idea statically.

### 5. Selection toolbar with a side choice
After a tap on a block, show one compact toolbar with the 3–4 actions for that block and its top values. A setting moves it to the left or right edge; it never covers the block.
- Fixes: buttons fixed at the bottom or top of the screen, away from the thumb; the selection bar competing with the Edit button.
- Why: FigJam shows the object toolbar on selection and lets the user pick its side; Lightroom's left-handed mode and Affinity's movable context toolbar show the same need.

### 6. Sheet handle that taps as well as drags (Material 3)
Make the drag handle a 48 dp target that cycles Half → Full → Half (and closes on the scrim). Keep drag, add tap. Add a single-pointer close.
- Fixes: the sheet only responds to precise drags; one-finger users get stuck when a chip or slider is in the way.
- Why: Material 3 requires a single-pointer alternative to drag for multi-stop sheets, and a 48 dp handle target.

### 7. Press-hold-drag to reorder blocks, with an edge auto-scroll
Press and hold a block until it lifts, then drag to its new position; auto-scroll at the edges.
- Fixes: no direct one-finger way to change block order.
- Why: CapCut uses press-hold-drag to reorder clips; FigJam uses press-hold-drag to select many. Works on the thing itself, no sheet.

### 8. A one-line hint capsule for the current selection
Bottom-centre, 35 pt tall, hides after a few seconds: "Hold: actions · Tap: edit" or "Hold the block to see it without effects".
- Fixes: hidden gestures are undiscoverable; today the app has no persistent explanation.
- Why: Affinity's status bar (464×35 pt) is exactly this, and every one-finger gesture above needs to be taught once.

## 4. Process recommendations (from the skills list)

1. **Name the slow, buggy and broken items first**, with `systematic-debugging` + `android-testing` on the emulator: one recorded reproduction per item. Do this before any of the UI work above, because the value order depends on which bugs cost users most.
2. **Track each fix in `verification-ledger`**: one passing emulator check per item (tap path + screenshot before/after).
3. **Use `android-mobile-frontend-design` (`fix` mode) for layout stress**: long labels, RTL mirroring of the side sliders and radial, 48 dp targets, IME above the sheet.
4. **Do not copy two-finger-only shortcuts as the only route** (pinch zoom, two-finger undo). Add a one-finger alternative, e.g. double-tap empty canvas = undo.
5. **Wire the requirement checks**: R4 = every frequent action reachable with one finger; R5 = every value editable exactly and resettable.

## 5. Not verified

- No app session was recorded in this pass; the problems named in "Fixes" come from the closing-pass screens and the Affinity analysis.
- Sources are official help pages and announcements; no gesture was measured on a device.
- Material 3 numbers are from the spec pages, not from our app's current implementation.
