import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,o=`
uniform vec2 uResolution;
uniform vec2 uCenter;
uniform float uViewHeight;
uniform float uFocal;
uniform float uDistance;
uniform float uTilt;
`,s=`#version 300 es
precision highp float;
${o}
uniform float uMode;
uniform float uSweep;
uniform float uSwept;
uniform float uDirection;
uniform float uCycle;
uniform float uTrail;
uniform float uRings;
uniform float uSpokes;
uniform float uTicks;
uniform float uGrid;
uniform float uLine;
uniform float uClutter;
uniform float uTime;
uniform vec3 uAccent;
uniform vec3 uHeat;
uniform float uIntro;
uniform float uRange;
uniform float uPixel;
out vec4 outColor;

const float TAU = 6.28318531;

float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  float a = hash(i);
  float b = hash(i + vec2(1.0, 0.0));
  float c = hash(i + vec2(0.0, 1.0));
  float d = hash(i + vec2(1.0, 1.0));
  return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float stroke(float distance, float width) {
  float w = max(width, 1.0) * 0.5;
  return clamp(w + 0.5 - distance, 0.0, 1.0) * min(width, 1.0);
}

void main() {
  vec2 s = (gl_FragCoord.xy - uCenter) / uViewHeight;
  float ct = cos(uTilt);
  float st = sin(uTilt);
  vec3 forward = vec3(0.0, st, -ct);
  vec3 up = vec3(0.0, ct, st);
  vec3 dir = forward * uFocal + vec3(s.x, 0.0, 0.0) + up * s.y;
  vec3 eye = vec3(0.0, -uDistance * st, uDistance * ct);
  float hit = -eye.z / min(dir.z, -0.00001);
  vec2 p = eye.xy + dir.xy * hit;
  float r = length(p);
  vec2 dpdx = dFdx(p);
  vec2 dpdy = dFdy(p);
  if (dir.z > -0.0001 || r > 1.3) {
    outColor = vec4(0.0);
    return;
  }
  vec2 radial = p / max(r, 0.00001);
  vec2 tangent = vec2(radial.y, -radial.x);
  float pxR = max(length(vec2(dot(radial, dpdx), dot(radial, dpdy))), 0.000001);
  float pxT = max(length(vec2(dot(tangent, dpdx), dot(tangent, dpdy))), 0.000001);
  float bearing = atan(p.x, p.y);
  float turn = fract(bearing / TAU + 1.0);
  float inside = 1.0 - smoothstep(1.0 - pxR, 1.0 + pxR, r);

  float ringCoord = r * uRings;
  float ringIndex = clamp(floor(ringCoord + 0.5), 1.0, max(uRings - 1.0, 1.0));
  float rings = stroke(abs(ringCoord - ringIndex) / uRings / pxR, uLine) * step(ringIndex, uRings - 0.5);
  float arc = clamp(uIntro * (uRings + 3.0) - ringIndex, 0.0, 1.0) * 1.02;
  rings *= 1.0 - smoothstep(arc - 0.01, arc, turn);
  float outerArc = clamp(uIntro * (uRings + 3.0) - uRings, 0.0, 1.0) * 1.02;
  float outer = stroke(abs(r - 1.0) / pxR, uLine * 1.15) * (1.0 - smoothstep(outerArc - 0.01, outerArc, turn));

  float tickCoord = turn * 180.0;
  float tickIndex = floor(tickCoord + 0.5);
  float major = 1.0 - step(0.5, mod(tickIndex, 15.0));
  float middle = 1.0 - step(0.5, mod(tickIndex, 5.0));
  float tickLength = mix(mix(0.016, 0.03, middle), 0.05, major);
  float tickRadial = clamp((r - 1.0) / pxR + 0.5, 0.0, 1.0) * clamp((1.0 + tickLength - r) / pxR + 0.5, 0.0, 1.0);
  float spacing = TAU / 180.0 * r / pxT;
  float ticks = stroke(abs(tickCoord - tickIndex) / 180.0 * TAU * r / pxT, uLine) * tickRadial;
  ticks *= mix(mix(0.42 * smoothstep(2.5, 5.0, spacing), 0.7, middle), 1.0, major) * uTicks;
  ticks *= smoothstep(0.55, 0.9, uIntro);

  float spokeTotal = max(uSpokes, 1.0);
  float spokeCoord = turn * spokeTotal;
  float spokeIndex = floor(spokeCoord + 0.5);
  float spokes = stroke(abs(spokeCoord - spokeIndex) / spokeTotal * TAU * r / pxT, uLine) * smoothstep(0.05, 0.16, r);
  spokes *= inside * step(0.5, uSpokes);
  float cardinalCoord = turn * 4.0;
  float cardinal = stroke(abs(cardinalCoord - floor(cardinalCoord + 0.5)) / 4.0 * TAU * r / pxT, uLine) * smoothstep(0.02, 0.08, r) * inside;
  float hub = stroke(abs(r - 0.022) / pxR, uLine);
  float spokesIn = smoothstep(0.35, 0.8, uIntro);
  float axisDistance = abs(cardinalCoord - floor(cardinalCoord + 0.5)) / 4.0 * TAU * r / pxT;
  float rangeCoord = r * uRings * 5.0;
  float rangeMark = stroke(abs(rangeCoord - floor(rangeCoord + 0.5)) / (uRings * 5.0) / pxR, uLine);
  rangeMark *= 1.0 - smoothstep(3.0 * uPixel - 0.5, 3.0 * uPixel + 0.5, axisDistance);
  rangeMark *= smoothstep(0.06, 0.12, r) * inside;
  float bezel = stroke(abs(r - 1.065) / pxR, uLine) * uTicks * smoothstep(0.6, 0.95, uIntro);

  float grid = rings * 0.12 + outer * 0.24 + ticks * 0.22 + bezel * 0.08;
  grid += (spokes * 0.05 + cardinal * 0.08 + hub * 0.22 + rangeMark * 0.16) * spokesIn;
  grid *= uGrid;

  float behind;
  float edge;
  float trail;
  float lastPass;
  if (uMode < 0.5) {
    float ahead = fract((bearing - uSweep) / TAU + 0.5) - 0.5;
    behind = fract(uDirection * (uSweep - bearing) / TAU) * TAU;
    edge = stroke(abs(ahead) * TAU * r / pxT, uLine * 1.4) * smoothstep(0.0, 0.04, r) * inside;
    trail = exp(-behind / uTrail) * (1.0 - smoothstep(uSwept - 0.15, uSwept, behind));
    lastPass = floor(uCycle - behind / TAU);
  } else {
    behind = uSweep - r;
    edge = stroke(abs(behind) / pxR, uLine * 1.4) * inside;
    trail = behind >= 0.0 ? exp(-behind / uTrail) : 0.0;
    lastPass = behind >= 0.0 ? uCycle : uCycle - 1.0;
  }
  float sweepIn = smoothstep(0.45, 1.0, uIntro);
  trail *= inside * sweepIn;
  edge *= sweepIn;
  float glowTrail = pow(trail, 0.45);

  float returns = 0.0;
  if (uClutter > 0.0 && trail > 0.004) {
    float radialBin = floor(r * 120.0);
    float count = max(8.0, floor(radialBin * 5.0));
    float angularBin = floor(turn * count);
    vec2 drift = vec2(lastPass * 0.173, lastPass * 0.291);
    float weather = noise(p * 3.2 + drift) * 0.65 + noise(p * 7.1 - drift) * 0.35;
    float cluster = smoothstep(0.5, 0.78, weather);
    float density = uClutter * (0.02 + 0.35 * cluster) * (1.0 - smoothstep(0.55, 1.0, r));
    vec2 binSeed = vec2(radialBin, angularBin) + lastPass * 17.13;
    float speck = step(1.0 - density, hash(binSeed));
    vec2 inBin = vec2(fract(r * 120.0), fract(turn * count)) - 0.5;
    float shape = 1.0 - smoothstep(0.18, 0.5, length(inBin));
    speck *= shape * (0.45 + 0.55 * hash(binSeed + 7.7));
    returns = (speck * 1.1 + cluster * 0.16 * uClutter) * trail;
  }

  float heat = uHeat.z * exp(-dot(p - uHeat.xy, p - uHeat.xy) / 0.035);
  float lit = clamp(glowTrail * 0.9 + heat * 0.55, 0.0, 1.0);
  vec3 lineColor = mix(vec3(1.0), uAccent, lit);
  vec3 light = lineColor * grid * (1.0 + glowTrail * 3.0 + heat * 2.4);
  float fill = trail * 0.11 * (0.35 + 0.65 * smoothstep(0.0, 0.6, r));
  light += uAccent * (fill + returns * 0.55);
  light += mix(uAccent, vec3(1.0), 0.3) * edge * 1.3;
  outColor = vec4(light * uRange, 1.0);
}`,c=`#version 300 es
in vec2 aCorner;
in vec4 aSprite;
in vec4 aStyle;
${o}
out vec2 vLocal;
out vec4 vStyle;
out float vKind;
void main() {
  float ct = cos(uTilt);
  float st = sin(uTilt);
  float c = cos(aStyle.w);
  float s = sin(aStyle.w);
  vec2 local = aCorner * 1.25;
  vec2 offset = vec2(c * local.x - s * local.y, s * local.x + c * local.y) * aSprite.z;
  vec3 world = vec3(aSprite.xy + offset, 0.0);
  vec3 eye = vec3(0.0, -uDistance * st, uDistance * ct);
  vec3 rel = world - eye;
  float xc = rel.x;
  float yc = dot(rel, vec3(0.0, ct, st));
  float zc = max(dot(rel, vec3(0.0, st, -ct)), 0.0001);
  vec2 center = uCenter / uResolution * 2.0 - 1.0;
  gl_Position = vec4(center * zc + 2.0 * uFocal * uViewHeight * vec2(xc, yc) / uResolution, 0.0, zc);
  vLocal = local;
  vStyle = aStyle;
  vKind = aSprite.w;
}`,l=`#version 300 es
precision highp float;
in vec2 vLocal;
in vec4 vStyle;
in float vKind;
uniform vec3 uAccent;
uniform float uRange;
out vec4 outColor;
void main() {
  float shape;
  vec3 tint;
  if (vKind < 0.5) {
    float d = length(vLocal * vec2(0.62, 1.0));
    float aa = max(fwidth(d), 0.0001);
    shape = clamp((1.0 - d) / aa + 0.5, 0.0, 1.0);
    shape *= 0.5 + 0.5 * exp(-d * d * 2.5);
    tint = mix(uAccent, vec3(1.0), vStyle.y * 0.45 * exp(-d * d * 5.0));
  } else {
    float d = length(vLocal);
    float aa = max(fwidth(d), 0.0001);
    shape = clamp(1.0 - abs(d - 1.0) / (aa * 0.75), 0.0, 1.0);
    tint = mix(uAccent, vec3(1.0), 0.2);
  }
  outColor = vec4(tint * shape * vStyle.x * uRange, 1.0);
}`,u=`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uTexel;
uniform vec2 uTarget;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uTarget;
  vec4 sum = texture(uSource, uv) * 4.0;
  sum += texture(uSource, uv - uTexel);
  sum += texture(uSource, uv + uTexel);
  sum += texture(uSource, uv + vec2(uTexel.x, -uTexel.y));
  sum += texture(uSource, uv - vec2(uTexel.x, -uTexel.y));
  outColor = sum / 8.0;
}`,d=`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform sampler2D uBase;
uniform vec2 uTexel;
uniform vec2 uTarget;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uTarget;
  vec2 h = uTexel * 0.5;
  vec4 sum = texture(uSource, uv + vec2(-h.x * 2.0, 0.0));
  sum += texture(uSource, uv + vec2(h.x * 2.0, 0.0));
  sum += texture(uSource, uv + vec2(0.0, -h.y * 2.0));
  sum += texture(uSource, uv + vec2(0.0, h.y * 2.0));
  sum += texture(uSource, uv + vec2(-h.x, h.y)) * 2.0;
  sum += texture(uSource, uv + h) * 2.0;
  sum += texture(uSource, uv + vec2(h.x, -h.y)) * 2.0;
  sum += texture(uSource, uv - h) * 2.0;
  outColor = sum / 12.0 + texture(uBase, uv);
}`,f=`#version 300 es
precision highp float;
uniform sampler2D uScene;
uniform sampler2D uBloom;
uniform vec2 uResolution;
uniform float uExposure;
uniform float uGlow;
uniform float uGrain;
uniform float uFade;
uniform float uOpacity;
uniform float uTime;
uniform float uLightMode;
uniform vec4 uBackground;
out vec4 outColor;

float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float smootherstep(float edge, float x) {
  float t = clamp(x / max(edge, 0.0001), 0.0, 1.0);
  return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
}

void main() {
  vec2 uv = gl_FragCoord.xy / uResolution;
  vec3 hdr = texelFetch(uScene, ivec2(gl_FragCoord.xy), 0).rgb * uExposure;
  vec3 bloom = texture(uBloom, uv).rgb * uExposure * uGlow * 0.5;
  float edge = uFade * 0.5;
  float mask = smootherstep(edge, uv.x) * smootherstep(edge, 1.0 - uv.x) * smootherstep(edge, uv.y) * smootherstep(edge, 1.0 - uv.y);
  mask *= uOpacity;
  float grain = (hash(gl_FragCoord.xy + fract(uTime * 7.31) * 113.0) - 0.5) * uGrain;
  vec4 color;
  if (uLightMode > 0.5) {
    float bloomPeak = max(bloom.r, max(bloom.g, bloom.b));
    float bloomLow = min(bloom.r, min(bloom.g, bloom.b));
    vec3 total = hdr + bloom * 0.3 * (bloomPeak - bloomLow) / max(bloomPeak, 0.0001);
    float peak = max(total.r, max(total.g, total.b));
    vec3 hue = total / max(peak, 0.0001);
    float tone = dot(hue, vec3(0.2126, 0.7152, 0.0722));
    float depth = mix(0.36, 0.09, smoothstep(0.06, 0.7, peak));
    vec3 ink = pow(clamp(hue * min(1.0, depth / max(tone, 0.001)), 0.0, 1.0), vec3(1.0 / 2.2));
    float alpha = clamp((1.0 - exp(-peak * 2.6)) * (1.0 + grain), 0.0, 1.0) * mask;
    color = vec4(ink * alpha, alpha);
  } else {
    vec3 mapped = 1.0 - exp(-(hdr + bloom));
    float level = max(mapped.r, max(mapped.g, mapped.b));
    mapped = clamp(mapped + grain * level, 0.0, 1.0) * mask;
    color = vec4(mapped, max(mapped.r, max(mapped.g, mapped.b)));
  }
  vec4 back = vec4(uBackground.rgb * uBackground.a, uBackground.a);
  outColor = color + back * (1.0 - color.a);
}`,p=Math.PI*2,m=16,h=4,ee=2,te=2.2,ne=2560,g=5,_=(e,t,n)=>Math.min(n,Math.max(t,e)),re=e=>{let t=e>>>0;return()=>{t=t+0x6d2b79f5>>>0;let e=t;return e=Math.imul(e^e>>>15,e|1),e^=e+Math.imul(e^e>>>7,e|61),((e^e>>>14)>>>0)/4294967296}},v=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},y=(e,t,n,r)=>{let i=v(e,e.VERTEX_SHADER,t),a=v(e,e.FRAGMENT_SHADER,n),o=e.createProgram();if(!i||!a||!o)return null;if(e.attachShader(o,i),e.attachShader(o,a),r.forEach((t,n)=>e.bindAttribLocation(o,n,t)),e.linkProgram(o),e.deleteShader(i),e.deleteShader(a),!e.getProgramParameter(o,e.LINK_STATUS))return e.deleteProgram(o),null;let s={},c=e.getProgramParameter(o,e.ACTIVE_UNIFORMS);for(let t=0;t<c;t++){let n=e.getActiveUniform(o,t);n&&(s[n.name]=e.getUniformLocation(o,n.name))}return{program:o,uniforms:s}},b=(e,t)=>{let n=e()*p,r=t?.94:.2+e()*.68,i=t?n+Math.PI+(e()-.5)*1.6:e()*p;return{x:Math.sin(n)*r,y:Math.cos(n)*r,heading:i,velocity:.012+e()*.03,turn:(e()-.5)*.18}};function x({color:e=`#3ef09a`,backgroundColor:t=`transparent`,mode:n=`sweep`,speed:o=1,trail:v=.35,scale:x=.9,ringCount:S=6,spokeCount:C=12,ticks:w=!0,targets:T=6,clutter:E=.35,glow:D=1,brightness:O=1,gridOpacity:k=1,lineWidth:A=1,tilt:j=0,centerX:M=.5,centerY:N=.5,mouseInteraction:P=!0,intro:F=!0,grain:I=.03,fade:L=0,opacity:R=1,lightMode:z=!1,paused:B=!1,dpr:V,className:H=``,...U}){let W=(0,r.useRef)(null),G=(0,r.useRef)(null),K=(0,r.useRef)(null),q={color:String(e),backgroundColor:String(t),mode:n===`pulse`?`pulse`:`sweep`,speed:o,trail:_(v,.02,1),scale:Math.max(.05,x),ringCount:Math.round(_(S,1,24)),spokeCount:Math.round(_(C,0,72)),ticks:w,targets:Math.round(_(T,0,m)),clutter:_(E,0,1),glow:Math.max(0,D),brightness:Math.max(0,O),gridOpacity:_(k,0,2),lineWidth:_(A,.25,4),tilt:_(j,0,80)*Math.PI/180,centerX:M,centerY:N,mouseInteraction:P,intro:F,grain:Math.max(0,I),fade:_(L,0,1),opacity:_(R,0,1),lightMode:z,paused:B,dpr:V},J=(0,r.useRef)(q);return J.current=q,(0,r.useEffect)(()=>{let e=W.current,t=G.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1});if(!e||!t||!n)return;let r=!!n.getExtension(`EXT_color_buffer_float`),i=r?1:.25,o={scene:y(n,a,s,[`aPosition`]),sprite:y(n,c,l,[`aCorner`,`aSprite`,`aStyle`]),down:y(n,a,u,[`aPosition`]),up:y(n,a,d,[`aPosition`]),composite:y(n,a,f,[`aPosition`])};if(Object.values(o).some(e=>!e))return;let v=n.createBuffer(),x=n.createVertexArray();n.bindVertexArray(x),n.bindBuffer(n.ARRAY_BUFFER,v),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let S=n.createBuffer(),C=n.createBuffer(),w=n.createVertexArray();n.bindVertexArray(w),n.bindBuffer(n.ARRAY_BUFFER,S),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0),n.bindBuffer(n.ARRAY_BUFFER,C);for(let e=1;e<=2;e++)n.enableVertexAttribArray(e),n.vertexAttribPointer(e,4,n.FLOAT,!1,32,(e-1)*16),n.vertexAttribDivisor(e,1);n.bindVertexArray(null);let T=()=>({texture:n.createTexture(),framebuffer:n.createFramebuffer(),width:0,height:0}),E=(e,t,i)=>{(e.width!==t||e.height!==i)&&(e.width=t,e.height=i,n.bindTexture(n.TEXTURE_2D,e.texture),r?n.texImage2D(n.TEXTURE_2D,0,n.RGBA16F,t,i,0,n.RGBA,n.HALF_FLOAT,null):n.texImage2D(n.TEXTURE_2D,0,n.RGBA,t,i,0,n.RGBA,n.UNSIGNED_BYTE,null),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.bindFramebuffer(n.FRAMEBUFFER,e.framebuffer),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,e.texture,0))},D=T(),O=Array.from({length:6},T),k=Array.from({length:g},T),A=document.createElement(`canvas`).getContext(`2d`,{willReadFrequently:!0}),j=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,M=new Map,N=e=>{let t=M.get(e);if(t)return t;let n=[1,1,1,1];if(A){A.clearRect(0,0,1,1),A.fillStyle=`rgba(0, 0, 0, 0)`,A.fillStyle=e,A.fillRect(0,0,1,1);let[t,r,i,a]=A.getImageData(0,0,1,1).data;n=a?[t/a,r/a,i/a,a/255]:[0,0,0,0]}return M.set(e,n),n},P=e=>N(e).slice(0,3).map(e=>e**2.2),F=re(7919),I=Array.from({length:m},()=>({...b(F,!1),echoes:[]})),L={x:0,y:0,inside:!1,echoes:[]},R={x:0,y:0,inside:!1},z={width:1,height:1,ratio:1},B={time:0,sweep:0,swept:0,cycle:0,intro:J.current.intro&&!j?0:1,heat:0,heatVelocity:0,heatX:0,heatY:0},V=new Float32Array(1280),H=0,U=0,q=!0,ie=e=>e.scale*Math.min(z.width,z.height)/z.height,ae=e=>({distance:4/ie(e),focal:ee,tilt:e.tilt}),oe=(e,t,n)=>{let{distance:r,focal:i,tilt:a}=ae(e),o=(t-e.centerX*z.width)/z.height,s=(e.centerY*z.height-n)/z.height,c=Math.cos(a),l=Math.sin(a),u=o,d=i*l+s*c,f=-i*c+s*l;if(f>-1e-4)return null;let p=-r*l,m=-(r*c)/f;return[u*m,p+d*m]},se=e=>e.mode===`pulse`?3.2:6,ce=(e,t)=>{let n=t*Math.abs(e.speed),r=e.mode===`pulse`,i=r?1.15:p,a=n/se(e)*i,o=e.speed<0&&!r?-1:1,s=B.sweep;B.swept+=a;let c=e=>{e.echoes.unshift({x:e.x,y:e.y,time:B.time}),e.echoes.length>h&&(e.echoes.length=h)},l=(e,t)=>{if(r){let n=Math.hypot(e,t),r=s,o=s+a;return n>r&&n<=o||o>i&&n<=o-i}let n=(o*(Math.atan2(e,t)-s)%p+p)%p;return n>0&&n<=a};for(let t=0;t<e.targets;t++){let e=I[t];e.heading+=e.turn*n,e.x+=Math.sin(e.heading)*e.velocity*n,e.y+=Math.cos(e.heading)*e.velocity*n,Math.hypot(e.x,e.y)>.96&&Object.assign(e,b(F,!0)),l(e.x,e.y)&&c(e)}for(L.inside&&l(L.x,L.y)&&c(L),B.sweep+=o*a;B.sweep>=i;)B.sweep-=i,B.cycle+=1;for(;B.sweep<0;)B.sweep+=i,B.cycle+=1},le=e=>{let t=2/(ie(e)*z.height),n=se(e)/Math.max(Math.abs(e.speed),.05)*1.1,r=0,i=(e,t,n,i,a,o,s)=>{r*8+8>V.length||(V.set([e,t,n,i,a,o,0,s],r*8),r++)},a=(e,r)=>{e.echoes.forEach((e,a)=>{let o=B.time-e.time,s=Math.exp(-o/n)*(a===0?1:.8);if(s<.01)return;let c=-Math.atan2(e.x,e.y);if(i(e.x,e.y,t*(a===0?3.4:2.4),0,s*r*2.2,a===0?1:.3,c),a===0&&o<1.4){let n=o/1.4,a=1-(1-n)**3;i(e.x,e.y,t*(4+26*a),1,(1-n)*(1-n)*r*1.4,0,0)}})};for(let t=0;t<e.targets;t++)a(I[t],1);return a(L,1.3),r},Y=(e,t,r,i)=>{n.bindFramebuffer(n.FRAMEBUFFER,t?t.framebuffer:null),n.viewport(0,0,r,i),n.useProgram(e.program),n.drawArrays(n.TRIANGLES,0,3)},X=(e,t,r,i)=>{n.activeTexture(n.TEXTURE0+r),n.bindTexture(n.TEXTURE_2D,i),n.uniform1i(e.uniforms[t],r)},ue=(e,r)=>{let i=e.uniforms,{distance:a,focal:o,tilt:s}=ae(r);n.uniform2f(i.uResolution,t.width,t.height),n.uniform2f(i.uCenter,r.centerX*t.width,(1-r.centerY)*t.height),n.uniform1f(i.uViewHeight,t.height),n.uniform1f(i.uFocal,o),n.uniform1f(i.uDistance,a),n.uniform1f(i.uTilt,s)},Z=()=>{let e=J.current,a=P(e.color),s=B.intro;E(D,t.width,t.height);let c=o.scene,l=c.uniforms;n.useProgram(c.program),ue(c,e),n.uniform1f(l.uMode,+(e.mode===`pulse`)),n.uniform1f(l.uSweep,B.sweep),n.uniform1f(l.uSwept,Math.min(B.swept,p+1)),n.uniform1f(l.uDirection,e.speed<0&&e.mode!==`pulse`?-1:1),n.uniform1f(l.uCycle,B.cycle),n.uniform1f(l.uTrail,e.mode===`pulse`?e.trail*.22:e.trail*p*.5),n.uniform1f(l.uRings,e.ringCount),n.uniform1f(l.uSpokes,e.spokeCount),n.uniform1f(l.uTicks,+!!e.ticks),n.uniform1f(l.uGrid,e.gridOpacity),n.uniform1f(l.uLine,e.lineWidth*z.ratio),n.uniform1f(l.uClutter,e.clutter*(e.lightMode?.6:1)),n.uniform1f(l.uTime,B.time),n.uniform3fv(l.uAccent,a),n.uniform3f(l.uHeat,B.heatX,B.heatY,B.heat),n.uniform1f(l.uIntro,s),n.uniform1f(l.uRange,i),n.uniform1f(l.uPixel,z.ratio),n.bindVertexArray(x),Y(c,D,t.width,t.height);let u=le(e);if(u>0){let t=o.sprite;n.useProgram(t.program),ue(t,e),n.uniform3fv(t.uniforms.uAccent,a),n.uniform1f(t.uniforms.uRange,i*Math.min(1,s*2)),n.enable(n.BLEND),n.blendFunc(n.ONE,n.ONE),n.bindVertexArray(w),n.bindBuffer(n.ARRAY_BUFFER,C),n.bufferData(n.ARRAY_BUFFER,V.subarray(0,u*8),n.DYNAMIC_DRAW),n.drawArraysInstanced(n.TRIANGLE_STRIP,0,4,u),n.disable(n.BLEND)}n.bindVertexArray(x);let d=D;for(let e=0;r&&e<=g;e++){let t=O[e],r=e===0?Math.round(z.width/2):d.width>>1,i=e===0?Math.round(z.height/2):d.height>>1;E(t,Math.max(1,r),Math.max(1,i)),n.useProgram(o.down.program),n.uniform2f(o.down.uniforms.uTexel,1/d.width,1/d.height),n.uniform2f(o.down.uniforms.uTarget,t.width,t.height),X(o.down,`uSource`,0,d.texture),Y(o.down,t,t.width,t.height),d=t}for(let e=4;r&&e>=0;e--){let t=e===4?O[g]:k[e+1],r=k[e];E(r,O[e].width,O[e].height),n.useProgram(o.up.program),n.uniform2f(o.up.uniforms.uTexel,1/t.width,1/t.height),n.uniform2f(o.up.uniforms.uTarget,r.width,r.height),X(o.up,`uSource`,0,t.texture),X(o.up,`uBase`,1,O[e].texture),Y(o.up,r,r.width,r.height)}let f=o.composite,m=f.uniforms;n.useProgram(f.program),n.uniform2f(m.uResolution,t.width,t.height),n.uniform1f(m.uExposure,1.5*e.brightness/i),n.uniform1f(m.uGlow,r?e.glow:0),n.uniform1f(m.uGrain,e.grain),n.uniform1f(m.uFade,e.fade),n.uniform1f(m.uOpacity,e.opacity),n.uniform1f(m.uTime,B.time%1e3),n.uniform1f(m.uLightMode,+!!e.lightMode);let h=N(e.backgroundColor);n.uniform4f(m.uBackground,h[0],h[1],h[2],h[3]),X(f,`uScene`,0,D.texture),X(f,`uBloom`,1,k[0].texture),Y(f,null,t.width,t.height)},de=e=>{if(H=0,!q||document.hidden)return;let t=J.current,n=U?Math.min(.05,(e-U)/1e3):1/60;U=e;let r=!t.paused&&!j;!t.intro||j?B.intro=1:B.intro<1&&(B.intro=Math.min(1,B.intro+n/te));let i=t.mouseInteraction&&R.inside&&!j?oe(t,R.x,R.y):null;L.inside=!!i&&Math.hypot(i[0],i[1])<.98,i&&(L.x=i[0],L.y=i[1],B.heatX+=(i[0]-B.heatX)*(1-Math.exp(-n*10)),B.heatY+=(i[1]-B.heatY)*(1-Math.exp(-n*10)));let a=+!!L.inside;if(B.heatVelocity+=(120*(a-B.heat)-19*B.heatVelocity)*n,B.heat=_(B.heat+B.heatVelocity*n,0,1.2),r){B.time+=n;let e=.25+.75*_((B.intro-.35)/.65,0,1);ce(t,n*e)}Z();let o=B.intro<1||B.heat>.001||Math.abs(B.heatVelocity)>.001;r||o?H=requestAnimationFrame(de):U=0},Q=()=>{!H&&q&&!document.hidden&&(H=requestAnimationFrame(de))},$=()=>{let n=J.current,r=Math.max(1,e.clientWidth),i=Math.max(1,e.clientHeight),a=Math.min(n.dpr||window.devicePixelRatio||1,2),o=Math.max(r,i)*a,s=o>ne?a*ne/o:a;z.width=r,z.height=i,z.ratio=s,t.width=Math.max(1,Math.round(r*s)),t.height=Math.max(1,Math.round(i*s)),Z(),Q()},fe=t=>{let n=e.getBoundingClientRect();R.x=t.clientX-n.left,R.y=t.clientY-n.top,R.inside=R.x>=0&&R.y>=0&&R.x<=n.width&&R.y<=n.height,Q()},pe=()=>{R.inside=!1,Q()},me=()=>{U=0,Q()},he=new ResizeObserver($);he.observe(e);let ge=new IntersectionObserver(e=>{q=e.some(e=>e.isIntersecting),q&&(U=0,Q())});ge.observe(e),window.addEventListener(`pointermove`,fe,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,pe),document.addEventListener(`visibilitychange`,me),$();let _e=J.current.dpr;return K.current=()=>{J.current.dpr===_e?(H||Z(),Q()):(_e=J.current.dpr,$())},()=>{cancelAnimationFrame(H),K.current=null,he.disconnect(),ge.disconnect(),window.removeEventListener(`pointermove`,fe),document.documentElement.removeEventListener(`pointerleave`,pe),document.removeEventListener(`visibilitychange`,me);for(let e of[D,...O,...k])n.deleteTexture(e.texture),n.deleteFramebuffer(e.framebuffer);for(let e of Object.values(o))n.deleteProgram(e.program);n.deleteBuffer(v),n.deleteBuffer(S),n.deleteBuffer(C),n.deleteVertexArray(x),n.deleteVertexArray(w),t.isConnected||n.getExtension(`WEBGL_lose_context`)?.loseContext()}},[]),(0,r.useEffect)(()=>{K.current?.()}),(0,i.jsx)(`div`,{ref:W,className:[`relative h-full w-full overflow-hidden`,H].filter(Boolean).join(` `),...U,children:(0,i.jsx)(`canvas`,{ref:G,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})}export{x as default};