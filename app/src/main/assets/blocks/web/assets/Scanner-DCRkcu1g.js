import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=6,o=2,s={vertical:0,horizontal:1,diagonal:2},c=`#version 300 es
void main() {
  vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}`,l=`#version 300 es
precision highp float;

uniform vec2 uResolution;
uniform float uWave;
uniform float uSweep;
uniform float uSweepWidth;
uniform float uTrail;
uniform float uScale;
uniform float uFrequency;
uniform float uRipple;
uniform float uDensity;
uniform float uLineWidth;
uniform float uGlow;
uniform float uDirection;
uniform float uSpread;
uniform float uBrightness;
uniform float uVignette;
uniform float uOpacity;
uniform float uScanline;
uniform float uRatio;
uniform float uGrain;
uniform float uTime;
uniform vec2 uMouse;
uniform float uPresence;
uniform float uMouseRadius;
uniform float uMouseStrength;
uniform float uAttract;
uniform vec3 uPings[${a}];
uniform float uIntro;
uniform float uLightMode;
uniform vec3 uColor1;
uniform vec3 uColor2;
uniform vec3 uColor3;

out vec4 fragColor;

float hash(vec2 p) {
  return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float signal(vec2 p, float t) {
  float w = sin(p.x * 1.3 + t * 0.7);
  w += sin(p.y * 1.7 - t * 0.52) * 0.8;
  w += sin((p.x + p.y) * 0.9 + t * 0.91) * 0.6;
  w += sin((p.x - p.y) * 1.53 - t * 0.63) * 0.42;
  return w * 0.35;
}

float smoother(float x) {
  x = clamp(x, 0.0, 1.0);
  return x * x * x * (x * (x * 6.0 - 15.0) + 10.0);
}

vec2 axes(vec2 p) {
  if (uDirection < 0.5) return vec2(p.y, p.x);
  if (uDirection < 1.5) return vec2(p.x, -p.y);
  return vec2((p.x + p.y) * 0.70710678, (p.x - p.y) * 0.70710678);
}

float coverage(float lc, float width) {
  float fw = max(fwidth(lc), 1e-5);
  float dist = abs(fract(lc + 0.5) - 0.5) / fw;
  float crowd = smoothstep(0.2, 0.55, fw);
  float cover = clamp(width * 0.5 + 0.5 - dist, 0.0, 1.0) * min(width, 1.0);
  return mix(cover, min(width * fw, 1.0), crowd);
}

void main() {
  vec2 uv = (gl_FragCoord.xy * 2.0 - uResolution) / uResolution.y;
  vec2 p = uv / max(uScale, 0.001);
  vec2 ax = axes(p);

  float sig = signal(p * uFrequency, uWave);
  float coord = ax.x + sig * uRipple;

  vec2 mp = uMouse / max(uScale, 0.001);
  vec2 md = p - mp;
  float radius = max(uMouseRadius / max(uScale, 0.001), 0.01);
  float lens = exp(-dot(md, md) / (radius * radius)) * uPresence;
  float mouseAxis = axes(mp).x + signal(mp * uFrequency, uWave) * uRipple;
  coord -= (coord - mouseAxis) * lens * uMouseStrength * mix(0.55, -0.9, uAttract);

  float pingLight = 0.0;
  for (int i = 0; i < ${a}; i++) {
    vec3 ping = uPings[i];
    if (ping.z < 0.0) continue;
    float d = length(uv - ping.xy);
    float age = ping.z;
    float r = age * 1.1;
    float w = 0.12 + age * 0.1;
    float band = exp(-((d - r) * (d - r)) / (w * w));
    float fade = exp(-age * 0.9) * smoothstep(0.0, 0.12, age);
    coord += band * fade * 0.018 / max(uScale, 0.001);
    pingLight += band * fade;
  }

  float u = fract(uSweep - coord / max(uSweepWidth, 0.05));
  float tail = mix(11.0, 1.8, clamp(uTrail, 0.0, 1.0));
  float lead = smoothstep(0.84, 1.0, u);
  lead *= lead;
  float sweep = max(exp(-u * tail), lead);
  float head = max(exp(-u * 26.0), lead * lead * lead);

  float introFront = mix(-1.6, 1.6, smoother(uIntro)) / max(uScale, 0.001);
  float reveal = 1.0 - smoothstep(introFront - 0.05, introFront + 0.3, coord);
  float introHead = exp(-abs(coord - introFront) * 14.0) * (1.0 - uIntro) * step(0.0001, 1.0 - uIntro);
  reveal = mix(reveal, 1.0, step(0.9999, uIntro));

  float lit = clamp(sweep * 0.86 + lens * uMouseStrength * 0.7 + pingLight * 0.9 + introHead, 0.0, 1.6);
  float hot = clamp(head + introHead + pingLight * 0.35, 0.0, 1.0);

  float lc = coord * uDensity;
  float width = uLineWidth * (1.0 + lit * 1.4 + hot * 0.9);
  float thread = 0.62 + 0.38 * hash(vec2(floor(lc + 0.5), 3.7));
  float split = uSpread * (0.5 + lit * 1.3) * max(fwidth(lc), 1e-5);
  float cg = coverage(lc, width);
  float cr = coverage(lc + split, width);
  float cb = coverage(lc - split, width);

  float fw = max(fwidth(lc), 1e-5);
  float dist = abs(fract(lc + 0.5) - 0.5) / fw;
  float crowd = smoothstep(0.2, 0.55, fw);
  float halo = exp(-dist / (3.0 + uGlow * 9.0)) * (1.0 - crowd) * uGlow * lit * 1.15;

  float base = 0.11 * reveal;
  float level = (base + lit * (1.0 - base)) * thread * uBrightness;

  vec3 tone = mix(uColor1, uColor2, smoothstep(0.05, 0.75, lit));
  tone = mix(tone, uColor3, hot);
  vec3 haloTone = mix(uColor1, uColor2, 0.65);

  float vx = smoother((1.0 - abs(uv.x / (uResolution.x / uResolution.y))) / 0.6);
  float vy = smoother((1.0 - abs(uv.y)) / 0.6);
  float vignette = mix(1.0, vx * vy, uVignette);

  vec3 cover3 = vec3(cr, cg, cb);
  float alphaLine = max(max(cr, cg), cb) * level;
  vec3 colLine = tone * cover3 * level;

  float grain = (hash(gl_FragCoord.xy + fract(uTime) * 91.7) - 0.5) * uGrain;
  float scan = 1.0 - uScanline * 0.55 * (0.5 + 0.5 * cos(gl_FragCoord.y * 6.2831853 / (3.0 * uRatio)));

  if (uLightMode > 0.5) {
    float ink = clamp(alphaLine * vignette * scan, 0.0, 1.0);
    float wash = clamp(halo * 0.28 * vignette, 0.0, 1.0);
    float alpha = clamp(ink + wash * (1.0 - ink) + grain * 0.5 * ink, 0.0, 1.0) * uOpacity;
    vec3 col = (tone * ink + haloTone * wash * (1.0 - ink)) / max(ink + wash * (1.0 - ink), 1e-4);
    fragColor = vec4(col * alpha, alpha);
    return;
  }

  vec3 col = (colLine + haloTone * halo) * vignette * scan;
  float alpha = clamp(max(alphaLine, halo) * vignette * scan + grain * max(alphaLine, 0.04), 0.0, 1.0);
  col = clamp(col + grain * 0.6 * alpha, 0.0, 1.0);
  col = min(col, vec3(alpha));
  fragColor = vec4(col * uOpacity, alpha * uOpacity);
}`,u=(e,t,n)=>Math.min(n,Math.max(t,e)),d=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},f=e=>{let t=d(e,e.VERTEX_SHADER,c),n=d(e,e.FRAGMENT_SHADER,l),r=e.createProgram();if(!t||!n||!r)return null;if(e.attachShader(r,t),e.attachShader(r,n),e.linkProgram(r),e.deleteShader(t),e.deleteShader(n),!e.getProgramParameter(r,e.LINK_STATUS))return e.deleteProgram(r),null;let i={},a=e.getProgramParameter(r,e.ACTIVE_UNIFORMS);for(let t=0;t<a;t++){let n=e.getActiveUniform(r,t);n&&(i[n.name.replace(/\[0\]$/,``)]=e.getUniformLocation(r,n.name))}return{program:r,uniforms:i}},p=e=>{let t=String(e||`#ffffff`).replace(`#`,``).trim();(t.length===3||t.length===4)&&(t=t.slice(0,3).split(``).map(e=>e+e).join(``));let n=parseInt(t.slice(0,6),16);return Number.isNaN(n)?[1,1,1]:[(n>>16&255)/255,(n>>8&255)/255,(n&255)/255]},m=({color1:e=`#5227FF`,color2:t=`#FF9FFC`,color3:n=`#FFFFFF`,speed:c=.5,sweepSpeed:l=.25,sweepWidth:d=1.6,trail:m=.5,reverse:h=!1,scale:g=1.5,frequency:_=2,ripple:v=.22,bandDensity:y=11,lineWidth:b=1.2,glow:x=.6,scanDirection:S=`vertical`,colorSpread:C=.7,brightness:w=1,vignette:T=.3,scanline:E=!0,scanlineIntensity:D=.5,grain:O=!0,grainIntensity:k=.04,opacity:A=1,mouseInteraction:j=!0,mouseRadius:M=.5,mouseStrength:N=.7,mouseMode:P=`repel`,clickEffect:F=`ping`,intro:I=!0,lightMode:L=!1,dpr:R,className:z=``,style:B})=>{let V=(0,r.useRef)(null),H=(0,r.useRef)(null),U=(0,r.useRef)(null),W={color1:e,color2:t,color3:n,speed:c,sweepSpeed:h?-l:l,sweepWidth:Math.max(.05,d),trail:u(m,0,1),scale:Math.max(.05,g),frequency:_,ripple:v,bandDensity:Math.max(.5,y),lineWidth:Math.max(.2,b),glow:Math.max(0,x),direction:s[S]??0,colorSpread:u(C,0,1),brightness:Math.max(0,w),vignette:u(T,0,1),scanline:E?u(D,0,1):0,grain:O?Math.max(0,k):0,opacity:u(A,0,1),mouseInteraction:j,mouseRadius:Math.max(.05,M),mouseStrength:Math.max(0,N),attract:P===`attract`,clickEffect:F,intro:I,lightMode:L,dpr:R},G=(0,r.useRef)(W);return G.current=W,(0,r.useEffect)(()=>{let e=V.current,t=H.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1});if(!e||!t||!n)return;let r=f(n);if(!r)return;let i=r.uniforms,s=n.createVertexArray(),c=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,l={width:1,height:1,ratio:1},d={x:0,y:0,inside:!1},m={x:0,y:0,ready:!1},h=new Float32Array(18);for(let e=0;e<a;e++)h[e*3+2]=-1;let g=0,_=0,v=0,y=-.39,b=0,x=G.current.intro&&!c?0:1,S=0,C=0,w=!0,T=0,E=(e,t)=>[(e*2-l.width)/l.height,(l.height-t*2)/l.height],D=()=>{let e=G.current;n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.useProgram(r.program),n.uniform2f(i.uResolution,t.width,t.height),n.uniform1f(i.uWave,v),n.uniform1f(i.uSweep,y),n.uniform1f(i.uSweepWidth,e.sweepWidth),n.uniform1f(i.uTrail,e.trail),n.uniform1f(i.uScale,e.scale),n.uniform1f(i.uFrequency,e.frequency),n.uniform1f(i.uRipple,e.ripple),n.uniform1f(i.uDensity,e.bandDensity),n.uniform1f(i.uLineWidth,e.lineWidth*l.ratio),n.uniform1f(i.uGlow,e.glow),n.uniform1f(i.uDirection,e.direction),n.uniform1f(i.uSpread,e.colorSpread),n.uniform1f(i.uBrightness,e.brightness),n.uniform1f(i.uVignette,e.vignette),n.uniform1f(i.uOpacity,e.opacity),n.uniform1f(i.uScanline,e.scanline),n.uniform1f(i.uRatio,l.ratio),n.uniform1f(i.uGrain,e.grain),n.uniform1f(i.uTime,b),n.uniform2f(i.uMouse,m.x,m.y),n.uniform1f(i.uPresence,e.mouseInteraction?_:0),n.uniform1f(i.uMouseRadius,e.mouseRadius),n.uniform1f(i.uMouseStrength,e.mouseStrength),n.uniform1f(i.uAttract,+!!e.attract),n.uniform3fv(i.uPings,h),n.uniform1f(i.uIntro,x),n.uniform1f(i.uLightMode,+!!e.lightMode),n.uniform3fv(i.uColor1,p(e.color1)),n.uniform3fv(i.uColor2,p(e.color2)),n.uniform3fv(i.uColor3,p(e.color3)),n.enable(n.BLEND),n.blendFunc(n.ONE,n.ONE_MINUS_SRC_ALPHA),n.bindVertexArray(s),n.drawArrays(n.TRIANGLES,0,3)},O=G.current.dpr,k=()=>{let n=G.current;O=n.dpr,l.width=Math.max(1,e.clientWidth),l.height=Math.max(1,e.clientHeight),l.ratio=Math.min(n.dpr||window.devicePixelRatio||1,2),t.width=Math.max(1,Math.round(l.width*l.ratio)),t.height=Math.max(1,Math.round(l.height*l.ratio)),D(),j()},A=e=>{if(S=0,!w||document.hidden)return;let t=G.current;t.dpr!==O&&k();let n=C?u((e-C)/1e3,0,.05):1/60;C=e,b+=n,c||(v+=n*t.speed,y+=n*t.sweepSpeed),x<1&&(x=Math.min(1,x+n/o));let r=E(d.x,d.y),i=1-Math.exp(-n/.09);m.x+=(r[0]-m.x)*i,m.y+=(r[1]-m.y)*i,_+=((d.inside&&t.mouseInteraction?1:0)-_)*(1-Math.exp(-n/.3));let s=!c&&(t.speed!==0||t.sweepSpeed!==0)||x<1||_>.001;for(let e=0;e<a;e++)h[e*3+2]<0||(h[e*3+2]+=n,h[e*3+2]>4?h[e*3+2]=-1:s=!0);D(),T=s?0:T+n,T<.5&&(S=requestAnimationFrame(A))};function j(){T=0,!S&&w&&!document.hidden&&(C=0,S=requestAnimationFrame(A))}let M=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;return{x:r,y:i,inside:r>=0&&i>=0&&r<=n.width&&i<=n.height}},N=e=>{let{x:t,y:n,inside:r}=M(e),i=d.inside;if(d.inside=r,r&&(d.x=t,d.y=n,!i||!m.ready)){let[e,r]=E(t,n);m.x=e,m.y=r,m.ready=!0}(r||i)&&j()},P=e=>{if(G.current.clickEffect!==`ping`||c)return;let{x:t,y:n,inside:r}=M(e);if(!r)return;let[i,o]=E(t,n);h[g*3]=i,h[g*3+1]=o,h[g*3+2]=0,g=(g+1)%a,j()},F=()=>{d.inside=!1,j()},I=()=>j(),L=new ResizeObserver(k);L.observe(e);let R=new IntersectionObserver(e=>{w=e.some(e=>e.isIntersecting),w&&j()});return R.observe(e),window.addEventListener(`pointermove`,N,{passive:!0}),window.addEventListener(`pointerdown`,P,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,F),document.addEventListener(`visibilitychange`,I),k(),U.current=j,()=>{cancelAnimationFrame(S),U.current=null,L.disconnect(),R.disconnect(),window.removeEventListener(`pointermove`,N),window.removeEventListener(`pointerdown`,P),document.documentElement.removeEventListener(`pointerleave`,F),document.removeEventListener(`visibilitychange`,I),n.deleteVertexArray(s),n.deleteProgram(r.program),t.isConnected||n.getExtension(`WEBGL_lose_context`)?.loseContext()}},[]),(0,r.useEffect)(()=>{U.current?.()}),(0,i.jsx)(`div`,{ref:V,className:[`relative w-full h-full overflow-hidden`,z].filter(Boolean).join(` `),style:B,children:(0,i.jsx)(`canvas`,{ref:H,className:`block w-full h-full`,"aria-hidden":`true`})})};export{m as default};