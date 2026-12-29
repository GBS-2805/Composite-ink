#!/usr/bin/env python3
"""Motion Lab — dotted icon & lighter surfaces (mockup sheet renderer).

Draws the approval sheet: one sheet per theme, two columns
CURRENT (the 1.1.22 look) on the left, DOTTED / LIGHTER (proposal) on the right,
for five pieces of UI:
  01 top bar          02 tool grid        03 dropdown menu
  04 floating pills   05 sheet header

Mockup only. No app code is changed by this file.

Run:  python3 mockups/dotted/render.py
Out:  mockups/dotted/sheet-dark.png, sheet-light.png,
      mockups/dotted/rows/01-top-bar-dark.png ... (2x detail crops)
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import icons  # noqa: E402

S = 2  # render scale (the sheet PNGs are downscaled to 1x)
FONT_FILES = {
    "jak": os.path.join(HERE, "fonts", "plus-jakarta-sans.ttf"),
    "mono": os.path.join(HERE, "fonts", "jetbrains-mono.ttf"),
}
_fcache = {}


def font(fam, px, wght):
    key = (fam, int(round(px)), int(wght))
    if key not in _fcache:
        f = ImageFont.truetype(FONT_FILES[fam], key[1])
        try:
            f.set_variation_by_axes([wght])
        except Exception:
            pass
        _fcache[key] = f
    return _fcache[key]


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def rgba(h, a=1.0):
    r, g, b = rgb(h)
    return (r, g, b, int(round(max(0.0, min(1.0, a)) * 255)))


def A(t, key, alpha):
    return rgba(t[key], alpha)


THEMES = {
    "dark": dict(
        name="dark",
        bg="#0A0A0C", bg2="#0F0F12", surface="#18181B", surface2="#202024",
        ink="#F2EEE6", muted="#8E8A93", faint="#615D68",
        lav="#E2B6F6", lavText="#E2B6F6", lavInk="#24152E", purple="#B583CE",
        amber="#F59E0B", orange="#FF6A2B", cobalt="#638BFF",
        paper="#F3EFE6", card="#FFFFFF", paperInk="#171614", paperMuted="#6E6859",
        glass=(26, 26, 30, 0.74), glass2=(30, 30, 35, 0.86),
        sheet="#0B0B0E", sheet2="#141417", scrim=(0, 0, 0, 0.52),
        lineA=0.11, lineB=0.20, lineC=0.30, dotA=0.15,
        sh=1.0,
    ),
    "light": dict(
        name="light",
        bg="#EFECE4", bg2="#F6F3EC", surface="#FFFFFF", surface2="#F6F3EC",
        ink="#121211", muted="#5A5650", faint="#9A948A",
        lav="#B583CE", lavText="#5B2E73", lavInk="#2A1735", purple="#B583CE",
        amber="#B45309", orange="#E75911", cobalt="#2457D6",
        paper="#FFFFFF", card="#FFFFFF", paperInk="#171614", paperMuted="#6E6859",
        glass=(255, 255, 255, 0.72), glass2=(255, 255, 255, 0.88),
        sheet="#FBF9F4", sheet2="#FFFFFF", scrim=(18, 14, 8, 0.36),
        lineA=0.13, lineB=0.22, lineC=0.32, dotA=0.16,
        sh=0.55,
    ),
}


def _c(v):
    """Normalise a colour: allow (r, g, b, 0..1 alpha) tuples next to RGBA ints."""
    if isinstance(v, tuple) and len(v) == 4 and isinstance(v[3], float):
        return (v[0], v[1], v[2], int(round(max(0.0, min(1.0, v[3])) * 255)))
    if isinstance(v, tuple) and len(v) == 3:
        return (v[0], v[1], v[2], 255)
    return v


class Pen:
    def __init__(self, w, h, bg):
        self.w, self.h = w, h
        self.img = Image.new("RGB", (int(round(w * S)), int(round(h * S))), rgb(bg))
        self.d = ImageDraw.Draw(self.img, "RGBA")

    # -- shapes ---------------------------------------------------------
    def rr(self, x, y, w, h, r=0, fill=None, outline=None, ow=1.0):
        fill = _c(fill)
        outline = _c(outline)
        self.d.rounded_rectangle(
            (x * S, y * S, (x + w) * S, (y + h) * S),
            radius=r * S, fill=fill, outline=outline,
            width=max(1, int(round(ow * S))) if outline else 0,
        )

    def rect(self, x, y, w, h, fill):
        self.d.rectangle((x * S, y * S, (x + w) * S, (y + h) * S), fill=_c(fill))

    def circ(self, cx, cy, r, fill=None, outline=None, ow=1.0):
        fill = _c(fill)
        outline = _c(outline)
        self.d.ellipse(
            ((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S),
            fill=fill, outline=outline,
            width=max(1, int(round(ow * S))) if outline else 0,
        )

    def cap(self, cx, cy, r, fill):
        self.d.ellipse(((cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S), fill=_c(fill))

    def line(self, pts, color, w=1.5):
        color = _c(color)
        self.d.line([(x * S, y * S) for x, y in pts], fill=color, width=max(1, int(round(w * S))), joint="curve")
        for x, y in pts:
            self.cap(x, y, w / 2, color)

    def poly(self, pts, fill):
        self.d.polygon([(x * S, y * S) for x, y in pts], fill=_c(fill))

    def shadow(self, x, y, w, h, r=0, blur=10, dy=6, dx=0, alpha=0.4):
        pad = blur * 2.6
        lw = int(round((w + 2 * pad) * S))
        lh = int(round((h + 2 * pad) * S))
        layer = Image.new("RGBA", (lw, lh), (0, 0, 0, 0))
        ImageDraw.Draw(layer).rounded_rectangle(
            (pad * S, pad * S, (pad + w) * S, (pad + h) * S), radius=r * S,
            fill=(0, 0, 0, int(round(max(0.0, min(1.0, alpha)) * 255))),
        )
        layer = layer.filter(ImageFilter.GaussianBlur(blur * S))
        self.img.paste(layer, (int(round((x - pad + dx) * S)), int(round((y - pad + dy) * S))), layer)
        self.d = ImageDraw.Draw(self.img, "RGBA")

    # -- text -----------------------------------------------------------
    def tw(self, s, fam="jak", size=12, wght=500, track=0.0):
        f = font(fam, size * S, wght)
        if track:
            return (sum(f.getlength(ch) for ch in s) + track * size * S * max(0, len(s) - 1)) / S
        return f.getlength(s) / S

    def text(self, x, y, s, fam="jak", size=12, wght=500, color=None, anchor="l", track=0.0):
        """y is the text baseline."""
        if color is None:
            color = (255, 255, 255, 255)
        color = _c(color)
        f = font(fam, size * S, wght)
        if not track:
            a = {"l": "ls", "m": "ms", "r": "rs"}[anchor]
            self.d.text((x * S, y * S), s, font=f, fill=color, anchor=a)
            return
        total = (sum(f.getlength(ch) for ch in s) + track * size * S * max(0, len(s) - 1)) / S
        cx = x - (0 if anchor == "l" else total / 2 if anchor == "m" else total)
        for ch in s:
            self.d.text((cx * S, y * S), ch, font=f, fill=color, anchor="ls")
            cx += f.getlength(ch) / S + track * size

    # -- icons ----------------------------------------------------------
    def icon(self, style, name, cx, cy, color, box=22, lw=2.0):
        color = _c(color)
        x = (cx - box / 2) * S
        y = (cy - box / 2) * S
        if style == "line":
            icons.draw_line_icon(self.d, name, x, y, box * S, color, lw)
        else:
            icons.draw_dots(self.d, name, x, y, box * S, color)


# ===================================================================== phone ==
PW, PH = 411, 913
TOOLS = [
    ("Select", "select"), ("Direct Select", "direct-select"), ("Pen", "pen"),
    ("Curvature Pen", "curvature-pen"), ("Text", "text"), ("Picker", "picker"),
    ("Lasso", "lasso"), ("Pencil", "pencil"), ("Brush", "brush"),
    ("Magic Wand", "magic-wand"), ("Paint Bucket", "bucket"), ("Crop", "crop"),
]
DOCK = [("Undo", "undo"), ("Redo", "redo"), ("Fit", "fit"), ("Layers", "layers"),
        ("Grid", "grid"), ("Review", "review")]
MENU = [
    ("Save", "save", "", ""),
    ("Save as…", "save-as", "", ""),
    ("Fit board", "fit", "FIT", ""),
    ("Grid mode", "grid", "DOTS", ""),
    ("Layers", "layers", "", "chev"),
    ("Motion & Export", "motion", "", "chev"),
]


def dots_bg(p, t, r=1.05, step=15.0):
    col = A(t, "ink", t["dotA"])
    y = 7.0
    while y < PH:
        x = 7.0
        while x < PW:
            p.cap(x, y, r, col)
            x += step
        y += step


def draw_status(p, t):
    ink = rgba(t["ink"])
    p.text(24, 27, "9:41", "jak", 13.5, 650, ink)
    x = PW - 88
    for i in range(4):
        h = 4 + i * 2.0
        p.rr(x + i * 5.6, 27 - h / 2 - 1, 3.6, h, 1.3, fill=ink)
    p.rr(PW - 44, 20.5, 25, 12, 3.6, outline=A(t, "ink", 0.65), ow=1.2)
    p.rr(PW - 41, 23.2, 15, 6.6, 1.8, fill=ink)
    p.rr(PW - 18.6, 24.2, 2.2, 4.6, 1.1, fill=A(t, "ink", 0.65))


def draw_appbar(p, t, style, y=70):
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    cur = style == "current"
    if cur:
        p.shadow(12, y - 24, 387, 48, 24, blur=14, dy=8, alpha=0.42 * t["sh"])
        p.rr(12, y - 24, 387, 48, 24, fill=t["glass"], outline=A(t, "ink", t["lineC"]), ow=1.1)
        p.rr(15, y - 22.4, 381, 1.0, 0.5, fill=A(t, "ink", 0.16))
        # wordmark
        p.text(54, y + 5.2, "Motion Lab", "jak", 15, 680, ink)
        p.cap(40.5, y, 4.2, rgba(t["lav"]))
        # active tab: cream pill + layers icon (same as the app today)
        p.rr(224, y - 16, 76, 32, 16, fill=ink)
        p.icon("line", "layers", 242, y, rgba(t["bg"]), 16, 2.0)
        p.text(254, y + 4.4, "Studio", "jak", 12.5, 700, rgba(t["bg"]))
        p.text(332, y + 4.4, "Explore", "jak", 12, 600, muted, anchor="m")
        # theme button
        p.shadow(362, y - 17, 34, 34, 17, blur=8, dy=4, alpha=0.3 * t["sh"])
        p.circ(379, y, 16.5, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.0)
        p.icon("line", "sun", 379, y, ink, 18, 2.0)
    else:
        # flat bar, hairline bottom, nothing floating over the canvas
        p.rect(0, 44, PW, 53, fill=t["bg2"])
        p.rect(0, 97, PW, 1, fill=A(t, "ink", t["lineA"]))
        # dotted mark + wordmark
        for i in range(6):
            import math
            a = math.radians(60 * i - 90)
            p.cap(32 + 5.6 * math.cos(a), y + 5.6 * math.sin(a), 1.7, rgba(t["lav"]))
        p.text(46, y + 5.2, "Motion Lab", "jak", 15, 700, ink)
        # active tab: lavender pill (wheel accent)
        p.rr(224, y - 16, 76, 32, 16, fill=rgba(t["lav"]))
        p.icon("dots", "layers", 242, y, rgba(t["lavInk"]), 17)
        p.text(254, y + 4.4, "Studio", "jak", 12.5, 750, rgba(t["lavInk"]))
        p.text(332, y + 4.4, "Explore", "jak", 12, 600, muted, anchor="m")
        # theme: 44 dp target, dotted icon, no ring at rest
        p.icon("dots", "sun", 379, y, ink, 23)


def draw_boardbar(p, t, style, active_more=False, title="My first board"):
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    cur = style == "current"
    cy = 128
    # back
    if cur:
        p.shadow(10, cy - 20, 40, 40, 20, blur=8, dy=5, alpha=0.34 * t["sh"])
        p.circ(30, cy, 20, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        p.icon("line", "back", 30, cy, ink, 19, 2.1)
    else:
        p.circ(30, cy, 20, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "back", 30, cy, ink, 22)
    p.text(60, cy - 0.5, title, "jak", 16, 760, ink)
    p.text(60, cy + 13.5, "51 LAYERS · AUTOSAVED", "mono", 6.6, 500, muted, track=0.14)
    # four action icons: theme, export, share, more (44 dp targets)
    items = [("sun", "Theme"), ("download", "Export"), ("upload", "Share"), ("more", "More")]
    for i, (name, _) in enumerate(items):
        cx = 246 + i * 44
        on = active_more and name == "more"
        if cur:
            p.shadow(cx - 20, cy - 20, 40, 40, 20, blur=8, dy=5, alpha=0.34 * t["sh"])
            p.circ(cx, cy, 20, fill=(rgba(t["ink"], 0.14) if on else t["glass"]),
                   outline=A(t, "ink", t["lineC"] if on else t["lineB"]), ow=1.1)
            p.icon("line", name, cx, cy, ink, 19, 2.1)
        else:
            p.circ(cx, cy, 20, fill=(A(t, "ink", 0.08) if on else A(t, "ink", 0.0)),
                   outline=A(t, "ink", t["lineB"] if on else t["lineA"]), ow=1.0)
            p.icon("dots", name, cx, cy, ink, 23)


def draw_canvas(p, t, style, art_y=244):
    cur = style == "current"
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    paper = rgba(t["paper"])
    p_ink = rgba(t["paperInk"])
    p_mut = rgba(t["paperMuted"])
    # board chip, plus, play
    if cur:
        p.rr(16, 166, 150, 32, 16, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.0)
        p.circ(181, 182, 16, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.0)
        p.icon("line", "plus", 181, 182, ink, 15, 2.0)
        p.circ(365, 182, 18, fill=rgba(t["ink"]))
    else:
        p.rr(16, 166, 150, 32, 16, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.circ(181, 182, 16, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "plus", 181, 182, ink, 17)
        p.circ(365, 182, 18, fill=rgba(t["ink"]))
    p.cap(30, 182, 3.2, rgba(t["lav"]))
    p.text(40, 186, "My first board", "jak", 11.5, 620, ink)
    p.text(148, 185.6, "51", "mono", 7.2, 600, muted, anchor="r")
    p.poly([(358, 174), (358, 190), (372, 182)], rgba(t["bg"]))
    # artboard
    ax, aw = 54, 303
    p.shadow(ax, art_y, aw, 700, 16, blur=16, dy=10, alpha=0.42 * t["sh"])
    p.rr(ax, art_y, aw, 700, 16, fill=paper)
    p.text(ax + 26, art_y + 54, "Hello, Alex", "jak", 23, 800, p_ink)
    p.text(ax + 26, art_y + 70, "FRIDAY · 12 MARCH", "mono", 6.4, 500, p_mut, track=0.14)
    # card 1
    for i, (col, title, sub) in enumerate([
        (rgb(t["orange"]) if t["name"] == "dark" else rgb("#FF6A2B"), "Make it move", "Edits 4 min ago"),
        (rgb(t["lav"]) if t["name"] == "dark" else rgb("#B583CE"), "Onboarding flow", "Edits 4 hours ago"),
    ]):
        cy = art_y + 86 + i * 72
        p.rr(ax + 22, cy, aw - 44, 62, 14, fill=rgba(t["card"]), outline=rgba(t["paperInk"], 0.07), ow=1.0)
        p.rr(ax + 34, cy + 14, 34, 34, 10, fill=rgba("#" + "".join(f"{c:02X}" for c in col)))
        p.text(ax + 80, cy + 28, title, "jak", 11.5, 720, p_ink)
        p.text(ax + 80, cy + 42, sub, "mono", 6.4, 500, p_mut)
        p.cap(ax + aw - 38, cy + 31, 2.2, rgba(t["paperMuted"], 0.55))
    # banner
    by = art_y + 86 + 2 * 72
    p.rr(ax + 22, by, aw - 44, 76, 14, fill=rgb("#F59E0B"))
    p.text(ax + 36, by + 22, "FRIDAY, 12 MARCH", "mono", 6.2, 600, rgba("#1A1206", 0.75), track=0.12)
    p.text(ax + 36, by + 44, "Watch your ideas move", "jak", 13.5, 800, rgba("#1A1206"))
    p.text(ax + 36, by + 60, "9 cards · 51 layers · 4 boards", "mono", 6.4, 500, rgba("#1A1206", 0.75))
    # bottom card peeking
    p.rr(ax + 22, by + 92, aw - 44, 62, 14, fill=rgba(t["card"]), outline=rgba(t["paperInk"], 0.07), ow=1.0)
    p.rr(ax + 34, by + 106, 34, 34, 10, fill=rgba("#638BFF"))
    p.text(ax + 80, by + 120, "Weekly report", "jak", 11.5, 720, p_ink)
    p.text(ax + 80, by + 134, "Edits 1 day ago", "mono", 6.4, 500, p_mut)


def draw_pills(p, t, style, tools_on=False, toast=None):
    cur = style == "current"
    ink = rgba(t["ink"])
    if cur:
        for x, w in ((14, 86), (167, 77), (299, 98)):
            p.shadow(x, 798, w, 42, 21, blur=12, dy=7, alpha=0.4 * t["sh"])
            p.rr(x, 798, w, 42, 21, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        p.icon("line", "plus", 37, 819, ink, 17, 2.1)
        p.text(52, 823.8, "Add", "jak", 13.5, 700, ink)
        p.text(205.5, 823.6, "1 / 1", "jak", 12.5, 700, ink, anchor="m")
        p.icon("line", "nav", 324, 819, ink, 17, 2.0)
        p.text(339, 823.8, "Tools", "jak", 13.5, 700, ink)
    else:
        for x, w in ((14, 86), (167, 77), (299, 98)):
            p.rr(x, 798, w, 42, 21, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "plus", 37, 819, ink, 19)
        p.text(52, 823.8, "Add", "jak", 13.5, 700, ink)
        p.text(205.5, 823.6, "1 / 1", "jak", 12.5, 700, ink, anchor="m")
        p.icon("dots", "nav", 324, 819, rgba(t["lav"]), 19)
        p.text(339, 823.8, "Tools", "jak", 13.5, 700, ink)
    if toast:
        tw = p.tw(toast, "mono", 8.2, 550, 0.1) + 56
        x = (PW - tw) / 2
        if cur:
            p.shadow(x, 744, tw, 36, 18, blur=10, dy=5, alpha=0.36 * t["sh"])
            p.rr(x, 744, tw, 36, 18, fill=t["glass2"], outline=A(t, "ink", t["lineB"]), ow=1.0)
            p.icon("line", "pin", x + 22, 762, rgba(t["lav"]), 15, 2.0)
        else:
            p.rr(x, 744, tw, 36, 18, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
            p.icon("dots", "pin", x + 22, 762, rgba(t["lav"]), 17)
        p.text(x + 38, 765.6, toast, "mono", 8.2, 550, ink, track=0.1)


def draw_dock(p, t, style):
    cur = style == "current"
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    x, w, y, h = 28, 355, 848, 52
    if cur:
        p.shadow(x, y, w, h, 26, blur=14, dy=8, alpha=0.42 * t["sh"])
        p.rr(x, y, w, h, 26, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.1)
    else:
        p.rr(x, y, w, h, 26, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
    for i, (label, name) in enumerate(DOCK):
        cx = x + w * (i + 0.5) / 6
        if cur:
            p.icon("line", name, cx, y + 18.5, ink, 18, 2.0)
            p.text(cx, y + 39.5, label, "jak", 8.2, 620, muted, anchor="m")
        else:
            p.icon("dots", name, cx, y + 18.5, ink, 19)
            p.text(cx, y + 39.5, label, "jak", 8.2, 620, muted, anchor="m")
    p.rr(150, 904, 111, 4, 2, fill=A(t, "ink", 0.36))


def draw_eye_tab(p, t, style):
    cur = style == "current"
    ink = rgba(t["ink"])
    if cur:
        p.shadow(0, 668, 22, 56, 12, blur=8, dy=3, alpha=0.34 * t["sh"])
        p.rr(-14, 668, 36, 56, 12, fill=t["glass"], outline=A(t, "lav", 0.65), ow=1.2)
        p.icon("line", "eye", 9, 696, ink, 16, 2.0)
    else:
        p.rr(-14, 668, 36, 56, 12, fill=t["surface"], outline=A(t, "lav", 0.6), ow=1.0)
        p.icon("dots", "eye", 9, 696, ink, 18)


def studio(p, t, style, more_active=False, art_y=244, toast=None, tools_on=False):
    dots_bg(p, t)
    draw_canvas(p, t, style, art_y)
    draw_status(p, t)
    draw_appbar(p, t, style)
    draw_boardbar(p, t, style, active_more=more_active)
    draw_eye_tab(p, t, style)
    draw_pills(p, t, style, tools_on=tools_on, toast=toast)
    draw_dock(p, t, style)


def phone_tools(p, t, style):
    cur = style == "current"
    ink = rgba(t["ink"])
    lav = rgba(t["lav"])
    lav_in = rgba(t["lavInk"])
    studio(p, t, style)
    cx, cw = 227, 170
    if cur:
        cy, rowh, pad = 252, 40, 8
        card_h = pad * 2 + rowh * 12
        # pin pill
        p.shadow(cx + 10, cy - 44, 150, 34, 17, blur=10, dy=5, alpha=0.36 * t["sh"])
        p.rr(cx + 10, cy - 44, 150, 34, 17, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.0)
        p.icon("line", "pin", cx + 28, cy - 27, ink, 15, 2.0)
        p.text(cx + 42, cy - 23.4, "Pin tool strip", "jak", 11, 620, ink)
        p.shadow(cx, cy, cw, card_h, 20, blur=18, dy=12, alpha=0.5 * t["sh"])
        p.rr(cx, cy, cw, card_h, 20, fill=t["surface2"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        for i, (label, name) in enumerate(TOOLS):
            y0 = cy + pad + i * rowh
            on = i == 0
            if on:
                p.rr(cx + 6, y0 + 2, cw - 12, rowh - 4, 12, fill=A(t, "lav", 0.16), outline=A(t, "lav", 0.5), ow=1.0)
            p.icon("line", name, cx + 23, y0 + rowh / 2, lav if on else ink, 19, 2.0)
            p.text(cx + 42, y0 + rowh / 2 + 4.3, label, "jak", 12.5, 680 if on else 600, ink)
            if on:
                p.icon("line", "check", cx + cw - 18, y0 + rowh / 2, lav, 14, 2.0)
    else:
        cy, rowh, pad = 252, 36, 8
        card_h = pad * 2 + rowh * 12
        p.rr(cx + 10, cy - 42, 150, 32, 16, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "pin", cx + 28, cy - 26, rgba(t["muted"]), 16)
        p.text(cx + 42, cy - 22.6, "Pin tool strip", "jak", 10.5, 600, rgba(t["muted"]))
        p.shadow(cx, cy, cw, card_h, 18, blur=10, dy=6, alpha=0.2 * t["sh"])
        p.rr(cx, cy, cw, card_h, 18, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
        for i, (label, name) in enumerate(TOOLS):
            y0 = cy + pad + i * rowh
            on = i == 0
            if on:
                p.rr(cx + 6, y0 + 2, cw - 12, rowh - 4, 11, fill=A(t, "lav", 0.13))
            p.icon("dots", name, cx + 23, y0 + rowh / 2, lav if on else ink, 20)
            p.text(cx + 42, y0 + rowh / 2 + 4.2, label, "jak", 12.5, 700 if on else 600, ink if on else A(t, "ink", 0.9))
            if on:
                p.icon("dots", "check", cx + cw - 18, y0 + rowh / 2, lav, 15)


def phone_menu(p, t, style):
    cur = style == "current"
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    studio(p, t, style, more_active=True)
    if cur:
        x, y, w, pad, rowh = 170, 158, 229, 6, 46
        h = pad * 2 + rowh * len(MENU)
        p.shadow(x, y, w, h, 18, blur=20, dy=14, alpha=0.55 * t["sh"])
        p.rr(x, y, w, h, 18, fill=t["surface2"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        for i, (label, name, meta, extra) in enumerate(MENU):
            y0 = y + pad + i * rowh
            p.icon("line", name, x + 26, y0 + rowh / 2, ink, 19, 2.0)
            p.text(x + 48, y0 + rowh / 2 + 4.4, label, "jak", 13.5, 620, ink)
            if meta:
                p.text(x + w - 16, y0 + rowh / 2 + 3.2, meta, "mono", 6.8, 500, muted, anchor="r", track=0.1)
            if extra:
                p.icon("line", "chevron", x + w - 24, y0 + rowh / 2, muted, 14, 2.0)
            if i in (1, 3):
                p.rect(x + 14, y0 + rowh - 0.5, w - 28, 1, fill=A(t, "ink", t["lineA"]))
    else:
        x, y, w, pad, rowh = 176, 158, 223, 5, 40
        h = pad * 2 + rowh * len(MENU)
        p.shadow(x, y, w, h, 16, blur=14, dy=8, alpha=0.3 * t["sh"])
        p.rr(x, y, w, h, 16, fill=t["surface"], outline=A(t, "ink", t["lineA"]), ow=1.0)
        for i, (label, name, meta, extra) in enumerate(MENU):
            y0 = y + pad + i * rowh
            p.icon("dots", name, x + 25, y0 + rowh / 2, ink, 20)
            p.text(x + 46, y0 + rowh / 2 + 4.3, label, "jak", 13.5, 600, ink)
            if meta:
                p.text(x + w - 15, y0 + rowh / 2 + 3.0, meta, "mono", 6.6, 500, muted, anchor="r", track=0.1)
            if extra:
                p.icon("dots", "chevron", x + w - 22, y0 + rowh / 2, muted, 14)
            if i in (1, 3):
                p.rect(x + 14, y0 + rowh - 0.5, w - 28, 1, fill=A(t, "ink", t["lineA"]))


def phone_pills(p, t, style):
    studio(p, t, style, art_y=306, toast="Tap a layer to select")


def phone_sheet(p, t, style):
    cur = style == "current"
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    lav = rgba(t["lav"])
    lav_in = rgba(t["lavInk"])
    studio(p, t, style)
    scrim = t["scrim"]
    p.rect(0, 150, PW, PH - 150, fill=(scrim[0], scrim[1], scrim[2], int(scrim[3] * 255)))
    sx, sy, sw, sr = 0, 216, PW, 28
    if cur:
        p.shadow(0, sy - 6, PW, PH - sy, 28, blur=26, dy=-6, alpha=0.6 * t["sh"])
        p.rr(sx, sy, sw, PH - sy + 40, sr, fill=t["sheet"], outline=A(t, "ink", t["lineB"]), ow=1.0)
    else:
        p.shadow(0, sy - 2, PW, PH - sy, 28, blur=16, dy=-2, alpha=0.34 * t["sh"])
        p.rr(sx, sy, sw, PH - sy + 40, sr, fill=t["sheet"], outline=A(t, "ink", t["lineA"]), ow=1.0)
    p.rr(PW / 2 - 17, sy + 10, 34, 4, 2, fill=A(t, "ink", 0.3))
    hy = sy + 52
    if cur:
        p.shadow(12, hy - 20, 40, 40, 20, blur=8, dy=4, alpha=0.32 * t["sh"])
        p.circ(32, hy, 20, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        p.icon("line", "back", 32, hy, ink, 19, 2.1)
        p.shadow(321, hy - 20, 40, 40, 20, blur=8, dy=4, alpha=0.32 * t["sh"])
        p.circ(341, hy, 20, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        p.icon("line", "search", 341, hy, ink, 19, 2.1)
        p.shadow(365, hy - 20, 40, 40, 20, blur=8, dy=4, alpha=0.32 * t["sh"])
        p.circ(385, hy, 20, fill=t["glass"], outline=A(t, "ink", t["lineB"]), ow=1.1)
        p.icon("line", "close", 385, hy, ink, 18, 2.1)
    else:
        p.circ(32, hy, 20, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "back", 32, hy, ink, 22)
        p.circ(341, hy, 20, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "search", 341, hy, ink, 21)
        p.circ(385, hy, 20, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", "close", 385, hy, ink, 21)
    p.text(62, hy + 4.5, "Export", "jak", 18.5, 800, ink)
    p.text(62, hy + 18, "EXPORT / BOARD", "mono", 6.4, 500, muted, track=0.16)
    # tabs
    tabs = ["Edit", "Layers", "Styles", "Library", "Motion", "More"]
    ty, tx = 292, 16.0
    for i, name in enumerate(tabs):
        on = name == "More"
        tw = p.tw(name, "jak", 11.5, 720 if on else 600)
        w = tw + 22
        if on:
            p.rr(tx, ty, w, 28, 14, fill=lav if not cur else A(t, "ink", 0.92))
            p.text(tx + w / 2, ty + 18.4, name, "jak", 11.5, 750, lav_in if not cur else rgba(t["bg"]), anchor="m")
        else:
            p.text(tx + w / 2, ty + 18.4, name, "jak", 11.5, 600, muted, anchor="m")
        tx += w + 3
    p.rect(0, 331, PW, 1, fill=A(t, "ink", t["lineA"]))
    # body
    p.text(18, 372, "Take it with you.", "jak", 23, 800, ink)
    p.text(18, 392, "Pick a format or share the poster.", "jak", 11.5, 500, muted)
    p.rr(16, 410, PW - 32, 108, 16, fill=A(t, "ink", 0.04), outline=A(t, "ink", t["lineA"]), ow=1.0)
    p.shadow(292, 422, 52, 84, 8, blur=8, dy=5, alpha=0.3)
    p.rr(292, 422, 52, 84, 7, fill=rgba(t["paper"]))
    p.rr(298, 436, 40, 24, 4, fill=rgb("#F59E0B"))
    p.rr(298, 466, 28, 5, 2.5, fill=rgba(t["paperMuted"], 0.6))
    p.rr(298, 476, 20, 5, 2.5, fill=rgba(t["paperMuted"], 0.4))
    p.text(32, 452, "My first board", "jak", 12.5, 720, ink)
    p.text(32, 468, "402 × 874 · 51 LAYERS", "mono", 6.6, 500, muted, track=0.1)
    p.text(32, 496, "PNG · SVG · GSAP · LOTTIE · INK", "mono", 6.6, 500, muted, track=0.1)
    for i, (k, v) in enumerate([("Canvas", "402 × 874"), ("Background", "#0F1115")]):
        yy = 556 + i * 40
        p.text(18, yy, k, "jak", 11.5, 600, muted)
        p.text(PW - 18, yy, v, "mono", 8.0, 500, ink, anchor="r", track=0.06)
        p.rect(18, yy + 16, PW - 36, 1, fill=A(t, "ink", t["lineA"]))
    p.rr(16, 640, PW - 32, 50, 25, fill=lav if not cur else rgba(t["ink"]))
    p.text(PW / 2, 670.6, "Export PNG 2×", "jak", 14, 760, lav_in if not cur else rgba(t["bg"]), anchor="m")
    p.rr(16, 702, PW - 32, 46, 23, fill=None, outline=A(t, "ink", t["lineB"]), ow=1.0)
    p.text(PW / 2, 730.6, "Share poster", "jak", 13.5, 700, ink, anchor="m")
    p.text(18, 884, "READY TO EXPORT", "mono", 8.0, 550, muted, track=0.14)
    p.text(PW - 18, 884, "PNG · SVG · GSAP · LOTTIE · INK", "mono", 8.0, 550, muted, anchor="r", track=0.14)


def make_phone(theme, style, kind):
    t = THEMES[theme]
    p = Pen(PW, PH, t["bg"])
    if kind == "top":
        studio(p, t, style)
    elif kind == "tools":
        phone_tools(p, t, style)
    elif kind == "menu":
        phone_menu(p, t, style)
    elif kind == "pills":
        phone_pills(p, t, style)
    elif kind == "sheet":
        phone_sheet(p, t, style)
    return p.img


# ===================================================================== sheet ==
SHEET_ROWS = [
    ("01", "TOP BAR", "app bar, board title, four action icons · 44 dp targets stay", "top"),
    ("02", "TOOL GRID", "Tools card with 12 tools, plus the Add and Tools pills, undo, redo, layers", "tools"),
    ("03", "DROPDOWN MENU", "the ⋯ menu open, six items with an icon each", "menu"),
    ("04", "FLOATING PILLS", "zoom pill, Add and Tools pills, quick action dock, hint pill", "pills"),
    ("05", "SHEET HEADER", "Export sheet header with back, search and close icons", "sheet"),
]

FAMILY_NAV = [("back", "BACK"), ("more", "MORE"), ("sun", "THEME"), ("download", "EXPORT"),
              ("upload", "SHARE"), ("plus", "ADD"), ("nav", "TOOLS"), ("pin", "PIN"),
              ("undo", "UNDO"), ("redo", "REDO"), ("fit", "FIT"), ("layers", "LAYERS"),
              ("grid", "GRID"), ("review", "REVIEW"), ("search", "SEARCH"), ("close", "CLOSE"),
              ("check", "CHECK"), ("save", "SAVE"), ("save-as", "SAVE AS"), ("motion", "MOTION"),
              ("trace", "TRACE"), ("eye", "EYE")]
FAMILY_TOOLS = [(slug, label.upper()) for label, slug in TOOLS]

M = 64
COLGAP = 56
SHEET_W = M * 2 + PW * 2 + COLGAP
ROW_HEAD = 34
ROW_LABEL = 24
ROW_GAP = 60
ROW_H = ROW_HEAD + ROW_LABEL + PH + ROW_GAP
HEADER_H = 392
FOOTER_H = 86
SHEET_H = HEADER_H + ROW_H * len(SHEET_ROWS) - ROW_GAP + FOOTER_H

KEY0 = ("#E75911", "#F59E0B", "#FF6A2B", "#B583CE", "#638BFF", "#2457D6")


def draw_sheet_header(p, t, subtitle):
    dark = t["name"] == "dark"
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    lav = rgba(t["lav"])
    # eyebrow row
    for i in range(3):
        p.cap(M + 4 + i * 7, 69, 2.0, rgba(t["amber"]))
    p.text(M + 30, 72.5, "MOTION LAB  ·  ICON & SURFACE PASS  ·  DOTTED", "mono", 9.5, 600, A(t, "ink", 0.85), track=0.22)
    p.text(SHEET_W - M, 72.5, subtitle, "mono", 9.5, 500, muted, anchor="r", track=0.18)
    # title
    p.text(M - 2, 140, "Dotted family. Lighter surfaces.", "jak", 46, 800, ink)
    lede = ("Same tools, same labels, same 44 dp tap targets. Every icon is round dots on the 11 × 11 Pulse lattice in a 48-unit box (radius 1.62). "
            "Menus, pills and the sheet header drop the glass and the heavy shadow for a flat surface and a hairline border.")
    # wrap lede at ~640 dp
    words = lede.split()
    lines, cur = [], ""
    for w in words:
        if p.tw(cur + " " + w, "jak", 13.5, 500) > 660 and cur:
            lines.append(cur)
            cur = w
        else:
            cur = (cur + " " + w).strip()
    if cur:
        lines.append(cur)
    for i, line in enumerate(lines):
        p.text(M, 166 + i * 19.5, line, "jak", 13.5, 500, muted)
    # right side: legend
    lx = SHEET_W - M
    items = [(rgba(t["amber"]), "CURRENT", "the 1.1.22 look"), (lav, "DOTTED / LIGHTER", "proposal")]
    for i, (col, head, sub) in enumerate(items):
        yy = 160 + i * 26
        hw = p.tw(head, "mono", 8.6, 600, 0.12)
        sw = p.tw(sub, "jak", 10.5, 500)
        x0 = lx - (14 + hw + 10 + sw)
        p.cap(x0 + 3.4, yy - 3.4, 3.4, col)
        p.text(x0 + 14, yy, head, "mono", 8.6, 600, ink, track=0.12)
        p.text(x0 + 14 + hw + 10, yy, sub, "jak", 10.5, 500, muted)
    # family strip
    p.rect(M, 230, SHEET_W - 2 * M, 1, fill=A(t, "ink", t["lineA"]))
    p.text(M, 252, "ONE FAMILY  —  11 × 11 PULSE LATTICE  ·  48 px BOX  ·  r 1.62  ·  44 dp TARGET  ·  ROUND DOTS ONLY", "mono", 8.6, 600, A(t, "ink", 0.8), track=0.16)
    cells = FAMILY_NAV + FAMILY_TOOLS
    per_row = 17
    cellw = (SHEET_W - 2 * M) / per_row
    for i, (name, label) in enumerate(cells):
        r, c = divmod(i, per_row)
        cx = M + cellw * (c + 0.5)
        cy = 282 + r * 54
        p.circ(cx, cy, 20, fill=A(t, "ink", 0.035), outline=A(t, "ink", t["lineA"]), ow=1.0)
        p.icon("dots", name, cx, cy, rgba(t["lav"]) if dark else rgba(t["ink"]), 22)
        p.text(cx, cy + 33, label, "mono", 5.8, 500, muted, anchor="m", track=0.06)
    p.rect(M, 376, SHEET_W - 2 * M, 1, fill=A(t, "ink", t["lineA"]))


def render_sheet(theme):
    t = THEMES[theme]
    p = Pen(SHEET_W, SHEET_H, t["bg"])
    # page dot grid
    col = A(t, "ink", 0.055 if theme == "dark" else 0.07)
    yy = 11.0
    while yy < SHEET_H:
        xx = 11.0
        while xx < SHEET_W:
            p.cap(xx, yy, 1.0, col)
            xx += 22
        yy += 22
    ink = rgba(t["ink"])
    muted = rgba(t["muted"])
    dark = theme == "dark"
    subtitle = ("SHEET 01 / 02  ·  DARK" if dark else "SHEET 02 / 02  ·  LIGHT") + "  ·  411 × 913  ·  MOCKUP ONLY"
    draw_sheet_header(p, t, subtitle)
    for ri, (num, title, desc, kind) in enumerate(SHEET_ROWS):
        y = HEADER_H + ri * ROW_H
        # heading
        p.text(M, y + 14, num, "mono", 10, 650, rgba(t["amber"]), track=0.1)
        p.text(M + 30, y + 16, title, "jak", 18, 800, ink)
        p.text(M + 30 + p.tw(title, "jak", 18, 800) + 14, y + 15.6, "·  " + desc, "jak", 12, 500, muted)
        # column labels
        ly = y + ROW_HEAD + 12
        p.cap(M + 4, ly - 3.4, 3.6, rgba(t["amber"]))
        p.text(M + 14, ly, "CURRENT", "mono", 8.6, 650, ink, track=0.16)
        p.text(M + 14 + 58, ly, "1.1.22", "mono", 8.6, 500, muted, track=0.12)
        rx = M + PW + COLGAP
        p.cap(rx + 4, ly - 3.4, 3.6, rgba(t["lav"]))
        p.text(rx + 14, ly, "DOTTED / LIGHTER", "mono", 8.6, 650, ink, track=0.16)
        p.text(rx + 14 + 136, ly, "PROPOSAL", "mono", 8.6, 500, muted, track=0.12)
        # phones
        py = y + ROW_HEAD + ROW_LABEL
        for ci, style in enumerate(("current", "dotted")):
            px = M + ci * (PW + COLGAP)
            # bezel
            p.shadow(px - 8, py - 8, PW + 16, PH + 16, 40, blur=22, dy=14, alpha=0.5 if dark else 0.3)
            p.rr(px - 9, py - 9, PW + 18, PH + 18, 42, fill=(10, 9, 12), outline=(58, 54, 62), ow=1.0)
            screen = make_phone(theme, style, kind)
            # rounded mask
            mask = Image.new("L", screen.size, 0)
            ImageDraw.Draw(mask).rounded_rectangle(
                (0, 0, screen.size[0] - 1, screen.size[1] - 1), radius=34 * S, fill=255)
            p.img.paste(screen, (int(round(px * S)), int(round(py * S))), mask)
            p.d = ImageDraw.Draw(p.img, "RGBA")
    # footer
    fy = SHEET_H - FOOTER_H
    p.rect(M, fy, SHEET_W - 2 * M, 1, fill=A(t, "ink", t["lineA"]))
    p.text(M, fy + 30, "MOTION LAB  ·  DOTTED ICONS & LIGHTER SURFACES  ·  MOCKUP FOR APPROVAL  ·  NO APP CODE CHANGED", "mono", 8.4, 550, muted, track=0.14)
    p.text(SHEET_W - M, fy + 30, "SAME TOOLS  ·  SAME LABELS  ·  SAME BEHAVIOUR", "mono", 8.4, 550, muted, anchor="r", track=0.14)
    # 1x sheet
    out = p.img.resize((SHEET_W, SHEET_H), Image.LANCZOS)
    return out, p.img


def main():
    os.makedirs(os.path.join(HERE, "rows"), exist_ok=True)
    for theme in ("dark", "light"):
        out, big = render_sheet(theme)
        out.save(os.path.join(HERE, f"sheet-{theme}.png"), optimize=True)
        print(f"sheet-{theme}.png", out.size)
        # 2x crops per row
        for ri, (num, title, desc, kind) in enumerate(SHEET_ROWS):
            y0 = HEADER_H + ri * ROW_H - 10
            y1 = y0 + ROW_HEAD + ROW_LABEL + PH + 26
            x0, x1 = M - 22, SHEET_W - M + 22
            crop = big.crop((x0 * S, y0 * S, x1 * S, y1 * S))
            name = f"{num}-{kind}-{theme}.png"
            crop.save(os.path.join(HERE, "rows", name), optimize=True)
            print(" rows/" + name, crop.size)


if __name__ == "__main__":
    main()
