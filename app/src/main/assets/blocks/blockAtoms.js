"use strict";
var InkBlockAtoms = (() => {
  var __defProp = Object.defineProperty;
  var __getOwnPropDesc = Object.getOwnPropertyDescriptor;
  var __getOwnPropNames = Object.getOwnPropertyNames;
  var __hasOwnProp = Object.prototype.hasOwnProperty;
  var __export = (target, all) => {
    for (var name in all)
      __defProp(target, name, { get: all[name], enumerable: true });
  };
  var __copyProps = (to, from, except, desc) => {
    if (from && typeof from === "object" || typeof from === "function") {
      for (let key of __getOwnPropNames(from))
        if (!__hasOwnProp.call(to, key) && key !== except)
          __defProp(to, key, { get: () => from[key], enumerable: !(desc = __getOwnPropDesc(from, key)) || desc.enumerable });
    }
    return to;
  };
  var __toCommonJS = (mod) => __copyProps(__defProp({}, "__esModule", { value: true }), mod);

  // src/ink/services/blockAtoms.ts
  var blockAtoms_exports = {};
  __export(blockAtoms_exports, {
    applyDirectEdits: () => applyDirectEdits,
    assignPieceIds: () => assignPieceIds,
    collectBlockAtoms: () => collectBlockAtoms,
    domPath: () => domPath,
    editsToCssRules: () => editsToCssRules,
    remapEdits: () => remapEdits
  });
  var TEXTY = /* @__PURE__ */ new Set(["h1", "h2", "h3", "h4", "h5", "h6", "p", "span", "a", "button", "label", "li", "td", "th", "strong", "em", "small", "code", "blockquote", "figcaption", "summary", "div"]);
  function collectBlockAtoms(win, root, baseHref, natW, natH) {
    try {
      root.querySelectorAll("[data-ink-atom]").forEach((el) => el.removeAttribute("data-ink-atom"));
    } catch {
    }
    const inlineKids = (el) => Array.prototype.every.call(el.children, (c) => {
      const ccs = win.getComputedStyle(c);
      return ccs.display.startsWith("inline") || c.tagName.toLowerCase() === "svg" || c.tagName.toLowerCase() === "br";
    });
    const isClippedByScrollAncestor = (el, r) => {
      let cur = el.parentElement;
      while (cur) {
        const cs = win.getComputedStyle(cur);
        const ox = cs.overflowX;
        const oy = cs.overflowY;
        const clips = ox !== "visible" || oy !== "visible";
        if (clips) {
          const ar = cur.getBoundingClientRect();
          if (r.right <= ar.left + 1 || r.left >= ar.right - 1 || r.bottom <= ar.top + 1 || r.top >= ar.bottom - 1) {
            return true;
          }
          const cx = (r.left + r.right) / 2;
          const cy = (r.top + r.bottom) / 2;
          if (cx < ar.left || cx > ar.right || cy < ar.top || cy > ar.bottom) {
            return true;
          }
        }
        if (cur === root) break;
        cur = cur.parentElement;
      }
      return false;
    };
    /* Elements painted behind other content (for example the Done/Pin/Later/
       Trash swipe-action buttons behind a swipeable row) are not visible to
       the user and must not become atoms: they cover the row icon and win
       the atom tap. Sample three points; keep the element when any point hits
       it, one of its descendants, or an ancestor. */
    const isCovered = (el, r) => {
      try {
        if (win.getComputedStyle(el).pointerEvents === "none") return false;
        const doc = root.ownerDocument || document;
        const pts = [
          [r.left + r.width * 0.5, r.top + r.height * 0.5],
          [r.left + r.width * 0.25, r.top + r.height * 0.25],
          [r.left + r.width * 0.75, r.top + r.height * 0.75]
        ];
        let seen = false;
        for (const pt of pts) {
          const x = pt[0], y = pt[1];
          if (x < 0 || y < 0 || x >= win.innerWidth || y >= win.innerHeight) continue;
          const hit = doc.elementFromPoint(x, y);
          if (!hit) continue;
          seen = true;
          if (hit === el || el.contains(hit) || hit.contains(el)) return false;
        }
        return seen;
      } catch (e) {
        return false;
      }
    };
    let rootCand = null;
    const rootCands = [];
    const scan = (relaxed) => {
      const cands2 = [];
      root.querySelectorAll("*").forEach((el) => {
        const tag = el.tagName.toLowerCase();
        const cs = win.getComputedStyle(el);
        if (cs.display === "none" || cs.visibility === "hidden" || parseFloat(cs.opacity) === 0) return;
        const r = el.getBoundingClientRect();
        if (r.width < 8 || r.height < 6) return;
        if (isClippedByScrollAncestor(el, r)) return;
        if (isCovered(el, r)) return;
        const isTextRun = (el.textContent || "").trim().length > 0 && el.childElementCount > 0 && inlineKids(el);
        if (r.width > natW * 0.98 && r.height > natH * 0.9 && !(relaxed && isTextRun)) {
          if (!relaxed) rootCands.push(el);
          return;
        }
        if (tag === "script" || tag === "style" || tag === "noscript" || tag === "br" || tag === "path" || tag === "circle" || tag === "rect" || tag === "line" || tag === "g") return;
        if (tag === "button" && (el.textContent || "").trim().toLowerCase() === "atoms") return;
        const kids = el.childElementCount;
        let keep = false;
        let textRun = false;
        if (tag === "img" || tag === "input" || tag === "textarea" || tag === "select") keep = true;
        else if (tag === "svg") keep = r.width >= 10 && r.height >= 10;
        else if (tag === "button") keep = true;
        else if (kids === 0) keep = (el.textContent || "").trim().length > 0 || cs.backgroundColor !== "rgba(0, 0, 0, 0)" || (parseFloat(cs.borderTopWidth) || 0) > 0.5;
        else if (TEXTY.has(tag)) {
          keep = inlineKids(el);
        } else if (relaxed && kids >= 2 && isTextRun) {
          keep = true;
          textRun = true;
        }
        if (!keep) return;
        cands2.push({ el, r, textRun });
      });
      return cands2;
    };
    let cands = scan(false);
    if (!cands.length) cands = scan(true);
    const within = (big, small) => big.left <= small.left + 1 && big.top <= small.top + 1 && big.right >= small.right - 1 && big.bottom >= small.bottom - 1;
    const kept = [];
    for (const c of cands) {
      if (c.el.tagName.toLowerCase() === "button") kept.push(c);
    }
    const others = cands.filter((c) => c.el.tagName.toLowerCase() !== "button");
    others.sort((a, b) => a.r.width * a.r.height - b.r.width * b.r.height);
    const normT = (t) => (t || "").replace(/\s+/g, " ").trim();
    const labelInside = (el) => {
      const all = normT(el.textContent);
      if (!all) return null;
      let found = null;
      let foundLen = 0;
      el.querySelectorAll("*").forEach((d) => {
        if (d.children.length) return;
        const own = normT(d.textContent);
        if (!own || own.length < 2) return;
        if (!all.includes(own)) return;
        if (own.length >= foundLen) {
          found = d;
          foundLen = own.length;
        }
      });
      return found;
    };
    for (const k of [...kept]) {
      const tag = k.el.tagName.toLowerCase();
      if (tag !== "button" && tag !== "a") continue;
      const lab = labelInside(k.el);
      if (!lab) continue;
      if (kept.some((o) => o.el === lab)) continue;
      const lr = lab.getBoundingClientRect();
      if (lr.width < 8 || lr.height < 6) continue;
      k.boxOnly = true;
      kept.push({ el: lab, r: lr, textRun: false });
    }
    for (const c of others) {
      if (kept.some((k) => within(k.r, c.r))) continue;
      /* A link whose label is a raw text node next to an icon (for example the
         crumb <a><svg/>Workspace</a>) is the label atom itself, so keep it
         even when the icon inside it is kept too. */
      const ownLabel = c.el.tagName.toLowerCase() === "a" && Array.prototype.some.call(c.el.childNodes, (n) => n.nodeType === 3 && (n.textContent || "").trim().length > 0);
      if (!ownLabel && TEXTY.has(c.el.tagName.toLowerCase()) && kept.some((k) => c.el.contains(k.el))) continue;
      if (kept.some((k) => within(k.r, c.r))) continue;
      kept.push(c);
    }
    const atoms = [];
    const paintedRoot = (el) => {
      try {
        const cs = win.getComputedStyle(el);
        return cs.backgroundColor && cs.backgroundColor !== "rgba(0, 0, 0, 0)" && cs.backgroundColor !== "transparent" || !!(cs.backgroundImage && cs.backgroundImage !== "none");
      } catch {
        return false;
      }
    };
    rootCand = rootCands.find(paintedRoot) || rootCands[0] || (root.ownerDocument ? root.ownerDocument.body : null) || null;
    if (rootCand) {
      try {
        rootCand.setAttribute("data-ink-atom", "bg");
      } catch {
      }
      const cs = win.getComputedStyle(rootCand);
      const r = rootCand.getBoundingClientRect();
      const bgm2 = (cs.backgroundColor || "").match(/rgba?\(([^)]+)\)/);
      let bg2 = "transparent";
      let al2 = 0;
      if (bgm2) {
        const p = bgm2[1].split(",").map((x) => parseFloat(x.trim()));
        al2 = p.length > 3 ? p[3] : 1;
        bg2 = "rgb(" + Math.round(p[0]) + "," + Math.round(p[1]) + "," + Math.round(p[2]) + ")";
      }
      atoms.push({
        id: "bg",
        x: Math.round(r.left),
        y: Math.round(r.top),
        w: Math.round(r.width),
        h: Math.round(r.height),
        kind: "box",
        tag: (rootCand.tagName || "div").toLowerCase(),
        text: "",
        bg: bg2,
        bgAlpha: al2,
        gradient: !!(cs.backgroundImage && cs.backgroundImage !== "none"),
        color: cs.color,
        radius: 0,
        stroke: "transparent",
        strokeW: 0,
        fontSize: 0,
        fontWeight: "",
        fontFamily: "",
        opacity: parseFloat(cs.opacity) || 1
      });
    }
    kept.forEach((c, i) => {
      const id = "a" + i;
      try {
        c.el.setAttribute("data-ink-atom", id);
      } catch {
      }
      const tag = c.el.tagName.toLowerCase();
      const cs = win.getComputedStyle(c.el);
      const bgRaw = cs.backgroundColor;
      const bgm = bgRaw.match(/rgba?\(([^)]+)\)/);
      let bg = "transparent";
      let bgAlpha = 0;
      if (bgm) {
        const parts = bgm[1].split(",").map((s) => parseFloat(s.trim()));
        bgAlpha = parts.length > 3 ? parts[3] : 1;
        bg = "rgb(" + Math.round(parts[0]) + "," + Math.round(parts[1]) + "," + Math.round(parts[2]) + ")";
      }
      const bgImage = cs.backgroundImage;
      const gradient = !!bgImage && bgImage !== "none";
      const strokeW = parseFloat(cs.borderTopWidth) || 0;
      const radius = Math.min(...[cs.borderTopLeftRadius, cs.borderTopRightRadius, cs.borderBottomRightRadius, cs.borderBottomLeftRadius].map((v) => parseFloat(v) || 0));
      const rawText = c.boxOnly ? "" : (c.el.textContent || "").trim().replace(/\s+/g, " ").slice(0, 140);
      const half = rawText.length / 2;
      const text = half > 0 && rawText.length % 2 === 0 && rawText.slice(0, half) === rawText.slice(half) ? rawText.slice(0, half) : rawText;
      let kind = "box";
      let src;
      if (tag === "img") {
        kind = "image";
        const raw = c.el.getAttribute("src") || c.el.getAttribute("data-src") || "";
        try {
          src = raw ? new URL(raw, baseHref).href : void 0;
        } catch {
          src = raw || void 0;
        }
      } else if (!text) {
        const svgEl = tag === "svg" ? c.el : c.el.querySelector("svg");
        if (svgEl) kind = "icon";
      } else if (TEXTY.has(tag) || tag === "svg" || c.textRun) {
        kind = "text";
      }
      if (c.boxOnly) kind = "box";
      const atom = {
        id,
        x: Math.round(c.r.left),
        y: Math.round(c.r.top),
        w: Math.round(c.r.width),
        h: Math.round(c.r.height),
        kind,
        tag,
        text,
        bg,
        bgAlpha,
        gradient,
        color: cs.color,
        radius,
        stroke: strokeW > 0.5 ? cs.borderTopColor : "transparent",
        strokeW,
        fontSize: parseFloat(cs.fontSize) || 12,
        fontWeight: cs.fontWeight,
        fontFamily: (cs.fontFamily.split(",")[0] || "sans-serif").replace(/["']/g, ""),
        lineHeight: (() => {
          const lh = parseFloat(cs.lineHeight);
          const fs = parseFloat(cs.fontSize) || 12;
          return Number.isFinite(lh) ? Math.round(lh / fs * 100) / 100 : 1.5;
        })(),
        letterSpacing: Number.isFinite(parseFloat(cs.letterSpacing)) ? parseFloat(cs.letterSpacing) : 0,
        opacity: parseFloat(cs.opacity) || 1,
        src
      };
      let tr = null;
      c.el.querySelectorAll("*").forEach((d) => {
        if (d.childElementCount === 0 && (d.textContent || "").trim()) {
          const dr = d.getBoundingClientRect();
          tr = tr ? new DOMRect(Math.min(tr.left, dr.left), Math.min(tr.top, dr.top), Math.max(tr.right, dr.right) - Math.min(tr.left, dr.left), Math.max(tr.bottom, dr.bottom) - Math.min(tr.top, dr.top)) : dr;
        }
      });
      const t = tr;
      if (t) {
        atom.trx = Math.round(t.left);
        atom.tryy = Math.round(t.top);
        atom.trw = Math.round(t.width);
        atom.trh = Math.round(t.height);
      }
      atoms.push(atom);
    });
    return atoms;
  }
  function editsToCssRules(edits, scopePrefix) {
    if (!edits) return "";
    const out = [];
    for (const [id, e] of Object.entries(edits)) {
      if (!e.css) continue;
      const decls = Object.entries(e.css).map(([k, v]) => `${k}: ${v} !important;`).join(" ");
      if (decls) out.push(`${scopePrefix} [data-ink-atom="${id}"] { ${decls} }`);
    }
    return out.join("\n");
  }
  function remapEdits(edits, atoms) {
    if (!edits || !atoms || !atoms.length) return { eff: edits || {}, skip: /* @__PURE__ */ new Set() };
    const norm = (t) => (t || "").replace(/\s+/g, " ").trim();
    const eff = {};
    const skip = /* @__PURE__ */ new Set();
    for (const [id, e] of Object.entries(edits)) {
      let targetId = id;
      if (e.fp && e.fp.text) {
        const key = (a) => a.tag + "|" + norm(a.text);
        const fk = e.fp.tag + "|" + norm(e.fp.text);
        const cur = atoms.find((a) => a.id === id);
        const nextText = e.text;
        if (!cur || key(cur) !== fk) {
          const match = atoms.find((a) => key(a) === fk) || atoms.find((a) => norm(a.text) === norm(e.fp.text));
          if (match) targetId = match.id;
          else if (typeof nextText === "string" && atoms.some((a) => norm(a.text) === norm(nextText))) {
            const landed = (e.fp ? atoms.find((a) => a.tag === e.fp.tag && norm(a.text) === norm(nextText)) : void 0) || atoms.find((a) => norm(a.text) === norm(nextText));
            if (landed && (e.css || e.icon || e.src)) eff[landed.id] = { css: e.css, icon: e.icon, src: e.src };
            skip.add(id);
            continue;
          }
        }
      }
      eff[targetId] = e;
    }
    return { eff, skip };
  }
  function applyDirectEdits(root, edits, iconPaths) {
    if (!edits) return;
    for (const [id, e] of Object.entries(edits)) {
      const el = root.querySelector(`[data-ink-atom="${id}"]`);
      if (!el) continue;
      const iconVal = e.icon && iconPaths ? iconPaths[e.icon] : void 0;
      if (e.icon && iconVal) {
        const svg = el.tagName.toLowerCase() === "svg" ? el : el.querySelector("svg");
        if (svg) {
          if (typeof iconVal === "object" && iconVal.body) {
            const b = iconVal;
            svg.innerHTML = b.body;
            if (b.vb) svg.setAttribute("viewBox", b.vb);
          } else {
            svg.setAttribute("viewBox", "0 0 96 96");
            svg.innerHTML = `<path d="${iconVal}" fill="none" stroke="currentColor" stroke-width="8" stroke-linecap="round" stroke-linejoin="round"/>`;
          }
        }
      }
      if (e.src && el.tagName.toLowerCase() === "img") {
        el.src = e.src;
      }
      if (e.text !== void 0) {
        const target = el;
        const norm = (t) => (t || "").replace(/\s+/g, " ").trim();
        if (norm(target.textContent) !== norm(e.text)) {
          const walker = target.ownerDocument.createTreeWalker(target, NodeFilter.SHOW_TEXT);
          const tns = [];
          let tn;
          while (tn = walker.nextNode()) {
            if ((tn.nodeValue || "").trim()) tns.push(tn);
          }
          if (tns.length) {
            const want = norm(e.fp?.text ?? null);
            const hit = want ? tns.find((t) => norm(t.nodeValue) === want) : void 0;
            const chosen = hit || tns[0];
            const oldValue = norm(chosen.nodeValue);
            if (hit) {
              const nextText = e.text ?? "";
              tns.forEach((t) => {
                if (norm(t.nodeValue) === oldValue) t.nodeValue = nextText;
              });
            } else {
              chosen.nodeValue = e.text;
              tns.forEach((t) => {
                if (t !== chosen && norm(t.nodeValue) === oldValue) t.nodeValue = "";
              });
            }
            const owner = target.closest("button, a");
            if (owner && owner !== target) {
              const nextText = e.text ?? "";
              Array.prototype.forEach.call(owner.childNodes, (n) => {
                if (n.nodeType === 3 && norm(n.nodeValue) === oldValue) n.nodeValue = nextText;
              });
            }
          } else if (!target.children.length) target.textContent = e.text;
        }
      }
    }
  }
  function domPath(root, el) {
    const parts = [];
    let cur = el;
    while (cur && cur !== root) {
      const parent = cur.parentElement;
      if (!parent) break;
      const index = Array.prototype.indexOf.call(parent.children, cur) + 1;
      parts.unshift(`${cur.tagName.toLowerCase()}:${index}`);
      cur = parent;
    }
    return parts.join(">");
  }
  function assignPieceIds(node, atoms, root) {
    const norm = (t) => (t || "").replace(/\s+/g, " ").trim();
    const saved = node.pieceIds || {};
    const edits = node.atomEdits || {};
    const byEditText = {};
    const byFpText = {};
    for (const [pid, e] of Object.entries(edits)) {
      if (e.text) byEditText[norm(e.text)] = pid;
      if (e.fp?.text) byFpText[norm(e.fp.text)] = pid;
    }
    let seq = 0;
    for (const v of Object.values(saved)) seq = Math.max(seq, Number.parseInt(String(v).replace(/\D+/g, ""), 10) || 0);
    const used = /* @__PURE__ */ new Set();
    const map = {};
    const loose = (text) => {
      for (const [pid, t] of Object.entries(byEditText)) {
        if (!used.has(pid) && t && (text.includes(t) || t.includes(text))) return pid;
      }
      for (const [pid, t] of Object.entries(byFpText)) {
        if (!used.has(pid) && t && (text.includes(t) || t.includes(text))) return pid;
      }
      return "";
    };
    const out = atoms.map((a) => {
      if (a.id === "bg") return a;
      const el = root.querySelector(`[data-ink-atom="${a.id}"]`);
      const text = norm(a.text);
      const textKey = `${a.tag}|${a.kind}|${text}`;
      const key = el ? domPath(root, el) || textKey : textKey;
      let pid = saved[key] || saved[textKey] || byEditText[text] || byFpText[text] || loose(text) || "";
      if (!pid || used.has(pid)) {
        do {
          seq += 1;
          pid = `p${seq}`;
        } while (used.has(pid));
      }
      used.add(pid);
      map[key] = pid;
      if (el) el.setAttribute("data-ink-atom", pid);
      return { ...a, id: pid };
    });
    return { atoms: out, map };
  }
  return __toCommonJS(blockAtoms_exports);
})();
/**
 * blockAtoms: the shared engine that makes every block brand fully editable.
 *
 * A block stays LIVE (an iframe page for Landkit/beui/blocks.so, or an inline
 * React mount for bencho/reactbits). This engine reads the live DOM, tags the
 * meaningful elements as atoms, and applies edits (CSS overrides + text swaps)
 * back into the same DOM. Edits are stored on the scene node as atomEdits and
 * re-applied on every load, so edited blocks survive reload and cloud sync.
 *
 * @license SPDX-License-Identifier: Apache-2.0
 */
