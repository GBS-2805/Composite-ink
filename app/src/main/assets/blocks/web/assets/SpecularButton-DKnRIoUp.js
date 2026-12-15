import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a={sm:`px-5 py-2.5 text-[0.875rem]`,md:`px-7 py-3.5 text-[1rem]`,lg:`px-[38px] py-[18px] text-[1.125rem]`},o=`relative isolate m-0 inline-flex cursor-pointer items-center justify-center gap-[0.5em] border-0 [font-family:inherit] font-medium leading-none tracking-[0.01em] [color:var(--sb-text-color)] [border-radius:var(--sb-radius)] [background:color-mix(in_srgb,var(--sb-tint)_calc(var(--sb-tint-opacity)*100%),transparent)] shadow-[0_10px_24px_-14px_rgba(0,0,0,0.45)] [-webkit-backdrop-filter:blur(var(--sb-blur))] [backdrop-filter:blur(var(--sb-blur))] outline-none [-webkit-tap-highlight-color:transparent] transition-transform duration-250 ease-[cubic-bezier(0.2,0.8,0.2,1)] active:scale-[0.97] focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-[3px] focus-visible:[outline-color:color-mix(in_srgb,var(--sb-text-color)_55%,transparent)] disabled:cursor-default disabled:opacity-50 disabled:active:scale-100`,s=24,c=Math.PI*2,l=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,u=`#version 300 es
precision highp float;
uniform vec2 uCenter;
uniform vec2 uHalf;
uniform float uRadius;
uniform float uPx;
uniform float uSpot;
uniform vec2 uEntry;
uniform vec3 uLineColor;
uniform vec3 uBaseColor;
uniform float uIntensity;
uniform vec2 uWindow;
uniform float uThickness;
uniform float uGlow;
out vec4 outColor;

float roundedBox(vec2 p, vec2 b, float r) {
  vec2 q = abs(p) - b + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float loopPosition(vec2 p, vec2 b, float r) {
  vec2 inner = b - r;
  float arc = 1.5707963 * r;
  float quarter = inner.x + inner.y + arc;
  vec2 a = abs(p);
  vec2 q = a - inner;
  float s = q.x > 0.0 && q.y > 0.0
    ? inner.y + atan(q.y, q.x) * r
    : (q.x > q.y ? min(a.y, inner.y) : inner.y + arc + inner.x - min(a.x, inner.x));
  if (p.x < 0.0) s = p.y >= 0.0 ? 2.0 * quarter - s : 2.0 * quarter + s;
  else if (p.y < 0.0) s = 4.0 * quarter - s;
  return s / max(4.0 * quarter, 0.0001);
}

float lobe(float position, float center) {
  float gap = abs(fract(position - center + 0.5) - 0.5);
  return 1.0 - smoothstep(uWindow.x, uWindow.x + uWindow.y, gap);
}

void main() {
  vec2 p = gl_FragCoord.xy - uCenter;
  float d = roundedBox(p, uHalf, uRadius);
  float position = loopPosition(p, uHalf, uRadius);
  float key = lobe(position, uSpot);
  float back = lobe(position, uSpot + 0.5);
  float streak = key + back * 0.45;
  float width = max(uThickness * uPx * mix(1.0, max(key, back), 0.6), 0.35);
  float band = smoothstep(-width - 0.6, -width + 0.6, d) * (1.0 - smoothstep(-0.6, 0.6, d));
  float hair = smoothstep(-uPx - 0.6, -uPx + 0.6, d) * (1.0 - smoothstep(-0.6, 0.6, d));
  float inside = 1.0 - smoothstep(-0.6, 0.6, d);
  vec2 pool = (p - uEntry) / (uHalf.y * vec2(1.6, 1.1));
  float glow = streak * 0.2 * exp(-abs(d + width * 0.5) / (5.0 * uPx)) + inside * 0.08 * exp(-dot(pool, pool));
  float light = clamp((band * streak + glow * uGlow) * uIntensity, 0.0, 1.0);
  vec4 base = vec4(uBaseColor, 1.0) * hair * 0.6;
  outColor = vec4(uLineColor, 1.0) * light + base * (1.0 - light);
}`,d=[`uCenter`,`uHalf`,`uRadius`,`uPx`,`uSpot`,`uEntry`,`uLineColor`,`uBaseColor`,`uIntensity`,`uWindow`,`uThickness`,`uGlow`],f=(e,t,n)=>Math.min(n,Math.max(t,e)),p=e=>e-Math.floor(e),m=(e,t,n,r,i)=>{let a=n-i,o=r-i,s=Math.PI/2*i,c=a+o+s,l=Math.abs(e),u=Math.abs(t),d=l-a,f=u-o,m;return m=d>0&&f>0?o+Math.atan2(f,d)*i:d>f?Math.min(u,o):o+s+a-Math.min(l,a),e<0?m=t>=0?2*c-m:2*c+m:t<0&&(m=4*c-m),p(m/Math.max(4*c,1e-4))},h=(e,t,n,r)=>{let i=t-r,a=n-r,o=Math.PI/2*r,s=i+a+o,c=p(e)*4*s,l=1,u=1;c>3*s?(c=4*s-c,u=-1):c>2*s?(c-=2*s,l=-1,u=-1):c>s&&(c=2*s-c,l=-1);let d=i-(c-a-o),f=n;if(c<=a)d=t,f=c;else if(c<=a+o){let e=(c-a)/Math.max(r,1e-4);d=i+Math.cos(e)*r,f=a+Math.sin(e)*r}return[d*l,f*u]},g=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},_=e=>{let t=g(e,e.VERTEX_SHADER,l),n=g(e,e.FRAGMENT_SHADER,u),r=e.createProgram();return!t||!n||!r?null:(e.attachShader(r,t),e.attachShader(r,n),e.bindAttribLocation(r,0,`aPosition`),e.linkProgram(r),e.deleteShader(t),e.deleteShader(n),e.getProgramParameter(r,e.LINK_STATUS)?r:(e.deleteProgram(r),null))},v=({children:e=`Get Started`,size:t=`lg`,radius:n=18,tint:l=`#ffffff`,tintOpacity:u=.04,blur:g=0,textColor:v=`#f5f5f5`,lineColor:y=`#ffffff`,baseColor:b=`#525252`,intensity:x=1,idleIntensity:S=.35,shineSize:C=10,shineFade:w=34,thickness:T=1.2,glow:E=1,speed:D=.35,followMouse:O=!0,proximity:k=250,autoAnimate:A=!1,disabled:j=!1,onClick:M,className:N=``,type:P=`button`,style:F,...I})=>{let L=(0,r.useRef)(null),R=(0,r.useRef)(null),z=(0,r.useRef)(null),B={radius:Math.max(0,n),lineColor:String(y),baseColor:String(b),intensity:Math.max(0,x),idleIntensity:f(S,0,1),shineSize:Math.max(0,C),shineFade:Math.max(0,w),thickness:Math.max(0,T),glow:Math.max(0,E),speed:D,followMouse:O,proximity:Math.max(1,k),autoAnimate:A,disabled:j},V=(0,r.useRef)(B);return V.current=B,(0,r.useEffect)(()=>{let e=L.current,t=R.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1});if(!e||!t||!n)return;let r=_(n);if(!r)return;let i={};for(let e of d)i[e]=n.getUniformLocation(r,e);let a=n.createBuffer(),o=n.createVertexArray();n.bindVertexArray(o),n.bindBuffer(n.ARRAY_BUFFER,a),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0),n.bindVertexArray(null);let l=document.createElement(`canvas`).getContext(`2d`,{willReadFrequently:!0}),u=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,g=new Map,v={width:1,height:1,ratio:1},y={x:0,y:0,known:!1},b={spot:0,level:0,press:0,ready:!1},x=0,S=0,C=!0,w=e=>{let t=g.get(e);if(t)return t;let n=[1,1,1];if(l){l.clearRect(0,0,1,1),l.fillStyle=`#000000`,l.fillStyle=e,l.fillRect(0,0,1,1);let[t,r,i]=l.getImageData(0,0,1,1).data;n=[t/255,r/255,i/255]}return g.set(e,n),n},T=e=>Math.min(e.radius,v.width/2,v.height/2),E=e=>{let t=T(e),n=t*(1-Math.SQRT1_2);return m(n-v.width/2,v.height/2-n,v.width/2,v.height/2,t)},D=t=>{if(!t.followMouse||t.disabled||!y.known)return null;let n=e.getBoundingClientRect(),r=n.width/v.width||1,i=v.width/2,a=v.height/2,o=(y.x-n.left-n.width/2)/r,s=(n.top+n.height/2-y.y)/r,c=Math.hypot(Math.max(Math.abs(o)-i,0),Math.max(Math.abs(s)-a,0)),l=f(1-c/t.proximity,0,1),u=l*l*(3-2*l),d=m(o,s,i,a,T(t));if(c>0)return{spot:d,near:u};let h=f(Math.min(i-Math.abs(o),a-Math.abs(s))/(a*.8),0,1),g=E(t)-o/i*.06-s/a*.02;return{spot:p(d+(g-d-Math.round(g-d))*h*h*(3-2*h)),near:u}},O=e=>{let{width:a,height:c}=v,l=t.width/(a+48),u=t.height/(c+48);n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.useProgram(r),n.uniform2f(i.uCenter,(s+a/2)*l,(s+c/2)*u),n.uniform2f(i.uHalf,a/2*l,c/2*u),n.uniform1f(i.uRadius,Math.min(e.radius,a/2,c/2)*l),n.uniform1f(i.uPx,v.ratio);let d=Math.min(e.radius,a/2,c/2),[f,p]=h(b.spot,a/2,c/2,d),m=1-Math.min(c/2*.35,Math.hypot(f,p))/Math.max(Math.hypot(f,p),1e-4);n.uniform1f(i.uSpot,b.spot),n.uniform2f(i.uEntry,f*m*l,p*m*u),n.uniform3fv(i.uLineColor,w(e.lineColor)),n.uniform3fv(i.uBaseColor,w(e.baseColor)),n.uniform1f(i.uIntensity,e.intensity*(b.level+b.press*.8)),n.uniform2f(i.uWindow,e.shineSize/360+b.press*.06,e.shineFade/360+1e-4),n.uniform1f(i.uThickness,e.thickness),n.uniform1f(i.uGlow,e.glow),n.bindVertexArray(o),n.drawArrays(n.TRIANGLES,0,3),n.bindVertexArray(null)},k=e=>{if(x=0,!C)return;let t=V.current,n=S?Math.min(.05,(e-S)/1e3):1/60;S=e;let r=D(t),i=t.autoAnimate&&!u,a=!!r&&r.near>0;b.ready||(b.spot=E(t),b.level=t.autoAnimate?1:t.idleIntensity,b.ready=!0);let o=0;i&&!a?b.spot=p(b.spot+t.speed/c*n):(o=(a?r.spot:E(t))-b.spot,o-=Math.round(o),b.spot=p(b.spot+o*(1-Math.exp(-n*8))));let s=t.autoAnimate?1:t.idleIntensity+(1-t.idleIntensity)*(r?r.near:0);b.level+=(s-b.level)*(1-Math.exp(-n*7)),b.press*=Math.exp(-n*5),O(t),Math.abs(o)>2e-4||Math.abs(s-b.level)>.001||b.press>.002||i&&!a?x=requestAnimationFrame(k):S=0},A=()=>{!x&&C&&(x=requestAnimationFrame(k))},j=n=>{let r=n?.borderBoxSize?.[0];v.width=Math.max(1,r?r.inlineSize:e.offsetWidth),v.height=Math.max(1,r?r.blockSize:e.offsetHeight),v.ratio=Math.min(window.devicePixelRatio||1,3),t.width=Math.max(1,Math.round((v.width+48)*v.ratio)),t.height=Math.max(1,Math.round((v.height+48)*v.ratio)),b.ready&&O(V.current),A()},M=e=>{y.x=e.clientX,y.y=e.clientY,y.known=!0,A()},N=e=>{y.x=e.clientX,y.y=e.clientY,y.known=!0,V.current.disabled||(b.press=1),A()},P=e=>{e.pointerType!==`mouse`&&(y.known=!1,A())},F=()=>{y.known=!1,A()},I=new ResizeObserver(e=>j(e[e.length-1]));I.observe(e);let B=new IntersectionObserver(e=>{C=e.some(e=>e.isIntersecting),C&&(S=0,A())});return B.observe(e),window.addEventListener(`pointermove`,M,{passive:!0}),window.addEventListener(`pointerup`,P,{passive:!0}),window.addEventListener(`pointercancel`,P,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,F),e.addEventListener(`pointerdown`,N),j(),z.current=A,()=>{cancelAnimationFrame(x),z.current=null,I.disconnect(),B.disconnect(),window.removeEventListener(`pointermove`,M),window.removeEventListener(`pointerup`,P),window.removeEventListener(`pointercancel`,P),document.documentElement.removeEventListener(`pointerleave`,F),e.removeEventListener(`pointerdown`,N),n.deleteBuffer(a),n.deleteVertexArray(o),n.deleteProgram(r),t.isConnected||n.getExtension(`WEBGL_lose_context`)?.loseContext()}},[]),(0,r.useEffect)(()=>{z.current?.()}),(0,i.jsxs)(`button`,{ref:L,type:P,disabled:j,onClick:M,className:`${o} ${a[t]??a.lg}${N?` ${N}`:``}`,style:{"--sb-radius":`${n}px`,"--sb-tint":l,"--sb-tint-opacity":u,"--sb-blur":`${g}px`,"--sb-text-color":v,...F},...I,children:[(0,i.jsx)(`canvas`,{ref:R,className:`pointer-events-none absolute -inset-6 z-[1] block h-[calc(100%+48px)] w-[calc(100%+48px)]`,"aria-hidden":`true`}),(0,i.jsx)(`span`,{className:`relative z-[2] inline-flex items-center gap-[inherit]`,children:e})]})};export{v as default};