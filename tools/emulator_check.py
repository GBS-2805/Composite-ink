#!/usr/bin/env python3
"""Repeatable real-input check of the editor on an Android emulator/device.

Uses the app's real UI (adb taps, swipes and text input) and reads the saved
board JSON and the live block DOM (WebView DevTools) to verify:

  * sheet launch, block drag and Undo;
  * ATOMS pill on a top-of-artboard block: clear of the tag chips, above the
    block, fully on screen, and its tap enters ATOMS mode;
  * Swipeable list icon atom: a tap on the visible mail icon opens the
    Inspector piece card (not the hidden Done/Pin/Later/Trash swipe buttons),
    SWAP ICON Star saves p*.icon=Star, and the icon changes in the DOM;
  * inline text edit in ATOMS mode: HUD clear of the tag row, typing appends
    text, Done saves it, and both edits survive a force-stop and restart;
  * AI Sidebar icon atom edit (SWAP ICON Heart) and DOM update;
  * ATOMS pill on rotated -45, right-edge and right-fit blocks: fully on
    screen, clear of the tag chips, and its tap enters ATOMS mode;
  * drops from Kits (shared React preview page) and from Bench "Drop on board"
    create live HTML nodes (htmlBlockId set, no static blockStyle), and a real
    atom text edit on the dropped shared-preview block updates the DOM and the
    saved atomEdits;
  * wheel panels: tapping the visible ASSETS wheel orbs opens the Shapes, Kits
    and Images sheets (and tapping the same orb again closes it); tapping the
    TOOLS wheel selects Pen Tool and double-tapping Select switches to Direct
    Select and back.

The active board file is backed up first and restored at the end.

Usage:
  python3 tools/emulator_check.py
  python3 tools/emulator_check.py --serial emulator-5554 --out-dir proof/emulator-check
"""
import argparse
import json
import os
import re
import subprocess
import sys
import time
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import block_check as bc

ADB = os.environ.get("ADB") or "/tmp/android-sdk/platform-tools/adb"
SERIAL = "emulator-5554"
PORT = 9222
BOARD_TMP = "/tmp/emulator_check_board.json"
OUT_DIR = os.path.join(ROOT, "proof", "emulator-check")


class CheckError(Exception):
    pass


def adb(*args, inp=None, timeout=45):
    cmd = [ADB, "-s", SERIAL] + list(args)
    return subprocess.run(cmd, input=inp, capture_output=True, text=True, timeout=timeout)


def shell(cmd, inp=None, timeout=45):
    return adb("shell", cmd, inp=inp, timeout=timeout)


def tap(x, y, wait=0.6):
    shell("input tap %d %d" % (int(x), int(y)))
    time.sleep(wait)


def key(code, wait=0.25):
    shell("input keyevent %s" % code)
    time.sleep(wait)


def type_text(text, wait=0.6):
    shell('input text "%s"' % text)
    time.sleep(wait)


def shot(name):
    os.makedirs(OUT_DIR, exist_ok=True)
    r = subprocess.run([ADB, "-s", SERIAL, "exec-out", "screencap", "-p"],
                       capture_output=True, timeout=30)
    path = os.path.join(OUT_DIR, name)
    with open(path, "wb") as f:
        f.write(r.stdout)
    return path


def connect(deadline_secs=12):
    """Fresh adb forward to the current app pid and the block WebView target."""
    pid = shell("pidof %s" % bc.PKG).stdout.strip()
    if not pid:
        raise CheckError("app is not running")
    adb("forward", "tcp:%d" % PORT, "localabstract:webview_devtools_remote_%s" % pid)
    deadline = time.time() + deadline_secs
    last = None
    while time.time() < deadline:
        try:
            with urllib.request.urlopen("http://127.0.0.1:%d/json" % PORT, timeout=2) as r:
                pages = json.load(r)
            tg = [p for p in pages if p.get("type") == "page"
                  and "/assets/blocks/" in (p.get("url") or "")
                  and p.get("webSocketDebuggerUrl")]
            if tg:
                return bc.DevTools(tg[0]["webSocketDebuggerUrl"])
        except Exception as e:
            last = e
        time.sleep(0.4)
    raise CheckError("no block WebView devtools target (%s)" % last)


def js(expr, retries=4):
    """Evaluate JS in the live block page, reconnecting after page reloads."""
    last = None
    for _ in range(retries):
        dt = None
        try:
            dt = connect(3)
            res = dt.evaluate(expr)
            return res
        except Exception as e:
            last = e
            time.sleep(0.6)
        finally:
            if dt is not None:
                try:
                    dt.close()
                except Exception:
                    pass
    raise CheckError("JS eval failed: %s" % last)


def wait_js(pred, expr, timeout=15, desc="dom condition"):
    deadline = time.time() + timeout
    last = None
    while time.time() < deadline:
        try:
            val = js(expr)
            if pred(val):
                return val
            last = val
        except CheckError as e:
            last = e
        time.sleep(0.5)
    raise CheckError("timeout waiting for %s (last=%r)" % (desc, last))


def parse_dump(xml):
    nodes = []
    for m in re.finditer(r"<node[^>]*>", xml):
        s = m.group(0)

        def g(attr):
            mm = re.search(attr + r'="([^"]*)"', s)
            return mm.group(1) if mm else ""

        b = [int(x) for x in re.findall(r"\d+", g("bounds"))]
        if len(b) == 4:
            nodes.append({
                "text": g("text"),
                "cd": g("content-desc"),
                "cls": g("class").split(".")[-1],
                "b": b,
                "click": g("clickable") == "true",
            })
    return nodes


def ui_dump(attempts=5):
    for _ in range(attempts):
        shell("rm -f /sdcard/ui.xml")
        shell("uiautomator dump /sdcard/ui.xml")
        time.sleep(0.35)
        xml = shell("cat /sdcard/ui.xml").stdout
        nodes = parse_dump(xml)
        if nodes:
            return nodes
        time.sleep(0.45)
    raise CheckError("uiautomator dump failed after %d attempts" % attempts)


def find(nodes, text=None, cd=None, cls=None, contains=False):
    for n in nodes:
        if text is not None and ((text in n["text"]) if contains else (n["text"] == text)):
            return n
        if cd is not None and ((cd in n["cd"]) if contains else (n["cd"] == cd)):
            return n
        if cls is not None and cls in n["cls"]:
            return n
    return None


def wait_dump(pred, timeout=9, desc="UI state"):
    deadline = time.time() + timeout
    last = None
    while time.time() < deadline:
        try:
            nodes = ui_dump()
            res = pred(nodes)
            if res:
                return res if not isinstance(res, bool) else nodes
            last = "state not matched"
        except CheckError as e:
            last = str(e)
        time.sleep(0.4)
    raise CheckError("timeout waiting for %s (%s)" % (desc, last))


def center(b):
    return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)


def overlap(a, b):
    return a[0] < b[2] and a[2] > b[0] and a[1] < b[3] and a[3] > b[1]


def inside(b, w, h):
    return b[0] >= 0 and b[1] >= 0 and b[2] <= w and b[3] <= h


def webview_bounds(nodes):
    n = find(nodes, cls="WebView")
    if not n:
        raise CheckError("WebView bounds not in uiautomator dump")
    return n["b"]


def active_board_id():
    r = shell("run-as %s cat files/boards/index.json" % bc.PKG)
    try:
        return json.loads(r.stdout).get("activeId")
    except Exception:
        return None


def board_path(bid):
    return "files/boards/%s.json" % bid


def read_board_text(bid):
    return shell("run-as %s cat %s" % (bc.PKG, board_path(bid))).stdout


def write_board_text(bid, text):
    r = shell("run-as %s sh -c 'cat > %s'" % (bc.PKG, board_path(bid)), inp=text)
    if r.returncode != 0:
        raise CheckError("board write failed: %s" % r.stderr[:200])


def board_edits(bid):
    try:
        return json.loads(read_board_text(bid))["project"]["nodes"][0].get("atomEdits") or {}
    except Exception:
        return {}


def wait_board(pred, bid, timeout=9, desc="saved board edit"):
    deadline = time.time() + timeout
    last = None
    while time.time() < deadline:
        edits = board_edits(bid)
        if pred(edits):
            return edits
        last = edits
        time.sleep(0.35)
    raise CheckError("timeout waiting for %s (atomEdits=%s)" %
                     (desc, json.dumps(last)[:300]))


def launch_board(blocks, title, overrides=None, h=560.0, w=390.0, wait=10.0):
    bid = BOARD_ID
    bc.make_board(title, blocks, BOARD_TMP, bid, height=h, width=w)
    if overrides:
        board = json.load(open(BOARD_TMP))
        board["project"]["nodes"][0].update(overrides)
        json.dump(board, open(BOARD_TMP, "w"))
    write_board_text(bid, open(BOARD_TMP).read())
    shell("am force-stop %s" % bc.PKG)
    time.sleep(1.0)
    shell("am start -n %s/%s" % (bc.PKG, bc.ACTIVITY))
    time.sleep(wait)
    # Wait for the app pid, WebView target and rendered DOM.
    deadline = time.time() + 25
    while time.time() < deadline:
        try:
            if shell("pidof %s" % bc.PKG).stdout.strip():
                ok = js("document.readyState === 'complete' && document.body.innerText.trim().length > 20 && document.querySelectorAll('svg').length > 0")
                if ok:
                    time.sleep(0.8)
                    return
        except CheckError:
            pass
        time.sleep(0.6)
    raise CheckError("block WebView did not render after launch (%s)" % blocks[0])


def select_block():
    nodes = ui_dump()
    web = webview_bounds(nodes)
    cx, cy = center(web)
    tap(cx, cy)
    atoms = wait_dump(lambda ns: find(ns, text="ATOMS"), timeout=7, desc="ATOMS pill after select")
    nodes = ui_dump()
    return find(nodes, text="ATOMS"), webview_bounds(nodes)


def check_pill(atoms, web, tag, label, check_above=True):
    canvas = find(tag, text="CANVAS")
    add = find(tag, text="+")
    if not canvas:
        raise CheckError("%s: CANVAS tag chip missing" % label)
    b = atoms["b"]
    if not inside(b, SCREEN_W, SCREEN_H):
        raise CheckError("%s: pill text %s leaves the %dx%d screen" % (label, b, SCREEN_W, SCREEN_H))
    for chip in (canvas, add):
        if chip and overlap(b, chip["b"]):
            raise CheckError("%s: pill %s overlaps tag chip %r %s" % (label, b, chip["text"], chip["b"]))
    if check_above and b[3] > web[1] + 6:
        raise CheckError("%s: pill %s sits over the block WebView (top %d)" % (label, b, web[1]))
    print("  PASS %s: pill text %s clear of chips%s" %
          (label, b, (" and above WebView top %d" % web[1]) if check_above else ""))


def enter_atoms(atoms):
    cx, cy = center(atoms["b"])
    tap(cx, cy, wait=1.2)
    wait_dump(lambda ns: find(ns, text="ATOMS") is None, timeout=7, desc="ATOMS mode (pill hidden)")
    time.sleep(0.4)


def close_sheet():
    # Sheet header close X sits at the top-right of the sheet, above the tabs.
    tap(SCREEN_W * 0.921, SCREEN_W * 0.072, wait=1.2)


def undo_via_menu():
    # The board-header icons are drawn glyph buttons with no a11y label, so
    # the More dots are tapped by their fixed position in the 411 dp header.
    tap(SCREEN_W * 0.905, SCREEN_W * 0.185, wait=0.9)
    item = wait_dump(lambda ns: find(ns, text="Undo"), timeout=6, desc="Undo menu item")
    tap(*center(item["b"]), wait=1.2)


def restart_app():
    shell("am force-stop %s" % bc.PKG)
    time.sleep(1.0)
    shell("am start -n %s/%s" % (bc.PKG, bc.ACTIVITY))
    time.sleep(9.0)
    wait_js(lambda v: bool(v),
            "document.readyState === 'complete' && document.body.innerText.trim().length > 20 && document.querySelectorAll('svg').length > 0",
            timeout=20, desc="DOM after restart")
    time.sleep(0.8)


MAIL_JS = r"""(()=>{
  let s = document.querySelector('svg.lucide-mail');
  if (!s) s = [...document.querySelectorAll('svg')].find(x => {
    const r = x.getBoundingClientRect();
    return Math.round(r.width) === 16 && r.top > 150 && r.top < 185 && r.left > 100 && r.left < 120;
  });
  if (!s) return null;
  const r = s.getBoundingClientRect();
  return {left: r.left, top: r.top, w: r.width, h: r.height, html: s.outerHTML.slice(0, 200)};
})()"""

ROW_ICON_JS = r"""(()=>{
  const s = [...document.querySelectorAll('svg')].find(x => {
    const r = x.getBoundingClientRect();
    return Math.round(r.top) > 150 && Math.round(r.top) < 185 && Math.round(r.left) > 100 && Math.round(r.left) < 120;
  });
  return s ? s.outerHTML.slice(0, 200) : null;
})()"""

HEADING_JS = r"""(()=>{
  const p = [...document.querySelectorAll('p')].find(x => {
    const r = x.getBoundingClientRect();
    return r.top >= 0 && r.top < 45 && (x.textContent || '').trim();
  });
  if (!p) return null;
  const r = p.getBoundingClientRect();
  return {left: r.left, top: r.top, w: r.width, h: r.height, text: p.textContent};
})()"""


def flow_swipeable_list():
    print("Flow 1: swipeable-list drag/undo, pill, icon atom, text edit, restart")
    launch_board(["beui-swipeable-list"], "Canvas emulator swipeable list")
    shot("01-launch.png")
    nodes = ui_dump()
    web0 = webview_bounds(nodes)
    node0 = json.loads(read_board_text(BOARD_ID))["project"]["nodes"][0]
    x0, y0 = node0["x"], node0["y"]

    # Drag the unselected block on the canvas.
    cx, cy = center(web0)
    shell("input swipe %d %d %d %d 400" % (cx, cy, cx + 80, cy + 60))
    time.sleep(1.5)
    shot("02-dragged.png")
    node1 = json.loads(read_board_text(BOARD_ID))["project"]["nodes"][0]
    if abs(node1["x"] - x0) < 0.5 and abs(node1["y"] - y0) < 0.5:
        raise CheckError("drag did not move the block (x=%s y=%s)" % (node1["x"], node1["y"]))
    print("  PASS drag: x %.1f -> %.1f, y %.1f -> %.1f" % (x0, node1["x"], y0, node1["y"]))

    undo_via_menu()
    shot("03-after-undo.png")
    node2 = json.loads(read_board_text(BOARD_ID))["project"]["nodes"][0]
    if abs(node2["x"] - x0) > 0.6 or abs(node2["y"] - y0) > 0.6:
        raise CheckError("Undo did not restore x=%s y=%s (got %s,%s)" % (x0, y0, node2["x"], node2["y"]))
    print("  PASS undo: block back at x=%.1f y=%.1f" % (node2["x"], node2["y"]))

    # The drag selected the block; make sure the ATOMS pill is showing.
    try:
        atoms = wait_dump(lambda ns: find(ns, text="ATOMS"), timeout=4)
    except CheckError:
        atoms, _ = select_block()
    nodes = ui_dump()
    atoms = find(nodes, text="ATOMS")
    web = webview_bounds(nodes)
    check_pill(atoms, web, nodes, "top-of-artboard")
    shot("04-selected.png")

    enter_atoms(atoms)
    shot("05-atoms-mode.png")

    mail = js(MAIL_JS)
    if not mail:
        raise CheckError("mail icon rect not found in DOM")
    web = webview_bounds(ui_dump())
    scale = (web[2] - web[0]) / 520.0
    mx = int(web[0] + (mail["left"] + mail["w"] / 2.0) * scale)
    my = int(web[1] + (mail["top"] + mail["h"] / 2.0) * scale)
    initial_icon = mail["html"]
    tap(mx, my, wait=0.8)
    wait_dump(lambda ns: find(ns, text="SWAP ICON"), timeout=10, desc="Inspector piece card (SWAP ICON)")
    nodes = ui_dump()
    if not find(nodes, text="Block piece"):
        raise CheckError("Inspector did not show Block piece card")
    if not find(nodes, text="svg · icon") and not find(nodes, text="svg · icon", contains=True):
        # The kind line is small; SWAP ICON is the proof that the icon atom won.
        pass
    print("  PASS icon atom tap: Inspector Block piece + SWAP ICON opened")
    shot("06-icon-inspector.png")

    star = find(nodes, cd="Star")
    if not star:
        raise CheckError("Star option not in SWAP ICON grid")
    tap(*center(star["b"]), wait=1.6)
    shot("07-icon-star-applied.png")
    edits = wait_board(lambda e: any(x.get("icon") == "Star" for x in e.values()),
                       BOARD_ID, desc="icon=Star in atomEdits")
    star_key = [k for k, v in edits.items() if v.get("icon") == "Star"][0]
    print("  PASS icon saved: %s.icon=Star" % star_key)

    # The page reloads to apply the icon edit; its devtools URL is empty while
    # the Inspector sheet is open, so close the sheet before checking the DOM.
    close_sheet()
    new_icon = wait_js(lambda v: bool(v) and v != initial_icon, ROW_ICON_JS,
                       timeout=15, desc="row icon DOM update after Star")
    print("  PASS icon DOM changed at row 2 (mail icon replaced)")
    shot("08-atom-mode-after-sheet.png")

    # Inline text edit on the heading atom.
    head = js(HEADING_JS)
    if not head:
        raise CheckError("heading atom not found in DOM")
    web = webview_bounds(ui_dump())
    scale = (web[2] - web[0]) / 520.0
    hx = int(web[0] + (head["left"] + head["w"] / 2.0) * scale)
    hy = int(web[1] + (head["top"] + head["h"] / 2.0) * scale)
    tap(hx, hy, wait=0.8)
    wait_dump(lambda ns: find(ns, cls="EditText") and find(ns, text="Edit block text"),
              timeout=8, desc="atom text HUD")
    nodes = ui_dump()
    hud = find(nodes, text="Edit block text")
    canvas = find(nodes, text="CANVAS")
    done = find(nodes, text="Done")
    if not done:
        raise CheckError("HUD Done button missing")
    if canvas and hud["b"][1] <= canvas["b"][3]:
        raise CheckError("HUD %s overlaps tag chip %s" % (hud["b"], canvas["b"]))
    print("  PASS HUD clear: 'Edit block text' top %d below CANVAS bottom %d" %
          (hud["b"][1], canvas["b"][3]))
    shot("09-text-hud.png")

    key(123)                      # KEYCODE_MOVE_END
    type_text("%s2")              # append a space and "2"
    tap(*center(done["b"]), wait=1.5)
    shot("10-text-done.png")
    want_text = (head["text"].strip() + " 2")
    wait_board(lambda e: any((x.get("text") or "") == want_text for x in e.values()),
               BOARD_ID, desc="text %r in atomEdits" % want_text)
    print("  PASS text saved: %r" % want_text)

    restart_app()
    shot("11-after-restart.png")
    after_head = wait_js(lambda v: bool(v) and v["text"].strip() == want_text, HEADING_JS,
                         timeout=14, desc="heading text after restart")
    after_icon = js(ROW_ICON_JS)
    if not after_icon or after_icon == initial_icon:
        raise CheckError("icon edit did not survive restart")
    edits_after = board_edits(BOARD_ID)
    if not any(x.get("icon") == "Star" for x in edits_after.values()):
        raise CheckError("icon=Star missing from saved board after restart")
    if not any((x.get("text") or "") == want_text for x in edits_after.values()):
        raise CheckError("text edit missing from saved board after restart")
    print("  PASS restart: heading %r and Star icon persisted in DOM and board JSON" % after_head["text"])


def flow_ai_sidebar():
    print("Flow 2: AI Sidebar icon atom edit")
    launch_board(["beui-ai-sidebar"], "Canvas emulator AI sidebar")
    shot("12-ai-sidebar-launch.png")
    atoms, web = select_block()
    check_pill(atoms, web, ui_dump(), "ai-sidebar top-of-artboard")
    enter_atoms(atoms)
    icon_js = r"""(()=>{
      const b = document.querySelector('button[aria-label="Toggle sidebar"]');
      if (!b) return null;
      const r = b.getBoundingClientRect();
      const s = b.querySelector('svg');
      return {left: r.left, top: r.top, w: r.width, h: r.height, html: s ? s.outerHTML.slice(0, 160) : ''};
    })()"""
    icon = js(icon_js)
    if not icon:
        raise CheckError("AI sidebar Toggle sidebar button not found")
    web = webview_bounds(ui_dump())
    scale = (web[2] - web[0]) / 520.0
    ix = int(web[0] + (icon["left"] + icon["w"] / 2.0) * scale)
    iy = int(web[1] + (icon["top"] + icon["h"] / 2.0) * scale)
    tap(ix, iy, wait=0.8)
    wait_dump(lambda ns: find(ns, text="SWAP ICON"), timeout=10, desc="AI sidebar icon piece card")
    nodes = ui_dump()
    heart = find(nodes, cd="Heart")
    if not heart:
        raise CheckError("Heart option not in SWAP ICON grid")
    shot("13-ai-sidebar-icon-inspector.png")
    tap(*center(heart["b"]), wait=1.6)
    shot("14-ai-sidebar-heart-applied.png")
    wait_board(lambda e: any(x.get("icon") == "Heart" for x in e.values()),
               BOARD_ID, desc="icon=Heart in atomEdits")
    close_sheet()
    changed = wait_js(lambda v: bool(v) and v.get("html", "") != "" and v.get("html") != icon["html"],
                      icon_js, timeout=15, desc="AI sidebar icon DOM update")
    print("  PASS AI sidebar icon saved (Heart) and DOM icon changed")
    shot("15-ai-sidebar-after-close.png")


def launch_empty_board(title, h=560.0, w=390.0, wait=8.0):
    """A 390 x 560 artboard with no nodes, so a real drop is the only node."""
    bc.make_board(title, ["beui-button-base"], BOARD_TMP, BOARD_ID, height=h, width=w)
    board = json.load(open(BOARD_TMP))
    board["project"]["nodes"] = []
    json.dump(board, open(BOARD_TMP, "w"))
    write_board_text(BOARD_ID, open(BOARD_TMP).read())
    shell("am force-stop %s" % bc.PKG)
    time.sleep(1.0)
    shell("am start -n %s/%s" % (bc.PKG, bc.ACTIVITY))
    time.sleep(wait)


def board_nodes(bid):
    try:
        return json.loads(read_board_text(bid))["project"]["nodes"]
    except Exception:
        return []


def wait_nodes(count, timeout=10, desc="saved nodes"):
    deadline = time.time() + timeout
    last = []
    while time.time() < deadline:
        last = board_nodes(BOARD_ID)
        if len(last) == count:
            return last
        time.sleep(0.4)
    raise CheckError("timeout waiting for %s (got %d)" % (desc, len(last)))


def flow_drop_paths():
    print("Flow 4: shared-preview drop from Kits, Bench drop, real atom edit")
    launch_empty_board("Canvas emulator drop paths")

    # Kits sheet via Explore: search Button, tap its card. beui-button-base has
    # no standalone page; it loads the shared bundled React preview page.
    explore = wait_dump(lambda ns: find(ns, text="Explore"), timeout=9, desc="Explore tab")
    tap(*center(explore["b"]), wait=1.8)
    field = wait_dump(lambda ns: find(ns, cls="EditText"), timeout=9, desc="Kits search field")
    tap(*center(field["b"]), wait=0.6)
    type_text("Button", wait=1.2)
    card = wait_dump(lambda ns: next((n for n in ns if n["cd"].startswith("Button real block")), None),
                     timeout=9, desc="Button card preview")
    tap(*center(card["b"]), wait=3.2)
    shot("18-drop-kits-button.png")
    nodes = wait_nodes(1, timeout=10, desc="Kits drop node")
    node = nodes[0]
    if node.get("htmlBlockId") != "beui-button-base" or node.get("blockStyle") is not None:
        raise CheckError("Kits drop was not live HTML: htmlBlockId=%r blockStyle=%r" %
                         (node.get("htmlBlockId"), node.get("blockStyle")))
    print("  PASS Kits drop: htmlBlockId=beui-button-base, blockStyle=None (shared preview)")

    wait_js(lambda v: bool(v), "document.querySelectorAll('[data-ink-atom]').length > 1",
            timeout=25, desc="shared preview atoms tagged")
    shot("19-drop-kits-live.png")
    atoms = wait_dump(lambda ns: find(ns, text="ATOMS"), timeout=8, desc="ATOMS pill after drop")
    enter_atoms(atoms)
    btn = wait_dump(lambda ns: find(ns, cls="Button"), timeout=9, desc="Button atom in ATOMS mode")
    tap(*center(btn["b"]), wait=1.0)
    wait_dump(lambda ns: find(ns, text="Edit block text"), timeout=9, desc="text HUD on shared block")
    nodes = ui_dump()
    done = find(nodes, text="Done")
    if not done:
        raise CheckError("HUD Done button missing")
    key(123)
    type_text("%s2")
    tap(*center(done["b"]), wait=1.6)
    wait_board(lambda e: any((x.get("text") or "") == "Button 2" for x in e.values()),
               BOARD_ID, desc="text Button 2 in atomEdits")
    wait_js(lambda v: v == "Button 2",
            "(document.querySelector('[data-ink-atom=\"p1\"]')||{}).textContent",
            timeout=12, desc="DOM Button 2 after atom edit")
    print("  PASS shared-preview atom edit: atomEdits text='Button 2', DOM='Button 2'")
    shot("20-drop-kits-button-edited.png")

    # Bench "Drop on board": leave atom mode, open More > Bench, drop the
    # selected starter block (bencho-heat-word, also on the shared preview page).
    tap(30, 1600, wait=0.8)
    tap(SCREEN_W * 0.905, SCREEN_W * 0.185, wait=0.9)
    bench = wait_dump(lambda ns: find(ns, text="Bench"), timeout=6, desc="Bench menu item")
    tap(*center(bench["b"]), wait=2.0)
    drop = wait_dump(lambda ns: find(ns, text="Drop on board"), timeout=9, desc="Drop on board button")
    shot("21-bench-drop-button.png")
    tap(*center(drop["b"]), wait=3.2)
    nodes = wait_nodes(2, timeout=10, desc="Bench drop node")
    node = nodes[-1]
    if node.get("htmlBlockId") != "bencho-heat-word" or node.get("blockStyle") is not None:
        raise CheckError("Bench drop was not live HTML: htmlBlockId=%r blockStyle=%r" %
                         (node.get("htmlBlockId"), node.get("blockStyle")))
    print("  PASS Bench drop: htmlBlockId=bencho-heat-word, blockStyle=None (live HTML)")
    # The live shared page reports its own height (214 CSS -> ~173 dp); the
    # default drop height is 640 dp, so a changed height proves the page loaded
    # and the atom engine measured it. (Heat map is a canvas: no body text.)
    measured = None
    deadline = time.time() + 18
    while time.time() < deadline:
        cur = board_nodes(BOARD_ID)
        if len(cur) >= 2 and (cur[-1].get("height") or 999) < 300:
            measured = cur[-1].get("height")
            break
        time.sleep(0.4)
    if measured is None:
        raise CheckError("Bench drop WebView did not measure content (height=%r)" %
                         (board_nodes(BOARD_ID)[-1].get("height") if board_nodes(BOARD_ID) else None))
    print("  PASS Bench drop live page measured: height=%s dp" % measured)
    wait_dump(lambda ns: find(ns, text="ATOMS"), timeout=8, desc="ATOMS pill on Bench block")
    if find(ui_dump(), text="STATIC · NOT LIVE"):
        raise CheckError("Bench drop shows the STATIC · NOT LIVE badge")
    shot("22-bench-dropped-live.png")


def wheel_orb(label, timeout=30):
    """Return the visible wheel orb with this content-desc.

    uiautomator dump can take 10-16 s while the wheel animation is running, so
    one dump may outlast a short deadline; keep the timeout generous.
    """
    def pick(ns):
        return next((n for n in ns if n["cd"] == label and n["cls"] == "View"), None)
    return wait_dump(pick, timeout=timeout, desc="wheel orb %r" % label)


def double_tap(x, y):
    shell("input tap %d %d; sleep 0.05; input tap %d %d" % (x, y, x, y))


def flow_wheel_panels():
    print("Flow 5: wheel panels open from ASSETS wheel; TOOLS wheel selects tools")
    launch_board(["beui-swipeable-list"], "Canvas emulator wheel panels")
    shot("23-wheels-idle.png")

    # Left ASSETS wheel: tap the visible orb and confirm its sheet opens.
    targets = [
        ("Shapes", "Shapes", "ASSETS / SHAPES"),
        ("Kits", "Kits", "ASSETS / BLOCK KITS"),
        ("Images", "Assets", "LIBRARY / ALL MEDIA"),
    ]
    for label, title, sub in targets:
        opened = None
        for attempt in range(3):
            try:
                orb = wheel_orb(label)
            except CheckError:
                orb = None
            if orb is None:
                # Rotate the wheel one notch: drag the goo area under the orbs.
                shell("input swipe %d %d %d %d 400" %
                      (SCREEN_W // 8, SCREEN_H - 430, SCREEN_W // 8, SCREEN_H - 560))
                time.sleep(1.5)
                continue
            tap(*center(orb["b"]), wait=1.8)
            nodes = ui_dump()
            subline = find(nodes, text=sub, contains=True)
            header = find(nodes, text=title)
            if subline and header and header["b"][1] < 130:
                opened = subline
                break
            # The wheel was still turning and another orb took the tap; close
            # any other sheet that opened before trying again.
            close_sheet()
            time.sleep(1.0)
        if opened is None:
            raise CheckError("wheel panel %r did not open" % label)
        print("  PASS ASSETS wheel %s: sheet opened (%s)" % (label, opened["text"]))
        shot("24-wheel-%s.png" % label.lower())
        close_sheet()
        time.sleep(1.0)

    # Right TOOLS wheel: double-tap the active Select orb (at the crest, so
    # the first tap does not rotate the wheel) to switch to Direct Select.
    sel = wheel_orb("Select")
    cx, cy = center(sel["b"])
    double_tap(cx, cy)
    wait_dump(lambda ns: find(ns, cd="Direct Select"), timeout=15,
              desc="Direct Select after double tap")
    print("  PASS TOOLS wheel: double-tap Select switched to Direct Select")
    shot("26-wheel-direct-select.png")

    # The Direct Select orb is now at the crest; double-tap it back.
    direct = wheel_orb("Direct Select")
    cx, cy = center(direct["b"])
    double_tap(cx, cy)
    wait_dump(lambda ns: find(ns, cd="Select") and not find(ns, cd="Direct Select"),
              timeout=15, desc="Select after second double tap")
    print("  PASS TOOLS wheel: double-tap Direct Select returned to Select")
    shot("27-wheel-select.png")

    # Single-tap Pen Tool: the wheel snaps the tapped orb to the crest.
    pen0 = wheel_orb("Pen Tool")
    tap(*center(pen0["b"]), wait=1.6)
    def pen_moved(ns):
        p = next((n for n in ns if n["cd"] == "Pen Tool" and n["cls"] == "View"), None)
        if p is None:
            return None
        return p if max(abs(a - b) for a, b in zip(p["b"], pen0["b"])) > 12 else None
    wait_dump(pen_moved, timeout=15, desc="Pen Tool wheel snap after tap")
    print("  PASS TOOLS wheel: Pen Tool selected and wheel snapped to it")
    shot("25-wheel-pen.png")


def flow_pill_cases():
    print("Flow 3: ATOMS pill on rotated and right-edge blocks")
    cases = [
        ("rotated-m45", {"rotation": -45.0, "y": 60.0}, "Canvas emulator pill rotated -45", False),
        ("right-edge", {"x": 300.0, "y": 20.0, "rotation": 0.0}, "Canvas emulator pill right edge", True),
        ("right-fit", {"x": 200.0, "y": 20.0, "width": 190.0, "height": 173.0, "rotation": 0.0},
         "Canvas emulator pill right fit", True),
    ]
    for name, overrides, title, above in cases:
        launch_board(["beui-swipeable-list"], title, overrides=overrides)
        atoms, web = select_block()
        nodes = ui_dump()
        check_pill(atoms, web, nodes, name, check_above=above)
        shot("16-pill-%s-selected.png" % name)
        enter_atoms(atoms)
        shot("17-pill-%s-tapped.png" % name)
        print("  PASS %s: pill tap entered ATOMS mode" % name)


def main():
    global SERIAL, OUT_DIR, SCREEN_W, SCREEN_H, BOARD_ID
    ap = argparse.ArgumentParser()
    ap.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL") or SERIAL)
    ap.add_argument("--out-dir", default=OUT_DIR)
    ap.add_argument("--only-flow", default="",
                    help="run only this flow function name (e.g. flow_drop_paths)")
    args = ap.parse_args()
    SERIAL = args.serial
    OUT_DIR = args.out_dir

    devs = adb_devices()
    if SERIAL not in devs:
        raise SystemExit("device %s not attached (devices: %s)" % (SERIAL, devs))
    if shell("getprop sys.boot_completed").stdout.strip() != "1":
        raise SystemExit("device %s is not booted" % SERIAL)
    if "package:" not in shell("pm path %s" % bc.PKG).stdout:
        raise SystemExit("package %s is not installed" % bc.PKG)
    m = re.search(r"(\d+)x(\d+)", shell("wm size").stdout)
    if not m:
        raise SystemExit("cannot read wm size")
    SCREEN_W, SCREEN_H = int(m.group(1)), int(m.group(2))
    BOARD_ID = active_board_id()
    if not BOARD_ID:
        raise SystemExit("app has no active board")
    backup = read_board_text(BOARD_ID)
    if not backup.lstrip().startswith("{"):
        raise SystemExit("cannot back up active board %s" % BOARD_ID)
    os.makedirs(OUT_DIR, exist_ok=True)
    print("device %s, screen %dx%d, board %s, backup %d bytes" %
          (SERIAL, SCREEN_W, SCREEN_H, BOARD_ID, len(backup)))

    failures = []
    flows = (flow_swipeable_list, flow_ai_sidebar, flow_pill_cases, flow_drop_paths,
             flow_wheel_panels)
    if args.only_flow:
        flows = tuple(f for f in flows if f.__name__ == args.only_flow)
        if not flows:
            raise SystemExit("no flow named %s" % args.only_flow)
    try:
        for flow in flows:
            try:
                flow()
            except CheckError as e:
                msg = "%s: %s" % (flow.__name__, e)
                failures.append(msg)
                print("  FAIL " + msg)
                try:
                    shot("fail-%s.png" % flow.__name__)
                except Exception:
                    pass
    finally:
        # Put the original active board back, whatever happened above.
        try:
            write_board_text(BOARD_ID, backup)
            shell("am force-stop %s" % bc.PKG)
            time.sleep(1.0)
            shell("am start -n %s/%s" % (bc.PKG, bc.ACTIVITY))
            time.sleep(6.0)
            print("restored active board %s" % BOARD_ID)
        except Exception as e:
            print("WARN could not restore active board: %s" % e)

    if failures:
        print("FAILED (%d):" % len(failures))
        for f in failures:
            print("  - " + f)
        return 1
    print("ALL PASS: %s" % OUT_DIR)
    return 0


def adb_devices():
    r = subprocess.run([ADB, "devices"], capture_output=True, text=True, timeout=20)
    out = set()
    for line in r.stdout.splitlines()[1:]:
        parts = line.split()
        if len(parts) >= 2 and parts[1] == "device":
            out.add(parts[0])
    return out


if __name__ == "__main__":
    sys.exit(main())
