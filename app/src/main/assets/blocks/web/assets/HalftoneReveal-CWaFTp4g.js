import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`https://images.unsplash.com/photo-1693250707557-a846a014b321?q=80&w=1400&auto=format&fit=crop`,o=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,s=`#version 300 es
precision highp float;
uniform sampler2D uPrevious;
uniform vec2 uTexture;
uniform vec2 uView;
uniform vec2 uFrom;
uniform vec2 uTo;
uniform float uRadius;
uniform float uSoftness;
uniform float uStrength;
uniform float uFade;
out vec4 outColor;

float segment(vec2 p, vec2 a, vec2 b) {
  vec2 ab = b - a;
  float h = clamp(dot(p - a, ab) / max(dot(ab, ab), 0.0001), 0.0, 1.0);
  return length(p - a - ab * h);
}

void main() {
  vec2 uv = gl_FragCoord.xy / uTexture;
  vec2 p = vec2(uv.x, 1.0 - uv.y) * uView;
  float trail = max(texture(uPrevious, uv).r - uFade, 0.0);
  float band = max(uRadius * uSoftness, 1.0);
  float brush = clamp((uRadius - segment(p, uFrom, uTo)) / band, 0.0, 1.0);
  brush = brush * brush * (3.0 - 2.0 * brush);
  outColor = vec4(max(trail, brush * uStrength), 0.0, 0.0, 1.0);
}`,c=`#version 300 es
precision highp float;
uniform sampler2D uImage;
uniform sampler2D uMask;
uniform vec2 uResolution;
uniform vec2 uView;
uniform float uDpr;
uniform vec4 uFrame;
uniform float uTexels;
uniform float uMode;
uniform float uShape;
uniform float uCell;
uniform float uAngle;
uniform float uScale;
uniform vec3 uInk;
uniform vec3 uAccent;
uniform vec3 uPaper;
uniform float uContrast;
uniform float uBrightness;
uniform float uInvert;
uniform float uRough;
uniform float uShift;
uniform vec3 uMatte;
uniform float uKey;
uniform float uReverse;
uniform float uIntro;
uniform vec4 uBursts[4];
uniform float uBurstWidth;
out vec4 outColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);
const vec3 CYAN = vec3(0.0, 0.64, 0.93);
const vec3 MAGENTA = vec3(0.92, 0.07, 0.56);
const vec3 YELLOW = vec3(1.0, 0.91, 0.0);
const vec3 KEY = vec3(0.11, 0.1, 0.12);
const vec3 RED = vec3(1.0, 0.16, 0.12);
const vec3 GREEN = vec3(0.12, 1.0, 0.3);
const vec3 BLUE = vec3(0.16, 0.32, 1.0);

mat2 rotate(float a) {
  float c = cos(a);
  float s = sin(a);
  return mat2(c, -s, s, c);
}

float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  float a = hash(i);
  float b = hash(i + vec2(1.0, 0.0));
  float c = hash(i + vec2(0.0, 1.0));
  float d = hash(i + vec2(1.0, 1.0));
  return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

vec4 photo(vec2 p, float lod, float margin) {
  vec2 uv = (p - uFrame.xy) / uFrame.zw;
  vec4 c = textureLod(uImage, clamp(uv, 0.0, 1.0), lod);
  vec2 slack = margin * uCell / uFrame.zw;
  vec2 inside = step(-slack, uv) * step(uv, 1.0 + slack);
  float keep = inside.x * inside.y * c.a;
  keep *= mix(1.0, smoothstep(0.05, 0.2, distance(c.rgb, uMatte)), uKey);
  return vec4(c.rgb, keep);
}

float grade(float v) {
  v = clamp((v - 0.5) * uContrast + 0.5 + uBrightness, 0.0, 1.0);
  return mix(v, 1.0 - v, uInvert);
}

vec3 gradeColor(vec3 c) {
  return vec3(grade(c.r), grade(c.g), grade(c.b));
}

vec3 tone(vec3 c) {
  return pow(max(c, 0.0), vec3(1.5));
}

float press(float t, float alpha) {
  return (0.05 + clamp(t, 0.0, 1.0) * 0.89) * alpha;
}

float plate(float t, float alpha) {
  return (0.02 + clamp(t, 0.0, 1.0) * 0.92) * alpha;
}

vec3 decode(vec3 c) {
  return pow(max(c, 0.0), vec3(2.2));
}

vec4 separate(vec3 color) {
  vec3 target = clamp(tone(gradeColor(color)) / max(tone(uPaper), vec3(0.02)), 0.0, 1.0);
  vec3 absorbC = 1.0 - decode(CYAN);
  vec3 absorbM = 1.0 - decode(MAGENTA);
  vec3 absorbY = 1.0 - decode(YELLOW);
  float bright = pow(max(max(target.r, target.g), target.b), 0.4545);
  float key = pow(clamp(1.0 - bright / 0.62, 0.0, 1.0), 1.4) * 0.95;
  vec3 rest = clamp(target / max(1.0 - key * (1.0 - decode(KEY)), vec3(0.03)), 0.0, 1.0);
  vec3 a = 1.0 - rest;
  for (int i = 0; i < 3; i++) {
    vec3 tc = 1.0 - a.x * absorbC;
    vec3 tm = 1.0 - a.y * absorbM;
    vec3 ty = 1.0 - a.z * absorbY;
    mat3 slope = mat3(-absorbC * tm * ty, -absorbM * tc * ty, -absorbY * tc * tm);
    if (abs(determinant(slope)) < 1e-6) break;
    a = clamp(a - inverse(slope) * (tc * tm * ty - rest), 0.0, 1.0);
  }
  return vec4(a, key);
}

vec3 emit(vec3 color) {
  vec3 target = max(tone(gradeColor(color)) - tone(uPaper), 0.0);
  mat3 lights = mat3(decode(RED), decode(GREEN), decode(BLUE));
  return clamp(inverse(lights) * target, 0.0, 1.0);
}

float metric(vec2 f) {
  if (uShape < 0.5) return length(f);
  if (uShape < 1.5) return length(f * vec2(0.8, 1.15));
  if (uShape < 2.5) return max(abs(f.x), abs(f.y));
  if (uShape < 3.5) return abs(f.x) + abs(f.y);
  if (uShape < 4.5) return abs(f.y);
  return min(abs(f.x), abs(f.y));
}

float reach(float t) {
  t = clamp(t, 0.0, 1.0);
  if (uShape < 0.5) return t < 0.785 ? sqrt(t / 3.14159) : mix(0.5, 0.72, (t - 0.785) / 0.215);
  if (uShape < 1.5) return t < 0.7 ? sqrt(t * 0.92 / 3.14159) : mix(0.4497, 0.72, (t - 0.7) / 0.3);
  if (uShape < 2.5) return 0.5 * sqrt(t) + 0.02 * t;
  if (uShape < 3.5) return t < 0.5 ? sqrt(t * 0.5) : 1.0 - sqrt((1.0 - t) * 0.5);
  if (uShape < 4.5) return 0.52 * t;
  return (1.0 - sqrt(1.0 - t)) * 0.5 + 0.02 * t;
}

vec2 center(vec2 p, float angle) {
  vec2 q = rotate(angle) * p / uCell;
  vec2 c = floor(q) + 0.5;
  if (uShape > 3.5 && uShape < 4.5) c.x = q.x;
  return rotate(-angle) * c * uCell;
}

float dots(vec2 p, float angle, float t, float seed, float grow) {
  vec2 q = rotate(angle) * p / uCell;
  float d = metric(fract(q) - 0.5);
  d += (noise(p * 0.42 + seed * 17.0) - 0.5) * uRough * 0.18;
  float r = reach(t) * uScale * grow;
  float w = max(fwidth(d), 0.0001) * 0.75;
  return smoothstep(r + w, r - w, d) * clamp(r / (w * 2.0), 0.0, 1.0);
}

float coverage(vec4 image) {
  float shade = dot(tone(gradeColor(image.rgb)), LUMA);
  float paper = dot(tone(uPaper), LUMA);
  float span = dot(tone(uInk), LUMA) - paper;
  float t = abs(span) < 0.02 ? 1.0 - shade : (shade - paper) / span;
  return press(t, image.a);
}

float burst(vec2 p) {
  float value = 0.0;
  for (int i = 0; i < 4; i++) {
    vec4 b = uBursts[i];
    if (b.w <= 0.0) continue;
    float offset = distance(p, b.xy) - b.z;
    float edge = offset > 0.0 ? offset / (uBurstWidth * 0.35) : -offset / uBurstWidth;
    value = max(value, clamp(1.0 - edge, 0.0, 1.0) * b.w);
  }
  return value;
}

void main() {
  vec2 p = vec2(gl_FragCoord.x, uResolution.y - gl_FragCoord.y) / uDpr;
  float lod = log2(max(uCell * uTexels, 1.0));
  float base = uAngle;
  vec2 drift = vec2(uShift, uShift * -0.6);

  vec2 field = p / max(uView.x, uView.y) - uView / max(uView.x, uView.y) * 0.5;
  float delay = length(field) * 1.15 + hash(floor(p / uCell)) * 0.06;
  float grow = smoothstep(0.0, 1.0, clamp((uIntro * 1.7 - delay) / 0.45, 0.0, 1.0));

  vec3 print = uPaper;
  if (uMode < 0.5) {
    float k = dots(p, base, coverage(photo(center(p, base), lod, 0.5)), 0.0, grow);
    print = mix(uPaper, uInk, k);
  } else if (uMode < 1.5) {
    float second = base + 0.5236;
    float tA = coverage(photo(center(p, base), lod, 0.5));
    float tB = coverage(photo(center(p + drift, second) - drift, lod, 0.5));
    float kA = dots(p, base, pow(tA, 1.9), 0.0, grow);
    float kB = dots(p + drift, second, clamp(tB * 1.3, 0.0, 1.0) * 0.8, 1.0, grow);
    if (dot(uPaper, LUMA) > 0.5) {
      print = uPaper * mix(vec3(1.0), uAccent, kB) * mix(vec3(1.0), uInk, kA);
    } else {
      print = min(uPaper + uAccent * kB + uInk * kA, vec3(1.0));
    }
  } else if (dot(uPaper, LUMA) > 0.5) {
    float ac = base - 0.5236;
    float am = base + 0.5236;
    float ay = base - 0.7854;
    vec4 sc = photo(center(p + drift, ac) - drift, lod, 0.5);
    vec4 sm = photo(center(p - drift, am) + drift, lod, 0.5);
    vec4 sy = photo(center(p + drift.yx, ay) - drift.yx, lod, 0.5);
    vec4 sk = photo(center(p, base), lod, 0.5);
    float kc = sc.a > 0.0 ? dots(p + drift, ac, plate(separate(sc.rgb).x, sc.a), 1.0, grow) : 0.0;
    float km = sm.a > 0.0 ? dots(p - drift, am, plate(separate(sm.rgb).y, sm.a), 2.0, grow) : 0.0;
    float ky = sy.a > 0.0 ? dots(p + drift.yx, ay, plate(separate(sy.rgb).z, sy.a), 3.0, grow) : 0.0;
    float kk = sk.a > 0.0 ? dots(p, base, plate(separate(sk.rgb).w, sk.a), 4.0, grow) : 0.0;
    print = uPaper;
    print *= mix(vec3(1.0), CYAN, kc);
    print *= mix(vec3(1.0), MAGENTA, km);
    print *= mix(vec3(1.0), YELLOW, ky);
    print *= mix(vec3(1.0), KEY, kk);
  } else {
    float ar = base - 0.5236;
    float ag = base + 0.5236;
    vec4 sr = photo(center(p + drift, ar) - drift, lod, 0.5);
    vec4 sg = photo(center(p - drift, ag) + drift, lod, 0.5);
    vec4 sb = photo(center(p, base), lod, 0.5);
    float kr = dots(p + drift, ar, plate(emit(sr.rgb).x, sr.a), 1.0, grow);
    float kg = dots(p - drift, ag, plate(emit(sg.rgb).y, sg.a), 2.0, grow);
    float kb = dots(p, base, plate(emit(sb.rgb).z, sb.a), 3.0, grow);
    print = min(uPaper + RED * kr + GREEN * kg + BLUE * kb, vec3(1.0));
  }

  vec2 maskUv = vec2(p.x / uView.x, 1.0 - p.y / uView.y);
  float shown = max(texture(uMask, maskUv).r, burst(p));
  shown = mix(shown, 1.0 - shown, uReverse);
  shown = shown * shown * (3.0 - 2.0 * shown);
  vec2 q = rotate(base) * p / uCell;
  float d = metric(fract(q) - 0.5);
  float r = reach(1.0) * 1.08 * shown;
  float w = max(fwidth(d), 0.0001) * 0.75;
  float k = smoothstep(r + w, r - w, d) * clamp(r / (w * 2.0), 0.0, 1.0);
  vec4 sharp = photo(p, 0.0, 0.0);
  vec3 real = mix(uPaper, sharp.rgb, sharp.a);
  outColor = vec4(mix(print, real, k), 1.0);
}`,l={mono:0,duotone:1,color:2},u={dot:0,ellipse:1,square:2,diamond:3,line:4,cross:5},d=4,f=1.3,ee=1.4,p=.5,m=(e,t,n)=>Math.min(n,Math.max(t,e)),h=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},g=(e,t)=>{let n=h(e,e.VERTEX_SHADER,o),r=h(e,e.FRAGMENT_SHADER,t),i=e.createProgram();return!n||!r||!i?null:(e.attachShader(i,n),e.attachShader(i,r),e.bindAttribLocation(i,0,`aPosition`),e.linkProgram(i),e.deleteShader(n),e.deleteShader(r),e.getProgramParameter(i,e.LINK_STATUS)?i:(e.deleteProgram(i),null))},_=(e,t,n)=>{let r={};for(let i of n)r[i]=e.getUniformLocation(t,i);return r},v=(e,t,n)=>[t*(.5+.32*Math.sin(e*.53)+.08*Math.sin(e*1.31+.6)),n*(.5+.27*Math.sin(e*.71+1.1)+.07*Math.cos(e*1.57))],te=(e,t)=>{e.canvas.width=32,e.canvas.height=32,e.clearRect(0,0,32,32),e.drawImage(t,0,0,32,32);let n=e.getImageData(0,0,32,32).data,r=[0,0,0],i=[0,0,0],a=0,o=0;for(let e=0;e<32;e++)for(let t=0;t<32;t++){if(t>0&&e>0&&t<31&&e<31)continue;let s=(e*32+t)*4;n[s+3]<250&&o++;for(let e=0;e<3;e++){let t=n[s+e]/255;r[e]+=t,i[e]+=t*t}a++}let s=[r[0]/a,r[1]/a,r[2]/a],c=s.reduce((e,t,n)=>e+Math.sqrt(Math.max(0,i[n]/a-t*t)),0)/3;return{matte:s,plain:o<a*.5&&c<.06}},y=({src:e=a,fit:t=`cover`,mode:n=`mono`,shape:o=`dot`,cellSize:h=6,angle:y=45,dotScale:b=1,inkColor:x=`#120f17`,accentColor:S=`#ff4f2a`,paperColor:C=`#ffffff`,contrast:w=1.1,brightness:T=0,invert:E=!1,roughness:D=0,misregistration:O=0,revealRadius:k=160,softness:A=.6,linger:j=1.2,reverse:M=!1,wander:N=!1,clickBurst:P=!0,intro:F=!0,className:I=``,style:L})=>{let R=(0,r.useRef)(null),z=(0,r.useRef)(null),B=(0,r.useRef)(null),V={fit:t,mode:l[n]??0,shape:u[o]??0,cellSize:m(h,2,80),angle:y,dotScale:m(b,.2,2),inkColor:String(x),accentColor:String(S),paperColor:String(C),contrast:w,brightness:T,invert:E,roughness:m(D,0,1),misregistration:m(O,0,1),revealRadius:Math.max(0,k),softness:m(A,0,1),linger:Math.max(0,j),reverse:M,wander:N,clickBurst:P,intro:F},H=(0,r.useRef)(V);return H.current=V,(0,r.useEffect)(()=>{let t=R.current,n=z.current,r=n?.getContext(`webgl2`,{alpha:!1,antialias:!1,depth:!1,stencil:!1,preserveDrawingBuffer:!1});if(!t||!n||!r)return;let i=g(r,s),a=g(r,c);if(!i||!a)return;let o=_(r,i,[`uPrevious`,`uTexture`,`uView`,`uFrom`,`uTo`,`uRadius`,`uSoftness`,`uStrength`,`uFade`]),l=_(r,a,`uImage.uMask.uResolution.uView.uDpr.uFrame.uTexels.uMode.uShape.uCell.uAngle.uScale.uInk.uAccent.uPaper.uContrast.uBrightness.uInvert.uRough.uShift.uMatte.uKey.uReverse.uIntro.uBursts.uBurstWidth`.split(`.`)),u=r.createVertexArray(),m=r.createBuffer();r.bindVertexArray(u),r.bindBuffer(r.ARRAY_BUFFER,m),r.bufferData(r.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),r.STATIC_DRAW),r.enableVertexAttribArray(0),r.vertexAttribPointer(0,2,r.FLOAT,!1,0,0),r.bindVertexArray(null);let h=!!r.getExtension(`EXT_color_buffer_float`),y=r.createTexture();r.bindTexture(r.TEXTURE_2D,y),r.texImage2D(r.TEXTURE_2D,0,r.RGBA,1,1,0,r.RGBA,r.UNSIGNED_BYTE,new Uint8Array(4)),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_S,r.CLAMP_TO_EDGE),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_T,r.CLAMP_TO_EDGE),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MIN_FILTER,r.LINEAR),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MAG_FILTER,r.LINEAR);let b=(e,t)=>{let n=r.createTexture();r.bindTexture(r.TEXTURE_2D,n),h?r.texImage2D(r.TEXTURE_2D,0,r.RGBA16F,e,t,0,r.RGBA,r.HALF_FLOAT,null):r.texImage2D(r.TEXTURE_2D,0,r.RGBA,e,t,0,r.RGBA,r.UNSIGNED_BYTE,null),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MIN_FILTER,r.LINEAR),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MAG_FILTER,r.LINEAR),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_S,r.CLAMP_TO_EDGE),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_T,r.CLAMP_TO_EDGE);let i=r.createFramebuffer();return r.bindFramebuffer(r.FRAMEBUFFER,i),r.framebufferTexture2D(r.FRAMEBUFFER,r.COLOR_ATTACHMENT0,r.TEXTURE_2D,n,0),r.clearColor(0,0,0,1),r.clear(r.COLOR_BUFFER_BIT),r.bindFramebuffer(r.FRAMEBUFFER,null),{texture:n,framebuffer:i,width:e,height:t}},x=e=>{r.deleteFramebuffer(e.framebuffer),r.deleteTexture(e.texture)},S=[b(2,2),b(2,2)],C=document.createElement(`canvas`).getContext(`2d`,{willReadFrequently:!0}),w=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,T=new Map,E=[],D=new Float32Array(16),O={x:0,y:0,inside:!1,fresh:!0,placed:!1},k={x:0,y:0,px:0,py:0},A={width:1,height:1,dpr:1,image:null,matte:[0,0,0],key:0,introStart:0,presence:0,drift:0,trailUntil:0},j=0,M=0,N=!0,P=!0,F=e=>{let t=T.get(e);if(t)return t;let n=[0,0,0];if(C&&e){C.clearRect(0,0,1,1),C.fillStyle=`#000000`,C.fillStyle=/^[0-9a-f]{3,8}$/i.test(e)?`#${e}`:e,C.fillRect(0,0,1,1);let[t,r,i]=C.getImageData(0,0,1,1).data;n=[t/255,r/255,i/255]}return T.set(e,n),n},I=e=>{let{image:t,width:n,height:r}=A;if(!t)return[0,0,n,r];let i=(e.fit===`cover`?Math.max:Math.min)(n/t.naturalWidth,r/t.naturalHeight),a=t.naturalWidth*i,o=t.naturalHeight*i;return[(n-a)/2,(r-o)/2,a,o]},L=!1,V=()=>{let e=Math.max(1,t.clientWidth),i=Math.max(1,t.clientHeight),a=Math.min(window.devicePixelRatio||1,2);A.width=e,A.height=i,A.dpr=a,n.width=Math.max(1,Math.round(e*a)),n.height=Math.max(1,Math.round(i*a));let o=Math.max(2,Math.round(e*p)),s=Math.max(2,Math.round(i*p));if(o!==S[0].width||s!==S[0].height){let e=S;S=[b(o,s),b(o,s)],r.bindFramebuffer(r.READ_FRAMEBUFFER,e[0].framebuffer),r.bindFramebuffer(r.DRAW_FRAMEBUFFER,S[0].framebuffer),r.blitFramebuffer(0,0,e[0].width,e[0].height,0,0,o,s,r.COLOR_BUFFER_BIT,r.NEAREST),r.bindFramebuffer(r.FRAMEBUFFER,null),e.forEach(x)}O.placed||(O.x=e/2,O.y=i/2)},U=()=>{L=!0,K()},ne=(e,t)=>{let n=h?0:1.5/255;r.bindFramebuffer(r.FRAMEBUFFER,S[1].framebuffer),r.viewport(0,0,S[1].width,S[1].height),r.useProgram(i),r.activeTexture(r.TEXTURE0),r.bindTexture(r.TEXTURE_2D,S[0].texture),r.uniform1i(o.uPrevious,0),r.uniform2f(o.uTexture,S[1].width,S[1].height),r.uniform2f(o.uView,A.width,A.height),r.uniform2f(o.uFrom,k.px,k.py),r.uniform2f(o.uTo,k.x,k.y),r.uniform1f(o.uRadius,e.revealRadius*(.45+.55*A.presence)),r.uniform1f(o.uSoftness,e.softness),r.uniform1f(o.uStrength,A.presence),r.uniform1f(o.uFade,Math.max(e.linger>0?t/e.linger:1,n)),r.bindVertexArray(u),r.drawArrays(r.TRIANGLES,0,3),r.bindFramebuffer(r.FRAMEBUFFER,null),S.reverse()},W=(e,t)=>{let[i,o,s,c]=I(e),d=A.image,f=d?!e.intro||w?1:Math.min(1,(t-A.introStart)/1e3/ee):0;return r.viewport(0,0,n.width,n.height),r.useProgram(a),r.activeTexture(r.TEXTURE0),r.bindTexture(r.TEXTURE_2D,y),r.uniform1i(l.uImage,0),r.activeTexture(r.TEXTURE1),r.bindTexture(r.TEXTURE_2D,S[0].texture),r.uniform1i(l.uMask,1),r.uniform2f(l.uResolution,n.width,n.height),r.uniform2f(l.uView,A.width,A.height),r.uniform1f(l.uDpr,n.width/A.width),r.uniform4f(l.uFrame,i,o,s,c),r.uniform1f(l.uTexels,d?d.naturalWidth/s:1),r.uniform1f(l.uMode,e.mode),r.uniform1f(l.uShape,e.shape),r.uniform1f(l.uCell,e.cellSize),r.uniform1f(l.uAngle,e.angle*Math.PI/180),r.uniform1f(l.uScale,e.dotScale),r.uniform3fv(l.uInk,F(e.inkColor)),r.uniform3fv(l.uAccent,F(e.accentColor)),r.uniform3fv(l.uPaper,F(e.paperColor)),r.uniform1f(l.uContrast,e.contrast),r.uniform1f(l.uBrightness,e.brightness),r.uniform1f(l.uInvert,+!!e.invert),r.uniform1f(l.uRough,e.roughness),r.uniform1f(l.uShift,e.misregistration*e.cellSize*.35),r.uniform3fv(l.uMatte,A.matte),r.uniform1f(l.uKey,A.key),r.uniform1f(l.uReverse,+!!e.reverse),r.uniform1f(l.uIntro,1-(1-f)*(1-f)),r.uniform4fv(l.uBursts,D),r.uniform1f(l.uBurstWidth,Math.max(60,e.revealRadius*.9)),r.bindVertexArray(u),r.drawArrays(r.TRIANGLES,0,3),r.bindVertexArray(null),f},G=e=>{if(j=0,L&&(L=!1,V()),!P||!N||document.hidden)return;let t=H.current,n=M?Math.min(.05,Math.max(0,(e-M)/1e3)):1/60;M=e;let r=t.wander&&!w,i=O.x,a=O.y;if(!O.inside&&r){A.drift=Math.min(1,A.drift+n/1.2);let[t,r]=v(e/1e3,A.width,A.height),o=A.drift*A.drift*(3-2*A.drift);i+=(t-i)*o,a+=(r-a)*o}else A.drift=0;let o=O.inside||r;if(A.presence+=(+!!o-A.presence)*(1-Math.exp(-n/.16)),O.fresh)k.x=k.px=i,k.y=k.py=a,O.fresh=!1;else{let e=1-Math.exp(-n/.035);k.x+=(i-k.x)*e,k.y+=(a-k.y)*e}D.fill(0);for(let t=E.length-1;t>=0;t--)(e-E[t].start)/1e3>=f&&E.splice(t,1);E.forEach((t,n)=>{let r=Math.max(0,(e-t.start)/1e3/f),i=Math.hypot(Math.max(t.x,A.width-t.x),Math.max(t.y,A.height-t.y))+80;D[n*4]=t.x,D[n*4+1]=t.y,D[n*4+2]=i*Math.sin(r*Math.PI/2),D[n*4+3]=1-r*r*r}),A.presence>.002&&(A.trailUntil=e+t.linger*1e3+200),ne(t,n),k.px=k.x,k.py=k.y;let s=W(t,e);o||A.presence>.002||E.length>0||e<A.trailUntil||A.image&&s<1?j=requestAnimationFrame(G):M=0},K=()=>{!j&&P&&N&&!document.hidden&&(j=requestAnimationFrame(G))},q=new Image;q.crossOrigin=`anonymous`,q.decoding=`async`,q.onload=()=>{if(!P)return;r.bindTexture(r.TEXTURE_2D,y),r.pixelStorei(r.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),r.texImage2D(r.TEXTURE_2D,0,r.RGBA,r.RGBA,r.UNSIGNED_BYTE,q),r.generateMipmap(r.TEXTURE_2D),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MIN_FILTER,r.LINEAR_MIPMAP_LINEAR);let e=document.createElement(`canvas`).getContext(`2d`,{willReadFrequently:!0});if(e)try{let t=te(e,q);A.matte=t.matte,A.key=+!!t.plain}catch{A.key=0}A.image=q,A.introStart=performance.now(),K()},q.src=e;let re=e=>{let n=t.getBoundingClientRect();O.x=e.clientX-n.left,O.y=e.clientY-n.top,O.placed=!0},J=e=>{re(e),O.inside||(O.inside=!0,O.fresh=!0),K()},Y=()=>{O.inside=!1,K()},X=e=>{J(e),!H.current.clickBurst||e.pointerType===`mouse`&&e.button!==0||(E.push({x:O.x,y:O.y,start:performance.now()}),E.length>d&&E.shift())},Z=()=>{M=0,K()};t.addEventListener(`pointermove`,J,{passive:!0}),t.addEventListener(`pointerenter`,J,{passive:!0}),t.addEventListener(`pointerdown`,X,{passive:!0}),t.addEventListener(`pointerleave`,Y,{passive:!0}),t.addEventListener(`pointercancel`,Y,{passive:!0}),document.addEventListener(`visibilitychange`,Z);let Q=new ResizeObserver(U);Q.observe(t);let $=new IntersectionObserver(e=>{N=e.some(e=>e.isIntersecting),N&&(M=0,K())});return $.observe(t),U(),B.current=()=>{!j&&P&&N&&(W(H.current,performance.now()),K())},()=>{P=!1,cancelAnimationFrame(j),B.current=null,q.onload=null,Q.disconnect(),$.disconnect(),t.removeEventListener(`pointermove`,J),t.removeEventListener(`pointerenter`,J),t.removeEventListener(`pointerdown`,X),t.removeEventListener(`pointerleave`,Y),t.removeEventListener(`pointercancel`,Y),document.removeEventListener(`visibilitychange`,Z),S.forEach(x),r.deleteTexture(y),r.deleteBuffer(m),r.deleteVertexArray(u),r.deleteProgram(i),r.deleteProgram(a)}},[e]),(0,r.useEffect)(()=>{B.current?.()}),(0,i.jsx)(`div`,{ref:R,className:[`relative h-full w-full overflow-hidden`,I].filter(Boolean).join(` `),style:L,children:(0,i.jsx)(`canvas`,{ref:z,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{y as default};