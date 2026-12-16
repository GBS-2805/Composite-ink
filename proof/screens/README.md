# Web panels reskin — mockup vs native at 393 × 852

Visual truth: the approved HTML mockups in
`app/src/main/assets/blocks/web/mockups/native/` (`inspector.html`, `vector.html`,
`timeline.html`, `block.html`, `assets.html`, `styles.html`, `share.html`, `settings.html`,
`states.html`), rendered at 393 × 852 with device scale 3 (1179 × 2556) from the local
mockup server, dark (`?theme=dark`) and light (`?theme=light`).
Capability truth: the real web editor panels already ported in phase B
(`WebStudioSheet.kt`, `WebPanelsB.kt`, `WebPanelsBAssets.kt`, `WebPanelTabs.kt`,
`WebPanelsBShared.kt`, `HtmlBlockCatalogueTab.kt`). No control was removed and no web-absent
control was added.

Native: `com.aistudio.inkstudio.mlabkx` debug APK built from this tree, installed on the
emulator at 393 × 852 dp (590 × 1278 px at 240 dpi = 1.5×), clean board
`b971c02f3b1154e0f` (5 layers), wheel palette Goo (lavender accent), dark and light themes.
The app's theme was switched to Light with the Settings control for the light captures, then
back to Dark. The clean board was restored before and after the tap pass.

Each `NN-<panel>-<theme>.png` is 796 × 852: mockup left (x 0–392), 10 px gap, native right
(x 403–795), both resampled to 393 × 852. Each `NN-<panel>-<theme>-crop3x.png` is 2382 × 510:
top 170 dp of the same screen at 3×, mockup left (native 1179 px) and native right (590 px
top crop resampled to 1179 px, so slightly softer). `00-contact-dark.png` and
`00-contact-light.png` show all 18 pairs on one sheet.

## Measured offsets

Measured on the 393 × 852 resampled sides with pixel scans in Python (Pillow + numpy):
- **Title / sub** = first text band rows in the header area, top to bottom.
- **Tab pill** = longest solid run in the tab strip, top row and height.
- **Content edges** = strongest horizontal change rows in the body, matched to the nearest
  edge on the other side (native minus mockup; positive = native lower).
- **Mean Δ / >30** = mean absolute RGB difference and percent of pixels with a channel
  difference above 30 after aligning the top of the panel content.

**Mockup-only 44 px status bar.** The mockup HTML starts with `.status { height: 44px }`
(faux phone row: 9:41, signal, Wi-Fi, battery). The native sheet hides the Android status bar
and draws no faux status row, so every native row is **44 px higher** than the raw mockup
(header, tab strip, body and footer). This is one constant offset on all 18 pairs, not a
per-panel drift. The table below subtracts that 44 px from mockup rows (`M−44`) so positions
can be compared. Raw pairs keep the mockup as rendered.

| # | Panel | Theme | Title top M−44 → N (Δ) | Sub top Δ | Tab pill top / height M−44 → N | Content edges N−M (px) | Mean Δ adj | px > 30 adj |
|---|---|---|---|---|---|---|---|---|
| 01 | Inspector | dark | 118–135 → 120–136 (+2) | +2 | 60, 29 → 61, 34 (+1, +5) | 243→243 (0), 283→282 (−1), 310→312 (+2), 379→379 (0), 404→405 (+1), 442→434 (−8) | 10.52 | 6.7% |
| 01 | Inspector | light | 118–134 → 120–136 (+2) | +2 | 61, 28 → 61, 34 (0, +6) | 201→202 (+1), 250→250 (0), 379→379 (0), 404→405 (+1) | 8.91 | 6.1% |
| 02 | Vector | dark | 112–127 → 115–131 (+3) | +1 | 60, 29 → 61, 34 (+1, +5) | 352→354 (+2), 385→382 (−3), 457→456 (−1), 486→486 (0), 526→525 (−1) | 7.77 | 7.9% |
| 02 | Vector | light | 112–127 → 115–131 (+3) | +1 | 61, 28 → 61, 34 (0, +6) | 518→518 (0), 558→557 (−1), 644→644 (0) | 6.79 | 5.5% |
| 03 | Timeline | dark | 112–127 → 115–131 (+3) | +1 | 60, 29 → 61, 34 (+1, +5) | 200→202 (+2), 238→239 (+1), 271→270 (−1), 296→303 (+7), 300→303 (+3) | 17.54 | 10.3% |
| 03 | Timeline | light | 112–127 → 115–131 (+3) | +1 | 61, 28 → 61, 34 (0, +6) | 238→239 (+1), 271→270 (−1), 286→289 (+3), 300→303 (+3), 575→573 (−2) | 16.36 | 10.4% |
| 04 | Block detail | dark | header glyphs +2 | n/a | 62, 25 → 63, 32 (+1, +7) | preview top 317→316 (−1); info rows 406→408 (+2), 438→439 (+1), 465→468 (+3), 499→500 (+1); footer 840→838 (−2) | 48.35 | 25.5% |
| 04 | Block detail | light | header glyphs +2 | n/a | 62, 25 → 64, 31 (+2, +6) | preview top 319→316 (−3); info rows 406→408 (+2), 437→439 (+2), 497→500 (+3); footer 840→838 (−2) | 47.53 | 25.2% |
| 05 | Assets | dark | 112–137 → 113–138 (+1) | merged with title | 61, 28 → 61, 34 (0, +6) | 305→306 (+1), 321→322 (+1), 329→322 (−7), 349→351 (+2) | 33.41 | 22.4% |
| 05 | Assets | light | 112–137 → 113–138 (+1) | merged with title | 61, 28 → 61, 34 (0, +6) | 305→306 (+1), 320→322 (+2), 329→322 (−7), 349→353 (+4) | 28.96 | 23.1% |
| 06 | Styles | dark | 112–127 → 115–131 (+3) | +2 | 61, 28 → 61, 34 (0, +6) | 358→362 (+4), 451→444 (−7), 517→526 (+9) | 44.08 | 28.2% |
| 06 | Styles | light | 112–127 → 115–131 (+3) | +2 | 61, 28 → 61, 34 (0, +6) | 176→180 (+4), 220→215 (−5), 516→526 (+10) | 34.35 | 27.6% |
| 07 | Share | dark | 112–127 → 115–131 (+3) | +1 | 60, 29 → 61, 34 (+1, +5) | 259→261 (+2), 277→278 (+1), 281→282 (+1), 297→298 (+1) | 17.03 | 12.2% |
| 07 | Share | light | 112–127 → 115–131 (+3) | +1 | 61, 28 → 62, 33 (+1, +5) | 230→231 (+1), 260→263 (+3), 421→417 (−4), 622→617 (−5) | 14.78 | 13.0% |
| 08 | Settings | dark | 112–137 → 113–138 (+1) | +3 | 60, 29 → 61, 34 (+1, +5) | 170→174 (+4), 219→221 (+2), 277→277 (0), 242→252 (+10), 340→354 (+14) | 11.45 | 6.8% |
| 08 | Settings | light | 112–137 → 113–138 (+1) | +3 | 61, 28 → 61, 34 (0, +6) | 170→174 (+4), 217→219 (+2), 341→354 (+13), 430→418 (−12) | 13.69 | 8.4% |
| 09 | States | dark | 112–127 → 115–131 (+3) | +1 | 60, 29 → 61, 34 (+1, +5) | 280→278 (−2), 288→283 (−5), 335→338 (+3), 361→364 (+3), 399→400 (+1) | 13.36 | 9.2% |
| 09 | States | light | 112–127 → 116–131 (+4) | +1 | 61, 28 → 61, 34 (0, +6) | 280→278 (−2), 288→283 (−5), 335→338 (+3), 361→364 (+3), 495→498 (+3) | 13.15 | 9.3% |

Summary against the ≤ 2 px target:
- **Title top:** +1 px (Assets, Settings), +2 px (Inspector, Block), +3 px (Vector, Timeline,
  Styles, Share, States black), +4 px (States light). Sub-line: +1 to +3 px. Cause: Compose
  line-box rounding for the 15 sp top-bar title and the 20 sp panel heading; text is not
  offset with cheats except where needed.
- **Tab strip:** pill top is within 1 px on all 18 pairs, but the active pill is **5–7 px
  taller** than the mockup (34 px native vs 28–29 px mockup; 31–32 px on Block light/dark).
  The pill label and strip order also follow the web tab list (more tabs than the mockup
  sample), so the horizontal scroll position differs; the strip body height is unchanged.
- **Content rows:** early rows land within **0–3 px** on Inspector, Vector, Timeline, Share
  and States. Later rows drift 4–14 px where the native panel keeps web controls or web
  live state that the mockup sample does not show (see per-panel notes below).
- **Mean pixel difference:** lowest on Vector/Inspector/Settings (7–11), medium on
  Timeline/Share/States (13–18), highest on Assets/Styles (29–44) and Block detail (47–48),
  where the content is live board data or the preview backdrop differs. The accents follow
  the wheel style (lavender pills/switches with Goo), not the mockup's white/ink pills, as
  requested.

## Per-panel differences and why

- **01 Inspector.** Mockup sample: group "Weekly report · 4 items", fields 48/96/297/214,
  Left·Top pins, 3 effects, fill #0D0D0F. Native: the real selected card
  (`Weekly report`, CARD · 1 ITEM, x 24 y 344 w 204 h 158, constraints Fixed·Fixed,
  opacity 100%, fill #F4EFE6, effects none). Native keeps the web-extra status card
  (Position / Locked / Visible rows with switches), all 8 constraint pills (4 horizontal +
  4 vertical; the mockup shows one row of 4) and the Strides note. Editable fields use the
  compact mockup style. Effects row has no switch when the card has no effects; web has no
  add-effect control, so this cannot be exercised on the clean board.
- **02 Vector.** Mockup stage shows 6 nodes on a sample blob with W/H 297/214. Native shows
  the real 6-anchor blob (`Muted Pebble Blob`, 150 × 164) with node/curve handles, the stage
  dotted grid, real NODES/CURVES/SUBPATHS counts, BOOLEAN row, GEOMETRY fields (keeps the
  web read-only POINTS field as well) and both bottom buttons (Edit points / Open or Close
  path). Boolean buttons keep the web guard (needs 2 selected shapes). Title "Pull the
  vertices." and sub match.
- **03 Timeline.** Mockup draws 3 sample tracks with 3 keyframes each. Native draws the live
  tracks of the selected blob: one SCALE track with 3 keyframes (0, 750, 2400 ms) because
  the clean board blob only has SCALE keys; a card with no keys shows the web empty note.
  Native keeps the Playback card (Loop, Beat snap, Cut-on-motion, Duration 2.40s), the
  Spring/Expo easing pills (tighter than the mockup, clipped close to the right edge), and
  the Add keyframe / Export GSAP buttons. Easing pills are narrower than the mockup chips.
- **04 Block detail (Kits → Like).** Layout, header meta (`Like / BENCHO / BLOCK DETAIL`,
  `1 BLOCK · BENCHO`, `MIT · PRESS`), info rows, code box and actions (Drop on board, Copy
  code) match the mockup grid within 1–3 px. **Main shortfall:** the live preview card
  paints an opaque dark `#1C1B19` bench in both themes, while the mockup bench is cream
  `#F7F5EF` (dark) / white (light). A software-layer transparency experiment was built,
  tested, and reverted because it did not change the painted backdrop. The preview block
  itself renders the real like block (128 count).
- **05 Assets.** Mockup sample shows 9 media and a Sounds list. Web/native have 3 media
  plates (Thermal Bloom, Grid Blueprint, Studio Mono) and no Sounds section or audio asset
  type; that mockup-only content was not invented. Native keeps the search field, Upload
  row, Paste image URL + Insert row, All/Icons/Media segment and icon grid. Media plates
  and section headers align within 1–3 px; rows differ after the extra URL row.
- **06 Styles.** Mockup shows the sample "MYDESIGN SYSTEM" with 4 type rows. Native shows
  the board's real tokens (`INDUSTRIAL STEEL`, 5 colors, 1 gradient, 2 type steps) and the
  web Saved Styles card (name field + Save style + saved rows with Apply/×), which the
  mockup does not show. Color/gradient/type cards use the mockup styling; content height
  differs because of real data and the Saved Styles card. Copy tokens / Apply to board are
  at the bottom in both.
- **07 Share.** Copy, boxes and rows follow the mockup: title "Send the board.", gradient
  thumb, LINK / PUBLIC URL box with inline Copy, EMBED code box + Copy embed, WHAT IS REAL
  card, ACCESS / PEOPLE rows, Export poster / Share poster. Native keeps Copy link and
  Copy embed as real controls and does not add the mockup's permission/people toggles
  (web has none). Native link/code wrap differs slightly (canonical host, omitted nulls,
  about 5 lines of embed code); code rows after the link box drift.
- **08 Settings.** Native uses the mockup style: 2-part Dark/Light segment, wheel cards
  (Goo / Thermal), 4-button GRID segment (Dots/Lines/Iso/Off), 34 px grid preview with
  `8 PX` label, SNAP card with 3 switches, SHORTCUTS card. Mockup-only items not added
  because web lacks them: System theme option, Reduced motion, Wheel haptics, About
  section, and snap "8 PX" value (web uses a switch). Grid preview rows sit lower because
  the native GRID segment is 33 px and the preview is 34 px; later rows drift ~10–14 px.
- **09 States.** Four cards and the dashed copy note match the mockup layout and the note
  copy verbatim. Card titles, art and buttons show live web state: EMPTY = "Board has
  layers" (5 layers, Open shapes), LOADING = "Board not read yet" (Read board; loading and
  ready states replace it), ONLINE = "You are online" (Check now), ERROR = "No board link
  error" (Open share). Mockup sample copy ("Judge the work…", static example rows) is not
  hard-coded. Card rows are within 3 px at the top and within ±5 px mid-card.

## Real taps on the installed debug build

All taps used `adb shell input tap` / `input swipe` and on-screen keyboard taps on the
installed debug APK (70,936,810 bytes). Readbacks came from
`run-as com.aistudio.inkstudio.mlabkx cat files/boards/b971c02f3b1154e0f.json`,
`files/style-sets.json`, `files/app-settings.json`, `cache/exports/`, the clipboard
(pasted into a field), or the visible screen where the state is display-only. Screenshots
of the key steps are in `taps/`. Controls already tap-proven in `proof/panels-b/README.md`
are not repeated here unless their control was rebuilt in this pass; the old tap table is
still valid for Layers rows/eye/lock/reorder, Inspector X typing, Share Copy link / Copy
embed / Share poster, Plug-ins Fetch, Import picker, Motion chips, Export tab SVG/GSAP/Lottie,
Timeline scrub, Export poster and ATOMS/SWAP ICON.

| Panel | Control | Tap / input | State read back | Evidence |
|---|---|---|---|---|
| Inspector | Constraint pills | Pin left, Pin top, then Fixed h, Fixed v | JSON `card_22825b7.constraints` `{h:left,v:fixed}` → `{h:left,v:top}` → `{h:fixed,v:fixed}` | `taps/inspector_constraints.png` |
| Inspector | Fill swatch | Open swatch menu, tap `#E2B6F6` | JSON `fill.solidHex` `#F4EFE6` → `#E2B6F6` | `taps/inspector_fill_menu.png`, `taps/inspector_fill_pink.png` |
| Inspector | Opacity field | Tap field, tap on-screen keys (4) | JSON `opacity` `1.0` → `0.04` | `taps/inspector_opacity_typed.png` |
| Inspector | Stroke width field | Tap field, backspace, key 4 | JSON `strokeWidth` `0.0` → `4.0` | `taps/inspector_stroke_width_typed.png` |
| Inspector | Stroke swatch | Open menu (after width 4), tap dark swatch | JSON `strokeHex` `transparent` → `#0A0A0C` | `taps/inspector_stroke_menu.png` |
| Inspector | LOCKED switch | Tap off, tap on | JSON `locked` `false` → `true` → `false` | `taps/inspector_fill_pink.png` |
| Inspector | VISIBLE switch | Tap off, tap on | JSON `visible` `true` → `false` → `true`; card hides and returns | `taps/inspector_fill_pink.png` |
| Vector | HUD NODE | Tap NODE | Sheet closes; tool Select (solid arrow at right-wheel crest) | `taps/vector_hud_node.png` |
| Vector | HUD DIRECT | Tap DIRECT | Sheet closes; tool Direct Select (hollow pointer at crest) | `taps/vector_hud_direct.png` |
| Vector | HUD PEN | Tap PEN | Sheet closes; tool Pen (pen orb at crest) | `taps/vector_hud_pen.png` |
| Vector | Boolean buttons | Tap UNION, SUBTRACT, INTERSECT, EXCLUDE with 1 vector layer | Board unchanged (5 nodes, blob still 6 anchors); web guard needs 2 selected shapes, toast is behind the sheet | `taps/vector_bool_union.png` |
| Vector | GEOMETRY X field | Tap X field, type digits | JSON blob `x` `256.0` → `226.0` | `taps/vector_width_typed.png` |
| Vector | GEOMETRY WIDTH field | Tap WIDTH field, type 1 + 6 | JSON blob `width` `150.0` → `16.0`; vector redrew | `taps/vector_width_typed.png` |
| Vector | GEOMETRY RADIUS field | Tap RADIUS field, type 1 + 2 | JSON blob `cornerRadius` `0.0` → `12.0` | `taps/vector_radius_typed.png` |
| Vector | Edit points | Tap Edit points | Sheet closes; tool Direct Select (hollow pointer at crest) | `taps/vector_edit_points.png` |
| Vector | Open / Close path | Tap Open path, tap again (Close path) | JSON blob `closed` `true` → `false` → `true`; 6 anchors kept | `taps/vector_open_path.png` |
| Timeline | Play / Pause | Tap Play, wait 0.9 s, tap Pause | JSON `motion.currentTimeMs` `0` → `883`; button read Pause then Play | `taps/timeline_playing.png` |
| Timeline | Loop switch | Tap off, tap on | JSON `motion.loop` `true` → `false` → `true` | `taps/timeline_switches.png` |
| Timeline | Beat snap switch | Tap on, tap off | JSON `motion.beatSnap` `false` → `true` → `false` | `taps/timeline_switches.png` |
| Timeline | Cut-on-motion switch | Tap on, tap off | JSON `motion.cutOnMotion` `false` → `true` → `false` | `taps/timeline_switches.png` |
| Timeline | Easing chips | Tap Expo, tap Spring | Pill highlight moved Spring → Expo (header `EXPO-OUT · 120`, curve `cubic-bezier(0.16, 1, 0.3, 1)`, footer EXPO-OUT) → Spring | `taps/timeline_easing_expo.png` |
| Timeline | Add keyframe | Tap Add keyframe at 883 ms | JSON card `keyframes.X/Y` `[]` → `[(883, 24.0)]`, `[(883, 344.0)]`; diamonds drawn | `taps/timeline_add_keyframe.png` |
| Timeline | Export GSAP | Tap Export GSAP, tap Download timeline.ts | Dialog showed GSAP 3 code for 2.40 s; `cache/exports/timeline.ts` written 559 bytes (21:04); share chooser opened | `taps/timeline_gsap_dialog.png`, `taps/timeline_gsap_downloaded.png` |
| Timeline | Duration | Display-only | Read `2.40s` from `motion.durationMs` 2400 | pair `03-timeline-dark.png` |
| Block detail | Open | Layers → Kits → Bencho → Feedback → Like | Detail screen `Like / BENCHO / BLOCK DETAIL` opened inside the sheet | `taps/block_detail_open.png` |
| Block detail | Copy code | Tap Copy code, paste into Styles name field | Clipboard held `npx shadcn@latest add https://bencho.dev/r/like…` | `taps/block_copy_code_pasted.png` |
| Block detail | Drop on board | Tap Drop on board | JSON nodes 5 → 6, new node `Like` `COMPONENT`; sheet closed | `taps/block_drop_on_board.png` |
| Block detail | Back | Tap back arrow | Returned to Kits list (Bencho / Feedback / Like) | readback in tap log |
| Block detail | Close X | Tap X on detail | Sheet closed to canvas; board unchanged 6 nodes | `taps/block_detail_closed.png` |
| Assets | All / Icons / Media segment | Tap Icons, Media, All | Icons tab shows only ICONS (205 icons); Media tab shows only MEDIA (3 items); All shows both | `taps/assets_icons_tab.png`, `taps/assets_media_tab.png` |
| Assets | Search field | Tap search, type `heart` | MEDIA reads `0 ITEMS`; ICONS filters to the one Heart icon | `taps/assets_search_heart.png` |
| Assets | Media plate | Tap Thermal Bloom | JSON nodes 5 → 6, new `Thermal Bloom` `IMAGE`; sheet closed | `taps/assets_plate_inserted.png` |
| Assets | Upload | Tap Upload | DocumentsUI `PickActivity` opened (`mCurrentFocus`); Back returned to Assets | `taps/assets_url_typed.png` (same panel) |
| Assets | URL + Insert (bad URL) | Type `https://example.com/a.png`, tap Insert | Field cleared, nodes stayed 6 (download failed; app announces could not read) | log |
| Assets | URL + Insert (file URI) | Type `file:///…/files/plates/thermal_bloom.png`, tap Insert | JSON nodes 6 → 7, new `Photo Layer` `IMAGE` with that `imageUri`; sheet closed | `taps/assets_url_file_uri.png` |
| Assets | Icon tile | Tap first icon (Arrow Right) | JSON nodes 7 → 8, new `Arrow Right` `PATH` | `taps/assets_icon_inserted.png` |
| Styles | Save style | Tap Save style with empty name | `files/style-sets.json` gained `Industrial Steel`; row appeared with Apply and × | `taps/styles_saved.png` |
| Styles | Copy tokens | Tap Copy tokens, paste into name field | Clipboard held `:root { --prima…` tokens | `taps/styles_copy_tokens_pasted.png` |
| Styles | Apply(saved set) | Tap Apply | Re-applied the same saved tokens (`applyTokens`); tokens stayed `Industrial Steel`, kicker `#EB631B` (no visible change, as expected on same tokens) | `taps/styles_saved.png` |
| Styles | Apply to board | Tap Apply to board | Re-applied board tokens; board unchanged (`Industrial Steel`) | log |
| Styles | Delete style (×) | Tap × on the saved row | `files/style-sets.json` `[]`; empty-state text returned | `taps/styles_style_deleted.png` |
| Share | Copy link, Copy embed, Export poster, Share poster | Already tap-proven in `proof/panels-b`; handlers and test tags unchanged | prior readbacks stand; layout rewritten only | pairs `07-*` |
| Settings | Dark / Light segment | Tap Light, tap Dark | Background pixel `(10,10,12)` → `(239,236,228)` → `(10,10,12)`; footer LIGHT/DARK | `taps/settings_light.png` |
| Settings | Wheel cards | Tap Thermal, tap Goo | `files/app-settings.json` `{"wheelPalette":"GOO"}` → `THERMAL` → `GOO`; accent followed | `taps/settings_thermal.png` |
| Settings | GRID segment | Tap Lines, Iso, Off, Dots | Footer `DARK · GOO · DOTS` → `LINES` → `NONE`; grid preview redrew; restored Dots | `taps/settings_grid_lines.png`, `taps/settings_grid_off.png` |
| Settings | Snap to grid / pixel / smart guides switches | Tap all three off, tap all three on | Switches read off (grey knobs left) then on; smart guides row read "Smart guides" | `taps/settings_snap_all_off.png`, `taps/settings_snap_all_on.png` |
| States | Read board | Tap Read board | Loading card `Loading board / Reading 5 layers and the 390 × 700 square / Cancel`; after 0.9 s `Board is ready / 5 layers read from the saved copy. / Read again` | `taps/states_loading.png`, `taps/states_ready.png` |
| States | Cancel (during read) | Tap Read board then Cancel | Card read `Read stopped / The read stopped. The canvas is unchanged.` | `taps/states_cancelled.png` |
| States | Check now | Airplane mode on, tap Check now; off, tap Check now | Card read OFFLINE (pink border) / "You are offline", then ONLINE / "You are online" | `taps/states_offline.png`, `taps/states_online.png` |
| States | Open shapes | Tap Open shapes | Sheet switched to Shapes (`UNIFIED VECTOR SHAPES`) | `taps/states_open_shapes.png` |
| States | Open share | Tap Open share | Sheet switched to Share ("Send the board.") | `taps/states_open_share.png` |

Not exercised, with reason:
- **Inspector effects switch** — clean board card has `effects: []`; web has no add-effect
  control.
- **Vector boolean merge** — needs 2 selected shapes, but the Vector body is only shown for
  a single selected vector layer in web and native; taps with 1 layer hit the web guard and
  leave the board unchanged.
- **Assets Upload file choice** — the picker opened; no image was chosen in this pass
  (Import file picker was tap-proven end-to-end in `proof/panels-b`).
- **Styles Apply / Apply to board** — same tokens as the saved set on the clean board, so
  they re-applied identical values (no visible change).
- **Share Copy link / Copy embed / Share poster / Export poster** — tap-proven in
  `proof/panels-b`; same handlers and tags remain after the visual rewrite.

## Wheels

Web wheel order (from `GooeyToolWheel.tsx` and native `GooeyToolWheel.kt` items 701–718):
- Left **ASSETS**: Shapes → Kits → Images (Assets) → Icons → Plug-ins.
- Right **TOOLS**: Select → Pen Tool → Text → Color Picker. Double-tap toggles Select ↔
  Direct Select and Pen ↔ Curvature Pen (web parity).

Check in code: `MainActivity.kt` left callback `vm::selectLeftWheelAsset` (tap toggles the
matching sheet; snap only rotates); right callback maps slot 0 → Select, 1 → Pen, 2 → Text,
3 → Color Picker (repeat tap returns to Select), double-tap toggles sub-modes. Model list and
callback order match the web component. No extra item exists in either wheel.

Device pass: each visible orb was tapped in sequence on the installed debug build; the
wheel rotates/snaps the tapped orb to the crest (halo) and opens the panel (left) or selects
the tool (right). Every item in both sets was reached with no missing or extra item:

- Left: Shapes (opened Shapes) → Kits (Kits) → Images (Assets) → Icons (Icons) → Plug-ins
  (Plug-ins) → back to Shapes.
- Right: Select (selection handles, solid arrow at crest) → Pen Tool (pen orb at crest) →
  Text (T at crest) → Color Picker (pipette at crest) → Select. Double-tap showed Direct
  Select (hollow pointer) and Curvature Pen captures.

Captures: `wheel-left-full-set.png` (all 5 panels + wheel at crest), `wheel-right-full-set.png`
(all 4 tools + wheel at crest), `wheel-right-double-tap.png` (Direct Select, Curvature Pen).
The rotation was done with real taps on wheel orbs; a drag-spin capture is not included
(drag spins snapped back to the active item on the emulator).

## Checks

- `./gradlew assembleDebug --no-daemon` — passes; APK built from this tree and installed on
  the emulator for all captures and taps (70,936,810 bytes). No release build was run.
- `./gradlew testDebugUnitTest --no-daemon` — BUILD SUCCESSFUL, 85 tests, 0 failures,
  0 errors, 0 skipped.
- Native sources changed in this pass: `WebPanelsBShared.kt`, `WebPanelsBAssets.kt`,
  `WebPanelsB.kt`, `WebPanelTabs.kt`, `WebStudioSheet.kt`, `HtmlBlockCatalogueTab.kt`.
  `BlockAtomsEngine.kt` was left unchanged (the `softwareLayer` experiment was reverted).
- No web repo `src/ink` files were touched.

## Files

- `01`–`09` × `{dark, light}`: `NN-<panel>-<theme>.png` (796 × 852) and
  `NN-<panel>-<theme>-crop3x.png` (2382 × 510) — 36 files.
- `00-contact-dark.png`, `00-contact-light.png` — all 9 pairs per theme.
- `wheel-left-full-set.png`, `wheel-right-full-set.png`, `wheel-right-double-tap.png`.
- `taps/*.png` — 47 tap readback captures.
- `README.md` — this file.
