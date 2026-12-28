"""Motion Lab — dotted icon brand (mockup source).

Every icon is drawn in code. There is no third-party icon set here.

DOTTED family
  One 9 x 9 dot grid in a 24-unit box. Pitch 2.4, origin 2.4, dot radius 0.95.
  Same footprint (24 units), same meaning, same 44 dp tap target as today.
  Every icon is round dots only. No strokes, no fills.

CURRENT family (the "before" side of the sheet)
  Simple rounded line icons drawn from stroke paths, close to the rounded
  line icons the app uses today.
"""
import math

# ---------------------------------------------------------------- dot grid --
GRID = 9
PITCH = 2.4
ORIGIN = 2.4
DOT_R = 0.95


def grid_xy(col, row, box=24.0):
    """Dot centre for column/row on the 24-unit box, scaled to box."""
    k = box / 24.0
    return (ORIGIN + col * PITCH) * k, (ORIGIN + row * PITCH) * k


# ------------------------------------------------------------ mask helpers --
def _inside(pt, poly):
    x, y = pt
    n = len(poly)
    c = False
    for i in range(n):
        x1, y1 = poly[i]
        x2, y2 = poly[(i + 1) % n]
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            c = not c
    return c


def _shrink(poly, k):
    cx = sum(p[0] for p in poly) / len(poly)
    cy = sum(p[1] for p in poly) / len(poly)
    out = []
    for x, y in poly:
        d = math.hypot(x - cx, y - cy) or 1
        out.append((x - (x - cx) / d * k, y - (y - cy) / d * k))
    return out


def C(cx, cy, r, n=28):
    return [(cx + r * math.cos(2 * math.pi * i / n), cy + r * math.sin(2 * math.pi * i / n)) for i in range(n)]


def R(x0, y0, x1, y1):
    return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]


def S(p0, p1, w):
    """Stroke = a quad around the segment p0 -> p1."""
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]
    L = math.hypot(dx, dy) or 1
    nx, ny = -dy / L * w / 2, dx / L * w / 2
    return [(p0[0] + nx, p0[1] + ny), (p1[0] + nx, p1[1] + ny), (p1[0] - nx, p1[1] - ny), (p0[0] - nx, p0[1] - ny)]


def PL(points, w, closed=False):
    """Polyline strokes."""
    pts = list(points) + ([points[0]] if closed else [])
    return [S(pts[i], pts[i + 1], w) for i in range(len(pts) - 1)]


def bez(p0, p1, p2, p3, w, n=24):
    pts = []
    for i in range(n + 1):
        t = i / n
        x = (1 - t) ** 3 * p0[0] + 3 * (1 - t) ** 2 * t * p1[0] + 3 * (1 - t) * t * t * p2[0] + t ** 3 * p3[0]
        y = (1 - t) ** 3 * p0[1] + 3 * (1 - t) ** 2 * t * p1[1] + 3 * (1 - t) * t * t * p2[1] + t ** 3 * p3[1]
        pts.append((x, y))
    return PL(pts, w)


def mask(*polys, erase=(), ring=None):
    """Grid dots inside any poly, outside every erase poly, optional ring cut."""
    pts = []
    for r in range(GRID):
        for c in range(GRID):
            p = grid_xy(c, r)
            on = any(_inside(p, poly) for poly in polys)
            if on and erase:
                on = not any(_inside(p, e) for e in erase)
            if on and ring is not None:
                on = not any(_inside(p, _shrink(poly, ring)) for poly in polys)
            if on:
                pts.append((c, r))
    return pts


def pattern(rows):
    """Build a dot pattern from 9 strings of 9 chars ('#' = dot)."""
    assert len(rows) == GRID, rows
    out = []
    for r, line in enumerate(rows):
        assert len(line) == GRID, (r, line)
        for c, ch in enumerate(line):
            if ch == "#":
                out.append((c, r))
    return out


# -------------------------------------------------------------- dotted set --
_SELECT = [(4.2, 2.4), (4.2, 20.0), (9.6, 15.2), (12.6, 21.4), (15.8, 20.0), (12.8, 13.8), (19.0, 13.8)]
_UNDO = (PL([(8.6, 5.6), (4.2, 10.0), (8.6, 14.4)], 2.6)
         + PL([(4.2, 10.0), (11.5, 10.0)], 2.6)
         + PL([(14.8, 10.0), (16.0, 10.2), (17.2, 10.8), (18.2, 11.8), (18.8, 13.0), (19.0, 14.4),
               (18.8, 15.8), (18.2, 17.0), (17.2, 18.0), (16.0, 18.6), (14.8, 18.8)], 2.6)
         + PL([(14.8, 18.8), (10.2, 18.8)], 2.6))
_REDO = [S((24 - a[0], a[1]), (24 - b[0], b[1]), 0) for a, b in []]  # placeholder, replaced below


def _mirror(polys):
    return [[(24 - x, y) for x, y in poly] for poly in polys]


DOTS = {
    # --- navigation and chrome -------------------------------------------
    "back": pattern([
        ".........",
        "...#.....",
        "..#......",
        ".#.......",
        "#########",
        ".#.......",
        "..#......",
        "...#.....",
        ".........",
    ]),
    "chevron": pattern([
        ".........",
        ".........",
        "....#....",
        ".....#...",
        "......#..",
        ".....#...",
        "....#....",
        ".........",
        ".........",
    ]),
    "close": pattern([
        ".........",
        ".#.....#.",
        "..#...#..",
        "...#.#...",
        "....#....",
        "...#.#...",
        "..#...#..",
        ".#.....#.",
        ".........",
    ]),
    "check": pattern([
        "........#",
        ".......#.",
        "......#..",
        ".#...#...",
        "..#.#....",
        "...#.....",
        ".........",
        ".........",
        ".........",
    ]),
    "plus": pattern([
        ".........",
        ".........",
        "....#....",
        "....#....",
        "..#####..",
        "....#....",
        "....#....",
        ".........",
        ".........",
    ]),
    "more": pattern([
        ".........",
        ".........",
        ".........",
        ".........",
        ".#..#..#.",
        ".........",
        ".........",
        ".........",
        ".........",
    ]),
    "nav": pattern([
        ".........",
        ".......##",
        "......###",
        ".....####",
        "....####.",
        "...####..",
        "..###....",
        ".##......",
        ".........",
    ]),
    "sun": pattern([
        "....#....",
        ".#.....#.",
        "....#....",
        ".........",
        "#.#.#.#.#",
        ".........",
        "....#....",
        ".#.....#.",
        "....#....",
    ]),
    "moon": mask(C(10.6, 12.0, 9.6), erase=[C(18.8, 8.6, 8.8)]),
    "spark": pattern([
        ".........",
        ".........",
        ".........",
        "....#....",
        "..##.##..",
        "....#....",
        ".........",
        ".........",
        ".........",
    ]),
    "download": mask(
        *PL([(12, 4.0), (12, 14.6)], 2.8),
        *PL([(7.6, 10.4), (12, 14.8), (16.4, 10.4)], 2.8),
        *PL([(5.2, 15.6), (5.2, 19.4), (18.8, 19.4), (18.8, 15.6)], 2.8),
    ),
    "upload": mask(
        *PL([(12, 15.0), (12, 4.4)], 2.8),
        *PL([(7.6, 9.0), (12, 4.6), (16.4, 9.0)], 2.8),
        *PL([(5.2, 15.6), (5.2, 19.4), (18.8, 19.4), (18.8, 15.6)], 2.8),
    ),
    "undo": mask(*_UNDO),
    "redo": mask(*_mirror(_UNDO)),
    "fit": mask(
        *PL([(4.6, 9.2), (4.6, 4.6), (9.2, 4.6)], 2.6),
        *PL([(14.8, 4.6), (19.4, 4.6), (19.4, 9.2)], 2.6),
        *PL([(19.4, 14.8), (19.4, 19.4), (14.8, 19.4)], 2.6),
        *PL([(9.2, 19.4), (4.6, 19.4), (4.6, 14.8)], 2.6),
    ),
    "layers": mask(
        *PL([(12, 3.0), (19.6, 7.5), (12, 12.0), (4.4, 7.5)], 2.4, closed=True),
        *PL([(4.6, 11.8), (12, 16.2), (19.4, 11.8)], 2.4),
        *PL([(4.6, 15.8), (12, 20.2), (19.4, 15.8)], 2.4),
    ),
    "grid": mask(
        *PL([(5.0, 5.0), (19.0, 5.0), (19.0, 19.0), (5.0, 19.0)], 2.5, closed=True),
        *PL([(12, 4.6), (12, 19.4)], 2.5),
        *PL([(4.6, 12), (19.4, 12)], 2.5),
    ),
    "review": mask(
        *PL([(7.4, 3.0), (16.6, 3.0), (16.6, 21.0), (7.4, 21.0)], 2.6, closed=True),
        *PL([(10.4, 18.0), (13.6, 18.0)], 2.6),
    ),
    "search": pattern([
        ".........",
        "..###....",
        ".#...#...",
        ".#...#...",
        ".#...#...",
        "..###....",
        "......#..",
        ".......#.",
        "........#",
    ]),
    "eye": mask(
        *PL([(3.4, 12.0), (6.2, 8.2), (9.2, 6.0), (12, 5.2), (14.8, 6.0), (17.8, 8.2), (20.6, 12.0)], 2.4),
        *PL([(3.4, 12.0), (6.2, 15.8), (9.2, 18.0), (12, 18.8), (14.8, 18.0), (17.8, 15.8), (20.6, 12.0)], 2.4),
        C(12, 12, 2.6),
    ),
    "pin": mask(
        [(8.4, 3.6), (15.6, 3.6), (14.8, 9.2), (17.2, 13.0), (6.8, 13.0), (9.2, 9.2)],
        *PL([(12, 13.0), (12, 20.4)], 2.8),
    ),
    "save": pattern([
        ".........",
        ".#######.",
        ".#.....#.",
        ".#.###.#.",
        ".#.###.#.",
        ".#.....#.",
        ".#.###.#.",
        ".#.###.#.",
        ".#######.",
    ]),
    "save-as": pattern([
        ".........",
        ".#####...",
        ".#...##..",
        ".#...#.#.",
        ".#...##..",
        ".#.....#.",
        ".#.....#.",
        ".#.....#.",
        ".#######.",
    ]),
    "motion": pattern([
        ".........",
        ".#.......",
        ".##......",
        ".###.....",
        ".####....",
        ".###.....",
        ".##......",
        ".#.......",
        ".........",
    ]),
    # --- the 12 tools ------------------------------------------------------
    "select": mask(_SELECT),
    "direct-select": mask(_SELECT, ring=1.9),
    "pen": pattern([
        ".........",
        "..#####..",
        "..#...#..",
        "..#...#..",
        "..#.#.#..",
        "...#.#...",
        "...#.#...",
        "....#....",
        "....#....",
    ]),
    "curvature-pen": pattern([
        "......###",
        "....##...",
        "...#.....",
        "..#......",
        ".#.......",
        "##.......",
        ".........",
        ".........",
        ".........",
    ]),
    "text": mask(
        *PL([(5.2, 5.4), (18.8, 5.4)], 2.8),
        *PL([(12, 5.4), (12, 19.0)], 2.8),
        *PL([(8.6, 19.2), (15.4, 19.2)], 2.6),
    ),
    "picker": mask(
        *PL([(4.6, 19.4), (14.8, 9.2)], 3.6),
        [(12.0, 4.4), (19.6, 12.0), (16.6, 15.0), (9.0, 7.4)],
    ),
    "lasso": mask(
        C(12, 9.0, 7.0), erase=[C(12, 9.0, 4.7)],
        *PL([(7.6, 13.6), (5.6, 20.4)], 2.6),
    ),
    "pencil": mask(
        S((4.4, 19.6), (19.6, 4.4), 6.6),
        erase=[S((5.0, 20.6), (9.2, 16.4), 2.4)],
    ),
    "brush": mask(
        S((21.0, 3.0), (12.8, 11.2), 2.8),
        [(12.4, 11.0), (15.2, 13.8), (7.4, 21.6), (4.6, 18.8)],
    ),
    "magic-wand": mask(
        S((3.6, 20.4), (14.4, 9.6), 2.6),
        S((18.0, 2.8), (18.0, 8.8), 2.4),
        S((15.0, 5.8), (21.0, 5.8), 2.4),
        C(10.2, 4.6, 1.5),
    ),
    "bucket": mask(
        [(4.4, 10.4), (12.4, 2.4), (21.4, 11.4), (13.4, 19.4)],
        erase=[C(12.9, 10.9, 3.4)],
    ),
    "crop": mask(
        *PL([(7.6, 2.8), (7.6, 16.4), (21.2, 16.4)], 2.6),
        *PL([(2.8, 7.6), (16.4, 7.6), (16.4, 21.2)], 2.6),
    ),
    "trace": mask(
        *PL([(5.2, 5.2), (18.8, 5.2), (18.8, 18.8), (5.2, 18.8)], 2.4, closed=True),
        *PL([(8.4, 15.8), (11.0, 11.6), (13.4, 14.4), (15.4, 9.4)], 2.2),
        C(15.4, 9.4, 1.9),
    ),
    # --- menu extras (focus, zoom, cloud, settings) -------------------------
    "zoom-in": pattern([
        ".........",
        "..###....",
        ".#.#.#...",
        ".#####...",
        ".#.#.#...",
        "..###....",
        "......#..",
        ".......#.",
        "........#",
    ]),
    "zoom-out": pattern([
        ".........",
        "..###....",
        ".#...#...",
        ".#####...",
        ".#...#...",
        "..###....",
        "......#..",
        ".......#.",
        "........#",
    ]),
    "focus": mask(
        *PL([(4.6, 9.2), (4.6, 4.6), (9.2, 4.6)], 2.6),
        *PL([(14.8, 4.6), (19.4, 4.6), (19.4, 9.2)], 2.6),
        *PL([(19.4, 14.8), (19.4, 19.4), (14.8, 19.4)], 2.6),
        *PL([(9.2, 19.4), (4.6, 19.4), (4.6, 14.8)], 2.6),
        S((9.8, 12.0), (14.2, 12.0), 2.2),
        S((12.0, 9.8), (12.0, 14.2), 2.2),
    ),
    "cloud": mask(
        C(8.4, 14.6, 4.6), C(12.6, 10.8, 5.8), C(17.8, 14.4, 4.4),
        R(8.4, 15.4, 17.8, 18.8),
        ring=2.1,
    ),
    "gear": mask(
        C(12, 12, 9.0),
        erase=[C(12, 12, 6.3)],
    ) + [(4, 4), (4, 0), (4, 8), (0, 4), (8, 4)],
}


# --------------------------------------------------------------- line icons --
# Each stroke icon is a list of ops in a 24-unit box:
#   ("line", (x1, y1), (x2, y2))
#   ("poly", [(x, y), ...], closed)
#   ("circ", cx, cy, r, filled)
#   ("arc", cx, cy, r, start_deg, end_deg)   # 0 = east, clockwise on screen
def _mirror_ops(ops):
    out = []
    for op in ops:
        if op[0] == "line":
            out.append(("line", (24 - op[1][0], op[1][1]), (24 - op[2][0], op[2][1])))
        elif op[0] == "poly":
            out.append(("poly", [(24 - x, y) for x, y in op[1]], op[2]))
        elif op[0] == "circ":
            out.append(("circ", 24 - op[1], op[2], op[3], op[4]))
        elif op[0] == "arc":
            out.append(("arc", 24 - op[1], op[2], op[3], 180 - op[5], 180 - op[4]))
        elif op[0] == "fillpoly":
            out.append(("fillpoly", [(24 - x, y) for x, y in op[1]]))
    return out


_UNDO_LINE = [
    ("poly", [(8, 5), (3.5, 9.5), (8, 14)], False),
    ("poly", [(3.5, 9.5), (14, 9.5)], False),
    ("arc", 14, 14.5, 5, 270, 90),
    ("poly", [(14, 19.5), (9.5, 19.5)], False),
]

LINE = {
    "back": [
        ("line", (19, 12), (5, 12)),
        ("poly", [(11.5, 5.5), (5, 12), (11.5, 18.5)], False),
    ],
    "chevron": [("poly", [(9.5, 5), (16.5, 12), (9.5, 19)], False)],
    "close": [("line", (6.5, 6.5), (17.5, 17.5)), ("line", (17.5, 6.5), (6.5, 17.5))],
    "check": [("poly", [(5, 12.5), (10, 17.5), (19, 7.5)], False)],
    "plus": [("line", (12, 5), (12, 19)), ("line", (5, 12), (19, 12))],
    "more": [("circ", 5.5, 12, 1.5, True), ("circ", 12, 12, 1.5, True), ("circ", 18.5, 12, 1.5, True)],
    "nav": [
        ("fillpoly", [(20, 4), (4, 11.4), (10.6, 13.4)]),
        ("fillpoly", [(20, 4), (13.8, 19.6), (11.4, 13.2)]),
    ],
    "sun": [("circ", 12, 12, 4, False)] + [
        ("line", (12 + 6.6 * math.cos(math.radians(a)), 12 + 6.6 * math.sin(math.radians(a))),
         (12 + 9 * math.cos(math.radians(a)), 12 + 9 * math.sin(math.radians(a))))
        for a in range(0, 360, 45)
    ],
    "moon": [("arc", 12, 12, 7.2, 55, 305), ("arc", 15.6, 10.4, 6.0, 110, 250)],
    "spark": [
        ("line", (12, 3), (12, 21)),
        ("line", (3, 12), (21, 12)),
        ("line", (7.4, 7.4), (16.6, 16.6)),
        ("line", (16.6, 7.4), (7.4, 16.6)),
    ],
    "download": [
        ("line", (12, 4), (12, 15)),
        ("poly", [(7.5, 10.5), (12, 15), (16.5, 10.5)], False),
        ("poly", [(5, 15.5), (5, 19.5), (19, 19.5), (19, 15.5)], False),
    ],
    "upload": [
        ("line", (12, 15), (12, 4)),
        ("poly", [(7.5, 8.5), (12, 4), (16.5, 8.5)], False),
        ("poly", [(5, 15.5), (5, 19.5), (19, 19.5), (19, 15.5)], False),
    ],
    "undo": _UNDO_LINE,
    "redo": _mirror_ops(_UNDO_LINE),
    "fit": [
        ("poly", [(4, 9), (4, 4), (9, 4)], False),
        ("poly", [(15, 4), (20, 4), (20, 9)], False),
        ("poly", [(20, 15), (20, 20), (15, 20)], False),
        ("poly", [(9, 20), (4, 20), (4, 15)], False),
    ],
    "layers": [
        ("poly", [(12, 3.2), (20, 7.6), (12, 12), (4, 7.6)], True),
        ("poly", [(4, 12), (12, 16.4), (20, 12)], False),
        ("poly", [(4, 16.2), (12, 20.6), (20, 16.2)], False),
    ],
    "grid": [
        ("poly", [(4.5, 4.5), (19.5, 4.5), (19.5, 19.5), (4.5, 19.5)], True),
        ("line", (12, 4.5), (12, 19.5)),
        ("line", (4.5, 12), (19.5, 12)),
    ],
    "review": [
        ("poly", [(7.5, 3), (16.5, 3), (16.5, 21), (7.5, 21)], True),
        ("line", (10.6, 18), (13.4, 18)),
    ],
    "search": [
        ("circ", 10.8, 10.8, 6.3, False),
        ("line", (15.6, 15.6), (20, 20)),
    ],
    "eye": [
        ("arc", 12, 18.2, 11.4, 223, 317),
        ("arc", 12, 5.8, 11.4, 43, 137),
        ("circ", 12, 12, 2.4, True),
    ],
    "pin": [
        ("poly", [(8, 3.5), (16, 3.5), (15, 9), (17.5, 13), (6.5, 13), (9, 9)], True),
        ("line", (12, 13), (12, 20.5)),
    ],
    "save": [
        ("poly", [(5, 4), (16, 4), (19.5, 7.5), (19.5, 20), (5, 20)], True),
        ("poly", [(8, 4), (8, 9.5), (15, 9.5), (15, 4)], False),
        ("poly", [(8, 20), (8, 14.5), (16, 14.5), (16, 20)], False),
    ],
    "save-as": [
        ("poly", [(4.5, 4), (15, 4), (18.5, 7.5), (18.5, 13)], False),
        ("poly", [(4.5, 4), (4.5, 20), (11, 20)], False),
        ("poly", [(12.5, 20.5), (13.5, 17), (19, 11.5), (21, 13.5), (15.5, 19)], False),
    ],
    "motion": [
        ("poly", [(7, 4.5), (15, 9), (15, 15), (7, 19.5)], True),
        ("line", (19, 4), (21.5, 6.5)),
        ("line", (19, 20), (21.5, 17.5)),
    ],
    "select": [
        ("fillpoly", [(6.5, 3), (6.5, 17.5), (10.3, 14.2), (12.8, 20), (15.4, 18.8), (12.9, 13.2), (18.2, 12.6)]),
    ],
    "direct-select": [
        ("poly", [(6.5, 3), (6.5, 17.5), (10.3, 14.2), (12.8, 20), (15.4, 18.8), (12.9, 13.2), (18.2, 12.6)], True),
    ],
    "pen": [
        ("poly", [(12, 3), (18.6, 9.6), (12, 21), (5.4, 9.6)], True),
        ("line", (12, 9.6), (12, 13.2)),
        ("circ", 12, 15.6, 1.4, True),
    ],
    "curvature-pen": [
        ("poly", [(4.5, 19), (4.5, 9), (19.5, 15), (19.5, 5)], False),
        ("circ", 4.5, 19, 2, True),
        ("circ", 19.5, 5, 2, True),
    ],
    "text": [
        ("line", (5, 6), (19, 6)),
        ("line", (12, 6), (12, 19)),
        ("line", (9, 19), (15, 19)),
    ],
    "picker": [
        ("line", (4.5, 19.5), (11.5, 12.5)),
        ("poly", [(9.5, 7.5), (16.5, 14.5), (13.5, 17.5), (6.5, 10.5)], True),
        ("poly", [(14, 4.5), (19.5, 10)], False),
        ("line", (14, 4.5), (14, 7.5)),
        ("circ", 13.5, 6, 1.2, True),
    ],
    "lasso": [
        ("arc", 12, 9, 7.2, 0, 360),
        ("poly", [(7.5, 14), (5.5, 18.5), (8.5, 21), (6, 22.5)], False),
    ],
    "pencil": [
        ("poly", [(4, 20), (4.8, 15.4), (15.2, 5), (19, 8.8), (8.6, 19.2)], True),
        ("line", (13.2, 7), (17, 10.8)),
    ],
    "brush": [
        ("line", (20.5, 3.5), (11.5, 12.5)),
        ("poly", [(8.6, 12.4), (11.6, 15.4), (7, 20.5), (3.5, 20.5), (3.5, 17)], True),
    ],
    "magic-wand": [
        ("line", (4, 20), (15, 9)),
        ("line", (18, 3.5), (18, 9.5)),
        ("line", (15, 6.5), (21, 6.5)),
        ("line", (17.4, 4.1), (18.6, 5.3)),
        ("line", (17.4, 8.9), (18.6, 7.7)),
    ],
    "bucket": [
        ("poly", [(5.5, 10.5), (12.5, 3.5), (20.5, 11.5), (13.5, 18.5)], True),
        ("poly", [(9, 14), (4.5, 18.5), (9, 20)], False),
        ("line", (20, 14.5), (20, 20.5)),
    ],
    "crop": [
        ("poly", [(7, 3), (7, 17), (21, 17)], False),
        ("poly", [(3, 7), (17, 7), (17, 21)], False),
    ],
    "trace": [
        ("poly", [(5, 5), (19, 5), (19, 19), (5, 19)], True),
        ("poly", [(8.5, 15.8), (11, 11.5), (13.4, 14.5), (15.6, 9.2)], False),
        ("circ", 15.6, 9.2, 1.6, True),
    ],
    "zoom-in": [
        ("circ", 10.6, 10.6, 6.4, False),
        ("line", (15.2, 15.2), (20.2, 20.2)),
        ("line", (7.4, 10.6), (13.8, 10.6)),
        ("line", (10.6, 7.4), (10.6, 13.8)),
    ],
    "zoom-out": [
        ("circ", 10.6, 10.6, 6.4, False),
        ("line", (15.2, 15.2), (20.2, 20.2)),
        ("line", (7.4, 10.6), (13.8, 10.6)),
    ],
    "focus": [
        ("poly", [(4, 9), (4, 4), (9, 4)], False),
        ("poly", [(15, 4), (20, 4), (20, 9)], False),
        ("poly", [(20, 15), (20, 20), (15, 20)], False),
        ("poly", [(9, 20), (4, 20), (4, 15)], False),
        ("line", (12, 9.5), (12, 14.5)),
        ("line", (9.5, 12), (14.5, 12)),
    ],
    "cloud": [
        ("circ", 8.6, 14.4, 4.2, False),
        ("circ", 12.8, 10.8, 5.2, False),
        ("circ", 17.6, 14.2, 3.8, False),
        ("line", (6.2, 18.2), (17.6, 18.2)),
    ],
    "gear": [
        ("circ", 12, 12, 7.4, False),
        ("circ", 12, 12, 2.2, False),
        ("line", (12, 2.2), (12, 4.6)),
        ("line", (12, 19.4), (12, 21.8)),
        ("line", (2.2, 12), (4.6, 12)),
        ("line", (19.4, 12), (21.8, 12)),
    ],
}


# ---------------------------------------------------------------- rendering --
def draw_dots(draw, name, x, y, box, color):
    """Draw dotted icon `name` with top-left at (x, y), box = edge in px."""
    for col, row in DOTS[name]:
        cx, cy = grid_xy(col, row, box)
        r = DOT_R * box / 24.0
        draw.ellipse((x + cx - r, y + cy - r, x + cx + r, y + cy + r), fill=color)


def _arc_points(cx, cy, r, a0, a1, step=6):
    n = max(2, int(abs(a1 - a0) / step) + 1)
    pts = []
    for i in range(n + 1):
        a = math.radians(a0 + (a1 - a0) * i / n)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def draw_line_icon(draw, name, x, y, box, color, width=2.0):
    """Draw the stroke icon `name` with top-left at (x, y), box = edge in px."""
    k = box / 24.0
    w = max(1, round(width * k))
    cap = w / 2.0

    def P(p):
        return (x + p[0] * k, y + p[1] * k)

    def stroke(pts, closed=False):
        pts = [P(p) for p in pts]
        if closed:
            pts = pts + [pts[0]]
        draw.line(pts, fill=color, width=w, joint="curve")
        for p in pts:
            draw.ellipse((p[0] - cap, p[1] - cap, p[0] + cap, p[1] + cap), fill=color)

    for op in LINE[name]:
        kind = op[0]
        if kind == "line":
            stroke([op[1], op[2]])
        elif kind == "poly":
            stroke(op[1], op[2])
        elif kind == "circ":
            cx, cy = P((op[1], op[2]))
            r = op[3] * k
            if op[4]:
                draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color)
            else:
                draw.ellipse((cx - r - cap, cy - r - cap, cx + r + cap, cy + r + cap), outline=color, width=w)
        elif kind == "arc":
            stroke(_arc_points(op[1], op[2], op[3], op[4], op[5]))
        elif kind == "fillpoly":
            draw.polygon([P(p) for p in op[1]], fill=color)
