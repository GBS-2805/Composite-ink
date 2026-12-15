import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=1100,o=380,s=10,c=a/(2*o),l=5,u=4,d=.55,f=a*.75,p=.42,m={small:{h:36,px:16,fs:13,k:.82},medium:{h:44,px:22,fs:14,k:1},large:{h:52,px:26,fs:16,k:1.18},"extra-large":{h:60,px:30,fs:18,k:1.36}},h=(e,t,n)=>Math.min(n,Math.max(t,e)),g=(e,t)=>Number.isFinite(Number(e))&&e!==null&&e!==``?Number(e):t,_=e=>{let t=h(e,0,1);return t*t*(3-2*t)},v=e=>{let t=h(e,0,1);return t*t*t*(10+t*(6*t-15))},y=e=>{let t=h(e,0,1);return 30*t*t*(1-t)*(1-t)},b=e=>{let t=h(e,0,1);return 60*t*(1-t)*(1-2*t)},x=(e,t)=>Math.sin(e*1.31+t)*.5+Math.sin(e*2.73+t*1.7)*.3+Math.sin(e*5.19+t*2.3)*.2,ee=(e,t)=>Math.cos(e*1.31+t)*.655+Math.cos(e*2.73+t*1.7)*.819+Math.cos(e*5.19+t*2.3)*1.038,S=e=>{let t=String(e||``).replace(`#`,``),n=t.length===3?t.replace(/(.)/g,`$1$1`):t.padEnd(6,`0`).slice(0,6),r=parseInt(n,16);return Number.isFinite(r)?[(r>>16&255)/255,(r>>8&255)/255,(r&255)/255]:[1,1,1]},C=`#version 300 es
out vec2 vUv;
void main() {
  vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
  vUv = p;
  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}`,w=`#version 300 es
precision highp float;
precision highp sampler2D;
in vec2 vUv;
out vec4 outColor;
`,T=`
uniform vec4 uJetA[${u}];
uniform vec4 uJetB[${u}];
uniform float uJetBend[${u}];
float jetWeight(vec2 p, vec4 a, vec4 b, out float along) {
  vec2 rel = p - a.xy;
  along = dot(rel, a.zw);
  vec2 off = rel - a.zw * clamp(along, 0.0, b.z);
  return exp(-dot(off, off) / (b.y * b.y)) * smoothstep(-b.y, 0.0, along);
}
`,E=`
float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}
float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}
`,D=`${w}
uniform sampler2D uVelocity;
uniform sampler2D uSource;
uniform vec2 uWorld;
uniform float uDt;
uniform float uKeep;
void main() {
  vec2 v = textureLod(uVelocity, vUv, 0.0).xy;
  if (!(abs(v.x) < 4000.0 && abs(v.y) < 4000.0)) v = vec2(0.0);
  vec4 c = textureLod(uSource, vUv - uDt * v / uWorld, 0.0) * uKeep;
  outColor = all(lessThan(abs(c), vec4(1e4))) ? c : vec4(0.0);
}`,O=`${w}
uniform sampler2D uVelocity;
uniform sampler2D uDye;
uniform vec2 uWorld;
uniform float uDt;
uniform float uBuoyancy;
uniform float uLift;
uniform float uDamping;
uniform float uSpread;
uniform float uSplash;
uniform float uFriction;
uniform float uWind;
uniform vec3 uKick;
uniform vec4 uCraft;
uniform vec4 uCraftMotion;
uniform vec2 uTurb;
uniform float uTime;
uniform float uObstacle;
${T}
${E}
vec2 curlNoise(vec2 p) {
  float e = 0.35;
  float a = noise(p + vec2(0.0, e));
  float b = noise(p - vec2(0.0, e));
  float c = noise(p + vec2(e, 0.0));
  float d = noise(p - vec2(e, 0.0));
  return vec2(a - b, d - c) / (2.0 * e);
}
void main() {
  vec2 p = vUv * uWorld;
  vec2 v = textureLod(uVelocity, vUv, 0.0).xy;
  vec2 d = textureLod(uDye, vUv, 1.0).xy;
  float smokeHere = smoothstep(0.02, 0.4, d.x + d.y);
  vec2 tq = p / uTurb.y;
  vec2 turb = curlNoise(tq + vec2(uTime * 0.21, -uTime * 0.37)) + 0.5 * curlNoise(tq * 2.3 + vec2(-uTime * 0.53, uTime * 0.29) + 7.0);
  v += turb * uTurb.x * smokeHere * uDt;
  v.y += (uBuoyancy * d.y + uLift * d.x) * uDt;
  v /= 1.0 + uDamping * uDt;
  v.x /= 1.0 + uFriction * exp(-p.y / 18.0) * uDt;
  v.x += (uWind - v.x) * (1.0 - exp(-0.35 * uDt)) * smoothstep(0.0, 60.0, p.y);
  for (int i = 0; i < ${u}; i++) {
    vec4 b = uJetB[i];
    if (b.w <= 0.0) continue;
    vec4 a = uJetA[i];
    vec2 rel = p - a.xy;
    float along = dot(rel, a.zw);
    float across = dot(rel, vec2(-a.w, a.z));
    float reach = a.w < -0.2 ? a.y / -a.w : max(b.z, 1.0);
    float bn = clamp(along / max(reach, 1.0), 0.0, 1.0);
    across -= uJetBend[i] * bn * bn;
    vec2 dir = normalize(a.zw + vec2(-a.w, a.z) * (2.0 * uJetBend[i] * bn / max(reach, 1.0)));
    float sN = clamp(along / max(b.z, 1.0), 0.0, 1.0);
    float R = b.y + uSpread * clamp(along, 0.0, b.z);
    float wr = exp(-across * across / (R * R));
    float wa = smoothstep(-b.y, 0.0, along) * (1.0 - smoothstep(0.55, 1.0, sN));
    float rate = mix(46.0, 7.0, sN);
    float w = (1.0 - exp(-uDt * rate)) * wr * wa * clamp(b.w * 3.0, 0.0, 1.0);
    float U = b.x * sqrt(b.y / R);
    v = mix(v, dir * U, w);
  }
  for (int i = 0; i < ${u}; i++) {
    vec4 b = uJetB[i];
    if (b.w <= 0.0) continue;
    vec4 a = uJetA[i];
    if (a.w > -0.2) continue;
    float reach = a.y / -a.w;
    float gx = a.x + a.z * reach - a.w * uJetBend[i];
    float near = exp(-reach / uKick.x);
    float sx = uKick.y + reach * 0.25;
    float kx = (p.x - gx) / (sx * 1.6);
    float ky = p.y / (uKick.z * 1.5);
    float k = exp(-kx * kx - ky * ky);
    float side = clamp((p.x - gx) / sx, -1.0, 1.0);
    v += uDt * uSplash * b.w * near * k * vec2(side * 0.7, 0.9);
  }
  vec2 q = p - uCraft.xy;
  float c = cos(uCraftMotion.z);
  float s = sin(uCraftMotion.z);
  vec2 lq = vec2(c * q.x + s * q.y, -s * q.x + c * q.y);
  vec2 e = abs(lq) - uCraft.zw + uCraft.w;
  float sd = length(max(e, 0.0)) + min(max(e.x, e.y), 0.0) - uCraft.w;
  float inside = smoothstep(2.0, -2.0, sd) * uObstacle;
  vec2 cv = uCraftMotion.xy + uCraftMotion.w * vec2(-q.y, q.x);
  v = mix(v, cv, inside);
  float speed = length(v);
  if (!(speed < 1e5)) v = vec2(0.0);
  else if (speed > 2600.0) v *= 2600.0 / speed;
  outColor = vec4(v, 0.0, 1.0);
}`,k=`${w}
uniform sampler2D uVelocity;
uniform vec2 uTexel;
void main() {
  float L = textureLod(uVelocity, vUv - vec2(uTexel.x, 0.0), 0.0).y;
  float R = textureLod(uVelocity, vUv + vec2(uTexel.x, 0.0), 0.0).y;
  float B = textureLod(uVelocity, vUv - vec2(0.0, uTexel.y), 0.0).x;
  float T = textureLod(uVelocity, vUv + vec2(0.0, uTexel.y), 0.0).x;
  outColor = vec4(0.5 * (R - L - T + B), 0.0, 0.0, 1.0);
}`,A=`${w}
uniform sampler2D uVelocity;
uniform sampler2D uCurl;
uniform vec2 uTexel;
uniform float uStrength;
uniform float uDt;
void main() {
  float L = textureLod(uCurl, vUv - vec2(uTexel.x, 0.0), 0.0).x;
  float R = textureLod(uCurl, vUv + vec2(uTexel.x, 0.0), 0.0).x;
  float B = textureLod(uCurl, vUv - vec2(0.0, uTexel.y), 0.0).x;
  float T = textureLod(uCurl, vUv + vec2(0.0, uTexel.y), 0.0).x;
  float C = textureLod(uCurl, vUv, 0.0).x;
  vec2 f = 0.5 * vec2(abs(T) - abs(B), abs(R) - abs(L));
  f /= length(f) + 1e-4;
  f *= uStrength * C;
  f.y *= -1.0;
  vec2 v = textureLod(uVelocity, vUv, 0.0).xy + f * uDt;
  if (!(abs(v.x) < 4000.0 && abs(v.y) < 4000.0)) v = vec2(0.0);
  outColor = vec4(v, 0.0, 1.0);
}`,j=`${w}
uniform sampler2D uVelocity;
uniform vec2 uTexel;
void main() {
  vec2 C = textureLod(uVelocity, vUv, 0.0).xy;
  float L = textureLod(uVelocity, vUv - vec2(uTexel.x, 0.0), 0.0).x;
  float R = textureLod(uVelocity, vUv + vec2(uTexel.x, 0.0), 0.0).x;
  float B = textureLod(uVelocity, vUv - vec2(0.0, uTexel.y), 0.0).y;
  float T = textureLod(uVelocity, vUv + vec2(0.0, uTexel.y), 0.0).y;
  if (vUv.y - uTexel.y < 0.0) B = -C.y;
  outColor = vec4(0.5 * (R - L + T - B), 0.0, 0.0, 1.0);
}`,M=`
float pressureAt(sampler2D tex, vec2 uv, vec2 texel, float c, int side) {
  if (side == 0 && uv.x - texel.x < 0.0) return 0.0;
  if (side == 1 && uv.x + texel.x > 1.0) return 0.0;
  if (side == 2 && uv.y - texel.y < 0.0) return c;
  if (side == 3 && uv.y + texel.y > 1.0) return 0.0;
  vec2 o = side == 0 ? vec2(-texel.x, 0.0) : side == 1 ? vec2(texel.x, 0.0) : side == 2 ? vec2(0.0, -texel.y) : vec2(0.0, texel.y);
  return textureLod(tex, uv + o, 0.0).x;
}
`,N=`${w}
uniform sampler2D uPressure;
uniform sampler2D uDivergence;
uniform vec2 uTexel;
${M}
void main() {
  float C = textureLod(uPressure, vUv, 0.0).x;
  float L = pressureAt(uPressure, vUv, uTexel, C, 0);
  float R = pressureAt(uPressure, vUv, uTexel, C, 1);
  float B = pressureAt(uPressure, vUv, uTexel, C, 2);
  float T = pressureAt(uPressure, vUv, uTexel, C, 3);
  float div = textureLod(uDivergence, vUv, 0.0).x;
  float pr = (L + R + B + T - div) * 0.25;
  outColor = vec4(abs(pr) < 1e6 ? pr : 0.0, 0.0, 0.0, 1.0);
}`,P=`${w}
uniform sampler2D uPressure;
uniform sampler2D uVelocity;
uniform vec2 uTexel;
${M}
void main() {
  float C = textureLod(uPressure, vUv, 0.0).x;
  float L = pressureAt(uPressure, vUv, uTexel, C, 0);
  float R = pressureAt(uPressure, vUv, uTexel, C, 1);
  float B = pressureAt(uPressure, vUv, uTexel, C, 2);
  float T = pressureAt(uPressure, vUv, uTexel, C, 3);
  vec2 v = textureLod(uVelocity, vUv, 0.0).xy - 0.5 * vec2(R - L, T - B);
  if (vUv.y - uTexel.y < 0.0) v.y = max(v.y, 0.0);
  if (!(abs(v.x) < 4000.0 && abs(v.y) < 4000.0)) v = vec2(0.0);
  outColor = vec4(v, 0.0, 1.0);
}`,F=`${w}
uniform sampler2D uSource;
uniform vec2 uStep;
void main() {
  vec2 c = textureLod(uSource, vUv, 0.0).xy * 0.2270270;
  c += textureLod(uSource, vUv + uStep * 1.3846154, 0.0).xy * 0.3162162;
  c += textureLod(uSource, vUv - uStep * 1.3846154, 0.0).xy * 0.3162162;
  c += textureLod(uSource, vUv + uStep * 3.2307692, 0.0).xy * 0.0702703;
  c += textureLod(uSource, vUv - uStep * 3.2307692, 0.0).xy * 0.0702703;
  outColor = vec4(c, 0.0, 1.0);
}`,I=`${w}
uniform sampler2D uSource;
uniform float uScale;
void main() {
  outColor = textureLod(uSource, vUv, 0.0) * uScale;
}`,L=`${w}
uniform sampler2D uVelocity;
uniform sampler2D uSource;
uniform vec2 uWorld;
uniform float uDt;
uniform vec2 uKeep;
uniform vec4 uRate;
uniform vec4 uCol;
uniform vec3 uKick;
uniform float uDisperse;
uniform float uDispV;
uniform vec4 uCraft;
uniform vec4 uCraftMotion;
uniform vec2 uGap;
uniform float uJetX[${u}];
uniform float uJetN;
uniform float uFloor;
uniform float uTime;
${T}
${E}
void main() {
  vec2 v = textureLod(uVelocity, vUv, 0.0).xy;
  vec2 val = textureLod(uSource, vUv - uDt * v / uWorld, 0.0).xy * uKeep;
  val.x *= exp(-uDisperse * max(length(v) - uDispV, 0.0) * 0.01 * uDt);
  {
    vec2 q = vUv * uWorld - uCraft.xy;
    float c = cos(uCraftMotion.z);
    float sn = sin(uCraftMotion.z);
    vec2 lq = vec2(c * q.x + sn * q.y, -sn * q.x + c * q.y);
    float belly = uCraft.y - uCraft.w - 7.0;
    float depth = 0.68 * belly * smoothstep(40.0, 110.0, belly);
    float below = -lq.y - uCraft.w;
    float wy = smoothstep(-4.0, 6.0, below) * (1.0 - smoothstep(depth * 0.7, depth, below));
    float nearest = 1e4;
    float outer = 0.0;
    for (int k = 0; k < ${u}; k++) {
      if (float(k) >= uJetN) break;
      nearest = min(nearest, abs(lq.x - uJetX[k]));
      outer = max(outer, abs(uJetX[k]));
    }
    float wx = uGap.x > 1.0 ? smoothstep(uGap.x * 0.22, uGap.x * 0.4, nearest) * (1.0 - smoothstep(outer - uGap.x * 0.1, outer, abs(lq.x))) : 0.0;
    val.x *= exp(-uGap.y * wx * wy * uDt);
  }
  val.x = max(val.x - uFloor * uDt, 0.0);
  vec2 p = vUv * uWorld;
  for (int i = 0; i < ${u}; i++) {
    vec4 jb = uJetB[i];
    if (jb.w <= 0.0) continue;
    vec4 ja = uJetA[i];
    vec2 rel = p - ja.xy;
    float along = dot(rel, ja.zw);
    float across = dot(rel, vec2(-ja.w, ja.z));
    vec2 off = rel - ja.zw * clamp(along, 0.0, 6.0);
    float wn = exp(-dot(off, off) / (jb.y * jb.y)) * smoothstep(-jb.y, 0.0, along);
    float pulse = 0.6 + 0.8 * noise(vec2(uTime * 6.0 + float(i) * 13.1, along * 0.06 + float(i)));
    val.x += uRate.x * jb.w * wn * pulse * uDt;
    val.y += uRate.y * jb.w * wn * uDt;
    float reach = ja.w < -0.2 ? ja.y / -ja.w : 1e4;
    float sN = clamp(along / max(reach, 1.0), 0.0, 1.0);
    across -= uJetBend[i] * sN * sN;
    float R = uCol.y + uCol.x * clamp(along, 0.0, reach);
    float wc = exp(-across * across / (R * R)) * smoothstep(0.45, 0.8, sN) * (1.0 - step(reach + 2.0, along));
    float grain = 0.45 + 1.1 * noise(vec2(across * 0.12 + float(i) * 3.0, along * 0.05 - uTime * 9.0));
    val.x += uRate.w * jb.w * wc * grain * uDt;
    val.y += uRate.y * 0.25 * jb.w * wc * uDt;
    if (reach < 1e3) {
      float gx = ja.x + ja.z * reach - ja.w * uJetBend[i];
      float near = exp(-reach / uKick.x);
      float spread = uKick.y + reach * 0.25;
      float kx = (p.x - gx) / spread;
      float ky = p.y / uKick.z;
      float k = exp(-kx * kx - ky * ky);
      float g2 = 0.5 + noise(vec2(p.x * 0.08, uTime * 4.0 + float(i) * 9.0));
      val.x += uRate.z * jb.w * near * k * g2 * uDt;
      val.y += uRate.y * 0.4 * jb.w * near * k * uDt;
    }
  }
  if (!(val.x < 1e3 && val.y < 1e3 && val.x >= 0.0 && val.y >= 0.0)) val = vec2(0.0);
  outColor = vec4(val, 0.0, 1.0);
}`,R=`${w}
uniform sampler2D uDye;
uniform vec2 uWorld;
uniform vec2 uDyeSize;
uniform float uTime;
uniform float uLightTheme;
uniform vec3 uSmoke;
uniform vec3 uShade;
uniform vec3 uThrust;
uniform vec4 uLook;
uniform vec4 uLook2;
uniform vec4 uLook3;
uniform vec4 uCol;
uniform float uGamma;
uniform float uTone;
uniform vec3 uLight2;
uniform float uThreshold;
uniform float uScale;
uniform vec4 uCraft;
uniform vec4 uCraftMotion;
${T}
${E}
float dens(vec2 p, float lod) {
  return textureLod(uDye, p / uWorld, lod).x;
}
float hash1(float n) {
  return fract(sin(n * 127.1) * 43758.5453);
}
float fbm2(vec2 p) {
  return noise(p) * 0.65 + noise(p * 2.13 + 17.0) * 0.35;
}
float flowNoise(float q, float xn, float t, float id, float rate) {
  float c = t / 0.7;
  float f1 = fract(c);
  float f2 = fract(c + 0.5);
  float k1 = floor(c);
  float k2 = floor(c + 0.5);
  float n1 = fbm2(vec2(q - f1 * 0.7 * rate + hash1(k1 + id * 7.0) * 41.0, xn * 1.15 + id * 3.7));
  float n2 = fbm2(vec2(q - f2 * 0.7 * rate + hash1(k2 + id * 7.0 + 0.5) * 41.0, xn * 1.15 + id * 3.7 + 11.0));
  float w1 = 1.0 - abs(2.0 * f1 - 1.0);
  float w2 = 1.0 - w1;
  return 0.5 + (n1 * w1 + n2 * w2 - 0.5) / sqrt(w1 * w1 + w2 * w2);
}
float column(vec2 p, vec4 a, float str, float id, float t, float bend, out float xn, out float s) {
  vec2 rel = p - a.xy;
  s = dot(rel, a.zw);
  float x = dot(rel, vec2(-a.w, a.z));
  float S = a.w < -0.2 ? a.y / -a.w : 1e4;
  float bn = clamp(s / max(S, 1.0), 0.0, 1.0);
  x -= bend * bn * bn;
  xn = 0.0;
  if (s < -4.0 || s > S + 6.0) return 0.0;
  float sc = clamp(s, 0.0, S);
  float R = uCol.y + uCol.x * sc;
  float flare = smoothstep(S - 32.0 * uScale, S + 2.0, sc);
  R *= 1.0 + 1.3 * flare * flare;
  xn = x / R;
  if (abs(xn) > 3.2) return 0.0;
  float q = log(1.0 + 0.22 * sc / (9.0 * uScale)) / 0.22;
  float lam = 9.0 * uScale + 0.22 * sc;
  float U = uCol.w * sqrt(str) * sqrt(uCol.y / R);
  float n = flowNoise(q, xn, t, id, U / lam);
  float amp = 0.12 + 0.5 * smoothstep(4.0, 70.0, sc);
  float u = abs(xn) * (1.0 - amp * (n - 0.5) * 1.8);
  float prof = exp(-u * u * 1.7);
  float dil = pow(uCol.y / R, 0.5);
  float onset = smoothstep(2.0 * uScale, 16.0 * uScale, s);
  float tail = 1.0 - smoothstep(S - 2.0, S + 6.0, s);
  return uCol.z * str * prof * dil * onset * tail * (0.7 + 0.6 * n);
}
float shape(vec2 p, float lod) {
  return log(1.0 + 3.0 * dens(p, lod));
}
void main() {
  vec2 p = vUv * uWorld;
  float texel = uWorld.x / uDyeSize.x;
  float D = textureLod(uDye, vUv, uLook.w).x;
  float heat = textureLod(uDye, vUv, 0.5).y;

  float e = uLook3.x;
  float lodN = max(log2(e / texel), 0.0) + uLook3.y;
  vec2 g = vec2(shape(p + vec2(e, 0.0), lodN) - shape(p - vec2(e, 0.0), lodN), shape(p + vec2(0.0, e), lodN) - shape(p - vec2(0.0, e), lodN)) / (2.0 * e);
  float e2 = e * 3.0;
  float lodB = lodN + 1.6;
  vec2 g2 = vec2(shape(p + vec2(e2, 0.0), lodB) - shape(p - vec2(e2, 0.0), lodB), shape(p + vec2(0.0, e2), lodB) - shape(p - vec2(0.0, e2), lodB)) / (2.0 * e2);
  vec3 nS = normalize(vec3(-(g * uLook3.z + g2 * uLook3.w) * uLook.y, 1.0));

  float colD = 0.0;
  vec2 colN = vec2(0.0);
  float colHot = 0.0;
  float colNear = 0.0;
  for (int i = 0; i < ${u}; i++) {
    vec4 jb = uJetB[i];
    if (jb.w <= 0.0) continue;
    vec4 ja = uJetA[i];
    float xn;
    float sa;
    float cd = column(p, ja, min(jb.w, 1.6), float(i), uTime, uJetBend[i], xn, sa);
    colD += cd;
    colN += vec2(-ja.w, ja.z) * clamp(xn, -1.6, 1.6) * cd;
    colHot += cd * exp(-max(sa, 0.0) / 45.0);
    colNear += cd * exp(-max(sa, 0.0) / 16.0);
  }
  float Dt = D + colD;
  float alpha = 1.0 - exp(-uLook.x * pow(max(D - uThreshold, 0.0) + colD, uGamma));
  vec2 cn = colD > 1e-5 ? colN / colD : vec2(0.0);
  vec3 nC = normalize(vec3(cn * 0.85, sqrt(max(1.0 - dot(cn, cn) * 0.72, 0.08))));
  float wC = colD / max(Dt, 1e-5);
  vec3 n = normalize(mix(nS, nC, wC));
  vec3 L = normalize(vec3(-0.38, 0.6, 0.72));
  float diff = clamp((dot(n, L) + uLook2.z) / (1.0 + uLook2.z), 0.0, 1.0);

  vec2 ld = normalize(L.xy);
  float tau = 0.0;
  float dist = 2.0;
  float stepLen = 3.0;
  for (int i = 0; i < 9; i++) {
    float lod = max(log2(stepLen / texel), 0.0);
    tau += dens(p + ld * dist, lod) * stepLen;
    dist += stepLen;
    stepLen *= 1.4;
  }
  float sun = mix(exp(-uLook.z * tau), 1.0, wC * 0.6);
  float ao = mix(exp(-uLook2.w * dens(p, 4.5)), 1.0, wC);

  vec3 amb = vec3(0.84, 0.88, 1.0) * uLook2.x;
  vec3 key = vec3(1.0, 0.985, 0.96) * uLook2.y;
  vec3 lit = amb * ao + key * sun * diff;

  vec3 jl = vec3(0.0);
  vec3 core = vec3(0.0);
  for (int i = 0; i < ${u}; i++) {
    vec4 jb = uJetB[i];
    if (jb.w <= 0.0) continue;
    vec4 ja = uJetA[i];
    vec2 rel = p - ja.xy;
    float along = dot(rel, ja.zw);
    float across = dot(rel, vec2(-ja.w, ja.z));
    float str = min(jb.w, 1.6);
    float flick = 0.9 + 0.2 * noise(vec2(uTime * 38.0, float(i) * 5.0));
    float len = (8.0 + 12.0 * str) * flick * uScale;
    float sN = along / len;
    float wid = 3.2 * uScale * (0.9 - 0.5 * clamp(sN, 0.0, 1.0)) + 0.3;
    float radial = exp(-across * across / (wid * wid));
    float axial = smoothstep(-0.12, 0.04, sN) * pow(clamp(1.0 - sN, 0.0, 1.0), 1.5);
    float c = radial * axial * str;
    core += mix(uThrust, vec3(1.0), smoothstep(0.25, 0.9, c)) * c * 1.3;
    float d = length(rel - ja.zw * clamp(along, 0.0, len));
    core += uThrust * str * (0.22 * exp(-d / (5.0 * uScale)) + 0.06 * exp(-d / (18.0 * uScale)));
    jl += uThrust * str * uLight2.x * (exp(-d / (30.0 * uScale)) + 0.45 * exp(-d / (100.0 * uScale)));
  }

  vec3 jlNear = jl * 0.35 + uThrust * colNear / max(Dt, 1e-4) * 0.9;
  jl += uThrust * colHot / max(Dt, 1e-4) * 0.9;
  if (uLightTheme > 0.5) {
    float shade = dot(lit + jl * 0.8, vec3(0.3333)) * uLight2.z;
    vec3 ink = mix(uShade, uSmoke, smoothstep(0.15, 1.2, shade));
    alpha = 1.0 - pow(1.0 - alpha, 1.25);
    ink = mix(ink, uThrust, clamp(dot(jlNear, vec3(0.3333)) * 0.5, 0.0, 0.3));
    float ca = clamp(max(core.r, max(core.g, core.b)) * 0.85, 0.0, 1.0);
    vec3 coreInk = mix(uThrust, vec3(1.0), 0.35 * smoothstep(0.7, 1.0, ca));
    vec3 lc = ink * alpha * (1.0 - ca) + coreInk * ca;
    float la = alpha + ca * (1.0 - alpha);
    outColor = vec4(lc, la);
    return;
  }
  vec3 smoke = uSmoke * (lit + jl) * uLight2.z;
  smoke = mix(smoke / (1.0 + 0.35 * max(smoke - 0.8, 0.0)), 1.0 - exp(-smoke * 1.35), uTone);
  vec3 emit = mix(uThrust, vec3(1.0), 0.5) * heat * heat * uLight2.y;
  vec3 col = (smoke + emit) * alpha + core;
  float a = clamp(max(alpha, max(col.r, max(col.g, col.b))), 0.0, 1.0);
  col = min(col, vec3(a));
  col += (hash(gl_FragCoord.xy + fract(uTime) * 61.0) - 0.5) / 255.0 * a;
  outColor = vec4(max(col, 0.0), a);
}`,z={colSpread:.1,colR:3.6,colD:1.25,colU:420,splash:400,friction:5,disperse:.6,dispV:60,gap:10,wind:8,turb:350,turbScale:34,jetLight:.3,threshold:.035,blur:3,emit:0,exposure:1.3,tone:1,gamma:.6,kickNear:45,kickW:18,kickH:14,vort:6,spread:.1,floor:.02,keepD:.3,keepIdle:.45,keepH:1.6,rateN:0,rateH:6,rateK:20,rateC:3,buoy:330,lift:22,damp:.55,radius:6,speed:380,reach:.9,forceMax:240,alphaK:4,relief:9,shadow:.026,alphaLod:0,ambient:.58,key:.82,wrap:.35,ao:.35,normalE:3,normalLod:-.8,fine:.35,broad:.9,iters:28};function B({root:e,canvas:t,button:n,cursor:r,ramp:i,props:C}){let w=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`high-performance`}),T=typeof window<`u`&&window.matchMedia?window.matchMedia(`(prefers-reduced-motion: reduce)`):null,E={W:0,H:0,dpr:1,bw:0,bh:0,x:0,vx:0,y:-1.4473684210526316,vy:0,th:0,w:0,fvx:0,fvy:0,thrust:[0,0,0,0],delay:[0,0,0,0],phase:`rest`,pt:0,clock:0,seed:Math.random()*100,wind:1,alt:160,climbT:1.6,y0:0,vrPrev:0,hold:2.4,xRef:0,landX:0,boost:!1,contact:!0,placed:!1,track:null,back:null,flip:null,rampKey:``,rampGeo:null,strip:null,u:0,v:0,target:{x:0,y:0},pointer:{in:!1,x:0,y:0,type:`mouse`},off:{x:0,y:0},attached:!1,hover:!1,armed:!0,carry:!1,pressed:!1,press:null,drag:null,suppress:!1,lastC:null,lastTh:0,quiet:0,running:!1,last:0,raf:0,simTime:0,activity:0},D=null;if(w&&(w.getExtension(`EXT_color_buffer_float`)||w.getExtension(`EXT_color_buffer_half_float`)))try{D=te(w)}catch{D=null}let O=()=>!!(T&&T.matches),k=()=>(m[C.current.size]||m.medium).k,A=()=>l*k(),j=()=>h(Math.round(g(C.current.jets,2)),1,u),M=()=>{let e=j();if(e===1)return[0];let t=E.bw*(e===2?.3:.34);return Array.from({length:e},(n,r)=>t*(2*r/(e-1)-1))},N=()=>{let e=M();return e.length>1?[e[0],e[e.length-1]]:[-.3*E.bw,.3*E.bw]},P=()=>E.thrust[0]+E.thrust[1]+E.thrust[2]+E.thrust[3],F=()=>E.phase===`ignite`||E.phase===`climb`||E.phase===`hover`||E.phase===`descend`||E.phase===`drag`,I=()=>E.phase===`drive`||E.phase===`loop`||E.phase===`flip`||E.phase===`return`,L=()=>[E.bw/2+4,Math.max(E.bw/2+4,E.W-E.bw/2-4)],R=()=>!!C.current.ramp,B=()=>{let e=A()+E.bh/2,t=`${E.W}|${E.H}|${E.bw}|${e}`;if(E.rampKey===t&&E.rampGeo)return E.rampGeo;let n=Math.max(E.H*.24,A()+E.bh+40),r=1/n,i=n*.4,a=n*Math.PI/2-i,o=(e,t)=>{let n=[[i,0,r],[a,r,r],[i,r,0],[e,0,0],[i,0,r],[a,r,r],[i,r,0],[t,0,0]],o={ss:[0],xs:[0],ys:[0],ps:[0],ks:[0]},s=0,c=0,l=0,u=0;return n.forEach(([e,t,n])=>{let r=Math.max(1,Math.round(e/1.5)),i=e/r;for(let e=0;e<r;e+=1){let a=t+(n-t)*((e+.5)/r),d=l+a*i/2;s+=Math.cos(d)*i,c+=Math.sin(d)*i,l+=a*i,u+=i,o.ss.push(u),o.xs.push(s),o.ys.push(c),o.ps.push(l),o.ks.push(t+(n-t)*((e+1)/r))}}),o},s=o(0,0),c=o(Math.max(0,E.H*.66-Math.max(...s.ys)),Math.max(48,E.W*.16)),l=h(n*.12,8,16),u=E.W-Math.max(18,E.W*.05)-l-Math.max(...c.xs),d=c.xs.map(e=>e+u),f=c.ss.length-1,p=c.ys.findIndex(e=>e>3),m=p<0?d[f]:d[p],g={...c,xs:d,r:n,T:l,x0:u,foot:m,S:c.ss[f],clear:Math.min(m,d[f])-12,ok:Math.max(...c.ys)+l<E.H-8};return E.rampKey=t,E.rampGeo=g,g},V=()=>{let[e,t]=L();if(!R())return h(E.W/2,e,t);let n=B();return h(Math.min(n.foot*.5,n.x0-90,n.clear-E.bw/2-40),e,t)},H=()=>({x:E.x,y:A()+E.bh/2+E.y+c}),ne=()=>{let e=H(),t=Math.cos(E.th),n=Math.sin(E.th),r=C.current.thrusters?-(E.bh/2+A())+1:-(E.bh/2)+2;return M().map(i=>({x:e.x+i*t-r*n,y:e.y+i*n+r*t,dx:n,dy:-t}))},U=()=>{let e=H();return{x:e.x,y:E.H-e.y}},W=(e,t,n,r,i,a,o)=>{let s=i[0]-a[0],c=o[0]-a[0],l=r[0]-i[0]+a[0]-o[0],u=i[1]-a[1],d=o[1]-a[1],f=r[1]-i[1]+a[1]-o[1],p=s*d-c*u||1e-6,m=(l*d-c*f)/p,h=(s*f-l*u)/p,g=i[0]-r[0]+m*i[0],_=o[0]-r[0]+h*o[0],v=i[1]-r[1]+m*i[1],y=o[1]-r[1]+h*o[1],b=r[0]-g*e/t,x=r[1]-v*e/t;return Math.abs(m)<1e-7&&Math.abs(h)<1e-7?`matrix(${[g/t,v/t,_/n,y/n,b,x].map(e=>e.toFixed(6)).join(`,`)})`:`matrix3d(${[g/t,v/t,0,m/t,_/n,y/n,0,h/n,0,0,1,0,b,x,0,1-m*e/t].map(e=>e.toFixed(6)).join(`,`)})`},G=()=>{E.strip&&(E.strip.wrap.remove(),E.strip.ink.remove(),E.strip=null,n.style.visibility=``)},K=()=>{G();let t=E.track;if(!t)return;let r=t.geo,i=A()+E.bh/2,a=[0];for(let e=1;e<r.ss.length;e+=1){let t=(r.ks[e]+r.ks[e-1])/2;a.push(a[e-1]+(r.ss[e]-r.ss[e-1])*Math.max(1-t*i,.2))}let o=h(Math.round(E.bw/8),8,32),s=document.createElement(`div`);s.setAttribute(`aria-hidden`,`true`),s.style.cssText=`position:absolute;inset:0;z-index:1;pointer-events:none`;let c=document.createElement(`div`);c.setAttribute(`aria-hidden`,`true`),c.style.cssText=`position:absolute;inset:0;z-index:2;pointer-events:none;will-change:transform`;let l=Array.from(n.children),u=l[1],d=l.slice(2).map(e=>{let t=e.cloneNode(!0);return t.style.left=`0px`,t.style.top=`0px`,t.style.transformOrigin=`0 0`,s.appendChild(t),{el:t,x:e.offsetLeft,y:e.offsetTop+e.offsetHeight/2,k:1}}),f=[];for(let e=0;e<o;e+=1){let t=n.cloneNode(!0);t.removeAttribute(`data-hover`),t.removeAttribute(`data-pressed`),t.setAttribute(`tabindex`,`-1`),t.setAttribute(`inert`,``),Array.from(t.children).slice(1).forEach(e=>{e.style.visibility=`hidden`});let r=E.bw*e/o-(e?.75:2),i=E.bw*(e+1)/o+(e<o-1?.75:2);t.style.visibility=`visible`,t.style.transformOrigin=`0 0`,t.style.clipPath=`polygon(${r}px -2px, ${i}px -2px, ${i}px ${E.bh+2}px, ${r}px ${E.bh+2}px)`,s.appendChild(t),f.push(t)}let p=[],m=u&&u.textContent||``,g=document.createElement(`canvas`).getContext(`2d`);if(u&&g&&m.trim()&&!u.children.length){let e=getComputedStyle(u),t=`${e.fontStyle} ${e.fontWeight} ${e.fontSize} ${e.fontFamily}`;g.font=t;let n=Array.from(m),r=e=>g.measureText(n.slice(0,e).join(``)).width,i=r(n.length)||1,a=u.offsetTop+u.offsetHeight/2;n.forEach((n,o)=>{let s=document.createElement(`span`);s.textContent=n,s.style.cssText=`position:absolute;left:0;top:0;white-space:pre;line-height:1;transform-origin:0 0;font:${t};color:${e.color}`,c.appendChild(s),p.push({el:s,x:u.offsetLeft+(r(o)+r(o+1))/2*(u.offsetWidth/i),y:a,k:.5})})}else if(u){let e=u.cloneNode(!0);e.style.position=`absolute`,e.style.left=`0px`,e.style.top=`0px`,e.style.transformOrigin=`0 0`,c.appendChild(e),p.push({el:e,x:u.offsetLeft+u.offsetWidth/2,y:u.offsetTop+u.offsetHeight/2,k:0})}e.appendChild(s),e.appendChild(c),n.style.visibility=`hidden`,E.strip={wrap:s,ink:c,parts:f,n:o,sn:a,pods:d,items:p}},re=()=>{let e=E.strip,t=E.track;if(!e||!t)return;let n=t.geo,r=n.ss[n.ss.length-1],i=e.sn[e.sn.length-1],a=(e,t,n)=>{let r=0,i=e.length-1;for(;i-r>1;){let t=r+i>>1;e[t]<=n?r=t:i=t}return t[r]+(t[i]-t[r])*((n-e[r])/(e[i]-e[r]))},o=t=>t<=0?t:t>=r?i+t-r:a(n.ss,e.sn,t),s=t=>t<=0?t:t>=i?r+t-i:a(e.sn,n.ss,t),c=o(E.u),l=A(),u=(e,t)=>{let[r,i,a]=oe(n,s(c+e-E.bw/2)),o=l+E.bh-t;return[r-Math.sin(a)*o,E.H-i-Math.cos(a)*o,a]},d=(e,t,n,r)=>{e.style.transform=`translate(${t.toFixed(2)}px, ${n.toFixed(2)}px) rotate(${(-r).toFixed(4)}rad) translate(-50%, -50%)`},f=E.bw/e.n,p=[],m=[];for(let t=0;t<=e.n;t+=1)p.push(u(t*f,0)),m.push(u(t*f,E.bh));e.parts.forEach((e,t)=>{e.style.transform=W(t*f,f,E.bh,p[t],p[t+1],m[t+1],m[t])}),e.pods.forEach(e=>{let[t,n,r]=u(e.x,e.y);d(e.el,t,n,r)}),e.items.forEach(e=>{let[t,n,r]=u(e.x,e.y),[i,a,o]=u(E.bw/2,e.y),s=e.x-E.bw/2,c=i+Math.cos(o)*s,l=a-Math.sin(o)*s;d(e.el,c+(t-c)*e.k,l+(n-l)*e.k,o+(r-o)*e.k)})},q=()=>{E.strip&&re();let t=H(),r=t.x-E.bw/2,i=E.H-t.y-E.bh/2;n.style.transform=`translate3d(${r.toFixed(2)}px, ${i.toFixed(2)}px, 0) rotate(${(-E.th).toFixed(5)}rad)`,e.style.setProperty(`--fly-thrust`,h(P()*.9,0,1.2).toFixed(3))},ie=()=>{if(!i)return;let e=B(),t=i.querySelectorAll(`path`),n=t[0],r=t[1],a=e=>e.toFixed(1),o=t=>{let n=[];for(let r=0;r<e.ss.length;r+=2){let i=e.ps[r];n.push(`${a(e.xs[r]+Math.sin(i)*t)} ${a(E.H-e.ys[r]+Math.cos(i)*t)}`)}let r=e.ps[e.ss.length-1];return n.push(`${a(e.xs[e.ss.length-1]+Math.sin(r)*t)} ${a(E.H-e.ys[e.ss.length-1]+Math.cos(r)*t)}`),`M ${n.join(` L `)}`};i.setAttribute(`viewBox`,`0 0 ${a(E.W)} ${a(E.H)}`),i.style.visibility=e.ok?``:`hidden`,n&&(n.setAttribute(`d`,o(e.T/2)),n.setAttribute(`stroke-width`,a(e.T))),r&&r.setAttribute(`d`,o(.75))},ae=e=>{let t=new Float32Array(16),n=new Float32Array(16),r=[0,0,0,0],i=e.length,a=z,o=k();return e.forEach((e,s)=>{let c=h(E.thrust[s]*i,0,2),l=e.dy<-.2?e.y/-e.dy:a.forceMax;t.set([e.x,e.y,e.dx,e.dy],s*4),n.set([a.speed*Math.sqrt(c),a.radius*o,Math.min(a.forceMax,l*a.reach),c>.004?c:0],s*4);let u=E.fvx*-e.dy+E.fvy*e.dx;r[s]=h(-u*.22,-.55*l,.55*l)}),{a:t,b:n,bend:r}},J=e=>{if(!D)return;let n=C.current,r=ne(),i=ae(r),a=H(),o=M(),s=k(),c=[a.x,a.y,E.bw/2,E.bh/2],l=[E.vx,E.vy,E.th,E.w],u=(1-_((Math.abs(E.fvx)-40)/100))*(1-_((Math.abs(E.th)-.1)/.2))*!I();e>0&&(E.simTime+=e,D.step(e,{jets:i,craft:c,motion:l,calm:u,scale:s,activity:E.activity,jetX:[0,1,2,3].map(e=>e<o.length?o[e]:0),jetN:o.length,spacing:o.length>1?o[1]-o[0]:0,wind:E.wind*z.wind,time:E.simTime,smoke:h(g(n.smoke,1),0,3),turbulence:h(g(n.turbulence,1),0,3)}));let d=S(n.smokeColor);D.render(t.width,t.height,{jets:i,craft:c,motion:l,scale:s,activity:E.activity,time:E.simTime,light:n.theme===`light`,smokeColor:d,shadeColor:d.map((e,t)=>e*.74+[0,.012,.045][t]),thrustColor:S(n.thrustColor)})},Y=()=>{let r=e.getBoundingClientRect(),i=E.W;if(E.W=Math.max(1,r.width),E.H=Math.max(1,r.height),E.bw=n.offsetWidth,E.bh=n.offsetHeight,E.placed?i>0&&i!==E.W&&(E.x*=E.W/i):(E.x=V(),E.placed=!0),!I()){let[e,t]=L();E.x=h(E.x,e,t)}E.dpr=Math.min(window.devicePixelRatio||1,2);let a=Math.round(E.W*E.dpr),o=Math.round(E.H*E.dpr);(t.width!==a||t.height!==o)&&(t.width=a,t.height=o),D&&D.resize(E.W,E.H),ie(),e.dataset.ready=``,q(),E.running||J(0)},X=(e,t,n=0)=>{let r=U(),i=E.th,a=e-r.x,o=t-r.y,s=a*Math.cos(i)-o*Math.sin(i),c=a*Math.sin(i)+o*Math.cos(i);return Math.abs(s)<=E.bw/2+2+n&&c>=-E.bh/2-2-n&&c<=E.bh/2+A()+n},Z=()=>{E.pt=0,E.armed=!1,E.seed=Math.random()*100,E.wind=Math.random()<.5?-1-Math.random():1+Math.random(),E.vrPrev=0,E.quiet=0,E.boost=!1},Q=()=>{if(E.phase!==`rest`||O())return!1;let e=C.current;Z(),E.phase=`ignite`,E.delay=E.delay.map(()=>Math.random()*.07);let t=E.H-E.bh-A()-30-c;return E.alt=h(E.y+g(e.altitude,170),E.y+24,Math.max(E.y+24,t)),E.climbT=1.15+(E.alt-E.y)/420,E.hold=Math.max(0,g(e.hoverTime,2.4)),E.xRef=E.x,pe(),!0},oe=(e,t)=>{if(t<=0)return[e.x0+t,0,0,0];let n=0,r=e.ss.length-1;if(t>=e.ss[r]){let n=e.ps[r];return[e.xs[r]+Math.cos(n)*(t-e.ss[r]),e.ys[r]+Math.sin(n)*(t-e.ss[r]),n,0]}for(;r-n>1;){let i=n+r>>1;e.ss[i]<=t?n=i:r=i}let i=(t-e.ss[n])/(e.ss[r]-e.ss[n]);return[e.xs,e.ys,e.ps,e.ks].map(e=>e[n]+(e[r]-e[n])*i)},se=(e,t)=>{let[n,r,i,a]=oe(e.geo,t);return{x:n-Math.sin(i)*e.base,cy:r+Math.cos(i)*e.base,th:i,bend:a*e.base}},ce=()=>{if(E.phase!==`rest`||O()||!R())return!1;let e=B(),t=e.x0-E.x;if(t<60||!e.ok)return Q();Z();let n=A()+E.bh/2,r=Math.max(...e.ys)-2*n,i=Math.sqrt(2*f*r+2.2*f*(e.r-n));return E.track={geo:e,base:n,v0:i,acc:i*i/(2*t)},E.phase=`drive`,E.u=-t,E.v=0,E.thrust=[0,0,0,0],K(),pe(),!0},le=e=>{let[t,n]=L(),r=E.x+e;R()&&(r=Math.min(r,B().clear-E.bw/2)),E.landX=h(r,t,n)},ue=e=>{let t=h(g(C.current.wobble,1),0,3);if(E.pt+=e,E.clock+=e,E.phase===`return`){let e=E.back,t=Math.min(E.pt/e.time,1);E.x=e.from+(e.to-e.from)*v(t),E.vx=(e.to-e.from)*y(t)/e.time,E.y=-1.4473684210526316,E.vy=0,E.th=0,E.w=0,t>=1&&(E.phase=`rest`,E.pt=0,E.vx=0);return}if(E.phase===`drive`||E.phase===`loop`){let t=E.track,n=se(t,E.u);E.phase===`drive`?E.v=Math.min(t.v0,E.v+t.acc*e):E.v=Math.sqrt(Math.max(t.v0*t.v0-2*f*(n.cy-t.base),.2*t.v0*t.v0)),E.u+=E.v*e/Math.max(1-n.bend,.25),E.phase===`drive`&&E.u>=0&&(E.phase=`loop`);let r=se(t,E.u);E.vx=(r.x-n.x)/e,E.vy=(r.cy-n.cy)/e,E.w=(r.th-n.th)/e,E.x=r.x,E.y=r.cy-A()-E.bh/2-c,E.th=r.th,E.thrust=E.thrust.map(t=>t*Math.exp(-e/.1)),E.phase===`loop`&&E.u>=t.geo.S&&(G(),E.phase=`flip`,E.pt=0,E.flip={th:E.th,w:E.w});return}let n=(E.bw*E.bw+E.bh*E.bh)/12,r=Math.max(Math.cos(E.th),.5),i=0,l=!1,m=E.xRef,S=3,w=3.6,T=null;if(E.phase===`flip`){let e=Math.min(E.pt/p,1),t=E.flip,n=Math.PI*2;T={th:(2*e*e*e-3*e*e+1)*t.th+(e*e*e-2*e*e+e)*p*t.w+(3*e*e-2*e*e*e)*n,w:(6*e*e-6*e)*(t.th-n)/p+(3*e*e-4*e+1)*t.w},i=2.4*_((Math.cos(T.th)-.8)/.15);let r=E.y+c<E.bh*.6;(e>=1||r)&&(T=null,E.th-=Math.PI*2*Math.round(E.th/(Math.PI*2)),E.phase=`descend`,E.pt=0,E.boost=!0,E.vrPrev=E.vy,le(E.vx*Math.abs(E.vx)/700))}if(E.phase===`ignite`&&(i=.9*_(E.pt/.5),E.pt>=.5&&(E.phase=`climb`,E.pt=0,E.y0=E.y)),E.phase===`climb`){let e=E.pt/E.climbT,t=E.alt-E.y0,n=E.y0+t*v(e),o=t*y(e)/E.climbT;i=(a+t*b(e)/(E.climbT*E.climbT)+30*(n-E.y)+8*(o-E.vy))/(a*r),l=!0,e>=1&&(E.phase=`hover`,E.pt=0)}else if(E.phase===`hover`){let e=E.clock*.8,n=E.alt+3.5*t*x(e,E.seed),o=3.5*t*.8*ee(e,E.seed);i=(a+30*(n-E.y)+8*(o-E.vy))/(a*r),l=!0,E.pt>=E.hold&&(E.phase=`descend`,E.pt=0,E.vrPrev=0,le(0))}else if(E.phase===`drag`)i=(a+34*(E.target.y-A()-E.bh/2-c-E.y)-10*E.vy)/(a*r),l=!0;else if(E.phase===`descend`){m=E.landX,S=E.boost?5:4,w=E.boost?4.6:4.2;let t=E.boost?_((Math.abs(E.landX-E.x)-20)/40):_((Math.abs(E.landX-E.x)-3)/23),n=Math.max(E.y+c,0),o=(32+138*(1-Math.exp(-n/52)))*(1-(E.boost?.45:.88)*t),s=E.boost?510:170*_(E.pt/.9)+1,u=-Math.min(o,s),d=h((u-E.vrPrev)/Math.max(e,1e-4),-600,600);E.vrPrev=u,i=(a+d+(E.boost?9:7)*(u-E.vy))/(a*r),l=!0,E.contact&&E.pt>.3&&(E.phase=`landed`,E.pt=0,E.boost=!1)}else if(E.phase===`landed`&&(i=0,E.pt>.6&&P()<.03)){let e=R()&&E.track?V():E.x;E.phase=Math.abs(e-E.x)>6?`return`:`rest`,E.pt=0,E.thrust=[0,0,0,0],E.vy=0,E.w=0,E.vx=0,E.track=null,E.back={from:E.x,to:e,time:h(Math.abs(e-E.x)/200,.7,1.8)}}i=Number.isFinite(i)?h(i,0,E.boost||E.phase===`flip`?2.6:1.9):1;let D=M(),O=D.length,k=D.reduce((e,t)=>e+t*t,0),j=E.phase===`drag`?h(100*(E.target.x-E.x)-17*E.vx,-2400,2400):0,F=0;if(l){let e=.8*t*x(E.clock*1.7,E.seed+3),n=E.phase===`drag`?j*.75:S*(m-E.x)-w*E.vx,r=E.boost?.45:.32,i=h(-Math.atan2(n,a),-r,r);F=-81*(E.th-i)-14*E.w-e}let I=(E.boost||E.phase===`flip`?2.6:2.4)/O,z=(t,n)=>t+(n-t)*(1-Math.exp(-e/(n>t?.08:.17))),B=k>1?F*n/(a*k):0,te=Math.abs(B)*Math.max(0,...D.map(Math.abs)),ne=Math.min(i/O,Math.max(I-te,I*.5)),U=0;for(let e=0;e<u;e+=1){let t=0;e<O&&(t=h(ne+B*D[e],0,I),E.phase===`ignite`&&E.pt<E.delay[e]&&(t=0)),E.thrust[e]=z(E.thrust[e],t),e<O&&(U+=E.thrust[e]*D[e])}let W=P()*a,K=E.phase===`drag`?j:-W*Math.sin(E.th)-.8*E.vx,re=W*Math.cos(E.th)-a-.3*E.vy,q=E.phase===`flip`?0:U*a/n-1.2*E.w;l&&(E.phase!==`drag`&&(K+=12*t*x(E.clock*.7,E.seed+7)),q+=.9*t*x(E.clock*2.3,E.seed+11),k<1&&(q+=F),Math.abs(E.th)>.35&&(q-=(E.th-Math.sign(E.th)*.35)*160));let ie=H(),ae=Math.cos(E.th),J=Math.sin(E.th),Y=-(E.bh/2+A()),X=!1;E.phase!==`flip`&&N().forEach(e=>{let t=e*ae-Y*J,r=e*J+Y*ae,i=c-(ie.y+r);if(i>0){X=!0;let e=E.vy+E.w*t,a=E.vx-E.w*r,c=Math.max(0,o*i-s*e),l=-10*a;re+=c,K+=l,q+=(t*c-r*l)/n}}),E.contact=X,E.vx=h(E.vx+K*e,-1500,1500),E.vy=h(E.vy+re*e,-1500,1500),E.w=h(E.w+q*e,-14,14),E.x+=E.vx*e,E.y+=E.vy*e,E.th+=E.w*e,T&&(E.th=T.th,E.w=T.w),E.phase!==`flip`&&Math.abs(E.th)>d&&(E.th=Math.sign(E.th)*d,E.w*E.th>0&&(E.w=0));let[Z,Q]=L();(E.x<Z||E.x>Q)&&(E.x=h(E.x,Z,Q),E.vx=0),E.y+c<-40&&(E.y=-1.4473684210526316,E.vy=0),Number.isFinite(E.y+E.x+E.th+E.vy+E.vx+E.w+P())||(Object.assign(E,{x:E.W/2,vx:0,y:-1.4473684210526316,vy:0,th:0,w:0,thrust:[0,0,0,0],phase:`rest`}),E.drag=null)},de=t=>{let i=C.current,a=E.pointer,o=U();if(E.attached&&!E.drag&&E.lastC){let e=a.x+E.off.x,t=a.y+E.off.y,n=-(E.th-E.lastTh),r=e-E.lastC.x,i=t-E.lastC.y,s=o.x+r*Math.cos(n)-i*Math.sin(n),c=o.y+r*Math.sin(n)+i*Math.cos(n);E.off.x+=s-e,E.off.y+=c-t}E.lastC=o,E.lastTh=E.th;let s=a.x+E.off.x,c=a.y+E.off.y,l=a.in&&X(s,c,E.attached||E.drag?10:0);if(l!==E.hover&&(E.hover=l,l?n.dataset.hover=``:delete n.dataset.hover),!l&&!E.drag&&(E.attached=!1,E.phase===`rest`&&(E.armed=!0)),l&&E.armed&&E.phase===`rest`&&a.type===`mouse`&&i.trigger!==`click`&&!R()&&Q()&&(E.attached=!!i.carryCursor),E.phase===`rest`&&Math.abs(E.off.x)+Math.abs(E.off.y)<12){let e=Math.exp(-t*6);E.off.x*=e,E.off.y*=e}Math.abs(E.off.x)+Math.abs(E.off.y)<.3&&(!E.attached||E.phase===`rest`)&&(E.off.x=0,E.off.y=0,E.phase===`rest`&&(E.attached=!1));let u=!!i.carryCursor&&a.in&&a.type===`mouse`&&(E.attached||!!E.drag||E.off.x!==0||E.off.y!==0);u!==E.carry&&(E.carry=u,u?e.dataset.carry=``:delete e.dataset.carry),u&&r&&(r.style.transform=`translate3d(${(s-1.8).toFixed(2)}px, ${(c-1.75).toFixed(2)}px, 0)`)},fe=e=>{E.raf=0;let t=E.last?h((e-E.last)/1e3,0,1/30):1/60;if(E.last=e,t>0){if(E.phase!==`rest`)for(let e=0;e<6;e+=1)ue(t/6);let e=1-Math.exp(-t/.12);E.fvx+=(E.vx-E.fvx)*e,E.fvy+=(E.vy-E.fvy)*e,de(t),q(),J(t);let n=P();E.quiet=n>.01||E.phase!==`rest`?0:E.quiet+t;let r=+(n>.05);E.activity+=(r-E.activity)*(1-Math.exp(-t/(r?.25:1.6)))}E.phase!==`rest`||E.quiet<7||E.carry?E.raf=requestAnimationFrame(fe):(E.running=!1,E.last=0,D&&D.clear(),J(0))},pe=()=>{E.raf||(E.running=!0,E.raf=requestAnimationFrame(fe))},me=t=>{let n=e.getBoundingClientRect();return{x:t.clientX-n.left,y:t.clientY-n.top}},he=()=>{let e=E.pointer,t=e.type===`mouse`;return{x:e.x+(t?E.off.x:0),y:e.y+(t?E.off.y:0)}},ge=()=>{if(!E.drag)return;let e=he(),[t,n]=L(),r=A()+E.bh/2;E.target.x=h(e.x-E.drag.gx,t,n),E.target.y=h(E.H-(e.y-E.drag.gy),r,Math.max(r,E.H-E.bh/2-6))},_e=t=>{let r=he(),i=U();E.drag={gx:r.x-i.x,gy:r.y-i.y},E.phase=`drag`,E.pt=0,E.attached=!1,E.pressed=!1,E.suppress=!0,E.boost=!1,delete n.dataset.pressed,e.dataset.dragging=``;try{e.setPointerCapture(t.pointerId)}catch{}ge()},ve=t=>{E.drag=null,E.press=null,delete e.dataset.dragging;try{e.releasePointerCapture(t.pointerId)}catch{}E.phase=`hover`,E.pt=0,E.alt=E.y;let[n,r]=L();E.xRef=h(E.x+E.vx*.3,n,r),E.hold=Math.min(Math.max(0,g(C.current.hoverTime,2.4)),.9)},$=e=>{let t=me(e),n=E.pointer;if(n.in&&!E.attached&&!E.drag&&(E.off.x||E.off.y)){let e=Math.exp(-Math.hypot(t.x-n.x,t.y-n.y)/110);E.off.x*=e,E.off.y*=e}n.x=t.x,n.y=t.y,n.in=!0,n.type=e.pointerType||`mouse`,E.press&&!E.drag&&F()&&Math.hypot(t.x-E.press.x,t.y-E.press.y)>4&&_e(e),E.drag&&ge(),de(0),(E.carry||E.phase!==`rest`)&&pe()},ye=()=>{E.drag||(E.pointer.in=!1,E.attached=!1,E.off.x=0,E.off.y=0,de(0))},be=e=>{let t=me(e),r=E.pointer;r.x=t.x,r.y=t.y,r.in=!0,r.type=e.pointerType||`mouse`,E.suppress=!1;let i=he();X(i.x,i.y,E.attached?10:0)&&(r.type!==`mouse`&&E.phase===`rest`&&C.current.trigger!==`click`&&!R()&&Q(),E.press={x:t.x,y:t.y},E.carry&&r.type===`mouse`&&(E.pressed=!0,n.dataset.pressed=``))},xe=e=>{E.drag?ve(e):(E.press=null,E.pressed&&(E.pressed=!1,delete n.dataset.pressed,E.carry&&E.hover&&(E.phase===`rest`&&R()?ce():C.current.trigger===`click`&&Q()&&(E.attached=!!C.current.carryCursor),C.current.onClick&&C.current.onClick(e))))},Se=e=>{E.suppress?(E.suppress=!1,e.stopPropagation(),e.preventDefault()):E.phase===`rest`&&(R()?ce():Q()&&E.pointer.type===`mouse`&&E.pointer.in&&E.hover&&(E.attached=!!C.current.carryCursor))};e.addEventListener(`pointermove`,$),e.addEventListener(`pointerenter`,$),e.addEventListener(`pointerleave`,ye),e.addEventListener(`pointerdown`,be),e.addEventListener(`pointerup`,xe),e.addEventListener(`pointercancel`,xe),n.addEventListener(`click`,Se);let Ce=new ResizeObserver(Y);return Ce.observe(e),Ce.observe(n),Y(),{refresh:Y,rehome(){Y(),E.phase===`rest`&&(E.x=V(),q(),E.running||J(0))},destroy(){Ce.disconnect(),G(),E.raf&&cancelAnimationFrame(E.raf),e.removeEventListener(`pointermove`,$),e.removeEventListener(`pointerenter`,$),e.removeEventListener(`pointerleave`,ye),e.removeEventListener(`pointerdown`,be),e.removeEventListener(`pointerup`,xe),e.removeEventListener(`pointercancel`,xe),n.removeEventListener(`click`,Se),D&&D.dispose()}}}function te(e){let t=(t,n)=>{let r=e.createShader(t);if(e.shaderSource(r,n),e.compileShader(r),!e.getShaderParameter(r,e.COMPILE_STATUS)){let t=e.getShaderInfoLog(r);throw e.deleteShader(r),Error(t||`shader`)}return r},n=t(e.VERTEX_SHADER,C),r=[],i=i=>{let a=t(e.FRAGMENT_SHADER,i),o=e.createProgram();if(e.attachShader(o,n),e.attachShader(o,a),e.linkProgram(o),!e.getProgramParameter(o,e.LINK_STATUS))throw Error(e.getProgramInfoLog(o)||`program`);e.deleteShader(a);let s={},c=e.getProgramParameter(o,e.ACTIVE_UNIFORMS);for(let t=0;t<c;t+=1){let n=e.getActiveUniform(o,t);s[n.name.replace(/\[0\]$/,``)]=e.getUniformLocation(o,n.name)}let l={p:o,u:s};return r.push(l),l},a={advect:i(D),force:i(O),curl:i(k),vorticity:i(A),divergence:i(j),pressure:i(N),gradient:i(P),scale:i(I),blur:i(F),dye:i(L),render:i(R)},o=e.createVertexArray(),s=[],c=(t,n,r,i)=>{let a=e.createTexture();e.bindTexture(e.TEXTURE_2D,a);let o=i?Math.floor(Math.log2(Math.max(t,n)))+1:1;e.texStorage2D(e.TEXTURE_2D,o,r,t,n),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_MIN_FILTER,i?e.LINEAR_MIPMAP_LINEAR:e.LINEAR),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_MAG_FILTER,e.LINEAR),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_WRAP_S,e.CLAMP_TO_EDGE),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_WRAP_T,e.CLAMP_TO_EDGE);let c=e.createFramebuffer();e.bindFramebuffer(e.FRAMEBUFFER,c),e.framebufferTexture2D(e.FRAMEBUFFER,e.COLOR_ATTACHMENT0,e.TEXTURE_2D,a,0),e.viewport(0,0,t,n),e.clearColor(0,0,0,0),e.clear(e.COLOR_BUFFER_BIT);let l={tex:a,fbo:c,w:t,h:n,mips:i};return s.push(l),l},l=(e,t,n,r)=>{let i={read:c(e,t,n,r),write:c(e,t,n,r)};return i.swap=()=>{let e=i.read;i.read=i.write,i.write=e},i},u=null,d=[1,1],f=()=>{s.forEach(t=>{e.deleteTexture(t.tex),e.deleteFramebuffer(t.fbo)}),s.length=0},p=(t,n)=>{let r=Math.max(2,t/520,n/300),i=Math.max(16,Math.round(t/r)),a=Math.max(16,Math.round(n/r)),o=Math.max(16,Math.round(t/(r/2))),s=Math.max(16,Math.round(n/(r/2)));d=[t,n],u&&u.vw===i&&u.vh===a&&u.dw===o&&u.dh===s||(f(),u={vw:i,vh:a,dw:o,dh:s,velocity:l(i,a,e.RG16F,!1),pressure:l(i,a,e.R16F,!1),divergence:c(i,a,e.R16F,!1),curl:c(i,a,e.R16F,!1),dye:l(o,s,e.RG16F,!1),soft:c(o,s,e.RG16F,!0),temp:c(o,s,e.RG16F,!1)})},m=0,h=(t,n)=>{e.useProgram(t.p),m=0,Object.entries(n).forEach(([n,r])=>{let i=t.u[n];i!=null&&(typeof r==`number`?e.uniform1f(i,r):`f1`in r?e.uniform1fv(i,r.f1):`tex`in r?(e.activeTexture(e.TEXTURE0+m),e.bindTexture(e.TEXTURE_2D,r.tex),e.uniform1i(i,m),m+=1):r.length===2?e.uniform2fv(i,r):r.length===3?e.uniform3fv(i,r):e.uniform4fv(i,r))})},g=(t,n,r)=>{h(t,n),r&&(e.bindFramebuffer(e.FRAMEBUFFER,r.fbo),e.viewport(0,0,r.w,r.h)),e.bindVertexArray(o),e.drawArrays(e.TRIANGLES,0,3)};return{step:(t,n)=>{if(!u)return;let r=z;e.disable(e.BLEND);let i=[1/u.vw,1/u.vh];g(a.advect,{uVelocity:u.velocity.read,uSource:u.velocity.read,uWorld:d,uDt:t,uKeep:1},u.velocity.write),u.velocity.swap(),g(a.force,{uVelocity:u.velocity.read,uDye:u.soft,uWorld:d,uDt:t,uBuoyancy:r.buoy,uLift:r.lift,uDamping:r.damp,uSpread:r.spread,uSplash:r.splash,uFriction:r.friction,uWind:n.wind,uTurb:[r.turb*(.35+.65*n.activity),r.turbScale],uTime:n.time,uObstacle:n.calm,uKick:[r.kickNear*n.scale,r.kickW*n.scale,r.kickH*n.scale],uCraft:n.craft,uCraftMotion:n.motion,uJetA:n.jets.a,uJetB:n.jets.b,uJetBend:{f1:n.jets.bend}},u.velocity.write),u.velocity.swap(),g(a.curl,{uVelocity:u.velocity.read,uTexel:i},u.curl),g(a.vorticity,{uVelocity:u.velocity.read,uCurl:u.curl,uTexel:i,uStrength:r.vort*n.turbulence*(.4+.6*n.activity),uDt:t},u.velocity.write),u.velocity.swap(),g(a.divergence,{uVelocity:u.velocity.read,uTexel:i},u.divergence),g(a.scale,{uSource:u.pressure.read,uScale:.8},u.pressure.write),u.pressure.swap();for(let e=0;e<r.iters;e+=1)g(a.pressure,{uPressure:u.pressure.read,uDivergence:u.divergence,uTexel:i},u.pressure.write),u.pressure.swap();g(a.gradient,{uPressure:u.pressure.read,uVelocity:u.velocity.read,uTexel:i},u.velocity.write),u.velocity.swap(),g(a.dye,{uVelocity:u.velocity.read,uSource:u.dye.read,uWorld:d,uDt:t,uKeep:[Math.exp(-(r.keepD+r.keepIdle*(1-n.activity))*t),Math.exp(-r.keepH*t)],uRate:[r.rateN*n.smoke,r.rateH,r.rateK*n.smoke,r.rateC*n.smoke],uSpread:r.spread,uCol:[r.colSpread,r.colR*n.scale,r.colD,r.colU],uKick:[r.kickNear*n.scale,r.kickW*n.scale,r.kickH*n.scale],uDisperse:r.disperse,uDispV:r.dispV,uCraft:n.craft,uCraftMotion:n.motion,uGap:[n.spacing,r.gap*n.calm],uJetX:{f1:n.jetX},uJetN:n.jetN,uFloor:r.floor,uTime:n.time,uJetA:n.jets.a,uJetB:n.jets.b,uJetBend:{f1:n.jets.bend}},u.dye.write),u.dye.swap();let o=r.blur/2;g(a.blur,{uSource:u.dye.read,uStep:[o/u.dw,0]},u.temp),g(a.blur,{uSource:u.temp,uStep:[0,o/u.dh]},u.soft),e.bindTexture(e.TEXTURE_2D,u.soft.tex),e.generateMipmap(e.TEXTURE_2D)},render:(t,n,r)=>{if(!u)return;let i=z;e.bindFramebuffer(e.FRAMEBUFFER,null),e.viewport(0,0,t,n),e.disable(e.BLEND),g(a.render,{uDye:u.soft,uWorld:d,uDyeSize:[u.dw,u.dh],uTime:r.time,uLightTheme:+!!r.light,uSmoke:r.smokeColor,uShade:r.shadeColor,uThrust:r.thrustColor,uLook:[i.alphaK*(.6+.4*r.activity),i.relief,i.shadow,i.alphaLod],uLook2:[i.ambient,i.key,i.wrap,i.ao],uLook3:[i.normalE,i.normalLod,i.fine,i.broad],uCol:[i.colSpread,i.colR*r.scale,i.colD,i.colU],uScale:r.scale,uGamma:i.gamma,uTone:i.tone,uLight2:[i.jetLight,i.emit,i.exposure],uThreshold:i.threshold*(.3+.7*r.activity),uCraft:r.craft,uCraftMotion:r.motion,uJetA:r.jets.a,uJetB:r.jets.b,uJetBend:{f1:r.jets.bend}})},resize:p,clear:()=>{u&&([u.velocity.read,u.velocity.write,u.pressure.read,u.pressure.write,u.dye.read,u.dye.write,u.soft,u.temp].forEach(t=>{e.bindFramebuffer(e.FRAMEBUFFER,t.fbo),e.clearColor(0,0,0,0),e.clear(e.COLOR_BUFFER_BIT)}),e.bindTexture(e.TEXTURE_2D,u.soft.tex),e.generateMipmap(e.TEXTURE_2D))},dispose:()=>{f(),r.forEach(t=>e.deleteProgram(t.p)),e.deleteShader(n),e.deleteVertexArray(o)}}}function V({children:e=`Take off`,onClick:t,theme:n=`dark`,size:a=`medium`,radius:o,altitude:s=170,hoverTime:c=2.4,jets:l=2,thrusters:d=!0,trigger:f=`hover`,carryCursor:p=!0,ramp:_=!1,rampColor:v,smoke:y=1,turbulence:b=1,wobble:x=1,thrustColor:ee,smokeColor:S,buttonColor:C,textColor:w,className:T=``,style:E}){let D=(0,r.useRef)(null),O=(0,r.useRef)(null),k=(0,r.useRef)(null),A=(0,r.useRef)(null),j=(0,r.useRef)(null),M=(0,r.useRef)(null),N=(0,r.useRef)({}),P=n===`light`,F=m[a]||m.medium,I=ee||(P?`#4f8cff`:`#8ec5ff`),L=S||(P?`#e9ebf0`:`#eef1f6`),R=C||(P?`#18181b`:`#27272a`),z=w||(P?`#fafafa`:`#f5f5f5`),te=v||(P?`#ececf0`:`#25222b`),V=h(Math.round(g(l,2)),1,u),H=V===1?0:V===2?.3:.34,ne=d?Array.from({length:V},(e,t)=>V===1?50:50+H*100*(2*t/(V-1)-1)):[];N.current={size:a,altitude:s,hoverTime:c,jets:V,thrusters:!!d,trigger:f,carryCursor:p,ramp:!!_,smoke:y,turbulence:b,wobble:x,thrustColor:I,smokeColor:L,theme:n,onClick:t},(0,r.useEffect)(()=>{if(!D.current||!O.current||!k.current)return;let e=B({root:D.current,canvas:O.current,button:k.current,cursor:A.current,ramp:j.current,props:N});return M.current=e,()=>{M.current=null,e.destroy()}},[]),(0,r.useEffect)(()=>{M.current&&M.current.refresh()},[a,V,d,o]),(0,r.useEffect)(()=>{M.current&&M.current.rehome()},[_]);let U=P?{background:`linear-gradient(180deg, rgba(255, 255, 255, 0.7), rgba(255, 255, 255, 0) 50%), linear-gradient(0deg, color-mix(in srgb, var(--fly-glow) calc(var(--fly-thrust) * 30%), transparent), transparent 62%)`,boxShadow:`inset 0 0 0 1px rgba(0, 0, 0, 0.06), inset 0 -1px 0 rgba(0, 0, 0, 0.08)`}:{background:`linear-gradient(180deg, rgba(255, 255, 255, 0.09), rgba(255, 255, 255, 0) 46%), linear-gradient(0deg, color-mix(in srgb, var(--fly-glow) calc(var(--fly-thrust) * 34%), transparent), transparent 62%)`,boxShadow:`inset 0 1px 0 rgba(255, 255, 255, 0.1), inset 0 -1px 0 rgba(0, 0, 0, 0.25)`},W=P?`data-[hover]:brightness-[0.97]`:`data-[hover]:brightness-[1.12]`,G=F.k,K=P?`color-mix(in srgb, var(--fly-ramp) 82%, #000)`:`color-mix(in srgb, var(--fly-ramp) 72%, #fff)`;return(0,i.jsxs)(`div`,{ref:D,className:`group/fly relative isolate h-full min-h-[240px] w-full touch-manipulation overflow-hidden data-[carry]:cursor-none [&[data-dragging]:not([data-carry])]:cursor-grabbing ${T}`.trim(),"data-theme":n,"data-trigger":_?`click`:f,style:{"--fly-bg":R,"--fly-ink":z,"--fly-glow":I,"--fly-ramp":te,"--fly-pod":`#18181b`,"--fly-thrust":0,...E},children:[(0,i.jsxs)(`svg`,{ref:j,className:`pointer-events-none absolute inset-0 block h-full w-full fill-none`,style:_?void 0:{display:`none`},"aria-hidden":`true`,children:[(0,i.jsx)(`path`,{style:{stroke:`var(--fly-ramp)`,strokeLinejoin:`round`}}),(0,i.jsx)(`path`,{style:{stroke:K,strokeWidth:1.5,strokeLinejoin:`round`}})]}),(0,i.jsx)(`canvas`,{ref:O,className:`pointer-events-none absolute inset-0 block h-full w-full`,"aria-hidden":`true`}),(0,i.jsxs)(`button`,{ref:k,type:`button`,className:`group/craft invisible absolute top-0 left-0 z-[1] m-0 inline-flex cursor-pointer touch-none items-center justify-center border-0 leading-none font-medium tracking-[0.01em] whitespace-nowrap outline-none select-none [-webkit-tap-highlight-color:transparent] [background:var(--fly-bg)] [color:var(--fly-ink)] [font-family:inherit] [transform-origin:50%_50%] [will-change:transform] focus-visible:[outline:2px_solid_color-mix(in_srgb,var(--fly-ink)_60%,transparent)] focus-visible:[outline-offset:3px] group-data-[ready]/fly:visible group-data-[trigger=hover]/fly:cursor-default group-data-[carry]/fly:pointer-events-none group-data-[carry]/fly:cursor-none ${W}`,style:{height:F.h,padding:`0 ${F.px}px`,fontSize:F.fs,borderRadius:o==null?F.h/2:g(o,0)},onClick:e=>N.current.onClick&&N.current.onClick(e),children:[(0,i.jsx)(`span`,{className:`pointer-events-none absolute inset-0 rounded-[inherit]`,style:U,"aria-hidden":`true`}),(0,i.jsx)(`span`,{className:`relative group-data-[pressed]/craft:scale-[0.96]`,children:e}),ne.map(e=>(0,i.jsx)(`span`,{className:`pointer-events-none absolute -z-10 -translate-x-1/2 rounded-[2px_2px_5px_5px]`,style:{left:`${e}%`,top:`calc(100% - ${3*G}px)`,width:14*G,height:8*G,background:`linear-gradient(180deg, var(--fly-pod), color-mix(in srgb, var(--fly-pod) 80%, #000))`},"aria-hidden":`true`,children:(0,i.jsx)(`span`,{className:`absolute bottom-0 left-1/2 -translate-x-1/2 rounded-[2px_2px_1px_1px]`,style:{width:7*G,height:2*G,background:`color-mix(in srgb, var(--fly-glow) calc(var(--fly-thrust) * 100%), ${P?`#52525b`:`#3f3f46`})`,boxShadow:`0 1px 4px color-mix(in srgb, var(--fly-glow) calc(var(--fly-thrust) * 90%), transparent)`}})},e))]}),(0,i.jsx)(`svg`,{ref:A,className:`pointer-events-none absolute top-0 left-0 z-[3] hidden h-7 w-5 [filter:drop-shadow(0_1px_2px_rgba(0,0,0,0.28))] [will-change:transform] group-data-[carry]/fly:block`,viewBox:`0 0 24 34`,"aria-hidden":`true`,children:(0,i.jsx)(`path`,{d:`M2.2 2.1v24.6l6.1-5.9 4.1 9.6 4.4-1.9-4.1-9.4h8.6z`,fill:`#0a0a0c`,stroke:`#fff`,strokeWidth:`1.9`,strokeLinejoin:`round`})})]})}export{V as default};