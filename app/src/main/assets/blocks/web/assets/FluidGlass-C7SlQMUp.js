import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a={none:`pointer-events-none absolute left-0 top-0 h-0 w-0 rounded-full will-change-transform`,drag:`absolute left-0 top-0 h-0 w-0 cursor-grab touch-none rounded-full will-change-transform group-data-[grabbing]:cursor-grabbing`,button:`absolute left-0 top-0 h-0 w-0 cursor-pointer rounded-full will-change-transform`},o=5e6,s=160,c=[`lens`,`blob`,`cube`,`pill`,`torus`,`prism`,`diamond`],l={lens:1.02,blob:1.08,cube:1.32,pill:1.02,torus:1,prism:1.18,diamond:1.05},u={lens:[0,0,0],blob:[.2,0,0],cube:[-.48,.62,0],pill:[0,0,0],torus:[-.5,.18,0],prism:[-.3,.45,0],diamond:[-.35,.5,0]},d={lens:[0,0],blob:[1,0],cube:[1,0],pill:[0,0],torus:[0,1],prism:[1,0],diamond:[1,0]},f=/\.(mp4|webm|ogv|ogg|mov|m4v)(\?|#|$)/i,p=`#version 300 es
const vec2 corners[3] = vec2[3](vec2(-1.0, -1.0), vec2(3.0, -1.0), vec2(-1.0, 3.0));
void main() {
  gl_Position = vec4(corners[gl_VertexID], 0.0, 1.0);
}`,ee=`#version 300 es
precision highp float;
uniform vec2 uView;
uniform float uRatio;
uniform sampler2D uMedia;
uniform vec4 uMediaRect;
uniform float uMediaOn;
uniform sampler2D uText;
uniform float uTextOn;
uniform vec4 uBackground;
out vec4 fragColor;

void main() {
  vec2 w = gl_FragCoord.xy / uRatio;
  vec2 uv = vec2(w.x, uView.y - w.y) / uView;
  vec4 color = uBackground;
  if (uMediaOn > 0.5) {
    vec2 m = (uv - uMediaRect.xy) / uMediaRect.zw;
    if (m.x >= 0.0 && m.y >= 0.0 && m.x <= 1.0 && m.y <= 1.0) {
      vec4 media = texture(uMedia, m);
      color = media + color * (1.0 - media.a);
    }
  }
  if (uTextOn > 0.5) {
    vec4 text = texture(uText, uv);
    color = text + color * (1.0 - text.a);
  }
  fragColor = color;
}`,m={lens:`{
    float a = length(p - vec3(0.0, 0.0, -1.85)) - 2.13;
    float b = length(p - vec3(0.0, 0.0, 1.85)) - 2.13;
    float h = clamp(0.5 - 0.5 * (b - a) / 0.2, 0.0, 1.0);
    return mix(b, a, h) + 0.2 * h * (1.0 - h);
  }`,blob:`{
    vec3 q = p * 1.6;
    float t = uTime;
    float n = sin(q.x + t * 1.1) * sin(q.y * 1.15 - t * 0.9) * sin(q.z * 0.95 + t * 0.8);
    n += 0.45 * sin(q.x * 1.6 - t * 0.6 + q.z) * sin(q.y * 1.9 + t * 1.2 + q.x * 0.5);
    return (length(p) - 0.92 - 0.085 * n) * 0.78;
  }`,cube:`{
    vec3 q = abs(p) - vec3(0.6);
    return length(max(q, 0.0)) + min(max(q.x, max(q.y, q.z)), 0.0) - 0.16;
  }`,pill:`{
    float outline = length(vec2(max(abs(p.x) - 0.58, 0.0), p.y)) - 0.42;
    vec2 q = vec2(outline + 0.16, abs(p.z) - 0.16);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - 0.16;
  }`,torus:`{
    vec2 q = vec2(length(p.xy) - 0.68, p.z);
    return length(q) - 0.3;
  }`,prism:`{
    vec3 q = abs(p);
    float side = max(q.x * 0.866025 + p.y * 0.5, -p.y) - 0.5;
    float d = max(q.z - 0.34, side);
    return d - 0.08;
  }`,diamond:`{
    vec3 q = abs(p);
    return (q.x + q.y * 0.92 + q.z * 1.25 - 0.98) * 0.5;
  }`},h=`
  float rim = tr.mode > 1.5 ? 1.0 - smoothstep(0.3, 0.55, clamp(-dot(rd, tr.n), 0.0, 1.0)) : tr.mode;
  if (rim > 0.0) {
    vec2 offsets[3] = vec2[3](vec2(0.33, 0.33), vec2(-0.33, 0.25), vec2(0.25, -0.33));
    float scatter = (length(tx) + length(ty)) / max(uBound, 1.0);
    for (int k = 0; k < 3; k++) {
      vec2 sub = w + offsets[k] * pixel;
      vec3 subDir = normalize(vec3(sub, 0.0) - camera);
      Trace st = traceSurface(ro, subDir, eps, pixel);
      if (st.mode > 1.5 && (uTint.a > 0.0 || bandOf(clamp(-dot(subDir, st.n), 0.0, 1.0), scatter) < 1.0)) {
        traceInterior(st, subDir, eps);
      }
      color += shadeTrace(st, subDir, background, tone, sub, tx, ty, rx, ry);
    }
    color *= 0.25;
  }`,te=(e,t,n)=>`#version 300 es
precision highp float;
uniform vec2 uView;
uniform float uRatio;
uniform float uFocal;
uniform vec3 uCenter;
uniform mat3 uInverse;
uniform float uScale;
uniform float uBound;
uniform float uMorph;
uniform float uRipple;
uniform float uTime;
uniform float uIor;
uniform float uDispersion;
uniform float uReflection;
uniform float uFrost;
uniform vec4 uTint;
uniform float uShadow;
uniform vec3 uLight;
uniform float uPresence;
uniform sampler2D uMedia;
uniform vec4 uMediaRect;
uniform float uMediaOn;
uniform sampler2D uText;
uniform float uTextOn;
uniform vec4 uBackground;
uniform float uPass;
uniform sampler2D uShadowMap;
uniform vec4 uShadowBox;
uniform vec2 uShadowSize;
out vec4 fragColor;

float shapeA(vec3 p) ${m[e]}
float shapeB(vec3 p) ${m[t]}

float field(vec3 p) {
  float d = shapeA(p);
  ${e===t?``:`d = mix(d, shapeB(p), uMorph);`}
  if (uRipple > 0.0) {
    d += uRipple * sin(p.x * 3.1 + uTime * 2.3) * sin(p.y * 3.4 - uTime * 1.9) * sin(p.z * 2.9 + uTime * 1.6);
  }
  return d;
}

float map(vec3 w) {
  return field(uInverse * (w - uCenter)) * uScale;
}

vec3 normalAt(vec3 w) {
  float e = 0.35;
  vec2 k = vec2(1.0, -1.0);
  return normalize(
    k.xyy * map(w + k.xyy * e) +
    k.yyx * map(w + k.yyx * e) +
    k.yxy * map(w + k.yxy * e) +
    k.xxx * map(w + k.xxx * e)
  );
}

vec4 content(vec2 w, vec2 gx, vec2 gy) {
  vec2 uv = vec2(w.x, uView.y - w.y) / uView;
  vec2 dx = vec2(gx.x, -gx.y) / uView;
  vec2 dy = vec2(gy.x, -gy.y) / uView;
  vec4 color = uBackground;
  if (uMediaOn > 0.5) {
    vec2 m = (uv - uMediaRect.xy) / uMediaRect.zw;
    vec2 inside = step(vec2(0.0), m) * step(m, vec2(1.0));
    vec4 media = textureGrad(uMedia, m, dx / uMediaRect.zw, dy / uMediaRect.zw) * inside.x * inside.y;
    color = media + color * (1.0 - media.a);
  }
  if (uTextOn > 0.5) {
    vec4 text = textureGrad(uText, uv, dx, dy);
    color = text + color * (1.0 - text.a);
  }
  return color;
}

vec4 frosted(vec2 w, vec2 gx, vec2 gy) {
  if (uFrost <= 0.0) return content(w, gx, gy);
  float r = uFrost * 16.0;
  vec2 bx = gx + vec2(r * 0.35, 0.0);
  vec2 by = gy + vec2(0.0, r * 0.35);
  vec4 sum = content(w, bx, by) * 0.2;
  for (int i = 0; i < 8; i++) {
    float a = float(i) * 0.785398 + 0.3;
    sum += content(w + vec2(cos(a), sin(a)) * r * (0.55 + 0.45 * float(i & 1)), bx, by) * 0.1;
  }
  return sum;
}

vec3 studio(vec3 d) {
  vec2 a = vec2(atan(d.x, d.z), d.y);
  float key = smoothstep(0.42, 0.22, abs(a.x + 0.62)) * smoothstep(0.3, 0.12, abs(a.y - 0.5));
  float strip = smoothstep(0.12, 0.05, abs(a.x - 0.95)) * smoothstep(0.8, 0.35, abs(a.y - 0.05));
  float dome = smoothstep(0.0, 1.0, d.z) * 0.04;
  return vec3(18.0) * key + vec3(8.0) * strip + vec3(dome);
}

vec4 light(vec3 d, float weight) {
  vec3 c = studio(d) * weight;
  float a = clamp(max(c.r, max(c.g, c.b)), 0.0, 1.0);
  return vec4(min(c, vec3(a)), a);
}

vec2 landing(vec3 o, vec3 d, vec2 fallback) {
  if (d.z > -0.0005) return fallback;
  return o.xy + d.xy * (-o.z / d.z);
}

float shadowAt(vec2 w, out float caustic) {
  caustic = 0.0;
  if (uShadow <= 0.0) return 0.0;
  vec3 p = vec3(w, 0.0);
  vec2 footprint = uCenter.xy + uLight.xy / uLight.z * uCenter.z;
  if (length(w - footprint) > uBound * 1.6) return 0.0;
  float t = 2.0;
  float occlusion = 1.0;
  float deepest = 1e5;
  for (int i = 0; i < 28; i++) {
    float h = map(p + uLight * t);
    deepest = min(deepest, h);
    if (h > 0.0) occlusion = min(occlusion, 6.0 * h / t);
    if (t > uCenter.z * 2.6 + uBound * 2.0) break;
    t += clamp(abs(h) * 0.8, 2.0, uBound * 0.25);
  }
  if (deepest > 0.0) return (1.0 - clamp(occlusion, 0.0, 1.0)) * 0.36;
  float depth = -deepest / max(uBound, 1.0);
  caustic = smoothstep(0.12, 0.5, depth) * (uIor - 1.0) * 2.0;
  return exp(-depth * 14.0) * 0.42;
}

vec2 shadowSample(vec2 w) {
  if (uShadow <= 0.0) return vec2(0.0);
  vec2 uv = (w - uShadowBox.xy) / uShadowBox.zw;
  if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) return vec2(0.0);
  vec2 s = textureLod(uShadowMap, uv, 0.0).rg;
  return vec2(s.x * 0.42, s.y * 2.0);
}

vec2 lighting(vec2 w, float under) {
  vec2 s = shadowSample(w);
  float dark = s.x * uShadow * uPresence;
  float glow = clamp(s.y * uShadow * uPresence, 0.0, 1.0) * mix(0.12, 0.3, under);
  return vec2(dark * mix(0.45, 1.0, under), glow);
}

vec4 shade(vec4 color, vec2 factors) {
  vec3 rgb = color.rgb * (1.0 - factors.x);
  float alpha = color.a + factors.x - color.a * factors.x;
  rgb = vec3(factors.y) + rgb * (1.0 - factors.y);
  alpha = factors.y + alpha * (1.0 - factors.y);
  return vec4(rgb, alpha);
}

struct Trace {
  float mode;
  float cover;
  vec3 p;
  vec3 n;
  vec3 q;
  vec3 inside;
  vec3 exitNormal;
  vec3 exitDir;
  float escaped;
  float travel;
  float bounces;
};

Trace traceSurface(vec3 ro, vec3 rd, float eps, float pixel) {
  Trace tr;
  tr.mode = 0.0;
  tr.cover = 0.0;
  tr.p = vec3(0.0);
  tr.n = vec3(0.0, 0.0, 1.0);
  tr.q = vec3(0.0);
  tr.inside = vec3(0.0, 0.0, -1.0);
  tr.exitNormal = vec3(0.0, 0.0, 1.0);
  tr.exitDir = vec3(0.0, 0.0, -1.0);
  tr.escaped = 0.0;
  tr.travel = 0.0;
  tr.bounces = 0.0;
  vec3 oc = ro - uCenter;
  float b = dot(oc, rd);
  float c = dot(oc, oc) - uBound * uBound;
  float disc = b * b - c;
  if (disc <= 0.0 || uPresence <= 0.0) return tr;
  float sq = sqrt(disc);
  float t = max(-b - sq, 0.0);
  float tEnd = -b + sq;
  float closest = 1e5;
  float closestT = t;
  bool hit = false;
  for (int i = 0; i < 96; i++) {
    float d = map(ro + rd * t);
    if (d < closest) {
      closest = d;
      closestT = t;
    }
    if (d < eps) {
      hit = true;
      break;
    }
    t += d * 0.9;
    if (t > tEnd) break;
  }
  if (!hit && closest < pixel * 0.35) {
    hit = true;
    t = closestT;
  }
  if (!hit) {
    tr.cover = clamp(1.0 - closest / (pixel * 1.2), 0.0, 1.0) * uPresence;
    if (tr.cover > 0.0) {
      tr.mode = 1.0;
      tr.p = ro + rd * closestT;
      tr.n = normalAt(tr.p);
    }
    return tr;
  }
  tr.mode = 2.0;
  tr.p = ro + rd * t;
  tr.n = normalAt(tr.p);
  return tr;
}

void traceInterior(inout Trace tr, vec3 rd, float eps) {
  vec3 inside = refract(rd, tr.n, 1.0 / uIor);
  vec3 q = tr.p + inside * eps * 4.0;
  vec3 exitDir = inside;
  bool escaped = false;
  for (int bounce = 0; bounce < 3; bounce++) {
    for (int i = 0; i < 64; i++) {
      float d = map(q);
      if (d > -eps) break;
      float stepLength = max(-d * 0.9, eps);
      q += inside * stepLength;
      tr.travel += stepLength;
    }
    vec3 n2 = normalAt(q);
    tr.exitNormal = n2;
    vec3 out1 = refract(inside, -n2, uIor);
    if (dot(out1, out1) > 0.0) {
      exitDir = out1;
      escaped = true;
      break;
    }
    inside = reflect(inside, -n2);
    q += inside * eps * 4.0;
    tr.bounces += 1.0;
  }
  if (!escaped) exitDir = inside;
  if (exitDir.z > -0.2) exitDir = normalize(vec3(exitDir.xy, -0.2 - abs(exitDir.z)));
  tr.q = q;
  tr.inside = inside;
  tr.exitDir = exitDir;
  tr.escaped = escaped ? 1.0 : 0.0;
}

float bandOf(float cosi, float scatter) {
  return max(smoothstep(0.42, 0.12, cosi), smoothstep(0.06, 0.24, scatter));
}

vec4 shadeTrace(Trace tr, vec3 rd, vec4 background, vec4 tone, vec2 w, vec2 tx, vec2 ty, vec2 rx, vec2 ry) {
  if (tr.mode < 0.5) return background;
  vec3 mirrorDir = reflect(rd, tr.n);
  if (tr.mode < 1.5) {
    vec4 edgeTone = tone * uReflection * 0.8 + light(mirrorDir, uReflection) * 0.5;
    return mix(background, edgeTone + background * (1.0 - edgeTone.a), tr.cover * 0.7);
  }
  float cosi = clamp(-dot(rd, tr.n), 0.0, 1.0);
  float f0 = pow((uIor - 1.0) / (uIor + 1.0), 2.0);
  float fresnel = f0 + (1.0 - f0) * pow(1.0 - cosi, 5.0);
  float band = bandOf(cosi, (length(tx) + length(ty)) / max(uBound, 1.0));

  vec4 mirror = tone * uReflection;
  vec4 transmitted = tone;
  if (band < 1.0) {
    mirror = mirrorDir.z < -0.0005 ? frosted(landing(tr.p, mirrorDir, w), rx, ry) * uReflection : light(mirrorDir, uReflection);
    vec2 hitT = landing(tr.q, tr.exitDir, w);
    vec4 green = frosted(hitT, tx, ty);
    vec4 red = green;
    vec4 blue = green;
    if (tr.escaped > 0.5 && uDispersion > 0.0) {
      vec3 spread = vec3(-1.0, 0.0, 1.0) * uDispersion * 0.06;
      vec3 dirR = refract(tr.inside, -tr.exitNormal, uIor + spread.x);
      vec3 dirB = refract(tr.inside, -tr.exitNormal, uIor + spread.z);
      if (dot(dirR, dirR) > 0.0 && dirR.z < -0.2) red = frosted(landing(tr.q, dirR, hitT), tx, ty);
      if (dot(dirB, dirB) > 0.0 && dirB.z < -0.2) blue = frosted(landing(tr.q, dirB, hitT), tx, ty);
    }
    vec2 factors = lighting(hitT, 0.0);
    red = shade(red, factors);
    green = shade(green, factors);
    blue = shade(blue, factors);
    transmitted = mix(vec4(red.r, green.g, blue.b, green.a), tone, band);
    mirror = mix(mirror, tone * uReflection, band);
  }

  vec3 tint = pow(max(uTint.rgb, vec3(0.001)), vec3(uTint.a * tr.travel / max(uBound, 1.0)));
  transmitted.rgb *= tint;
  float body = (1.0 - dot(tint, vec3(0.3333))) * 0.7;
  transmitted += vec4(uTint.rgb * body, body) * (1.0 - transmitted.a);

  vec4 reflected = mirrorDir.z < -0.0005 ? mirror * fresnel : light(mirrorDir, uReflection * fresnel);
  vec4 glass = reflected + transmitted * (1.0 - reflected.a);
  float edge = 1.0 - smoothstep(0.04, 0.3, cosi);
  glass = mix(glass, mirror + background * (1.0 - mirror.a), edge);
  vec2 facing = normalize(vec2(-0.42, 0.55));
  float rimLight = pow(1.0 - cosi, 3.0) * (0.25 + 0.75 * abs(dot(normalize(tr.n.xy + 1e-5), facing))) * 0.55 * uReflection;
  rimLight *= smoothstep(0.0, 0.08, cosi);
  glass = vec4(rimLight) + glass * (1.0 - rimLight);
  return mix(background, glass, uPresence);
}

void main() {
  if (uPass > 0.5) {
    float caustic;
    float dark = shadowAt(uShadowBox.xy + gl_FragCoord.xy / uShadowSize * uShadowBox.zw, caustic);
    fragColor = vec4(dark / 0.42, caustic * 0.5, 0.0, 1.0);
    return;
  }
  vec2 w = gl_FragCoord.xy / uRatio;
  vec3 camera = vec3(uView * 0.5, uFocal);
  vec3 ro = camera;
  vec3 rd = normalize(vec3(w, 0.0) - camera);
  float pixel = 1.0 / uRatio;
  float eps = 0.25 * pixel;

  Trace tr = traceSurface(ro, rd, eps, pixel);
  if (tr.mode > 1.5) traceInterior(tr, rd, eps);
  vec2 hitT = tr.mode > 1.5 ? landing(tr.q, tr.exitDir, w) : w;
  vec2 hitR = tr.mode > 0.5 ? landing(tr.p, reflect(rd, tr.n), w) : w;
  vec2 tx = dFdx(hitT);
  vec2 ty = dFdy(hitT);
  vec2 rx = dFdx(hitR);
  vec2 ry = dFdy(hitR);
  vec2 wx = dFdx(w);
  vec2 wy = dFdy(w);

  vec4 background = shade(content(w, wx, wy), lighting(w, 1.0));
  vec4 tone = tr.mode > 0.5 ? content(uCenter.xy, vec2(uBound * 1.4, 0.0), vec2(0.0, uBound * 1.4)) : vec4(0.0);
  vec4 color = shadeTrace(tr, rd, background, tone, w, tx, ty, rx, ry);
  ${n?h:``}
  fragColor = color;
}`,g=(e,t,n)=>Math.min(n,Math.max(t,e)),ne=e=>{let t=String(e||``).trim(),n=/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(t);if(n){let e=n[1].length===3?n[1].replace(/./g,e=>e+e):n[1];return[0,2,4].map(t=>parseInt(e.slice(t,t+2),16)/255).concat(1)}let r=/^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)(?:[\s,/]+([\d.]+%?))?/i.exec(t);if(r){let e=r[4]===void 0?1:r[4].endsWith(`%`)?parseFloat(r[4])/100:parseFloat(r[4]);return[r[1],r[2],r[3]].map(e=>g(parseFloat(e)/255,0,1)).concat(g(e,0,1))}return null},_=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},re=e=>{let t=g(e,0,1);return t*t*t*(t*(t*6-15)+10)},v=(e,t,n)=>{let r=Math.cos(e/2),i=Math.sin(e/2),a=Math.cos(t/2),o=Math.sin(t/2),s=Math.cos(n/2),c=Math.sin(n/2);return[i*a*s-r*o*c,r*o*s+i*a*c,r*a*c-i*o*s,r*a*s+i*o*c]},ie=(e,t)=>[e[3]*t[0]+e[0]*t[3]+e[1]*t[2]-e[2]*t[1],e[3]*t[1]-e[0]*t[2]+e[1]*t[3]+e[2]*t[0],e[3]*t[2]+e[0]*t[1]-e[1]*t[0]+e[2]*t[3],e[3]*t[3]-e[0]*t[0]-e[1]*t[1]-e[2]*t[2]],ae=(e,t,n)=>{let r=e[0]*t[0]+e[1]*t[1]+e[2]*t[2]+e[3]*t[3],i=r<0?t.map(e=>-e):t;if(r=Math.abs(r),r>.9995){let t=e.map((e,t)=>e+(i[t]-e)*n),r=Math.hypot(...t);return t.map(e=>e/r)}let a=Math.acos(r),o=Math.sin(a),s=Math.sin((1-n)*a)/o,c=Math.sin(n*a)/o;return e.map((e,t)=>e*s+i[t]*c)},oe=(e,t)=>[Math.sin(e*.37)*t*.35+Math.sin(e*.71+1.3)*t*.12,Math.sin(e*.29+.8)*t*.2+Math.cos(e*.53)*t*.08],se=([e,t,n,r])=>[1-2*(t*t+n*n),2*(e*t+n*r),2*(e*n-t*r),2*(e*t-n*r),1-2*(e*e+n*n),2*(t*n+e*r),2*(e*n+t*r),2*(t*n-e*r),1-2*(e*e+t*t)],y=({text:e=`Look closer.`,textColor:t,fontFamily:n,fontWeight:m=600,fontSize:h,src:y,fit:b=`cover`,background:x=`transparent`,shape:S=`torus`,shapes:C,size:w=260,refraction:T=1,dispersion:E=.35,reflection:D=1,frost:O=0,color:k=`#ffffff`,tint:A=0,shadow:ce=.5,elevation:j=.4,interaction:M=`follow`,smoothness:le=.5,wobble:N=.5,spin:ue=.3,idle:de=!0,morphOnClick:P=!0,onShapeChange:F,position:I=[.5,.5],intro:fe=!0,maxDevicePixelRatio:pe=2,className:me=``,style:L,children:R})=>{let he=(0,r.useRef)(null),ge=(0,r.useRef)(null),_e=(0,r.useRef)(null),z=(0,r.useRef)(null),[B,V]=(0,r.useState)(0),H=Array.isArray(C)&&C.length?C.filter(e=>c.includes(e)):c,ve={text:String(e??``),textColor:t,fontFamily:n,fontWeight:m,fontSize:h,src:y,fit:b,background:ne(x)||[0,0,0,0],shape:c.includes(S)?S:`torus`,cycle:H.length?H:c,size:Math.max(16,w),ior:1+.5*g(T,0,2),dispersion:g(E,0,1),reflection:g(D,0,2),frost:g(O,0,1),color:ne(k)||[1,1,1,1],tint:g(A,0,1),shadow:g(ce,0,1),elevation:g(j,0,3),interaction:M,smoothness:g(le,0,1),wobble:g(N,0,1),spin:ue,idle:de,morphOnClick:P,onShapeChange:F,position:[g(I?.[0]??.5,0,1),g(I?.[1]??.5,0,1)],intro:fe,maxRatio:g(pe,.5,3)},U=(0,r.useRef)(ve);return U.current=ve,(0,r.useEffect)(()=>{z.current?.()}),(0,r.useEffect)(()=>{let e=he.current,t=ge.current;if(!e||!t)return;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`high-performance`});if(!n)return;let r=n.getExtension(`KHR_parallel_shader_compile`),i=_(n,n.VERTEX_SHADER,p),a=new Map,c=e=>{let t=e===`content`?e:`${e}>${+(T.ratio<1.75)}`;if(a.has(t))return a.get(t);let[r,o,s]=t.split(`>`),c=_(n,n.FRAGMENT_SHADER,t===`content`?ee:te(r,o,s===`1`)),l=n.createProgram();n.attachShader(l,i),n.attachShader(l,c),n.linkProgram(l);let u={program:l,fragment:c,uniforms:null,failed:!1};return a.set(t,u),u},m=e=>{if(e.failed)return!1;if(e.uniforms)return!0;if(r&&!n.getProgramParameter(e.program,r.COMPLETION_STATUS_KHR))return!1;if(!n.getProgramParameter(e.program,n.LINK_STATUS))return console.error(n.getShaderInfoLog(e.fragment)||n.getProgramInfoLog(e.program)),e.failed=!0,!1;let t={},i=n.getProgramParameter(e.program,n.ACTIVE_UNIFORMS);for(let r=0;r<i;r++){let i=n.getActiveUniform(e.program,r);i&&(t[i.name]=n.getUniformLocation(e.program,i.name))}return e.uniforms=t,!0},h=window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,ne=n.createVertexArray(),y=()=>{let e=n.createTexture();return n.bindTexture(n.TEXTURE_2D,e),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR_MIPMAP_LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,1,1,0,n.RGBA,n.UNSIGNED_BYTE,new Uint8Array(4)),n.generateMipmap(n.TEXTURE_2D),e},b=y(),x=y(),S=n.createTexture();n.bindTexture(n.TEXTURE_2D,S),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,s,s,0,n.RGBA,n.UNSIGNED_BYTE,null);let C=n.createFramebuffer();n.bindFramebuffer(n.FRAMEBUFFER,C),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,S,0),n.bindFramebuffer(n.FRAMEBUFFER,null);let w=document.createElement(`canvas`),T={width:1,height:1,ratio:1},E={src:null,clip:null,image:null,ready:!1,width:1,height:1},D={key:``,ready:!1},O={x:0,y:0,inside:!1,down:!1,grabbed:!1,offsetX:0,offsetY:0,startX:0,startY:0},k={x:0,y:0,vx:0,vy:0,spin:0,ripple:0,dirX:1,dirY:0,anchorX:0,anchorY:0},A={stretch:1,vstretch:0,tiltX:0,vtiltX:0,tiltY:0,vtiltY:0,scale:0,vscale:0},ce=!1,j=!1,M={from:U.current.shape,to:U.current.shape,t:1,pending:null},le=U.current.shape,N=U.current.intro&&!h&&B===0?0:1;N===1&&(A.scale=1);let ue=0,de=Math.random()*20,P=0,F=!1,I=0,fe=0,pe=1e3/60,me=0,L=!1,R=!0,H=document.visibilityState!==`hidden`,ve=!1,ye=null,W=()=>{let r=U.current,i=getComputedStyle(e),a=r.fontFamily||i.fontFamily||`sans-serif`,o=r.textColor||i.color||`#ffffff`,s=t.width,c=t.height,l=[r.text,a,o,r.fontWeight,r.fontSize,s,c].join(`|`);if(l===D.key)return;D.key=l,w.width=s,w.height=c;let u=w.getContext(`2d`);u.clearRect(0,0,s,c);let d=r.text.split(`
`);if(r.text.trim()){let e=T.ratio,t=e=>`${r.fontWeight} ${e}px ${a}`,n=r.fontSize?r.fontSize*e:c*.36;if(!r.fontSize){u.font=t(100);let e=Math.max(...d.map(e=>u.measureText(e).width),1);n=Math.min(s*.84*100/e,c*.64/(d.length*1.02))}u.font=t(n),u.fillStyle=o,u.textAlign=`center`,u.textBaseline=`alphabetic`,`letterSpacing`in u&&(u.letterSpacing=`${-.03*n}px`);let i=u.measureText(`Hg`),l=i.actualBoundingBoxAscent||n*.72,f=i.actualBoundingBoxDescent||n*.2,p=n*1.02,ee=(c-(p*(d.length-1)+l+f))/2+l;d.forEach(e=>{u.fillText(e,s/2,ee),ee+=p})}n.bindTexture(n.TEXTURE_2D,x),n.pixelStorei(n.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!0),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,w),n.pixelStorei(n.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),n.generateMipmap(n.TEXTURE_2D),D.ready=!!r.text.trim()},be=()=>{E.clip&&(E.clip.pause(),E.clip.removeAttribute(`src`),E.clip.load(),E.clip=null)},xe=()=>{let e=U.current;if(e.src!==E.src&&(be(),E.src=e.src,E.ready=!1,E.image=null,e.src)){if(f.test(e.src)){let t=document.createElement(`video`);t.crossOrigin=`anonymous`,t.muted=!0,t.loop=!0,t.playsInline=!0,t.autoplay=!0,t.preload=`auto`,t.src=e.src,t.addEventListener(`loadeddata`,()=>{E.clip===t&&(E.width=t.videoWidth||1,E.height=t.videoHeight||1,E.ready=!0,G())}),t.play().catch(()=>{}),E.clip=t}else{let t=new Image;t.crossOrigin=`anonymous`,t.decoding=`async`,t.onload=()=>{F||E.image!==t||(E.width=t.naturalWidth||1,E.height=t.naturalHeight||1,n.bindTexture(n.TEXTURE_2D,b),n.pixelStorei(n.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!0),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,t),n.pixelStorei(n.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),n.generateMipmap(n.TEXTURE_2D),E.ready=!0,G())},t.src=e.src,E.image=t}}},Se=!1,Ce=()=>{let n=U.current,r=e.getBoundingClientRect(),i=Math.max(1,r.width),a=Math.max(1,r.height),s=Math.min(window.devicePixelRatio||1,n.maxRatio,Math.sqrt(o/(i*a))),c=Math.max(1,Math.round(i*s)),l=Math.max(1,Math.round(a*s));if((t.width!==c||t.height!==l)&&(t.width=c,t.height=l),T.width=i,T.height=a,T.ratio=c/i,!ce)k.x=n.position[0]*i,k.y=n.position[1]*a,k.anchorX=k.x,k.anchorY=k.y,ce=!0;else if(n.interaction===`drag`){let e=Te()*1.08;k.anchorX=g(k.anchorX,e,Math.max(e,i-e)),k.anchorY=g(k.anchorY,e,Math.max(e,a-e))}W()},we=()=>{Se=!0,G()},Te=()=>{let e=U.current;return Math.min(e.size/2,Math.min(T.width,T.height)*.36)},Ee=(e,t)=>{n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,b),n.uniform1i(e.uMedia,0),n.activeTexture(n.TEXTURE1),n.bindTexture(n.TEXTURE_2D,x),n.uniform1i(e.uText,1),n.uniform2f(e.uView,T.width,T.height),n.uniform1f(e.uRatio,T.ratio);let r=[0,0,1,1];if(E.ready){let e=T.width/T.height,n=E.width/E.height;if(n>e==(t.fit!==`contain`)){let t=n/e;r=[(1-t)/2,0,t,1]}else{let t=e/n;r=[0,(1-t)/2,1,t]}}n.uniform4f(e.uMediaRect,r[0],r[1],r[2],r[3]),n.uniform1f(e.uMediaOn,+!!E.ready),n.uniform1f(e.uTextOn,+!!D.ready);let i=t.background;n.uniform4f(e.uBackground,i[0]*i[3],i[1]*i[3],i[2]*i[3],i[3])},De=()=>{let e=U.current,t=Te(),n=e.idle&&!h?oe(de,t):[0,0],r=t*1.08;k.anchorX=g(k.x,r,Math.max(r,T.width-r))-n[0],k.anchorY=g(k.y,r,Math.max(r,T.height-r))-n[1]},Oe=(e,t,n,r,i)=>{let a=`v${e}`,o=Math.max(1,Math.ceil(i/(1/240))),s=i/o;for(let i=0;i<o;i++)A[a]+=(n*n*(t-A[e])-2*r*n*A[a])*s,A[e]+=A[a]*s;let c=Math.abs(t-A[e])<5e-4&&Math.abs(A[a])<.002;return c&&(A[e]=t,A[a]=0),!c},ke=e=>{if(P=0,Se&&(Se=!1,Ce()),ve)return;let r=e-fe;if(fe=e,r>2&&r<100&&(pe+=(r-pe)*.1),L&&me<Math.round(12/pe)-1){me+=1,R&&H&&(P=requestAnimationFrame(ke));return}me=0;let i=U.current,a=g((e-I)/1e3||0,0,.05);I=Math.max(I,e),ue+=a;let o=!1;if(i.shape!==le&&(le=i.shape,M.pending=i.shape),M.pending&&M.t>=1){let e=`${M.to}>${M.pending}`,t=c(e);m(t)&&(c(`${M.pending}>${M.pending}`),M.from=M.to,M.to=M.pending,M.pending=null,M.t=0,A.vstretch-=2.5*i.wobble,M.to!==M.from&&i.onShapeChange?.(M.to)),o=!0}if(M.t<1&&(M.t=Math.min(1,M.t+a/(h?.35:.85)),o=!0),i.morphOnClick&&i.cycle.length>1&&!M.pending){let e=i.cycle.indexOf(M.to);c(`${M.to}>${i.cycle[(e+1)%i.cycle.length]}`)}let f=Te();!O.grabbed&&i.interaction!==`drag`&&(k.anchorX=i.position[0]*T.width,k.anchorY=i.position[1]*T.height);let p=i.idle&&!h;p&&!O.grabbed&&(de+=a,o=!0);let ee=p?oe(de,f):[0,0],te=k.anchorX+ee[0],_=k.anchorY+ee[1];i.interaction===`follow`&&O.inside&&(te=O.x,_=O.y);let y=(O.grabbed?34:24)*.18**i.smoothness*(h?1.6:1),x=Math.max(1,Math.ceil(a/(1/240))),w=a/x;if(O.grabbed&&(te=O.x-O.offsetX,_=O.y-O.offsetY,j=!1),j){let e=f*1.08;for(let t=0;t<x;t++){k.x+=k.vx*w,k.y+=k.vy*w;let t=Math.exp(-w*1.4);k.vx*=t,k.vy*=t,(k.x<e||k.x>T.width-e)&&(k.x=g(k.x,e,Math.max(e,T.width-e)),A.vstretch-=Math.min(4,Math.abs(k.vx)*.0016)*i.wobble,k.vx*=-.62),(k.y<e||k.y>T.height-e)&&(k.y=g(k.y,e,Math.max(e,T.height-e)),A.vstretch-=Math.min(4,Math.abs(k.vy)*.0016)*i.wobble,k.vy*=-.62)}Math.hypot(k.vx,k.vy)<30&&(j=!1,De()),o=!0}else{for(let e=0;e<x;e++)k.vx+=(y*y*(te-k.x)-1.72*y*k.vx)*w,k.vy+=(y*y*(_-k.y)-1.72*y*k.vy)*w,k.x+=k.vx*w,k.y+=k.vy*w;(Math.abs(te-k.x)+Math.abs(_-k.y)>.05||Math.hypot(k.vx,k.vy)>.5)&&(o=!0)}let D=Math.hypot(k.vx,k.vy);D>1&&(k.dirX=k.vx/D,k.dirY=k.vy/D);let ce=1+g(D/1800,0,.55)*i.wobble*+!h;o=Oe(`stretch`,ce,13,.32,a)||o;let F=h?0:45e-5;o=Oe(`tiltX`,g(k.vy*F,-.7,.7),9,.5,a)||o,o=Oe(`tiltY`,g(k.vx*F,-.7,.7),9,.5,a)||o,!h&&(M.to===`blob`||M.from===`blob`&&M.t<1)&&(o=!0),!h&&i.spin&&(k.spin+=a*i.spin,o=!0);let he=M.t<1?`${M.from}>${M.to}`:`${M.to}>${M.to}`,ge=c(he);if(m(ge)?ye=ge:o=!0,ye&&(N<1&&(N=Math.min(1,N+a/.5),o=!0),o=Oe(`scale`,1,11,.52,a)||o),k.ripple+=((M.t<1?.05*i.wobble*Math.sin(Math.PI*M.t):0)-k.ripple)*(1-Math.exp(-a/.08)),E.clip&&E.ready&&!E.clip.paused&&(n.bindTexture(n.TEXTURE_2D,b),n.pixelStorei(n.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!0),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,E.clip),n.pixelStorei(n.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),n.generateMipmap(n.TEXTURE_2D),o=!0),!ye){let e=c(`content`);m(e)&&(n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.useProgram(e.program),n.bindVertexArray(ne),Ee(e.uniforms,i),n.drawArrays(n.TRIANGLES,0,3)),R&&H&&(P=requestAnimationFrame(ke));return}let z=re(M.t),B=f/(l[M.from]+(l[M.to]-l[M.from])*z),V=Math.max(.001,A.scale),W=ae(v(...u[M.from]),v(...u[M.to]),z),be=d[M.from][0]+(d[M.to][0]-d[M.from][0])*z,xe=d[M.from][1]+(d[M.to][1]-d[M.from][1])*z,we=k.spin%(Math.PI*2),G=ae([0,0,0,1],v(0,we,0),be),Ae=ae([0,0,0,1],v(0,0,we),xe);W=ie(ie(v(Math.sin(k.spin*.6)*.18*be,0,0),G),W),W=ie(Ae,W),W=ie(v(A.tiltX,A.tiltY,0),W);let K=se(W),q=Math.max(.2,A.stretch),J=1/Math.sqrt(q),Y=k.dirX,X=-k.dirY,je=[1/J+(1/q-1/J)*Y*Y,(1/q-1/J)*Y*X,0,(1/q-1/J)*Y*X,1/J+(1/q-1/J)*X*X,0,0,0,1/J],Me=[K[0],K[3],K[6],K[1],K[4],K[7],K[2],K[5],K[8]],Ne=new Float32Array(9);for(let e=0;e<3;e++)for(let t=0;t<3;t++){let n=0;for(let r=0;r<3;r++)n+=Me[r*3+t]*je[e*3+r];Ne[e*3+t]=n/(B*V)}let Pe=Math.min(q,J),Fe=Math.max(q,J),Z=Math.max(T.width,T.height)*1.6,Ie=B*(.35+i.elevation),Le=T.height-k.y,Re=T.width/2+(k.x-T.width/2)*((Z-Ie)/Z),ze=T.height/2+(Le-T.height/2)*((Z-Ie)/Z),Be=_e.current;if(Be){let e=f*V*2;Be.style.width=`${e.toFixed(1)}px`,Be.style.height=`${e.toFixed(1)}px`,Be.style.transform=`translate3d(${(k.x-e/2).toFixed(1)}px, ${(k.y-e/2).toFixed(1)}px, 0)`}let Q=ye.uniforms;n.useProgram(ye.program),n.bindVertexArray(ne),Ee(Q,i),n.uniform1f(Q.uFocal,Z),n.uniform3f(Q.uCenter,Re,ze,Ie),n.uniformMatrix3fv(Q.uInverse,!1,Ne),n.uniform1f(Q.uScale,B*V*Pe);let Ve=f*V*Fe*1.08+2;n.uniform1f(Q.uBound,Ve),n.uniform1f(Q.uMorph,z),n.uniform1f(Q.uRipple,k.ripple),n.uniform1f(Q.uTime,h?0:ue),n.uniform1f(Q.uIor,i.ior),n.uniform1f(Q.uDispersion,i.dispersion),n.uniform1f(Q.uReflection,i.reflection),n.uniform1f(Q.uFrost,i.frost),n.uniform4f(Q.uTint,i.color[0],i.color[1],i.color[2],i.tint*1.6),n.uniform1f(Q.uShadow,i.shadow);let $=[-.42,.55,1],He=Math.hypot(...$);n.uniform3f(Q.uLight,$[0]/He,$[1]/He,$[2]/He),n.uniform1f(Q.uPresence,N);let Ue=Ve*1.6*(s/154)+1,We=Re+$[0]/$[2]*Ie,Ge=ze+$[1]/$[2]*Ie;n.uniform4f(Q.uShadowBox,We-Ue,Ge-Ue,Ue*2,Ue*2),n.uniform2f(Q.uShadowSize,s,s),n.uniform1i(Q.uShadowMap,2),n.activeTexture(n.TEXTURE2),n.bindTexture(n.TEXTURE_2D,null),i.shadow>0&&(n.bindFramebuffer(n.FRAMEBUFFER,C),n.viewport(0,0,s,s),n.uniform1f(Q.uPass,1),n.drawArrays(n.TRIANGLES,0,3),n.bindFramebuffer(n.FRAMEBUFFER,null),n.bindTexture(n.TEXTURE_2D,S)),n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.uniform1f(Q.uPass,0),n.drawArrays(n.TRIANGLES,0,3),L=!O.grabbed&&!j&&M.t>=1&&!M.pending&&N>=1&&Math.abs(i.spin)<=1&&Math.hypot(k.vx,k.vy)<120&&Math.abs(A.vstretch)+Math.abs(A.vtiltX)+Math.abs(A.vtiltY)+Math.abs(A.vscale)<.05,o&&R&&H&&(P=requestAnimationFrame(ke))},G=()=>{!P&&!ve&&R&&H&&(I=performance.now(),P=requestAnimationFrame(ke))};z.current=()=>{L=!1,xe(),we(),G()};let Ae=t=>{let n=e.getBoundingClientRect();return{x:t.clientX-n.left,y:t.clientY-n.top,inside:t.clientX>=n.left&&t.clientX<=n.right&&t.clientY>=n.top&&t.clientY<=n.bottom}},K=e=>{let t=Ae(e);O.x=t.x,O.y=t.y,O.inside=t.inside,(t.inside||O.grabbed)&&(L=!1),G()},q=t=>{let n=U.current,r=Ae(t);if(!r.inside)return;O.x=r.x,O.y=r.y,O.inside=!0,O.down=!0;let i=Math.hypot(r.x-k.x,r.y-k.y)<Te()*1.1;n.interaction===`drag`&&i&&(O.grabbed=!0,e.setAttribute(`data-grabbing`,``),j=!1,O.offsetX=r.x-k.x,O.offsetY=r.y-k.y),O.startX=r.x,O.startY=r.y,L=!1,G()},J=t=>{let n=U.current;if(!O.down)return;O.down=!1;let r=Ae(t),i=Math.hypot(r.x-O.startX,r.y-O.startY)>6,a=Math.hypot(r.x-k.x,r.y-k.y)<Te()*1.1;if(O.grabbed&&(O.grabbed=!1,e.removeAttribute(`data-grabbing`),j=Math.hypot(k.vx,k.vy)>60,j||De()),!i&&a&&r.inside&&(A.vstretch-=3*n.wobble,n.morphOnClick&&n.cycle.length>1)){let e=n.cycle.indexOf(M.pending||M.to);M.pending=n.cycle[(e+1)%n.cycle.length]}t.pointerType!==`mouse`&&(O.inside=!1),L=!1,G()},Y=()=>{L=!1,O.inside=!1,O.down=!1,O.grabbed&&(O.grabbed=!1,e.removeAttribute(`data-grabbing`),De()),G()};window.addEventListener(`pointermove`,K,{passive:!0}),window.addEventListener(`pointerdown`,q,{passive:!0}),window.addEventListener(`pointerup`,J,{passive:!0}),window.addEventListener(`pointercancel`,Y,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,Y);let X=e=>{e.preventDefault(),ve=!0,cancelAnimationFrame(P),P=0},je=()=>V(e=>e+1);t.addEventListener(`webglcontextlost`,X),t.addEventListener(`webglcontextrestored`,je);let Me=new ResizeObserver(()=>{we(),G()});Me.observe(e);let Ne=()=>{E.clip&&(R&&H?E.clip.play().catch(()=>{}):E.clip.pause())},Pe=new IntersectionObserver(e=>{R=e.some(e=>e.isIntersecting),Ne(),G()});Pe.observe(e);let Fe=()=>{H=document.visibilityState!==`hidden`,Ne(),G()};document.addEventListener(`visibilitychange`,Fe);let Z=new MutationObserver(()=>{W(),G()});return Z.observe(document.documentElement,{attributes:!0,attributeFilter:[`class`,`style`,`data-theme`]}),document.fonts?.ready&&document.fonts.ready.then(()=>{F||(D.key=``,W(),G())}),we(),c(`content`),c(`${U.current.shape}>${U.current.shape}`),xe(),G(),()=>{F=!0,cancelAnimationFrame(P),z.current=null,Me.disconnect(),Pe.disconnect(),Z.disconnect(),window.removeEventListener(`pointermove`,K),window.removeEventListener(`pointerdown`,q),window.removeEventListener(`pointerup`,J),window.removeEventListener(`pointercancel`,Y),document.documentElement.removeEventListener(`pointerleave`,Y),document.removeEventListener(`visibilitychange`,Fe),t.removeEventListener(`webglcontextlost`,X),t.removeEventListener(`webglcontextrestored`,je),be(),n.isContextLost()||(a.forEach(e=>{n.deleteProgram(e.program),n.deleteShader(e.fragment)}),n.deleteShader(i),n.deleteTexture(b),n.deleteTexture(x),n.deleteTexture(S),n.deleteFramebuffer(C),n.deleteVertexArray(ne))}},[B]),(0,i.jsxs)(`div`,{ref:he,className:`group relative h-full w-full overflow-hidden ${me}`.trim(),style:L,"data-interaction":M,"data-clickable":P?``:void 0,children:[(0,i.jsx)(`canvas`,{ref:ge,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`}),(0,i.jsx)(`div`,{ref:_e,className:a[M===`drag`?`drag`:M===`static`&&P?`button`:`none`],"aria-hidden":`true`}),e?(0,i.jsx)(`p`,{className:`sr-only whitespace-pre-line`,children:e}):null,R?(0,i.jsx)(`div`,{className:`pointer-events-none absolute inset-0 [&>*]:pointer-events-auto`,children:R}):null]})};export{y as default};