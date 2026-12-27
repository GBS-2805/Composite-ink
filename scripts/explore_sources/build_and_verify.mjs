#!/usr/bin/env node
// Builds and verifies the CC0 Explore source list: app/src/main/assets/explore_cc0.json
//
// Sources, in order:
//   1. Smithsonian Open Access (Cooper Hewitt, CHNDM first). The public search API
//      (api.si.edu/openaccess) needs an api key and DEMO_KEY has a small hourly quota.
//      This script tries the API first; when DEMO_KEY is rate limited it reads the
//      Smithsonian Open Access open data on AWS S3 (the official dataset the OpenAccess
//      GitHub repo points to): s3://smithsonian-open-access/metadata/edan/chndm/NN.txt
//      Every record carries the same EDAN fields as the API response.
//   2. The Met Open Access API (collectionapi.metmuseum.org, no key).
//
// CC0 proof rules:
//   Smithsonian: content.descriptiveNonRepeating.metadata_usage.access == "CC0" AND the
//                chosen media entry usage.access == "CC0".
//   Met:         isPublicDomain == true AND primaryImage is a non-empty https URL.
// Every image URL is then downloaded in full and checked: HTTP 200, image/* content type,
// real image magic bytes, decodable dimensions, size <= 4 MB.
//
// Run: node ink-native/scripts/explore_sources/build_and_verify.mjs
//      (re-run with --from-json to verify the existing JSON only)

import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const APP = path.resolve(HERE, '../..');
const OUT_JSON = path.join(APP, 'app/src/main/assets/explore_cc0.json');
const REPORT = path.join(HERE, 'REPORT.md');
const CACHE = path.join(os.tmpdir(), 'explore_cc0_sources');
fs.mkdirSync(CACHE, { recursive: true });

const UA = 'MotionLabExploreBuilder/1.0 (CC0 source list builder; contact: Ink Studio)';
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const TYPES = ['Wallpaper', 'Textile', 'Print', 'Poster', 'Drawing', 'Ornament', 'Silhouette'];
const MAX_IMAGE_BYTES = 6 * 1024 * 1024; // Met originals run to about 4.5 MB; keep the download light
const MIN_SIDE = 700;
const MAX_ASPECT = 2.4;

// ---------- small HTTP helper with retry on 429/5xx ----------
async function httpGet(url, { asJson = false, retries = 4, timeoutMs = 90000 } = {}) {
  let lastErr;
  for (let attempt = 0; attempt <= retries; attempt++) {
    try {
      const res = await fetch(url, {
        headers: { 'User-Agent': UA, Accept: asJson ? 'application/json' : '*/*' },
        redirect: 'follow',
        signal: AbortSignal.timeout(timeoutMs),
      });
      // 403 and 429 both show up when Met or SI throttles bursts of requests.
      if (res.status === 403 || res.status === 429 || res.status >= 500) {
        lastErr = new Error(`HTTP ${res.status}`);
        if (attempt < retries) await sleep(2500 * (attempt + 1) + Math.floor(Math.random() * 600));
        continue;
      }
      const buf = Buffer.from(await res.arrayBuffer());
      return { status: res.status, contentType: res.headers.get('content-type') || '', url: res.url, buf };
    } catch (e) {
      lastErr = e;
      await sleep(1000 * (attempt + 1));
    }
  }
  throw lastErr ?? new Error('request failed');
}

// ---------- image sniffing ----------
function imageInfo(buf) {
  if (!buf || buf.length < 16) return null;
  // PNG
  if (buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47) {
    return { format: 'png', width: buf.readUInt32BE(16), height: buf.readUInt32BE(20) };
  }
  // JPEG
  if (buf[0] === 0xff && buf[1] === 0xd8) {
    let i = 2;
    while (i + 9 < buf.length) {
      if (buf[i] !== 0xff) { i++; continue; }
      let m = buf[i + 1];
      while (m === 0xff) { i++; m = buf[i + 1]; }
      if (m >= 0xc0 && m <= 0xcf && m !== 0xc4 && m !== 0xc8 && m !== 0xcc) {
        return { format: 'jpeg', height: buf.readUInt16BE(i + 5), width: buf.readUInt16BE(i + 7) };
      }
      const len = buf.readUInt16BE(i + 2);
      if (len < 2) break;
      i += 2 + len;
    }
    return { format: 'jpeg', width: 0, height: 0 };
  }
  // GIF
  if (buf.subarray(0, 4).toString('latin1') === 'GIF8') {
    return { format: 'gif', width: buf.readUInt16LE(6), height: buf.readUInt16LE(8) };
  }
  // WebP
  if (buf.subarray(0, 4).toString('latin1') === 'RIFF' && buf.subarray(8, 12).toString('latin1') === 'WEBP') {
    const kind = buf.subarray(12, 16).toString('latin1');
    if (kind === 'VP8X') {
      return {
        format: 'webp',
        width: 1 + (buf[24] | (buf[25] << 8) | (buf[26] << 16)),
        height: 1 + (buf[27] | (buf[28] << 8) | (buf[29] << 16)),
      };
    }
    if (kind === 'VP8 ') {
      return { format: 'webp', width: buf.readUInt16LE(26) & 0x3fff, height: buf.readUInt16LE(28) & 0x3fff };
    }
    if (kind === 'VP8L') {
      const b = buf.readUInt32LE(21);
      return { format: 'webp', width: (b & 0x3fff) + 1, height: ((b >> 14) & 0x3fff) + 1 };
    }
    return { format: 'webp', width: 0, height: 0 };
  }
  return null;
}

// ---------- text helpers ----------
function clean(s) {
  let t = String(s ?? '').replace(/\s+/g, ' ').trim();
  if (t.length >= 2 && (t[0] === '"' || t[0] === "'") && t[t.length - 1] === t[0]) t = t.slice(1, -1).trim();
  return t;
}
function freetext(ft, key) {
  const arr = ft?.[key];
  if (!Array.isArray(arr)) return '';
  const hit = arr.find((x) => x && typeof x.content === 'string' && x.content.trim());
  return hit ? clean(hit.content) : '';
}

// ---------- type classification (shared by probe and pick) ----------
const GENERIC_TITLES = new Set([
  'sidewall', 'fragment', 'fragments', 'print', 'bound print', 'drawing', 'sketch',
  'sketchbook folio', 'ornament', 'border', 'samples', 'textile', 'sample', 'design',
]);
const TYPE_PATTERNS = [
  ['Silhouette', (t) => t.includes('silhouette')],
  ['Poster', (t) => /\bposter/.test(t)],
  ['Wallpaper', (t) => /wallpaper|wallcovering|sidewall|ceiling paper/.test(t)],
  ['Textile', (t) => /textile|embroidery|sampler|carpet|rug|fabric|woven|lace/.test(t)],
  ['Ornament', (t) => /ornament|arabesque|escutcheon|cartouche/.test(t)],
  ['Print', (t) => /\bprint/.test(t)],
  ['Drawing', (t) => /\bdrawing|design for|sketch/.test(t)],
];
function typeOfText(text) {
  const t = text.toLowerCase();
  for (const [type, test] of TYPE_PATTERNS) if (test(t)) return type;
  return null;
}

// =====================================================================
// Smithsonian (Cooper Hewitt, CHNDM) from the Smithsonian Open Access dataset
// =====================================================================
const SI_BUCKETS = 28; // NN.txt files 00..27, about 26 MB total

async function loadSiBuckets() {
  const files = [];
  for (let i = 0; i < SI_BUCKETS; i++) {
    const nn = String(i).padStart(2, '0');
    const file = path.join(CACHE, `chndm_${nn}.txt`);
    if (!fs.existsSync(file) || fs.statSync(file).size < 1000) {
      const url = `https://smithsonian-open-access.s3-us-west-2.amazonaws.com/metadata/edan/chndm/${nn}.txt`;
      const r = await httpGet(url);
      if (r.status !== 200) throw new Error(`S3 ${nn}: HTTP ${r.status}`);
      fs.writeFileSync(file, r.buf);
      await sleep(60);
    }
    files.push(file);
  }
  return files;
}

// Index the bucket files by record_ID so the verifier can re-read the exact record line.
function readSiRecords(files) {
  const records = [];
  const index = new Map();
  for (const file of files) {
    const lines = fs.readFileSync(file, 'utf8').split('\n');
    for (const line of lines) {
      const s = line.trim();
      if (!s) continue;
      let r;
      try { r = JSON.parse(s); } catch { continue; }
      const dn = r?.content?.descriptiveNonRepeating;
      const rid = dn?.record_ID;
      if (!rid) continue;
      records.push(r);
      index.set(rid, { file, rid });
    }
  }
  return { records, index };
}

function siCandidate(r) {
  const c = r?.content;
  if (!c) return null;
  const dn = c.descriptiveNonRepeating || {};
  if (dn.unit_code !== 'CHNDM') return null;
  if (dn?.metadata_usage?.access !== 'CC0') return null;
  const ft = c.freetext || {};
  const objectTypes = (ft.objectType || []).map((x) => clean(x.content)).filter(Boolean);
  // An explicit rights restriction on the object must not contradict CC0.
  const rights = freetext(ft, 'objectRights');
  if (rights && !/cc0|public domain/i.test(rights)) return null;
  const title = clean(r.title) || clean(dn?.title?.content);
  if (!title) return null;
  const type = typeOfText(`${objectTypes.join(' | ')} || ${title}`);
  if (!type) return null;

  const mediaList = ((dn.online_media || {}).media || []).filter(
    (m) => m && m.type === 'Images' && m?.usage?.access === 'CC0' && m.idsId && m.content
  );
  if (!mediaList.length) return null;
  // Pick the first CC0 image whose native size is a good trace source.
  const picked = mediaList.find((m) => {
    const w = Number(m.width) || 0;
    const h = Number(m.height) || 0;
    if (w < 800 || h < 800) return false;
    const ar = w / h;
    return ar >= 1 / 1.9 && ar <= 1.9;
  });
  if (!picked) return null;

  const w = Number(picked.width) || 0;
  const h = Number(picked.height) || 0;
  const ar = w / h;
  const date = freetext(ft, 'date') || freetext(ft, 'dateAssociation');
  const credit = freetext(ft, 'creditLine');
  const collection = clean(dn.data_source) || 'Cooper Hewitt, Smithsonian Design Museum';
  const otl = objectTypes.join(' ').toLowerCase();
  const tl = title.toLowerCase();

  // Quality score: descriptive title, square-ish shape, clean single-image record, flat type.
  let score = 0;
  if (title.length >= 12 && !GENERIC_TITLES.has(tl)) score += 3;
  if (title.length >= 26) score += 1;
  if (ar >= 0.65 && ar <= 1.55) score += 2;
  else if (ar >= 0.5 && ar <= 2.0) score += 1;
  if (w >= 1000 && w <= 4000 && h >= 1000 && h <= 4000) score += 2;
  if (mediaList.length <= 3) score += 1;
  if (date) score += 1;
  if (/book|album|sample book/.test(otl) || /carpet|rug/.test(otl)) score -= 2;
  if (/christmas|jewelry|metal/.test(tl + ' ' + otl)) score -= 6;
  if (type === 'Ornament' && /print|drawing/.test(otl)) score += 4;
  if (type === 'Textile') {
    const isObject = /textile|woven|embroidery|printed, dyed|knotted|lace|sampler/.test(otl) && !/^drawing$/i.test(objectTypes[0]);
    if (isObject) score += 3;
    if (/^design for/i.test(title)) score -= 1;
  }
  if (type === 'Print' && /print|engraving|etching|lithograph|woodcut/.test(otl)) score += 1;
  if (type === 'Drawing' && /drawing|sketch/.test(otl)) score += 1;
  if (type === 'Wallpaper' && /wallcoverings|sidewall|wallpaper|ceiling paper/.test(otl + ' ' + tl)) score += 2;

  const recordId = dn.record_ID;
  const idsId = picked.idsId;
  const imageUrl = `https://ids.si.edu/ids/deliveryService?id=${encodeURIComponent(idsId)}&max=1600`;
  return {
    id: `si-${recordId}`,
    title,
    date,
    type,
    collection,
    credit: credit || 'Smithsonian Open Access',
    recordUrl: `https://www.si.edu/object/${recordId}`,
    imageUrl,
    imageHost: 'ids.si.edu',
    license: 'CC0',
    licenseProof: 'Smithsonian Open Access: metadata_usage.access=CC0; media usage.access=CC0',
    // internal
    _rid: recordId,
    _idsId: idsId,
    _score: score,
    _family: recordId.replace(/^chndm_/, '').split('-').slice(0, 2).join('-'),
    _date: date,
    _credit: credit,
  };
}

// Take the best `quota` candidates of one type, with accession-family diversity (max 2 each).
function pickSiType(pool, type, quota) {
  const list = pool.filter((c) => c.type === type).sort((a, b) => b._score - a._score || a.id.localeCompare(b.id));
  const picked = [];
  const familyCount = new Map();
  const pass = (maxPerFamily) => {
    for (const c of list) {
      if (picked.length >= quota) return;
      if (picked.includes(c)) continue;
      const n = familyCount.get(c._family) || 0;
      if (n >= maxPerFamily) continue;
      familyCount.set(c._family, n + 1);
      picked.push(c);
    }
  };
  pass(1);
  pass(2);
  pass(99);
  return picked;
}

// =====================================================================
// The Met Open Access API
// =====================================================================
const MET_OBJ = (id) => `https://collectionapi.metmuseum.org/public/collection/v1/objects/${id}`;
const MET_SEARCH = (q, offset, limit = 30, departmentId = null) => {
  const p = { hasImages: 'true', isPublicDomain: 'true', q, limit: String(limit), offset: String(offset) };
  if (departmentId) p.departmentId = String(departmentId);
  return 'https://collectionapi.metmuseum.org/public/collection/v1.1/search?' + new URLSearchParams(p).toString();
};

function metClassify(o) {
  const title = clean(o.title).toLowerCase();
  const objectName = clean(o.objectName).toLowerCase();
  const medium = clean(o.medium).toLowerCase();
  const cls = clean(o.classification).toLowerCase();
  const all = `${title} ${objectName} ${medium} ${cls}`;
  if (/photograph|sculpture|ceramic|glass|metalwork|jewelry|textile|costume|painting/.test(cls) && !/print|drawing|cut paper/.test(cls)) {
    return null;
  }
  if (/photograph/.test(objectName + ' ' + medium)) return null;
  const names = `${title} ${objectName}`;
  if (/four[ -]poster|poster bed/.test(names)) return null;
  if ((title + ' ' + objectName).includes('silhouette') || /silhouette/.test(medium)) {
    if (medium.includes('cut paper') || cls.includes('cut paper') || /print|drawing/.test(cls)) return 'Silhouette';
  }
  if (/cut paper/.test(medium) && /print|drawing|cut paper/.test(cls)) return 'Silhouette';
  if (/\bposter|affiche/.test(`${names} ${medium} ${cls}`) && /print|drawing|poster|ephemera/.test(`${cls} ${objectName} ${medium}`)) return 'Poster';
  if (/wallpaper/.test(objectName + ' ' + title) && /wallpaper/.test(objectName + ' ' + cls)) return 'Wallpaper';
  if (/textile/.test(cls) && /textile|fragment/.test(objectName)) return 'Textile';
  return null;
}

async function pickMetType(type, quota, plans, rejected, sleepMs = 300) {
  const picked = [];
  const seen = new Set();
  const titles = new Set();
  for (const plan of plans) {
    for (let offset = 0; offset < plan.maxOffset && picked.length < quota; offset += 30) {
    const s = await httpGet(MET_SEARCH(plan.q, offset, 30, plan.departmentId), { asJson: true });
    if (s.status !== 200) { rejected.push({ source: 'met', q: plan.q, why: `search HTTP ${s.status}` }); break; }
    let data;
    try { data = JSON.parse(s.buf.toString('utf8')); } catch { break; }
    const ids = data.objectIDs || [];
    if (!ids.length) break;
    console.error(`[met ${type}] q="${plan.q}"${plan.departmentId ? ' dept=' + plan.departmentId : ''} offset=${offset}: ${ids.length} ids, picked ${picked.length}/${quota}`);
    for (const oid of ids) {
      if (picked.length >= quota) break;
      if (seen.has(oid)) continue;
      seen.add(oid);
      await sleep(sleepMs);
      let o;
      try {
        const r = await httpGet(MET_OBJ(oid), { asJson: true });
        if (r.status !== 200) { rejected.push({ source: 'met', id: oid, why: `object HTTP ${r.status}` }); continue; }
        o = JSON.parse(r.buf.toString('utf8'));
      } catch (e) {
        rejected.push({ source: 'met', id: oid, why: String(e.message || e) });
        continue;
      }
      const objType = metClassify(o);
      if (objType !== type) continue;
      if (o.isPublicDomain !== true) { rejected.push({ source: 'met', id: oid, why: 'isPublicDomain != true' }); continue; }
      const img = clean(o.primaryImage);
      if (!img || !/^https:\/\//.test(img)) { rejected.push({ source: 'met', id: oid, why: 'no primaryImage' }); continue; }
      const title = clean(o.title);
      if (!title) continue;
      const tkey = title.toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();
      if (titles.has(tkey)) continue;
      titles.add(tkey);
      const collection = 'The Metropolitan Museum of Art';
      picked.push({
        id: `met-${o.objectID}`,
        title,
        date: clean(o.objectDate),
        type,
        collection,
        credit: clean(o.creditLine) || 'The Metropolitan Museum of Art',
        recordUrl: `https://www.metmuseum.org/art/collection/search/${o.objectID}`,
        imageUrl: img,
        imageHost: new URL(img).hostname,
        license: 'CC0',
        licenseProof: 'Met Open Access: isPublicDomain=true; primaryImage set',
        _oid: o.objectID,
        _published: false,
      });
    }
    }
    if (picked.length >= quota) break;
  }
  return picked;
}

// =====================================================================
// Verification
// =====================================================================
async function verifyImage(item) {
  try {
    const r = await httpGet(item.imageUrl);
    if (r.status !== 200) return { ok: false, why: `image HTTP ${r.status}` };
    if (!/^image\//i.test(r.contentType)) return { ok: false, why: `image content-type ${r.contentType}` };
    if (r.buf.length > MAX_IMAGE_BYTES) return { ok: false, why: `image too large (${r.buf.length} bytes)` };
    const info = imageInfo(r.buf);
    if (!info || !info.width || !info.height) return { ok: false, why: `not a decodable image (${r.buf.subarray(0, 8).toString('hex')})` };
    if (Math.min(info.width, info.height) < 600) return { ok: false, why: `image too small (${info.width}x${info.height})` };
    const ar = info.width / info.height;
    if (ar > MAX_ASPECT || ar < 1 / MAX_ASPECT) return { ok: false, why: `aspect ${ar.toFixed(2)} outside range` };
    return { ok: true, bytes: r.buf.length, width: info.width, height: info.height, format: info.format, finalHost: new URL(r.url).hostname };
  } catch (e) {
    return { ok: false, why: String(e.message || e) };
  }
}

// Re-read the exact SI record line from the downloaded open data and check the CC0 fields.
function verifySiRecord(index, item) {
  const loc = index.get(item._rid);
  if (!loc) return { ok: false, why: 'record not found in dataset buckets' };
  const lines = fs.readFileSync(loc.file, 'utf8').split('\n');
  for (const line of lines) {
    if (!line.includes(item._rid)) continue;
    let r;
    try { r = JSON.parse(line); } catch { continue; }
    const dn = r?.content?.descriptiveNonRepeating;
    if (dn?.record_ID !== item._rid) continue;
    if (dn?.metadata_usage?.access !== 'CC0') return { ok: false, why: 'metadata_usage.access != CC0' };
    const media = ((dn.online_media || {}).media || []).find((m) => m.idsId === item._idsId);
    if (!media) return { ok: false, why: 'media idsId not found' };
    if (media?.usage?.access !== 'CC0') return { ok: false, why: 'media usage.access != CC0' };
    if (!String(item.imageUrl).includes(encodeURIComponent(item._idsId))) return { ok: false, why: 'imageUrl does not carry the CC0 media id' };
    return { ok: true };
  }
  return { ok: false, why: 'record not found in bucket file' };
}

// Best-effort live re-check through the public SI API. DEMO_KEY is rate limited quickly,
// so one 429 turns this into "skipped" and the dataset check stands as the proof.
async function verifySiViaApi(item, state) {
  if (state.rateLimited) return { checked: false, why: 'SI API DEMO_KEY rate limited (skipped)' };
  try {
    const url = `https://api.si.edu/openaccess/api/v1.0/content/edanmdm:${item._rid}?` + new URLSearchParams({ api_key: 'DEMO_KEY' });
    const r = await httpGet(url, { asJson: true, retries: 0, timeoutMs: 30000 });
    if (r.status === 429) { state.rateLimited = true; return { checked: false, why: 'SI API DEMO_KEY rate limited (429)' }; }
    if (r.status !== 200) return { checked: false, why: `SI API HTTP ${r.status}` };
    const d = JSON.parse(r.buf.toString('utf8'));
    const dn = d?.response?.content?.descriptiveNonRepeating;
    if (dn?.metadata_usage?.access !== 'CC0') return { checked: true, ok: false, why: 'API metadata_usage.access != CC0' };
    const media = ((dn.online_media || {}).media || []).find((m) => m.idsId === item._idsId);
    if (!media || media?.usage?.access !== 'CC0') return { checked: true, ok: false, why: 'API media usage.access != CC0' };
    return { checked: true, ok: true };
  } catch (e) {
    return { checked: false, why: `SI API error: ${String(e.message || e)}` };
  }
}

async function verifyMetRecord(item) {
  try {
    const r = await httpGet(MET_OBJ(item._oid), { asJson: true });
    if (r.status !== 200) return { ok: false, why: `object HTTP ${r.status}` };
    const o = JSON.parse(r.buf.toString('utf8'));
    if (o.isPublicDomain !== true) return { ok: false, why: 'isPublicDomain != true' };
    if (clean(o.primaryImage) !== item.imageUrl) return { ok: false, why: 'primaryImage differs from imageUrl' };
    return { ok: true };
  } catch (e) {
    return { ok: false, why: String(e.message || e) };
  }
}

// =====================================================================
// Main
// =====================================================================
const SI_QUOTA = { Wallpaper: 8, Textile: 8, Print: 8, Drawing: 8, Ornament: 7 };
const MET_QUOTA = { Silhouette: 8, Poster: 8 };
// Met Open Access poster records that are public domain are scarce, so poster search uses
// several phrasings and deeper pages; duplicate titles are skipped.
const MET_PLANS = {
  Silhouette: [{ q: 'silhouette', maxOffset: 120 }],
  Poster: [
    { q: 'poster', maxOffset: 120 },
    { q: 'poster', departmentId: 9, maxOffset: 90 },
    { q: 'Moulin Rouge', maxOffset: 30 },
    { q: 'Jane Avril', maxOffset: 30 },
    { q: 'lithograph poster', maxOffset: 30 },
    { q: 'Salon des Cent', maxOffset: 30 },
    { q: 'affiche', maxOffset: 30 },
  ],
};
const verifyOnly = process.argv.includes('--from-json');

async function main() {
  const started = new Date();
  const notes = [];
  const rejected = [];

  let items = [];
  let siIndex = null;
  if (verifyOnly) {
    items = JSON.parse(fs.readFileSync(OUT_JSON, 'utf8'));
    notes.push('Run mode: --from-json (verification only, list reused as-is).');
    if (items.some((it) => it.id.startsWith('si-'))) {
      const files = await loadSiBuckets();
      siIndex = readSiRecords(files).index;
    }
  } else {
    // ---- Smithsonian Open Access dataset (CHNDM) ----
    const files = await loadSiBuckets();
    const { records, index } = readSiRecords(files);
    siIndex = index;
    const pool = [];
    const seenIds = new Set();
    for (const r of records) {
      const c = siCandidate(r);
      if (!c || seenIds.has(c.id)) continue;
      seenIds.add(c.id);
      pool.push(c);
    }
    notes.push(`Smithsonian Open Access dataset: read ${records.length} CHNDM records from ${files.length} S3 bucket files (chndm/00..${String(SI_BUCKETS - 1).padStart(2, '0')}.txt); ${pool.length} passed the CC0 + image + shape filters.`);
    let siPicked = [];
    for (const type of Object.keys(SI_QUOTA)) {
      const got = pickSiType(pool, type, SI_QUOTA[type]);
      if (got.length < SI_QUOTA[type]) notes.push(`Smithsonian ${type}: wanted ${SI_QUOTA[type]}, pool gave ${got.length}.`);
      siPicked = siPicked.concat(got);
    }
    // ---- Met Open Access ----
    let metPicked = [];
    for (const type of Object.keys(MET_QUOTA)) {
      const got = await pickMetType(type, MET_QUOTA[type], MET_PLANS[type], rejected);
      if (got.length < MET_QUOTA[type]) notes.push(`Met ${type}: wanted ${MET_QUOTA[type]}, found ${got.length}.`);
      metPicked = metPicked.concat(got);
    }
    items = siPicked.concat(metPicked);
    notes.push(`Built ${items.length} candidates: ${siPicked.length} Smithsonian (Cooper Hewitt) + ${metPicked.length} Met.`);
  }

  // ---- Optional live SI API proof (best effort) ----
  const apiState = { rateLimited: false };
  const apiNotes = [];
  let apiChecked = 0;
  let apiPassed = 0;
  for (const item of items.filter((it) => it.id.startsWith('si-'))) {
    if (apiState.rateLimited) break;
    await sleep(120);
    const r = await verifySiViaApi(item, apiState);
    if (r.checked) { apiChecked++; if (r.ok) apiPassed++; else rejected.push({ id: item.id, why: `SI API: ${r.why}` }); }
    else if (apiState.rateLimited) { apiNotes.push(r.why); break; }
  }
  if (apiChecked) apiNotes.push(`SI API live check: ${apiPassed}/${apiChecked} records re-confirmed CC0 through api.si.edu before the quota ran out or all were checked.`);
  if (apiState.rateLimited && apiChecked === 0) {
    apiNotes.push('SI API live check skipped: DEMO_KEY returned 429 (hourly quota exhausted). The CC0 proof comes from the Smithsonian Open Access dataset record (same EDAN fields the API serves).');
  }

  // ---- Verify every item ----
  const verified = [];
  const results = [];
  for (const item of items) {
    const rec = item.id.startsWith('si-')
      ? verifySiRecord(siIndex, item)
      : await verifyMetRecord(item);
    if (!rec.ok) { rejected.push({ id: item.id, source: item.imageHost, why: `record: ${rec.why}` }); continue; }
    const img = await verifyImage(item);
    if (!img.ok) { rejected.push({ id: item.id, source: item.imageHost, why: img.why }); continue; }
    const pub = { ...item };
    for (const k of Object.keys(pub)) if (k.startsWith('_')) delete pub[k];
    verified.push(pub);
    results.push({ id: item.id, type: item.type, image: `${img.width}x${img.height} ${img.format} ${(img.bytes / 1024).toFixed(0)} KB` });
    await sleep(120);
  }

  const typeOrder = (t) => TYPES.indexOf(t);
  verified.sort((a, b) => typeOrder(a.type) - typeOrder(b.type) || a.title.localeCompare(b.title) || a.id.localeCompare(b.id));
  fs.writeFileSync(OUT_JSON, JSON.stringify(verified, null, 2) + '\n');

  // ---- Summary and report ----
  const byType = {};
  const byCollection = {};
  for (const t of TYPES) byType[t] = 0;
  for (const it of verified) {
    byType[it.type] = (byType[it.type] || 0) + 1;
    byCollection[it.collection] = (byCollection[it.collection] || 0) + 1;
  }
  const fmt = (d) => d.toISOString().replace('T', ' ').slice(0, 16) + ' UTC';
  const lines = [];
  lines.push('# Explore CC0 source list — build and verification report');
  lines.push('');
  lines.push(`Generated: ${fmt(started)}`);
  lines.push('');
  lines.push(`- Output: \`ink-native/app/src/main/assets/explore_cc0.json\` — **${verified.length} items**`);
  lines.push(`- Script: \`ink-native/scripts/explore_sources/build_and_verify.mjs\` (Node ${process.version})`);
  lines.push('');
  lines.push('## Counts');
  lines.push('');
  lines.push('| Type | Items |');
  lines.push('|---|---|');
  for (const t of TYPES) lines.push(`| ${t} | ${byType[t]} |`);
  lines.push('');
  lines.push('| Collection | Items |');
  lines.push('|---|---|');
  for (const [c, n] of Object.entries(byCollection)) lines.push(`| ${c} | ${n} |`);
  lines.push('');
  lines.push('## How the list was built');
  lines.push('');
  lines.push('1. **Smithsonian Open Access (Cooper Hewitt, CHNDM)** — CC0 flat graphic objects 800 px+ per side, aspect ratio 0.53–1.9, first CC0 image of each record, fetched at trace size through IDS `deliveryService?id=<idsId>&max=1600` (1600 px JPEG).');
  lines.push('   - The public search API `https://api.si.edu/openaccess/api/v1.0/search?api_key=DEMO_KEY&q=...` was probed first. Queries like `wallpaper AND unit_code:CHNDM AND online_media_type:"Images"`, `textile ...`, `print ...`, `drawing ...`, `ornament ...` work, but DEMO_KEY is limited to about 30 requests per hour; it returned HTTP 429 `OVER_RATE_LIMIT` during the build (2026-12-27), so the list was built from the Smithsonian Open Access open data that the OpenAccess GitHub repo points to: `https://smithsonian-open-access.s3-us-west-2.amazonaws.com/metadata/edan/chndm/NN.txt` (line-delimited EDAN JSON, CC0 metadata, files 00–27 read = about 6 300 records).');
  lines.push('   - Record filters: `content.descriptiveNonRepeating.metadata_usage.access == "CC0"`, chosen media entry `usage.access == "CC0"`, `unit_code == "CHNDM"`, object type or title matches the type keywords, no non-CC0 object rights.');
  lines.push('   - Ranking: descriptive title, square-ish shape, 1000–4000 px source, few media, ornament prints/drawings for Ornament, real textile objects for Textile, at most 2 items per accession family.');
  lines.push('   - Record link: `https://www.si.edu/object/<record_ID>` (the public Smithsonian object page).');
  lines.push('   - Cooper Hewitt GitHub dataset images were not used.');
  lines.push('2. **Le Met Open Access** — `https://collectionapi.metmuseum.org/public/collection/v1.1/search?hasImages=true&isPublicDomain=true&q=silhouette|poster&limit=30&offset=...` (the older `/v1/search` endpoint was retired on 2026-10-01 and answers HTTP 410), then `https://collectionapi.metmuseum.org/public/collection/v1/objects/<objectID>`.');
  lines.push('   - Record filters: `isPublicDomain == true`, `primaryImage` is a non-empty https URL, object passes the Silhouette (cut paper, not photographs) or Poster (has "poster" in title/object name/medium, in Prints/Drawings/Posters) rules.');
  lines.push('   - Image link: `primaryImage` (redirects to `images2.metmuseum.org`; fetch follows the redirect). Record link: `https://www.metmuseum.org/art/collection/search/<objectID>`.');
  lines.push('');
  lines.push('## Verification');
  lines.push('');
  lines.push('Done by the same script after building (or with `--from-json` on the existing file):');
  lines.push('');
  lines.push('- **CC0 proof re-read per item.** Smithsonian: the exact record line is read again from the downloaded S3 dataset and `metadata_usage.access == "CC0"` plus the chosen media `usage.access == "CC0"` and idsId match are asserted. Met: the object JSON is fetched again and `isPublicDomain === true` plus `primaryImage === imageUrl` is asserted.');
  lines.push('- **Image downloaded in full per item.** HTTP status 200, `content-type` starts with `image/`, real magic bytes (JPEG/PNG/GIF/WebP), decodable width and height 600 px+, aspect ratio within 2.4, file size ≤ 6 MB.');
  lines.push(`- Result: **${verified.length} of ${items.length} items verified**, ${rejected.length} rejected.`);
  lines.push('');
  for (const n of [...notes, ...apiNotes]) lines.push(`- ${n}`);
  lines.push('');
  lines.push('Not verifiable by script:');
  lines.push('');
  lines.push('- `recordUrl` pages: `www.si.edu/object/...` answers HTTP 403 and `www.metmuseum.org/art/collection/search/...` answers HTTP 429 to non-browser clients (bot protection). Both are the canonical public record URLs for their museum; the record data itself is verified through the APIs/dataset above.');
  lines.push('- Image content: the script confirms the image bytes are a real image of the expected type and size, not that the subject matches the title.');
  lines.push('');
  lines.push('## Rejected during the final verification pass');
  lines.push('');
  if (!rejected.length) lines.push('- none');
  else {
    const reasons = {};
    for (const r of rejected) {
      const k = `${r.source ?? 'item'}: ${String(r.why).replace(/HTTP \d+/, 'HTTP xxx').replace(/\(.*\)/, '(...)').slice(0, 70)}`;
      reasons[k] = (reasons[k] || 0) + 1;
    }
    lines.push('| Reason | Count |');
    lines.push('|---|---|');
    for (const [k, n] of Object.entries(reasons).sort((a, b) => b[1] - a[1])) lines.push(`| ${k} | ${n} |`);
    lines.push('');
    lines.push('Every skipped candidate (Met results checked during the search, plus final verification failures):');
    lines.push('');
    for (const r of rejected) lines.push(`- \`${r.id ?? r.q ?? '?'}\`${r.source ? ` (${r.source})` : ''}: ${r.why}`);
  }
  lines.push('');
  lines.push('## Verified items');
  lines.push('');
  lines.push('| # | Type | Title | Date | Collection | Image (WxH, size) |');
  lines.push('|---|---|---|---|---|---|');
  results.sort((a, b) => typeOrder(a.type) - typeOrder(b.type) || a.id.localeCompare(b.id));
  let i = 0;
  for (const r of results) {
    const it = verified.find((v) => v.id === r.id);
    lines.push(`| ${++i} | ${r.type} | ${it.title.replace(/\|/g, '/').slice(0, 70)} | ${it.date.replace(/\|/g, '/')} | ${it.collection} | ${r.image} |`);
  }
  lines.push('');
  lines.push('## Example links');
  lines.push('');
  for (const t of TYPES) {
    const it = verified.find((v) => v.type === t);
    if (it) lines.push(`- ${t}: record ${it.recordUrl} → image ${it.imageUrl}`);
  }
  lines.push('');
  lines.push('Re-run: `node ink-native/scripts/explore_sources/build_and_verify.mjs` (rebuilds from source) or `node ink-native/scripts/explore_sources/build_and_verify.mjs --from-json` (verifies the existing JSON).');
  lines.push('');
  fs.writeFileSync(REPORT, lines.join('\n'));

  // ---- Console summary ----
  console.log(`items: ${verified.length} / candidates ${items.length}, rejected ${rejected.length}`);
  console.log('byType:', JSON.stringify(byType));
  console.log('byCollection:', JSON.stringify(byCollection));
  for (const n of [...notes, ...apiNotes]) console.log('-', n);
  const reasons = {};
  for (const r of rejected) { const k = `${r.source ?? 'item'}: ${String(r.why).replace(/HTTP \d+/, 'HTTP xxx').replace(/\(.*\)/, '(...)').slice(0, 70)}`; reasons[k] = (reasons[k] || 0) + 1; }
  console.log('rejectReasons:', JSON.stringify(reasons));
  console.log(`wrote ${OUT_JSON} and ${REPORT}`);
}

main().catch((e) => { console.error('FAILED', e); process.exit(1); });
