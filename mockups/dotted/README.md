# Motion Lab — dotted icon brand & lighter surfaces (mockup for approval)

Mockup only. **No app code is changed.** This folder holds the approval sheets for the look
Alfredo asked for: icons inside the app, the dropdown menus, and the floating pills.

## Files

| File | What it is |
|---|---|
| `sheet-dark.png` | Approval sheet, dark theme. 1006 × 5573. Two columns: CURRENT (left) and DOTTED / LIGHTER (right). |
| `sheet-light.png` | Same sheet, light theme. |
| `icon-sheet-dark.png` | Icon overview, dark theme. All 42 icons, CURRENT line icon next to DOTTED, at 58 px. 1480 × 1430. |
| `icon-sheet-light.png` | Same icon overview, light theme. |
| `rows/01-top-dark.png` … `rows/05-sheet-light.png` | 2× detail crop of each row, one per theme (1844 × 1994). |
| `icons.py` | The icon source. Both families are drawn in code — no third-party icon set. |
| `render.py` | Draws the sheets and the row crops: `python3 mockups/dotted/render.py`. |
| `icon_sheet.py` | Draws the two icon overview sheets: `python3 mockups/dotted/icon_sheet.py`. |
| `gen_kotlin.py` | Writes the app source `ui/theme/DottedIcons.kt` from `icons.py` (dot bitmasks + `DottedIcon` / `DottedIconButton`). |
| `fonts/` | Plus Jakarta Sans and JetBrains Mono (variable, OFL). |

Phone frame: **411 × 913**. Tokens: dark bg `#0A0A0C`, surface `#18181B`, surface2 `#202024`,
ink `#F2EEE6`, muted `#8E8A93`; amber `#F59E0B`, orange `#FF6A2B`, lavender `#E2B6F6`,
wheel purple `#B583CE`, cobalt `#638BFF`; light bg `#EFECE4`, surface `#FFFFFF`, ink `#121211`,
muted `#5A5650`, orange `#E75911`, lavender `#B583CE`.

## What the sheet shows (5 rows, CURRENT vs DOTTED / LIGHTER)

1. **Top bar** — app bar (wordmark, Studio / Explore, theme), board title, and the four action
   icons: theme, export, share, more.
2. **Tool grid** — the Tools card with all 12 tools (Select … Crop), plus the Add and Tools pills,
   the quick action dock (Undo, Redo, Fit, Layers, Grid, Review) and the pin pill.
3. **Dropdown menu** — the ⋯ menu open: Save, Save as…, Fit board, Grid mode, Layers,
   Motion & Export. Six items, each with an icon.
4. **Floating pills** — zoom pill `1 / 1`, Add, Tools, the quick action dock, and the hint pill.
5. **Sheet header** — Export sheet with back, search and close icons, the tab row and the body.

The same icons also appear in the "one family" strip across the top of each sheet:
back, more, theme, export, share, add, tools, pin, undo, redo, fit, layers, grid, review,
search, close, check, save, save as, motion, trace, eye + the 12 tools.

Five more dotted icons cover menu rows that the sheets do not draw open: `zoom-in`, `zoom-out`,
`focus` (Focus mode), `cloud` (sign in) and `gear` (Wheel settings).

Seventeen more cover the sheet bodies, in-sheet dropdowns and the selection bar: `copy`, `trash`,
`expand` (Fill), `space`, `move` (Nudge), `star`, `link`, `logout`, `refresh` (Reset),
`align-left`, `align-right`, `align-center-x`, `align-top`, `align-bottom`, `align-center-y`,
`swap` (Match W) and `swap-v` (Match H).

Twenty-nine more cover Motion Lab's core surfaces: the timeline and motion panel (`play`, `pause`,
`chevron-down`, `chevron-up`, `minus`, `arrow-up`, `arrow-down`, `lock`, `unlock`, `group`,
`distribute-h`, `distribute-v`, `repeat`, `diamond` for keyframes), the layers panel (`eye-off`,
`checkbox`, `checkbox-empty`, `folder`, `folder-open`, `grip` for the drag handle, plus the layer
type glyphs `card`, `image`, `ellipse`, `line`, `polygon`, `blob`, `path`, `frame`), and the canvas
long-press menu (`wrap`).

Three more finish the main canvas: the artboard switcher (`plus`, `play`), the snap and grid
toolbar (`close`, `grid`, `straighten` for guides) and the on-canvas nudge pad (`arrow-left`,
`arrow-right`, plus the earlier `arrow-up`, `arrow-down`, `swap`, `close`, `focus` and `layers`).

Three more cover the top bar, Explore and Trace chrome: `share` and `code` for the top bar More
menu, and `arrow-up-right` for the Explore "Museum record" link.

All 99 icons use the same 11 × 11 grid and appear in the icon overview sheets.

## The look changes

**Dotted icon brand (Pulse Dot Icons standard, v1.0.0)**

- One 11 × 11 dot lattice in a 48-unit box: pitch 4, origin 4, one uniform round dot
  radius of 1.62 (diameter 3.24, clear gap 0.76). Every icon is round dots only — no
  strokes, no thin lines, no fills.
- The lattice, dot size, safe area (2 units), 9–11 cell minimum span, exact mirror for
  symmetric shapes and the 1-cell chamfer on box containers follow the Pulse Dot Icons
  style skill by intobrand (11×11 lattice; used as the reference standard, not copied).
- Same 48 px box, same meaning, and the same 44 dp tap target as today. Every icon button keeps
  its 44 dp area (the family strip draws the 44 dp target ring around each icon).
- 99 icons are defined in `icons.py` (dotted family) plus the current line family for the
  "before" column. Shapes are either hand dot patterns or a shape mask rasterised onto the grid.
  Old 9 × 9 patterns and shape masks are resampled onto the 11 × 11 lattice. `gen_kotlin.py`
  turns the same patterns into the app's `ui/theme/DottedIcons.kt`.

**Lighter containers**

| Element | Current | Dotted / lighter |
|---|---|---|
| App bar | glass pill, border, shadow | flat bar, one hairline under it; active tab is a lavender pill |
| Icon buttons | 44 dp glass circle, border, shadow | 44 dp circle, flat fill, hairline border, no shadow |
| Tools card | `#202024`, border, 40 dp rows, drop shadow | `#18181B` flat, hairline, compact 36 dp rows, soft shadow |
| Dropdown menu | `#202024`, border, 46 dp rows, big shadow | `#18181B` flat, hairline, compact 40 dp rows, light shadow |
| Floating pills | glass, border, shadow, 42–52 dp tall | flat `#18181B`, hairline, no shadow |
| Sheet | `#0B0B0E`, border, heavy top shadow | flat, hairline top edge, soft shadow; header buttons hairline |
| Selected state | cream pill / lavender outline row | lavender accent (pill, selected row tint, check, tools icon) |

Every tool, label and behaviour stays the same. Nothing is added or removed.

## Regenerate

```
python3 mockups/dotted/render.py
python3 mockups/dotted/icon_sheet.py
```

Needs Python 3 with Pillow. Writes the two sheets and the ten row crops.
