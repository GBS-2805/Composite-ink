# Block catalogue check and floorless layout proof (2026-12-17)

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
