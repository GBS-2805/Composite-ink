import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{a as r,d as i,i as a,n as o,p as s,r as c,s as l,t as u}from"./dist-CB4dTKNr.js";var d=e(n(),1),f=t(),p=`relative h-full w-full overflow-hidden`,m=`absolute inset-0 block h-full w-full`,ee=[`full`,`left`,`right`,`center`],te={glass:[0,0,0,0],chrome:[1,0,0,0]},ne=24,h=160,g=4,re=3.1,_=2.75,ie=[1,.5],v=1,y=[2.7,3.9,5.6,8.1,11.6],b=[.26,.23,.2,.17,.14],ae=[1,1.3,1.8,2.6,3.6],oe=[1,.8,.52,.32,.2],x=y.length,S={plus:0,dots:1},se=8,ce=[[.37,.61],[.83,.12],[.21,.88],[.66,.44],[.05,.27]],le=4,C=2.6,ue=4,de=[[.2,-.78],[-.72,.02],[.58,-.06],[-.24,.62],[.8,.3]],w=[.84,.62,.44,.28,.14],T=[[.98,.78],[.9,.7],[.84,.64],[.8,.6],[.76,.56]],E=Math.PI*2,fe=`
struct Frame {
  view: vec4f,
  eye: vec4f,
  forward: vec4f,
  right: vec4f,
  up: vec4f,
  shard: vec4f,
  accent: vec4f,
  marker: vec4f,
  surface: vec4f,
}

struct Layer {
  view: vec4f,
  look: vec4f,
}

struct VertexOut {
  @builtin(position) position: vec4f,
  @location(0) @interpolate(flat, first) center: vec4f,
  @location(1) @interpolate(flat, first) axis: vec4f,
  @location(2) @interpolate(flat, first) normal: vec4f,
  @location(3) @interpolate(flat, first) p01: vec4f,
  @location(4) @interpolate(flat, first) p23: vec4f,
  @location(5) @interpolate(flat, first) p4: vec4f,
  @location(6) @interpolate(flat, first) topA: vec4f,
  @location(7) @interpolate(flat, first) topB: vec4f,
  @location(8) @interpolate(flat, first) topC: vec4f,
  @location(9) @interpolate(flat, first) bottomA: vec4f,
  @location(10) @interpolate(flat, first) bottomB: vec4f,
  @location(11) @interpolate(flat, first) bottomC: vec4f,
}

struct FragmentOut {
  @location(0) color: vec4f,
  @builtin(frag_depth) depth: f32,
}

@group(0) @binding(0) var<uniform> scene: Frame;
@group(0) @binding(1) var<storage, read> shards: array<vec4f>;
@group(0) @binding(2) var<uniform> layerInfo: Layer;

fn project(world: vec3f) -> vec3f {
  let offset = world - scene.eye.xyz;
  let depth = max(dot(offset, scene.forward.xyz), 0.05);
  let x = dot(offset, scene.right.xyz);
  let y = dot(offset, scene.up.xyz);
  return vec3f(layerInfo.view.x * 0.5 + x * layerInfo.view.z / depth, layerInfo.view.y * 0.5 - y * layerInfo.view.z / depth, depth);
}

@vertex
fn vs_main(@builtin(vertex_index) vertexIndex: u32, @builtin(instance_index) instance: u32) -> VertexOut {
  let index = instance * 6u;
  let a = shards[index];
  let b = shards[index + 1u];
  let c = shards[index + 2u];
  let d = shards[index + 3u];
  let e = shards[index + 4u];
  let f = shards[index + 5u];
  let center = a.xyz;
  let size = a.w;
  let axis = normalize(b.xyz);
  let normal = normalize(c.xyz);
  let side = normalize(cross(normal, axis));

  var out: VertexOut;
  let middle = project(center);
  if (middle.z < 0.35 || size <= 0.0) {
    out.position = vec4f(2.0, 2.0, 0.5, 1.0);
    return out;
  }

  let count = i32(f.z);
  let points = array<vec2f, 5>(d.xy, d.zw, e.xy, e.zw, f.xy);
  var low = vec2f(1e9);
  var high = vec2f(-1e9);
  var tops = array<vec2f, 5>(vec2f(0.0), vec2f(0.0), vec2f(0.0), vec2f(0.0), vec2f(0.0));
  var bottoms = array<vec2f, 5>(vec2f(0.0), vec2f(0.0), vec2f(0.0), vec2f(0.0), vec2f(0.0));
  for (var i = 0; i < 5; i += 1) {
    let corner = points[min(i, count - 1)];
    let onPlate = center + (axis * corner.x + side * corner.y) * size;
    let top = project(onPlate + normal * b.w * size);
    let bottom = project(onPlate - normal * b.w * size);
    tops[i] = top.xy;
    bottoms[i] = bottom.xy;
    low = min(low, min(top.xy, bottom.xy));
    high = max(high, max(top.xy, bottom.xy));
  }
  low -= vec2f(2.0);
  high += vec2f(2.0);
  let corners = array<vec2f, 6>(vec2f(0.0, 0.0), vec2f(1.0, 0.0), vec2f(0.0, 1.0), vec2f(0.0, 1.0), vec2f(1.0, 0.0), vec2f(1.0, 1.0));
  let pixel = mix(low, high, corners[vertexIndex]);
  out.position = vec4f(pixel.x / layerInfo.view.x * 2.0 - 1.0, 1.0 - pixel.y / layerInfo.view.y * 2.0, 0.5, 1.0);
  out.center = a;
  out.axis = vec4f(axis, b.w);
  out.normal = vec4f(normal, c.w);
  out.p01 = d;
  out.p23 = e;
  out.p4 = f;
  out.topA = vec4f(tops[0], tops[1]);
  out.topB = vec4f(tops[2], tops[3]);
  out.topC = vec4f(tops[4], 0.0, 0.0);
  out.bottomA = vec4f(bottoms[0], bottoms[1]);
  out.bottomB = vec4f(bottoms[2], bottoms[3]);
  out.bottomC = vec4f(bottoms[4], 0.0, 0.0);
  return out;
}

fn cross2(a: vec2f, b: vec2f) -> f32 {
  return a.x * b.y - a.y * b.x;
}

fn outlineCoverage(p: vec2f, points: array<vec2f, 5>, count: i32) -> f32 {
  var area = 0.0;
  for (var i = 0; i < 5; i += 1) {
    if (i < count) {
      area += cross2(points[i], points[(i + 1) % count]);
    }
  }
  let orient = select(-1.0, 1.0, area > 0.0);
  var distance = -1e9;
  for (var i = 0; i < 5; i += 1) {
    if (i < count) {
      let a = points[i];
      let edge = points[(i + 1) % count] - a;
      let span = length(edge);
      if (span > 1e-4) {
        let n = vec2f(edge.y, -edge.x) * (orient / span);
        distance = max(distance, dot(p - a, n));
      }
    }
  }
  return clamp(0.5 - distance, 0.0, 1.0);
}

struct Prism {
  points: array<vec2f, 5>,
  count: i32,
  half: f32,
}

struct Hit {
  near: f32,
  far: f32,
  normal: vec3f,
}

fn plane(prism: Prism, k: i32) -> vec4f {
  if (k == 0) { return vec4f(0.0, 0.0, 1.0, prism.half); }
  if (k == 1) { return vec4f(0.0, 0.0, -1.0, prism.half); }
  let a = prism.points[k - 2];
  let b = prism.points[(k - 1) % prism.count];
  let edge = b - a;
  let n = normalize(vec2f(edge.y, -edge.x));
  return vec4f(n, 0.0, dot(n, a));
}

fn trace(prism: Prism, ro: vec3f, rd: vec3f) -> Hit {
  var hit: Hit;
  hit.near = -1e9;
  hit.far = 1e9;
  hit.normal = vec3f(0.0, 0.0, 1.0);
  for (var k = 0; k < 7; k += 1) {
    if (k < prism.count + 2) {
      let p = plane(prism, k);
      let denom = dot(p.xyz, rd);
      let gap = p.w - dot(p.xyz, ro);
      if (abs(denom) < 1e-7) {
        if (gap < 0.0) { hit.far = -1e9; }
      } else {
        let t = gap / denom;
        if (denom < 0.0) {
          if (t > hit.near) {
            hit.near = t;
            hit.normal = p.xyz;
          }
        } else if (t < hit.far) {
          hit.far = t;
        }
      }
    }
  }
  return hit;
}

fn exitFrom(prism: Prism, ro: vec3f, rd: vec3f) -> vec4f {
  var best = 1e9;
  var normal = vec3f(0.0, 0.0, -1.0);
  for (var k = 0; k < 7; k += 1) {
    if (k < prism.count + 2) {
      let p = plane(prism, k);
      let denom = dot(p.xyz, rd);
      if (denom > 1e-6) {
        let t = (p.w - dot(p.xyz, ro)) / denom;
        if (t < best) {
          best = t;
          normal = p.xyz;
        }
      }
    }
  }
  return vec4f(normal, max(best, 0.0));
}

fn rectLight(r: vec3f, dir: vec3f, across: vec3f, extent: vec2f, soft: f32) -> f32 {
  let facing = dot(r, dir);
  if (facing <= 0.0) { return 0.0; }
  let up = cross(dir, across);
  let u = dot(r, across) / facing;
  let v = dot(r, up) / facing;
  let a = 1.0 - smoothstep(extent.x - soft, extent.x + soft, abs(u));
  let b = 1.0 - smoothstep(extent.y - soft, extent.y + soft, abs(v));
  return a * b;
}

const KEY_DIR = vec3f(-0.28, 0.72, 0.64) / length(vec3f(-0.28, 0.72, 0.64));
const KEY_ACROSS = vec3f(0.92, 0.0, 0.4) / length(vec3f(0.92, 0.0, 0.4));
const LEFT_DIR = vec3f(-0.86, 0.12, 0.5) / length(vec3f(-0.86, 0.12, 0.5));
const LEFT_ACROSS = vec3f(0.5, 0.0, 0.86) / length(vec3f(0.5, 0.0, 0.86));
const RIM_DIR = vec3f(0.78, 0.22, -0.58) / length(vec3f(0.78, 0.22, -0.58));
const RIM_ACROSS = vec3f(0.6, 0.0, 0.8) / length(vec3f(0.6, 0.0, 0.8));
const TOP_DIR = vec3f(0.05, 0.94, -0.33) / length(vec3f(0.05, 0.94, -0.33));
const TOP_ACROSS = vec3f(1.0, 0.0, 0.0);

fn lobe(r: vec3f, dir: vec3f, width: f32) -> f32 {
  return exp((dot(r, dir) - 1.0) / (width * width));
}

fn studio(r: vec3f, soft: f32, accent: vec3f, ink: vec3f) -> vec3f {
  let sky = clamp(r.y * 0.5 + 0.5, 0.0, 1.0);
  var col = mix(ink * 0.03, ink * 0.12 + accent * 0.03, smoothstep(0.25, 0.95, sky));
  col += mix(ink, vec3f(1.0), 0.6) * lobe(r, KEY_DIR, 0.38) * 3.6;
  col += mix(accent, vec3f(1.0), 0.2) * lobe(r, RIM_DIR, 0.34) * 3.4;
  col += vec3f(1.0, 0.98, 1.0) * rectLight(r, LEFT_DIR, LEFT_ACROSS, vec2f(0.12, 0.8), 0.08 + soft) * 3.2;
  col += vec3f(1.0, 0.98, 1.0) * rectLight(r, TOP_DIR, TOP_ACROSS, vec2f(0.9, 0.1), 0.08 + soft) * 2.6;
  return col;
}

fn studioLight(r: vec3f, soft: f32, accent: vec3f) -> vec3f {
  let ground = vec3f(0.2, 0.2, 0.23);
  let skyTone = vec3f(0.97, 0.97, 0.99);
  var col = mix(ground, skyTone, smoothstep(-0.08 - soft, 0.16 + soft, r.y));
  col = mix(col, vec3f(0.55, 0.55, 0.6), lobe(r, vec3f(0.0, -1.0, 0.0), 0.5) * 0.4);
  col += vec3f(0.4) * rectLight(r, KEY_DIR, KEY_ACROSS, vec2f(0.46, 0.3), 0.07 + soft);
  col -= vec3f(0.55) * rectLight(r, LEFT_DIR, LEFT_ACROSS, vec2f(0.1, 0.85), 0.05 + soft);
  col -= vec3f(0.45) * rectLight(r, RIM_DIR, RIM_ACROSS, vec2f(0.12, 0.9), 0.05 + soft);
  return clamp(col, vec3f(0.05), vec3f(1.2));
}

fn schlick(cosine: f32, f0: f32) -> f32 {
  return f0 + (1.0 - f0) * pow(1.0 - clamp(cosine, 0.0, 1.0), 5.0);
}

fn rayFor(pixel: vec2f) -> vec3f {
  let x = pixel.x - layerInfo.view.x * 0.5;
  let y = layerInfo.view.y * 0.5 - pixel.y;
  return normalize(scene.forward.xyz * layerInfo.view.z + scene.right.xyz * x + scene.up.xyz * y);
}

struct Surface {
  coverage: f32,
  color: vec3f,
  alpha: f32,
  depth: f32,
}

fn shade(pixel: vec2f, in: VertexOut) -> Surface {
  let center = in.center.xyz;
  let size = in.center.w;
  let axis = in.axis.xyz;
  let plateNormal = in.normal.xyz;
  let side = normalize(cross(plateNormal, axis));
  var prism: Prism;
  prism.points = array<vec2f, 5>(in.p01.xy, in.p01.zw, in.p23.xy, in.p23.zw, in.p4.xy);
  prism.count = i32(in.p4.z);
  prism.half = in.axis.w;

  let eye = scene.eye.xyz;
  let toLocal = mat3x3f(axis.x, side.x, plateNormal.x, axis.y, side.y, plateNormal.y, axis.z, side.z, plateNormal.z);
  let fromLocal = mat3x3f(axis, side, plateNormal);
  let origin = toLocal * (eye - center) / size;

  let rd = rayFor(pixel);
  let ray = toLocal * rd;
  let denom = dot(ray, vec3f(0.0, 0.0, 1.0));
  let flatT = -origin.z / select(denom, 1e-4, abs(denom) < 1e-4);
  let flatPoint = origin.xy + ray.xy * flatT;
  let footprint = max(length(fwidth(flatPoint)) * 0.7, 1e-4);
  let softBase = clamp(length(fwidth(reflect(rd, plateNormal))) * 0.5, 0.0, 0.5);

  let primary = trace(prism, origin, ray);
  let tops = array<vec2f, 5>(in.topA.xy, in.topA.zw, in.topB.xy, in.topB.zw, in.topC.xy);
  let bottoms = array<vec2f, 5>(in.bottomA.xy, in.bottomA.zw, in.bottomB.xy, in.bottomB.zw, in.bottomC.xy);
  let coverage = max(outlineCoverage(pixel, tops, prism.count), outlineCoverage(pixel, bottoms, prism.count));

  var surface: Surface;
  let facing = select(-1.0, 1.0, origin.z > 0.0);
  let capT = (facing * prism.half - origin.z) / select(ray.z, -1e-4 * facing, abs(ray.z) < 1e-4);
  let missed = primary.near > primary.far;
  let hitT = select(primary.near, capT, missed);
  let hitNormal = select(primary.normal, vec3f(0.0, 0.0, facing), missed);
  surface.coverage = select(0.0, coverage, hitT > 0.0);
  surface.color = vec3f(0.0);
  surface.alpha = 0.0;
  surface.depth = 1.0;
  if (surface.coverage <= 0.0) { return surface; }
  let mainRay = ray;

  let local = origin + mainRay * hitT;
  let worldRay = fromLocal * mainRay;
  let viewDepth = max(hitT * size * dot(worldRay, scene.forward.xyz), 0.05);
  surface.depth = clamp(1.0 - 0.3 / viewDepth, 0.0, 1.0);

  let radius = max(prism.half * 1.15, footprint * 2.5);
  var n = hitNormal;
  var bevel = 0.0;
  if (abs(n.z) > 0.5) {
    var gap = 1e9;
    for (var k = 2; k < 7; k += 1) {
      if (k < prism.count + 2) {
        let p = plane(prism, k);
        gap = min(gap, p.w - dot(p.xy, local.xy));
      }
    }
    var toward = vec2f(0.0);
    for (var k = 2; k < 7; k += 1) {
      if (k < prism.count + 2) {
        let p = plane(prism, k);
        let g = p.w - dot(p.xy, local.xy);
        toward += p.xy * exp(-(g - gap) / (radius * 0.35));
      }
    }
    toward = normalize(toward);
    bevel = clamp(1.0 - gap / radius, 0.0, 1.0);
    let angle = bevel * bevel * 0.7853982;
    n = normalize(n * cos(angle) + vec3f(toward, 0.0) * sin(angle));
  } else {
    let gap = prism.half - abs(local.z);
    bevel = clamp(1.0 - gap / radius, 0.0, 1.0);
    let angle = bevel * bevel * 0.7853982;
    n = normalize(n * cos(angle) + vec3f(0.0, 0.0, sign(local.z)) * sin(angle));
  }
  let bendRate = 1.8 / max(radius / footprint, 1.0);
  let normal = normalize(fromLocal * n);
  let view = -worldRay;
  let reflected = reflect(worldRay, normal);
  let soft = softBase + bendRate * smoothstep(0.0, 0.25, bevel) * 1.2 + clamp(footprint * 0.6, 0.0, 0.5);
  let ndv = clamp(dot(normal, view), 0.0, 1.0);

  let accent = scene.accent.rgb;
  let base = scene.shard.rgb;
  let world = center + fromLocal * local * size;
  let height = clamp(0.5 + world.y * 0.45, 0.0, 1.0);
  let tone = mix(accent, base, height);
  let body = mix(tone, mix(base, accent, 0.5), in.normal.w * 0.3);
  let mode = scene.surface.x;
  let lightMode = scene.up.w > 0.5;
  let wrap = clamp(dot(normal, KEY_DIR) * 0.5 + 0.5, 0.0, 1.0);

  var color = vec3f(0.0);
  var alpha = 1.0;
  let chrome = mode > 0.5;
  if (lightMode) {
    let env = studioLight(reflected, soft, accent);
    if (chrome) {
      color = env * mix(body, vec3f(1.0), 0.6);
    } else {
      let fresnel = schlick(ndv, 0.05);
      let diffuse = clamp(dot(normal, KEY_DIR) * 0.5 + 0.5, 0.0, 1.0);
      alpha = clamp(0.32 + fresnel * 0.5 + (1.0 - abs(n.z)) * 0.5, 0.0, 1.0);
      color = mix(body, vec3f(1.0), 0.15) * (0.5 + 0.4 * diffuse) * alpha + (env - vec3f(0.78)) * fresnel * 0.8;
    }
  } else if (chrome) {
    let env = studio(reflected, soft, accent, body);
    color = env * mix(body, vec3f(1.0), 0.55) * 0.9 + body * 0.02;
  } else {
    let fresnel = schlick(ndv, 0.04);
    let env = studio(reflected, soft, accent, body);
    var light = vec3f(0.0);
    var cursor = local;
    var direction = toLocal * refract(worldRay, normal, 1.0 / 1.5);
    var travelled = 0.0;
    var carry = 1.0 - fresnel;
    var through = 0.0;
    for (var bounce = 0; bounce < 3; bounce += 1) {
      let outlet = exitFrom(prism, cursor, direction);
      travelled += outlet.w;
      cursor = cursor + direction * outlet.w;
      let outward = outlet.xyz;
      let escaped = refract(direction, -outward, 1.5);
      if (dot(escaped, escaped) > 0.0) {
        let leave = schlick(dot(direction, outward), 0.04);
        let worldOut = normalize(fromLocal * escaped);
        let absorb = exp(-(vec3f(1.0) - body) * travelled * size * 22.0);
        let straight = smoothstep(0.97, 0.999, dot(worldOut, worldRay));
        let energy = carry * (1.0 - leave);
        light += studio(worldOut, soft * 2.0 + 0.04, accent, body) * absorb * energy * (1.0 - straight) * 2.0;
        through += energy * straight * (absorb.r + absorb.g + absorb.b) / 3.0;
        carry *= leave;
      }
      direction = reflect(direction, outward);
    }
    let edge = max(pow(1.0 - abs(n.z), 1.2), bevel * bevel * 0.85);
    let glow = mix(mix(body, accent, 0.35), vec3f(1.0), 0.28) * edge * (0.35 + 0.45 * wrap);
    color = env * fresnel * 0.85 + light * (1.0 - smoothstep(0.0, 0.6, bevel)) + body * 0.02 + glow;
    alpha = clamp(1.0 - through + edge * 0.25, 0.0, 1.0);
  }

  color *= select(1.3, 1.0, lightMode);
  let haze = smoothstep(3.5, 12.0, viewDepth) * layerInfo.look.x;
  let hazeColor = select(mix(base, accent, 0.5) * 0.3, mix(base, vec3f(1.0), 0.72), lightMode);
  color = mix(color, hazeColor * alpha + color * 0.3, haze);
  let flash = in.p4.w;
  color += mix(accent, vec3f(1.0), 0.35) * flash * select(0.5, 0.0, lightMode) * max(alpha, 0.35);
  alpha = max(alpha, flash * 0.45 * select(1.0, 0.0, lightMode));
  surface.color = color;
  surface.alpha = alpha;
  return surface;
}

@fragment
fn fs_solid(in: VertexOut) -> FragmentOut {
  let surface = shade(in.position.xy, in);
  if (surface.coverage < 0.999 || surface.alpha < 0.6) { discard; }
  var out: FragmentOut;
  out.color = vec4f(surface.color, surface.alpha);
  out.depth = surface.depth;
  return out;
}

@fragment
fn fs_edge(in: VertexOut) -> FragmentOut {
  let surface = shade(in.position.xy, in);
  if (surface.coverage <= 0.001 || (surface.coverage >= 0.9996 && surface.alpha >= 0.62)) { discard; }
  var out: FragmentOut;
  out.color = vec4f(surface.color, surface.alpha) * surface.coverage;
  out.depth = surface.depth;
  return out;
}
`,D=`
struct ScreenOut {
  @builtin(position) position: vec4f,
  @location(0) uv: vec2f,
}

@vertex
fn vs_screen(@builtin(vertex_index) index: u32) -> ScreenOut {
  var corners = array<vec2f, 3>(vec2f(-1.0, -1.0), vec2f(3.0, -1.0), vec2f(-1.0, 3.0));
  var coords = array<vec2f, 3>(vec2f(0.0, 1.0), vec2f(2.0, 1.0), vec2f(0.0, -1.0));
  var out: ScreenOut;
  out.position = vec4f(corners[index], 0.0, 1.0);
  out.uv = coords[index];
  return out;
}
`,O=`${D}
struct Spread { texel: vec4f }
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var linearSampler: sampler;
@group(0) @binding(2) var<uniform> spreadInfo: Spread;

@fragment
fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let sigma = max(spreadInfo.texel.z, 0.3);
  let reach = min(i32(ceil(sigma * 2.6)), 20);
  var total = textureSampleLevel(source, linearSampler, uv, 0.0);
  var weight = 1.0;
  for (var i = 1; i <= reach; i += 1) {
    let w = exp(-f32(i * i) / (2.0 * sigma * sigma));
    let o = spreadInfo.texel.xy * f32(i);
    total += (textureSampleLevel(source, linearSampler, uv + o, 0.0) + textureSampleLevel(source, linearSampler, uv - o, 0.0)) * w;
    weight += 2.0 * w;
  }
  return total / weight;
}
`,k=`${D}
struct Shade {
  info: vec4f,
  more: vec4f,
}
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var depthMap: texture_depth_2d;
@group(0) @binding(2) var<uniform> shadeInfo: Shade;

@fragment
fn fs_main(@builtin(position) pixel: vec4f) -> @location(0) vec4f {
  let bounds = vec2i(textureDimensions(source)) - vec2i(1);
  let here = vec2i(pixel.xy);
  let color = textureLoad(source, here, 0);
  if (color.a <= 0.002 || shadeInfo.info.z <= 0.0) { return color; }
  let depth = textureLoad(depthMap, here, 0);
  let east = textureLoad(depthMap, clamp(here + vec2i(1, 0), vec2i(0), bounds), 0);
  let west = textureLoad(depthMap, clamp(here - vec2i(1, 0), vec2i(0), bounds), 0);
  let south = textureLoad(depthMap, clamp(here + vec2i(0, 1), vec2i(0), bounds), 0);
  let north = textureLoad(depthMap, clamp(here - vec2i(0, 1), vec2i(0), bounds), 0);
  let limit = shadeInfo.more.x * 0.5;
  let slopeX = clamp(select(east - depth, depth - west, abs(depth - west) < abs(east - depth)), -limit, limit);
  let slopeY = clamp(select(south - depth, depth - north, abs(depth - north) < abs(south - depth)), -limit, limit);
  var occlusion = 0.0;
  for (var i = 1; i <= 12; i += 1) {
    let offset = -shadeInfo.info.xy * f32(i);
    let probe = clamp(vec2i(pixel.xy + offset), vec2i(0), bounds);
    let other = textureLoad(depthMap, probe, 0);
    let expected = depth + slopeX * offset.x + slopeY * offset.y;
    let closer = smoothstep(shadeInfo.more.x * 0.6, shadeInfo.more.x * 2.4, expected - other);
    let reach = 1.0 - f32(i - 1) / 12.0;
    occlusion = max(occlusion, closer * reach * reach);
  }
  return vec4f(color.rgb * (1.0 - occlusion * shadeInfo.info.z), color.a);
}
`,pe=`${D}
struct Blend { info: vec4f }
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var linearSampler: sampler;
@group(0) @binding(2) var<uniform> mixInfo: Blend;

@fragment
fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  return textureSampleLevel(source, linearSampler, uv, 0.0) * mixInfo.info.x;
}
`,me=`
struct Frame {
  view: vec4f,
  eye: vec4f,
  forward: vec4f,
  right: vec4f,
  up: vec4f,
  shard: vec4f,
  accent: vec4f,
  marker: vec4f,
  surface: vec4f,
}

struct MarkerOut {
  @builtin(position) position: vec4f,
  @location(0) local: vec2f,
  @location(1) @interpolate(flat, first) shape: vec4f,
  @location(2) @interpolate(flat, first) light: vec4f,
}

@group(0) @binding(0) var<uniform> scene: Frame;
@group(0) @binding(1) var<storage, read> markers: array<vec4f>;

@vertex
fn vs_main(@builtin(vertex_index) vertexIndex: u32, @builtin(instance_index) instance: u32) -> MarkerOut {
  let a = markers[instance * 2u];
  let b = markers[instance * 2u + 1u];
  let offset = a.xyz - scene.eye.xyz;
  let depth = max(dot(offset, scene.forward.xyz), 0.05);
  let center = vec2f(
    scene.view.x * 0.5 + dot(offset, scene.right.xyz) * scene.view.z / depth,
    scene.view.y * 0.5 - dot(offset, scene.up.xyz) * scene.view.z / depth,
  );
  let pixel = scene.marker.y;
  let size = scene.marker.z * clamp(sqrt(scene.marker.w / depth), 0.6, 1.3) * b.z;
  let blur = min(scene.forward.w * abs(1.0 - scene.eye.w / depth), scene.right.w) * 0.18;
  let frame = b.y;
  let reach = select(size, size * 2.6, frame > 0.001) + blur + 1.5 * pixel;
  let corners = array<vec2f, 6>(vec2f(-1.0, -1.0), vec2f(1.0, -1.0), vec2f(-1.0, 1.0), vec2f(-1.0, 1.0), vec2f(1.0, -1.0), vec2f(1.0, 1.0));
  let corner = corners[vertexIndex % 6u] * reach;
  var out: MarkerOut;
  if (depth < 0.35 || a.w <= 0.002) {
    out.position = vec4f(2.0, 2.0, 0.5, 1.0);
    return out;
  }
  let at = center + corner;
  out.position = vec4f(at.x / scene.view.x * 2.0 - 1.0, 1.0 - at.y / scene.view.y * 2.0, 0.5, 1.0);
  out.local = corner;
  out.shape = vec4f(size, blur, frame, pixel);
  out.light = vec4f(b.x, a.w, 0.0, 0.0);
  return out;
}

fn bar(value: f32, edge: f32, soft: f32) -> f32 {
  return clamp((edge - value) / soft + 0.5, 0.0, 1.0);
}

@fragment
fn fs_main(in: MarkerOut) -> @location(0) vec4f {
  let size = in.shape.x;
  let blur = in.shape.y;
  let frame = in.shape.z;
  let pixel = in.shape.w;
  let q = abs(in.local);
  let soft = 1.0 + blur;
  let thick = 0.6 * pixel + blur * 0.5;
  let energy = (0.6 * pixel) / thick;
  var cover = 0.0;
  if (scene.marker.x < 0.5) {
    let across = bar(q.x, size, soft) * bar(q.y, thick, soft);
    let down = bar(q.y, size, soft) * bar(q.x, thick, soft);
    cover = max(across, down) * energy;
  } else {
    cover = bar(length(in.local), size * 0.42 + blur * 0.3, soft) * mix(1.0, energy, 0.6);
  }
  if (frame > 0.001) {
    let edge = size * 2.3;
    let span = edge * 0.45;
    let line = 0.5 * pixel;
    let sides = bar(abs(q.x - edge), line, 1.0) * bar(edge - span - q.y, 0.0, 1.0) * bar(q.y - edge - line, 0.0, 1.0);
    let caps = bar(abs(q.y - edge), line, 1.0) * bar(edge - span - q.x, 0.0, 1.0) * bar(q.x - edge - line, 0.0, 1.0);
    cover = max(cover, max(sides, caps) * frame * 0.85);
  }
  let glow = in.light.x;
  let fade = in.light.y;
  let tint = mix(scene.shard.rgb, scene.accent.rgb, 0.4);
  if (scene.up.w > 0.5) {
    let ink = (1.0 - exp(-glow * 1.6)) * 0.85 * cover * fade;
    return vec4f(mix(tint, scene.accent.rgb, 0.5) * 0.55 * ink, ink);
  }
  let light = cover * glow * fade;
  let color = (1.0 - exp(-mix(tint, vec3f(1.0), 0.35) * light * 1.6)) * 1.4;
  return vec4f(color, max(max(color.r, color.g), color.b) * 0.8);
}
`,he=`${D}
struct Bloom { texel: vec4f }
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var linearSampler: sampler;
@group(0) @binding(2) var<uniform> bloom: Bloom;

fn bright(uv: vec2f) -> vec3f {
  let color = textureSampleLevel(source, linearSampler, uv, 0.0).rgb;
  let peak = max(max(color.r, color.g), color.b);
  return color * smoothstep(bloom.texel.z, bloom.texel.z + bloom.texel.w, peak);
}

@fragment
fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let o = bloom.texel.xy;
  let total = bright(uv + vec2f(o.x, o.y)) + bright(uv + vec2f(-o.x, o.y)) + bright(uv + vec2f(o.x, -o.y)) + bright(uv - o);
  return vec4f(total * 0.25, 0.0);
}
`,ge=`${D}
struct Bloom { texel: vec4f }
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var linearSampler: sampler;
@group(0) @binding(2) var<uniform> bloom: Bloom;

@fragment
fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let o = bloom.texel.xy;
  var color = textureSampleLevel(source, linearSampler, uv, 0.0) * 0.25;
  color += textureSampleLevel(source, linearSampler, uv + vec2f(o.x, o.y), 0.0) * 0.1875;
  color += textureSampleLevel(source, linearSampler, uv + vec2f(-o.x, o.y), 0.0) * 0.1875;
  color += textureSampleLevel(source, linearSampler, uv + vec2f(o.x, -o.y), 0.0) * 0.1875;
  color += textureSampleLevel(source, linearSampler, uv - o, 0.0) * 0.1875;
  return color;
}
`,_e=`${D}
struct Bloom { texel: vec4f }
@group(0) @binding(0) var source: texture_2d<f32>;
@group(0) @binding(1) var linearSampler: sampler;
@group(0) @binding(2) var<uniform> bloom: Bloom;

@fragment
fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let delta = bloom.texel.xy;
  var color = textureSampleLevel(source, linearSampler, uv, 0.0) * 0.181862;
  color += (textureSampleLevel(source, linearSampler, uv + delta * 1.423135, 0.0) + textureSampleLevel(source, linearSampler, uv - delta * 1.423135, 0.0)) * 0.284316;
  color += (textureSampleLevel(source, linearSampler, uv + delta * 3.326702, 0.0) + textureSampleLevel(source, linearSampler, uv - delta * 3.326702, 0.0)) * 0.106598;
  color += (textureSampleLevel(source, linearSampler, uv + delta * 5.242989, 0.0) + textureSampleLevel(source, linearSampler, uv - delta * 5.242989, 0.0)) * 0.018156;
  return color;
}
`,A=`${D}
struct Finish {
  info: vec4f,
  paper: vec4f,
  mode: vec4f,
}
@group(0) @binding(0) var sceneTexture: texture_2d<f32>;
@group(0) @binding(1) var linearSampler: sampler;
@group(0) @binding(2) var bloom0: texture_2d<f32>;
@group(0) @binding(3) var bloom1: texture_2d<f32>;
@group(0) @binding(4) var bloom2: texture_2d<f32>;
@group(0) @binding(5) var bloom3: texture_2d<f32>;
@group(0) @binding(6) var<uniform> finish: Finish;

fn hash12(value: vec2f) -> f32 {
  let p = fract(value * vec2f(0.1031, 0.1030));
  let mixed = p + dot(p, p.yx + 33.33);
  return fract((mixed.x + mixed.y) * mixed.x);
}

fn smootherstep(x: f32) -> f32 {
  let t = clamp(x, 0.0, 1.0);
  return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
}

@fragment
fn fs_main(@location(0) uv: vec2f, @builtin(position) pixel: vec4f) -> @location(0) vec4f {
  let scene = textureLoad(sceneTexture, vec2i(pixel.xy), 0);
  let alpha = clamp(scene.a, 0.0, 1.0);
  let noise = hash12(floor(pixel.xy) + vec2f(finish.info.y, finish.info.y * 1.618)) - 0.5;
  let grain = 1.0 + noise * finish.info.x;
  var rgb = vec3f(0.0);
  var a = alpha;
  if (finish.mode.x > 0.5) {
    rgb = clamp(scene.rgb, vec3f(0.0), vec3f(alpha)) * grain;
  } else {
    var halo = textureSampleLevel(bloom0, linearSampler, uv, 0.0).rgb * 0.4;
    halo += textureSampleLevel(bloom1, linearSampler, uv, 0.0).rgb * 0.3;
    halo += textureSampleLevel(bloom2, linearSampler, uv, 0.0).rgb * 0.2;
    halo += textureSampleLevel(bloom3, linearSampler, uv, 0.0).rgb * 0.1;
    halo = halo * finish.info.z;
    rgb = (1.0 - exp(-max(scene.rgb, vec3f(0.0)) * finish.info.w)) * grain + halo / (1.0 + halo);
    a = max(alpha, max(max(rgb.r, rgb.g), rgb.b));
  }
  let vignette = finish.mode.y;
  if (vignette > 0.0) {
    let size = vec2f(textureDimensions(sceneTexture));
    let reach = max(vignette * 0.5 * min(size.x, size.y), 1.0);
    let fromEdge = min(pixel.xy, size - pixel.xy);
    let mask = smootherstep(fromEdge.x / reach) * smootherstep(fromEdge.y / reach);
    rgb *= mask;
    a *= mask;
  }
  rgb = clamp(rgb, vec3f(0.0), vec3f(max(a, 0.0)));
  if (finish.paper.a > 0.5) {
    return vec4f(finish.paper.rgb * (1.0 - a) + rgb, 1.0);
  }
  return vec4f(rgb, a);
}
`,j=(e,t,n)=>Math.min(n,Math.max(t,e)),ve=e=>{let t=j(e,0,1);return t*t*t*(t*(t*6-15)+10)},M=null,N=(e,t)=>{if(e===`transparent`)return null;if(typeof document>`u`||(M||(M=document.createElement(`canvas`).getContext(`2d`)),!M))return t;M.fillStyle=`#000000`,M.fillStyle=e;let n=M.fillStyle;if(n.startsWith(`#`)){let e=parseInt(n.slice(1),16);return[(e>>16&255)/255,(e>>8&255)/255,(e&255)/255]}let r=/rgba?\(([\d.]+),\s*([\d.]+),\s*([\d.]+)(?:,\s*([\d.]+))?/.exec(n);return r?r[4]!==void 0&&Number(r[4])===0?null:[Number(r[1])/255,Number(r[2])/255,Number(r[3])/255]:t},ye=()=>typeof window<`u`&&(window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1),be=(e,t,n,r)=>{let i=Math.imul(e+0x9e3779b9,0x85ebca6b)^Math.imul(t+0x632be5ab,0xc2b2ae35);return i^=Math.imul(n+668265263,374761393)^Math.imul(r+0x7f4a7c15,0x9e3779b1),i=Math.imul(i^i>>>15,739982445),i=Math.imul(i^i>>>12,695872825),((i^i>>>15)>>>0)/4294967296},xe=e=>()=>{e=e+0x6d2b79f5|0;let t=Math.imul(e^e>>>15,1|e);return t=t+Math.imul(t^t>>>7,61|t)^t,((t^t>>>14)>>>0)/4294967296},Se=(e,t,n,r,i)=>{let a,o,s;if(e===0){a=-1.32+2.64*n;let e=de[t];o=e[0]+(e[1]-e[0])*n+.1*Math.sin(n*E*.7+t*2.3)+.045*Math.sin(n*E*1.9+t),s=y[t]+.35*Math.sin(n*Math.PI*1.4+t*1.9)}else if(e===3){let e=n*E+t*.9+Math.PI*.5,r=T[t];a=Math.cos(e)*r[0],o=Math.sin(e)*r[1]-.02,s=y[t]*1.1-Math.sin(e)*(.5+t*.25)}else{let r=e===1?-1:1;o=1.32-2.64*n,a=r*(w[t]+.1*Math.sin(n*E*.6+t*1.3)+.03*Math.sin(n*E*2.1+t)-.08*(1-n)),s=y[t]+.3*Math.sin(n*Math.PI*1.2+t)}return i[0]=a*r*s/g,i[1]=o*s/g,i[2]=g-s,i},Ce=(e,t)=>{let n=xe(t),r=[],i=0;for(let t=0;t<x;t+=1){let a=t===x-1?e-i:Math.round(e*b[t]);i+=a;for(let e=0;e<a;e+=1){let i=n()*2-1,o=n(),s=[];if(o<.55){let e=.17+n()*.15;s.push([1,(n()-.5)*.08]),s.push([-.5-n()*.25,e*(.8+n()*.4)]),s.push([-.5-n()*.25,-e*(.8+n()*.4)])}else if(o<.8){let e=.2+n()*.14;s.push([1,0]),s.push([(n()-.3)*.5,e]),s.push([-.55-n()*.2,(n()-.5)*.1]),s.push([(n()-.3)*.5,-e*(.8+n()*.4)])}else{let e=n()<.5?4:5,t=.4+n()*.3,r=n()*E;for(let i=0;i<e;i+=1){let a=r+(i+(n()-.5)*.6)*E/e;s.push([Math.cos(a),Math.sin(a)*t])}}let c=s.length,l=0,u=0;for(let e of s)l+=e[0]/c,u+=e[1]/c;let d=[];for(let e=0;e<5;e+=1){let t=s[Math.min(e,c-1)];d.push(t[0]-l,t[1]-u)}r.push({level:t,phase:(e+n())/Math.max(a,1),lane:Math.sign(i)*Math.abs(i)**.85,layer:Math.sqrt(-2*Math.log(Math.max(n(),1e-6)))*Math.cos(E*n()),size:.6+n()*n()*1.25,shape:d,sides:c,thickness:.06+n()*.04,yaw:(n()-.5)*.36,bank:(n()-.5)*.5,pitch:(n()-.5)*.24,tint:n(),drift:[n()*E,n()*E,n()*E],rate:[.3+n()*.35,.25+n()*.35,.3+n()*.3],flutter:[n()*E,.5+n()*.5],arrive:n(),sign:n()<.5?-1:1,slot:[n()*E,.06+.3*Math.sqrt(n()),n()-.5,n()<.85?1:-1],offset:[0,0,0],velocity:[0,0,0],tilt:0,tiltVelocity:0,flash:0,gather:0,joined:!1,position:[0,0,0],s:0})}}return r};function P({shardColor:e=`#896ABD`,accentColor:t=`#A855F7`,backgroundColor:n=`transparent`,lightMode:b=!1,placement:de=`full`,material:w=`glass`,count:T=1300,shardSize:D=1,spread:M=1,twist:xe=1,billow:P=1,speed:we=1,scale:Te=1,depthOfField:F=.75,glow:I=.35,grain:L=.06,vignette:Ee=.3,intro:De=!0,mouseInteraction:Oe=!0,mouseStrength:ke=.6,markers:Ae=`plus`,pulseOnClick:je=!0,holdToGather:R=!0,parallax:z=.5,paused:Me=!1,dpr:Ne=2,className:B=``,style:V,onError:H}){let U=(0,d.useRef)(null),Pe=(0,d.useRef)(H);Pe.current=H;let Fe={shard:N(e,[.54,.42,.74])??[.54,.42,.74],accent:N(t,[.66,.33,.97])??[.66,.33,.97],paper:N(n,null),lightMode:b,placement:Math.max(0,ee.indexOf(de)),material:te[w]??te.glass,count:Math.round(j(T,100,6e3)),shardSize:j(D,.2,4),spread:j(M,0,3),twist:j(xe,0,3),billow:j(P,0,3),speed:j(we,0,4),scale:j(Te,.4,2.5),depthOfField:j(F,0,1),glow:j(I,0,2),grain:j(L,0,.5),vignette:j(Ee,0,1),intro:De,mouseInteraction:Oe,mouseStrength:j(ke,0,1),markers:S[Ae]??-1,pulseOnClick:je,holdToGather:R,parallax:j(z,0,1),paused:Me,dpr:Math.max(.5,Ne)},W=(0,d.useRef)(Fe);return W.current=Fe,(0,d.useEffect)(()=>{let e=U.current;if(!e)return;let t=document.createElement(`canvas`);t.className=m,e.appendChild(t);let n=!1,d=null,f=0,p=[],b=e=>{n||(n=!0,cancelAnimationFrame(f),d?.dispose(),d=null,Pe.current?.(e instanceof Error?e:Error(String(e))))};return(async()=>{if(typeof navigator>`u`||!(`gpu`in navigator))throw Error(`WebGPU is not available`);let m=await u({powerPreference:`high-performance`});if(d=m,n){m.dispose();return}p.push(m.onError(b));let S=navigator.gpu.getPreferredCanvasFormat(),de=()=>{let t=Math.min(window.devicePixelRatio||1,W.current.dpr);return[Math.max(1,Math.round(e.clientWidth*t)),Math.max(1,Math.round(e.clientHeight*t))]},w=s(m,t,{autoResize:!1,size:de(),format:S,alphaMode:`premultiplied`}),T=i(m,{minFilter:`linear`,magFilter:`linear`,addressModeU:`clamp-to-edge`,addressModeV:`clamp-to-edge`}),D=a(m,{size:w.size,format:`rgba16float`}),M=e=>[Math.max(1,Math.round(w.size[0]/2**(e+1))),Math.max(1,Math.round(w.size[1]/2**(e+1)))],N=Array.from({length:ue},(e,t)=>({main:a(m,{size:M(t),format:`rgba16float`}),spare:a(m,{size:M(t),format:`rgba16float`})})),xe=o(m,{view:[1,1,1,0],eye:[0,0,g,re],forward:[0,0,-1,0],right:[1,0,0,0],up:[0,1,0,0],shard:[.54,.42,.74,.5],accent:[.66,.33,.97,0],marker:[0,1,4,g],surface:[7,0,0,2.4]}),P=new MessageChannel;p.push(()=>P.port1.close());let we=()=>new Promise(e=>{P.port1.onmessage=e,P.port2.postMessage(0)}),Te=[],F=(e,t)=>{let n=e.compile(t);return n.catch(()=>{}),Te.push(n),e},I=e=>[Math.max(1,Math.round(w.size[0]*e)),Math.max(1,Math.round(w.size[1]*e))],L=ie.map((e,t)=>({scale:e,layer:a(m,{size:I(e),format:`rgba16float`,depth:`depth32float`}),shaded:a(m,{size:I(e),format:`rgba16float`}),temp:a(m,{size:t===0?[1,1]:I(e),format:`rgba16float`}),blurred:a(m,{size:t===0?[1,1]:I(e),format:`rgba16float`}),softReady:t!==0})),Ee=L.map(()=>o(m,{view:[1,1,1,0],look:[.7,0,0,0]})),De=L.map(()=>o(m,{info:[0,0,0,0],more:[0,0,0,0]})),Oe=[],ke=[],Ae=[];for(let e=0;e<L.length;e+=1){let t=L[e];if(Oe.push(F(l(m,{shader:fe,entry:{fragment:`fs_solid`},vertices:6,cull:`none`,depth:{write:!0,compare:`less`},label:`aero-shards-solid-${e}`}),t.layer)),await we(),n||(ke.push(F(l(m,{shader:fe,entry:{fragment:`fs_edge`},vertices:6,cull:`none`,depth:{write:!1,compare:`less`},blend:`premultiplied`,label:`aero-shards-edge-${e}`}),t.layer)),await we(),n))return;Ae.push(F(l(m,{shader:k,label:`aero-shards-shadow-${e}`,set:{source:t.layer,depthMap:t.layer.depth,shadeInfo:De[e]}}),t.shaded))}let je=0,R=null,z=new Float32Array,Me=F(l(m,{shader:me,vertices:6,cull:`none`,depth:!1,blend:`premultiplied`,label:`aero-shards-markers`}),D),Ne=e=>{e<=je&&R||(je=Math.max(e,512),z=new Float32Array(je*se),R=c(m,z.byteLength,`read`),Me.set({scene:xe,markers:R}))};Ne(512);let B=0,V=null,H=new Float32Array,U=new Float32Array,Pe=new Float32Array,Fe=e=>{e<=B&&V||(B=Math.max(e,256),H=new Float32Array(B*ne),U=new Float32Array(B*ne),Pe=new Float32Array(B),V=c(m,H.byteLength,`read`),L.forEach((e,t)=>{Oe[t].set({scene:xe,shards:V,layerInfo:Ee[t]}),ke[t].set({scene:xe,shards:V,layerInfo:Ee[t]})}))};Fe(W.current.count);let Ie=N.map((e,t)=>{let n=t===0?D:N[t-1].main,r=o(m,{texel:[0,0,0,0]}),i=o(m,{texel:[0,0,0,0]}),a=o(m,{texel:[0,0,0,0]});return{source:n,level:e,downParams:r,horizontalParams:i,verticalParams:a,down:F(l(m,{shader:t===0?he:ge,label:`aero-shards-down-${t}`,set:{source:n,linearSampler:T,bloom:r}}),e.main),horizontal:F(l(m,{shader:_e,label:`aero-shards-blur-x-${t}`,set:{source:e.main,linearSampler:T,bloom:i}}),e.spare),vertical:F(l(m,{shader:_e,label:`aero-shards-blur-y-${t}`,set:{source:e.spare,linearSampler:T,bloom:a}}),e.main)}}),Le=o(m,{info:[0,0,0,1],paper:[0,0,0,0],mode:[0,0,0,0]}),Re=F(l(m,{shader:A,label:`aero-shards-finish`,set:{sceneTexture:D,linearSampler:T,bloom0:N[0].main,bloom1:N[1].main,bloom2:N[2].main,bloom3:N[3].main,finish:Le}}),{colors:[S]});if(await we(),n)return;let ze=y.map(()=>o(m,{texel:[0,0,0,0]})),Be=y.map(()=>o(m,{texel:[0,0,0,0]})),Ve=y.map(()=>o(m,{info:[1,0,0,0]})),G=[];for(let e=0;e<x;e+=1)if(G.push(L.map((t,n)=>({blurX:F(l(m,{shader:O,label:`aero-shards-depth-x-${e}-${n}`,set:{source:t.shaded,linearSampler:T,spreadInfo:ze[e]}}),t.temp),blurY:F(l(m,{shader:O,label:`aero-shards-depth-y-${e}-${n}`,set:{source:t.temp,linearSampler:T,spreadInfo:Be[e]}}),t.blurred),sharp:F(l(m,{shader:pe,label:`aero-shards-sharp-${e}-${n}`,blend:`premultiplied`,set:{source:t.shaded,linearSampler:T,mixInfo:Ve[e]}}),D),soft:F(l(m,{shader:pe,label:`aero-shards-soft-${e}-${n}`,blend:`premultiplied`,set:{source:t.blurred,linearSampler:T,mixInfo:Ve[e]}}),D)}))),await we(),n)return;if(await Promise.all(Te),n)return;P.port1.close();let He=Array.from({length:x},()=>({position:new Float32Array(480),tangent:new Float32Array(480),across:new Float32Array(480),lift:new Float32Array(480),length:1})),K=[0,0,0,0,0],q=[0,0,0,0,0],J=new Float32Array(483),Y=new Float32Array(161),Ue=[0,0,0],We=``,X={visible:!1,clock:0,last:0,travel:new Float64Array(x),roll:0,twist:0,drift:0,introAt:-1,weights:ee.map((e,t)=>+(t===W.current.placement)),weightVelocity:[0,0,0,0],shards:Ce(W.current.count,1337),order:[],pointer:[.5,.5],inside:!1,presence:0,yaw:0,pitch:0,yawVelocity:0,pitchVelocity:0,pressAt:-1,pressPoint:null,holding:!1,hold:0,reach:0,gatherCenter:[0,0,0],rings:[],markerDrift:0,markerTarget:``,markerTotal:0,targets:new Map,quiet:0,seen:null},Ge=e=>{let t=X.weights[3]>.999,n=`${e.toFixed(4)}|${X.weights.map(e=>e.toFixed(4)).join(`,`)}`;if(n===We)return t;We=n;for(let t=0;t<x;t+=1){let n=He[t],r=0;for(let n=0;n<=h;n+=1){let i=n/h,a=0,o=0,s=0;for(let n=0;n<4;n+=1){let r=X.weights[n];r<1e-4||(Se(n,t,i,e,Ue),a+=Ue[0]*r,o+=Ue[1]*r,s+=Ue[2]*r)}J[n*3]=a,J[n*3+1]=o,J[n*3+2]=s,n>0&&(r+=Math.hypot(a-J[n*3-3],o-J[n*3-2],s-J[n*3-1])),Y[n]=r}n.length=Math.max(r,.001);let i=0;for(let e=0;e<h;e+=1){let t=e/159*r;for(;i<159&&Y[i+1]<t;)i+=1;let a=Math.max(Y[i+1]-Y[i],1e-6),o=j((t-Y[i])/a,0,1);for(let t=0;t<3;t+=1)n.position[e*3+t]=J[i*3+t]+(J[i*3+3+t]-J[i*3+t])*o}let a=0,o=1,s=0;for(let e=0;e<h;e+=1){let t=Math.max(0,e-1),r=Math.min(159,e+1),i=n.position[r*3]-n.position[t*3],c=n.position[r*3+1]-n.position[t*3+1],l=n.position[r*3+2]-n.position[t*3+2],u=Math.hypot(i,c,l)||1;i/=u,c/=u,l/=u,e===0&&(a=-c,o=i,s=0);let d=a*i+o*c+s*l;a-=i*d,o-=c*d,s-=l*d;let f=Math.hypot(a,o,s)||1;a/=f,o/=f,s/=f,n.tangent[e*3]=i,n.tangent[e*3+1]=c,n.tangent[e*3+2]=l,n.across[e*3]=a,n.across[e*3+1]=o,n.across[e*3+2]=s,n.lift[e*3]=c*s-l*o,n.lift[e*3+1]=l*a-i*s,n.lift[e*3+2]=i*o-c*a}}return t},Ke=()=>{let e=de();(e[0]!==w.size[0]||e[1]!==w.size[1])&&(w.resize(e),D.resize(e),L.forEach(e=>{e.layer.resize(I(e.scale)),e.shaded.resize(I(e.scale)),e.softReady&&(e.temp.resize(I(e.scale)),e.blurred.resize(I(e.scale)))}),N.forEach((e,t)=>{e.main.resize(M(t)),e.spare.resize(M(t))}),L.forEach((e,t)=>Ae[t].set({depthMap:e.layer.depth})),X.quiet=0)},qe=new ResizeObserver(Ke);qe.observe(e),p.push(()=>qe.disconnect());let Z={eye:[0,0,g],forward:[0,0,-1],right:[1,0,0],up:[0,1,0],focal:1},Je=e=>{let t=Math.cos(X.yaw),n=Math.sin(X.yaw),r=Math.cos(X.pitch),i=Math.sin(X.pitch);Z.eye[0]=n*r*g,Z.eye[1]=i*g,Z.eye[2]=t*r*g,Z.forward[0]=-n*r,Z.forward[1]=-i,Z.forward[2]=-t*r;let a=Math.hypot(Z.forward[2],Z.forward[0])||1;Z.right[0]=-Z.forward[2]/a,Z.right[1]=0,Z.right[2]=Z.forward[0]/a,Z.up[0]=Z.right[1]*Z.forward[2]-Z.right[2]*Z.forward[1],Z.up[1]=Z.right[2]*Z.forward[0]-Z.right[0]*Z.forward[2],Z.up[2]=Z.right[0]*Z.forward[1]-Z.right[1]*Z.forward[0],Z.focal=w.size[1]*.5*g*e.scale},Q=[0,0,1],Ye=(e,t)=>{let n=(e-.5)*w.size[0],r=(.5-t)*w.size[1];Q[0]=Z.forward[0]*Z.focal+Z.right[0]*n+Z.up[0]*r,Q[1]=Z.forward[1]*Z.focal+Z.right[1]*n+Z.up[1]*r,Q[2]=Z.forward[2]*Z.focal+Z.right[2]*n+Z.up[2]*r;let i=Math.hypot(Q[0],Q[1],Q[2])||1;return Q[0]/=i,Q[1]/=i,Q[2]/=i,Q},Xe=(t,n,r)=>{let i=w.size[0]/Math.max(w.size[1],1),a=Ge(i),o=t.intro&&!r,s=X.introAt<0?0:X.clock-X.introAt,c=t.mouseInteraction&&!r?X.presence*t.mouseStrength:0,l=0,u=0,d=0;c>.001&&(Ye(X.pointer[0],X.pointer[1]),l=Q[0],u=Q[1],d=Q[2]);let f=Math.max(1,Math.ceil(n/(1/120))),p=n/Math.max(f,1),m=w.size[1]*.5,ee=X.rings.map(e=>{let t=e.age/C;return{x:e.x,y:e.y,age:e.age,strength:(1-Math.exp(-e.age/.06))*(1-t)*(1-t)}}),te=(e,t,n,r)=>{let i=e-Z.eye[0],a=t-Z.eye[1],o=n-Z.eye[2],s=Math.max(i*Z.forward[0]+a*Z.forward[1]+o*Z.forward[2],.05);return r[0]=(i*Z.right[0]+a*Z.right[1]+o*Z.right[2])*Z.focal/s/m,r[1]=(i*Z.up[0]+a*Z.up[1]+o*Z.up[2])*Z.focal/s/m,s},re=(e,t,n)=>{let r=0;for(let i of ee){let a=Math.max(0,i.age-n*.07)*2.3,o=Math.hypot(e-i.x,t-i.y);r+=Math.exp(-((o-a)*(o-a))/.012)*i.strength}return r},_=[0,0],ie=X.shards,b=Math.min(1,t.twist);for(let e=0;e<ie.length;e+=1){let r=ie[e],i=r.level,m=He[i],h=(r.phase+X.travel[i])%1,re=1,oe=0;if(o){let e=j((s-(i*.22+Math.max(0,h-.1)*(2.4-(x-1)*.22)+r.arrive*.15))/.9,0,1);re=ve(e);let t=(1-e)*(1-e);h=a?h-t*.06:Math.max(0,h-t*.06),oe=t*.9*r.sign}r.s=h;let S=(h%1+1)%1*159,se=Math.floor(S),ce=Math.min(se+1,159),le=S-se,C=(e,t)=>e[se*3+t]+(e[ce*3+t]-e[se*3+t])*le,ue=C(m.position,0),de=C(m.position,1),w=C(m.position,2),T=C(m.tangent,0),fe=C(m.tangent,1),D=C(m.tangent,2),O=C(m.across,0),k=C(m.across,1),pe=C(m.across,2),me=C(m.lift,0),he=C(m.lift,1),ge=C(m.lift,2),_e=t.twist*(h*E*.6+X.twist+i*1.7),A=Math.cos(_e),M=Math.sin(_e),N=O*A+me*M,ye=k*A+he*M,be=pe*A+ge*M,xe=me*A-O*M,Se=he*A-k*M,Ce=ge*A-pe*M,P=y[i]/g,we=t.spread*(.15+.035*y[i])*(.8+.3*Math.sin(h*E*1.3+i*.8)),Te=r.lane*we,F=r.layer*.012*P,I=a?1:ve(h/.12)*ve((1-h)/.12),L=t.billow*.16*P*Math.sin(h*E*1.3-X.drift*.5+i*1.1)*(.4+.6*I),Ee=t.billow*.06*P*Math.sin(h*E*.8-X.drift*.35+i*2.4),De=.009*P,Oe=X.drift,ke=ue+me*L+O*Ee+N*Te+xe*F+Math.sin(Oe*r.rate[0]+r.drift[0])*De,Ae=de+he*L+k*Ee+ye*Te+Se*F+Math.sin(Oe*r.rate[1]+r.drift[1])*De,je=w+ge*L+pe*Ee+be*Te+Ce*F+Math.sin(Oe*r.rate[2]+r.drift[2])*De,R=0,z=0,Me=0,Ne=0,B=ke+r.offset[0],V=Ae+r.offset[1],H=je+r.offset[2];if(c>.001){let e=B-Z.eye[0],n=V-Z.eye[1],r=H-Z.eye[2],i=e*l+n*u+r*d,a=e-l*i,o=n-u*i,s=r-d*i,f=Math.hypot(a,o,s),p=.24*P/t.scale,m=Math.exp(-(f*f)/(p*p));if(m>.002&&f>1e-5){let e=a/f,t=o/f,n=s/f,r=(e*T+t*fe+n*D)*.7,i=c*m*9*P;R+=(e-T*r)*i,z+=(t-fe*r)*i,Me+=(n-D*r)*i,Ne+=c*m*1.1*(e*O+t*k+n*pe)}}if(X.hold>.001&&r.joined){let e=r.slot,i=e[0]+X.clock*(.8/(.12+e[1]))*e[3],a=e[1]/t.scale,o=X.gatherCenter[0]+Math.cos(i)*a,s=X.gatherCenter[1]+Math.sin(i)*a*.75,c=X.gatherCenter[2]+Math.sin(i)*a*.45+e[2]*.3;r.gather+=(X.hold-r.gather)*(1-Math.exp(-n/.3));let l=r.gather*30;R+=(o-B)*l,z+=(s-V)*l,Me+=(c-H)*l,Ne+=r.gather*.6*Math.sin(i)}else r.gather+=(0-r.gather)*(1-Math.exp(-n/.2));if(ee.length){te(B,V,H,_);for(let e of ee){let t=Math.max(0,e.age-i*.07)*2.3,n=_[0]-e.x,a=_[1]-e.y,o=Math.hypot(n,a),s=Math.exp(-((o-t)*(o-t))/.012)*e.strength;if(s>.01){r.flash=Math.max(r.flash,s*.75);let e=Math.max(o,.05),t=(Z.right[0]*n+Z.up[0]*a)/e,i=(Z.right[1]*n+Z.up[1]*a)/e,c=(Z.right[2]*n+Z.up[2]*a)/e;Ne+=s*1.4*(t*O+i*k+c*pe);let l=s*2.2*P/Math.max(o,.05);R+=(Z.right[0]*n+Z.up[0]*a)*l,z+=(Z.right[1]*n+Z.up[1]*a)*l,Me+=(Z.right[2]*n+Z.up[2]*a)*l}}}let Fe=24*(1-r.gather*.95);for(let e=0;e<f;e+=1)r.velocity[0]+=(R-Fe*r.offset[0]-7.5*r.velocity[0])*p,r.velocity[1]+=(z-Fe*r.offset[1]-7.5*r.velocity[1])*p,r.velocity[2]+=(Me-Fe*r.offset[2]-7.5*r.velocity[2])*p,r.offset[0]+=r.velocity[0]*p,r.offset[1]+=r.velocity[1]*p,r.offset[2]+=r.velocity[2]*p,r.tiltVelocity+=(90*(Ne-r.tilt)-15*r.tiltVelocity)*p,r.tilt+=r.tiltVelocity*p;r.flash*=Math.exp(-n/.45);let W=ke+r.offset[0],Ie=Ae+r.offset[1],Le=je+r.offset[2];r.position[0]=W,r.position[1]=Ie,r.position[2]=Le;let Re=Z.eye[0]-W,ze=Z.eye[1]-Ie,Be=Z.eye[2]-Le,Ve=Math.hypot(Re,ze,Be)||1;Re/=Ve,ze/=Ve,Be/=Ve;let G=T+r.velocity[0]*.05,K=fe+r.velocity[1]*.05,q=D+r.velocity[2]*.05,J=G*Re+K*ze+q*Be;G-=Re*J,K-=ze*J,q-=Be*J;let Y=Math.hypot(G,K,q);Y<1e-4&&(G=Z.right[0],K=Z.right[1],q=Z.right[2],Y=1),G/=Y,K/=Y,q/=Y;let Ue=ze*q-Be*K,We=Be*G-Re*q,Ge=Re*K-ze*G,Ke=r.yaw+.05*Math.sin(X.clock*r.flutter[1]*.7+r.flutter[0]),qe=Math.cos(Ke),Je=Math.sin(Ke),Q=G*qe+Ue*Je,Ye=K*qe+We*Je,Xe=q*qe+Ge*Je,Ze=Ue*qe-G*Je,Qe=We*qe-K*Je,$e=Ge*qe-q*Je,et=.8*b*Math.sin(_e)+.3*Math.sin(h*E*1.6-X.roll*.55+i*.9+r.lane*.7),tt=.06*Math.sin(X.clock*r.flutter[1]+r.flutter[0]),nt=v*Math.tanh((et+r.bank+tt+r.tilt+oe)/v),rt=Math.cos(nt),it=Math.sin(nt),at=Re*rt+Ze*it,ot=ze*rt+Qe*it,st=Be*rt+$e*it,ct=r.pitch+.2*Math.sin(h*E*1.1-X.roll*.4+i*2.1),lt=Math.cos(ct),ut=Math.sin(ct),dt=Q*lt+at*ut,ft=Ye*lt+ot*ut,pt=Xe*lt+st*ut,mt=at*lt-Q*ut,ht=ot*lt-Ye*ut,gt=st*lt-Xe*ut,_t=W-Z.eye[0],vt=Ie-Z.eye[1],yt=Le-Z.eye[2],bt=_t*Z.forward[0]+vt*Z.forward[1]+yt*Z.forward[2];Pe[e]=bt;let xt=1-.45*r.lane*r.lane,St=.062*t.shardSize*r.size*ae[i]*re*Math.sqrt(I)*xt,$=e*ne;U[$]=W,U[$+1]=Ie,U[$+2]=Le,U[$+3]=St>1e-5?St:0,U[$+4]=dt,U[$+5]=ft,U[$+6]=pt,U[$+7]=r.thickness,U[$+8]=mt,U[$+9]=ht,U[$+10]=gt,U[$+11]=r.tint;for(let e=0;e<10;e+=1)U[$+12+e]=r.shape[e];U[$+22]=r.sides,U[$+23]=r.flash}let S=0;for(let e=0;e<x;e+=1)K[e]=0,q[e]=0;if(t.markers>=0){let a=w.size[1]/Math.max(e.clientHeight,1),c=(X.pointer[0]-.5)*2*i,l=(.5-X.pointer[1])*2,u=t.mouseInteraction&&!r?X.presence:0,d=X.targets,f=new Map,p=1-Math.exp(-n/.12),ne=``,ie=72;for(let e=x-1;e>=0;--e){q[e]=S;let n=y[e],r=.42*(n/g)**.55,v=i*n/(g*t.scale)*1.12+r,b=n/(g*t.scale)*1.12+r,ae=X.markerDrift,le=ce[e],C=Math.floor((ae-v)/r-le[0]),ue=Math.ceil((ae+v)/r-le[0]),de=Math.floor(-b/r-le[1]),w=Math.ceil(b/r-le[1]),T=t.spread*(.15+.035*n)*1.4,E=He[e].position;for(let t=C;t<=ue;t+=1)for(let v=de;v<=w;v+=1){if(be(e,t,v,11)>.5)continue;let y=(t+le[0])*r-ae,b=(v+le[1])*r,ce=g-n,C=te(y,b,ce,_);if(Math.abs(_[0])>i*1.05||Math.abs(_[1])>1.05)continue;let ue=1/0;for(let e=0;e<h;e+=2){let t=y-E[e*3],n=b-E[e*3+1],r=ce-E[e*3+2],i=t*t+n*n+r*r;i<ue&&(ue=i)}let de=Math.exp(-ue/(T*T)),w=be(e,t,v,23),fe=be(e,t,v,37),D=w<.07?.5+.5*Math.sin(X.clock*(1.4+fe*2.2)+fe*40):0,O=Math.hypot(_[0]-c,_[1]-l)*m/a,k=`${e}:${t}:${v}`;e<=2&&u>.01&&O<ie&&(ie=O,ne=k);let pe=k===X.markerTarget?u*(1-ve((O-30)/42)):0,me=d.get(k)??0,he=me+(pe-me)*p;he>.002&&f.set(k,he);let ge=Math.max(ve((D-.55)/.4),he),_e=0;ee.length&&(_e=re(_[0],_[1],e));let A=1;if(o){let t=j((_[0]/i+1)*.5,0,1);A=ve((s-(e*.22+.35+t*(2.0999999999999996-(x-1)*.22)))/.5)}let M=oe[e]*(1-ve((C-3)/10)*.45)*A;if(M<.002)continue;S>=je&&Ne(je*2);let N=S*se;z[N]=y,z[N+1]=b,z[N+2]=ce,z[N+3]=M,z[N+4]=.42+.5*de+D*.9+he*1.3+_e*2.5,z[N+5]=ge,z[N+6]=1+.15*de+.3*D+.2*he,z[N+7]=0,S+=1,K[e]+=1}}X.targets=f,X.markerTarget=ne}X.markerTotal=S},Ze=(t,n,i)=>{Je(t);let a=X.shards;Fe(a.length),Xe(t,n,i),X.order.length!==a.length&&(X.order=a.map((e,t)=>t));let o=X.order;for(let e=0;e<a.length;e+=1)Pe[e]+=a[e].level*100;for(let e=1;e<o.length;e+=1){let t=o[e],n=Pe[t],r=e-1;for(;r>=0&&Pe[o[r]]<n;)o[r+1]=o[r],--r;o[r+1]=t}let s=[0,0,0,0,0];for(let e=0;e<o.length;e+=1){let t=o[e]*ne,n=e*ne;s[a[o[e]].level]+=1;for(let e=0;e<ne;e+=1)H[n+e]=U[t+e]}V?.write(H.subarray(0,a.length*ne)),X.markerTotal>0&&R?.write(z.subarray(0,X.markerTotal*se));let c=[0,0,0,0,0],l=0;for(let e=x-1;e>=0;--e)c[e]=l,l+=s[e];xe.set({view:[w.size[0],w.size[1],Z.focal,X.clock],eye:[Z.eye[0],Z.eye[1],Z.eye[2],re],forward:[Z.forward[0],Z.forward[1],Z.forward[2],t.depthOfField*w.size[1]*.03],right:[Z.right[0],Z.right[1],Z.right[2],w.size[1]*.05],up:[Z.up[0],Z.up[1],Z.up[2],+!!t.lightMode],shard:[...t.shard,0],accent:[...t.accent,0],surface:t.material,marker:[t.markers,w.size[1]/Math.max(e.clientHeight,1),4*(w.size[1]/Math.max(e.clientHeight,1)),re]}),Ie.forEach(({downParams:e,horizontalParams:t,verticalParams:n,source:r,level:i})=>{e.set({texel:[.5/r.size[0],.5/r.size[1],.75,.5]}),t.set({texel:[1/i.main.size[0],0,0,0]}),n.set({texel:[0,1/i.main.size[1],0,0]})});let u=t.paper??[0,0,0],d=t.glow>.001&&!t.lightMode;Le.set({info:[t.grain,Math.floor(X.clock*24),d?t.glow:0,1.3],paper:[u[0],u[1],u[2],+!!t.paper],mode:[+!!t.lightMode,t.vignette,0,0]});let f=t.depthOfField*w.size[1]*.012,p=w.size[1]*.02,ee=y.map((n,r)=>{let i=Math.min(f*Math.abs(1-_/n),p),a=+(i>=2.2),o=L[a],s=i>=.45;s&&!o.softReady&&(o.softReady=!0,o.temp.resize(I(o.scale)),o.blurred.resize(I(o.scale)));let c=o.layer.size;Ee[a].set({view:[c[0],c[1],Z.focal*(c[0]/w.size[0]),0],look:[t.lightMode?.5:.7,0,0,0]});let l=i*o.scale;ze[r].set({texel:[1/c[0],0,l,0]}),Be[r].set({texel:[0,1/c[1],l,0]}),Ve[r].set({info:[oe[r],0,0,0]});let u=Math.max(.6,1.4*(c[0]/Math.max(e.clientWidth,1))),d=t.material===te.glass?0:t.lightMode?.32:.62;return De[a].set({info:[u*.55,u*.85,d,0],more:[45e-5,0,0,0]}),{group:o,groupIndex:a,soft:s}});r(m,e=>{for(let t=x-1;t>=0;--t){let{group:n,groupIndex:r,soft:i}=ee[t],a=G[t][r];s[t]>0&&(e.pass({target:n.layer,clear:[0,0,0,0],clearDepth:1},e=>{e.draw(Oe[r],{instances:s[t],firstInstance:c[t]}),e.draw(ke[r],{instances:s[t],firstInstance:c[t]})}),e.pass({target:n.shaded,clear:[0,0,0,0]},e=>e.draw(Ae[r])),i&&(e.pass({target:n.temp,clear:[0,0,0,0]},e=>e.draw(a.blurX)),e.pass({target:n.blurred,clear:[0,0,0,0]},e=>e.draw(a.blurY)))),e.pass({target:D,clear:t===x-1&&[0,0,0,0]},e=>{K[t]>0&&e.draw(Me,{instances:K[t],firstInstance:q[t]}),s[t]>0&&e.draw(i?a.soft:a.sharp)})}Ie.forEach((t,n)=>{let r=N[n];d?(e.pass({target:r.main,clear:[0,0,0,0]},e=>e.draw(t.down)),e.pass({target:r.spare,clear:[0,0,0,0]},e=>e.draw(t.horizontal)),e.pass({target:r.main,clear:[0,0,0,0]},e=>e.draw(t.vertical))):e.pass({target:r.main,clear:[0,0,0,0]},()=>{})}),e.pass({target:w,clear:[0,0,0,0]},e=>e.draw(Re))})},Qe=e=>{if(f=requestAnimationFrame(Qe),!X.visible||document.hidden){X.last=e;return}let t=W.current,n=X.last?Math.min((e-X.last)/1e3,.05):0;X.last=e;let r=ye();X.clock+=n,X.introAt<0&&(X.introAt=X.clock),X.shards.length!==t.count&&(X.shards=Ce(t.count,1337),X.order=[]);let i=!t.paused&&!r;if(i){for(let e=0;e<x;e+=1)X.travel[e]=(X.travel[e]+n*t.speed*.09/He[e].length)%1;X.roll+=n*t.speed*1,X.twist+=n*t.speed*.08,X.drift+=n*t.speed}let a=ee.map((e,n)=>+(n===t.placement)),o=!1,s=Math.exp(-4*n);for(let e=0;e<4;e+=1){let t=X.weights[e]-a[e],r=X.weightVelocity[e]+4*t;X.weights[e]=a[e]+(t+r*n)*s,X.weightVelocity[e]=(X.weightVelocity[e]-4*r*n)*s,Math.abs(X.weights[e]-a[e])>5e-4&&(o=!0)}o||(X.weights=a,X.weightVelocity=[0,0,0,0]);let c=t.mouseInteraction&&X.inside&&!r;X.presence+=(+!!c-X.presence)*(1-Math.exp(-n/.25));let l=c?t.parallax:0,u=(X.pointer[0]-.5)*l*.14,d=(X.pointer[1]-.5)*l*.08;X.yawVelocity+=(38*(u-X.yaw)-11*X.yawVelocity)*n,X.pitchVelocity+=(38*(d-X.pitch)-11*X.pitchVelocity)*n,X.yaw+=X.yawVelocity*n,X.pitch+=X.pitchVelocity*n;let p=Math.abs(u-X.yaw)+Math.abs(d-X.pitch)>1e-4||Math.abs(X.yawVelocity)+Math.abs(X.pitchVelocity)>1e-4;if(X.pressAt>=0&&X.pressPoint&&t.holdToGather&&!r&&X.clock-X.pressAt>.18){if(!X.holding){X.holding=!0,Je(t),Ye(X.pressPoint[0],X.pressPoint[1]);let e=re/Math.max(Q[0]*Z.forward[0]+Q[1]*Z.forward[1]+Q[2]*Z.forward[2],.2);X.gatherCenter=[Z.eye[0]+Q[0]*e,Z.eye[1]+Q[1]*e,Z.eye[2]+Q[2]*e],X.reach=0}X.hold=Math.min(1,X.hold+n/.5),X.reach=Math.min(X.reach+n*.5,.55);let e=(.22+X.reach)/t.scale;for(let t of X.shards){if(t.joined||t.level>2)continue;let n=t.position[0]-X.gatherCenter[0],r=t.position[1]-X.gatherCenter[1];n*n+r*r<e*e&&(t.joined=!0)}}else if(X.hold>0&&(X.hold=Math.max(0,X.hold-n/.3),X.hold===0))for(let e of X.shards)e.joined=!1;for(let e of X.rings)e.age+=n;X.rings=X.rings.filter(e=>e.age<C),i&&(X.markerDrift+=n*t.speed*.045);let m=X.shards.some(e=>e.flash>.01||Math.abs(e.tiltVelocity)>.01||Math.abs(e.tilt)>.01),te=o||p||m||X.presence>.002||X.rings.length>0||X.hold>0||t.intro&&!r&&X.clock-X.introAt<3.9;X.seen!==t||te||i?X.quiet=0:X.quiet+=1,X.seen=t,X.quiet>30||(Ke(),Ze(t,n,r))},$e=t=>{let n=e.getBoundingClientRect();return{point:[(t.clientX-n.left)/Math.max(n.width,1),(t.clientY-n.top)/Math.max(n.height,1)],inside:t.clientX>=n.left&&t.clientX<=n.right&&t.clientY>=n.top&&t.clientY<=n.bottom}},et=e=>{let t=$e(e);X.inside=t.inside,t.inside&&(X.pointer=t.point)},tt=()=>{X.inside=!1},nt=e=>{let t=W.current;if(e.button!==0||ye()||!t.mouseInteraction||e.target instanceof Element&&e.target.closest(`a, button, input, textarea, select, label, [role="button"]`))return;let n=$e(e);n.inside&&(X.pointer=n.point,X.pressAt=X.clock,X.pressPoint=n.point)},rt=()=>{let e=W.current;if(!(X.pressAt<0)){if(!X.holding&&e.pulseOnClick&&X.pressPoint){let e=w.size[0]/Math.max(w.size[1],1);X.rings.push({x:(X.pressPoint[0]*2-1)*e,y:1-X.pressPoint[1]*2,age:0}),X.rings.length>le&&X.rings.shift()}if(X.holding)for(let e of X.shards)e.joined&&(e.tiltVelocity+=9*e.sign);X.pressAt=-1,X.holding=!1}};window.addEventListener(`pointermove`,et,{passive:!0}),window.addEventListener(`pointerdown`,nt),window.addEventListener(`pointerup`,rt),window.addEventListener(`pointercancel`,rt),document.documentElement.addEventListener(`pointerleave`,tt),p.push(()=>{window.removeEventListener(`pointermove`,et),window.removeEventListener(`pointerdown`,nt),window.removeEventListener(`pointerup`,rt),window.removeEventListener(`pointercancel`,rt),document.documentElement.removeEventListener(`pointerleave`,tt)});let it=new IntersectionObserver(e=>{X.visible=e.some(e=>e.isIntersecting)});it.observe(e),p.push(()=>it.disconnect()),f=requestAnimationFrame(Qe)})().catch(b),()=>{n=!0,cancelAnimationFrame(f),p.forEach(e=>e()),d?.dispose(),t.remove()}},[]),(0,f.jsx)(`div`,{ref:U,className:[p,B].filter(Boolean).join(` `),style:V})}export{P as default};