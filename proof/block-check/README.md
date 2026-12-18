# Block catalogue check and floorless layout proof (2026-12-17)

## Shared-preview sweep + atom edit check (2026-12-18)

Every block drop is now live HTML. `StudioViewModel.dropCatalogueItemOnCanvas`
looks the item up with `HtmlBlockCatalogue.find` and calls `dropHtmlBlock`;
`promoteBenchBlockToCanvas` uses the same function. The static native renderer
is kept only for thumbnails, the Bench preview and old saved static nodes.
The 584 catalogue items split into 217 items with their own HTML page and 367
items that load the shared bundled React preview page
(`web/block-preview.html?id=<id>&w=420`). The 220 standalone page files include
3 page ids that are not in the 584 item list.

`tools/block_check.py` gained:

- `--catalogue {standalone,shared,all}` (default `standalone`): `shared` checks
  the 367 shared-preview items through the same URL the app loads; the tool
  waits for the shared preview to mount before it checks.
- `--edit-check`: applies one real atom edit through the app engine config in
  the live page and verifies the DOM. It tries up to 5 text atoms first (same
  `fp`/`tag` text path as the inline editor), then a CSS `outline-color` edit
  through the engine rule path on up to 5 atoms. Apply and read run in one JS
  task, so a block whose own timer/animation rewrites its text cannot overwrite
  the edit before it is verified. Blocks with only the `bg` atom are reported
  as `no atoms`, not failed.
- Folded controls that the author took out of the tab order (`tabindex="-1"`)
  and that sit under their own component are recorded as `OWN_CLIP`, not
  `COVERED` (Action node: the 4 fan buttons sit under the card until hover).

Command:

```
python3 tools/block_check.py --catalogue shared --edit-check --max-overlays 0 \
    --workers 4 --out proof/block-check/shared-preview-2026-12-18.json \
    --label shared-preview-2026-12-18
```

Result (`shared-preview-2026-12-18.json`): **367 blocks, 0 failed, 367 passed**,
2 default overlays, 0 trigger overlays opened (max-overlays 0). Edit check:
**258 edited ok (221 text, 37 colour), 109 no atoms, 0 failed**.

The first sweep reported 9 blocks; each was re-checked and the JSON holds the
final 367 results:

- 7 edit-probe false negatives, caused by the probe and fixed in the tool, not
  by block edits: `beui-agent-progress` (live timer rewrote its text),
  `reactbits-rotatingtext` and `reactbits-swipetoast` (their own animation
  cleared the text), `reactbits-circularcarousel` (element re-rendered),
  `reactbits-statusmark`, `bencho-palette`, `bencho-aspect` (icon colour uses
  `color`, not CSS rule override of `color`). All 7 passed with the synchronous
  read and retry probe.
- `reactbits-lanyard`: CDP `TimeoutError` during the 4-worker sweep; passed
  with `--workers 1` (24 s).
- `bencho-action-node`: 4 folded fan buttons recorded as `COVERED(div.nod-top)`;
  the component CSS says the card paints over the fan at rest by design and the
  buttons are `tabindex="-1"` until hover. The check now records them as
  `OWN_CLIP`; the block passes, and its text atom edit passes.

Re-checks used `--resume --only <id> --workers 1|2` after removing the flagged
entry from the JSON. The edit check sets the engine config directly in the
page (the same path the inline editor saves); the real tap on the ATOMS pill,
HUD text edit and DOM check on the device are in
`proof/emulator-check/README.md` (Flow 4).

## Step 6: repeatable check + baseline

Script: `tools/block_check.py`. It drives the live block WebViews in the app
over CDP on emulator-5554, injects the app's `BLOCK_ATOMS_ENGINE_JS`, settles
each block at its reported `natH`, then checks clipped atoms and failing
controls. `--engine-rev HEAD` runs the engine from a git revision.

```
python3 tools/block_check.py --workers 4 --engine-rev HEAD \
    --out proof/block-check/baseline.json --label baseline-325floor
python3 tools/block_check.py --workers 4 \
    --out proof/block-check/after-floorless.json --label after-floorless \
    --compare proof/block-check/baseline.json
```

| run | engine | blocks | failed | natH = 325 | min natH |
|---|---|---|---|---|---|
| `baseline.json` | `HEAD` (794978d, 325 px floor) | 220 | 3 | 79 | 325 |
| `after-floorless.json` | working tree (no floor) | 220 | 3 | 0 | 48 |

Same 3 failures before and after, no new failures:

- `beui-liquidity-heatmap`: 18 heatmap buttons at x=-26 (OFFBOX), page zooms
  to 548 x 730 for natH 692.
- `beui-swipeable-list`: Done/Pin/Later buttons sit under the row content
  (swipe actions revealed by drag).
- `beui-timeline`: carousel buttons at x=-633/-381/-128 (OFFBOX), page zooms
  to 1406 x 1904.

Height changes: 85 blocks changed natH (80 shorter, 5 taller). 67 changed by
more than 40 px, e.g. `beui-morphing-search` 325 -> 48,
`beui-overflow-actions` 325 -> 50, `beui-command-palette` 325 -> 72,
`beui-bottom-sheet` 325 -> 96, `beui-popover` 325 -> 96,
`beui-date-range-picker` 325 -> 96, `beui-alert` 325 -> 251,
`blocksso-dialog-02` 325 -> 296, `blocksso-command-menu-03` 325 -> 408.

## Step 4: remove the 325 px layout floor

- `BlockAtomsEngine.kt`: `natHeight()` has no 325 floor; the beUI demo wrapper
  `min-height: 240px` is cleared too (`#root > div[style*="min-height: 240px"]{min-height:0}`).
  Fixed panels grow the height to `max(fr.height, fr.bottom)`; inset-0
  backdrops measure their visible children.
- The WebView keeps a 325 CSS layout viewport (`LAYOUT_MIN_HEIGHT`) for
  vh-sized block code (bottom sheets, snap panels); the node box clips that
  viewport to natH, so short blocks show only their content. Checked with
  `beui-bottom-sheet`: closed natH 96, opened sheet natH 326 -> 327 with the
  panel at 196..327 (visible, not clipped).
- `StudioViewModel.kt`: node height follows natH >= 1 with min 8 dp and 1 dp
  tolerance (was natH > 40, min 48 dp, 4 dp tolerance).
- Build: `./gradlew testDebugUnitTest assembleDebug` passed; APK installed.

## Step 3: atom positions after height changes

`beui-bottom-sheet` on a 2-block board (`step3-*.png`):

1. Launch: node 0 is 96 CSS tall (66 dp), atom overlay boxes match.
2. Tap "Open bottom sheet" (live touch): node grows to ~340 CSS, sheet renders
   inside the node (`step3-02-sheet-open.png`).
3. ATOMS mode: dashed boxes sit on the trigger, handle, "Quick actions",
   description and "Share" after the resize (`step3-03-atoms-mode.png`).
4. Tap "Quick actions" inside the opened sheet: HUD opens with that text
   (`step3-04-atom-hud.png`). Edit to "Sheet" + Done: DOM H2 becomes "Sheet",
   natH 340 -> 352, atom box follows the reflow (`step3-08-after.png`).

## Step 1: re-tests

- Table swipe (`beui-table`): real horizontal swipe inside the scroller moved
  `scrollLeft` 0 -> 209.5 (max 210); screenshot shows Role/Status/MRR columns
  (`step1-02-table-swiped.png`).
- Date pick (`beui-date-range-picker`): calendar opens; day 15 (enabled) tap
  changes the label "Dec 17, 2026" -> "Dec 15, 2026" (`step1-06-date-day15.png`).
  Day 20 is `disabled` in the block (max date = today, Dec 17 2026), so it
  cannot change the label; that is the block's own rule.
- `blocksso-dialog-10` Cancel: time list opens and paints over the Cancel
  button (listbox x 340..484, Cancel x 341..405). First Cancel tap only
  dismisses the open list; second tap closes the dialog (natH 632 -> 325,
  dialog removed, `step1-11`/`step1-12`). With the list closed, one tap
  cancels.

## Step 2: real atom edits

All through the ATOMS pill + HUD Done on the installed APK; DOM checked over
CDP after Done.

| block | atom | before | after (DOM) |
|---|---|---|---|
| `beui-bottom-sheet` | sheet heading | Quick actions | Sheet |
| `blocksso-login-02` | heading | Log in or create account | Welcom |
| `blocksso-table-01` | cell | Project Alpha | Omega |
| `blocksso-onboarding-02` | heading | Set up your workspace | Workspac |

Note: `adb shell input text` dropped the last character on two edits
("Welcom", "Workspac"); the edits themselves applied and reflowed. The
`blocksso-command-menu-03` attempt opened the piece inspector for the search
input atom instead of a text HUD, so it was not used for a text edit.

## Open-overlay pass (2026-12-17, same day)

`tools/block_check.py` now also opens overlays and checks them in the open
state. Overlays that are open by default (dialogs, command menus, autoplay
popups) are covered by the resting check and counted with `default_overlay`.
For trigger overlays, the script finds visible, hit-testable triggers
(`aria-haspopup`, `aria-expanded`, `role=combobox`, or safe labels like
Open/Show/Choose/Options/Edit), hovers first (hover popovers), taps with a
touch event, detects the new overlay, settles natH, runs the same clipped-atom
and failing-control check in the open state, then closes with Escape (click
outside, reload as fallbacks). Up to `--max-overlays` (default 2) per block.

```
python3 tools/block_check.py --workers 4 \
    --out proof/block-check/overlays-open.json --label overlays-open
```

Result: 220 blocks, 13 failed, 19 blocks with a default-open overlay,
59 trigger overlays opened (17 listbox, 16 menu, 15 dialog, 9 open, 2 fixed).
43 other triggers were tapped but opened no new overlay.

Resting failures (5): the 3 from the earlier run (`beui-liquidity-heatmap`,
`beui-swipeable-list`, `beui-timeline`) plus 2 newly flagged after the
scrollable-ancestor rule was corrected (it now needs overflow auto/scroll,
a real scroll range and a box that intersects the visible box, and reads
pointer-events from the element itself):

- `beui-bump-chart`: atoms at x=-20 (layer cards off the left edge).
- `beui-price-target-fan`: axis labels at y=-22..-101 (above the top edge).

Open-state failures (8 blocks, 11 overlays). In every case the open overlay is
clipped because natH does not include it:

- `beui-drawer` Open left / Open right: side drawer is 325 tall but natH stays
  96 (its fixed top:0;bottom:0 panel is treated as an inset backdrop).
- `beui-popover` Edit profile: popover at y=154..310, natH 96, inputs and text
  OFFBOX. Hover me: popover at y=-78..68, clipped at the top.
- `beui-select` Next.js: listbox at y=76..222, natH 96, options OFFBOX.
- `blocksso-ai-01` Add attachments, `blocksso-ai-02` GPT-5 MAX,
  `blocksso-ai-03` model menus, `blocksso-ai-04` Add attachments: absolute
  menus/lists start at y=112..258 with natH 118..258; lower items OFFBOX.
- `beui-command-palette` Open command palette: natH 310 (fixed wrapper
  bottom-4) while the footer button "Clear recent" ends at 319.

Overlay pass fixes made while adding it: open menus/selects put a plain fixed
full-viewport click-catcher over the page; a control hit behind it is now
classified BEHIND_OVERLAY (not a failure). Popover inputs restore
pointer-events:auto under a none wrapper, so pointer-events is read from the
element itself.

## Open-state fit fix (2026-12-17, same day)

`BlockAtomsEngine.kt` (`natHeight()`) now grows the block height to hold open
overlays instead of only the flow content:

- A `position:fixed` layer with `top:0;bottom:0` is a backdrop only when it
  also spans `left:0;right:0`. A full-height side drawer (narrower) counts as a
  panel, so `beui-drawer` grows from 96 to 328.
- Fixed portal wrappers are often `0x0` or shorter than the panel inside
  (popper layers, dialogs inside a fixed box): their visible children count
  too, so the command-palette footer and Radix popovers are included.
- Absolute overlay roots (`role=dialog/alertdialog/listbox/menu/tooltip`) that
  live inside the page count as well (`beui-select` 96 -> 222,
  `blocksso-ai-01..04` menus 118..258 -> 198..320).
- Boxes are clamped by overflow-hidden/auto ancestors and by the viewport so
  scrolled or sliding content (bottom sheet) cannot feed back into the height;
  own height is still counted so a tall centred dialog (blocksso-dialog-10)
  keeps its 632.
- A top-side popover that lands above the page (`beui-popover` "Hover me" at
  y=-78) gets its portal host shifted down by 78 px so the panel starts at
  y=0; the height becomes 146. Panels that fit are not touched (animation
  transforms stay with framer-motion).

`--compare` now also reports open-overlay counts, fixed/new open failures and
changed open-overlay heights.

Full re-run (`overlays-open-fixed.json`, 4 workers, ~11 min) against the
previous run (`overlays-open.json`):

- 220 blocks, 5 failed (was 13). No new failures.
- 59 trigger overlays opened (same count), 59 pass (was 48 pass / 11 fail),
  19 default overlays.
- Fixed blocks: `beui-command-palette` (natH 333), `beui-drawer` (328),
  `beui-popover` (Edit profile 238, Hover me 146), `beui-select` (222),
  `blocksso-ai-01` (240), `blocksso-ai-02` (275), `blocksso-ai-03` (229, 198),
  `blocksso-ai-04` (320, 272).
- Open-overlay heights changed on 13 overlays (`beui-bottom-sheet` 328 -> 325;
  the rest are the fixed blocks above).
- Resting heights changed on 3 blocks, all still passing: `beui-combobox`
  128 -> 357 (default-open listbox now included), `blocksso-onboarding-01`
  534 -> 535, `blocksso-onboarding-02` 638 -> 639.
- Remaining resting failures (5, unchanged): `beui-bump-chart`,
  `beui-liquidity-heatmap`, `beui-price-target-fan`, `beui-swipeable-list`,
  `beui-timeline`.

Full re-run after the popover resize fix (`overlays-open-resize.json`, 4
workers, ~10 min) against `overlays-open-fixed.json`:

- 220 blocks, 5 failed (the same resting failures above), 215 passed.
- 59 trigger overlays opened, 59 pass (0 failed), 19 default overlays.
- No new failures and no fixed failures.
- Resting heights changed by 1 px on 2 passing blocks
  (`blocksso-onboarding-01` 535 -> 536, `blocksso-onboarding-02` 639 -> 638).
- Open overlay height changed on 1 overlay: `beui-command-palette` Open command
  palette 333 -> 334 (still passes).
- Date-picker overlay labels differ because the run date is now Dec 18.

## Remaining resting failures fixed (2026-12-18)

- `beui-bump-chart`, `beui-liquidity-heatmap`: the 280 px demo wrapper was not
  covered by the engine's `min-height` strip/width rule, so the flex child kept
  its 560/576 px min-content width and overflowed both sides. `BlockAtomsEngine.kt`
  now applies the same `min-height:0`, `min-width:0`, `max-width:100%` rule to
  `min-height: 280px` wrappers. Both blocks fit 520 and their inner plots scroll
  horizontally.
- `beui-price-target-fan`, `beui-timeline`: content is clipped by a component
  `clip-path: inset(0)` (digit roll, draggable carousel). `block_check.py` now
  treats `clip-path` as own clipping, and off-box controls inside an own-clipped
  ancestor count as `OWN_CLIP` instead of failing.
- `beui-swipeable-list`: the swipe action buttons sit in an `inert` /
  `aria-hidden` tray behind each row until swiped. The check now skips controls
  inside `[inert]` (counted as passive).

### Review follow-up (2026-12-18)

A fresh review checked the live pages of the five blocks: the price-target-fan
digits are a clipped digit roll, the timeline cards are a draggable carousel
clipped by `clip-path: inset(0)`, and swiping a swipeable-list row removes
`inert`. The rules do not hide those reachable controls, and `block_check.py`
is now tighter so they cannot hide real overflow:

- `clippedByOwnBox` checks only the requested axis (the old `overflow`
  shorthand leaked the other axis) and requires the element to cross the
  clipping ancestor's box.
- An off-box control counts as `OWN_CLIP` only when every off-box axis is
  explained by its own clipping.
- The `[inert]` skip comment now says only `inert` (the check never used
  `aria-hidden`).

The 280 px wrapper rule is the same rule as the 240 px wrappers: the two
fixed charts now fit 520, and 3 blocks' heights drop from the 280 wrapper
floor: `beui-heat-calendar` 280 -> 236, `beui-returns-calendar` 280 -> 234,
and `beui-price-target-fan` 328 -> 303.

Full re-run after the review (`overlays-open-review.json`, 4 workers, ~10.5
min) against `overlays-open-allpass.json`:

- 220 blocks, 0 failed, 220 passed.
- 61 trigger overlays opened, 61 pass, 0 failed; 19 default overlays.
- No new failures; the 5 resting failures stay fixed.
- Height difference from the previous run on 3 animated blocks:
  `blocksso-login-01` 367 -> 368, `blocksso-onboarding-01` 535 -> 536,
  `blocksso-onboarding-02` 638 -> 640.

Full re-run (`overlays-open-allpass.json`, 4 workers, ~10 min) against
`overlays-open-resize.json`:

- 220 blocks, 0 failed, 220 passed.
- 59 trigger overlays opened, 59 pass, 0 failed; 19 default overlays.
- No new failures; the 5 resting failures are fixed.
- Resting heights changed on 6 passing blocks: `beui-heat-calendar` 280 -> 236,
  `beui-price-target-fan` 328 -> 303, `beui-returns-calendar` 280 -> 234,
  `beui-text-animation` 164 -> 136 (animated text), `blocksso-login-01`
  368 -> 367, `blocksso-onboarding-01` 536 -> 535.
- Open overlay heights changed on 2 passing overlays: `beui-avatar-group` Show
  4 more members 113 -> 107, `beui-command-palette` Open command palette
  334 -> 333.

## Device check on the emulator

`app-debug.apk` was built and installed on `emulator-5554` (1080 x 2400), then
each fixed block was opened on a fresh single-block board (artboard 390 x 560,
node width 360):

| Block | Trigger | Overlay box (520 CSS px) | WebView rest -> open | Text edit | Overlay after Done |
| --- | --- | --- | --- | --- | --- |
| `beui-popover` | Edit profile | dialog 147,82..435,238 | 71,597..1010,769 -> ..1027 | Dimensions -> Sizing | open at 147,82..435,238 |
| `beui-drawer` | Open left | dialog 0,0..320,328 | 71,597..1010,769 -> ..1186 | Drawer -> Menu | open at 0,0..320,328 |
| `beui-select` | Next.js | listbox 148,76..372,222 | 71,597..1010,769 -> ..999 | Astro -> Svelte | open at 148,76..372,222 |
| `beui-command-palette` | Open command palette | dialog 16,60..504,336 | 71,597..1010,727 -> ..1204 | Go to Home -> Home | open at 16,60..504,336 |

Every overlay sits inside the 520-wide viewport and the node WebView grows to
cover it. In atoms mode a tap on overlay text opens "Edit block text"; after
Done the overlay stays open and shows the new label. The measurements and DOM
text are in `device-overlays.json`; each block has `-open`, `-atoms`,
`-tap-text` and `-edited` screenshots.

The first device run found that `beui-popover` text tapped the panel instead:
the painted `absolute inset-0` panel is collected as a `box` atom after the
labels, so the atom hit test picked the panel and opened the Inspector.
`CanvasGestures.kt` now prefers a non-box atom under the finger and falls back
to the box only when no label, icon or input is hit
(`atomModeTapOnTextOverPaintedPanelPicksText`).

## Restart persistence check

After the device check above, each block was edited in its open overlay again
(`Dimensions -> Sizing`, `Drawer -> Menu`, `Astro -> Svelte`,
`Go to Home -> Home`), then the app was force-stopped and started again without
rewriting the board file. For all four, the board file already stored the new
text in `atomEdits`, and opening the overlay again after the restart showed the
new label and not the old one:

| Block | Saved atom edit | Overlay after restart | Text after restart |
| --- | --- | --- | --- |
| `beui-popover` | `p` "Dimensions" -> "Sizing" | dialog 147,82..435,238 | Sizing, no Dimensions |
| `beui-drawer` | `h2` "Drawer" -> "Menu" | dialog 0,0..320,328 | Menu, no Drawer |
| `beui-select` | `span` "Astro" -> "Svelte" | listbox 148,76..372,222 | Svelte, no Astro |
| `beui-command-palette` | `span` "Go to Home" -> "Home" | dialog 16,60..504,336 | Home, no Go to Home |

Details and DOM text are in `device-restart.json`; the open overlay after each
restart is in `device-<block>-restart.png`.

The `beui-popover` panel first opened 72 px too low after the restart
(147,154..435,310). It was measured when the demo wrapper still had its
`min-height: 240px` (trigger top 100 instead of 28). The popover only
re-measures on trigger size changes, scroll or resize, and a restarted board
already has the saved node height, so the WebView does not resize. The engine
now dispatches a window `resize` after injecting the `min-height` strip
(`BlockAtomsEngine.kt`). On the next restart the panel opened at
147,82..435,238 with the saved "Sizing" text, and the WebView grew to 1027 as
before. The plugin check (`block_check.py --no-launch --workers 1` over these
four blocks) still passes: 4 blocks, 6 trigger overlays.

Re-run on the new APK: `beui-drawer` opened at 0,0..320,328, `beui-select` at
148,76..372,222, and `beui-command-palette` at 16,60..504,336 (centered in the
336-high viewport; the 1.8 s sample read 16,59..504,331 while the node height
was still settling). All three kept the saved text ("Menu", "Svelte", "Home")
and the old text was gone.

## Canvas rest fixes (2026-12-18)

The canvas check of the five blocks found three rest-state issues. Two are
fixed in `BlockAtomsEngine.kt`:

- `beui-bump-chart`, `beui-liquidity-heatmap`: the plot is a fixed-width chart
  (560 / 576 px) inside an `overflow-x-auto` scroller (464 px), so the right
  edge was cut until the node was selected and swiped. `fitWide()` now scales
  the single fixed chart child down to the scroller width when the overflow is
  at most 25% (transform scale, scroller overflow hidden, height shrunk). It
  applies only when the child holds a large SVG plot (at least half the child
  width and 40 px tall), so tables and toolbars stay unchanged. bump-chart
  560 -> 464 (0.829), liquidity-heatmap 576 -> 464 (0.806). The full chart and
  price axis show at rest with no horizontal scroll. The same rule fits
  `beui-sankey-chart` (512 -> 464, height 428 -> 383).
- `beui-swipeable-list`: the gray strip under the footer was the card's
  `shadow-2xl` cut at the node box. `shadowBleed()` adds the downward reach of
  a large drop shadow (48 px or more, non-fixed, unclipped) on an element
  flush with the page bottom to natH (capped at 80 px): swipeable-list
  411 -> 474, so the shadow fades out naturally. The ghost row text ("Finalize
  the announcement copy" between rows 2 and 3) is still visible on the
  emulator. A software WebView layer removed it but made all live blocks blank
  on a real device, so that change was reverted and the live WebView keeps
  its hardware layer. Swiping the first row works (Trash is revealed).
- `beui-price-target-fan`, `beui-timeline`: no change.

Canvas screenshots were recaptured at rest on `emulator-5554` (artboard
390 x 560, node width 360): `canvas-bump-chart.png`,
`canvas-liquidity-heatmap.png`, `canvas-price-target-fan.png`,
`canvas-swipeable-list.png`, `canvas-timeline.png`. All five WebViews are
939 px wide: bump-chart 496 CSS (894 px), liquidity-heatmap 596 CSS
(1074 px), price-target-fan 548 px, swipeable-list 474 CSS (856 px), timeline
1270 px. `canvas-swipeable-list.png` shows the current hardware-layer render,
including the ghost row text. The old `*-after-swipe.png` shots were removed.

Full re-run on the final build (`overlays-open-restfit2.json`, 4 workers)
against `overlays-open-review.json`: 220 blocks, 0 failed, 220 passed, 19
default overlays, 58 trigger overlays opened (0 failed). `beui-cylinder-carousel`
passes (548, unchanged) and `blocksso-table-01` passes (350, unchanged).
Height changed on 8 blocks: bump-chart 537 -> 496, liquidity-heatmap
692 -> 595, sankey-chart 428 -> 383 and candlestick-chart 472 -> 452 (the
same SVG chart fit rule), swipeable-list 411 -> 474 (large bottom shadow),
plus three animated blocks that move between runs: text-animation 136 -> 164,
onboarding-01 536 -> 535, onboarding-02 640 -> 637. `beui-price-target-fan`
(303 CSS, 548 px) and `beui-timeline` (704 CSS, 1270 px) are unchanged.

## Emulator issues fixed (2026-12-18, later)

Fixes for the issues listed after the emulator interaction test:

- **Stale repaint after an atom edit.** `natHeight()` appended and removed
  `<style id="lk-measure">` in `<head>` on every report. That fired the
  engine's own MutationObserver, which scheduled another report: an endless
  140 ms report loop (36 head mutations in 3 s at rest) that kept the WebView
  busy and delayed the paint. The measure style is now created once and
  toggled with `disabled`; `#ink-edits` and `#ink-color-vars` text is only
  written when it changes. At rest the page now shows 0 mutations in 3 s.
  `LiveBlockWebSurface` also applies the config as soon as the engine script
  is in the page (the 180 ms delay is gone). After Done, the DOM text and the
  painted heading both read "Queue ready" in the first screenshot after the
  tap (about 1.6 s on the emulator, and the screenshot itself takes ~0.7 s);
  before the fix the old "Priority queue" text was still on screen ~4 s
  later. Screenshots `26-right-after-done.png` and `27-done-next-frame.png`
  in the workspace `screenshots/` folder; the saved edit also survives a
  force-stop and restart.
- **Swipeable-list ghost row ("9:41").** Tailwind `isolate` +
  `overflow-hidden` + rounded corners on the row wrapper made the WebView
  compositor paint row 1 text outside its clip box in the gap between rows 2
  and 3. `fixIsolatedClips()` in the engine adds `will-change: transform` to
  elements with computed `isolation: isolate`, hidden/clip overflow and a
  border radius, so the rounded clip rasterises per layer. The ghost is gone
  at rest, after the edit, after a row swipe and after a restart
  (`canvas-swipeable-list.png` recaptured; `29-row-swipe.png`). Row drag
  still reveals Later/Trash. This supersedes the open ghost note above.
- **Edit HUD under the top chips.** The HUD was drawn inside the canvas layer
  at 118 dp, under the CANVAS chip. It is now `CanvasTextEditHud` in
  `MainActivity`, drawn above every canvas chip and wheel, and placed 10 dp
  under the artboard tag row. Screenshots `24-hud-clear.png` and
  `25-hud-typed.png`.
- **Jump to the home screen.** A swipe that starts in the bottom gesture zone
  (navigation_mode=2, gesture navigation) is taken by Android as Home, for any
  app. Reproduced with `input swipe 540 2340 540 1100 300`: the launcher comes
  to the front, with no crash in the logcat crash buffer. Taps and drags
  inside the canvas keep the app in front. Not an app bug.
- **ATOMS pill under the CANVAS chip / artboard clip.** The pill was drawn
  inside the artboard `clipToBounds` box at block top-left +30/-30 dp, so on
  a block at the top of the artboard its top half was cut by the artboard
  edge and the CANVAS chip covered the rest. It is now `CanvasAtomsPill` in
  `MainActivity`, drawn above the canvas chrome and outside the artboard
  clip. `atomsPillPlacement()` keeps the pill 30 dp right and 30 dp above
  the block top-left, clamped inside the canvas and 10 dp under the artboard
  tag row (same guard as the edit HUD). The pill box is the drawn pill size
  (52 x 24 dp), and the gesture hit box in `CanvasGestures.kt` uses the same
  placement. On emulator-5554 with `beui-swipeable-list`: CANVAS text bottom
  527 px, ATOMS pill top ~567 px (10 dp gap), pill fully visible inside the
  artboard; tapping the pill enters ATOMS mode (dashed atom boxes, pill
  hides). Screenshots `30-atoms-pill-fixed.png` and
  `31-atoms-mode-from-pill.png` in the workspace `screenshots/` folder.
  `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` passed.
- **ATOMS pill on a rotated or right-edge block.** First test on the old
  placement: a block rotated -45 degrees put the pill on the rotated block
  body, and a tap on the pill went to the live WebView and missed (no ATOMS
  mode). The pill overlay now anchors to the top-left of the block's rotated
  screen bounding box (same rotation rule as the selection box), so it stays
  off a rotated block. `atomsPillContains()` is also checked before live
  WebView touch routing in `VectorCanvasView`, so a tap on the pill always
  opens ATOMS mode even when the pill sits over the block. Right-edge blocks
  use the same clamp: the pill stays 8 dp inside the right canvas edge.
  Emulator checks with `beui-swipeable-list`, block selected and pill tapped:
  rotation 20, rotation -45, block at x=300 (360 wide, past the artboard
  right edge) and block at x=200 (190 wide, at the artboard right edge) all
  show the pill fully visible, clear of the CANVAS chip and canvas edges, and
  the pill tap enters ATOMS mode (ATOMS pill hides, atom text nodes show).
  Screenshots `32-atoms-pill-rotated-fixed.png`,
  `33-atoms-pill-right-edge-fixed.png` and
  `34-atoms-pill-right-fit-fixed.png` in the workspace `screenshots/`
  folder. `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` passed.

Full re-run on the final build (`overlays-open-postfix.json`, 4 workers,
15.5 min) against `overlays-open-restfit2.json`:

- 220 blocks, 0 failed, 220 passed, 19 default overlays, 61 trigger overlays
  opened (0 failed).
- No new failures. 4 blocks changed rest height: candlestick-chart 452 -> 472
  (it now renders at full width with no horizontal scroller),
  blocksso-login-01 368 -> 366, blocksso-onboarding-01 535 -> 533,
  blocksso-onboarding-02 637 -> 639 (the last three are animated tickers
  that move +-2 px between runs). 2 overlays changed height:
  beui-avatar-group Show 4 more members 107 -> 113 and beui-command-palette
  Open command palette 333 -> 332 (both pass).
- `./gradlew testDebugUnitTest` passed.

## 2026-12-18 re-run after hidden-atom fix

Full 220-block live-page check (`overlays-open-2026-12-18.json`, 4 workers,
finished in two parts because the cloud runner restarted at block 99; resumed
with `--resume`, same file) on the debug APK with md5
`9839a24dc46972ec2a976848fab55c4d` (`blockAtoms.js` now skips atoms covered by
other content):

- 220 blocks, 0 failed, 220 passed, 19 default overlays, 59 trigger overlays
  opened (0 failed).
- Compared with `overlays-open-postfix.json`: same 220 block ids, 0 status
  changes, no clipped atoms or failing controls. Two trigger overlays opened in
  the 18:41 run were not detected as opened this run (`beui-agent-activity`
  "Completed 6 steps", `beui-context-menu` right-click/long-press trigger);
  both blocks still pass the resting check. Rest heights differ only by the
  known +/-2 px animated tickers (blocksso-login-01 366 -> 368,
  blocksso-onboarding-01 533 -> 535, blocksso-onboarding-02 639 -> 638).
- The catalogue has 584 records (`catalogue_items.json`: beUI 237, React Bits
  223, blocks.so 81, Bencho 43) but only 220 bundled live HTML pages
  (`block_catalogue.json`: beUI 139, blocks.so 81). The other 364 records have
  no standalone live block page in the native assets, so this run covers all
  220 pages that exist, not 584.
- `./gradlew testDebugUnitTest assembleDebug` passed: 103 tests, 0 failures.
