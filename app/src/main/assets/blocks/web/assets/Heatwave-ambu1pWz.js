import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=8,o=3,s=2400,c=3.4,l=2.8,u=[`#4a3a9c`,`#8eb2ea`,`#6e8c3c`,`#d6f2ef`,`#f2d48c`],d=`#version 300 es
void main() {
  vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}`,f=`#version 300 es
precision highp float;

uniform vec2 uRes;
uniform float uTime;
uniform vec3 uColors[${a}];
uniform float uColorCount;
uniform vec4 uBackground;
uniform vec2 uOrigin;
uniform float uScale;
uniform float uAngle;
uniform float uSpacing;
uniform float uSpread;
uniform float uStretch;
uniform float uSharpness;
uniform float uHeat;
uniform float uFill;
uniform float uHaze;
uniform float uGrain;
uniform float uSeed;
uniform float uShimmer;
uniform float uFlow;
uniform vec4 uCursor;
uniform vec2 uDrag;
uniform vec2 uWaves[${o}];
uniform vec2 uIntro;
uniform float uFade;
uniform float uOpacity;
out vec4 outColor;

uint hashu(uint x) {
  x ^= x >> 16u; x *= 0x7feb352du;
  x ^= x >> 15u; x *= 0x846ca68bu;
  x ^= x >> 16u; return x;
}
float hash12(vec2 p) {
  ivec2 c = ivec2(floor(p));
  uint h = hashu(uint(c.x) * 0x9e3779b9u ^ hashu(uint(c.y) + 0x7f4a7c15u));
  return float(h) / 4294967295.0;
}
float speckle(vec2 p) {
  ivec2 c = ivec2(floor(p));
  uint h = hashu(uint(c.x) * 0x9e3779b9u ^ hashu(uint(c.y) + 0x7f4a7c15u + uint(uSeed) * 0x632be5abu));
  return float(h) / 4294967295.0;
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  float a = hash12(i);
  float b = hash12(i + vec2(1.0, 0.0));
  float c = hash12(i + vec2(0.0, 1.0));
  float d = hash12(i + vec2(1.0, 1.0));
  return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

vec4 ramp(float v) {
  float x = clamp(v, 0.0, 1.0) * uColorCount;
  vec3 c = vec3(0.0);
  float keep = 1.0;
  for (int i = 0; i < ${a}; i++) {
    if (float(i) >= uColorCount) break;
    float w = smoothstep(float(i), float(i) + 1.0, x);
    c = mix(c, uColors[i], w);
    keep *= 1.0 - w;
  }
  return vec4(c, 1.0 - keep);
}

float feather(float x, float w) {
  if (w <= 0.0) return 1.0;
  float t = clamp(min(x, 1.0 - x) / w, 0.0, 1.0);
  return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
}

void main() {
  vec2 R  = max(uRes, vec2(1.0));
  vec2 uv = gl_FragCoord.xy / R;
  float t = uTime;

  vec2 P = (uv - uOrigin) * vec2(R.x / R.y, 1.0) * uScale;
  vec2 toCursor = P - uCursor.xy;
  float spot = dot(toCursor, toCursor);
  float near = exp(-spot / 0.035);
  P -= toCursor * uCursor.w * near + uDrag * exp(-spot / 0.07);
  if (uShimmer > 0.0) {
    vec2 drift = vec2(0.0, -uFlow);
    float n1 = noise(P * vec2(6.0, 4.0) + drift) + 0.5 * noise(P * vec2(13.0, 9.0) + drift * 1.7 + 17.0);
    float n2 = noise(P * vec2(5.0, 7.0) + drift * 1.3 + 31.0);
    P += uShimmer * vec2(0.02 * (n1 - 0.75), 0.01 * (n2 - 0.5));
  }
  float ca = cos(uAngle);
  float sa = sin(uAngle);
  P = vec2(ca * P.x - sa * P.y, sa * P.x + ca * P.y);
  vec2 Q = P * vec2(uStretch, 1.0);
  float r  = length(Q);
  float th = atan(Q.x, Q.y);

  float rise = pow(max(r, 1e-4), 0.65) * 6.5;
  float u = rise / uSpacing - t * 0.15;
  float f = fract(u);

  float sp = f < 0.6 ? 0.5 * f / 0.6 : 0.5 + 0.5 * (f - 0.6) / 0.4;

  float ang  = exp(-pow(abs(th) / (0.68 * uSpread), 2.4));
  float wave = pow(sin(3.14159265 * sp), (1.6 + 2.6 * (1.0 - ang)) * uSharpness);

  float amp = 0.55 + 0.10 * smoothstep(0.14, 0.28, r)
                   + 0.10 * smoothstep(0.28, 0.43, r)
                   + 0.13 * smoothstep(0.43, 0.63, r)
                   + 0.12 * smoothstep(0.63, 0.85, r);
  float core = smoothstep(0.02, 0.12, r);
  amp *= core;

  float floorv = uFill * smoothstep(0.45, 0.85, r);
  float v = amp * ang * mix(wave, 1.0, floorv);
  v += uHaze * exp(-pow(th / uSpread, 2.0)) * smoothstep(0.03, 0.3, r);
  v *= uHeat;

  for (int k = 0; k < ${o}; k++) {
    vec2 pulse = uWaves[k];
    if (pulse.y <= 0.0) continue;
    float band = rise - pulse.x;
    v += pulse.y * exp(-band * band / 0.2) * ang * core * mix(0.35, 1.0, wave);
  }
  v *= 1.0 + uCursor.z * near;
  v += uCursor.z * near * 0.05 * ang;
  v *= 1.0 - smoothstep(uIntro.x - 1.1, uIntro.x, rise);
  v += uIntro.y * exp(-pow((rise - uIntro.x + 0.45) / 0.4, 2.0)) * ang * core * mix(0.3, 1.0, wave) * 0.5;

  vec4 ink = ramp(v);
  ink *= feather(uv.x, uFade * 0.34) * feather(uv.y, uFade * 0.44);
  float speck = (speckle(gl_FragCoord.xy) - 0.5) * uGrain + (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
  if (uBackground.a > 0.5) {
    vec3 col = ink.rgb + uBackground.rgb * (1.0 - ink.a) + speck;
    outColor = vec4(clamp(col, 0.0, 1.0), 1.0) * uOpacity;
    return;
  }
  vec3 col = ink.rgb + speck * ink.a;
  outColor = vec4(clamp(col, 0.0, ink.a), ink.a) * uOpacity;
}`,p=[`uRes`,`uTime`,`uColors`,`uColorCount`,`uBackground`,`uOrigin`,`uScale`,`uAngle`,`uSpacing`,`uSpread`,`uStretch`,`uSharpness`,`uHeat`,`uFill`,`uHaze`,`uGrain`,`uSeed`,`uShimmer`,`uFlow`,`uCursor`,`uDrag`,`uWaves`,`uIntro`,`uFade`,`uOpacity`],m=[`bottom`,`top`,`left`,`right`,`center`],h=(e,t,n)=>Math.min(n,Math.max(t,e)),g=(e,t)=>{let n=Number(e);return Number.isFinite(n)?n:t},_=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),!e.getShaderParameter(r,e.COMPILE_STATUS)&&!e.isContextLost()&&console.error(e.getShaderInfoLog(r)),r):null},v=e=>{let t=_(e,e.VERTEX_SHADER,d),n=_(e,e.FRAGMENT_SHADER,f),r=t&&n?e.createProgram():null;if(!t||!n||!r)return t&&e.deleteShader(t),n&&e.deleteShader(n),null;if(e.attachShader(r,t),e.attachShader(r,n),e.linkProgram(r),e.deleteShader(t),e.deleteShader(n),!e.getProgramParameter(r,e.LINK_STATUS))return e.isContextLost()||console.error(e.getProgramInfoLog(r)),e.deleteProgram(r),null;let i={};for(let t of p)i[t]=e.getUniformLocation(r,t);return{program:r,uniforms:i}},y=(e,t)=>e===`top`?{x:.5,y:.92,angle:Math.PI,scale:1}:e===`left`?{x:.08,y:.5,angle:Math.PI/2,scale:1/t}:e===`right`?{x:.92,y:.5,angle:-Math.PI/2,scale:1/t}:e===`center`?{x:.5,y:.5,angle:0,scale:1.84}:{x:.5,y:.08,angle:0,scale:1},b=({colors:e=u,backgroundColor:t=`transparent`,source:n=`bottom`,tilt:d=0,spacing:f=1,spread:p=1,stretch:_=1,sharpness:b=1,heat:x=1,fill:S=.3,haze:C=.25,shimmer:w=0,speed:T=1,grain:E=.25,fade:D=0,opacity:O=1,intro:k=!0,mouseInteraction:A=!0,mouseStrength:j=1,clickWave:M=!0,paused:N=!1,dpr:P,className:F=``,...I})=>{let L=(0,r.useRef)(null),R=(0,r.useRef)(null),z=(0,r.useRef)(null),[B,V]=(0,r.useState)(0),H={colors:(Array.isArray(e)&&e.length?e:u).slice(0,a).map(String),backgroundColor:String(t||`transparent`),source:m.includes(n)?n:`bottom`,tilt:h(g(d,0),-180,180),spacing:h(g(f,1),.2,4),spread:h(g(p,1),.1,6),stretch:h(g(_,1),.25,4),sharpness:h(g(b,1),.1,6),heat:h(g(x,1),0,4),fill:h(g(S,.3),0,1),haze:h(g(C,.25),0,1),shimmer:h(g(w,0),0,2),speed:h(g(T,1),-10,10),grain:h(g(E,.25),0,1),fade:h(g(D,0),0,1),opacity:h(g(O,1),0,1),intro:k,mouseInteraction:A,mouseStrength:h(g(j,1),0,3),clickWave:M,paused:N,dpr:P},U=(0,r.useRef)(H);return U.current=H,(0,r.useEffect)(()=>{z.current?.()}),(0,r.useEffect)(()=>{let e=L.current,t=R.current;if(!e||!t)return;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`default`});if(!n)return;let r=v(n);if(!r)return;let i=n.createVertexArray(),a=document.createElement(`canvas`);a.width=1,a.height=1;let u=a.getContext(`2d`,{willReadFrequently:!0}),d=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,f=new Float32Array(24),p=new Float32Array(6),m=[0,0,0,0],g={time:0,flow:0,clock:0,frame:0,surge:0,intro:U.current.intro&&!d&&!U.current.paused?0:4.4,width:1,height:1,paletteKey:``,backgroundKey:``,colorCount:1,pointer:{x:0,y:0,inside:!1,placed:!1},cursor:{x:.5,y:.5,glow:0,energy:0},trail:{x:.5,y:.5},drag:{x:0,y:0},waves:[]},_=0,b=0,x=!0,S=!0,C=!1,w=e=>{if(!u||!e)return[0,0,0,0];let t=/^[0-9a-f]{3,8}$/i.test(e)?`#${e}`:e;u.clearRect(0,0,1,1),u.fillStyle=`rgba(0, 0, 0, 0)`,u.fillStyle=t,u.fillRect(0,0,1,1);let[n,r,i,a]=u.getImageData(0,0,1,1).data;return[n/255,r/255,i/255,a/255]},T=e=>{let t=e.colors.join(`|`);if(t!==g.paletteKey&&(g.paletteKey=t,f.fill(0),e.colors.forEach((e,t)=>f.set(w(e).slice(0,3),t*3)),g.colorCount=e.colors.length),e.backgroundColor!==g.backgroundKey){g.backgroundKey=e.backgroundColor;let[t,n,r,i]=w(e.backgroundColor);m[0]=t,m[1]=n,m[2]=r,m[3]=+(i>.5)}},E=()=>{if(C)return;let e=U.current;T(e);let a=t.width,o=t.height,s=g.width/g.height,u=y(e.source,s),d=r.uniforms;n.bindFramebuffer(n.FRAMEBUFFER,null),n.viewport(0,0,a,o),n.disable(n.BLEND),n.useProgram(r.program),n.bindVertexArray(i),n.uniform2f(d.uRes,a,o),n.uniform1f(d.uTime,g.time),n.uniform3fv(d.uColors,f),n.uniform1f(d.uColorCount,g.colorCount),n.uniform4f(d.uBackground,m[0],m[1],m[2],m[3]),n.uniform2f(d.uOrigin,u.x,u.y),n.uniform1f(d.uScale,u.scale),n.uniform1f(d.uAngle,u.angle+e.tilt*Math.PI/180),n.uniform1f(d.uSpacing,e.spacing),n.uniform1f(d.uSpread,e.spread),n.uniform1f(d.uStretch,.68/e.stretch),n.uniform1f(d.uSharpness,e.sharpness),n.uniform1f(d.uHeat,e.heat),n.uniform1f(d.uFill,e.fill),n.uniform1f(d.uHaze,e.haze*.1),n.uniform1f(d.uGrain,e.grain),n.uniform1f(d.uSeed,g.frame),n.uniform1f(d.uShimmer,e.shimmer),n.uniform1f(d.uFlow,g.flow);let{cursor:_}=g,v=_.glow*Math.min(.3,.1*e.mouseStrength),b=_.glow*e.mouseStrength*(.28+.5*_.energy);n.uniform4f(d.uCursor,(_.x-u.x)*s*u.scale,(_.y-u.y)*u.scale,b,v),n.uniform2f(d.uDrag,g.drag.x*s*u.scale,g.drag.y*u.scale),p.fill(0),g.waves.forEach((e,t)=>{let n=g.clock-e.start,r=h(1-n/l,0,1);p[t*2]=-.4+n*3.8,p[t*2+1]=.7*r**1.6*e.strength}),n.uniform2fv(d.uWaves,p);let x=h(g.intro/c,0,1),S=1-(1-x)*(1-x);n.uniform2f(d.uIntro,x>=1?1e3:-.6+S*10.6,x>=1?0:1-S),n.uniform1f(d.uFade,e.fade),n.uniform1f(d.uOpacity,e.opacity),n.drawArrays(n.TRIANGLES,0,3),n.bindVertexArray(null)},D=()=>{let n=U.current,r=Math.max(1,e.clientWidth),i=Math.max(1,e.clientHeight),a=Math.min(n.dpr||window.devicePixelRatio||1,2),o=Math.max(r,i)*a,c=o>s?a*s/o:a,l=Math.max(1,Math.round(r*c)),u=Math.max(1,Math.round(i*c));(t.width!==l||t.height!==u)&&(t.width=l,t.height=u),g.width=r,g.height=i,E()},O=e=>{if(_=0,!S||!x||document.hidden||C)return;let t=U.current,n=b?Math.min(.05,(e-b)/1e3):0;b=e;let r=!t.paused&&!d,{pointer:i,cursor:a,trail:o,drag:s}=g;r?(g.clock+=n,g.frame=(g.frame+1)%4096,g.intro+=n,g.surge*=Math.exp(-n/.6),g.time+=n*t.speed*(1+g.surge*2.5),g.flow+=n*(.7+Math.abs(t.speed)*.3),g.waves=g.waves.filter(e=>g.clock-e.start<l)):g.intro<c&&(g.intro=4.4);let u=t.mouseInteraction&&i.inside&&!d,f=+!!u;if(n>0){if(u){let e=i.x/g.width,t=1-i.y/g.height,r=1-Math.exp(-n/.06),o=(e-a.x)*r,s=(t-a.y)*r;a.x+=o,a.y+=s;let c=g.width/g.height,l=Math.hypot(o*c,s)/n;a.energy+=(Math.min(1,l*.8)-a.energy)*(1-Math.exp(-n/.25))}else a.energy*=Math.exp(-n/.4);let e=1-Math.exp(-n/.22);o.x+=(a.x-o.x)*e,o.y+=(a.y-o.y)*e;let r=.035*Math.min(t.mouseStrength,2)*a.glow,c=g.width/g.height,l=(a.x-o.x)*.7,d=(a.y-o.y)*.7,p=Math.hypot(l*c,d),m=p>r?r/p:1;s.x=l*m,s.y=d*m,a.glow+=(f-a.glow)*(1-Math.exp(-n/(u?.3:.55)))}E();let p=Math.hypot(a.x-o.x,a.y-o.y)>5e-4||a.energy>.002||Math.abs(f-a.glow)>.002;r||p?_=requestAnimationFrame(O):b=0},k=()=>{!_&&S&&x&&!document.hidden&&!C&&(_=requestAnimationFrame(O))},A=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;return{x:r,y:i,inside:r>=0&&i>=0&&r<=n.width&&i<=n.height}},j=e=>{let t=A(e),{pointer:n,cursor:r,trail:i}=g;t.inside&&!n.placed&&r.glow<.05&&(r.x=t.x/Math.max(g.width,1),r.y=1-t.y/Math.max(g.height,1),i.x=r.x,i.y=r.y),n.x=t.x,n.y=t.y,n.inside=t.inside,n.placed=t.inside,k()},M=e=>{let t=U.current;if(t.mouseInteraction&&t.clickWave&&e.button===0&&!d&&!t.paused&&!(e.target instanceof Element&&e.target.closest(`a, button, input, textarea, select, label, [role="button"]`))&&A(e).inside){for(g.surge=Math.min(1.5,g.surge+1),g.waves.push({start:g.clock,strength:Math.min(1.5,.5+.5*t.mouseStrength)});g.waves.length>o;)g.waves.shift();k()}},N=()=>{g.pointer.inside=!1,g.pointer.placed=!1,k()},P=()=>{b=0,k()},F=e=>{e.preventDefault(),C=!0,cancelAnimationFrame(_),_=0},I=()=>V(e=>e+1),B=new ResizeObserver(D);B.observe(e);let H=new IntersectionObserver(e=>{x=e.some(e=>e.isIntersecting),x&&(b=0,k())});return H.observe(e),window.addEventListener(`pointermove`,j,{passive:!0}),window.addEventListener(`pointerdown`,M),document.documentElement.addEventListener(`pointerleave`,N),document.addEventListener(`visibilitychange`,P),t.addEventListener(`webglcontextlost`,F),t.addEventListener(`webglcontextrestored`,I),D(),k(),z.current=()=>{_||E(),k()},()=>{S=!1,cancelAnimationFrame(_),z.current=null,B.disconnect(),H.disconnect(),window.removeEventListener(`pointermove`,j),window.removeEventListener(`pointerdown`,M),document.documentElement.removeEventListener(`pointerleave`,N),document.removeEventListener(`visibilitychange`,P),t.removeEventListener(`webglcontextlost`,F),t.removeEventListener(`webglcontextrestored`,I),n.isContextLost()||(n.deleteVertexArray(i),n.deleteProgram(r.program))}},[B]),(0,i.jsx)(`div`,{ref:L,className:[`relative h-full w-full overflow-hidden`,F].filter(Boolean).join(` `),...I,children:(0,i.jsx)(`canvas`,{ref:R,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{b as default};