import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=12,o=3,s=15,c=128,l=`
const vec2 corners[3] = vec2[3](vec2(-1.0, -1.0), vec2(3.0, -1.0), vec2(-1.0, 3.0));
void main() {
  gl_Position = vec4(corners[gl_VertexID], 0.0, 1.0);
}`,u=`
layout(location = 0) in vec2 aSegment;
uniform mat3 uForward;
uniform vec2 uResolution;
uniform float uUnit;
uniform vec2 uCenter;
uniform vec4 uShape[SLOTS];
uniform vec4 uFrame[SLOTS];
uniform float uReach;
uniform float uSplit;
flat out int vSlot;
out vec2 vPlane;
void main() {
  vec4 shape = uShape[gl_InstanceID];
  vec2 origin = uCenter + uFrame[gl_InstanceID].xy;
  float angle = aSegment.x * 6.2831853;
  vec2 direction = vec2(cos(angle), sin(angle));
  vec3 inner = uForward * vec3(origin + direction * shape.x, 1.0);
  vec3 outer = uForward * vec3(origin + direction * (shape.x + 0.01), 1.0);
  float pixels = length(outer.xy / outer.z - inner.xy / inner.z) * 100.0 * uUnit;
  float band = uReach / max(pixels, 1e-3) + uSplit * shape.x;
  vec2 plane = origin + direction * max(shape.x + aSegment.y * band, 0.0);
  vec3 screen = uForward * vec3(plane, 1.0);
  gl_Position = vec4(screen.xy * (2.0 * uUnit / uResolution), 0.0, screen.z);
  vPlane = plane;
  vSlot = gl_InstanceID;
}`,d=`
uniform vec2 uResolution;
uniform vec2 uScale;
uniform float uUnit;
uniform mat3 uInverse;
uniform vec2 uCenter;
uniform int uCount;
uniform vec4 uShape[SLOTS];
uniform vec4 uFrame[SLOTS];
uniform vec4 uTint[SLOTS];
uniform vec4 uHover;
uniform vec2 uBounds;
uniform float uSplit;
uniform float uOpacity;

out vec4 fragColor;

float hash(vec2 p) {
  vec3 q = fract(vec3(p.xyx) * 0.1031);
  q += dot(q, q.yzx + 33.33);
  return fract((q.x + q.y) * q.z);
}

float angleOf(vec2 v) {
  vec2 a = abs(v);
  float t = min(a.x, a.y) / max(max(a.x, a.y), 1e-6);
  float r = t * (0.5 + 0.1738 * (1.0 - t));
  return a.y > a.x ? 1.0 - r : r;
}

float nearness(vec2 plane) {
  vec2 offset = plane - uHover.xy;
  return uHover.z * exp(-dot(offset, offset) * uHover.w);
}

vec3 prismOf(vec3 tint) {
  return mix(tint, vec3(dot(tint, vec3(0.3333))), 0.65) * 0.85;
}

vec4 toneMap(vec3 light) {
  float peak = max(max(light.r, light.g), light.b);
  if (peak <= 0.0) return vec4(0.0);
  float level = 1.0 - exp(-peak);
  vec3 color = mix(light * (level / peak), vec3(level), smoothstep(1.4, 3.6, peak) * 0.4);
  return vec4(color, level);
}
`,f=`
uniform vec4 uHalo;
uniform vec3 uRange;

float haloOf(float d) {
  float fall = exp(-d * uHalo.y);
  float tight = fall * fall;
  tight *= tight;
  float window = clamp(1.0 - (d - uRange.x) * uRange.y, 0.0, 1.0);
  return (uHalo.z * tight + uHalo.w * fall) * window * window;
}

void main() {
  vec3 projected = uInverse * vec3((gl_FragCoord.xy * uScale - 0.5 * uResolution) / uUnit, 1.0);
  vec2 plane = projected.xy / projected.z;
  vec2 base = plane - uCenter;
  float reach = length(base);
  if (projected.z <= 0.0 || reach < uBounds.x || reach > uBounds.y) {
    fragColor = vec4(0.0);
    return;
  }
  float boost = 1.0 + 1.6 * nearness(plane);
  float limit = uRange.z + uSplit;
  vec3 light = vec3(0.0);
  float alpha = 0.0;

  for (int i = 0; i < SLOTS; i++) {
    if (i >= uCount) break;
    vec4 shape = uShape[i];
    vec4 frame = uFrame[i];
    vec2 w = base - frame.xy;
    float len = length(w);
    float d = abs(len - shape.x);
    if (d > limit) continue;
    float a = angleOf(vec2(dot(w, frame.zw), frame.z * w.y - frame.w * w.x));
    if (a > shape.w) continue;
    float energy = shape.y * max(exp(-shape.z * a * a * a) - 0.002, 0.0) * boost;
    vec3 tint = uTint[i].rgb;
#ifdef PRISM
    float offset = uSplit * shape.x;
    vec3 halo = vec3(haloOf(abs(len - shape.x - offset)), haloOf(d), haloOf(abs(len - shape.x + offset)));
#else
    vec3 halo = vec3(haloOf(d));
#endif
#ifdef LIGHT
    float layer = clamp(energy * dot(halo, vec3(0.3333)), 0.0, 1.0);
    light = tint * layer + light * (1.0 - layer);
    alpha = layer + alpha * (1.0 - layer);
#else
#ifdef PRISM
    tint = prismOf(tint);
#endif
    light += tint * energy * halo;
#endif
  }
#ifdef LIGHT
  fragColor = vec4(light, alpha);
#elif defined(PACKED)
  fragColor = vec4(1.0 - exp(-light), 1.0);
#else
  fragColor = vec4(light, 1.0);
#endif
}`,p=`
uniform sampler2D uGlow;
uniform float uGrain;
uniform float uTime;

void main() {
  vec4 glow = texture(uGlow, gl_FragCoord.xy / uResolution);
  float grain = 1.0;
  if (uGrain > 0.0) grain += uGrain * (hash(gl_FragCoord.xy + fract(uTime * 7.31) * 413.0) - 0.5) * 1.8;
  float dither = (hash(gl_FragCoord.xy) - 0.5) / 255.0;
#ifdef LIGHT
  float alpha = clamp(glow.a * grain, 0.0, 1.0);
  if (alpha <= 0.0) {
    fragColor = vec4(0.0);
    return;
  }
  vec3 ink = glow.rgb * grain;
  alpha = clamp(alpha + dither, 0.0, 1.0);
  fragColor = vec4(min(ink, vec3(alpha)), alpha) * uOpacity;
#else
#ifdef PACKED
  vec3 light = -log(1.0 - min(glow.rgb, vec3(0.9995))) * grain;
#else
  vec3 light = glow.rgb * grain;
#endif
  vec4 color = toneMap(light);
  if (color.a <= 0.0) {
    fragColor = vec4(0.0);
    return;
  }
  float alpha = clamp(color.a + dither, 0.0, 1.0);
  fragColor = vec4(min(color.rgb, vec3(alpha)), alpha) * uOpacity;
#endif
}`,m=`
flat in int vSlot;
in vec2 vPlane;
uniform float uWidth;

float coverage(float pixels, float halfWidth) {
  return clamp(max(halfWidth, 0.5) - pixels + 0.5, 0.0, 1.0) * min(halfWidth * 2.0, 1.0);
}

void main() {
  vec4 shape = uShape[vSlot];
  vec4 frame = uFrame[vSlot];
  vec4 tint = uTint[vSlot];
  vec2 w = vPlane - uCenter - frame.xy;
  float len = length(w);
  float stretch = 1.0 / max(length(vec2(dFdx(len), dFdy(len))), 1e-6);
  float a = angleOf(vec2(dot(w, frame.zw), frame.z * w.y - frame.w * w.x));
  float near = nearness(vPlane);
  float energy = shape.y * max(exp(-shape.z * a * a * a) - 0.002, 0.0) * (1.0 + 1.6 * near) * step(a, shape.w);
  float halfWidth = uWidth * (1.0 + 0.45 * near) * max(1.0 - a, 0.5) * tint.w;
  float pixels = abs(len - shape.x) * stretch;
#ifdef PRISM
  float offset = uSplit * shape.x;
  vec3 core = vec3(
    coverage(abs(len - shape.x - offset) * stretch, halfWidth),
    coverage(pixels, halfWidth),
    coverage(abs(len - shape.x + offset) * stretch, halfWidth)
  );
#else
  vec3 core = vec3(coverage(pixels, halfWidth));
#endif
#ifdef LIGHT
  float hot = core.g * clamp(1.0 - pixels / max(halfWidth * 0.35, 0.3), 0.0, 1.0);
  float layer = energy * max(max(core.r, core.g), core.b);
  if (layer <= 0.0) discard;
#ifdef PRISM
  vec3 color = clamp(1.0 - (1.0 - tint.rgb) * core * 1.4, 0.0, 1.0);
#else
  vec3 color = tint.rgb;
#endif
  color = mix(color, vec3(1.0), hot * 0.7);
  fragColor = vec4(color * layer, layer) * uOpacity;
#else
#ifdef PRISM
  vec4 color = toneMap(prismOf(tint.rgb) * energy * core * 1.7);
#else
  vec4 color = toneMap(tint.rgb * energy * core * 1.7);
#endif
  if (color.a <= 0.0) discard;
  fragColor = color * uOpacity;
#endif
}`,h=(e,t)=>[`#version 300 es`,`precision highp float;`,`#define SLOTS ${s}`,...t.map(e=>`#define ${e}`),e].join(`
`),g={glow:f,compose:p,line:m},_=[`glow`,`compose`,`line`],v=[`pulse`,`ripple`,`breathe`],y=3.45,b=.5,x=2.6,S=1.1,ee=.9,C=(e,t,n)=>Math.min(n,Math.max(t,e)),w=(e,t,n)=>{let r=C((n-e)/(t-e),0,1);return r*r*(3-2*r)},te=e=>Math.min(w(0,.7,e),1-w(.5,3.25,e)),T=e=>e<=.04045?e/12.92:((e+.055)/1.055)**2.4,E=e=>{let t=String(e||``).trim(),n=/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(t);if(n){let e=n[1].length===3?n[1].replace(/./g,e=>e+e):n[1];return[0,2,4].map(t=>parseInt(e.slice(t,t+2),16)/255)}let r=/^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)/i.exec(t);if(r)return[r[1],r[2],r[3]].map(e=>C(parseFloat(e)/255,0,1));if(typeof document<`u`){let e=document.createElement(`canvas`).getContext(`2d`);if(e){e.fillStyle=`#000000`,e.fillStyle=t;let n=String(e.fillStyle);if(n!==`#000000`||/^(#0{3}|#0{6}|black)$/i.test(t))return E(n)}}return[.66,.33,.97]},D=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},ne=(e,t,n)=>{let r=D(e,e.VERTEX_SHADER,t),i=D(e,e.FRAGMENT_SHADER,n),a=r&&i?e.createProgram():null;return!r||!i||!a?(r&&e.deleteShader(r),i&&e.deleteShader(i),null):(e.attachShader(a,r),e.attachShader(a,i),e.linkProgram(a),{program:a,vertex:r,fragment:i})},re=(e,t)=>{let{program:n,vertex:r,fragment:i}=t,a=e.getProgramParameter(n,e.LINK_STATUS);if(!a&&!e.isContextLost()){let t=[r,i].filter(t=>!e.getShaderParameter(t,e.COMPILE_STATUS));t.length?t.forEach(t=>console.error(e.getShaderInfoLog(t))):console.error(e.getProgramInfoLog(n))}if(e.deleteShader(r),e.deleteShader(i),!a)return e.deleteProgram(n),null;let o={},s=e.getProgramParameter(n,e.ACTIVE_UNIFORMS);for(let t=0;t<s;t++){let r=e.getActiveUniform(n,t);r&&(o[r.name.replace(/\[0\]$/,``)]=e.getUniformLocation(n,r.name))}return{program:n,uniforms:o}},O=e=>{let[t,n,r,i,a,o,s,c,l]=e,u=a*l-o*c,d=o*s-i*l,f=i*c-a*s,p=t*u+n*d+r*f;return[u,r*c-n*l,n*o-r*a,d,t*l-r*s,r*i-t*o,f,n*s-t*c,t*a-n*i].map(e=>e/p)},ie=(e,t)=>{let n=e*Math.PI/180,r=t*Math.PI/180,i=Math.cos(n),a=Math.sin(n),o=Math.cos(r),s=Math.sin(r),c=[o,s*a,0,0,i,0,s*i/x,-a/x,1];return{forward:c,inverse:O(c)}},ae=(e,t,n)=>{let r=e[6]*t+e[7]*n+e[8];return[(e[0]*t+e[1]*n+e[2])/r,(e[3]*t+e[4]*n+e[5])/r,r]},k=({color:e=`#A855F7`,colorTwo:t=`#6366F1`,ringCount:n=6,motion:s=`pulse`,speed:f=1,lineThickness:p=2,glow:m=1,baseRadius:x=.35,radiusStep:D=.1,expansion:O=.1,taper:k=1.5,rotation:A=0,spin:oe=0,tilt:se=0,dispersion:j=0,grain:M=0,opacity:N=1,followMouse:P=!1,mouseInfluence:F=.2,hoverScale:I=1.2,hoverIntensity:L=1,parallax:R=.05,clickBurst:z=!0,intro:B=!0,theme:V=`dark`,maxDevicePixelRatio:H=2,className:U=``,style:ce})=>{let W=(0,r.useRef)(null),G=(0,r.useRef)(null),K=(0,r.useRef)(null),q=(0,r.useRef)(0),[le,ue]=(0,r.useState)(0),J=V===`light`,Y=E(e),de=E(t),X={color:J?Y:Y.map(T),colorTwo:J?de:de.map(T),ringCount:C(Math.round(n),1,a),motion:v.includes(s)?s:`pulse`,speed:Math.max(0,f),lineThickness:Math.max(.25,p),glow:C(m,0,3),baseRadius:Math.max(.01,x),radiusStep:Math.max(0,D),expansion:O,taper:Math.max(.5,k),rotation:A*Math.PI/180,spin:oe,tilt:C(se,-80,80),dispersion:C(j,0,1),grain:C(M,0,1),opacity:C(N,0,1),followMouse:P,mouseInfluence:F,hoverScale:Math.max(.5,I),hoverIntensity:Math.max(0,L),parallax:R,clickBurst:z,intro:B,light:J,maxRatio:C(H,.5,3)},Z=(0,r.useRef)(X);return Z.current=X,(0,r.useEffect)(()=>{K.current?.()}),(0,r.useEffect)(()=>{let e=W.current,t=G.current;if(!e||!t)return;cancelAnimationFrame(q.current),q.current=0;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`default`});if(!n)return;let r=n.getExtension(`KHR_parallel_shader_compile`),i=new Map,a=e=>!r||e.jobs.every(e=>!e||n.getProgramParameter(e.program,r.COMPLETION_STATUS_KHR)),s=e=>{e.programs=e.jobs.map(e=>e&&re(n,e)),e.jobs=[],e.pending=!1},f=e=>{let t=e.join(`,`),a=i.get(t);return a||(a={jobs:_.map(t=>ne(n,h(t===`line`?u:l,e),h(`${d}${g[t]}`,e))),programs:[],pending:!0},i.set(t,a),r||s(a)),a};if(!r&&f([]).programs.includes(null))return;let p=window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,m=n.createVertexArray(),v=n.createVertexArray(),x=n.createBuffer(),T=new Float32Array(516);for(let e=0;e<=c;e++)T.set([e/c,-1,e/c,1],e*4);n.bindVertexArray(v),n.bindBuffer(n.ARRAY_BUFFER,x),n.bufferData(n.ARRAY_BUFFER,T,n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0),n.bindVertexArray(null);let E=n.createTexture(),D=n.createFramebuffer(),O={width:0,height:0},k=!!n.getExtension(`EXT_color_buffer_float`),A=new Float32Array(60),oe=new Float32Array(60),se=new Float32Array(60),j={width:1,height:1,ratio:1,unit:1},M={x:0,y:0,inside:!1,touch:!1},N={x:0,y:0,vx:0,vy:0,hover:0,hoverVelocity:0},P=[],F=Z.current.intro&&Z.current.speed>0&&!p&&le===0,I=F?0:1.6,L=0,R=0,z=0,B=!0,V=document.visibilityState!==`hidden`,H=!1,U=null,ce=Z.current,J=e=>{let t=Z.current,n=[];t.light&&n.push(`LIGHT`),t.dispersion>0&&n.push(`PRISM`),k||n.push(`PACKED`);let r=f(n);return e&&r.pending&&a(r)&&s(r),r.pending||(U=r,ce=t),r.pending},Y=()=>{let r=Z.current,i=e.getBoundingClientRect(),a=Math.min(window.devicePixelRatio||1,r.maxRatio),o=Math.max(1,Math.round(i.width*a)),s=Math.max(1,Math.round(i.height*a));(t.width!==o||t.height!==s)&&(t.width=o,t.height=s),Object.assign(j,{width:o,height:s,ratio:a,unit:Math.max(1,Math.min(o,s))});let c=Math.max(1,Math.ceil(o/2)),l=Math.max(1,Math.ceil(s/2));if(O.width===c&&O.height===l)return;Object.assign(O,{width:c,height:l});let u=e=>{n.bindTexture(n.TEXTURE_2D,E),n.texImage2D(n.TEXTURE_2D,0,e?n.RGBA16F:n.RGBA8,c,l,0,n.RGBA,e?n.HALF_FLOAT:n.UNSIGNED_BYTE,null),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.bindFramebuffer(n.FRAMEBUFFER,D),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,E,0);let t=n.checkFramebufferStatus(n.FRAMEBUFFER)===n.FRAMEBUFFER_COMPLETE;return n.bindFramebuffer(n.FRAMEBUFFER,null),t};u(k)||(k=!1,u(!1))},de=(e,t,n)=>{let r=n>1?t/(n-1):0;if(e.motion===`ripple`){let r=n*e.radiusStep+e.expansion,i=y*Math.max(1,n)*.32,a=I/i+t/n,o=a-Math.floor(a),s=I-o*i>=-1e-4||!F?w(0,.12,o)*(1-w(.62,1,o)):0,c=o*Math.max(1,n-1);return{radius:e.baseRadius+o*r,life:s,virtual:c,mix:o,opening:1}}if(e.motion===`breathe`){let n=Math.sin(I/4*Math.PI*2-t*.55),i=F?w(t*.12,t*.12+.9,I):1;return{radius:e.baseRadius+t*e.radiusStep+e.expansion*.5*(1+n),life:(.78+.22*n)*i,virtual:t,mix:r,opening:1}}let i=I-t*b,a=(i%y+y)%y,o=F&&i<0?0:te(a);return{radius:e.baseRadius+t*e.radiusStep+(1-(1-a/y)**2)*e.expansion,life:o,virtual:t,mix:r,opening:F&&i<y?w(0,.9,i):1}},X=()=>{if(!U)return;let e=ce,r=e.ringCount,i=N.hover,a=+!p,o=1+(e.hoverScale-1)*i*a,s=N.x*a,c=N.y*a,l=ie(e.tilt-c*e.parallax*260,s*e.parallax*260),u=e.followMouse?[s*e.mouseInfluence,c*e.mouseInfluence]:[0,0],d=e.spin*I*.6,f=0,h=1/0,g=0,_=0,y=(t,n,r,i,a,o,s,c)=>{if(n<=.002)return;let l=10*t*r*r*r;A.set([t,n,l,l>6.2?Math.cbrt(6.2/l):2],f*4),oe.set([a,o,Math.cos(i),Math.sin(i)],f*4),se.set([e.color[0]+(e.colorTwo[0]-e.color[0])*s,e.color[1]+(e.colorTwo[1]-e.color[1])*s,e.color[2]+(e.colorTwo[2]-e.color[2])*s,c],f*4),h=Math.min(h,t),g=Math.max(g,t),_=Math.max(_,Math.hypot(a,o)),f++};for(let t=0;t<r;t++){let n=de(e,t,r),i=n.radius*o,a=n.life;for(let e of P){let t=L-e.start,n=(e.radius+t*ee)*o,r=Math.max(0,1-t/S)**1.5,s=(n-i)/.08;i+=.04*Math.exp(-s*s)*r,a=Math.min(1.6,a+.9*Math.exp(-s*s*1.6)*r)}let l=e.taper**+n.virtual/Math.max(.08,n.opening),u=e.rotation+d*(t%2?-1:1)*(1+t*.15);y(i,a,l,u,t*e.parallax*s,t*e.parallax*c,n.mix,1)}for(let t of P){let n=L-t.start,r=Math.max(0,1-n/S)**1.5;y((t.radius+n*ee)*o,1.5*r,.85,e.rotation,0,0,C(n/S,0,1),1.15)}if(n.bindFramebuffer(n.FRAMEBUFFER,null),n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),!f)return;let[b,x,w]=U.programs;if(!b||!x||!w)return;let te=(e.light?.3:1)*(1-e.dispersion*.45),T=.012+.033*e.glow,ne=.5*Math.min(1,e.glow)*te,re=.9*e.glow*te,k=T*4.5+.008,F=e.dispersion*.03,R=k+F*g+_+.01,z=e.lineThickness*j.ratio,B=z*(1+.45*e.hoverIntensity)*1.15+1.5,V=ae(l.inverse,M.x,M.y),H=r=>{let a=r.uniforms;return n.useProgram(r.program),n.uniform2f(a.uResolution,t.width,t.height),n.uniform1f(a.uUnit,j.unit),n.uniform2f(a.uCenter,u[0],u[1]),n.uniform1i(a.uCount,f),n.uniform4fv(a.uShape,A),n.uniform4fv(a.uFrame,oe),n.uniform4fv(a.uTint,se),n.uniform4f(a.uHover,V[0]-u[0],V[1]-u[1],i*e.hoverIntensity,1/.03),n.uniform1f(a.uSplit,F),n.uniform1f(a.uOpacity,e.opacity),a};n.bindVertexArray(m),n.bindFramebuffer(n.FRAMEBUFFER,D),n.viewport(0,0,O.width,O.height),n.clear(n.COLOR_BUFFER_BIT);let W=H(b);n.uniform2f(W.uScale,t.width/O.width,t.height/O.height),n.uniformMatrix3fv(W.uInverse,!0,l.inverse),n.uniform2f(W.uBounds,Math.max(0,h-R),g+R),n.uniform4f(W.uHalo,0,1/T,ne,re),n.uniform3f(W.uRange,k*.45,1/(k*.55),k),n.drawArrays(n.TRIANGLES,0,3),n.bindFramebuffer(n.FRAMEBUFFER,null),n.viewport(0,0,t.width,t.height);let G=H(x);n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,E),n.uniform1i(G.uGlow,0),n.uniform1f(G.uGrain,e.grain),n.uniform1f(G.uTime,L),n.drawArrays(n.TRIANGLES,0,3);let K=H(w);n.uniformMatrix3fv(K.uForward,!0,l.forward),n.uniform1f(K.uReach,B),n.uniform1f(K.uWidth,z),n.enable(n.BLEND),e.light?n.blendFunc(n.ONE,n.ONE_MINUS_SRC_ALPHA):n.blendFuncSeparate(n.ONE,n.ONE_MINUS_SRC_COLOR,n.ONE,n.ONE_MINUS_SRC_ALPHA),n.bindVertexArray(v),n.drawArraysInstanced(n.TRIANGLE_STRIP,0,258,f),n.disable(n.BLEND),n.bindVertexArray(null)},fe=e=>{if(R=0,H)return;let t=J(!0);if(!U){z=Math.max(z,e),B&&V&&(R=requestAnimationFrame(fe));return}let n=Z.current,r=C((e-z)/1e3||0,0,.05);z=Math.max(z,e),L+=r,p||(I+=r*n.speed);let i=M.inside?M.x/Math.max(1e-6,j.width/j.unit):0,a=M.inside?M.y/Math.max(1e-6,j.height/j.unit):0,o=2*Math.sqrt(70)*.9,s=Math.max(1,Math.ceil(r/(1/240))),c=r/s;for(let e=0;e<s;e++){N.vx+=(70*(i-N.x)-o*N.vx)*c,N.vy+=(70*(a-N.y)-o*N.vy)*c,N.x+=N.vx*c,N.y+=N.vy*c;let e=+!!M.inside;N.hoverVelocity+=(40*(e-N.hover)-2*Math.sqrt(40)*N.hoverVelocity)*c,N.hover+=N.hoverVelocity*c}for(let e=P.length-1;e>=0;e--)L-P[e].start>S&&P.splice(e,1);F&&I>(n.ringCount+2)*b+y&&(F=!1),X();let l=Math.abs(N.vx)+Math.abs(N.vy)+Math.abs(N.hoverVelocity)>1e-4||Math.abs(+!!M.inside-N.hover)>.001;(n.speed>0&&!p||l||P.length>0||F||t)&&B&&V&&(R=requestAnimationFrame(fe))},Q=()=>{!R&&!H&&B&&V&&(z=performance.now(),R=requestAnimationFrame(fe))},pe=()=>{Y(),J(!1),X(),Q()};K.current=pe;let me=t=>{let n=e.getBoundingClientRect(),r=t.clientX>=n.left&&t.clientX<=n.right&&t.clientY>=n.top&&t.clientY<=n.bottom,i=Math.max(1,Math.min(n.width,n.height));return{x:(t.clientX-n.left-n.width/2)/i,y:(n.top+n.height/2-t.clientY)/i,inside:r}},he=e=>{if(e.pointerType===`touch`&&!M.touch)return;let t=me(e);M.x=t.x,M.y=t.y,M.inside=t.inside,Q()},ge=e=>{let t=me(e);if(!t.inside)return;M.x=t.x,M.y=t.y,M.inside=!0,M.touch=e.pointerType===`touch`;let n=Z.current;n.clickBurst&&!p&&(P.push({start:L,radius:Math.max(.04,n.baseRadius*.45)}),P.length>o&&P.shift()),Q()},$=e=>{e.pointerType===`touch`&&(M.touch=!1,M.inside=!1,Q())},_e=()=>{M.inside=!1,Q()};window.addEventListener(`pointermove`,he,{passive:!0}),window.addEventListener(`pointerdown`,ge,{passive:!0}),window.addEventListener(`pointerup`,$,{passive:!0}),window.addEventListener(`pointercancel`,$,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,_e);let ve=e=>{e.preventDefault(),H=!0,cancelAnimationFrame(R),R=0},ye=()=>ue(e=>e+1);t.addEventListener(`webglcontextlost`,ve),t.addEventListener(`webglcontextrestored`,ye);let be=new ResizeObserver(pe);be.observe(e);let xe=new IntersectionObserver(e=>{B=e.some(e=>e.isIntersecting),Q()});xe.observe(e);let Se=()=>{V=document.visibilityState!==`hidden`,Q()};return document.addEventListener(`visibilitychange`,Se),Y(),J(!1),Q(),()=>{if(cancelAnimationFrame(R),K.current=null,be.disconnect(),xe.disconnect(),window.removeEventListener(`pointermove`,he),window.removeEventListener(`pointerdown`,ge),window.removeEventListener(`pointerup`,$),window.removeEventListener(`pointercancel`,$),document.documentElement.removeEventListener(`pointerleave`,_e),document.removeEventListener(`visibilitychange`,Se),t.removeEventListener(`webglcontextlost`,ve),t.removeEventListener(`webglcontextrestored`,ye),!n.isContextLost()){n.deleteVertexArray(m),n.deleteTexture(E),n.deleteFramebuffer(D),n.deleteVertexArray(v),n.deleteBuffer(x);let e=()=>{H||n.isContextLost()||(i.forEach((e,t)=>{(!e.pending||a(e))&&(e.jobs.forEach(e=>{e&&(n.deleteShader(e.vertex),n.deleteShader(e.fragment),n.deleteProgram(e.program))}),e.programs.forEach(e=>e&&n.deleteProgram(e.program)),i.delete(t))}),i.size&&requestAnimationFrame(e))};e()}let e=()=>{q.current=0,!t.isConnected&&!n.isContextLost()&&n.getExtension(`WEBGL_lose_context`)?.loseContext()};t.isConnected?q.current=requestAnimationFrame(e):e()}},[le]),(0,i.jsx)(`div`,{ref:W,className:`relative h-full w-full overflow-hidden ${U}`.trim(),style:ce,children:(0,i.jsx)(`canvas`,{ref:G,className:`pointer-events-none absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{k as default};