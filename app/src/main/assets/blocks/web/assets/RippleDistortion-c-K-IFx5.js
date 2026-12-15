import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{a as r,i,n as ee,o as te,r as a,t as ne}from"./Triangle-CxvaD6kv.js";import{t as re}from"./RenderTarget-yTJj73BA.js";var o=e(n(),1),s=t(),c=100,l={low:.4,medium:.7,high:1},u=1.5,ie=Math.log(500),ae=`
precision highp float;

attribute vec2 position;
attribute vec2 uv;
attribute vec2 iOffset;
attribute vec2 iScale;
attribute float iOpacity;

varying vec2 vUv;
varying float vOpacity;

void main() {
  vUv = uv;
  vOpacity = iOpacity;
  gl_Position = vec4(iOffset + position * iScale, 0.0, 1.0);
}
`,d=`
precision highp float;

varying vec2 vUv;
varying float vOpacity;

uniform float uRings;

const float PI = 3.141592653589793;
const float EDGE = 0.006737947;

void main() {
  vec2 p = vUv * 2.0 - 1.0;
  float r = dot(p, p);
  if (r > 1.0) discard;

  float brush = (exp(-r * 5.0) - EDGE) / (1.0 - EDGE);

  brush *= 0.55 + 0.45 * cos(sqrt(r) * PI * 2.0 * uRings);

  gl_FragColor = vec4(vec3(brush * vOpacity * vOpacity), 1.0);
}
`,oe=`
precision highp float;
attribute vec2 position;
attribute vec2 uv;
varying vec2 vUv;
void main() {
  vUv = uv;
  gl_Position = vec4(position, 0.0, 1.0);
}
`,se=`
precision highp float;

varying vec2 vUv;

uniform sampler2D uTexture;
uniform sampler2D uDisplacement;
uniform vec2 uResolution;
uniform vec2 uTextureSize;
uniform vec2 uTexel;
uniform vec3 uTint;
uniform vec3 uHighlight;
uniform float uStrength;
uniform float uSwirl;
uniform float uDispersion;
uniform float uGlint;
uniform float uTintAmount;
uniform float uGrayscale;

const float TAU = 6.283185307179586;

vec2 coverUV(vec2 uv) {
  vec2 safe = max(uTextureSize, vec2(1.0));
  vec2 s = uResolution / safe;
  vec2 scaledSize = safe * max(s.x, s.y);
  vec2 offset = (uResolution - scaledSize) * 0.5;
  return (uv * uResolution - offset) / scaledSize;
}

void main() {
  float amount = texture2D(uDisplacement, vUv).r;
  vec2 base = coverUV(vUv);

  float theta = amount * uSwirl * TAU;
  vec2 dir = vec2(sin(theta), cos(theta));
  vec2 push = dir * amount * uStrength;

  vec3 color;
  if (uDispersion > 0.001) {
    float split = uDispersion * 0.25;
    color.r = texture2D(uTexture, base + push * (1.0 + split)).r;
    color.g = texture2D(uTexture, base + push).g;
    color.b = texture2D(uTexture, base + push * (1.0 - split)).b;
  } else {
    color = texture2D(uTexture, base + push).rgb;
  }

  if (uGrayscale > 0.001) {
    color = mix(color, vec3(dot(color, vec3(0.2126, 0.7152, 0.0722))), uGrayscale);
  }

  if (uTintAmount > 0.001) {
    color = mix(color, color * uTint * 1.9, clamp(amount * 1.6, 0.0, 1.0) * uTintAmount);
  }

  if (uGlint > 0.001) {
    float ex = texture2D(uDisplacement, vUv + vec2(uTexel.x, 0.0)).r - texture2D(uDisplacement, vUv - vec2(uTexel.x, 0.0)).r;
    float ey = texture2D(uDisplacement, vUv + vec2(0.0, uTexel.y)).r - texture2D(uDisplacement, vUv - vec2(0.0, uTexel.y)).r;
    vec3 normal = normalize(vec3(-ex * 26.0, -ey * 26.0, 1.0));
    vec3 light = normalize(vec3(-0.35, 0.55, 1.0));
    float raw = pow(max(dot(normal, light), 0.0), 22.0);
    float flatSpec = pow(max(light.z, 0.0), 22.0);
    color += uHighlight * clamp((raw - flatSpec) / max(1.0 - flatSpec, 0.0001), 0.0, 1.0) * uGlint;
  }

  gl_FragColor = vec4(color, 1.0);
}
`,f=e=>{let t=e.replace(`#`,``),n=t.length===3?t.split(``).map(e=>e+e).join(``):t,r=parseInt(n,16);return Number.isNaN(r)?[1,1,1]:[(r>>16&255)/255,(r>>8&255)/255,(r&255)/255]},p=({src:e=`https://images.unsplash.com/photo-1782977389500-dd7adad33ebe?q=80&w=3416&auto=format&fit=crop&ixlib=rb-4.1.0&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D`,brushSize:t=150,strength:n=.2,swirl:p=1,rings:m=4,spread:h=5,fade:g=3,spacing:_=15,dispersion:v=0,glint:y=0,tint:b=`#a855f7`,tintAmount:x=.1,grayscale:S=!0,highlightColor:C=`#ffffff`,trigger:w=`hover`,clickStrength:T=2,quality:E=`low`,enabled:D=!0,className:O=``,style:k})=>{let A=(0,o.useRef)(null),j=(0,o.useRef)({}),M=(0,o.useRef)(null);return j.current={brushSize:t,spread:h,fade:g,spacing:_,clickStrength:T,trigger:w,enabled:D},(0,o.useEffect)(()=>{let t=A.current;if(!t)return;let o=typeof window<`u`&&window.matchMedia&&window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,s=new i({alpha:!1,antialias:!1,dpr:Math.min(window.devicePixelRatio||1,2)}),h=s.gl;h.clearColor(0,0,0,1);let g=h.canvas;g.style.width=`100%`,g.style.height=`100%`,g.style.display=`block`,t.appendChild(g);let _=new ee(h,{generateMipmaps:!1,minFilter:h.LINEAR,magFilter:h.LINEAR,wrapS:h.CLAMP_TO_EDGE,wrapT:h.CLAMP_TO_EDGE}),w=!1,T=new window.Image;T.crossOrigin=`anonymous`,T.decoding=`async`,T.onload=()=>{w||(_.image=T,z.uTextureSize.value=[T.naturalWidth||1,T.naturalHeight||1])},T.src=e;let D=new Float32Array(200),O=new Float32Array(200),k=new Float32Array(c),N=Array.from({length:c},()=>({x:0,y:0,scale:u,target:u,size:1,opacity:0})),P=0,F=new te(h,{position:{size:2,data:new Float32Array([-1,-1,1,-1,-1,1,-1,1,1,-1,1,1])},uv:{size:2,data:new Float32Array([0,0,1,0,0,1,0,1,1,0,1,1])},iOffset:{instanced:1,size:2,data:D},iScale:{instanced:1,size:2,data:O},iOpacity:{instanced:1,size:1,data:k}}),I={uRings:{value:m}},L=new r(h,{vertex:ae,fragment:d,uniforms:I,transparent:!0,depthTest:!1,depthWrite:!1,cullFace:!1});L.setBlendFunc(h.ONE,h.ONE);let ce=new a(h,{geometry:F,program:L,frustumCulled:!1}),R=new re(h,{width:2,height:2,depth:!1,minFilter:h.LINEAR,magFilter:h.LINEAR,wrapS:h.CLAMP_TO_EDGE,wrapT:h.CLAMP_TO_EDGE}),z={uTexture:{value:_},uDisplacement:{value:R.texture},uResolution:{value:[1,1]},uTextureSize:{value:[1,1]},uTexel:{value:[1,1]},uTint:{value:f(b)},uHighlight:{value:f(C)},uStrength:{value:n},uSwirl:{value:p},uDispersion:{value:v},uGlint:{value:y},uTintAmount:{value:x},uGrayscale:{value:+!!S}},le=new a(h,{geometry:new ne(h),program:new r(h,{vertex:oe,fragment:se,uniforms:z,depthTest:!1,depthWrite:!1})});M.current={wave:I,composite:z};let B=1,V=1,H=!1,U=()=>{B=Math.max(1,t.clientWidth),V=Math.max(1,t.clientHeight),s.setSize(B,V),z.uResolution.value=[B,V];let e=l[E]||l.high,n=Math.max(2,Math.round(B*e)),r=Math.max(2,Math.round(V*e));R.setSize(n,r),z.uTexel.value=[1/n,1/r]},W=new ResizeObserver(()=>{H=!0});W.observe(t),U();let G=(e,t,n)=>{let r=j.current,i=N[P];P=(P+1)%c,i.x=e,i.y=t,i.scale=u*n,i.target=u*Math.max(1,r.spread)*n,i.size=Math.max(1,r.brushSize),i.opacity=1},K=(e,n)=>{let r=t.getBoundingClientRect();return r.width===0||r.height===0||e<r.left||e>r.right||n<r.top||n>r.bottom?null:[e-r.left,r.height-(n-r.top)]},q=0,J=0,Y=e=>{let t=j.current;if(!t.enabled||o||t.trigger===`click`)return;let n=K(e.clientX,e.clientY);if(!n)return;let r=Math.max(1,t.spacing);(Math.abs(n[0]-q)>r||Math.abs(n[1]-J)>r)&&(G(n[0],n[1],1),q=n[0],J=n[1])},X=e=>{let t=j.current;if(!t.enabled||o||t.trigger===`hover`)return;let n=K(e.clientX,e.clientY);n&&G(n[0],n[1],Math.max(1,t.clickStrength))};window.addEventListener(`pointermove`,Y,{passive:!0}),window.addEventListener(`pointerdown`,X,{passive:!0});let Z=0,Q=0,$=e=>{H&&(H=!1,U()),Z=requestAnimationFrame($);let t=Q?Math.min(.05,(e-Q)/1e3):0;Q=e;let n=j.current,r=o?0:1-Math.exp(-t*1.09),i=o?1:Math.exp(-t*ie/Math.max(.15,n.fade));for(let e=0;e<c;e+=1){let t=N[e];if(t.opacity<=0){k[e]=0;continue}if(t.opacity*=i,t.scale+=(t.target-t.scale)*r,t.opacity<.002){t.opacity=0,k[e]=0;continue}let n=t.scale*t.size/2;D[e*2]=t.x/B*2-1,D[e*2+1]=t.y/V*2-1,O[e*2]=n/B*2,O[e*2+1]=n/V*2,k[e]=t.opacity}F.attributes.iOffset.needsUpdate=!0,F.attributes.iScale.needsUpdate=!0,F.attributes.iOpacity.needsUpdate=!0,s.render({scene:ce,target:R,clear:!0}),s.render({scene:le})};return Z=requestAnimationFrame($),()=>{w=!0,cancelAnimationFrame(Z),W.disconnect(),window.removeEventListener(`pointermove`,Y),window.removeEventListener(`pointerdown`,X),M.current=null,g.parentNode===t&&t.removeChild(g);let e=h.getExtension(`WEBGL_lose_context`);e&&e.loseContext()}},[e,E]),(0,o.useEffect)(()=>{let e=M.current;e&&(e.wave.uRings.value=m,e.composite.uStrength.value=n,e.composite.uSwirl.value=p,e.composite.uDispersion.value=v,e.composite.uGlint.value=y,e.composite.uTintAmount.value=x,e.composite.uGrayscale.value=+!!S,e.composite.uHighlight.value=f(C),e.composite.uTint.value=f(b))},[m,n,p,v,y,x,S,C,b]),(0,s.jsx)(`div`,{ref:A,className:`relative w-full h-full overflow-hidden bg-black [&>canvas]:block [&>canvas]:w-full [&>canvas]:h-full ${O}`.trim(),style:k})};export{p as default};