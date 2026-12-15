import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`#version 300 es
in vec2 aPosition;
out vec2 vUv;
void main() {
  vUv = aPosition * 0.5 + 0.5;
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,o=`#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uState;
uniform vec2 uSize;
uniform float uDt;
uniform float uTime;
uniform float uDecay;
uniform float uDrag;
uniform vec2 uDrift;
uniform float uTurbulence;
uniform float uSwirl;
uniform vec2 uFrom;
uniform vec2 uTo;
uniform float uRadius;
uniform float uTrail;
uniform float uIdle;
uniform vec2 uVelocity;
uniform vec4 uPuff;

vec2 hash2(vec2 p) {
  vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.103, 0.0973));
  p3 += dot(p3, p3.yzx + 33.33);
  return fract((p3.xx + p3.yz) * p3.zy) * 2.0 - 1.0;
}

vec3 gradientNoise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
  vec2 du = 30.0 * f * f * (f * (f - 2.0) + 1.0);
  vec2 ga = hash2(i);
  vec2 gb = hash2(i + vec2(1.0, 0.0));
  vec2 gc = hash2(i + vec2(0.0, 1.0));
  vec2 gd = hash2(i + vec2(1.0, 1.0));
  float va = dot(ga, f);
  float vb = dot(gb, f - vec2(1.0, 0.0));
  float vc = dot(gc, f - vec2(0.0, 1.0));
  float vd = dot(gd, f - vec2(1.0, 1.0));
  float k = va - vb - vc + vd;
  float value = va + u.x * (vb - va) + u.y * (vc - va) + u.x * u.y * k;
  vec2 slope = ga + u.x * (gb - ga) + u.y * (gc - ga) + u.x * u.y * (ga - gb - gc + gd) + du * (u.yx * k + vec2(vb, vc) - va);
  return vec3(value, slope);
}

float erf(float x) {
  float x2 = x * x;
  return sign(x) * sqrt(1.0 - exp(-x2 * (1.2732395 + 0.147 * x2) / (1.0 + 0.147 * x2)));
}
vec2 curl(vec2 p) {
  vec3 a = gradientNoise(p * uSwirl + vec2(uTime * 0.11, -uTime * 0.07));
  vec3 b = gradientNoise(p * uSwirl * 2.03 + vec2(-uTime * 0.13, uTime * 0.09) + 17.3);
  vec2 g = a.yz + b.yz * 0.5;
  return vec2(g.y, -g.x);
}
vec4 fetch(vec2 p) {
  if (p.x < 0.0 || p.y < 0.0 || p.x > uSize.x || p.y > uSize.y) return vec4(0.0);
  return texture(uState, p / uSize);
}
void main() {
  vec2 p = gl_FragCoord.xy;
  vec4 here = texture(uState, vUv);
  vec2 flow = here.gb + curl(p) * uTurbulence + uDrift;
  vec4 state = fetch(p - flow * uDt);
  float density = state.r * uDecay;
  vec2 velocity = state.gb * uDrag;

  float sigma = max(uRadius, 0.5);
  vec2 ab = uTo - uFrom;
  float len = length(ab);
  float trail = 0.0;
  if (len > 0.25) {
    vec2 dir = ab / len;
    vec2 ap = p - uFrom;
    float along = dot(ap, dir);
    float across = dot(ap, vec2(-dir.y, dir.x));
    float k = 1.4142136 * sigma;
    trail = exp(-across * across / (2.0 * sigma * sigma)) * 0.5 * (erf(along / k) - erf((along - len) / k));
  }
  vec2 dh = p - uTo;
  float head = exp(-dot(dh, dh) / (2.0 * sigma * sigma));
  density += uTrail * trail + uIdle * uDt * head;
  velocity += (uVelocity - velocity) * clamp(trail * 0.65, 0.0, 1.0);

  if (uPuff.w > 0.0) {
    vec2 d = p - uPuff.xy;
    float r2 = dot(d, d);
    float g = exp(-r2 / (2.0 * uPuff.z * uPuff.z));
    density += uPuff.w * g;
    velocity += (r2 > 0.0001 ? d / sqrt(r2) : vec2(0.0)) * g * uPuff.w * uPuff.z * 2.2;
  }

  fragColor = vec4(clamp(density, 0.0, 6.0), velocity, 1.0);
}`,s=`#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uState;
uniform vec2 uSimSize;
uniform vec2 uView;
uniform vec2 uHead;
uniform float uHeadSize;
uniform float uHeadAmount;
uniform float uTime;
uniform vec3 uColor;
uniform float uDetail;
uniform float uNoiseScale;
uniform vec2 uFlow;
uniform float uBrightness;
uniform float uTheme;

float hash(vec2 p) {
  vec3 p3 = fract(vec3(p.xyx) * 0.1031);
  p3 += dot(p3, p3.yzx + 33.33);
  return fract((p3.x + p3.y) * p3.z);
}
float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}
float fbm(vec2 p) {
  float v = 0.0;
  float a = 0.5;
  mat2 m = mat2(0.8776, 0.4794, -0.4794, 0.8776);
  for (int i = 0; i < 4; i++) {
    v += a * noise(p);
    p = m * p * 2.0;
    a *= 0.5;
  }
  return v;
}
float fbm5(vec2 p) {
  float v = 0.0;
  float a = 0.5;
  mat2 m = mat2(0.8776, 0.4794, -0.4794, 0.8776);
  for (int i = 0; i < 5; i++) {
    v += a * noise(p);
    p = m * p * 2.0;
    a *= 0.52;
  }
  return v;
}
vec4 cubic(sampler2D tex, vec2 uv, vec2 size) {
  vec2 st = uv * size - 0.5;
  vec2 i = floor(st);
  vec2 f = st - i;
  vec2 f2 = f * f;
  vec2 f3 = f2 * f;
  vec2 w0 = (1.0 - 3.0 * f + 3.0 * f2 - f3) / 6.0;
  vec2 w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
  vec2 w2 = (1.0 + 3.0 * f + 3.0 * f2 - 3.0 * f3) / 6.0;
  vec2 w3 = f3 / 6.0;
  vec2 g0 = w0 + w1;
  vec2 g1 = w2 + w3;
  vec2 c0 = (i + 0.5 + w1 / g0 - 1.0) / size;
  vec2 c1 = (i + 0.5 + w3 / g1 + 1.0) / size;
  vec4 a = texture(tex, c0) * g0.x + texture(tex, vec2(c1.x, c0.y)) * g1.x;
  vec4 b = texture(tex, vec2(c0.x, c1.y)) * g0.x + texture(tex, c1) * g1.x;
  return a * g0.y + b * g1.y;
}
float field(vec2 uv, vec2 p) {
  vec2 d = p - uHead;
  return cubic(uState, uv, uSimSize).r + uHeadAmount * exp(-dot(d, d) / (2.0 * uHeadSize * uHeadSize));
}
void main() {
  vec2 p = vUv * uView;
  float density = field(vUv, p);
  if (density < 0.002) {
    fragColor = vec4(0.0);
    return;
  }
  vec2 step = vec2(1.5) / uSimSize;
  float dx = field(vUv + vec2(step.x, 0.0), p + vec2(step.x * uView.x, 0.0)) - field(vUv - vec2(step.x, 0.0), p - vec2(step.x * uView.x, 0.0));
  float dy = field(vUv + vec2(0.0, step.y), p + vec2(0.0, step.y * uView.y)) - field(vUv - vec2(0.0, step.y), p - vec2(0.0, step.y * uView.y));

  vec2 n = (p + uFlow) * uNoiseScale;
  float t = uTime;
  vec2 q = vec2(fbm(n + t * 0.1), fbm(n + vec2(5.2, 1.3) + t * 0.1));
  vec2 r = vec2(fbm(n + q * 1.8 + vec2(1.7, 9.2) + t * 0.15), fbm(n + q * 1.8 + vec2(8.3, 2.8) + t * 0.15));
  float smoke = fbm5(n + r * 1.1);
  float wisp = pow(smoothstep(0.18, 0.82, smoke), 2.0) * 2.8;
  float body = density * mix(1.0, wisp, uDetail);
  float cloud = body * smoothstep(0.0, 0.32, body) * 1.15;
  if (cloud <= 0.0) {
    fragColor = vec4(0.0);
    return;
  }

  vec3 normal = normalize(vec3(-dx * 2.2, -dy * 2.2, 1.0) + vec3((q - 0.5) * 0.35 * uDetail, 0.0));
  float light = 0.7 + 0.5 * max(dot(normal, normalize(vec3(-0.35, 0.55, 0.75))), 0.0);
  float core = smoothstep(0.7, 2.2, cloud);

  vec3 tint = mix(uColor * light, mix(uColor, vec3(1.0), 0.55) * light, core);
  vec3 ink = mix(uColor, uColor * 0.78, core * 0.6) * (1.12 - 0.12 * light);
  vec3 color = mix(tint * uBrightness, ink, uTheme) * cloud;
  fragColor = vec4(color, cloud);
}`,c=`#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uSource;
uniform vec2 uTexel;
uniform float uThreshold;
void main() {
  vec4 a = texture(uSource, vUv + uTexel * vec2(-0.5, -0.5));
  vec4 b = texture(uSource, vUv + uTexel * vec2(0.5, -0.5));
  vec4 c = texture(uSource, vUv + uTexel * vec2(-0.5, 0.5));
  vec4 d = texture(uSource, vUv + uTexel * vec2(0.5, 0.5));
  vec4 color = (a + b + c + d) * 0.25;
  float peak = max(color.r, max(color.g, color.b));
  float keep = peak > 0.0 ? max(peak - uThreshold, 0.0) / peak : 0.0;
  fragColor = color * keep;
}`,l=`#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uSource;
uniform vec2 uDirection;
void main() {
  vec4 color = texture(uSource, vUv) * 0.181862;
  color += (texture(uSource, vUv + uDirection * 1.423135) + texture(uSource, vUv - uDirection * 1.423135)) * 0.284316;
  color += (texture(uSource, vUv + uDirection * 3.326702) + texture(uSource, vUv - uDirection * 3.326702)) * 0.106598;
  color += (texture(uSource, vUv + uDirection * 5.242989) + texture(uSource, vUv - uDirection * 5.242989)) * 0.018156;
  fragColor = color;
}`,ee=`#version 300 es
precision highp float;
in vec2 vUv;
out vec4 fragColor;
uniform sampler2D uShade;
uniform sampler2D uBloom0;
uniform sampler2D uBloom1;
uniform sampler2D uBloom2;
uniform vec2 uShadeSize;
uniform vec3 uWeights;
uniform float uBloom;
uniform float uPresence;
uniform float uGrain;
uniform float uEdge;
uniform float uTime;
uniform float uTheme;
uniform vec3 uColor;

float hash(vec2 p) {
  vec3 p3 = fract(vec3(p.xyx) * 0.1031);
  p3 += dot(p3, p3.yzx + 33.33);
  return fract((p3.x + p3.y) * p3.z);
}
vec4 cubic(sampler2D tex, vec2 uv, vec2 size) {
  vec2 st = uv * size - 0.5;
  vec2 i = floor(st);
  vec2 f = st - i;
  vec2 f2 = f * f;
  vec2 f3 = f2 * f;
  vec2 w0 = (1.0 - 3.0 * f + 3.0 * f2 - f3) / 6.0;
  vec2 w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
  vec2 w2 = (1.0 + 3.0 * f + 3.0 * f2 - 3.0 * f3) / 6.0;
  vec2 w3 = f3 / 6.0;
  vec2 g0 = w0 + w1;
  vec2 g1 = w2 + w3;
  vec2 c0 = (i + 0.5 + w1 / g0 - 1.0) / size;
  vec2 c1 = (i + 0.5 + w3 / g1 + 1.0) / size;
  vec4 a = texture(tex, c0) * g0.x + texture(tex, vec2(c1.x, c0.y)) * g1.x;
  vec4 b = texture(tex, vec2(c0.x, c1.y)) * g0.x + texture(tex, c1) * g1.x;
  return a * g0.y + b * g1.y;
}
void main() {
  vec4 shade = cubic(uShade, vUv, uShadeSize);
  vec4 bloom = texture(uBloom0, vUv) * uWeights.x + texture(uBloom1, vUv) * uWeights.y + texture(uBloom2, vUv) * uWeights.z;
  vec2 edge = min(vUv, 1.0 - vUv);
  float vignette = mix(1.0 - uEdge, 1.0, clamp(min(edge.x, edge.y) * 2.0, 0.0, 1.0));
  float fade = uPresence * vignette;
  float grain = hash(gl_FragCoord.xy + fract(uTime * 7.13) * 91.7) - 0.5;
  if (uTheme > 0.5) {
    float coverage = 1.0 - exp(-(shade.a + bloom.a * uBloom * 0.6) * 0.95);
    coverage = clamp(coverage * fade * (1.0 + grain * uGrain * 2.0), 0.0, 1.0);
    vec3 pigment = shade.a > 0.0001 ? clamp(shade.rgb / shade.a, 0.0, 1.0) : uColor;
    fragColor = vec4(pow(pigment, vec3(1.0 / 2.2)) * coverage, coverage);
    return;
  }
  vec3 color = (shade.rgb + bloom.rgb * uBloom) * fade;
  color = pow(1.0 - exp(-color * 0.95), vec3(1.0 / 2.2));
  color += color * grain * uGrain * 2.0;
  color = clamp(color + (hash(gl_FragCoord.xy * 1.37) - 0.5) / 255.0, 0.0, 1.0);
  fragColor = vec4(color, max(color.r, max(color.g, color.b)));
}`,u=1900,d=(e,t,n)=>Math.min(n,Math.max(t,e)),f=e=>{let t=String(e||``).trim(),n=/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(t);if(n){let e=n[1].length===3?n[1].replace(/./g,e=>e+e):n[1];return[0,2,4].map(t=>parseInt(e.slice(t,t+2),16)/255)}let r=/^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)/i.exec(t);return r?[r[1],r[2],r[3]].map(e=>d(parseFloat(e)/255,0,1)):[.706,.592,.812]},p=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},m=(e,t,n)=>{let r=p(e,e.FRAGMENT_SHADER,n),i=t&&r?e.createProgram():null;return!t||!r||!i?(r&&e.deleteShader(r),null):(e.attachShader(i,t),e.attachShader(i,r),e.bindAttribLocation(i,0,`aPosition`),e.linkProgram(i),{program:i,fragment:r,uniforms:{}})},te=(e,t,n)=>{let r=!!e.getProgramParameter(n.program,e.LINK_STATUS);if(r){let t=e.getProgramParameter(n.program,e.ACTIVE_UNIFORMS);for(let r=0;r<t;r++){let t=e.getActiveUniform(n.program,r);t&&(n.uniforms[t.name]=e.getUniformLocation(n.program,t.name))}}else{let r=[t,n.fragment].filter(t=>!e.getShaderParameter(t,e.COMPILE_STATUS));r.length?r.forEach(t=>console.error(e.getShaderInfoLog(t))):console.error(e.getProgramInfoLog(n.program))}return r},h=({color:e=`#B497CF`,brightness:t=1,size:n=80,trailLength:h=50,inertia:g=.5,turbulence:_=.5,drift:v=.3,detail:y=1,grainIntensity:b=.05,bloomStrength:ne=.6,bloomRadius:re=1,bloomThreshold:ie=.025,edgeIntensity:x=0,clickPuff:S=!0,intro:C=!0,theme:w=`dark`,mixBlendMode:T,fadeDelayMs:E,fadeDurationMs:D,maxDevicePixelRatio:O=2,targetPixels:k,zIndex:A=10,className:j=``,style:M})=>{let ae=(0,r.useRef)(null),oe=(0,r.useRef)(null),N=(0,r.useRef)(null),se=(0,r.useRef)(0),[ce,le]=(0,r.useState)(0),[P]=(0,r.useState)(()=>typeof window<`u`&&(`ontouchstart`in window||navigator.maxTouchPoints>0)),F=w===`light`,I={color:f(e).map(e=>e**2.2),brightness:Math.max(0,t),size:Math.max(8,n),trail:d(h,1,200),inertia:d(g,0,.99),turbulence:d(_,0,2),drift:v,detail:d(y,0,1),grain:d(b,0,1),bloom:Math.max(0,ne),bloomRadius:d(re,0,3),threshold:Math.max(0,ie),edge:d(x,0,1),clickPuff:S,intro:C,theme:+!!F,fadeDelay:Math.max(0,E??(P?500:1e3)),fadeDuration:Math.max(1,D??(P?1e3:1500)),maxRatio:d(O,.25,3),budget:Math.max(5e4,k??(P?3e5:6e5))},L=(0,r.useRef)(I);L.current=I,(0,r.useEffect)(()=>{N.current?.()}),(0,r.useEffect)(()=>{window.clearTimeout(se.current);let e=ae.current,t=oe.current,n=e?.parentElement;if(!e||!t||!n)return;let r=n.style.position,i=getComputedStyle(n).position===`static`;i&&(n.style.position=`relative`);let f=window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,h=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`default`});if(!h||!h.getExtension(`EXT_color_buffer_float`)){i&&(n.style.position=r);return}let g=h.getExtension(`KHR_parallel_shader_compile`),_=p(h,h.VERTEX_SHADER,a),v=[m(h,_,o),m(h,_,s),m(h,_,c),m(h,_,l),m(h,_,ee)],[y,b,ne,re,ie]=v,x=!1,S=!1,C=()=>!g||v.every(e=>!e||h.getProgramParameter(e.program,g.COMPLETION_STATUS_KHR)),w=()=>{if(!h.isContextLost()){if(!x&&!C())requestAnimationFrame(w);else{for(let e of v)e&&(h.deleteShader(e.fragment),h.deleteProgram(e.program));h.deleteShader(_)}}};if(!_||!y||!b||!ne||!re||!ie){w(),i&&(n.style.position=r);return}let T={sim:y,shade:b,down:ne,blur:re,composite:ie},E=()=>{if(!C())return!1;for(let e of Object.values(T))te(h,_,e)||(S=!0);return x=!0,!0};if(g||E(),S){w(),i&&(n.style.position=r);return}let D=h.createVertexArray();h.bindVertexArray(D);let O=h.createBuffer();h.bindBuffer(h.ARRAY_BUFFER,O),h.bufferData(h.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),h.STATIC_DRAW),h.enableVertexAttribArray(0),h.vertexAttribPointer(0,2,h.FLOAT,!1,0,0),h.disable(h.BLEND),h.disable(h.DEPTH_TEST);let k=()=>{let e=h.createTexture();return h.bindTexture(h.TEXTURE_2D,e),h.texParameteri(h.TEXTURE_2D,h.TEXTURE_MIN_FILTER,h.LINEAR),h.texParameteri(h.TEXTURE_2D,h.TEXTURE_MAG_FILTER,h.LINEAR),h.texParameteri(h.TEXTURE_2D,h.TEXTURE_WRAP_S,h.CLAMP_TO_EDGE),h.texParameteri(h.TEXTURE_2D,h.TEXTURE_WRAP_T,h.CLAMP_TO_EDGE),{texture:e,framebuffer:h.createFramebuffer(),width:0,height:0}},A=(e,t,n)=>e.width===t&&e.height===n?!1:(e.width=t,e.height=n,h.bindTexture(h.TEXTURE_2D,e.texture),h.texImage2D(h.TEXTURE_2D,0,h.RGBA16F,t,n,0,h.RGBA,h.HALF_FLOAT,null),h.bindFramebuffer(h.FRAMEBUFFER,e.framebuffer),h.framebufferTexture2D(h.FRAMEBUFFER,h.COLOR_ATTACHMENT0,h.TEXTURE_2D,e.texture,0),h.clearColor(0,0,0,0),h.clear(h.COLOR_BUFFER_BIT),!0),j=[k(),k()],M=k(),P=[k(),k(),k()],F=[k(),k(),k()],I=(e,n)=>(h.bindFramebuffer(h.FRAMEBUFFER,e?e.framebuffer:null),h.viewport(0,0,e?e.width:t.width,e?e.height:t.height),h.useProgram(n.program),n.uniforms),R=(e,t)=>{h.activeTexture(h.TEXTURE0+e),h.bindTexture(h.TEXTURE_2D,t)},z={width:1,height:1,ratio:1,sim:.25,shade:1},B={x:0,y:0,vx:0,vy:0,px:0,py:0,ready:!1},V={x:0,y:0,inside:!1,moved:-1e9},ue={y:0},H=[],U=0,W=0,G=0,K=0,q=0,J=!0,Y=document.visibilityState!==`hidden`,de=!1,X=!0,fe=!1,Z=L.current.intro&&!f&&ce===0,pe=-1,me=()=>{let n=L.current,r=e.getBoundingClientRect(),i=Math.max(1,Math.round(r.width)),a=Math.max(1,Math.round(r.height)),o=Math.min(window.devicePixelRatio||1,n.maxRatio);z.width=i,z.height=a,z.ratio=o;let s=Math.max(1,Math.round(i*o)),c=Math.max(1,Math.round(a*o));(t.width!==s||t.height!==c)&&(t.width=s,t.height=c),z.shade=Math.min(1,Math.sqrt(n.budget/(i*a)));let l=Math.max(8,Math.round(i*z.shade)),ee=Math.max(8,Math.round(a*z.shade));A(M,l,ee);let u=Math.max(4,Math.round(l/2)),d=Math.max(4,Math.round(ee/2));for(let e=0;e<3;e++)A(P[e],u,d),A(F[e],u,d),u=Math.max(2,Math.round(u/2)),d=Math.max(2,Math.round(d/2));z.sim=Math.min(.35,220/Math.max(i,a));let f=Math.max(16,Math.round(i*z.sim)),p=Math.max(16,Math.round(a*z.sim));A(j[0],f,p),A(j[1],f,p),X=!0},he=(e,t)=>{let n=L.current,r=j[W],i=j[1-W],a=z.sim,o=n.size*a*.3,s=Math.exp(-e/(.12+n.trail*.022)),c=I(i,T.sim);R(0,r.texture),h.uniform1i(c.uState,0),h.uniform2f(c.uSize,i.width,i.height),h.uniform1f(c.uDt,e),h.uniform1f(c.uTime,q),h.uniform1f(c.uDecay,s),h.uniform1f(c.uDrag,Math.exp(-e*2.4)),h.uniform2f(c.uDrift,0,n.drift*110*a),h.uniform1f(c.uTurbulence,n.turbulence*70*a),h.uniform1f(c.uSwirl,1/Math.max(1,n.size*a*2.2)),h.uniform2f(c.uFrom,B.px*a,(z.height-B.py)*a),h.uniform2f(c.uTo,B.x*a,(z.height-B.y)*a),h.uniform1f(c.uRadius,o),h.uniform1f(c.uTrail,t?.42*U:0),h.uniform1f(c.uIdle,t?.22*U:0),h.uniform2f(c.uVelocity,B.vx*a*.5,-B.vy*a*.5);let l=H.shift();l?h.uniform4f(c.uPuff,l.x*a,(z.height-l.y)*a,o*1.4,.9):h.uniform4f(c.uPuff,0,0,1,0),h.drawArrays(h.TRIANGLES,0,3),W=1-W},ge=()=>{let e=L.current,t=I(M,T.shade);R(0,j[W].texture),h.uniform1i(t.uState,0),h.uniform2f(t.uSimSize,j[W].width,j[W].height),h.uniform2f(t.uView,z.width,z.height),h.uniform2f(t.uHead,B.x,z.height-B.y),h.uniform1f(t.uHeadSize,e.size*.38),h.uniform1f(t.uHeadAmount,B.ready?.8*U:0),h.uniform1f(t.uTime,q),h.uniform3fv(t.uColor,e.color),h.uniform1f(t.uDetail,e.detail),h.uniform1f(t.uNoiseScale,2.4/Math.max(20,e.size*2.6)),h.uniform2f(t.uFlow,0,ue.y),h.uniform1f(t.uBrightness,e.brightness),h.uniform1f(t.uTheme,e.theme),h.drawArrays(h.TRIANGLES,0,3);let n=M;for(let r=0;r<3;r++)t=I(P[r],T.down),R(0,n.texture),h.uniform1i(t.uSource,0),h.uniform2f(t.uTexel,1/n.width,1/n.height),h.uniform1f(t.uThreshold,r===0?e.threshold:0),h.drawArrays(h.TRIANGLES,0,3),t=I(F[r],T.blur),R(0,P[r].texture),h.uniform1i(t.uSource,0),h.uniform2f(t.uDirection,1/P[r].width,0),h.drawArrays(h.TRIANGLES,0,3),t=I(P[r],T.blur),R(0,F[r].texture),h.uniform1i(t.uSource,0),h.uniform2f(t.uDirection,0,1/F[r].height),h.drawArrays(h.TRIANGLES,0,3),n=P[r];t=I(null,T.composite),R(0,M.texture),R(1,P[0].texture),R(2,P[1].texture),R(3,P[2].texture),h.uniform1i(t.uShade,0),h.uniform1i(t.uBloom0,1),h.uniform1i(t.uBloom1,2),h.uniform1i(t.uBloom2,3),h.uniform2f(t.uShadeSize,M.width,M.height);let r=e.bloomRadius;h.uniform3f(t.uWeights,1,.6+.4*r,.25+.75*Math.min(1,r*r*.5)),h.uniform1f(t.uBloom,e.bloom),h.uniform1f(t.uPresence,U),h.uniform1f(t.uGrain,e.grain),h.uniform1f(t.uEdge,e.edge),h.uniform1f(t.uTime,q),h.uniform1f(t.uTheme,e.theme),h.uniform3fv(t.uColor,e.color),h.drawArrays(h.TRIANGLES,0,3)},_e=()=>{K=performance.now(),V.moved>-1e9&&(V.moved=K),B.ready&&V.inside&&(B.x=B.px=V.x,B.y=B.py=V.y,B.vx=B.vy=0)},Q=e=>{if(G=0,de)return;if(!x){if(h.isContextLost())return;if(!E()){_e(),J&&Y&&(G=requestAnimationFrame(Q));return}if(S){De();return}}let n=d((e-K)/1e3||0,0,.05);K=Math.max(K,e),q+=n;let r=L.current;if(X&&me(),X=!1,Z){pe<0&&(pe=e+280);let t=(e-pe)/u;if(t>=0){let n=t<1?t*t*(3-2*t):1,r=z.width*(.16+.44*n+.05*Math.sin(n*Math.PI)),i=z.height*(.7-.24*n-.1*Math.sin(n*Math.PI*2));B.ready||(B.x=B.px=r,B.y=B.py=i,B.vx=B.vy=0,B.ready=!0),V.x=r,V.y=i,V.inside=!0,V.moved=e,t>=1&&(Z=!1)}}let i=e-V.moved,a=B.ready?i<r.fadeDelay?1:Math.max(0,1-(i-r.fadeDelay)/r.fadeDuration):0;if(U+=(a-U)*(1-Math.exp(-n/(a>U?.12:.08))),Math.abs(a-U)<.002&&(U=a),B.px=B.x,B.py=B.y,B.ready){if(V.inside){let e=520*(1-r.inertia)**2+26,t=2*Math.sqrt(e)*.92,i=Math.max(1,Math.ceil(n/(1/240))),a=n/i;for(let n=0;n<i;n++)B.vx+=(e*(V.x-B.x)-t*B.vx)*a,B.vy+=(e*(V.y-B.y)-t*B.vy)*a,B.x+=B.vx*a,B.y+=B.vy*a}else{let e=r.inertia**(n*60);B.vx*=e,B.vy*=e,B.x+=B.vx*n,B.y+=B.vy*n}}if(ue.y-=r.drift*110*n,he(n,U>.01),ge(),!(Z||a>0||U>.001||H.length>0)){for(let e of j)h.bindFramebuffer(h.FRAMEBUFFER,e.framebuffer),h.clearColor(0,0,0,0),h.clear(h.COLOR_BUFFER_BIT);h.bindFramebuffer(h.FRAMEBUFFER,null),h.viewport(0,0,t.width,t.height),h.clearColor(0,0,0,0),h.clear(h.COLOR_BUFFER_BIT)}else J&&Y&&(G=requestAnimationFrame(Q))},$=()=>{!G&&!de&&J&&Y&&(K=performance.now(),G=requestAnimationFrame(Q))};N.current=$;let ve=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;return{x:r,y:i,inside:r>=0&&i>=0&&r<=n.width&&i<=n.height}},ye=e=>{let t=ve(e);t.inside&&(Z=!1),t.inside?(!V.inside&&!B.ready?(B.x=B.px=t.x,B.y=B.py=t.y,B.vx=B.vy=0,B.ready=!0):!V.inside&&U<.05&&(B.x=B.px=t.x,B.y=B.py=t.y,B.vx=B.vy=0),V.x=t.x,V.y=t.y,V.inside=!0,V.moved=performance.now(),$()):V.inside&&xe()},be=e=>{let t=ve(e);t.inside&&(ye(e),L.current.clickPuff&&(H.push({x:t.x,y:t.y}),$()))},xe=()=>{let e=performance.now();V.inside&&e-V.moved<L.current.fadeDelay&&(V.moved=e),V.inside=!1,$()};window.addEventListener(`pointermove`,ye,{passive:!0}),window.addEventListener(`pointerdown`,be,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,xe);let Se=e=>{e.preventDefault(),de=!0,cancelAnimationFrame(G),G=0},Ce=()=>le(e=>e+1);t.addEventListener(`webglcontextlost`,Se),t.addEventListener(`webglcontextrestored`,Ce);let we=new ResizeObserver(()=>{X=!0,$()});we.observe(e);let Te=new IntersectionObserver(e=>{J=e.some(e=>e.isIntersecting),$()});Te.observe(e);let Ee=()=>{Y=document.visibilityState!==`hidden`,$()};document.addEventListener(`visibilitychange`,Ee);let De=()=>{if(!fe){if(fe=!0,cancelAnimationFrame(G),N.current=null,we.disconnect(),Te.disconnect(),window.removeEventListener(`pointermove`,ye),window.removeEventListener(`pointerdown`,be),document.documentElement.removeEventListener(`pointerleave`,xe),document.removeEventListener(`visibilitychange`,Ee),t.removeEventListener(`webglcontextlost`,Se),t.removeEventListener(`webglcontextrestored`,Ce),!h.isContextLost()){for(let e of[...j,M,...P,...F])h.deleteFramebuffer(e.framebuffer),h.deleteTexture(e.texture);h.deleteBuffer(O),h.deleteVertexArray(D),w()}i&&(n.style.position=r)}};return me(),Z&&$(),()=>{De(),se.current=window.setTimeout(()=>{!t.isConnected&&!h.isContextLost()&&h.getExtension(`WEBGL_lose_context`)?.loseContext()},0)}},[ce]);let R=T??(F?`normal`:`screen`);return(0,i.jsx)(`div`,{ref:ae,className:`pointer-events-none absolute inset-0 overflow-hidden ${j}`.trim(),style:{zIndex:A,...M},children:(0,i.jsx)(`canvas`,{ref:oe,className:`absolute inset-0 block h-full w-full`,style:{mixBlendMode:R},"aria-hidden":`true`})})};export{h as default};