import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=8,o=3,s=4,c=2400,l=4,u=2.4,d=2.2,f=[`#f2f5ff`,`#7fb2ff`,`#2f6bff`],p=`#version 300 es
void main() {
  vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}`,m={scene:{source:`#version 300 es
precision highp float;
uniform vec2 uRes;
uniform vec2 uLook;
uniform float uFocal;
uniform float uTravel;
uniform float uSpin;
uniform float uTwist;
uniform float uLines;
uniform float uLayers;
uniform float uWidth;
uniform float uWarp;
uniform float uWave;
uniform float uReach;
uniform float uBlur;
uniform float uSpread;
uniform float uHue;
uniform float uStreaks;
uniform float uStreakPhase;
uniform float uSeed;
uniform vec3 uColors[${a}];
uniform float uColorCount;
uniform vec4 uPulses[${o}];
uniform vec4 uCursor;
uniform vec2 uDrag;
uniform float uIntro;
uniform float uIntroHead;
out vec4 outColor;

const float TAU = 6.28318530718;

vec3 tint(float t) {
  float x = fract(t) * uColorCount;
  float i = floor(x);
  float f = x - i;
  f = f * f * (3.0 - 2.0 * f);
  int a = int(i);
  int b = int(mod(i + 1.0, uColorCount));
  return mix(uColors[a], uColors[b], f);
}

float hash(float n) {
  return fract(sin(n * 12.9898 + uSeed * 78.233) * 43758.5453);
}

vec3 strand(float k, float d, float layer, float depth, float halfWidth, float edge, float lz) {
  float id = mod(k, uLines) + layer * 13.0;
  float h1 = hash(id);
  float h2 = hash(id + 41.0);
  halfWidth *= 0.7 + 0.6 * hash(id + 7.0);
  float w = max(halfWidth, edge * 0.5);
  float t = clamp((w + edge - d) / (2.0 * edge), 0.0, 1.0);
  float body = t * t * (3.0 - 2.0 * t) * min(1.0, halfWidth / w);
  if (body <= 0.0) return vec3(0.0);
  body *= 1.0 - 0.35 * smoothstep(0.0, w + edge, d);
  float world = depth + uTravel;
  float band = pow(0.5 + 0.5 * sin(world * 1.1 + h1 * TAU + uStreakPhase), 6.0);
  float streak = mix(1.0, 0.3 + 2.6 * band, uStreaks);
  float strength = 0.35 + 0.65 * h2;
  float front = uIntro - h1 * 0.4;
  float reveal = smoothstep(front - 0.3, front, lz);
  float head = exp(-pow((lz - front) / 0.12, 2.0)) * uIntroHead;
  vec3 tone = tint(world * 0.06 * uSpread + uHue + h1 * 0.12);
  return tone * body * (strength * streak * reveal + head * 2.5);
}

float pulses(float lz) {
  float lift = 0.0;
  for (int k = 0; k < ${o}; k++) {
    vec4 pulse = uPulses[k];
    if (pulse.w <= 0.0) continue;
    float band = lz - pulse.x;
    lift += pulse.y * exp(-band * band / 0.05);
  }
  return lift;
}

void main() {
  float px = 1.0 / uRes.y;
  vec2 screen = (gl_FragCoord.xy - 0.5 * uRes) * px;
  vec2 toCursor = screen - uCursor.xy;
  float spot = dot(toCursor, toCursor);
  float near = exp(-spot / 0.04);
  vec2 uv = screen - toCursor * uCursor.w * near - uDrag * exp(-spot / 0.08) - uLook;
  float r = max(length(uv), 1e-3);
  float angle = atan(uv.y, uv.x);
  float lr = log(r);
  float wave = uWarp * (0.55 * sin(lr * 1.9 + uWave) + 0.3 * sin(lr * 3.7 - uWave * 1.37 + 2.1));
  float slope = uWarp * (1.045 * cos(lr * 1.9 + uWave) + 1.11 * cos(lr * 3.7 - uWave * 1.37 + 2.1));
  float cursor = 1.0 + uCursor.z * near;
  vec3 light = vec3(0.0);
  for (int i = 0; i < ${s}; i++) {
    float layer = float(i);
    if (layer >= uLayers) break;
    float share = layer / max(uLayers - 1.0, 1.0);
    float radius = pow(1.8, layer);
    float depth = radius * uFocal / r;
    float far = 1.0 - smoothstep(uReach * 0.12, uReach, depth);
    if (far <= 0.0) continue;
    float lz = log(depth);
    float twist = uTwist * mix(1.0, 1.3, share);
    float bend = slope - twist;
    float gap = r * TAU / (uLines * sqrt(1.0 + bend * bend)) / px;
    float dense = smoothstep(2.5, 7.0, gap);
    float spin = uSpin * mix(1.0, 0.5, share) + hash(layer + 91.0) * TAU;
    float phase = (angle - twist * lz - spin - wave) * uLines / TAU;
    float nearest = floor(phase + 0.5);
    float offset = phase - nearest;
    float halfWidth = uWidth * r / radius / px;
    float soft = uBlur * 0.016 * max(log(1.6 / depth), 0.0) / px;
    float edge = sqrt(soft * soft + 0.36);
    float lift = pulses(lz);
    float weight = far * dense * mix(1.0, 0.55, share) * cursor;
    vec3 lit = strand(nearest, abs(offset) * gap, layer, depth, halfWidth, edge, lz);
    lit += strand(nearest + sign(offset), (1.0 - abs(offset)) * gap, layer, depth, halfWidth, edge, lz);
    light += (lit * (1.0 + lift) + vec3(dot(lit, vec3(0.3333))) * lift * 0.8) * weight;
  }
  outColor = vec4(light, 1.0);
}`,uniforms:[`uRes`,`uLook`,`uFocal`,`uTravel`,`uSpin`,`uTwist`,`uLines`,`uLayers`,`uWidth`,`uWarp`,`uWave`,`uReach`,`uBlur`,`uSpread`,`uHue`,`uStreaks`,`uStreakPhase`,`uSeed`,`uColors`,`uColorCount`,`uPulses`,`uCursor`,`uDrag`,`uIntro`,`uIntroHead`]},down:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uTexel;
uniform float uExposure;
out vec4 outColor;
vec3 pick(vec2 at) {
  vec3 c = texture(uSource, at).rgb * uExposure;
  float peak = max(max(c.r, c.g), c.b);
  return c * smoothstep(0.3, 1.4, peak);
}
void main() {
  vec2 uv = gl_FragCoord.xy * 2.0 * uTexel;
  vec3 c = pick(uv + vec2(-0.5, -0.5) * uTexel);
  c += pick(uv + vec2(0.5, -0.5) * uTexel);
  c += pick(uv + vec2(-0.5, 0.5) * uTexel);
  c += pick(uv + vec2(0.5, 0.5) * uTexel);
  outColor = vec4(c * 0.25, 1.0);
}`,uniforms:[`uSource`,`uTexel`,`uExposure`]},shrink:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uTexel;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy * 2.0 * uTexel;
  vec3 c = texture(uSource, uv + vec2(-0.5, -0.5) * uTexel).rgb;
  c += texture(uSource, uv + vec2(0.5, -0.5) * uTexel).rgb;
  c += texture(uSource, uv + vec2(-0.5, 0.5) * uTexel).rgb;
  c += texture(uSource, uv + vec2(0.5, 0.5) * uTexel).rgb;
  outColor = vec4(c * 0.25, 1.0);
}`,uniforms:[`uSource`,`uTexel`]},blur:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uStep;
uniform vec2 uSize;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uSize;
  vec3 c = texture(uSource, uv).rgb * 0.2270270;
  c += texture(uSource, uv + uStep * 1.3846154).rgb * 0.3162162;
  c += texture(uSource, uv - uStep * 1.3846154).rgb * 0.3162162;
  c += texture(uSource, uv + uStep * 3.2307692).rgb * 0.0702703;
  c += texture(uSource, uv - uStep * 3.2307692).rgb * 0.0702703;
  outColor = vec4(c, 1.0);
}`,uniforms:[`uSource`,`uStep`,`uSize`]},up:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform sampler2D uBase;
uniform vec2 uSize;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uSize;
  outColor = vec4(texture(uBase, uv).rgb + texture(uSource, uv).rgb, 1.0);
}`,uniforms:[`uSource`,`uBase`,`uSize`]},composite:{source:`#version 300 es
precision highp float;
uniform sampler2D uScene;
uniform sampler2D uBloom;
uniform vec2 uRes;
uniform float uExposure;
uniform float uGlow;
uniform float uGrain;
uniform float uFade;
uniform float uFrame;
uniform float uLightMode;
uniform float uOpacity;
out vec4 outColor;

float h31(vec3 p) {
  p = fract(p * vec3(0.1031, 0.1030, 0.0973));
  p += dot(p, p.yxz + 33.33);
  return fract((p.x + p.y) * p.z);
}

float feather(float x, float w) {
  if (w <= 0.0) return 1.0;
  float t = clamp(min(x, 1.0 - x) / w, 0.0, 1.0);
  return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
}

void main() {
  vec2 uv = gl_FragCoord.xy / uRes;
  vec3 c = texture(uScene, uv).rgb * uExposure + texture(uBloom, uv).rgb * uGlow;
  vec3 col = 1.0 - exp(-c);
  col *= feather(uv.x, uFade * 0.34) * feather(uv.y, uFade * 0.44);
  float top = max(max(col.r, col.g), col.b);
  float noise = h31(vec3(floor(gl_FragCoord.xy), uFrame)) - 0.5;
  if (uLightMode > 0.5) {
    vec3 hue = col / max(top, 1e-3);
    float lum = dot(hue, vec3(0.2126, 0.7152, 0.0722));
    vec3 ink = clamp(hue * (0.42 / max(lum, 0.22)), 0.0, 1.0);
    ink = mix(ink, vec3(0.11, 0.12, 0.16), clamp(1.0 - (top - min(min(col.r, col.g), col.b)) * 3.0, 0.0, 1.0) * 0.85);
    float alpha = clamp(top * 1.4 - 0.05, 0.0, 1.0) * 0.95;
    alpha = clamp(alpha + noise * uGrain * alpha, 0.0, 1.0);
    outColor = vec4(ink * alpha, alpha) * uOpacity;
    return;
  }
  col = clamp(col + noise * uGrain * (0.25 + col), 0.0, 1.0);
  outColor = vec4(col, max(max(col.r, col.g), col.b)) * uOpacity;
}`,uniforms:[`uScene`,`uBloom`,`uRes`,`uExposure`,`uGlow`,`uGrain`,`uFade`,`uFrame`,`uLightMode`,`uOpacity`]}},h=Object.keys(m),g=(e,t,n)=>Math.min(n,Math.max(t,e)),_=(e,t)=>{let n=Number(e);return Number.isFinite(n)?n:t},v=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},y=(e,t)=>{let n=v(e,e.VERTEX_SHADER,p),r=v(e,e.FRAGMENT_SHADER,t),i=n&&r?e.createProgram():null;return!n||!r||!i?(n&&e.deleteShader(n),r&&e.deleteShader(r),null):(e.attachShader(i,n),e.attachShader(i,r),e.linkProgram(i),{program:i,vertex:n,fragment:r})},b=(e,t,n)=>{let{program:r,vertex:i,fragment:a}=t,o=e.getProgramParameter(r,e.LINK_STATUS);if(!o&&!e.isContextLost()){let t=[i,a].filter(t=>!e.getShaderParameter(t,e.COMPILE_STATUS));t.length?t.forEach(t=>console.error(e.getShaderInfoLog(t))):console.error(e.getProgramInfoLog(r))}if(e.deleteShader(i),e.deleteShader(a),!o)return e.deleteProgram(r),null;let s={};for(let t of n)s[t]=e.getUniformLocation(r,t);return{program:r,uniforms:s}},x=({colors:e=f,colorSpread:t=1,colorSpeed:n=.15,lines:p=5,layers:v=3,twist:x=1,direction:S=`clockwise`,speed:C=1,spin:w=.2,thickness:T=1,warp:E=.5,streaks:D=.6,depth:O=1,blur:k=.35,glow:A=.6,brightness:j=1,grain:M=0,fade:N=0,variation:P=0,opacity:F=1,intro:I=!0,mouseInteraction:L=!0,mouseStrength:R=1,clickBurst:z=!0,lightMode:B=!1,paused:V=!1,dpr:H,className:U=``,...W})=>{let G=(0,r.useRef)(null),K=(0,r.useRef)(null),q=(0,r.useRef)(null),J=(0,r.useRef)(0),[Y,ee]=(0,r.useState)(0),X={colors:(Array.isArray(e)&&e.length?e:f).slice(0,a).map(String),colorSpread:g(_(t,1),0,6),colorSpeed:_(n,.15),lines:Math.round(g(_(p,5),1,24)),layers:Math.round(g(_(v,3),1,s)),twist:g(_(x,1),-3,3),turn:S===`counterclockwise`?1:-1,speed:_(C,1),spin:_(w,.2),thickness:g(_(T,1),.1,6),warp:g(_(E,.5),0,2),streaks:g(_(D,.6),0,1),depth:g(_(O,1),.2,3),blur:g(_(k,.35),0,2),glow:g(_(A,.6),0,3),brightness:Math.max(0,_(j,1)),grain:g(_(M,0),0,1),fade:g(_(N,0),0,1),variation:_(P,0),opacity:g(_(F,1),0,1),intro:I,mouseInteraction:L,mouseStrength:g(_(R,1),0,3),clickBurst:z,lightMode:B,paused:V,dpr:H},Z=(0,r.useRef)(X);return Z.current=X,(0,r.useEffect)(()=>{q.current?.()}),(0,r.useEffect)(()=>{let e=G.current,t=K.current;if(!e||!t)return;cancelAnimationFrame(J.current),J.current=0;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`default`});if(!n)return;let r=n.getExtension(`KHR_parallel_shader_compile`),i=!!n.getExtension(`EXT_color_buffer_float`),a={},s={},f=!1;for(let e of h){let t=y(n,m[e].source);t?a[e]=t:f=!0}let p=()=>{for(let e of h){let t=a[e];if(!t)continue;delete a[e];let r=b(n,t,m[e].uniforms);r?s[e]=r:f=!0}return!f};r||p();let _=n.createVertexArray(),v=document.createElement(`canvas`);v.width=1,v.height=1;let x=v.getContext(`2d`,{willReadFrequently:!0}),S=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,C=new Float32Array(24),w=new Float32Array(12),T={travel:2,spin:0,hue:0,wave:0,streak:0,clock:0,frame:0,intro:Z.current.intro&&!S&&!Z.current.paused?0:4.4,width:1,height:1,paletteKey:``,colorCount:1,targets:null,pointer:{x:0,y:0,inside:!1,placed:!1},look:{x:0,y:0,vx:0,vy:0},cursor:{x:0,y:0,glow:0,energy:0},trail:{x:0,y:0},drag:{x:0,y:0},surge:0,pulses:[]},E=0,D=0,O=!0,k=!0,A=!1,j=e=>{if(!x||!e)return[1,1,1];let t=/^[0-9a-f]{3,8}$/i.test(e)?`#${e}`:e;x.clearRect(0,0,1,1),x.fillStyle=`#000000`,x.fillStyle=t,x.fillRect(0,0,1,1);let[n,r,i]=x.getImageData(0,0,1,1).data;return[n/255,r/255,i/255]},M=e=>{let t=e.colors.join(`|`);t!==T.paletteKey&&(T.paletteKey=t,C.fill(0),e.colors.forEach((e,t)=>C.set(j(e),t*3)),T.colorCount=e.colors.length)},N=(e,t)=>{let r=n.createTexture();n.bindTexture(n.TEXTURE_2D,r),n.texImage2D(n.TEXTURE_2D,0,i?n.RGBA16F:n.RGBA8,e,t,0,n.RGBA,i?n.HALF_FLOAT:n.UNSIGNED_BYTE,null),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE);let a=n.createFramebuffer();return n.bindFramebuffer(n.FRAMEBUFFER,a),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,r,0),n.clearColor(0,0,0,1),n.clear(n.COLOR_BUFFER_BIT),n.bindFramebuffer(n.FRAMEBUFFER,null),{texture:r,framebuffer:a,width:e,height:t}},P=e=>{n.deleteTexture(e.texture),n.deleteFramebuffer(e.framebuffer)},F=()=>{T.targets&&(P(T.targets.scene),T.targets.levels.forEach(e=>{P(e.a),P(e.b)}),T.targets=null)},I=()=>{let e=t.width,n=t.height,r=`${e}x${n}`;if(T.targets&&T.targets.key===r)return;F();let i=[],a=e,o=n;for(let e=0;e<l;e++)a=Math.max(1,Math.round(a/2)),o=Math.max(1,Math.round(o/2)),i.push({a:N(a,o),b:N(a,o)});T.targets={key:r,scene:N(e,n),levels:i}},L=(e,t,r,i)=>{n.bindFramebuffer(n.FRAMEBUFFER,t?t.framebuffer:null),n.viewport(0,0,r,i),n.useProgram(e.program),n.drawArrays(n.TRIANGLES,0,3)},R=(e,t)=>{n.activeTexture(n.TEXTURE0+e),n.bindTexture(n.TEXTURE_2D,t)},z=()=>{let{scene:e,down:r,shrink:i,blur:a,up:o,composite:c}=s;if(!e||!r||!i||!a||!o||!c||f||A)return;let l=Z.current;if(M(l),I(),!T.targets)return;let p=T.targets,m=t.width,h=t.height;n.disable(n.BLEND),n.bindVertexArray(_);let v=12*l.depth,y=Math.abs(Math.round(l.variation)),b=e.uniforms;n.useProgram(e.program),n.uniform2f(b.uRes,m,h),n.uniform2f(b.uLook,T.look.x,T.look.y),n.uniform1f(b.uFocal,.9),n.uniform1f(b.uTravel,T.travel+y%37*1.7),n.uniform1f(b.uSpin,(T.spin+y%17*.37)*l.turn),n.uniform1f(b.uTwist,l.twist*2.6*l.turn),n.uniform1f(b.uLines,l.lines),n.uniform1f(b.uLayers,l.layers),n.uniform1f(b.uWidth,.0075*l.thickness),n.uniform1f(b.uWarp,l.warp*.4),n.uniform1f(b.uWave,T.wave+y%23*.61),n.uniform1f(b.uReach,v),n.uniform1f(b.uBlur,l.blur*(l.lightMode?.3:1)),n.uniform1f(b.uSpread,l.colorSpread),n.uniform1f(b.uHue,T.hue+y%11*.09),n.uniform1f(b.uStreaks,l.streaks),n.uniform1f(b.uStreakPhase,T.streak+y%13*.83),n.uniform1f(b.uSeed,y%29*.173),n.uniform3fv(b.uColors,C),n.uniform1f(b.uColorCount,T.colorCount),w.fill(0),T.pulses.forEach((e,t)=>{let n=T.clock-e.start,r=1-n/d;w[t*4]=Math.log(v)-n*1.9,w[t*4+1]=6*r*r,w[t*4+3]=1}),n.uniform4fv(b.uPulses,w);let x=T.cursor.glow*Math.min(.3,.12*l.mouseStrength),S=T.cursor.glow*l.mouseStrength*(.25+.45*T.cursor.energy);n.uniform4f(b.uCursor,T.cursor.x,T.cursor.y,S,x),n.uniform2f(b.uDrag,T.drag.x,T.drag.y);let E=g(T.intro/u,0,1),D=1-(1-E)**3,O=E>=1;n.uniform1f(b.uIntro,O?-20:Math.log(v)+.4-D*(Math.log(v)+1.6)),n.uniform1f(b.uIntroHead,O?0:1-D),L(e,p.scene,m,h);let k=2.6*l.brightness,j=p.scene;p.levels.forEach((e,t)=>{let o=t===0?r:i;n.useProgram(o.program),R(0,j.texture),n.uniform1i(o.uniforms.uSource,0),n.uniform2f(o.uniforms.uTexel,1/j.width,1/j.height),t===0&&n.uniform1f(o.uniforms.uExposure,k),L(o,e.a,e.a.width,e.a.height),n.useProgram(a.program),n.uniform1i(a.uniforms.uSource,0),n.uniform2f(a.uniforms.uSize,e.a.width,e.a.height),R(0,e.a.texture),n.uniform2f(a.uniforms.uStep,1/e.a.width,0),L(a,e.b,e.a.width,e.a.height),R(0,e.b.texture),n.uniform2f(a.uniforms.uStep,0,1/e.a.height),L(a,e.a,e.a.width,e.a.height),j=e.a});for(let e=p.levels.length-2;e>=0;e--){let t=p.levels[e];n.useProgram(o.program),R(0,p.levels[e+1].a.texture),R(1,t.a.texture),n.uniform1i(o.uniforms.uSource,0),n.uniform1i(o.uniforms.uBase,1),n.uniform2f(o.uniforms.uSize,t.b.width,t.b.height),L(o,t.b,t.b.width,t.b.height);let r=t.a;t.a=t.b,t.b=r}let N=c.uniforms;n.useProgram(c.program),R(0,p.scene.texture),R(1,p.levels[0].a.texture),n.uniform1i(N.uScene,0),n.uniform1i(N.uBloom,1),n.uniform2f(N.uRes,m,h),n.uniform1f(N.uExposure,k),n.uniform1f(N.uGlow,l.glow*(l.lightMode?.06:.6)),n.uniform1f(N.uGrain,l.grain),n.uniform1f(N.uFade,l.fade),n.uniform1f(N.uFrame,T.frame%977),n.uniform1f(N.uLightMode,+!!l.lightMode),n.uniform1f(N.uOpacity,l.opacity),L(c,null,m,h),n.bindVertexArray(null)},B=()=>{let n=Z.current,r=Math.max(1,e.clientWidth),i=Math.max(1,e.clientHeight),a=Math.min(n.dpr||window.devicePixelRatio||1,2),o=Math.max(r,i)*a,s=o>c?a*c/o:a,l=Math.max(1,Math.round(r*s)),u=Math.max(1,Math.round(i*s));(t.width!==l||t.height!==u)&&(t.width=l,t.height=u),T.width=r,T.height=i,z()},V=()=>h.filter(e=>a[e]),H=()=>h.some(e=>{let t=a[e];return!!(t&&r&&!n.getProgramParameter(t.program,r.COMPLETION_STATUS_KHR))}),U=()=>f?!1:V().length?!r||H()?!1:p():!0,W=e=>{if(E=0,!k||!O||document.hidden||A)return;if(!U()){!f&&V().length&&(E=requestAnimationFrame(W));return}let t=Z.current,n=D?Math.min(.05,(e-D)/1e3):0;D=e;let r=!t.paused&&!S,{pointer:i,look:a,cursor:o,trail:s,drag:c}=T;if(r){T.clock+=n,T.frame+=1,T.intro+=n,T.surge*=Math.exp(-n/.5);let e=g(T.intro/u,0,1),r=t.speed*(.4+.6*e*e)*(1+T.surge*3);T.travel+=n*r*1.6,T.spin+=n*t.spin*(1+T.surge*2),T.hue+=n*t.colorSpeed*.1,T.wave+=n*(.45+Math.abs(t.speed)*.2),T.streak+=n*(.8+T.surge*2),T.pulses=T.pulses.filter(e=>T.clock-e.start<d)}else T.intro<u&&(T.intro=4.4);let l=t.mouseInteraction&&i.inside&&!S,p=T.width/T.height,m=(i.x/T.width-.5)*p,h=.5-i.y/T.height,_=r?.025:0,v=Math.sin(T.clock*.21)*_*p,y=Math.sin(T.clock*.17+1.3)*_,b=+!!l;if(n>0){if(a.vx+=(24*(v-a.x)-9*a.vx)*n,a.vy+=(24*(y-a.y)-9*a.vy)*n,a.x+=a.vx*n,a.y+=a.vy*n,l){let e=1-Math.exp(-n/.06),t=(m-o.x)*e,r=(h-o.y)*e;o.x+=t,o.y+=r;let i=Math.hypot(t,r)/n;o.energy+=(Math.min(1,i*.8)-o.energy)*(1-Math.exp(-n/.25))}else o.energy*=Math.exp(-n/.4);let e=1-Math.exp(-n/.22);s.x+=(o.x-s.x)*e,s.y+=(o.y-s.y)*e;let r=.032*Math.min(t.mouseStrength,2)*o.glow,i=(o.x-s.x)*.7,u=(o.y-s.y)*.7,d=Math.hypot(i,u),f=d>r?r/d:1;c.x=i*f,c.y=u*f,o.glow+=(b-o.glow)*(1-Math.exp(-n/.3))}z();let x=Math.hypot(a.vx,a.vy)>5e-4||Math.hypot(v-a.x,y-a.y)>5e-4||Math.hypot(o.x-s.x,o.y-s.y)>5e-4||o.energy>.002||Math.abs(b-o.glow)>.002;r||x?E=requestAnimationFrame(W):D=0},Y=()=>{!E&&k&&O&&!document.hidden&&!A&&(E=requestAnimationFrame(W))},X=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;return{x:r,y:i,inside:r>=0&&i>=0&&r<=n.width&&i<=n.height}},Q=e=>{let t=X(e),{pointer:n}=T;t.inside&&!n.placed&&(T.cursor.x=(t.x/Math.max(T.width,1)-.5)*(T.width/Math.max(T.height,1)),T.cursor.y=.5-t.y/Math.max(T.height,1),T.cursor.glow<.05&&(T.trail.x=T.cursor.x,T.trail.y=T.cursor.y)),n.x=t.x,n.y=t.y,n.inside=t.inside,n.placed=t.inside,Y()},$=e=>{let t=Z.current;if(t.mouseInteraction&&t.clickBurst&&e.button===0&&!S&&!t.paused&&!(e.target instanceof Element&&e.target.closest(`a, button, input, textarea, select, label, [role="button"]`))&&X(e).inside){for(T.surge=Math.min(1.5,T.surge+1),T.pulses.push({start:T.clock});T.pulses.length>o;)T.pulses.shift();Y()}},te=()=>{T.pointer.inside=!1,T.pointer.placed=!1,Y()},ne=()=>{D=0,Y()},re=e=>{e.preventDefault(),A=!0,cancelAnimationFrame(E),E=0},ie=()=>ee(e=>e+1),ae=new ResizeObserver(B);ae.observe(e);let oe=new IntersectionObserver(e=>{O=e.some(e=>e.isIntersecting),O&&(D=0,Y())});return oe.observe(e),window.addEventListener(`pointermove`,Q,{passive:!0}),window.addEventListener(`pointerdown`,$),document.documentElement.addEventListener(`pointerleave`,te),document.addEventListener(`visibilitychange`,ne),t.addEventListener(`webglcontextlost`,re),t.addEventListener(`webglcontextrestored`,ie),B(),Y(),q.current=()=>{E||z(),Y()},()=>{if(k=!1,cancelAnimationFrame(E),q.current=null,ae.disconnect(),oe.disconnect(),window.removeEventListener(`pointermove`,Q),window.removeEventListener(`pointerdown`,$),document.documentElement.removeEventListener(`pointerleave`,te),document.removeEventListener(`visibilitychange`,ne),t.removeEventListener(`webglcontextlost`,re),t.removeEventListener(`webglcontextrestored`,ie),!n.isContextLost()){n.deleteVertexArray(_),F(),h.forEach(e=>{let t=s[e];t&&n.deleteProgram(t.program)});let e=()=>{let t=V();t.length&&!n.isContextLost()&&(H()?requestAnimationFrame(e):t.forEach(e=>{let t=a[e];t&&(n.deleteShader(t.vertex),n.deleteShader(t.fragment),n.deleteProgram(t.program),delete a[e])}))};e()}let e=()=>{J.current=0,!t.isConnected&&!n.isContextLost()&&n.getExtension(`WEBGL_lose_context`)?.loseContext()};t.isConnected?J.current=requestAnimationFrame(e):e()}},[Y]),(0,i.jsx)(`div`,{ref:G,className:[`relative h-full w-full overflow-hidden`,U].filter(Boolean).join(` `),...W,children:(0,i.jsx)(`canvas`,{ref:K,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{x as default};