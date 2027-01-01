#!/usr/bin/env python3
"""Motion Lab — dotted icon overview sheet (mockup only).

One sheet per theme: all icons, CURRENT (line) next to DOTTED, at 58 px.
Writes mockups/dotted/icon-sheet-dark.png and icon-sheet-light.png.

Run:  python3 mockups/dotted/icon_sheet.py
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import icons  # noqa: E402
import render  # noqa: E402
from render import A, Pen, rgba, THEMES  # noqa: E402

# Order: nav/UI icons first, then the 12 tools, then extras.
NAV = [
    ("back", "Back"), ("more", "More"), ("sun", "Theme"), ("moon", "Moon"),
    ("download", "Export"), ("upload", "Share"), ("plus", "Add"), ("nav", "Tools"),
    ("pin", "Pin"), ("undo", "Undo"), ("redo", "Redo"), ("fit", "Fit"),
    ("layers", "Layers"), ("grid", "Grid"), ("review", "Review"), ("search", "Search"),
    ("close", "Close"), ("check", "Check"), ("save", "Save"), ("save-as", "Save as"),
    ("motion", "Motion"), ("trace", "Trace"), ("eye", "Eye"), ("spark", "Spark"),
    ("chevron", "Chevron"), ("zoom-in", "Zoom in"), ("zoom-out", "Zoom out"),
    ("focus", "Focus"), ("cloud", "Cloud"), ("gear", "Settings"),
    ("copy", "Copy"), ("trash", "Trash"), ("expand", "Fill"), ("space", "Space"),
    ("move", "Nudge"), ("star", "Star"), ("link", "Link"), ("logout", "Sign out"),
    ("refresh", "Reset"), ("align-left", "Align left"), ("align-right", "Align right"),
    ("align-center-x", "Align center"), ("align-top", "Align top"),
    ("align-bottom", "Align bottom"), ("align-center-y", "Align middle"),
    ("swap", "Match width"), ("swap-v", "Match height"),
    # timeline and motion panel
    ("play", "Play"), ("pause", "Pause"), ("chevron-down", "Expand"),
    ("chevron-up", "Collapse"), ("minus", "Minus"), ("arrow-up", "Forward"),
    ("arrow-down", "Backward"), ("lock", "Lock"), ("unlock", "Unlock"),
    ("group", "Group"), ("distribute-h", "Distribute H"), ("distribute-v", "Distribute V"),
    ("repeat", "Loop"), ("diamond", "Keyframe"),
    # layers panel
    ("eye-off", "Hidden"), ("checkbox", "Checked"), ("checkbox-empty", "Unchecked"),
    ("folder", "Folder"), ("folder-open", "Open folder"), ("grip", "Drag grip"),
    ("card", "Block"), ("image", "Image"), ("ellipse", "Ellipse"), ("line", "Line"),
    ("polygon", "Polygon"), ("blob", "Blob"), ("path", "Path"), ("frame", "Frame"),
    # canvas long-press menu
    ("wrap", "Wrap"),
    # main canvas: artboard switcher, grid toolbar, nudge pad
    ("arrow-left", "Left"), ("arrow-right", "Right"), ("straighten", "Guides"),
    # top bar, explore and trace chrome
    ("share", "Share"), ("code", "Code"), ("arrow-up-right", "Open"),
    ("heart", "Heart"), ("bolt", "Bolt"), ("gradient", "Gradient"),
    ("bookmark", "Bookmark"), ("paste", "Paste"),
]
TOOLS = [
    ("select", "Select"), ("direct-select", "Direct Select"), ("pen", "Pen"),
    ("curvature-pen", "Curvature Pen"), ("text", "Text"), ("picker", "Picker"),
    ("lasso", "Lasso"), ("pencil", "Pencil"), ("brush", "Brush"),
    ("magic-wand", "Magic Wand"), ("bucket", "Paint Bucket"), ("crop", "Crop"),
]
ALL = NAV + TOOLS
assert len(ALL) == len(icons.DOTS), (len(ALL), len(icons.DOTS))
assert {k for k, _ in ALL} == set(icons.DOTS)

W = 1480
M = 64
COLS = 6
GAP = 16
CW = (W - 2 * M - GAP * (COLS - 1)) / COLS
CH = 148
HEAD = 208
ROWS = (len(ALL) + COLS - 1) // COLS
H = HEAD + ROWS * (CH + GAP) + 74


def draw_icon_sheet(theme):
    t = THEMES[theme]
    dark = theme == "dark"
    p = Pen(W, H, t["bg"])
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    lav = rgba(t["lav"])
    amber = rgba(t["amber"])

    # page dot grid
    col = A(t, "ink", 0.055 if dark else 0.07)
    yy = 11.0
    while yy < H:
        xx = 11.0
        while xx < W:
            p.cap(xx, yy, 1.0, col)
            xx += 22
        yy += 22

    # header
    for i in range(3):
        p.cap(M + 4 + i * 7, 58, 2.0, amber)
    p.text(M + 30, 61.5, f"MOTION LAB  ·  DOTTED ICON FAMILY  ·  {len(ALL)} ICONS  ·  PULSE DOT ICONS 11 × 11 REFERENCE", "mono", 9.5, 600, A(t, "ink", 0.85), track=0.22)
    p.text(W - M, 61.5, ("SHEET 01 / 02  ·  DARK" if dark else "SHEET 02 / 02  ·  LIGHT") + "  ·  MOCKUP ONLY",
           "mono", 9.5, 500, muted, anchor="r", track=0.18)
    p.text(M - 2, 118, "One grid. Round dots only.", "jak", 42, 800, ink)
    p.text(M, 146, "Each icon: CURRENT line icon on the left, PULSE-STANDARD dotted icon on the right, "
                   "drawn at 58 px. 48 px box, same meaning, 44 dp tap target (ring).", "jak", 13.5, 500, muted)

    # spec block (right of header)
    sx = W - M - 300
    sy = 82
    p.rr(sx, sy, 300, 86, 14, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineB"]), ow=1.0)
    specs = [("GRID", "11 × 11"), ("PITCH", "4.0 units"), ("ORIGIN", "4.0 units"), ("DOT RADIUS", "1.62 units")]
    for i, (k, v) in enumerate(specs):
        cx = sx + 16 + (i % 2) * 142
        cy = sy + 18 + (i // 2) * 36
        p.text(cx, cy, k, "mono", 7.4, 600, muted, track=0.14)
        p.text(cx, cy + 17, v, "jak", 13, 700, ink)

    # legend
    ly = 180
    p.cap(M + 4, ly - 3.4, 3.6, amber)
    p.text(M + 14, ly, "CURRENT", "mono", 8.6, 650, ink, track=0.16)
    p.text(M + 14 + 58, ly, "1.1.22", "mono", 8.6, 500, muted, track=0.12)
    p.cap(M + 164, ly - 3.4, 3.6, lav)
    p.text(M + 174, ly, "DOTTED", "mono", 8.6, 650, ink, track=0.16)
    p.text(M + 174 + 52, ly, "PULSE STD", "mono", 8.6, 500, muted, track=0.12)
    p.text(W - M, ly, "48 px BOX  ·  11 × 11  ·  r 1.62  ·  44 dp TARGET  ·  NO STROKES", "mono", 8.4, 500, muted, anchor="r", track=0.14)

    # cells
    for i, (name, label) in enumerate(ALL):
        r, c = divmod(i, COLS)
        x = M + c * (CW + GAP)
        y = HEAD + r * (CH + GAP)
        p.rr(x, y, CW, CH, 14, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineA"]), ow=1.0)
        # current icon
        c1x = x + CW / 2 - 44
        c2x = x + CW / 2 + 44
        iy = y + 40
        p.icon("line", name, c1x, iy, A(t, "ink", 0.72 if dark else 0.82), 42, 2.0)
        # dotted icon with 44 dp target ring
        p.circ(c2x, iy, 27, fill=A(t, "ink", 0.03), outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", name, c2x, iy, lav if dark else ink, 42)
        # arrow between
        p.text(x + CW / 2, iy + 3, "→", "jak", 12, 500, A(t, "muted", 0.7), anchor="m")
        # label
        p.text(x + CW / 2, y + 92, label, "jak", 13, 750, ink, anchor="m")
        # mono key
        p.text(x + CW / 2, y + 110, name, "mono", 7.4, 500, muted, anchor="m", track=0.08)

    # footer
    fy = H - 46
    p.rect(M, fy - 20, W - 2 * M, 1, fill=A(t, "ink", t["lineA"]))
    p.text(M, fy + 4, "MOTION LAB  ·  DOTTED ICONS & LIGHTER SURFACES  ·  MOCKUP FOR APPROVAL  ·  NO APP CODE CHANGED",
           "mono", 8.4, 550, muted, track=0.14)
    p.text(W - M, fy + 4, "SAME TOOLS  ·  SAME LABELS  ·  SAME BEHAVIOUR", "mono", 8.4, 550, muted, anchor="r", track=0.14)

    out = p.img.resize((W, H), Image.LANCZOS)
    return out


def main():
    for theme in ("dark", "light"):
        img = draw_icon_sheet(theme)
        path = os.path.join(HERE, f"icon-sheet-{theme}.png")
        img.save(path, optimize=True)
        print(f"icon-sheet-{theme}.png", img.size)


if __name__ == "__main__":
    main()
