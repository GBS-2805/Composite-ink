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


def load_catalogue():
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
    return pages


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
    var p = el && el.parentElement;
    while (p && p !== document.body && p !== document.documentElement) {
      if (axis === 'y' && p.scrollHeight > p.clientHeight + 3) return true;
      if (axis === 'x' && p.scrollWidth > p.clientWidth + 3) return true;
      p = p.parentElement;
    }
    return false;
  }
  var clipped = [], clippedText = [], scrollOff = 0;
  function clippedByOwnBox(el, axis){
    /* A block may clip its own decorative overflow (arc wheel, carousel)
       with overflow-hidden inside its box; that is design, not lost text. */
    var p = el && el.parentElement;
    while (p && p !== document.body && p !== document.documentElement) {
      var cs = getComputedStyle(p);
      var ov = axis === 'y' ? (cs.overflowY + ' ' + cs.overflow) : (cs.overflowX + ' ' + cs.overflow);
      if (/hidden|clip|auto|scroll/.test(ov)) {
        var r = p.getBoundingClientRect();
        if (r.left >= -2 && r.top >= -2 && r.right <= W + 2 && r.bottom <= H + 2) return true;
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
      var canY = a.scrollHeight > a.clientHeight + 2;
      var canX = a.scrollWidth > a.clientWidth + 2;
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
    var n = node;
    while (n && n !== document.body) {
      if (n.matches && (n.matches(MODAL) || (/\bfixed\b/.test(n.className || '') && /\binset-0\b/.test(n.className || '')))) return n;
      n = n.parentElement;
    }
    return null;
  }
  function pointerNone(el){
    var n = el;
    while (n && n !== document.body) {
      if (getComputedStyle(n).pointerEvents === 'none') return true;
      n = n.parentElement;
    }
    return false;
  }
  var ctrls = [], failing = [], behind = [], ownclip = [], nControls = 0, nDisabled = 0, nScrolled = 0, nPassive = 0;
  Array.prototype.forEach.call(document.querySelectorAll(SEL), function(el){
    var cs = getComputedStyle(el);
    var r = el.getBoundingClientRect();
    if (cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity) === 0) return;
    if (r.width < 6 || r.height < 6) return;
    if (el.disabled || el.getAttribute('aria-disabled') === 'true') { nDisabled++; return; }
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
    if (cx < 0 || cy < 0 || cx >= W || cy >= H) reason = 'OFFBOX';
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
    return 0 if not (nf - of) else 1


def probe_block(dt: DevTools, block: dict, engine: str, settle_timeout=3.0):
    res = {"id": block["id"], "url": block["url"]}
    t0 = time.time()
    try:
        # Every block starts from the same 520 x 325 layout viewport.
        try:
            dt.call("Emulation.setDeviceMetricsOverride", {
                "width": 520, "height": 325, "deviceScaleFactor": 1,
                "mobile": False,
            })
        except Exception:
            pass
        dt.call("Page.navigate", {"url": block["url"]})
        # Wait for the new document.
        for _ in range(80):
            try:
                st = dt.evaluate(
                    "JSON.stringify({rs:document.readyState, href:location.href})", timeout=5)
                if st:
                    d = json.loads(st)
                    if d["rs"] == "complete" and d["href"].endswith(block["url"].split("/")[-1]):
                        break
            except Exception:
                pass
            time.sleep(0.1)
        else:
            res["error"] = "page did not load"
            return res
        time.sleep(0.15)
        dt.evaluate(engine, timeout=10)
        # Wait for blockAtoms.js (the engine loads it from appassets).
        loaded = False
        for _ in range(60):
            v = dt.evaluate("!!(window.InkBlockAtoms && window.__inkEngineSetConfig)")
            if v:
                loaded = True
                break
            time.sleep(0.1)
        if not loaded:
            res["error"] = "engine did not boot"
            return res
        dt.evaluate("window.__inkEngineSetConfig && window.__inkEngineSetConfig('{\"nodeId\":\"x\",\"pieceIds\":{},\"atomEdits\":{},\"colorVars\":{},\"iconPaths\":{}}')")
        # Size the page layout viewport to max(325, natH) (the WebView's own
        # size inside the node) and repeat until the height settles.
        last_nat = None
        stable = 0
        report = None
        t_loop = time.time()
        deadline = t_loop + settle_timeout
        settled = False
        set_h = 325
        while time.time() < deadline:
            raw = dt.evaluate("(function(){window.__inkEngineCollect&&window.__inkEngineCollect();return JSON.stringify({rep:window.__inkReport||null, ih:innerHeight, iw:innerWidth});})()")
            d = json.loads(raw)
            if not d.get("rep"):
                time.sleep(0.1)
                continue
            report = json.loads(d["rep"])
            nat = report.get("natH") or 0
            h = max(1, int(round(nat)))
            # Layout viewport stays at least 325 (vh-based block code); the
            # visible box clips it to natH.
            vh = max(325, h)
            if vh != set_h:
                dt.call("Emulation.setDeviceMetricsOverride", {
                    "width": 520, "height": vh, "deviceScaleFactor": 1,
                    "mobile": False,
                })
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
            if stable >= 2 and (time.time() - t_loop) >= 0.7:
                settled = True
                break
            time.sleep(0.1)
        # Demo pages autoplay (delete button, combobox, morphing modal ...), so
        # a page can keep changing: record that as info and take a bounded
        # snapshot instead of waiting for a stillness the page never reaches.
        if not settled:
            res["moving"] = True
        # Final size sync, then check; a transient animation frame that clips
        # or covers a control is retried twice so only persistent faults count.
        last_c = None
        clean = False
        for attempt in range(3):
            dt.evaluate("window.__inkEngineCollect && window.__inkEngineCollect()")
            time.sleep(0.1)
            raw = dt.evaluate("JSON.stringify({rep:window.__inkReport||null, ih:innerHeight, iw:innerWidth})")
            d = json.loads(raw)
            if d.get("rep"):
                report = json.loads(d["rep"])
                h = max(1, int(round(report.get("natH") or 1)))
                vh = max(325, h)
                if vh != set_h:
                    dt.call("Emulation.setDeviceMetricsOverride", {
                        "width": 520, "height": vh, "deviceScaleFactor": 1,
                        "mobile": False,
                    })
                    set_h = vh
                    time.sleep(0.12)
                    dt.evaluate("window.__inkEngineCollect && window.__inkEngineCollect()")
                    time.sleep(0.08)
            dt.evaluate("window.__inkEngineCollect && window.__inkEngineCollect()")
            check = dt.evaluate(CHECK_JS, timeout=15)
            if not check:
                res["error"] = "check script returned nothing"
                return res
            c = json.loads(check)
            last_c = c
            if not c.get("clipped") and not c.get("failing") and not c.get("err"):
                clean = True
                break
            time.sleep(0.25)
        c = last_c
        res.update(c)
        res["settled"] = settled
        res["attempts"] = attempt + 1
        res["nat_engine"] = report.get("natH") if report else None
        res["ok"] = clean
        if c.get("err"):
            res["error"] = c["err"]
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
    args = ap.parse_args()

    blocks = load_catalogue()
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

    all_blocks = load_catalogue()
    save_lock = __import__("threading").Lock()
    done_count = [0]
    t_start = time.time()

    def build_summary():
        ordered_now = [results[b["id"]] for b in all_blocks if b["id"] in results]
        bad_now = [x for x in ordered_now if not x.get("ok")]
        return {
            "label": args.label, "when": time.strftime("%Y-%m-%d %H:%M:%S"),
            "engine": args.engine_rev or "working-tree",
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
                        r = probe_block(dt, b, engine)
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
                    print("[%d/%d %.0fs] %-38s %s" % (
                        done_count[0], len(todo), time.time() - t_start, b["id"],
                        "ok" if r and r.get("ok") else
                        ("ERR " + str((r or {}).get("error", ""))[:70] if not r or r.get("error") else "FAIL")), flush=True)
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
    print("%s: %d blocks, %d failed, %d passed -> %s" %
          (args.label or "check", len(ordered), len(bad), len(ordered) - len(bad), args.out))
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
        print("  FAIL %-36s natH=%s %s" % (r["id"], r.get("natH"), " | ".join(why)))
    regressed = False
    if args.compare:
        regressed = compare_runs(args.compare, args.out) != 0
    return 1 if (bad or regressed) else 0


if __name__ == "__main__":
    sys.exit(main())
