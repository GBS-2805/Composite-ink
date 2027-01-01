#!/usr/bin/env python3
"""Emit the debug default file: the app's main pages as editable boards.

Source of truth: the dotted mockups (render.py, icons.py) and the brand fonts.
Writes app/src/debug/assets/default_board.gzip (gzipped BoardFile JSON, debug builds only).
Run:  python3 mockups/dotted/gen_pages.py
"""
import gzip
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
import icons  # noqa: E402
import render  # noqa: E402

OUT = os.path.join(ROOT, "app", "src", "debug", "assets", "default_board.gzip")

# The canvas draws text at 10 px minimum (CanvasRenderer fs.coerceIn(10f, 96f)).
# The mockup design is 411 x 913 with 6.4 px meta text, so every page is drawn at
# 1.6x: the smallest text becomes 10.24 px and the whole layout keeps its shape.
SCALE = 1.6
PW, PH = render.PW, render.PH
JAK = "Plus Jakarta Sans"
MONO = "JetBrains Mono"
t = render.THEMES["dark"]

# Background dots are the editor's canvas grid, not layers.
render.dots_bg = lambda *a, **k: None


def rgba(col):
    if col is None:
        return None
    if isinstance(col, str):
        h = col.lstrip("#")
        return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 1.0)
    if len(col) == 4:
        a = col[3]
        a = a / 255.0 if a > 1 else float(a)
        return (col[0], col[1], col[2], a)
    return (col[0], col[1], col[2], 1.0)


def hex_of(c):
    return "#%02X%02X%02X" % (int(c[0]), int(c[1]), int(c[2]))


def r2(v):
    return round(float(v), 2)


def dot_contour(cx, cy, r, tag):
    k = 0.5522847498 * r
    pts = [
        (cx + r, cy, cx + r, cy - k, cx + r, cy + k),
        (cx, cy + r, cx + k, cy + r, cx - k, cy + r),
        (cx - r, cy, cx - r, cy + k, cx - r, cy - k),
        (cx, cy - r, cx - k, cy - r, cx + k, cy - r),
    ]
    return [
        {"id": f"{tag}a{i}", "x": r2(p[0]), "y": r2(p[1]), "inX": r2(p[2]), "inY": r2(p[3]),
         "outX": r2(p[4]), "outY": r2(p[5]), "mode": "CORNER"}
        for i, p in enumerate(pts)
    ]


def dotted_path(name, cx, cy, box, color, tag):
    """One editable PATH node for a dotted icon: one round contour per dot."""
    c = rgba(color)
    b = box * SCALE
    x0, y0 = (cx - box / 2) * SCALE, (cy - box / 2) * SCALE
    r = icons.DOT_R * b / icons.BOX
    contours = []
    for col, row in icons.DOTS[name]:
        gx, gy = icons.grid_xy(col, row, b)
        contours.append(dot_contour(gx, gy, r, f"{tag}d{len(contours)}"))
    if not contours:
        return None
    return {
        "id": tag, "name": f"icon · {name}", "type": "PATH",
        "x": r2(x0), "y": r2(y0), "width": r2(b), "height": r2(b),
        "fill": {"solidHex": hex_of(c)}, "opacity": r2(c[3]),
        "strokeWidth": 0, "closed": True, "evenOddFill": True,
        "anchors": contours[0], "extraContours": contours[1:],
    }


class NodePen:
    """Same drawing calls as render.Pen, but records editable scene nodes."""

    def __init__(self, board_id, w, h):
        self.board_id = board_id
        self.w = w
        self.h = h
        self.nodes = []
        self._n = 0

    def _id(self):
        self._n += 1
        return f"{self.board_id}-{self._n:04d}"

    def _add(self, node):
        node["artboardId"] = self.board_id
        self.nodes.append(node)

    # -- shapes ---------------------------------------------------------
    def rr(self, x, y, w, h, r=0, fill=None, outline=None, ow=1.0):
        self._shape("RECT", self._id(), "card" if r > 0 else "rect", x, y, w, h, r, fill, outline, ow)

    def rect(self, x, y, w, h, fill):
        self._shape("RECT", self._id(), "rect", x, y, w, h, 0, fill, None, 0)

    def _shape(self, typ, nid, name, x, y, w, h, r, fill, outline, ow):
        fc, oc = rgba(fill), rgba(outline)
        node = {"id": nid, "name": name, "type": typ,
                "x": r2(x * SCALE), "y": r2(y * SCALE), "width": r2(max(0.5, w * SCALE)),
                "height": r2(max(0.5, h * SCALE)), "cornerRadius": r2(r * SCALE)}
        if fc is not None:
            node["fill"] = {"solidHex": hex_of(fc)}
            node["opacity"] = r2(fc[3])
        else:
            node["fill"] = {"solidHex": "transparent"}
            if oc is not None:
                node["opacity"] = r2(oc[3])
        if oc is not None:
            node["strokeHex"] = hex_of(oc)
            node["strokeWidth"] = r2(ow * SCALE)
        self._add(node)

    def circ(self, cx, cy, r, fill=None, outline=None, ow=1.0):
        fc, oc = rgba(fill), rgba(outline)
        nid = self._id()
        node = {"id": nid, "name": "circle", "type": "ELLIPSE",
                "x": r2((cx - r) * SCALE), "y": r2((cy - r) * SCALE),
                "width": r2(2 * r * SCALE), "height": r2(2 * r * SCALE)}
        if fc is not None:
            node["fill"] = {"solidHex": hex_of(fc)}
            node["opacity"] = r2(fc[3])
        else:
            node["fill"] = {"solidHex": "transparent"}
            if oc is not None:
                node["opacity"] = r2(oc[3])
        if oc is not None:
            node["strokeHex"] = hex_of(oc)
            node["strokeWidth"] = r2(ow * SCALE)
        self._add(node)

    def cap(self, cx, cy, r, fill):
        self.circ(cx, cy, r, fill=fill)

    def line(self, pts, color, w=1.5):
        for i in range(len(pts) - 1):
            a, b = pts[i], pts[i + 1]
            node = {"id": self._id(), "name": "line", "type": "LINE",
                    "x": r2(min(a[0], b[0]) * SCALE), "y": r2(min(a[1], b[1]) * SCALE),
                    "width": r2(max(1, abs(b[0] - a[0])) * SCALE), "height": r2(max(1, abs(b[1] - a[1])) * SCALE),
                    "strokeHex": hex_of(rgba(color)), "strokeWidth": r2(w * SCALE)}
            self._add(node)

    def poly(self, pts, fill):
        x0 = min(p[0] for p in pts)
        y0 = min(p[1] for p in pts)
        w = max(1.0, max(p[0] for p in pts) - x0)
        h = max(1.0, max(p[1] for p in pts) - y0)
        anchors = [{"id": f"p{i}", "x": r2((p[0] - x0) * SCALE), "y": r2((p[1] - y0) * SCALE),
                    "inX": r2((p[0] - x0) * SCALE), "inY": r2((p[1] - y0) * SCALE),
                    "outX": r2((p[0] - x0) * SCALE), "outY": r2((p[1] - y0) * SCALE),
                    "mode": "CORNER"} for i, p in enumerate(pts)]
        c = rgba(fill)
        self._add({"id": self._id(), "name": "polygon", "type": "PATH",
                   "x": r2(x0 * SCALE), "y": r2(y0 * SCALE), "width": r2(w * SCALE), "height": r2(h * SCALE),
                   "fill": {"solidHex": hex_of(c)}, "opacity": r2(c[3]), "strokeWidth": 0,
                   "closed": True, "anchors": anchors})

    def shadow(self, *a, **k):
        pass

    # -- text -----------------------------------------------------------
    def _measure(self, s, fam, size, wght, track):
        f = render.font(fam, size * SCALE * 2, wght)
        if not track:
            return f.getlength(s) / (SCALE * 2)
        return (sum(f.getlength(ch) for ch in s) + track * size * SCALE * 2 * max(0, len(s) - 1)) / (SCALE * 2)

    def tw(self, s, fam="jak", size=12, wght=500, track=0.0):
        return self._measure(s, fam, size, wght, track)

    def text(self, x, y, s, fam="jak", size=12, wght=500, color=None, anchor="l", track=0.0):
        c = rgba(color if color is not None else (255, 255, 255, 255))
        fs = max(10.0, size * SCALE)
        w = self._measure(s, fam, fs / SCALE, wght, track)
        left = x if anchor == "l" else (x - w / 2 if anchor == "m" else x - w)
        wght = int(max(100, min(900, round(wght))))
        box = max(w * SCALE, len(s) * fs * 0.62) + 8
        # Keep the text box inside the board so its bounds never stick out.
        box = min(box, max(fs, self.w * SCALE - left * SCALE))
        self._add({"id": self._id(), "name": s[:32], "type": "TEXT",
                   "x": r2(left * SCALE), "y": r2((y - size * 0.95) * SCALE),
                   "width": r2(box), "height": r2(fs * 1.5),
                   "fill": {"solidHex": hex_of(c)}, "opacity": r2(c[3]),
                   "text": s, "fontSize": r2(fs), "fontWeight": wght,
                   "fontFamily": JAK if fam == "jak" else MONO,
                   "textColorHex": hex_of(c), "letterSpacingEm": r2(track)})

    # -- icons ----------------------------------------------------------
    def icon(self, style, name, cx, cy, color, box=22, lw=2.0):
        if name not in icons.DOTS:
            raise KeyError(f"no dotted icon named {name}")
        nid = self._id()
        node = dotted_path(name, cx, cy, box, color, nid)
        if node is not None:
            self._add(node)


# ------------------------------------------------------------------ boards --
BOARDS = []  # (artboard dict, NodePen)


def new_board(bid, name, w=PW, h=PH):
    ab = {"id": bid, "name": name, "x": 0, "y": 0, "width": r2(w * SCALE), "height": r2(h * SCALE),
          "backgroundHex": t["bg"], "group": "UI", "tags": ["ui", "app"]}
    p = NodePen(bid, w, h)
    BOARDS.append((ab, p))
    return p


def page_home():
    p = new_board("ui-01-home", "01 · Canvas · Home")
    render.studio(p, t, "dotted")


def page_tools():
    p = new_board("ui-02-tools", "02 · Canvas · Tools")
    render.phone_tools(p, t, "dotted")


def page_menu():
    p = new_board("ui-03-menu", "03 · Canvas · More menu")
    render.phone_menu(p, t, "dotted")


def page_pills():
    p = new_board("ui-04-pills", "04 · Canvas · Pills")
    render.phone_pills(p, t, "dotted")


def page_export():
    p = new_board("ui-05-export", "05 · Canvas · Export sheet")
    render.phone_sheet(p, t, "dotted")


def page_icons():
    p = new_board("ui-12-icons", "12 · Brand · Icons", PW, 1600)
    ink, muted, lav = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"])
    p.rect(0, 0, PW, 1600, fill=t["bg"])
    p.text(20, 56, "Brand · Dotted icons", "jak", 23, 800, ink)
    p.text(20, 76, "PULSE DOT ICONS STANDARD · 48 BOX · 11×11 LATTICE · PITCH 4 · DOT R 1.62",
           "mono", 6.4, 500, muted, track=0.12)
    p.rect(20, 92, PW - 40, 1, fill=render.A(t, "ink", t["lineA"]))
    names = sorted(icons.DOTS)
    cols, cw = 6, 63.0
    x0 = (PW - cols * cw) / 2
    y0, rh = 108, 82.0
    for i, name in enumerate(names):
        col, row = i % cols, i // cols
        cx = x0 + col * cw + cw / 2
        cy = y0 + row * rh + 26
        p.rr(x0 + col * cw + 3, y0 + row * rh, cw - 6, rh - 6, 12,
             fill=render.A(t, "ink", 0.035), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", name, cx, cy, ink, 32)
        p.text(cx, cy + 42, name, "jak", 6.4, 600, muted, anchor="m", track=0.02)
    p.text(20, 108 + (len(names) + cols - 1) // cols * rh + 22, "99 MARKS · TAP ONE IN THE ICONS SHEET TO PLACE IT",
           "mono", 6.4, 500, lav, track=0.12)


def page_type():
    p = new_board("ui-13-type", "13 · Brand · Type")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    p.rect(0, 0, PW, PH, fill=t["bg"])
    p.text(20, 56, "Brand · Type", "jak", 23, 800, ink)
    p.text(20, 76, "PLUS JAKARTA SANS · JETBRAINS MONO · VARIABLE · OFL", "mono", 6.4, 500, muted, track=0.12)
    p.rect(20, 92, PW - 40, 1, fill=render.A(t, "ink", t["lineA"]))
    y = 128
    for wght, label in [(200, "ExtraLight"), (300, "Light"), (400, "Regular"), (500, "Medium"),
                        (600, "SemiBold"), (700, "Bold"), (800, "ExtraBold")]:
        p.text(20, y + 8, "Aa", "jak", 28, wght, ink)
        p.text(86, y, "Plus Jakarta Sans", "jak", 12, wght, ink)
        p.text(86, y + 14, f"WGHT {wght} · {label.upper()} · THE QUICK BROWN FOX JUMPS OVER THE LAZY DOG",
               "mono", 6.4, 500, muted, track=0.08)
        y += 48
    p.rect(20, y - 8, PW - 40, 1, fill=render.A(t, "ink", t["lineA"]))
    y += 22
    for wght, label in [(100, "Thin"), (300, "Light"), (400, "Regular"), (600, "SemiBold"), (800, "ExtraBold")]:
        p.text(20, y + 8, "Aa", "mono", 26, wght, lav)
        p.text(86, y, "JetBrains Mono", "mono", 12, wght, ink)
        p.text(86, y + 14, f"WGHT {wght} · {label.upper()} · 0123456789 {{ }} = ; < > · 402 × 874", "mono", 6.4, 500, muted,
               track=0.08)
        y += 40
    p.rect(20, y + 4, PW - 40, 1, fill=render.A(t, "ink", t["lineA"]))
    y += 36
    p.text(20, y, "COLOUR TOKENS", "mono", 6.4, 500, muted, track=0.14)
    sw = [("bg", t["bg"]), ("surface", t["surface"]), ("ink", t["ink"]), ("lav", t["lav"]),
          ("amber", t["amber"]), ("orange", t["orange"]), ("cobalt", t["cobalt"])]
    for i, (name, col) in enumerate(sw):
        sx = 20 + i * 54
        p.rr(sx, y + 14, 44, 44, 12, fill=col, outline=render.A(t, "ink", t["lineB"]), ow=1.0)
        p.text(sx, y + 74, name, "mono", 6.4, 500, muted)
        p.text(sx, y + 86, col, "mono", 6.4, 500, muted)
    p.rr(20, y + 112, 371, 46, 23, fill=lav)
    p.text(PW / 2, y + 140, "Apply brand type", "jak", 13.5, 760, lav_in, anchor="m")


def sheet_base(p, title, sub, tabs, active, body_top=331):
    """Sheet over the dimmed canvas, same header as the approved Export sheet."""
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    render.studio(p, t, "dotted")
    scrim = t["scrim"]
    p.rect(0, 150, PW, PH - 150, fill=(scrim[0], scrim[1], scrim[2], scrim[3]))
    sy = 216
    p.rr(0, sy, PW, PH - sy + 40, 28, fill=t["sheet"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.rr(PW / 2 - 17, sy + 10, 34, 4, 2, fill=render.A(t, "ink", 0.3))
    hy = sy + 52
    p.circ(32, hy, 20, fill=render.A(t, "ink", 0.035), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", "back", 32, hy, ink, 22)
    p.circ(341, hy, 20, fill=render.A(t, "ink", 0.035), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", "search", 341, hy, ink, 21)
    p.circ(385, hy, 20, fill=render.A(t, "ink", 0.035), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", "close", 385, hy, ink, 21)
    p.text(62, hy + 4.5, title, "jak", 18.5, 800, ink)
    p.text(62, hy + 18, sub, "mono", 6.4, 500, muted, track=0.16)
    ty, tx = 292, 16.0
    for name in tabs:
        on = name == active
        tw = p.tw(name, "jak", 11.5, 720 if on else 600)
        w = tw + 22
        if on:
            p.rr(tx, ty, w, 28, 14, fill=lav)
            p.text(tx + w / 2, ty + 18.4, name, "jak", 11.5, 750, lav_in, anchor="m")
        else:
            p.text(tx + w / 2, ty + 18.4, name, "jak", 11.5, 600, muted, anchor="m")
        tx += w + 3
    p.rect(0, body_top, PW, 1, fill=render.A(t, "ink", t["lineA"]))


def toggle(p, x, y, on):
    p.rr(x, y, 42, 24, 12, fill=render.rgba(t["lav"]) if on else render.A(t, "ink", 0.14))
    p.circ(x + (30 if on else 12), y + 12, 9, fill=render.rgba(t["lavInk"]) if on else render.rgba(t["ink"]))


def setting_row(p, icon_name, y, title, value="", on=None, chevron=False):
    ink, muted = render.rgba(t["ink"]), render.rgba(t["muted"])
    p.icon("dots", icon_name, 34, y + 22, ink, 22)
    p.text(60, y + 26, title, "jak", 12.5, 620, ink)
    if on is not None:
        toggle(p, PW - 58, y + 10, on)
    elif value:
        p.text(PW - 20, y + 25, value, "mono", 7.6, 500, muted, anchor="r", track=0.06)
    if chevron:
        p.icon("dots", "chevron", PW - 30, y + 22, muted, 16)
    p.rect(60, y + 44, PW - 80, 1, fill=render.A(t, "ink", t["lineA"]))


def page_inspector():
    p = new_board("ui-06-inspector", "06 · Canvas · Inspector")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    sheet_base(p, "Inspector", "INSPECTOR / LAYERS", ["Edit", "Layers", "Styles", "Library", "Motion", "More"], "Edit")
    p.text(18, 372, "Hero title", "jak", 23, 800, ink)
    p.text(18, 392, "Text layer · 1 selected", "jak", 11.5, 500, muted)
    cw = (PW - 36 - 10) / 2
    for i, (k, v) in enumerate([("X", "54"), ("Y", "244"), ("W", "303"), ("H", "96")]):
        x = 18 + (i % 2) * (cw + 10)
        y = 410 + (i // 2) * 52
        p.rr(x, y, cw, 42, 12, fill=render.A(t, "ink", 0.04), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
        p.text(x + 12, y + 17, k, "mono", 6.6, 500, muted, track=0.12)
        p.text(x + 12, y + 33, v, "mono", 9.0, 600, ink)
    y = 526
    for name, val, col in [("Fill", "#0A0A0C", None), ("Stroke", "#2A2A30", None),
                           ("Opacity", "100%", None), ("Corner radius", "12", None)]:
        p.text(18, y + 12, name, "jak", 11.5, 600, muted)
        if name in ("Fill", "Stroke"):
            p.circ(PW - 104, y + 8, 7, fill=val, outline=render.A(t, "ink", t["lineB"]), ow=1.0)
        p.text(PW - 18, y + 12, val, "mono", 8.0, 500, ink, anchor="r", track=0.06)
        p.rect(18, y + 24, PW - 36, 1, fill=render.A(t, "ink", t["lineA"]))
        y += 42
    p.rr(16, 716, PW - 32, 50, 25, fill=lav)
    p.text(PW / 2, 746.6, "Apply changes", "jak", 14, 760, lav_in, anchor="m")
    p.rr(16, 778, PW - 32, 46, 23, fill=None, outline=render.A(t, "ink", t["lineB"]), ow=1.0)
    p.text(PW / 2, 806.6, "Reset layer", "jak", 13.5, 700, ink, anchor="m")


def page_motion():
    p = new_board("ui-07-motion", "07 · Canvas · Motion")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    sheet_base(p, "Motion", "MOTION / TIMELINE", ["Edit", "Layers", "Styles", "Library", "Motion", "More"], "Motion")
    p.text(18, 372, "Make it move.", "jak", 23, 800, ink)
    p.text(18, 392, "Play the board and tune the keyframes.", "jak", 11.5, 500, muted)
    p.rr(16, 410, PW - 32, 104, 16, fill=render.A(t, "ink", 0.04), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.circ(46, 462, 20, fill=lav)
    p.icon("dots", "play", 46, 462, lav_in, 18)
    p.rr(80, 434, 300, 1, 0.5, fill=render.A(t, "ink", t["lineB"]))
    for i in range(11):
        tx = 80 + i * 30
        p.rr(tx, 428, 1, 12 if i % 5 == 0 else 7, 0.5, fill=render.A(t, "ink", t["lineB"]))
    p.rr(140, 420, 2, 64, 1, fill=lav)
    p.circ(141, 420, 4, fill=lav)
    for i, (kname, x) in enumerate([("key 1", 112), ("key 2", 141), ("key 3", 206), ("key 4", 300)]):
        p.icon("dots", "diamond", x, 470, lav if i < 2 else render.A(t, "ink", 0.55), 13)
    p.rr(80, 482, 300, 2, 1, fill=render.A(t, "ink", t["lineA"]))
    y = 540
    for name, val in [("Duration", "2400 ms"), ("Easing", "Ease out"), ("Delay", "120 ms"), ("Stagger", "40 ms")]:
        p.text(18, y + 8, name, "jak", 11.5, 600, muted)
        p.text(PW - 18, y + 8, val, "mono", 8.0, 500, ink, anchor="r", track=0.06)
        p.rect(18, y + 20, PW - 36, 1, fill=render.A(t, "ink", t["lineA"]))
        y += 40
    p.text(18, y + 16, "Loop", "jak", 11.5, 600, muted)
    toggle(p, PW - 58, y, True)
    p.rr(16, 700, PW - 32, 50, 25, fill=lav)
    p.text(PW / 2, 730.6, "Preview motion", "jak", 14, 760, lav_in, anchor="m")
    p.rr(16, 762, PW - 32, 46, 23, fill=None, outline=render.A(t, "ink", t["lineB"]), ow=1.0)
    p.text(PW / 2, 790.6, "Export motion", "jak", 13.5, 700, ink, anchor="m")
    p.text(18, 884, "TIMELINE · 0.0 s", "mono", 8.0, 550, muted, track=0.14)
    p.text(PW - 18, 884, "LOOP ON", "mono", 8.0, 550, muted, anchor="r", track=0.14)


def page_settings():
    p = new_board("ui-08-settings", "08 · Canvas · Settings")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    sheet_base(p, "Settings", "SETTINGS / APP", ["General", "Editing", "Wheel", "About"], "General")
    p.text(18, 372, "Studio settings", "jak", 23, 800, ink)
    p.text(18, 392, "One glance at the look and the feel.", "jak", 11.5, 500, muted)
    p.text(18, 428, "THEME", "mono", 6.4, 500, muted, track=0.14)
    p.rr(16, 438, PW - 32, 46, 23, fill=render.A(t, "ink", 0.04), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.rr(20, 442, (PW - 40) / 2, 38, 19, fill=lav)
    p.icon("dots", "sun", 60, 461, lav_in, 18)
    p.text(76, 465, "Dark", "jak", 12.5, 700, lav_in)
    p.icon("dots", "eye", 232, 461, ink, 18)
    p.text(248, 465, "Light", "jak", 12.5, 600, muted)
    y = 506
    for icon_name, title, value, on, chev in [
        ("grid", "Snap to grid", "", True, False),
        ("layers", "Smart guides", "", True, False),
        ("nav", "Tool wheel", "Lavender", None, True),
        ("pin", "Haptics", "", True, False),
        ("eye-off", "Reduce motion", "", False, False),
        ("sun", "High contrast", "", False, False),
        ("frame", "Default board", "Phone 393 × 852", None, True),
    ]:
        setting_row(p, icon_name, y, title, value, on, chev)
        y += 44
    p.rr(16, y + 10, PW - 32, 50, 25, fill=lav)
    p.text(PW / 2, y + 40.6, "Save settings", "jak", 14, 760, lav_in, anchor="m")
    p.text(18, 898, "MOTION LAB · INK STUDIO", "mono", 8.0, 550, muted, track=0.14)
    p.text(PW - 18, 898, "1.1.31", "mono", 8.0, 550, muted, anchor="r", track=0.14)


def page_explore():
    p = new_board("ui-09-explore", "09 · Explore")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    render.draw_status(p, t)
    p.rect(0, 44, PW, 53, fill=t["bg2"])
    p.rect(0, 97, PW, 1, fill=render.A(t, "ink", t["lineA"]))
    for i in range(6):
        a = math.radians(60 * i - 90)
        p.cap(32 + 5.6 * math.cos(a), 70 + 5.6 * math.sin(a), 1.7, render.rgba(t["lav"]))
    p.text(46, 75.2, "Motion Lab", "jak", 15, 700, ink)
    p.text(248, 74.4, "Studio", "jak", 12, 600, muted, anchor="m")
    p.rr(318, 54, 76, 32, 16, fill=lav)
    p.icon("dots", "search", 336, 70, lav_in, 17)
    p.text(348, 74.4, "Explore", "jak", 12.5, 750, lav_in)
    p.rr(16, 120, PW - 32, 42, 21, fill=t["surface"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", "search", 40, 141, ink, 19)
    p.text(58, 145, "Search CC0 images", "jak", 11.5, 500, muted)
    tx = 16.0
    for name, on in [("All", True), ("Photos", False), ("Shapes", False), ("Textures", False), ("Saved", False)]:
        tw = p.tw(name, "jak", 11.5, 700 if on else 600)
        w = tw + 22
        p.rr(tx, 176, w, 28, 14, fill=lav if on else render.A(t, "ink", 0.04),
             outline=None if on else render.A(t, "ink", t["lineA"]), ow=1.0)
        p.text(tx + w / 2, 194.4, name, "jak", 11.5, 700 if on else 600, lav_in if on else muted, anchor="m")
        tx += w + 4
    p.text(18, 236, "CC0 LIBRARY", "mono", 8.2, 550, ink, track=0.14)
    p.text(PW - 18, 236, "128 ASSETS", "mono", 6.6, 500, muted, anchor="r", track=0.14)
    cards = [("#F3EFE6", "#F59E0B", "Poster grid", "CC0 · 4 files"), ("#B583CE", "#24152E", "Lilac tiles", "CC0 · 9 files"),
             ("#638BFF", "#08102A", "Glass dock", "CC0 · 3 files"), ("#18181B", "#E2B6F6", "Dark frames", "CC0 · 6 files"),
             ("#FF6A2B", "#1A1206", "Orange slips", "CC0 · 5 files"), ("#EFECE4", "#121211", "Paper texture", "CC0 · 8 files")]
    cw = (PW - 36 - 12) / 2
    for i, (bg, fg, title, meta) in enumerate(cards):
        x = 18 + (i % 2) * (cw + 12)
        y = 252 + (i // 2) * 186
        p.rr(x, y, cw, 172, 16, fill=t["surface"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
        p.rr(x + 8, y + 8, cw - 16, 108, 12, fill=bg)
        p.circ(x + 30, y + 34, 9, fill=fg)
        p.rr(x + 16, y + 92, cw - 70, 6, 3, fill=fg)
        p.text(x + 12, y + 138, title, "jak", 12, 650, ink)
        p.text(x + 12, y + 154, meta, "mono", 6.4, 500, muted, track=0.1)
        p.icon("dots", "arrow-up-right", x + cw - 22, y + 140, muted, 16)
    p.rr(16, 828, PW - 32, 44, 22, fill=render.A(t, "ink", 0.04), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", "bookmark", 44, 850, ink, 19)
    p.text(64, 854, "Saved assets", "jak", 12.5, 650, ink)
    p.icon("dots", "chevron", PW - 40, 850, muted, 16)


def top_bar(p, active="Studio"):
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    render.draw_status(p, t)
    p.rect(0, 44, PW, 53, fill=t["bg2"])
    p.rect(0, 97, PW, 1, fill=render.A(t, "ink", t["lineA"]))
    for i in range(6):
        a = math.radians(60 * i - 90)
        p.cap(32 + 5.6 * math.cos(a), 70 + 5.6 * math.sin(a), 1.7, render.rgba(t["lav"]))
    p.text(46, 75.2, "Motion Lab", "jak", 15, 700, ink)
    if active == "Studio":
        p.rr(224, 54, 76, 32, 16, fill=lav)
        p.icon("dots", "layers", 242, 70, lav_in, 17)
        p.text(254, 74.4, "Studio", "jak", 12.5, 750, lav_in)
        p.text(332, 74.4, "Explore", "jak", 12, 600, muted, anchor="m")
    else:
        p.text(248, 74.4, "Studio", "jak", 12, 600, muted, anchor="m")
        p.rr(318, 54, 76, 32, 16, fill=lav)
        p.icon("dots", "search", 336, 70, lav_in, 17)
        p.text(348, 74.4, "Explore", "jak", 12.5, 750, lav_in)
    p.icon("dots", "sun", 379, 70, ink, 23)


def screen_header(p, title, sub, back="back"):
    ink, muted = render.rgba(t["ink"]), render.rgba(t["muted"])
    p.circ(30, 132, 20, fill=render.A(t, "ink", 0.035), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", back, 30, 132, ink, 22)
    p.text(62, 132, title, "jak", 19, 800, ink)
    p.text(62, 148, sub, "mono", 6.4, 500, muted, track=0.16)


def page_bench():
    p = new_board("ui-10-bench", "10 · Bench")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    top_bar(p, "Studio")
    screen_header(p, "Bench", "STUDIO / LIVE BLOCKS")
    tx = 18.0
    for name, on in [("Bencho", True), ("Motion Lab", False), ("ReactBits", False), ("blocks.so", False), ("beUI", False)]:
        tw = p.tw(name, "jak", 11.5, 700 if on else 600)
        w = tw + 20
        p.rr(tx, 168, w, 28, 14, fill=lav if on else render.A(t, "ink", 0.04),
             outline=None if on else render.A(t, "ink", t["lineA"]), ow=1.0)
        p.text(tx + w / 2, 186.4, name, "jak", 11.5, 700 if on else 600, lav_in if on else muted, anchor="m")
        tx += w + 4
    p.rr(16, 212, PW - 32, 306, 20, fill=t["surface"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.rr(36, 236, 60, 18, 9, fill=render.A(t, "lav", 0.16))
    p.text(66, 248, "HERO // 01", "mono", 6.4, 600, lav, anchor="m", track=0.12)
    p.text(36, 292, "Make it move.", "jak", 24, 800, ink)
    p.text(36, 312, "A live block. Tweak it, then drop it on the board.", "jak", 11.5, 500, muted)
    p.rr(36, 336, 118, 36, 18, fill=lav)
    p.text(95, 358, "Try the block", "jak", 11.5, 720, lav_in, anchor="m")
    p.rr(164, 336, 92, 36, 18, fill=None, outline=render.A(t, "ink", t["lineB"]), ow=1.0)
    p.text(210, 358, "Edit", "jak", 11.5, 650, ink, anchor="m")
    p.rr(36, 392, PW - 104, 1, 0.5, fill=render.A(t, "ink", t["lineA"]))
    for i, (col, label) in enumerate([("#F59E0B", "Motion"), ("#B583CE", "Tokens"), ("#638BFF", "Export")]):
        x = 36 + i * 104
        p.rr(x, 408, 92, 82, 14, fill=render.A(t, "ink", 0.04), outline=render.A(t, "ink", t["lineA"]), ow=1.0)
        p.circ(x + 20, 430, 8, fill=col)
        p.text(x + 12, 470, label, "jak", 11.5, 650, ink)
    p.text(18, 552, "SHELF · INPUTS", "mono", 8.2, 550, ink, track=0.14)
    p.text(PW - 18, 552, "26 BLOCKS", "mono", 6.6, 500, muted, anchor="r", track=0.14)
    rows = [("input-otp", "One-time code", "Inputs · Bencho"), ("btn-shine", "Shining button", "Buttons · Bencho"),
            ("card-swap", "Card swap", "Cards · Bencho"), ("ascii-wake", "ASCII wake", "Text · Bencho"),
            ("rail-scroll", "Rail scroll", "Scroll · Bencho")]
    for i, (slug, name, meta) in enumerate(rows):
        y = 568 + i * 62
        p.rr(16, y, PW - 32, 54, 14, fill=t["surface"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
        p.rr(26, y + 9, 36, 36, 10, fill=render.A(t, "lav", 0.18))
        p.icon("dots", "frame", 44, y + 27, lav, 17)
        p.text(74, y + 25, name, "jak", 12.5, 650, ink)
        p.text(74, y + 41, meta, "mono", 6.4, 500, muted, track=0.08)
        p.icon("dots", "chevron", PW - 36, y + 27, muted, 16)


def page_catalogue():
    p = new_board("ui-11-catalogue", "11 · Catalogue")
    ink, muted, lav, lav_in = render.rgba(t["ink"]), render.rgba(t["muted"]), render.rgba(t["lav"]), render.rgba(t["lavInk"])
    top_bar(p, "Studio")
    screen_header(p, "Catalogue", "STUDIO / 584 BLOCKS")
    p.rr(16, 166, PW - 32, 42, 21, fill=t["surface"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
    p.icon("dots", "search", 40, 187, ink, 19)
    p.text(58, 191, "Search blocks, brands, kits", "jak", 11.5, 500, muted)
    tx = 16.0
    for name, on in [("All", True), ("Motion Lab", False), ("ReactBits", False), ("blocks.so", False)]:
        tw = p.tw(name, "jak", 11.5, 700 if on else 600)
        w = tw + 22
        p.rr(tx, 220, w, 30, 15, fill=lav if on else render.A(t, "ink", 0.04),
             outline=None if on else render.A(t, "ink", t["lineA"]), ow=1.0)
        p.text(tx + w / 2, 239.4, name, "jak", 11.5, 700 if on else 600, lav_in if on else muted, anchor="m")
        tx += w + 4
    items = [("#F59E0B", "Hero section", "Motion Lab · Hero", "Telemetry eyebrow, heavy headline"),
             ("#B583CE", "Glow button", "Motion Lab · Buttons", "Shine sweep on hover and press"),
             ("#638BFF", "Pricing table", "ReactBits · Pricing", "Three tiers with a highlight"),
             ("#FF6A2B", "Card swap", "Bencho · Cards", "Stacked cards trade places"),
             ("#E2B6F6", "Text reveal", "blocks.so · Text", "Words rise line by line"),
             ("#F2EEE6", "Footer dock", "Motion Lab · Footer", "Links that float on scroll")]
    cw = (PW - 36 - 12) / 2
    for i, (col, name, meta, desc) in enumerate(items):
        x = 18 + (i % 2) * (cw + 12)
        y = 266 + (i // 2) * 198
        p.rr(x, y, cw, 184, 16, fill=t["surface"], outline=render.A(t, "ink", t["lineA"]), ow=1.0)
        p.rr(x + 8, y + 8, cw - 16, 104, 12, fill=render.A(t, "ink", 0.04))
        p.circ(x + cw / 2, y + 60, 22, fill=col)
        p.icon("dots", "play", x + cw / 2, y + 60, render.rgba("#1A1206"), 18)
        p.text(x + 12, y + 134, name, "jak", 12.5, 680, ink)
        p.text(x + 12, y + 150, meta.upper(), "mono", 6.4, 500, lav, track=0.08)
        p.text(x + 12, y + 166, desc, "jak", 10.0, 500, muted)
    p.rr(16, 860, PW - 32, 44, 22, fill=lav)
    p.text(PW / 2, 888, "Open in Bench", "jak", 13, 740, lav_in, anchor="m")


def assemble():
    page_home()
    page_tools()
    page_menu()
    page_pills()
    page_export()
    import_page_functions()
    page_icons()
    page_type()
    artboards, nodes, pages = [], [], []
    x = 0.0
    for ab, pen in BOARDS:
        ab["x"] = r2(x)
        ab["y"] = 0
        for n in pen.nodes:
            n["x"] = r2(n["x"] + ab["x"])
            n["y"] = r2(n["y"] + ab["y"])
            nodes.append(n)
        artboards.append(ab)
        pages.append({"id": ab["id"], "name": ab["name"], "width": ab["width"], "height": ab["height"]})
        x += ab["width"] + 80
    return artboards, nodes, pages


def import_page_functions():
    page_inspector()
    page_motion()
    page_settings()
    page_explore()
    page_bench()
    page_catalogue()


def main():
    artboards, nodes, pages = assemble()
    board = {
        "format": "motion-lab-board", "version": 3, "id": "ui-default", "name": "Motion Lab — UI",
        "savedAt": 0,
        "project": {
            "nodes": nodes, "artboards": artboards, "activeArtboardId": artboards[0]["id"],
            "tokens": {"name": "Motion Lab Dotted", "primaryHex": "#F59E0B", "accentHex": "#FF6A2B",
                       "surfaceHex": "#18181B", "inkHex": "#F2EEE6", "mutedHex": "#8E8A93",
                       "radius": 12, "spacing": 8, "gridSize": 8, "displayFont": JAK, "bodyFont": JAK,
                       "monoFont": MONO, "strokeWidth": 1.5, "paperBgHex": "#EFECE4"},
            "groups": [], "pages": pages,
        },
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with gzip.open(OUT, "wt", encoding="utf-8", compresslevel=9) as f:
        json.dump(board, f, separators=(",", ":"), ensure_ascii=False)
    print(f"wrote {OUT}: {len(artboards)} boards, {len(nodes)} nodes, {os.path.getsize(OUT)} bytes")


if __name__ == "__main__":
    main()
