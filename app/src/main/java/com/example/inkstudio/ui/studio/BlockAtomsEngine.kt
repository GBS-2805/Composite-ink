package com.example.inkstudio.ui.studio

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.inkstudio.data.BenchoSettings
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.model.AtomEdit
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.BlockContentBox
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.model.PieceClip
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Result of the web blockAtoms engine reading the live block page. */
data class BlockAtomsState(
    val natH: Float,
    val atoms: List<BlockAtom>,
    val pieceIds: Map<String, String>,
    val contentBox: BlockContentBox? = null
)

/** Receives the engine JSON from the block page on the JS bridge thread. */
class BlockAtomsBridge(
    private val onJson: (String) -> Unit,
    private val onContrastJson: (String) -> Unit = {}
) {
    @JavascriptInterface
    fun onState(json: String) {
        onJson(json)
    }

    @JavascriptInterface
    fun onContrast(json: String) {
        onContrastJson(json)
    }
}

/**
 * Web TesterOverlay: CVD simulation filters (linearRGB feColorMatrix) applied to
 * the page root, and the contrast walker that reports the worst text/background
 * pairs through InkAndroid.onContrast.
 */
private const val TESTER_CVD_JS = """
(function(){
  if (window.__inkTesterBooted) return;
  window.__inkTesterBooted = true;
  var MATS = {
    prot: '0.567 0.433 0 0 0  0.558 0.442 0 0 0  0 0.242 0.758 0 0  0 0 0 1 0',
    deut: '0.625 0.375 0 0 0  0.7 0.3 0 0 0  0 0.3 0.7 0 0  0 0 0 1 0',
    trit: '0.95 0.05 0 0 0  0 0.433 0.567 0 0  0 0.475 0.525 0 0  0 0 0 1 0',
    achro: '0.299 0.587 0.114 0 0  0.299 0.587 0.114 0 0  0.299 0.587 0.114 0 0  0 0 0 1 0'
  };
  function ensureDefs(){
    if (document.getElementById('ink-cvd-defs')) return;
    var ns='http://www.w3.org/2000/svg';
    var svg=document.createElementNS(ns,'svg');
    svg.id='ink-cvd-defs'; svg.setAttribute('width','0'); svg.setAttribute('height','0');
    svg.style.position='absolute'; svg.style.width='0'; svg.style.height='0'; svg.style.overflow='hidden';
    var defs=document.createElementNS(ns,'defs');
    Object.keys(MATS).forEach(function(k){
      var f=document.createElementNS(ns,'filter');
      f.id='ink-cvd-'+k; f.setAttribute('color-interpolation-filters','linearRGB');
      f.setAttribute('x','0'); f.setAttribute('y','0'); f.setAttribute('width','100%'); f.setAttribute('height','100%');
      var m=document.createElementNS(ns,'feColorMatrix');
      m.setAttribute('type','matrix'); m.setAttribute('values',MATS[k]);
      f.appendChild(m); defs.appendChild(f);
    });
    svg.appendChild(defs); document.documentElement.appendChild(svg);
  }
  window.__inkTesterCvd = function(mode){
    ensureDefs();
    var body=document.body;
    if (mode && mode !== 'none' && MATS[mode]) body.style.filter='url(#ink-cvd-'+mode+')';
    else body.style.filter='';
  };
  function parseColor(s){
    var m=String(s||'').match(/rgba?\(([^)]+)\)/);
    if(!m) return null;
    var p=m[1].split(/[,/\s]+/).filter(Boolean).map(Number);
    return [p[0],p[1],p[2],p.length>3?p[3]:1];
  }
  function relLum(r,g,b){
    function f(v){ v/=255; return v<=0.04045 ? v/12.92 : Math.pow((v+0.055)/1.055,2.4); }
    return 0.2126*f(r)+0.7152*f(g)+0.0722*f(b);
  }
  function ratioOf(a,b){
    var ca=parseColor(a), cb=parseColor(b);
    if(!ca||!cb) return null;
    var la=relLum(ca[0],ca[1],ca[2]), lb=relLum(cb[0],cb[1],cb[2]);
    var hi=Math.max(la,lb), lo=Math.min(la,lb);
    return (hi+0.05)/(lo+0.05);
  }
  function fmt(c){
    var p=parseColor(c); if(!p) return c;
    return '#'+p.slice(0,3).map(function(v){return Math.round(v).toString(16).padStart(2,'0');}).join('').toUpperCase();
  }
  window.__inkTesterContrast = function(){
    try{
      var pairs={};
      var els=document.querySelectorAll('body *');
      els.forEach(function(el){
        var tag=el.tagName;
        if(tag==='SCRIPT'||tag==='STYLE'||tag==='NOSCRIPT') return;
        var cs=getComputedStyle(el);
        var text=(el.textContent||'').trim();
        if(!text || cs.color==='rgba(0, 0, 0, 0)') return;
        var bg=null, hop=el;
        while(hop && hop!==document.documentElement){
          var bc=getComputedStyle(hop).backgroundColor;
          var c=parseColor(bc);
          if(c && c[3]>0.85){ bg=bc; break; }
          hop=hop.parentElement;
        }
        if(!bg) bg='rgb(22, 22, 22)';
        var r=ratioOf(cs.color,bg);
        if(r==null) return;
        var key=cs.color+'|'+bg;
        if(pairs[key]==null || r<pairs[key]) pairs[key]=r;
      });
      var out=Object.keys(pairs).map(function(key){
        var parts=key.split('|');
        return {name: fmt(parts[0])+' / '+fmt(parts[1]), ratio: pairs[key]};
      }).sort(function(a,b){return a.ratio-b.ratio;}).slice(0,4);
      if(window.InkAndroid && window.InkAndroid.onContrast) window.InkAndroid.onContrast(JSON.stringify(out));
    }catch(e){}
  };
})();
"""

fun parseBlockAtomsState(raw: String?): BlockAtomsState? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val o = JSONObject(raw)
        val arr = o.optJSONArray("atoms") ?: JSONArray()
        val atoms = ArrayList<BlockAtom>(arr.length())
        for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            atoms.add(
                BlockAtom(
                    id = a.optString("id"),
                    x = a.optDouble("x", 0.0).toFloat(),
                    y = a.optDouble("y", 0.0).toFloat(),
                    w = a.optDouble("w", 0.0).toFloat(),
                    h = a.optDouble("h", 0.0).toFloat(),
                    kind = a.optString("kind", "box"),
                    tag = a.optString("tag", ""),
                    text = a.optString("text", ""),
                    bg = a.optString("bg", ""),
                    bgAlpha = a.optDouble("bgAlpha", 1.0).toFloat(),
                    gradient = a.optBoolean("gradient", false),
                    color = a.optString("color", ""),
                    radius = a.optDouble("radius", 0.0).toFloat(),
                    stroke = a.optString("stroke", ""),
                    strokeW = a.optDouble("strokeW", 0.0).toFloat(),
                    fontSize = a.optDouble("fontSize", 0.0).toFloat(),
                    fontWeight = a.optString("fontWeight", ""),
                    fontFamily = a.optString("fontFamily", ""),
                    lineHeight = if (a.has("lineHeight")) a.optDouble("lineHeight").toFloat() else null,
                    letterSpacing = if (a.has("letterSpacing")) a.optDouble("letterSpacing").toFloat() else null,
                    opacity = a.optDouble("opacity", 1.0).toFloat(),
                    src = a.optString("src", "").takeIf { it.isNotBlank() }
                )
            )
        }
        val map = LinkedHashMap<String, String>()
        o.optJSONObject("map")?.let { m ->
            val keys = m.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = m.optString(k)
            }
        }
        val cb = o.optJSONObject("contentBox")?.let { c ->
            BlockContentBox(
                x = c.optDouble("x", 0.0).toFloat(),
                y = c.optDouble("y", 0.0).toFloat(),
                w = c.optDouble("w", 520.0).toFloat(),
                h = c.optDouble("h", 1.0).toFloat()
            ).takeIf { it.w >= 1f && it.h >= 1f }
        }
        BlockAtomsState(
            natH = o.optDouble("natH", 1.0).toFloat(),
            atoms = atoms,
            pieceIds = map,
            contentBox = cb
        )
    }.getOrNull()
}

private fun motionJson(m: com.example.inkstudio.model.PieceMotion): JSONObject {
    val o = JSONObject()
        .put("preset", m.preset)
        .put("durationMs", m.durationMs)
        .put("delayMs", m.delayMs)
        .put("loop", m.loop)
    m.spring?.let { s ->
        o.put("spring", JSONObject().put("stiffness", s.stiffness).put("damping", s.damping).put("mass", s.mass.toDouble()))
    }
    return o
}

/** JSON config for the page engine: the node's saved pieceIds and atomEdits. */
fun blockEngineConfigJson(
    nodeId: String,
    pieceIds: Map<String, String>,
    atomEdits: Map<String, AtomEdit>,
    colorVars: Map<String, String> = emptyMap(),
    iconPaths: Map<String, String> = emptyMap()
): String {
    val ids = JSONObject()
    pieceIds.forEach { (k, v) -> ids.put(k, v) }
    val edits = JSONObject()
    atomEdits.forEach { (id, e) ->
        val o = JSONObject()
        e.css?.let { css ->
            val c = JSONObject()
            css.forEach { (k, v) -> c.put(k, v) }
            o.put("css", c)
        }
        e.text?.let { o.put("text", it) }
        e.icon?.let { o.put("icon", it) }
        e.src?.let { o.put("src", it) }
        e.fp?.let { fp ->
            val f = JSONObject().put("tag", fp.tag).put("text", fp.text)
            fp.kind?.let { f.put("kind", it) }
            o.put("fp", f)
        }
        e.motion?.let { o.put("motion", motionJson(it)) }
        edits.put(id, o)
    }
    val vars = JSONObject()
    colorVars.forEach { (k, v) -> vars.put(k, v) }
    val icons = JSONObject()
    iconPaths.forEach { (k, v) -> icons.put(k, v) }
    return JSONObject().put("nodeId", nodeId).put("pieceIds", ids).put("atomEdits", edits).put("colorVars", vars).put("iconPaths", icons).toString()
}

/** Web LKLayer.tsx STRIP_CSS + BG_STRIP_CSS, and the blockAtoms engine loader. */
internal const val BLOCK_ATOMS_ENGINE_JS = """
(function(){
  if (window.__inkEngineBooted) {
    if (window.__inkEngineCollect) window.__inkEngineCollect();
    return;
  }
  window.__inkEngineBooted = true;
  var STRIP = '[data-hook="pane.window"] .rim > div:first-child{display:none!important}[data-hook="pane.window"] .rim{aspect-ratio:auto!important;border-radius:0!important;border-width:0!important;box-shadow:none!important}[data-hook="pane.window"] .rim::before,[data-hook="pane.window"] .rim::after{display:none!important}';
  var BG = 'html{color-scheme:light!important}html,body{background:transparent!important}#root > div[style*="min-height: 240px"],#root > div[style*="min-height: 280px"]{min-height:0!important}#root > div[style*="min-height: 240px"] > div,#root > div[style*="min-height: 280px"] > div{max-width:100%!important;min-width:0!important}[data-hook="pane.window"]{background:transparent!important}[data-hook="pane.window"] .rim{background:transparent!important}[data-hook="pane.window"] .rim > *{background:transparent!important}[data-hook="pane.window"] .rim [data-style]{background:transparent!important}[data-hook="pane.window"] .rim [data-ready]{background:transparent!important}';
  try {
    if (!document.getElementById('lk-strip')) {
      var st = document.createElement('style'); st.id = 'lk-strip'; st.textContent = STRIP;
      (document.head || document.documentElement).appendChild(st);
    }
    if (!document.getElementById('lk-strip-bg')) {
      var st2 = document.createElement('style'); st2.id = 'lk-strip-bg'; st2.textContent = BG;
      (document.head || document.documentElement).appendChild(st2);
      /* BG collapses the demo wrapper's min-height, so triggers move up
         without changing size. ResizeObserver only sees size changes, so a
         beUI popover mounted before this style keeps the old trigger top
         (100 -> 28). Nudge resize listeners after the new layout is in 
         effect; otherwise a popover opened after an app restart lands
         72 px too low (no WebView resize happens when the saved node
         height already matches the block). */
      document.documentElement.getBoundingClientRect();
      window.dispatchEvent(new Event('resize'));
    }
  } catch(e) {}
  var cfg = { pieceIds: {}, atomEdits: {}, colorVars: {}, iconPaths: {} };
  var timers = [];
  function applyColorVars(vars){
    try {
      var el = document.getElementById('ink-color-vars');
      if (!vars || !Object.keys(vars).length) {
        if (el && el.textContent !== '') el.textContent = '';
        return;
      }
      if (!el) { el = document.createElement('style'); el.id = 'ink-color-vars'; (document.head || document.documentElement).appendChild(el); }
      var body = '';
      Object.keys(vars).forEach(function(k){ body += k + ':' + vars[k] + ' !important;'; });
      var css = 'html,body,#root,#root > *,#root .bencho-scope,.bencho-scope{' + body + '}';
      if (el.textContent !== css) el.textContent = css;
    } catch(e) {}
  }
  function rootEl(){
    var pane = document.querySelector('[data-hook="pane.window"]');
    var rim = pane && pane.querySelector('.rim');
    return (rim && rim.lastElementChild) || pane || document.body;
  }
  /* Tailwind isolation + rounded overflow clip on one element makes the
     WebView compositor paint row content outside the clip box
     (beui-swipeable-list shows a ghost "9:41" row in the gap between rows).
     Promote only those elements to their own layer; the clip then rasterises
     per layer. will-change does not touch inline transforms that
     framer-motion animates. */
  function fixIsolatedClips(){
    try {
      var list = document.querySelectorAll('.isolate,[style*="isolation"]');
      for (var i = 0; i < list.length; i++) {
        var e = list[i];
        if (e.hasAttribute('data-ink-iso')) continue;
        var cs = window.getComputedStyle(e);
        if (!cs || cs.isolation !== 'isolate') continue;
        if (!/hidden|clip/.test(cs.overflowX) && !/hidden|clip/.test(cs.overflowY)) continue;
        if ((parseFloat(cs.borderTopLeftRadius) || 0) <= 0) continue;
        e.style.willChange = 'transform';
        e.setAttribute('data-ink-iso', '1');
      }
    } catch(e) {}
  }
  /* A block whose content is wider than the 520 px page (an SVG chart with a
     fixed min-width inside an overflow-x-auto scroller) scrolls sideways and
     cuts its right edge at rest. When the overflow is small (at most 25%)
     scale the single fixed chart child down to the scroller width so the
     whole chart is visible without a swipe. Transform (not CSS zoom) keeps
     atom rects and hit boxes in the same coordinate space. */
  function fitWide(){
    try {
      var els = document.querySelectorAll('body *');
      for (var i = 0; i < els.length; i++) {
        var e = els[i];
        if (e.getAttribute('data-ink-fit')) continue;
        var cs = window.getComputedStyle(e);
        if (!cs || !/auto|scroll/.test(cs.overflowX)) continue;
        if (cs.display === 'none' || cs.visibility === 'hidden') continue;
        var cw = e.clientWidth, sw = e.scrollWidth;
        if (cw < 16 || sw <= cw + 2) continue;
        var r = cw / sw;
        if (r < 0.75) continue;
        /* Scale only a scroller with one layout child (a fixed-width chart);
           absolute overlays and sr-only tables do not count, and a row of
           buttons/tabs (several layout children) is left scrollable. */
        var flow = [];
        for (var ci = 0; ci < e.children.length; ci++) {
          var kid = e.children[ci];
          var kcs = window.getComputedStyle(kid);
          if (!kcs || kcs.position === 'absolute' || kcs.position === 'fixed') continue;
          if (kid.className && String(kid.className).indexOf('sr-only') >= 0) continue;
          flow.push(kid);
        }
        if (flow.length !== 1) continue;
        var ch = flow[0];
        var cr = ch.getBoundingClientRect();
        if (cr.width <= cw + 2) continue;
        /* Only charts: the fixed child must hold a large SVG plot, not a
           table or a toolbar with small icons. */
        var bigSvg = false, svgs = ch.querySelectorAll('svg');
        for (var si = 0; si < svgs.length; si++) {
          var sr = svgs[si].getBoundingClientRect();
          if (sr.width >= cr.width * 0.5 && sr.height >= 40) { bigSvg = true; break; }
        }
        if (!bigSvg) continue;
        var chh = cr.height;
        if (!chh) continue;
        ch.style.transformOrigin = '0 0';
        ch.style.transform = 'scale(' + r.toFixed(5) + ')';
        e.style.overflow = 'hidden';
        e.style.height = Math.ceil(chh * r) + 'px';
        e.setAttribute('data-ink-fit', r.toFixed(3));
      }
    } catch(e) {}
  }
  /* A card flush with the page bottom has a large drop shadow cut at the node
     box, which shows as a hard gray stripe under the card. Grow the block
     height by the shadow's downward reach so the shadow fades out naturally.
     Fixed panels are skipped: their bottom follows the viewport, so growing
     the block would feed back into their height. */
  function shadowBleed(h){
    try {
      var best = 0;
      var els = document.querySelectorAll('body *');
      for (var i = 0; i < els.length; i++) {
        var e = els[i];
        var r = e.getBoundingClientRect();
        if (r.width < 2 || r.height < 2) continue;
        if (r.bottom < h - 2 || r.bottom > h + 2) continue;
        var cs = window.getComputedStyle(e);
        if (!cs || !cs.boxShadow || cs.boxShadow === 'none') continue;
        if (cs.position === 'fixed') continue;
        var clipped = false, p = e.parentElement;
        while (p && p !== document.body && p !== document.documentElement) {
          var pcs = window.getComputedStyle(p);
          if (pcs && pcs.position === 'fixed') { clipped = true; break; }
          if (pcs && /hidden|clip|auto|scroll/.test(pcs.overflowY)) { clipped = true; break; }
          p = p.parentElement;
        }
        if (clipped) continue;
        var parts = [], cur = '', depth = 0;
        for (var k = 0; k < cs.boxShadow.length; k++) {
          var ch = cs.boxShadow.charAt(k);
          if (ch === '(') depth++;
          else if (ch === ')') depth--;
          if (ch === ',' && depth === 0) { parts.push(cur); cur = ''; }
          else cur += ch;
        }
        if (cur) parts.push(cur);
        for (var q = 0; q < parts.length; q++) {
          var part = parts[q];
          if (part.indexOf('inset') >= 0) continue;
          var m, nums = [], re = /(-?[0-9.]+)px/g;
          while ((m = re.exec(part))) nums.push(parseFloat(m[1]));
          if (nums.length < 2) continue;
          var oy = nums[1], blur = nums.length > 2 ? nums[2] : 0, spread = nums.length > 3 ? nums[3] : 0;
          var ext = oy + blur + spread;
          if (ext > best) best = ext;
        }
      }
      /* Only large drop shadows (shadow-2xl and up) read as a hard stripe
         when cut; small card shadows stay inside the border edge. */
      if (best < 48) return 0;
      return Math.min(80, best);
    } catch(e) { return 0; }
  }
  function natHeight(){
    try {
      fitWide();
      var d = document.documentElement, b = document.body;
      /* The shared React preview page sizes to its content (short React
         blocks stay compact); standalone HTML pages keep their own height. */
      if (/block-preview\.html/.test(location.pathname)) {
        /* Use element rects only: documentElement.scrollHeight is clamped to
           the WebView viewport, which fed the card height back into itself. */
        var h = 0;
        if (b) h = Math.max(h, b.getBoundingClientRect().height);
        if (d) h = Math.max(h, d.getBoundingClientRect().height);
        var rt = document.getElementById('root');
        if (rt) h = Math.max(h, rt.getBoundingClientRect().height);
        var fc = rt && rt.firstElementChild;
        if (fc) {
          h = Math.max(h, fc.getBoundingClientRect().height);
          for (var ci = 0; ci < fc.children.length; ci++) {
            h = Math.max(h, fc.children[ci].getBoundingClientRect().height);
          }
        }
        return Math.max(1, Math.ceil(h) + 4);
      }
      /* Measure a standalone page at its content height, without the
         100vh/min-h-screen rules that would otherwise stretch it to the
         WebView box. The rule is removed right after measuring. */
      /* Keep one disabled measure style instead of appending and removing it
         on every report. Appending to head fired the engine's own
         MutationObserver, which scheduled another report: an endless
         140 ms report loop that kept the WebView busy and delayed repaints.
         Toggling disabled does not touch an observed attribute. */
      var ms = document.getElementById('lk-measure');
      if (!ms) {
        ms = document.createElement('style'); ms.id = 'lk-measure';
        ms.textContent = 'html,body,#root{height:auto!important;min-height:0!important}';
        (document.head || document.documentElement).appendChild(ms);
      }
      ms.disabled = false;
      var bh = b ? Math.ceil(b.getBoundingClientRect().height) : 0;
      var dh = d ? Math.ceil(d.getBoundingClientRect().height) : 0;
      var h = Math.max(bh, dh);
      ms.disabled = true;
      /* Fit the block to its own content: there is no 325 CSS floor in the
         reported height, so a short block (a switch, a badge, a button) gets
         its real height and no viewport is added around it. The page's
         natural height was measured above with the 100vh/min-h-screen rules
         stripped, so full-height block code still reports its content, not
         the viewport. The WebView keeps a 325 CSS layout viewport for vh-based
         block code (bottom sheets, snap panels); the node clips that viewport
         to this height, so the extra layout space is never visible.
         Fixed portal panels (dialogs, command menus, modals) can stick out of
         the flow, so the height also grows to hold them:
         - inset-0 backdrops stretch to the viewport and would lock the height
           to themselves; measure their visible content instead;
         - other fixed panels need their own height and their bottom edge, so
           a bottom sheet, a centred dialog or a popup below its trigger is
           never clipped. */
      try {
        function oVisible(e){
          var cs = window.getComputedStyle(e);
          return !!cs && cs.display !== 'none' && cs.visibility !== 'hidden' && parseFloat(cs.opacity || '1') > 0.02;
        }
        function oRect(e){
          var r = e.getBoundingClientRect();
          return (r.width > 8 && r.height > 8) ? r : null;
        }
        /* Box clamped by overflow-hidden/clip/auto/scroll ancestors: content
           scrolled or slid outside its clip box is not visible and must not
           stretch the block height. */
        function oBox(e){
          var r = e.getBoundingClientRect();
          if (r.width <= 8 || r.height <= 8) return null;
          var l = r.left, t = r.top, ri = r.right, b = r.bottom;
          var p = e.parentElement;
          while (p && p !== document.body && p !== document.documentElement) {
            var cs = window.getComputedStyle(p);
            if (cs && (/hidden|clip|auto|scroll/.test(cs.overflowX) || /hidden|clip|auto|scroll/.test(cs.overflowY))) {
              var pr = p.getBoundingClientRect();
              if (/hidden|clip|auto|scroll/.test(cs.overflowX)) { l = Math.max(l, pr.left); ri = Math.min(ri, pr.right); }
              if (/hidden|clip|auto|scroll/.test(cs.overflowY)) { t = Math.max(t, pr.top); b = Math.min(b, pr.bottom); }
            }
            p = p.parentElement;
          }
          if (ri - l <= 2 || b - t <= 2) return null;
          return { left: l, top: t, right: ri, bottom: b, width: ri - l, height: b - t };
        }
        var OVERLAY_SEL = '[role="dialog"],[role="alertdialog"],[role="listbox"],[role="menu"],[role="tooltip"]';
        /* A top-side popover under a trigger near the top edge can end up above
           the page (negative y). Shift its portal host down so the panel starts
           inside the block instead of being cut off. */
        try {
          var ovs = document.querySelectorAll(OVERLAY_SEL);
          for (var oi = 0; oi < ovs.length; oi++) {
            var oe = ovs[oi];
            if (!oVisible(oe)) continue;
            var or = oRect(oe);
            if (!or) continue;
            var host = oe;
            while (host.parentElement && host.parentElement !== document.body && host.parentElement !== document.documentElement) host = host.parentElement;
            var shifted = host.hasAttribute('data-ink-hs');
            /* Do not touch panels that fit: runtime animations (framer-motion
               sheets) own these inline transforms. */
            if (or.top >= -1 && !shifted) continue;
            var hcs = window.getComputedStyle(host);
            if (!hcs || (hcs.position !== 'fixed' && hcs.position !== 'absolute')) continue;
            if (!shifted) {
              host.setAttribute('data-ink-hb', host.style.transform || '');
              host.setAttribute('data-ink-hs', '0');
            }
            var hs = parseFloat(host.getAttribute('data-ink-hs') || '0');
            if (or.top < -1) hs += Math.ceil(-or.top);
            else if (hs > 0 && or.top > 1) hs = Math.max(0, hs - Math.floor(or.top));
            if (String(hs) === host.getAttribute('data-ink-hs')) continue;
            host.setAttribute('data-ink-hs', String(hs));
            var hbase = host.getAttribute('data-ink-hb') || '';
            host.style.transform = (hbase ? hbase + ' ' : '') + (hs ? 'translateY(' + hs + 'px)' : '');
          }
        } catch(e) {}
        var vpW = window.innerWidth || 0, vpH = window.innerHeight || 0;
        function vpBox(b){
          if (!b) return null;
          var t = Math.max(b.top, 0), bt = Math.min(b.bottom, vpH);
          var l = Math.max(b.left, 0), rt = Math.min(b.right, vpW);
          if (rt - l <= 2 || bt - t <= 2) return null;
          return { left: l, top: t, right: rt, bottom: bt, width: rt - l, height: bt - t };
        }
        var fxs = document.querySelectorAll('body *');
        for (var fi = 0; fi < fxs.length; fi++) {
          var fe = fxs[fi];
          var fcs = window.getComputedStyle(fe);
          if (!fcs || fcs.position !== 'fixed' || !oVisible(fe)) continue;
          var fr = fe.getBoundingClientRect();
          var sized = fr.width > 8 || fr.height > 8;
          /* A sheet that is sliding out below the viewport must not grow the
             block (its bottom follows the viewport, which would feed back into
             the height). */
          if (sized && (fr.top >= vpH - 2 || fr.bottom <= 2)) continue;
          /* Only a full-viewport inset-0 layer is a backdrop; a full-height
             side panel (top:0;bottom:0 but narrower) is a real drawer panel. */
          var backdrop = fcs.top === '0px' && fcs.bottom === '0px' && fcs.left === '0px' && fcs.right === '0px';
          if (!backdrop && sized) {
            /* Own height grows a tall centred dialog; the bottom is capped at
               the viewport so a bottom-anchored panel cannot feed back. */
            h = Math.max(h, Math.ceil(fr.height), Math.min(Math.ceil(fr.bottom), vpH));
          }
          /* Fixed portal wrappers are often 0x0 or shorter than the panel
             inside them (popper layers, dialogs anchored inside a fixed box):
             count the visible children too, so the footer/panel is not cut.
             When the fixed host sticks out below the viewport (slide-in sheet),
             clamp the children to the viewport to avoid a height feedback loop. */
          var belowVp = fr.bottom > vpH + 2;
          var kids = fe.querySelectorAll('*');
          for (var ki = 0; ki < kids.length; ki++) {
            var ke = kids[ki];
            var kcs = window.getComputedStyle(ke);
            if (!kcs || kcs.position === 'fixed' || !oVisible(ke)) continue;
            var kb = oBox(ke);
            if (belowVp) kb = vpBox(kb);
            if (kb) h = Math.max(h, Math.ceil(kb.bottom), Math.ceil(kb.height));
          }
        }
        /* Overlay roots that are not position:fixed (absolute select listboxes,
           menus and popover layers inside the page) grow the block too. */
        var ors = document.querySelectorAll(OVERLAY_SEL);
        for (var ri = 0; ri < ors.length; ri++) {
          var re = ors[ri];
          if (!oVisible(re)) continue;
          var rb = oBox(re);
          if (!rb) continue;
          var rcs = window.getComputedStyle(re);
          if (rcs && rcs.position === 'fixed') {
            rb = vpBox(rb);
            if (!rb) continue;
          }
          h = Math.max(h, Math.ceil(rb.bottom));
        }
      } catch(e) {}
      h += shadowBleed(h);
      return Math.max(1, Math.ceil(h));
    } catch(e){ return 1; }
  }
  function collect(apply){
    var M = window.InkBlockAtoms;
    if (!M || !document.body) return null;
    var root = rootEl();
    if (!root || !root.querySelector('*')) return null;
    var h = natHeight() || 1;
    var raw = M.collectBlockAtoms(window, root, document.baseURI || location.href, 520, h);
    /* Blocks with no atoms (canvas, media) still report their natural height
       so the card grows to fit the loaded content instead of the loader. */
    if (!raw || !raw.length) return { natH: h, atoms: [], map: {}, contentBox: { x: 0, y: 0, w: 520, h: h } };
    var assigned = M.assignPieceIds({ pieceIds: cfg.pieceIds || {}, atomEdits: cfg.atomEdits || {} }, raw, root);
    var atoms = assigned.atoms || raw;
    var map = assigned.map || {};
    if (apply) {
      var remap = M.remapEdits(cfg.atomEdits || {}, atoms);
      var ed = document.getElementById('ink-edits');
      if (!ed) {
        ed = document.createElement('style'); ed.id = 'ink-edits';
        (document.head || document.documentElement).appendChild(ed);
      }
      var editsCss = M.editsToCssRules(remap.eff, '');
      if (ed.textContent !== editsCss) ed.textContent = editsCss;
      var live = {};
      Object.keys(remap.eff || {}).forEach(function(k){ if (!remap.skip || !remap.skip.has(k)) live[k] = remap.eff[k]; });
      M.applyDirectEdits(root, live, cfg.iconPaths || undefined);
    }
    var contentBox = { x: 0, y: 0, w: 520, h: h };
    try {
      var painted = (atoms || []).filter(function(a){ return a && a.w > 0 && a.h > 0 && a.visible !== false; });
      /* Scroll-stable boxes: getBoundingClientRect moves an atom inside an inner
         scroller (a tab row, a carousel) when it scrolls. That changed the box,
         which rescaled and shifted the whole page mid-gesture. Add back the
         scroll offset of every scrollable ancestor so the box reflects layout,
         not scroll position. */
      var scrollStable = function(a){
        var b = { x: a.x, y: a.y, w: a.w, h: a.h };
        try {
          var el = root.querySelector('[data-ink-atom="' + a.id + '"]');
          var p = el ? el.parentElement : null;
          while (p && p !== document.body && p !== document.documentElement) {
            var pcs = window.getComputedStyle(p);
            if (pcs) {
              if (/(auto|scroll)/.test(pcs.overflowX)) b.x += p.scrollLeft || 0;
              if (/(auto|scroll)/.test(pcs.overflowY)) b.y += p.scrollTop || 0;
            }
            p = p.parentElement;
          }
        } catch(e) {}
        return b;
      };
      var boxes = painted.filter(function(a){ return a.id !== 'bg'; }).map(scrollStable);
      if (!boxes.length) {
        contentBox = { x: 0, y: 0, w: 520, h: h };
      } else {
        var bgSmall = painted.filter(function(a){ return a.id === 'bg' && !(a.x <= 1 && a.y <= 1 && a.w >= 519 && a.h >= h - 1); }).map(scrollStable);
        boxes = boxes.concat(bgSmall);
        var x0 = Infinity, y0 = Infinity, x1 = -Infinity, y1 = -Infinity;
        boxes.forEach(function(a){ x0 = Math.min(x0, a.x); y0 = Math.min(y0, a.y); x1 = Math.max(x1, a.x + a.w); y1 = Math.max(y1, a.y + a.h); });
        x0 = Math.max(0, x0); y0 = Math.max(0, y0); x1 = Math.min(520, x1); y1 = Math.min(h, y1);
        if (x1 > x0 && y1 > y0) contentBox = { x: x0, y: y0, w: x1 - x0, h: y1 - y0 };
      }
    } catch(e) {}
    return { natH: h, atoms: atoms, map: map, contentBox: contentBox };
  }
  function report(apply){
    fixIsolatedClips();
    var res = collect(apply);
    if (!res) return false;
    try { if (window.InkAndroid && window.InkAndroid.onState) window.InkAndroid.onState(JSON.stringify(res)); } catch(e) {}
    return true;
  }
  window.__inkEngineCollect = function(){ report(true); };
  window.__inkEngineSetConfig = function(json){
    try {
      var c = JSON.parse(json);
      cfg = { pieceIds: c.pieceIds || {}, atomEdits: c.atomEdits || {}, colorVars: c.colorVars || {}, iconPaths: c.iconPaths || {} };
      applyColorVars(cfg.colorVars);
    } catch(e) {}
    report(true);
  };
  var scheduleTimer = 0;
  function scheduleReport(){
    if (scheduleTimer) return;
    scheduleTimer = setTimeout(function(){ scheduleTimer = 0; report(true); }, 140);
  }
  window.__inkEngineBoot = function(){
    [60, 260, 700, 1500, 2600, 4200, 6000, 8000].forEach(function(ms){ timers.push(setTimeout(function(){ report(true); }, ms)); });
    try {
      if (window.ResizeObserver) {
        var ro = new ResizeObserver(scheduleReport);
        ro.observe(document.documentElement);
        if (document.body) ro.observe(document.body);
        var rt = document.getElementById('root');
        if (rt) ro.observe(rt);
      }
    } catch(e) {}
    try {
      new MutationObserver(scheduleReport).observe(document.documentElement, {
        subtree: true, childList: true, attributes: true,
        attributeFilter: ['class','style','hidden','data-ready','data-phase']
      });
    } catch(e) {}
    try { window.addEventListener('resize', scheduleReport); window.addEventListener('load', scheduleReport); } catch(e) {}
    try { if (document.fonts && document.fonts.ready) document.fonts.ready.then(scheduleReport); } catch(e) {}
  };
  if (window.InkBlockAtoms) {
    window.__inkEngineBoot();
  } else {
    var s = document.createElement('script');
    s.src = 'https://appassets.androidplatform.net/ink-studio/blockAtoms.js';
    s.onload = function(){ window.__inkEngineBoot(); };
    s.onerror = function(){ timers.push(setTimeout(function(){ if (window.InkBlockAtoms) window.__inkEngineBoot(); }, 400)); };
    (document.head || document.documentElement).appendChild(s);
  }
})();
"""

/** Non-interactive WebView: the native canvas owns every touch gesture. */
@SuppressLint("ViewConstructor")
private class RenderOnlyWebView(context: Context) : WebView(context) {
    override fun onTouchEvent(event: MotionEvent?): Boolean = false
    override fun dispatchTouchEvent(event: MotionEvent?): Boolean = false
}

/**
 * Bridges the canvas pointer stream to one live block's WebView. The canvas
 * still owns every gesture, but when a live block is selected (web LKLayer:
 * the selected iframe has pointer-events auto) touches inside its body are
 * forwarded here in block pixels so the block's own buttons, sliders and
 * inputs work on the phone.
 */
class LiveBlockTouchController {
    private var container: android.view.View? = null
    private var webView: WebView? = null
    private var density = 1f
    private var contentBox: BlockContentBox? = null
    private var pageHeightCss = 325f
    private var downTime = 0L
    private val pointers = LinkedHashMap<Int, Pair<Float, Float>>()

    fun attach(
        view: android.view.View,
        web: WebView,
        interactive: Boolean,
        contentBox: BlockContentBox? = null,
        pageHeightCss: Float = 325f
    ) {
        container = view
        webView = web
        density = view.resources.displayMetrics.density
        this.contentBox = contentBox
        this.pageHeightCss = pageHeightCss.coerceAtLeast(1f)
        web.isFocusable = interactive
        web.isFocusableInTouchMode = interactive
        view.isFocusable = interactive
        view.isFocusableInTouchMode = interactive
        if (!interactive && !pointers.isEmpty()) {
            cancel(SystemClock.uptimeMillis())
            if (web.isFocused) web.clearFocus()
        }
    }

    fun detach() {
        container = null
        webView = null
        pointers.clear()
    }

    /** Maps a 0..1 fraction of the node box to the WebView's own pixel space. */
    private fun toPagePx(fx: Float, fy: Float): Pair<Float, Float> {
        val box = contentBox
        return if (box != null && box.w >= 1f && box.h >= 1f) {
            ((box.x + fx * box.w) * density) to ((box.y + fy * box.h) * density)
        } else {
            ((fx * 520f) * density) to ((fy * pageHeightCss) * density)
        }
    }

    private fun dispatch(action: Int, eventTime: Long, actionIndex: Int = 0) {
        val web = webView ?: return
        if (pointers.isEmpty()) return
        val count = pointers.size
        val props = arrayOfNulls<MotionEvent.PointerProperties>(count)
        val coords = arrayOfNulls<MotionEvent.PointerCoords>(count)
        var i = 0
        for ((id, pos) in pointers) {
            props[i] = MotionEvent.PointerProperties().apply {
                this.id = id
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
            coords[i] = MotionEvent.PointerCoords().apply {
                x = pos.first
                y = pos.second
                pressure = 1f
                size = 1f
            }
            i++
        }
        val down = if (action == MotionEvent.ACTION_DOWN) eventTime else downTime
        val event = MotionEvent.obtain(
            down,
            eventTime,
            action,
            count,
            props as Array<MotionEvent.PointerProperties>,
            coords as Array<MotionEvent.PointerCoords>,
            0,
            0,
            1f,
            1f,
            0,
            0,
            InputDevice.SOURCE_TOUCHSCREEN,
            0
        )
        try {
            web.dispatchTouchEvent(event)
        } finally {
            event.recycle()
        }
    }

    fun down(pointerId: Int, fx: Float, fy: Float, eventTime: Long) {
        if (pointers.isEmpty()) {
            downTime = eventTime
            webView?.requestFocus()
        }
        val page = toPagePx(fx, fy)
        pointers[pointerId] = page
        val action = if (pointers.size == 1) {
            MotionEvent.ACTION_DOWN
        } else {
            MotionEvent.ACTION_POINTER_DOWN or ((pointers.size - 1) shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
        }
        dispatch(action, eventTime, pointers.size - 1)
        if (pointers.size == 1) {
            // Store the page pixel position for the first pointer; map holds px now.
        }
    }

    fun move(pointerId: Int, fx: Float, fy: Float, eventTime: Long) {
        if (!pointers.containsKey(pointerId)) return
        pointers[pointerId] = toPagePx(fx, fy)
        dispatch(MotionEvent.ACTION_MOVE, eventTime)
    }

    fun up(pointerId: Int, fx: Float, fy: Float, eventTime: Long) {
        if (!pointers.containsKey(pointerId)) return
        pointers[pointerId] = toPagePx(fx, fy)
        if (pointers.size == 1) {
            dispatch(MotionEvent.ACTION_UP, eventTime)
            pointers.clear()
        } else {
            val ids = pointers.keys.toList()
            val idx = ids.indexOf(pointerId)
            dispatch(
                MotionEvent.ACTION_POINTER_UP or (idx shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                eventTime,
                idx
            )
            pointers.remove(pointerId)
        }
    }

    fun cancel(eventTime: Long) {
        if (pointers.isEmpty()) return
        dispatch(MotionEvent.ACTION_CANCEL, eventTime)
        pointers.clear()
    }

    fun clearFocus() {
        val web = webView ?: return
        try {
            web.evaluateJavascript(
                "(function(){var a=document.activeElement;if(a&&a!==document.body&&a.blur){a.blur();}return null;})()",
                null
            )
            if (web.isFocused) web.clearFocus()
            val imm = web.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
            imm?.hideSoftInputFromWindow(web.windowToken, 0)
        } catch (_: Throwable) {
        }
    }
}

/**
 * Live block surface: the real bundled block page rendered at 520 CSS px wide and the
 * block's own measured height, driven by the web's own blockAtoms module served to the page.
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun LiveBlockWebSurface(
    record: HtmlBlockRecord,
    nodeId: String,
    pieceIds: Map<String, String>,
    atomEdits: Map<String, AtomEdit>,
    pieceClip: PieceClip? = null,
    benchoBlock: String? = null,
    blockColors: Map<String, String> = emptyMap(),
    cvdMode: String? = null,
    contentHeightDp: Float? = null,
    contentBox: BlockContentBox? = null,
    interactive: Boolean = false,
    atomMode: Boolean = false,
    touchController: LiveBlockTouchController? = null,
    onContrast: (String) -> Unit = {},
    onEngineState: (BlockAtomsState) -> Unit,
    modifier: Modifier = Modifier
) {
    var mountReady by remember(record.id, nodeId) { mutableStateOf(false) }
    LaunchedEffect(record.id, nodeId) {
        androidx.compose.runtime.withFrameNanos { }
        delay(250L)
        mountReady = true
    }
    if (!mountReady) {
        androidx.compose.foundation.layout.Spacer(modifier = modifier)
        return
    }
    val context = LocalContext.current
    val appContext = context.applicationContext
    val latestOnEngineState by rememberUpdatedState(onEngineState)
    val latestOnContrast by rememberUpdatedState(onContrast)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val benchoSpec = remember(benchoBlock) { BenchoSettings.spec(context, benchoBlock) }
    val colorVars = remember(benchoSpec, blockColors) { BenchoSettings.cssVars(benchoSpec, blockColors) }
    val iconPaths = remember { WebIcons.iconPaths(appContext) }
    val configJson = remember(pieceIds, atomEdits, colorVars, iconPaths) { blockEngineConfigJson(nodeId, pieceIds, atomEdits, colorVars, iconPaths) }
    val webView: WebView? = remember(record.id, nodeId) {
        // A normal WebView so LiveBlockTouchController can forward touches into
        // the block when it is selected. The full-screen Compose pointer layer
        // stays above it and consumes everything else. Keep the hardware
        // layer: a software layer renders blank on real devices.
        try {
            WebView(context).apply {
                configureBlockWebView(context, this, softwareLayer = false)
                setBackgroundColor(AndroidColor.TRANSPARENT)
                settings.textZoom = 100
                settings.useWideViewPort = false
                settings.loadWithOverviewMode = false
                if (pieceClip == null) {
                    addJavascriptInterface(
                        BlockAtomsBridge(
                            onJson = { json ->
                                val parsed = parseBlockAtomsState(json)
                                if (parsed != null) mainHandler.post { latestOnEngineState(parsed) }
                            },
                            onContrastJson = { json -> mainHandler.post { latestOnContrast(json) } }
                        ),
                        "InkAndroid"
                    )
                }
            }
        } catch (_: Throwable) {
            null
        }
    }
    if (webView == null) {
        BlockWebUnavailableFallback(label = "Live preview unavailable", modifier = modifier)
        return
    }
    var ready by remember(record.id) { mutableStateOf(false) }
    var rendererCrashed by remember(record.id, nodeId) { mutableStateOf(false) }

    DisposableEffect(record.id, nodeId) {
        val client = BlockAssetClient(appContext)
        client.onFinished = { if (!rendererCrashed) ready = true }
        client.onRenderGone = {
            rendererCrashed = true
            ready = false
            touchController?.detach()
        }
        runCatching {
            webView.webViewClient = client
            webView.loadUrl(HtmlBlockCatalogue.assetUrl(record))
        }
        onDispose {
            touchController?.detach()
            if (!rendererCrashed) {
                safeDestroyBlockWebView(webView)
            }
        }
    }

    if (rendererCrashed) {
        BlockWebUnavailableFallback(label = "Live preview paused", modifier = modifier)
        return
    }

    var engineReady by remember(record.id) { mutableStateOf(false) }

    LaunchedEffect(ready, pieceClip, rendererCrashed) {
        if (!ready || rendererCrashed) return@LaunchedEffect
        if (pieceClip == null) {
            runCatching { webView.evaluateJavascript(BLOCK_ATOMS_ENGINE_JS, null) }
            engineReady = true
            delay(3200)
            if (rendererCrashed) return@LaunchedEffect
            runCatching { webView.evaluateJavascript("window.__inkEngineCollect && window.__inkEngineCollect();", null) }
            delay(1800)
            if (rendererCrashed) return@LaunchedEffect
            runCatching { webView.evaluateJavascript("window.__inkEngineCollect && window.__inkEngineCollect();", null) }
        }
    }

    // Atom text, colour and piece edits apply as soon as the engine is in the
    // page: no 180 ms debounce, so the edited text paints on the next frame.
    // evaluateJavascript calls run in order, so the config is queued after the
    // engine script above.
    LaunchedEffect(ready, engineReady, configJson, pieceClip, rendererCrashed) {
        if (!ready || !engineReady || pieceClip != null || rendererCrashed) return@LaunchedEffect
        runCatching {
            webView.evaluateJavascript(
                "window.__inkEngineSetConfig && window.__inkEngineSetConfig(${JSONObject.quote(configJson)});",
                null
            )
        }
    }

    // Web LKLayer collects the atoms when atom mode opens, so content that
    // appeared after the last report (an opened dialog, a filtered list, an
    // animated empty state) is measured at that moment.
    LaunchedEffect(ready, atomMode, pieceClip) {
        if (!ready || pieceClip != null || !atomMode) return@LaunchedEffect
        delay(60)
        runCatching { webView.evaluateJavascript("window.__inkEngineCollect && window.__inkEngineCollect();", null) }
        // Animated blocks move their atoms after mount (entrance slide/fade).
        // Collect twice more so the dashed boxes and the tap targets sit on the
        // settled atoms instead of the first animation frame.
        delay(700)
        runCatching { webView.evaluateJavascript("window.__inkEngineCollect && window.__inkEngineCollect();", null) }
        delay(600)
        runCatching { webView.evaluateJavascript("window.__inkEngineCollect && window.__inkEngineCollect();", null) }
    }

    // Web TesterOverlay: CVD filter on the page root plus contrast readouts.
    LaunchedEffect(ready, cvdMode, pieceClip) {
        if (!ready || pieceClip != null) return@LaunchedEffect
        runCatching { webView.evaluateJavascript(TESTER_CVD_JS, null) }
        delay(60)
        runCatching {
            webView.evaluateJavascript(
                "window.__inkTesterCvd && window.__inkTesterCvd(${JSONObject.quote(cvdMode ?: "none")});",
                null
            )
        }
        delay(500)
        runCatching { webView.evaluateJavascript("window.__inkTesterContrast && window.__inkTesterContrast();", null) }
        delay(1200)
        runCatching { webView.evaluateJavascript("window.__inkTesterContrast && window.__inkTesterContrast();", null) }
    }

    AndroidView(
        factory = { ctx ->
            if (pieceClip != null) ScaledPieceContainer(ctx, webView, pieceClip)
            else ScaledBlockContainer(ctx, webView).also {
                it.setContentHeightDp(contentHeightDp)
                it.setContentBox(contentBox)
            }
        },
        update = { view ->
            (view as? ScaledBlockContainer)?.let {
                it.setContentHeightDp(contentHeightDp)
                it.setContentBox(contentBox)
            }
            touchController?.attach(
                view,
                webView,
                interactive,
                contentBox,
                pageHeightCss = contentHeightDp ?: 325f
            )
        },
        modifier = modifier
    )
}

@Composable
private fun BlockWebUnavailableFallback(
    label: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

/* Web BenchoLivePreview inside the Kits detail bench: light tokens, transparent
   page, the real block component centred and fitted into the 260 x 150 stage. */
private const val BENCHO_DETAIL_PREVIEW_JS = """
(function(){
  function apply(){
    try{
      document.documentElement.style.background='transparent';
      document.body.style.background='transparent';
      var root=document.getElementById('root');
      if(!root) return;
      root.style.background='transparent';
      var wrap=root.firstElementChild;
      if(wrap){
        wrap.style.background='transparent';
        wrap.style.boxShadow='none';
        wrap.style.borderRadius='0';
        wrap.style.padding='0';
        wrap.style.color='#17181a';
        wrap.style.setProperty('--fill-slab','#ffffff');
        wrap.style.setProperty('--fill-on','#17181a');
        wrap.style.setProperty('--card','#ffffff');
        wrap.style.setProperty('--ink','#17181a');
        wrap.style.setProperty('--bencho-fill-slab','#ffffff');
        wrap.style.setProperty('--bencho-ink','#17181a');
      }
      if(document.getElementById('ink-detail-holder')) return;
      var frame=document.querySelector('.vn-frame');
      if(!frame) return;
      var vh=window.innerHeight||148;
      var scale=Math.min(1,260/300,Math.max(0.1,vh/156));
      var holder=document.createElement('div');
      holder.id='ink-detail-holder';
      holder.style.cssText='position:fixed;inset:0;display:flex;align-items:center;justify-content:center;background:transparent;pointer-events:none;';
      holder.style.setProperty('--font-ui','"Inter","Helvetica Neue",Helvetica,Arial,sans-serif');
      holder.style.setProperty('--fill-slab','#ffffff');
      holder.style.setProperty('--fill-on','#17181a');
      holder.style.setProperty('--card','#ffffff');
      holder.style.setProperty('--ink','#17181a');
      holder.style.setProperty('--slab','#17181a');
      holder.style.setProperty('--signal','#2231dd');
      var outer=document.createElement('div');
      outer.style.cssText='position:relative;flex:none;width:'+(300*scale)+'px;height:'+(156*scale)+'px;overflow:hidden;';
      frame.style.position='absolute';
      frame.style.left='0';
      frame.style.top='0';
      frame.style.transformOrigin='top left';
      frame.style.transform='scale('+scale+')';
      outer.appendChild(frame);
      holder.appendChild(outer);
      document.body.appendChild(holder);
      if(wrap) wrap.style.visibility='hidden';
    }catch(e){}
  }
  apply();
  var n=0;
  var timer=setInterval(function(){apply(); if(document.getElementById('ink-detail-holder')||++n>40) clearInterval(timer);},100);
})();
"""

/**
 * Kits detail bench preview: the block's own bundled web page, read-only.
 * Bencho blocks get the light live scope of the same real component so the
 * native beige bench shows the block itself, never a preview JPG.
 */
@Composable
fun BlockDetailPreview(
    record: HtmlBlockRecord,
    benchoDetail: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val webView: RenderOnlyWebView? = remember(record.id, benchoDetail) {
        try {
            RenderOnlyWebView(context).apply {
                configureBlockWebView(context, this, softwareLayer = false)
                setBackgroundColor(if (benchoDetail) AndroidColor.TRANSPARENT else AndroidColor.WHITE)
                settings.textZoom = 100
                settings.useWideViewPort = false
                settings.loadWithOverviewMode = false
            }
        } catch (_: Throwable) {
            null
        }
    }
    if (webView == null) {
        BlockWebUnavailableFallback(label = "Preview unavailable", modifier = modifier)
        return
    }
    var rendererCrashed by remember(record.id, benchoDetail) { mutableStateOf(false) }
    DisposableEffect(record.id, benchoDetail) {
        val client = BlockAssetClient(appContext)
        if (benchoDetail) {
            client.onFinished = {
                if (!rendererCrashed) {
                    runCatching { webView.evaluateJavascript(BENCHO_DETAIL_PREVIEW_JS, null) }
                }
            }
        }
        client.onRenderGone = { rendererCrashed = true }
        runCatching {
            webView.webViewClient = client
            webView.loadUrl(HtmlBlockCatalogue.assetUrl(record))
        }
        onDispose {
            if (!rendererCrashed) {
                safeDestroyBlockWebView(webView)
            }
        }
    }
    if (rendererCrashed) {
        BlockWebUnavailableFallback(label = "Preview unavailable", modifier = modifier)
        return
    }
    AndroidView(
        factory = { ctx ->
            if (benchoDetail) {
                android.widget.FrameLayout(ctx).apply {
                    addView(
                        webView,
                        android.widget.FrameLayout.LayoutParams(
                            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            } else {
                ScaledBlockContainer(ctx, webView, uniform = false)
            }
        },
        update = {},
        modifier = modifier
    )
}

/**
 * The page lays out in a 520 CSS-px wide viewport at least 325 CSS px tall
 * (the layout baseline vh-based block code needs) and the whole WebView scales
 * uniformly by (node.width / 520) from the top-left corner, clipped to the
 * node box. The node box itself follows the engine's natH with no floor, so a
 * short block shows only its own content while the WebView keeps the 325 px
 * layout viewport behind it. A uniform scale keeps the live block and its atom
 * overlay on the same grid; the old non-uniform (node.height / 325) scale
 * squashed short blocks and put atom boxes below their text.
 */
private const val LAYOUT_MIN_HEIGHT = 325f

private class ScaledBlockContainer(
    context: Context,
    private val child: WebView,
    private val uniform: Boolean = true
) : android.widget.FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private val targetW = (520f * density).roundToInt().coerceAtLeast(520)
    private var targetH = (LAYOUT_MIN_HEIGHT * density).roundToInt()
    private var contentBox: BlockContentBox? = null

    init {
        clipChildren = true
        clipToPadding = true
        addView(child, LayoutParams(targetW, targetH))
    }

    fun setContentBox(box: BlockContentBox?) {
        if (!uniform) return
        if (box == contentBox) return
        contentBox = box
        requestLayout()
    }

    fun setContentHeightDp(cssHeight: Float?) {
        if (!uniform) return
        // Layout viewport: natH, but never below the 325 CSS baseline that
        // vh-sized block code (bottom sheets, snap panels) lays out against.
        // The node box clips this viewport to natH, so no extra space shows.
        val css = maxOf(LAYOUT_MIN_HEIGHT, cssHeight ?: 1f).coerceIn(LAYOUT_MIN_HEIGHT, 2400f)
        val px = (css * density).roundToInt().coerceAtLeast(40)
        if (px == targetH) return
        targetH = px
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)
        child.measure(
            MeasureSpec.makeMeasureSpec(targetW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(targetH, MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val w = right - left
        child.layout(0, 0, targetW, targetH)
        child.pivotX = 0f
        child.pivotY = 0f
        child.translationX = 0f
        child.translationY = 0f
        val box = contentBox
        if (uniform && box != null && box.w >= 1f && box.h >= 1f) {
            val scale = w / (box.w * density)
            child.scaleX = scale
            child.scaleY = scale
            child.translationX = -box.x * density * scale
            child.translationY = -box.y * density * scale
        } else if (uniform) {
            val scale = w / targetW.toFloat()
            child.scaleX = scale
            child.scaleY = scale
        } else {
            child.scaleX = w / targetW.toFloat()
            child.scaleY = (bottom - top) / targetH.toFloat()
        }
    }

    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        // Live HTML blocks (AndroidView/WebView) paint above Compose overlays and,
        // without an explicit clip, their scaled 520 px viewport bleeds past the
        // node box and hides Compose controls (move grip pill, etc.) below it.
        canvas.save()
        canvas.clipRect(0f, 0f, width.toFloat(), height.toFloat())
        super.dispatchDraw(canvas)
        canvas.restore()
    }
}

/**
 * Web LKLayer pieceClip parity: the page lays out in a 520 x 325 CSS viewport,
 * then scales uniformly by (node.width / clip.w) and translates by
 * (-clip.x * scale, -clip.y * scale), clipped to the piece node box.
 */
private class ScaledPieceContainer(
    context: Context,
    private val child: WebView,
    private val clip: PieceClip
) : android.widget.FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private val targetW = (520f * density).roundToInt().coerceAtLeast(520)
    private val targetH = (325f * density).roundToInt().coerceAtLeast(325)

    init {
        clipChildren = true
        clipToPadding = true
        addView(child, LayoutParams(targetW, targetH))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)
        child.measure(
            MeasureSpec.makeMeasureSpec(targetW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(targetH, MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val w = right - left
        child.layout(0, 0, targetW, targetH)
        val scale = w / maxOf(1f, clip.w * density)
        child.pivotX = 0f
        child.pivotY = 0f
        child.scaleX = scale
        child.scaleY = scale
        child.translationX = -clip.x * density * scale
        child.translationY = -clip.y * density * scale
    }

    override fun dispatchDraw(canvas: android.graphics.Canvas) {
        canvas.save()
        canvas.clipRect(0f, 0f, width.toFloat(), height.toFloat())
        super.dispatchDraw(canvas)
        canvas.restore()
    }
}
