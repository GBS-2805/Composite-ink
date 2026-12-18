#!/usr/bin/env python3
"""Repeatable check over the bundled live block catalogue.

Loads every standalone block page (beUI + blocks.so) into the app's real live
WebView, injects the app's own BlockAtomsEngine JS, waits for the layout to
settle (the app resizes the WebView to the reported natH), then checks:

  * clipped atoms: any non-background atom whose box leaves the block's own
    visible box (W = 520 CSS px, or innerWidth when the page zooms out; H = natH
    scaled the same way). Atoms in scrollable or own-clipped ancestors are not
    counted;
  * failing controls: every visible enabled control is revealed through its
    own scroll containers, then hit-tested at its centre. A control fails if
    it ends up outside the visible box or is covered by another element.
    Disabled, pointer-events:none, controls behind a default-open overlay and
    controls only clipped by their own component are recorded but not failed.

Open overlays: the resting check also covers overlays that are open by
default (dialogs, command menus, autoplay popups). After that, the script
opens overlays from their triggers (sheets, dialogs, selects, date pickers,
popovers, dropdown menus - up to --max-overlays per block, default 2): it
moves over the trigger (hover popovers) and taps it with a touch event,
detects the new overlay, settles the height, runs the same clipped-atom and
failing-control check in the open state, and closes the overlay with Escape
(click outside, then page reload as fallbacks). Each result lands under the
block's "overlays" list with the trigger text, kind, natH and check results.

The layout viewport is kept at max(325, natH): the 325 CSS baseline that
vh-sized block code (bottom sheets, snap panels) lays out against. The node
box in the app clips that viewport to natH, so the visible box is natH tall.
The engine comes straight from BlockAtomsEngine.kt (or --engine-rev REV), so
the check always runs the same CSS, natHeight and atom collection as the app.
Nothing in the app is changed for the check; the WebView target is navigated
from page to page, which is much faster than a fresh app launch per block.

Demo pages that autoplay are marked "moving" (info only). Exit code is 1 when
any block has a clipped atom, a failing control, or an error.

Usage:
  python3 tools/block_check.py                        # whole catalogue
  python3 tools/block_check.py --only dialog-02       # substring filter
  python3 tools/block_check.py --out proof/block-check/baseline.json --label baseline
  python3 tools/block_check.py --engine-rev HEAD --out proof/block-check/baseline.json  # old engine
  python3 tools/block_check.py --compare proof/block-check/baseline.json  # diff vs a run
  python3 tools/block_check.py --max-overlays 0             # resting state only
"""
import argparse
import concurrent.futures
import json
import os
import re
import shutil
import socket
import struct
import subprocess
import sys
import time
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
ENGINE_KT = os.path.join(
    ROOT, "app", "src", "main", "java", "com", "example", "inkstudio",
    "ui", "studio", "BlockAtomsEngine.kt"
)
PKG = os.environ.get("BLOCK_CHECK_PKG", "com.aistudio.inkstudio.mlabkx")
ACTIVITY = os.environ.get("BLOCK_CHECK_ACTIVITY", "com.example.inkstudio.MainActivity")
BOARD_FILE = "board_dc712d8.json"
DEVTOOLS_PORT = 9222
BASE_URL = "https://appassets.androidplatform.net/assets/blocks/"
NODE_W = 360.0
NODE_H = 240.0
NODE_STEP = 260.0

ADB = os.environ.get("ADB") or shutil.which("adb") or "/tmp/android-sdk/platform-tools/adb"

ARTBOARD = {
    "id": "ab-live-kinds", "name": "Block check", "x": 0.0, "y": 0.0,
    "width": 390.0, "height": 560.0, "backgroundHex": "#F4EFE6",
    "group": "Phone", "tags": ["phone", "board"], "radius": 16.0,
}
NODE = {
    "id": "tk_00", "name": "block", "type": "COMPONENT", "x": 15, "y": 20,
    "width": NODE_W, "height": NODE_H, "rotation": 0.0, "scaleX": 1.0,
    "scaleY": 1.0, "fill": {"solidHex": "#FFFFFF", "gradient": None},
    "strokeHex": "transparent", "strokeWidth": 0.0, "opacity": 1.0,
    "shadowBlur": 0.0, "shadowColorHex": "#000000", "blendMode": "NORMAL",
    "visible": True, "locked": False, "cornerRadius": 0.0, "sides": 6,
    "innerRadius": 0.44, "pointsCount": 5, "anchors": None,
    "anchorsModified": False, "closed": True, "text": None, "fontSize": 20.0,
    "fontWeight": 600, "fontFamily": "Sans", "textColorHex": None,
    "imageUri": None, "cardEyebrow": None, "cardTitle": None,
    "cardSubtitle": None, "cardAction": None, "cardMeta": None, "kitId": None,
    "tokenBound": False, "blockItemId": None, "blockStyle": None, "effects": [],
    "keyframes": {}, "staggerMs": 0, "artboardId": "ab-live-kinds",
    "imageFit": "fill", "groupId": None, "htmlBlockId": "beui-action-swap",
    "benchoBlock": None, "blockColors": {}, "htmlTitle": None,
    "htmlText": None, "htmlPrimaryHex": None, "htmlAccentHex": None,
    "pieceIds": {}, "atomEdits": {}, "pieceClip": None, "constraints": None,
    "iconId": None, "variantGroupId": None, "iconOverrides": {},
}


def make_board(title, block_ids, out, board_id="board_dc712d8", height=None, width=None):
    n = len(block_ids)
    if height is None:
        height = 20.0 + n * NODE_STEP + 40.0
    artboard = dict(ARTBOARD, name=title, height=float(height))
    if width is not None:
        artboard["width"] = float(width)
    nodes = []
    for i, bid in enumerate(block_ids):
        node = dict(NODE, id="tk_%02d" % i, name=bid, htmlBlockId=bid,
                    y=20.0 + i * NODE_STEP)
        nodes.append(node)
    board = {
        "format": "motion-lab-board", "version": 1, "id": board_id,
        "name": title, "savedAt": 1797520000000,
        "project": {
            "nodes": nodes, "artboards": [artboard],
            "activeArtboardId": "ab-live-kinds",
            "tokens": {"name": "Industrial Steel", "primaryHex": "#F59E0B",
                       "accentHex": "#EB631B", "surfaceHex": "#18181B",
                       "inkHex": "#F4F4F5", "mutedHex": "#71717A",
                       "radius": 4.0, "spacing": 12.0},
            "groups": [],
            "motion": {"durationMs": 2400, "currentTimeMs": 0, "bpm": 120,
                       "beatSnap": False, "cutOnMotion": False, "loop": True},
        },
    }
    with open(out, "w") as f:
        json.dump(board, f)


def sh(cmd, inp=None, timeout=60):
    return subprocess.run(cmd, shell=True, input=inp, capture_output=True,
                          text=True, timeout=timeout)


def active_board_id():
    """The board the app opens on start (files/boards/index.json activeId)."""
    r = sh("%s shell \"run-as %s cat files/boards/index.json\"" % (ADB, PKG))
    try:
        return json.loads(r.stdout).get("activeId")
    except Exception:
        return None


def adb(*args, inp=None, timeout=60):
    return sh("%s %s" % (ADB, " ".join(args)), inp=inp, timeout=timeout)


def load_catalogue(scope="standalone"):
    """Bundled block targets.

    standalone: the 220 blocks with their own HTML page (beUI + blocks.so).
    shared: the catalogue items without their own page; they load the bundled
            React preview page (web/block-preview.html?id=<id>&w=420), the
            same URL the app uses when one of them is dropped on the board.
    all: both lists.
    """
    with open(os.path.join(ASSETS, "block_catalogue.json")) as f:
        records = json.load(f)
    pages = []
    for r in records:
        if r.get("brand") not in ("beui", "blocksso"):
            continue
        path = os.path.join(ASSETS, "blocks", r["brand"], r["slug"] + ".html")
        if os.path.exists(path):
            pages.append({
                "id": r["id"], "brand": r["brand"], "slug": r["slug"],
                "name": r.get("name") or r["id"],
                "url": BASE_URL + r["brand"] + "/" + r["slug"] + ".html",
            })
    if scope == "standalone":
        return pages
    with open(os.path.join(ASSETS, "catalogue_items.json")) as f:
        items = json.load(f)
    page_ids = {r["id"] for r in records}
    shared = []
    for item in items:
        bid = item["id"]
        if bid in page_ids:
            continue
        shared.append({
            "id": bid, "brand": item.get("brand") or "",
            "slug": bid, "name": item.get("name") or bid,
            "url": BASE_URL + "web/block-preview.html?id=" + bid + "&w=420",
            "shared_preview": True,
        })
    if scope == "shared":
        return shared
    return pages + shared


def engine_js(rev=None):
    if rev:
        src = subprocess.run(
            ["git", "-C", ROOT, "show",
             "%s:app/src/main/java/com/example/inkstudio/ui/studio/BlockAtomsEngine.kt" % rev],
            capture_output=True, text=True, check=True).stdout
    else:
        src = open(ENGINE_KT).read()
    m = re.search(r'BLOCK_ATOMS_ENGINE_JS = """\n(.*?)\n"""', src, re.S)
    if not m:
        raise SystemExit("cannot find BLOCK_ATOMS_ENGINE_JS in %s" % ENGINE_KT)
    js = m.group(1)
    needle = "if (window.InkAndroid && window.InkAndroid.onState) window.InkAndroid.onState(JSON.stringify(res));"
    if needle not in js:
        raise SystemExit("engine bridge call changed; update the report tap")
    # Save the same report for this script and skip the native bridge so the app
    # does not recompose/resize its WebViews for every probe. The script sizes
    # the page viewport to natH itself (what the app settles to on the canvas).
    js = js.replace(needle, "window.__inkReport = JSON.stringify(res);")
    return js


# --- minimal CDP websocket client -------------------------------------------

class DevTools:
    def __init__(self, ws_url):
        rest = ws_url[len("ws://"):]
        hostport, path = rest.split("/", 1)
        host, port = hostport.split(":")
        self.sock = socket.create_connection((host, int(port)), timeout=20)
        key = __import__("base64").b64encode(os.urandom(16)).decode()
        req = ("GET /%s HTTP/1.1\r\nHost: %s\r\nUpgrade: websocket\r\n"
               "Connection: Upgrade\r\nSec-WebSocket-Key: %s\r\n"
               "Sec-WebSocket-Version: 13\r\n\r\n" % (path, hostport, key))
        self.sock.sendall(req.encode())
        buf = b""
        while b"\r\n\r\n" not in buf:
            buf += self.sock.recv(4096)
        self.next_id = 0

    def close(self):
        try:
            self.sock.close()
        except Exception:
            pass

    def _send(self, text):
        data = text.encode()
        hdr = bytearray([0x81])
        n = len(data)
        if n < 126:
            hdr.append(0x80 | n)
        elif n < 65536:
            hdr.append(0x80 | 126)
            hdr += struct.pack(">H", n)
        else:
            hdr.append(0x80 | 127)
            hdr += struct.pack(">Q", n)
        mask = os.urandom(4)
        hdr += mask
        self.sock.sendall(bytes(hdr) + bytes(b ^ mask[i % 4]
                                             for i, b in enumerate(data)))

    def _recv_exact(self, n):
        buf = b""
        while len(buf) < n:
            c = self.sock.recv(n - len(buf))
            if not c:
                raise EOFError("devtools socket closed")
            buf += c
        return buf

    def _recv_frame(self):
        while True:
            h = self._recv_exact(2)
            op = h[0] & 0x0f
            n = h[1] & 0x7f
            if n == 126:
                n = struct.unpack(">H", self._recv_exact(2))[0]
            elif n == 127:
                n = struct.unpack(">Q", self._recv_exact(8))[0]
            masked = h[1] & 0x80
            mask = self._recv_exact(4) if masked else None
            data = self._recv_exact(n)
            if masked:
                data = bytes(b ^ mask[i % 4] for i, b in enumerate(data))
            if op == 1:
                return data.decode("utf-8", "replace")

    def call(self, method, params=None, timeout=20):
        self.next_id += 1
        want = self.next_id
        self._send(json.dumps({"id": want, "method": method,
                               "params": params or {}}))
        deadline = time.time() + timeout
        old = self.sock.gettimeout()
        while time.time() < deadline:
            self.sock.settimeout(max(0.2, deadline - time.time()))
            msg = self._recv_frame()
            try:
                m = json.loads(msg)
            except Exception:
                continue
            if m.get("id") == want:
                self.sock.settimeout(old)
                return m
        self.sock.settimeout(old)
        raise TimeoutError("CDP %s timed out" % method)

    def evaluate(self, expr, timeout=20):
        m = self.call("Runtime.evaluate", {
            "expression": expr, "returnByValue": True, "awaitPromise": True,
        }, timeout=timeout)
        res = m.get("result", {})
        if "exceptionDetails" in res:
            raise RuntimeError(str(res["exceptionDetails"].get("text")) + " " +
                               str(res["exceptionDetails"].get("exception", {}).get("description", ""))[:200])
        return res.get("result", {}).get("value")


CHECK_JS = r"""(function(){
  var rep = null;
  try { rep = JSON.parse(window.__inkReport || 'null'); } catch(e){}
  var natH = (rep && rep.natH) ? rep.natH : 0;
  /* The app keeps a 325 CSS layout viewport for vh-based block code and clips
     it to natH, so the visible box is 520 x natH. A block with content wider
     than 520 is zoomed out by the WebView (innerWidth > 520), which scales the
     visible height the same way. */
  var W = innerWidth;
  var H = natH > 0 ? Math.min(innerHeight, Math.ceil(natH * innerWidth / 520)) : innerHeight;
  var M = window.InkBlockAtoms;
  var atoms = [], err = '';
  try { atoms = M.collectBlockAtoms(window, document.body, location.href, W, natH) || []; }
  catch(e){ err = String(e); }
  function scrollable(el, axis){
    /* A user-scrollable ancestor: overflow auto/scroll, real scroll range and
       a box that is at least partly inside the visible box (otherwise the
       node clips it and no scroll can reveal the atom). */
    var p = el && el.parentElement;
    while (p && p !== document.body && p !== document.documentElement) {
      var cs = getComputedStyle(p);
      var ov = axis === 'y' ? cs.overflowY : cs.overflowX;
      if (/auto|scroll/.test(ov)) {
        var can = axis === 'y'
          ? (p.clientHeight > 0 && p.scrollHeight > p.clientHeight + 3)
          : (p.clientWidth > 0 && p.scrollWidth > p.clientWidth + 3);
        if (can) {
          var r = p.getBoundingClientRect();
          if (axis === 'y' ? (r.top < H - 4 && r.bottom > 4) : (r.left < W - 4 && r.right > 4)) return true;
        }
      }
      p = p.parentElement;
    }
    return false;
  }
  var clipped = [], clippedText = [], scrollOff = 0;
  function clippedByOwnBox(el, axis){
    /* A block may clip its own decorative overflow (arc wheel, carousel,
       digit roll) with overflow-hidden or clip-path inside its box; that is
       design, not lost content. Count it only when the element really
       crosses the clipping ancestor on this axis. */
    var p = el && el.parentElement;
    var er = el ? el.getBoundingClientRect() : null;
    while (p && p !== document.body && p !== document.documentElement) {
      var cs = getComputedStyle(p);
      var ov = axis === 'y' ? cs.overflowY : cs.overflowX;
      var clipPath = cs.clipPath && cs.clipPath !== 'none';
      if (/hidden|clip|auto|scroll/.test(ov) || clipPath) {
        var r = p.getBoundingClientRect();
        var cuts = axis === 'y'
          ? (er.top < r.top - 1 || er.bottom > r.bottom + 1)
          : (er.left < r.left - 1 || er.right > r.right + 1);
        if (cuts && r.left >= -2 && r.top >= -2 && r.right <= W + 2 && r.bottom <= H + 2) return true;
      }
      p = p.parentElement;
    }
    return false;
  }
  atoms.forEach(function(a){
    if (a.id === 'bg') return;
    var outX = a.x < -2 || a.x + a.w > W + 2;
    var outY = a.y < -2 || a.y + a.h > H + 2;
    if (!outX && !outY) return;
    var el = null;
    try { el = document.querySelector('[data-ink-atom="' + a.id + '"]'); } catch(e){}
    var fixX = outX && (scrollable(el, 'x') || clippedByOwnBox(el, 'x'));
    var fixY = outY && (scrollable(el, 'y') || clippedByOwnBox(el, 'y'));
    if ((!outX || fixX) && (!outY || fixY)) { scrollOff++; return; }
    var s = a.id + ':' + (a.kind || '') + ':' + ((a.text || a.tag || '') + '').slice(0, 28) +
      '@' + a.x + ',' + a.y + ' ' + a.w + 'x' + a.h;
    clipped.push(s);
    if (a.kind === 'text') clippedText.push(s);
  });
  var SEL = 'button,input,textarea,select,a[href],[role="button"],[role="menuitem"],[role="option"],[role="tab"],[role="checkbox"],[role="switch"],[role="combobox"],summary';
  function txt(el){
    return (el.getAttribute('aria-label') || el.getAttribute('placeholder') || el.getAttribute('name') ||
      el.innerText || el.textContent || el.value || '').trim().replace(/\s+/g, ' ').slice(0, 24);
  }
  function reveal(el){
    var moved = false;
    var chain = [];
    var p = el.parentElement;
    while (p && p !== document.body && p !== document.documentElement) { chain.push(p); p = p.parentElement; }
    for (var i = chain.length - 1; i >= 0; i--) {
      var a = chain[i];
      if (a === document.body || a === document.documentElement) continue;
      var acs = getComputedStyle(a);
      var canY = /auto|scroll/.test(acs.overflowY) && a.clientHeight > 0 && a.scrollHeight > a.clientHeight + 2;
      var canX = /auto|scroll/.test(acs.overflowX) && a.clientWidth > 0 && a.scrollWidth > a.clientWidth + 2;
      if (!canY && !canX) continue;
      var r = el.getBoundingClientRect(), ar = a.getBoundingClientRect();
      if (canY && (r.top < ar.top - 1 || r.bottom > ar.bottom + 1)) {
        a.scrollTop += (r.top - ar.top) - (ar.height - r.height) / 2; moved = true;
      }
      if (canX && (r.left < ar.left - 1 || r.right > ar.right + 1)) {
        a.scrollLeft += (r.left - ar.left) - (ar.width - r.width) / 2; moved = true;
      }
    }
    return moved;
  }
  var MODAL = '[role="dialog"],[role="alertdialog"],[role="menu"],[role="listbox"],[aria-modal="true"]';
  function overlayRoot(node){
    /* Topmost element belongs to an open overlay: a modal role, a fixed
       inset-0 backdrop, or a plain fixed full-viewport click-catcher (Base UI
       menus and selects put one over the page while open). */
    var n = node;
    while (n && n !== document.body) {
      if (n.matches && n.matches(MODAL)) return n;
      if (n.matches && /\bfixed\b/.test(n.className || '') && /\binset-0\b/.test(n.className || '')) return n;
      var ncs = getComputedStyle(n);
      if (ncs.position === 'fixed') {
        var nr = n.getBoundingClientRect();
        if (nr.width >= innerWidth * 0.9 && nr.height >= Math.max(160, H * 0.6)) return n;
      }
      n = n.parentElement;
    }
    return null;
  }
  function pointerNone(el){
    /* pointer-events inherits, so the element's own computed value covers
       ancestors; a child inside a pointer-events:none wrapper can restore
       pointer-events:auto (Radix popovers do this). */
    return getComputedStyle(el).pointerEvents === 'none';
  }
  var ctrls = [], failing = [], behind = [], ownclip = [], nControls = 0, nDisabled = 0, nScrolled = 0, nPassive = 0;
  Array.prototype.forEach.call(document.querySelectorAll(SEL), function(el){
    var cs = getComputedStyle(el);
    var r = el.getBoundingClientRect();
    if (cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity) === 0) return;
    if (r.width < 6 || r.height < 6) return;
    if (el.disabled || el.getAttribute('aria-disabled') === 'true') { nDisabled++; return; }
    /* An inert subtree cannot take input (swipe action trays until the row
       is swiped open). */
    if (el.closest('[inert]')) { nPassive++; return; }
    if (pointerNone(el)) { nPassive++; return; }
    nControls++;
    var moved = reveal(el);
    if (moved) { nScrolled++; r = el.getBoundingClientRect(); }
    var cx = r.left + r.width / 2, cy = r.top + r.height / 2;
    var desc = el.tagName.toLowerCase() + (el.getAttribute('role') ? '[' + el.getAttribute('role') + ']' : '') +
      ' "' + txt(el) + '" @' + Math.round(r.left) + ',' + Math.round(r.top) + ' ' +
      Math.round(r.width) + 'x' + Math.round(r.height);
    var reason = '';
    var blockedByOverlay = false, blockedByOwn = false;
    var offX = cx < 0 || cx >= W, offY = cy < 0 || cy >= H;
    if (offX || offY) {
      /* A control clipped by its own carousel is reachable by dragging.
         Every off-box axis must be explained by its own clipping. */
      var ownX = !offX || clippedByOwnBox(el, 'x');
      var ownY = !offY || clippedByOwnBox(el, 'y');
      if (ownX && ownY) blockedByOwn = true;
      else reason = 'OFFBOX';
    }
    else {
      var top = document.elementFromPoint(cx, cy);
      function isHit(t) {
        if (!t) return false;
        if (t === el || el.contains(t)) return true;
        if (t.closest && t.closest(SEL) === el) return true;
        if (t.tagName === 'LABEL' && (t.control === el ||
            (el.labels && Array.prototype.indexOf.call(el.labels, t) >= 0))) return true;
        return false;
      }
      var ok = isHit(top);
      if (!ok) {
        /* Rotated, 3D or edge-clipped controls (arc wheel, bookshelf spine)
           may miss at the bbox centre; try a few points inside the rect. */
        var pts = [[0.5, 0.2], [0.5, 0.8], [0.2, 0.5], [0.8, 0.5], [0.5, 0.08], [0.5, 0.92]];
        for (var pi = 0; pi < pts.length && !ok; pi++) {
          var px = r.left + r.width * pts[pi][0], py = r.top + r.height * pts[pi][1];
          if (px < 0 || py < 0 || px >= W || py >= H) continue;
          var t2 = document.elementFromPoint(px, py);
          if (isHit(t2)) { ok = true; top = t2; }
        }
      }
      if (!ok) {
        /* The hit landed on the control's own ancestor (its component clips,
           masks or rotates the item at its edge): reachable by drag/scroll. */
        var n = top ? el.parentElement : null;
        while (n) { if (n === top) { blockedByOwn = true; break; } n = n.parentElement; }
      }
      if (!ok && !blockedByOwn && el.getAttribute('tabindex') === '-1') {
        /* Folded controls that the author took out of the tab order while
           they sit under their own component (Action node fan under its
           card until hover): hidden at rest by design, not a broken target. */
        var a2 = el.parentElement;
        while (a2) { if (a2.contains(top)) { blockedByOwn = true; break; } a2 = a2.parentElement; }
      }
      if (!ok && !blockedByOwn) {
        /* Demo pages open some dialogs/menus by default (defaultOpen); a control
           behind the open overlay is inactive by design, not broken. */
        var rootEl = overlayRoot(top);
        if (rootEl && !rootEl.contains(el)) blockedByOverlay = true;
        else reason = 'COVERED(' + (top ? top.tagName.toLowerCase() + '.' + String(top.className || '').slice(0, 36) : 'none') + ')';
      }
    }
    ctrls.push(desc + (blockedByOverlay ? ' BEHIND_OVERLAY' : blockedByOwn ? ' OWN_CLIP' : reason ? ' ' + reason : ''));
    if (blockedByOverlay) behind.push(desc);
    if (blockedByOwn) ownclip.push(desc);
    if (reason) failing.push(desc + ' ' + reason);
  });
  var out = {
    natH: natH, vpW: innerWidth, vpH: innerHeight, atoms: atoms.length,
    clipped: clipped, clippedText: clippedText, scrollOff: scrollOff,
    controls: nControls, disabled: nDisabled, passive: nPassive, scrolled: nScrolled,
    failing: failing, behind: behind, ownclip: ownclip, ctrls: ctrls, err: err
  };
  return JSON.stringify(out);
})()"""


def compare_runs(old_path, new_path):
    old = json.load(open(old_path))
    new = json.load(open(new_path))
    ob = {b["id"]: b for b in old.get("blocks", [])}
    nb = {b["id"]: b for b in new.get("blocks", [])}
    of = {k for k, v in ob.items() if not v.get("ok")}
    nf = {k for k, v in nb.items() if not v.get("ok")}
    moved = [(k, ob[k].get("natH"), nb[k].get("natH")) for k in ob if k in nb and ob[k].get("natH") != nb[k].get("natH")]
    print("%s: %d blocks, %d failed; %s: %d blocks, %d failed" % (
        old.get("label"), old.get("total"), old.get("failed"), new.get("label"), new.get("total"), new.get("failed")))
    print("new failures: %s" % (sorted(nf - of) or "none"))
    print("no longer failing: %s" % (sorted(of - nf) or "none"))
    print("height changed: %d (shorter %d, taller %d)" % (
        len(moved), sum(1 for m in moved if (m[2] or 0) < (m[1] or 0)), sum(1 for m in moved if (m[2] or 0) > (m[1] or 0))))

    def open_set(d):
        res = {}
        for k, b in d.items():
            for o in (b.get("overlays") or []):
                if o.get("opened"):
                    res[(k, o.get("trigger"), o.get("kind"))] = o
        return res

    oo, no = open_set(ob), open_set(nb)
    ofail = {k for k, o in oo.items() if not o.get("ok")}
    nfail = {k for k, o in no.items() if not o.get("ok")}
    print("open overlays: old %d (%d failed), new %d (%d failed)" % (len(oo), len(ofail), len(no), len(nfail)))
    for k in sorted(nfail - ofail):
        o = no[k]
        why = "; ".join((o.get("clipped") or [])[:1] + (o.get("failing") or [])[:1])
        print("  new open failure: %s %r natH=%s %s" % (k[0], k[1], o.get("natH"), why))
    for k in sorted(ofail - nfail):
        print("  open failure fixed: %s %r (natH %s -> %s)" % (
            k[0], k[1], oo[k].get("natH"), no.get(k, {}).get("natH")))
    omoved = [(k, oo[k].get("natH"), no[k].get("natH")) for k in oo if k in no and oo[k].get("natH") != no[k].get("natH")]
    if omoved:
        print("  open natH changed (%d): %s" % (len(omoved), "; ".join(
            "%s/%s %s->%s" % (k[0], k[1], a, b) for k, a, b in sorted(omoved)[:30])))
    return 0 if not (nf - of) and not (nfail - ofail) else 1


# Page state used by the overlay pass: visible modal roots, a visible overlay
# signature (to detect what a trigger opened and whether it closed) and the
# overlay triggers that can be clicked right now (inside the open modal when
# one is open, hit-testable, not destructive).
STATE_JS = r"""(function(){
  function vis(e, minW, minH){
    if(!e) return false;
    var cs=getComputedStyle(e), r=e.getBoundingClientRect();
    return cs.display!=='none' && cs.visibility!=='hidden' && parseFloat(cs.opacity)>0.02 && r.width>minW && r.height>minH;
  }
  var MOD='[role="dialog"],[role="alertdialog"],[role="menu"],[role="listbox"],[aria-modal="true"]';
  var mods=Array.from(document.querySelectorAll(MOD)).filter(function(e){return vis(e,30,20);});
  var SIG='[role="dialog"],[role="alertdialog"],[role="menu"],[role="listbox"],[aria-modal="true"],[data-state="open"],[data-radix-popper-content-wrapper]';
  var sig=[];
  function add(kind, r){ sig.push(kind+'@'+Math.round(r.left)+','+Math.round(r.top)+','+Math.round(r.width)+'x'+Math.round(r.height)); }
  Array.from(document.querySelectorAll(SIG)).forEach(function(e){
    if(!vis(e,30,20)) return;
    add(e.getAttribute('role')||e.getAttribute('data-state')||'radix', e.getBoundingClientRect());
  });
  Array.from(document.querySelectorAll('body *')).forEach(function(e){
    if(e.getAttribute('role')==='dialog') return;
    var cs=getComputedStyle(e); if(cs.position!=='fixed' || !vis(e,30,20)) return;
    var r=e.getBoundingClientRect(); if(r.width>5000) return;
    add('fixed', r);
  });
  var RE=/^(open|show|choose|select|pick|options|more|edit|view|date|time|filter|sort|invite|schedule|book|preview|details|menu)\b/i;
  var BAD=/\b(delete|remove|sign out|log out|pay|buy|checkout|submit|publish|deploy|install|uninstall|reset|clear|close|cancel|dismiss|continue|confirm|agree|accept|download|export|print|upload)\b/i;
  var cands=[];
  Array.from(document.querySelectorAll('button,[role="button"],input[role="combobox"],[role="combobox"],[aria-haspopup],[aria-expanded]')).forEach(function(e,i){
    if(e.tagName==='A') return;
    if(!vis(e,4,4)) return;
    if(e.disabled || e.getAttribute('aria-disabled')==='true') return;
    if(getComputedStyle(e).pointerEvents==='none') return;
    var txt=(e.getAttribute('aria-label')||e.innerText||e.textContent||e.value||'').trim().replace(/\s+/g,' ').slice(0,40);
    if(BAD.test(txt)) return;
    var hp=e.getAttribute('aria-haspopup')||'', ex=e.getAttribute('aria-expanded')||'';
    if(ex==='true') return;
    var pri=0;
    if(hp==='dialog'||hp==='listbox'||hp==='menu'||hp==='true') pri=1;
    else if(e.getAttribute('role')==='combobox') pri=2;
    else if(ex==='false') pri=2;
    else if(RE.test(txt)) pri=3;
    else return;
    if(e.tagName==='BUTTON' && e.form && (e.getAttribute('type')||'submit').toLowerCase()==='submit' && pri!==1) return;
    var r=e.getBoundingClientRect();
    var cx=r.left+r.width/2, cy=r.top+r.height/2;
    if(cx<2||cy<2||cx>=innerWidth-2||cy>=innerHeight-2) return;
    if(mods.length){
      var inside=false;
      for(var mi=0; mi<mods.length; mi++){ if(mods[mi].contains(e)){ inside=true; break; } }
      if(!inside) return;
    }
    var top=document.elementFromPoint(cx,cy);
    if(!top) return;
    var hit=(top===e || e.contains(top) || (top.closest && top.closest('button,[role="button"],input,[role="combobox"],[aria-haspopup],[aria-expanded]')===e));
    if(!hit) return;
    cands.push({i:i, pri:pri, txt:txt, tag:e.tagName, x:Math.round(cx*100)/100, y:Math.round(cy*100)/100});
  });
  cands.sort(function(a,b){ return a.pri-b.pri || a.i-b.i; });
  var seen={}, uniq=[];
  cands.forEach(function(c){ var k=c.tag+'|'+c.txt+'|'+Math.round(c.x/10); if(seen[k]) return; seen[k]=1; uniq.push(c); });
  return JSON.stringify({modals: mods.length, sig: sig.slice(0,12), triggers: uniq.slice(0,4)});
})()"""


def _touch_tap(dt, x, y):
    """Finger tap, like the app forwards to the live WebView (some Base UI
    selects open on touch/pointer but not on synthetic mouse clicks)."""
    dt.call("Input.dispatchTouchEvent", {"type": "touchStart", "touchPoints": [{"x": x, "y": y}]})
    time.sleep(0.05)
    dt.call("Input.dispatchTouchEvent", {"type": "touchEnd", "touchPoints": []})


def _escape(dt):
    for kind in ("keyDown", "keyUp"):
        dt.call("Input.dispatchKeyEvent", {"type": kind, "key": "Escape", "code": "Escape",
                                        "windowsVirtualKeyCode": 27, "nativeVirtualKeyCode": 27})


def load_block(dt, block, engine):
    """Navigate the WebView target to the block page and boot the engine."""
    try:
        dt.call("Emulation.setDeviceMetricsOverride", {
            "width": 520, "height": 325, "deviceScaleFactor": 1, "mobile": False})
    except Exception:
        pass
    dt.call("Page.navigate", {"url": block["url"]})
    for _ in range(80):
        try:
            st = dt.evaluate("JSON.stringify({rs:document.readyState, href:location.href})", timeout=5)
            if st:
                d = json.loads(st)
                if d["rs"] == "complete" and d["href"].endswith(block["url"].split("/")[-1]):
                    break
        except Exception:
            pass
        time.sleep(0.1)
    else:
        return "page did not load"
    time.sleep(0.15)
    dt.evaluate(engine, timeout=10)
    loaded = False
    for _ in range(60):
        if dt.evaluate("!!(window.InkBlockAtoms && window.__inkEngineSetConfig)"):
            loaded = True
            break
        time.sleep(0.1)
    if not loaded:
        return "engine did not boot"
    dt.evaluate("window.__inkEngineSetConfig && window.__inkEngineSetConfig('{\"nodeId\":\"x\",\"pieceIds\":{},\"atomEdits\":{},\"colorVars\":{},\"iconPaths\":{}}')")
    if block.get("shared_preview"):
        # The shared React preview mounts its component after the page loads;
        # wait for its first real height/atom report before checking it.
        mounted = False
        for _ in range(80):
            try:
                raw = dt.evaluate(
                    "(function(){window.__inkEngineCollect&&window.__inkEngineCollect();"
                    "return window.__inkReport||'';})()", timeout=5)
                if raw:
                    try:
                        rep = json.loads(raw)
                    except Exception:
                        rep = {}
                    if rep.get("natH", 0) > 0:
                        mounted = True
                        break
            except Exception:
                pass
            time.sleep(0.15)
        if not mounted:
            return "shared preview did not mount"
    return None


def settle_height(dt, set_h, min_time=0.7, timeout=3.0):
    """Follow the reported natH with the layout viewport max(325, natH)."""
    last_nat = None
    stable = 0
    report = None
    t_loop = time.time()
    deadline = t_loop + timeout
    settled = False
    while time.time() < deadline:
        raw = dt.evaluate("(function(){window.__inkEngineCollect&&window.__inkEngineCollect();return JSON.stringify({rep:window.__inkReport||null});})()")
        d = json.loads(raw)
        if not d.get("rep"):
            time.sleep(0.1)
            continue
        report = json.loads(d["rep"])
        nat = report.get("natH") or 0
        h = max(1, int(round(nat)))
        vh = max(325, h)
        if vh != set_h:
            dt.call("Emulation.setDeviceMetricsOverride", {
                "width": 520, "height": vh, "deviceScaleFactor": 1, "mobile": False})
            set_h = vh
            stable = 0
            last_nat = None
            time.sleep(0.12)
            continue
        if last_nat is not None and abs(nat - last_nat) <= 1.0:
            stable += 1
        else:
            stable = 0
        last_nat = nat
        if stable >= 2 and (time.time() - t_loop) >= min_time:
            settled = True
            break
        time.sleep(0.1)
    return report, settled, set_h


def run_check(dt, set_h, attempts=3, gap=0.25):
    """Sync the height, run CHECK_JS and retry transient faults."""
    last_c = None
    clean = False
    for attempt in range(attempts):
        dt.evaluate("window.__inkEngineCollect && window.__inkEngineCollect()")
        time.sleep(0.08)
        raw = dt.evaluate("JSON.stringify({rep:window.__inkReport||null})")
        d = json.loads(raw)
        report = None
        if d.get("rep"):
            report = json.loads(d["rep"])
            vh = max(325, int(round(report.get("natH") or 1)))
            if vh != set_h:
                dt.call("Emulation.setDeviceMetricsOverride", {
                    "width": 520, "height": vh, "deviceScaleFactor": 1, "mobile": False})
                set_h = vh
                time.sleep(0.12)
                dt.evaluate("window.__inkEngineCollect && window.__inkEngineCollect()")
                time.sleep(0.08)
            else:
                dt.evaluate("window.__inkEngineCollect && window.__inkEngineCollect()")
        check = dt.evaluate(CHECK_JS, timeout=15)
        if not check:
            return None, False, attempt + 1, set_h, report
        c = json.loads(check)
        last_c = c
        if not c.get("clipped") and not c.get("failing") and not c.get("err"):
            clean = True
            break
        time.sleep(gap)
    return last_c, clean, attempt + 1, set_h, report


def get_state(dt):
    try:
        return json.loads(dt.evaluate(STATE_JS, timeout=10)) or {}
    except Exception:
        return {}


def probe_overlays(dt, block, engine, set_h, max_overlays=2):
    """Click overlay triggers (sheets, dialogs, selects, date pickers ...),
    settle the height, check the open state and close the overlay again."""
    out = []
    tried = set()
    for _ in range(max(0, max_overlays)):
        st = get_state(dt)
        picked = None
        for c in st.get("triggers", []):
            key = "%s|%s" % (c.get("tag"), c.get("txt"))
            if key in tried:
                continue
            picked = c
            tried.add(key)
            break
        if not picked:
            break
        before = set(st.get("sig", []))
        x, y = picked["x"], picked["y"]
        # Hover first (hover popovers), then click if nothing opened.
        dt.call("Input.dispatchMouseEvent", {"type": "mouseMoved", "x": x, "y": y})
        time.sleep(0.18)
        new = [s for s in get_state(dt).get("sig", []) if s not in before]
        if not new:
            _touch_tap(dt, x, y)
            deadline = time.time() + 1.2
            while time.time() < deadline:
                time.sleep(0.12)
                new = [s for s in get_state(dt).get("sig", []) if s not in before]
                if new:
                    break
        if not new:
            out.append({"trigger": picked.get("txt"), "tag": picked.get("tag"),
                        "opened": False, "ok": True})
            continue
        time.sleep(0.22)
        _, _, set_h = settle_height(dt, set_h, min_time=0.4, timeout=1.6)
        c, clean, attempts, set_h, report = run_check(dt, set_h, attempts=3, gap=0.35)
        if c is None:
            out.append({"trigger": picked.get("txt"), "opened": True,
                        "error": "check script returned nothing", "ok": False})
            continue
        ov = {
            "trigger": picked.get("txt"), "tag": picked.get("tag"), "opened": True,
            "kind": new[0].split("@")[0],
            "natH": c.get("natH"), "vpW": c.get("vpW"), "vpH": c.get("vpH"),
            "atoms": c.get("atoms"), "controls": c.get("controls"),
            "clipped": c.get("clipped", []), "clippedText": c.get("clippedText", []),
            "failing": c.get("failing", []), "behind": c.get("behind", []),
            "attempts": attempts, "ok": clean,
        }
        if c.get("err"):
            ov["error"] = c["err"]
        out.append(ov)
        # Close: Escape, then click outside, then reload as a last resort.
        _escape(dt)
        time.sleep(0.35)
        st2 = get_state(dt)
        still = [s for s in st2.get("sig", []) if s not in before]
        if still:
            dt.call("Input.dispatchMouseEvent", {"type": "mouseMoved", "x": 3, "y": 3})
            _touch_tap(dt, 3, 3)
            time.sleep(0.3)
            still = [s for s in get_state(dt).get("sig", []) if s not in before]
        if still:
            _escape(dt)
            time.sleep(0.3)
            still = [s for s in get_state(dt).get("sig", []) if s not in before]
        if still:
            err = load_block(dt, block, engine)
            if err:
                out.append({"trigger": "reset", "opened": False, "ok": False, "error": err})
                break
            _, _, set_h = settle_height(dt, 325, min_time=0.4, timeout=2.0)
        else:
            _, _, set_h = settle_height(dt, set_h, min_time=0.25, timeout=1.2)
    return out, set_h


EVAL_REPORT_JS = "(function(){window.__inkEngineCollect&&window.__inkEngineCollect();return window.__inkReport||'{}';})()"


EMPTY_EDIT_CONFIG = json.dumps(json.dumps({
    "nodeId": "x", "pieceIds": {}, "atomEdits": {}, "colorVars": {}, "iconPaths": {}
}))


def probe_atom_edit(dt):
    """Apply one real atom edit through the app engine config and verify the DOM.

    Tries up to 5 text atoms first (same fp/tag path the inline text editor
    uses), then falls back to a colour edit through the engine's CSS rule path
    on box/icon atoms. Animated components may replace their own text right
    after an edit, so several atoms are tried and apply + read run in one JS
    task (setConfig applies edits synchronously). Blocks with no non-background
    atoms are marked not applicable instead of failed.
    """
    def report_now():
        raw = dt.evaluate(
            "(function(){window.__inkEngineCollect&&window.__inkEngineCollect();"
            "var r=null;try{r=JSON.parse(window.__inkReport||'{}');}catch(e){}"
            "return JSON.stringify(r||{});})()")
        return json.loads(raw or "{}")

    def reset_config():
        dt.evaluate("window.__inkEngineSetConfig && window.__inkEngineSetConfig(%s)"
                    % EMPTY_EDIT_CONFIG)

    rep = report_now()
    atoms = [a for a in (rep.get("atoms") or []) if a.get("id") and a.get("id") != "bg"]
    if not atoms:
        return {"applicable": False, "editable": False, "reason": "no atoms", "atoms": 0}

    def text_rank(a):
        t = (a.get("text") or "").strip()
        numeric = bool(re.fullmatch(r"[0-9.:%/+\-ms ]+", t))
        return (len(t) < 4, numeric, -len(t))

    text_atoms = sorted(
        [a for a in atoms if a.get("kind") == "text" and (a.get("text") or "").strip()],
        key=text_rank)
    tried = 0
    last = {}
    for a in text_atoms[:5]:
        aid = a["id"]
        before = (a.get("text") or "").strip()[:40]
        new_text = "Ink Edit " + aid
        cfg = {
            "nodeId": "x", "pieceIds": rep.get("map") or {},
            "atomEdits": {aid: {
                "text": new_text,
                "fp": {"tag": a.get("tag", ""), "text": a.get("text", ""),
                       "kind": a.get("kind", "")},
            }},
            "colorVars": {}, "iconPaths": {},
        }
        got = dt.evaluate(
            "(function(){window.__inkEngineSetConfig&&window.__inkEngineSetConfig(%s);"
            "var el=document.querySelector('[data-ink-atom=\"%s\"]');"
            "return el?(el.textContent||'').replace(/\\s+/g,' ').trim():null;})()"
            % (json.dumps(json.dumps(cfg)), aid))
        ok = bool(got) and new_text in got
        tried += 1
        last = {"kind": "text", "atom": aid, "before": before, "after": (got or "")[:60]}
        if ok:
            return dict(last, applicable=True, editable=True, tried=tried)
        reset_config()
        rep = report_now()
        atoms = [x for x in (rep.get("atoms") or []) if x.get("id") and x.get("id") != "bg"]
        if aid not in {x.get("id") for x in atoms}:
            break

    for a in atoms[:5]:
        aid = a["id"]
        cfg = {
            "nodeId": "x", "pieceIds": rep.get("map") or {},
            "atomEdits": {aid: {"css": {"outline-color": "rgb(1, 2, 3)"}}},
            "colorVars": {}, "iconPaths": {},
        }
        got = dt.evaluate(
            "(function(){window.__inkEngineSetConfig&&window.__inkEngineSetConfig(%s);"
            "var el=document.querySelector('[data-ink-atom=\"%s\"]');"
            "return el?getComputedStyle(el).outlineColor:null;})()"
            % (json.dumps(json.dumps(cfg)), aid))
        ok = got == "rgb(1, 2, 3)"
        tried += 1
        last = {"kind": "css", "atom": aid, "before": a.get("kind"), "after": got}
        if ok:
            return dict(last, applicable=True, editable=True, tried=tried)
        reset_config()
        rep = report_now()
        atoms = [x for x in (rep.get("atoms") or []) if x.get("id") and x.get("id") != "bg"]
        if not atoms:
            break
    return dict(last, applicable=True, editable=False, tried=tried)


def probe_block(dt: DevTools, block: dict, engine: str, settle_timeout=3.0, max_overlays=2,
                edit_check=False):
    res = {"id": block["id"], "url": block["url"]}
    try:
        # Every block starts from the same 520 x 325 layout viewport.
        err = load_block(dt, block, engine)
        if err:
            res["error"] = err
            res["ok"] = False
            return res
        report, settled, set_h = settle_height(dt, 325, min_time=0.7, timeout=settle_timeout)
        # Demo pages autoplay (delete button, combobox, morphing modal ...), so
        # a page can keep changing: record that as info and take a bounded
        # snapshot instead of waiting for a stillness the page never reaches.
        if not settled:
            res["moving"] = True
        # Resting state check (also covers overlays that are open by default).
        c, clean, attempts, set_h, report = run_check(dt, set_h, attempts=3, gap=0.25)
        if c is None:
            res["error"] = "check script returned nothing"
            res["ok"] = False
            return res
        res.update(c)
        res["settled"] = settled
        res["attempts"] = attempts
        res["nat_engine"] = report.get("natH") if report else None
        res["ok"] = clean
        if c.get("err"):
            res["error"] = c["err"]
        st0 = get_state(dt)
        res["default_overlay"] = bool(st0.get("modals"))
        # Open the overlays served by triggers and check each open state.
        overlays, set_h = probe_overlays(dt, block, engine, set_h, max_overlays)
        res["overlays"] = overlays
        bad_ov = [o for o in overlays if o.get("opened") and not o.get("ok")]
        if bad_ov:
            res["ok"] = False
        if edit_check:
            ed = probe_atom_edit(dt)
            res["edit"] = ed
            if ed.get("applicable") and not ed.get("editable"):
                res["ok"] = False
    except Exception as e:
        res["error"] = "%s: %s" % (type(e).__name__, e)
        res["ok"] = False
    return res


def wait_for_targets(n, timeout=70):
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            with urllib.request.urlopen(
                    "http://127.0.0.1:%d/json" % DEVTOOLS_PORT, timeout=3) as r:
                pages = json.load(r)
            ok = [p for p in pages if p.get("type") == "page"
                  and "/assets/blocks/" in (p.get("url") or "")
                  and p.get("webSocketDebuggerUrl")]
            if len(ok) >= n:
                return ok[:n]
        except Exception:
            pass
        time.sleep(0.5)
    return []


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--only", action="append", default=[],
                    help="substring filter on block id (repeatable)")
    ap.add_argument("--workers", type=int, default=2)
    ap.add_argument("--limit", type=int, default=0, help="probe only the first N matched blocks")
    ap.add_argument("--out", default=os.path.join(ROOT, "proof", "block-check", "latest.json"))
    ap.add_argument("--label", default="")
    ap.add_argument("--engine-rev", default="",
                    help="read BlockAtomsEngine.kt from this git revision (e.g. HEAD) instead of the working tree")
    ap.add_argument("--resume", action="store_true",
                    help="keep finished blocks already in --out and only probe the rest")
    ap.add_argument("--no-launch", action="store_true",
                    help="use the WebView pages already open in the app")
    ap.add_argument("--compare", metavar="OLD_JSON",
                    help="after the run, diff --out against an old run JSON")
    ap.add_argument("--max-overlays", type=int, default=2,
                    help="open up to this many trigger overlays per block (0 = resting state only)")
    ap.add_argument("--catalogue", choices=["standalone", "shared", "all"], default="standalone",
                    help="standalone = 220 blocks with their own page; shared = the 367 catalogue items on the shared React preview page; all = both")
    ap.add_argument("--edit-check", action="store_true",
                    help="after the layout checks, apply one real atom edit (text, else colour) and verify the DOM")
    args = ap.parse_args()

    blocks = load_catalogue(args.catalogue)
    if args.only:
        blocks = [b for b in blocks if any(s in b["id"] for s in args.only)]
    if args.limit:
        blocks = blocks[:args.limit]
    if not blocks:
        raise SystemExit("no blocks matched")
    workers = max(1, min(args.workers, len(blocks)))
    engine = engine_js(args.engine_rev or None)

    if not args.no_launch:
        tmp = "/tmp/block_check_board.json"
        board_id = active_board_id()
        if not board_id:
            # First run after a fresh install/boot: let the app make its board.
            adb("shell", "am", "start", "-n", "%s/%s" % (PKG, ACTIVITY))
            for _ in range(20):
                time.sleep(1.5)
                board_id = active_board_id()
                if board_id:
                    break
        if not board_id:
            raise SystemExit("cannot find the app's active board id")
        make_board("Block check", [b["id"] for b in blocks[:workers]], tmp, board_id)
        data = open(tmp).read()
        r = sh("%s shell \"run-as %s sh -c 'cat > files/boards/%s.json'\"" %
               (ADB, PKG, board_id), inp=data)
        if r.returncode != 0:
            raise SystemExit("board push failed: " + r.stderr[:300])
        adb("shell", "am", "force-stop", PKG)
        adb("shell", "am", "start", "-n", "%s/%s" % (PKG, ACTIVITY))
        time.sleep(4)
        pid = ""
        for _ in range(40):
            pid = adb("shell", "pidof", PKG).stdout.strip()
            if pid:
                break
            time.sleep(1)
        if not pid:
            raise SystemExit("app did not start")
        adb("forward", "tcp:%d" % DEVTOOLS_PORT,
            "localabstract:webview_devtools_remote_%s" % pid)
        targets = wait_for_targets(workers, 80)
        if not targets:
            raise SystemExit("no live block WebViews found in devtools")
        workers = min(workers, len(targets))
    else:
        with urllib.request.urlopen(
                "http://127.0.0.1:%d/json" % DEVTOOLS_PORT, timeout=3) as r:
            pages = json.load(r)
        targets = [p for p in pages if p.get("type") == "page"
                   and "/assets/blocks/" in (p.get("url") or "")
                   and p.get("webSocketDebuggerUrl")]
        workers = min(workers, len(targets))
        if not targets:
            raise SystemExit("no live block WebViews found in devtools")

    time.sleep(2.0)
    results = {}
    if args.resume and os.path.exists(args.out):
        try:
            prev = json.load(open(args.out))
            for r in prev.get("blocks", []):
                if r.get("id") and not r.get("error"):
                    results[r["id"]] = r
        except Exception:
            pass
    todo = [b for b in blocks if b["id"] not in results]

    # A WebView target can die mid-run; any worker can grab a fresh target
    # from devtools when that happens.
    pool = [t["webSocketDebuggerUrl"] for t in targets]
    in_use = set()
    pool_lock = __import__("threading").Lock()

    def acquire(ws):
        with pool_lock:
            if ws and ws in pool:
                pool.remove(ws)
                in_use.add(ws)
                return ws
            if ws:
                in_use.discard(ws)
            for cand in pool:
                if cand not in in_use:
                    pool.remove(cand)
                    in_use.add(cand)
                    return cand
            return None

    def release(ws):
        with pool_lock:
            if ws:
                in_use.discard(ws)
                pool.append(ws)

    all_blocks = load_catalogue(args.catalogue)
    save_lock = __import__("threading").Lock()
    done_count = [0]
    t_start = time.time()

    def build_summary():
        ordered_now = [results[b["id"]] for b in all_blocks if b["id"] in results]
        bad_now = [x for x in ordered_now if not x.get("ok")]
        return {
            "label": args.label, "when": time.strftime("%Y-%m-%d %H:%M:%S"),
            "engine": args.engine_rev or "working-tree",
            "max_overlays": args.max_overlays,
            "total": len(ordered_now), "failed": len(bad_now),
            "blocks": ordered_now,
        }

    def save_progress():
        os.makedirs(os.path.dirname(os.path.abspath(args.out)), exist_ok=True)
        with open(args.out + ".tmp", "w") as f:
            json.dump(build_summary(), f, indent=1)
        os.replace(args.out + ".tmp", args.out)

    def run_worker(wi):
        ws = acquire(targets[wi]["webSocketDebuggerUrl"])
        dt = DevTools(ws)
        out = []
        try:
            for b in todo[wi::workers]:
                r = None
                for attempt in range(3):
                    try:
                        r = probe_block(dt, b, engine, max_overlays=args.max_overlays,
                                        edit_check=args.edit_check)
                        if r.get("error") and attempt < 2:
                            time.sleep(0.5)
                            continue
                        break
                    except Exception as e:
                        r = {"id": b["id"], "url": b["url"],
                             "ok": False, "error": "%s: %s" % (type(e).__name__, e)}
                        dt.close()
                        time.sleep(0.5)
                        try:
                            with urllib.request.urlopen(
                                    "http://127.0.0.1:%d/json" % DEVTOOLS_PORT, timeout=3) as rr:
                                fresh = [p for p in json.load(rr) if p.get("type") == "page"
                                         and "/assets/blocks/" in (p.get("url") or "")
                                         and p.get("webSocketDebuggerUrl")]
                        except Exception:
                            fresh = []
                        with pool_lock:
                            for p in fresh:
                                u = p["webSocketDebuggerUrl"]
                                if u not in in_use and u not in pool and u != ws:
                                    pool.append(u)
                        nws = acquire(ws)
                        if not nws:
                            break
                        ws = nws
                        dt = DevTools(ws)
                out.append(r)
                with save_lock:
                    if r:
                        results[r["id"]] = r
                    done_count[0] += 1
                    save_progress()
                    ovs = [o for o in (r or {}).get("overlays", []) if o.get("opened")]
                    tag = ("+%d" % len(ovs)) if ovs else ""
                    print("[%d/%d %.0fs] %-38s %s" % (
                        done_count[0], len(todo), time.time() - t_start, b["id"],
                        ("ok" if r and r.get("ok") else
                         ("ERR " + str((r or {}).get("error", ""))[:70] if not r or r.get("error") else "FAIL")) + tag), flush=True)
        finally:
            dt.close()
            release(ws)
        return out

    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as ex:
        list(ex.map(run_worker, range(workers)))

    with save_lock:
        save_progress()
        summary = build_summary()
    ordered = summary["blocks"]
    bad = [r for r in ordered if not r.get("ok")]
    n_open = sum(1 for r in ordered for o in r.get("overlays", []) if o.get("opened"))
    n_default = sum(1 for r in ordered if r.get("default_overlay"))
    print("%s: %d blocks, %d failed, %d passed, %d default overlays, %d trigger overlays opened -> %s" %
          (args.label or "check", len(ordered), len(bad), len(ordered) - len(bad),
           n_default, n_open, args.out))
    if args.edit_check:
        ed_ok = sum(1 for r in ordered if (r.get("edit") or {}).get("editable"))
        ed_no = sum(1 for r in ordered if (r.get("edit") or {}).get("reason") == "no atoms")
        ed_bad = len(ordered) - ed_ok - ed_no
        print("edit check: %d edited ok (%d text, %d colour), %d no atoms, %d failed" % (
            ed_ok,
            sum(1 for r in ordered if (r.get("edit") or {}).get("kind") == "text" and (r.get("edit") or {}).get("editable")),
            sum(1 for r in ordered if (r.get("edit") or {}).get("kind") == "css" and (r.get("edit") or {}).get("editable")),
            ed_no, ed_bad))
    for r in bad:
        why = []
        if r.get("error"):
            why.append("ERR " + str(r["error"])[:120])
        if r.get("moving"):
            why.append("(moving natH=%s vpH=%s)" % (r.get("natH"), r.get("vpH")))
        if r.get("clipped"):
            why.append("CLIPPED[%d] %s" % (len(r["clipped"]), "; ".join(r["clipped"][:3])))
        if r.get("failing"):
            why.append("CTRL[%d] %s" % (len(r["failing"]), "; ".join(r["failing"][:3])))
        ed = r.get("edit") or {}
        if ed and ed.get("applicable") and not ed.get("editable"):
            why.append("EDIT(%s %s) before=%r after=%r" % (
                ed.get("kind"), ed.get("atom"), ed.get("before"), ed.get("after")))
        for o in r.get("overlays", []):
            if o.get("opened") and not o.get("ok"):
                ow = []
                if o.get("error"):
                    ow.append("ERR " + str(o["error"])[:100])
                if o.get("clipped"):
                    ow.append("CLIPPED[%d] %s" % (len(o["clipped"]), "; ".join(o["clipped"][:2])))
                if o.get("failing"):
                    ow.append("CTRL[%d] %s" % (len(o["failing"]), "; ".join(o["failing"][:2])))
                why.append("OPEN(%s) natH=%s %s" % (o.get("trigger"), o.get("natH"), " ".join(ow)))
        print("  FAIL %-36s natH=%s %s" % (r["id"], r.get("natH"), " | ".join(why)))
    regressed = False
    if args.compare:
        regressed = compare_runs(args.compare, args.out) != 0
    return 1 if (bad or regressed) else 0


if __name__ == "__main__":
    sys.exit(main())
