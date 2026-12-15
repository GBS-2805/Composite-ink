import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=typeof window>`u`?r.useEffect:r.useLayoutEffect,o={dark:{"--gn-frame":`rgba(38, 35, 46, 0.66)`,"--gn-frame-edge":`rgba(255, 255, 255, 0.08)`,"--gn-frame-highlight":`rgba(255, 255, 255, 0.07)`,"--gn-frame-shadow":`0 22px 44px -20px rgba(0, 0, 0, 0.8), 0 6px 16px -8px rgba(0, 0, 0, 0.5)`,"--gn-ink":`#f4f4f5`,"--gn-muted":`rgba(244, 244, 245, 0.62)`},light:{"--gn-frame":`rgba(240, 240, 243, 0.8)`,"--gn-frame-edge":`rgba(24, 24, 27, 0.07)`,"--gn-frame-highlight":`rgba(255, 255, 255, 0.95)`,"--gn-frame-shadow":`0 22px 44px -22px rgba(24, 24, 27, 0.3), 0 6px 16px -10px rgba(24, 24, 27, 0.16)`,"--gn-ink":`#27272a`,"--gn-muted":`rgba(39, 39, 42, 0.62)`}},s={dark:{color:`#f4f4f5`,hover:`rgba(255, 255, 255, 0.08)`,shadow:.4},light:{color:`#27272a`,hover:`rgba(24, 24, 27, 0.06)`,shadow:.2}},c={sm:{"--gn-pad":`5px`,"--gn-gap":`2px`,"--gn-font":`13px`,"--gn-x":`13px`,"--gn-y":`7px`},md:{"--gn-pad":`6px`,"--gn-gap":`4px`,"--gn-font":`14px`,"--gn-x":`16px`,"--gn-y":`9px`},lg:{"--gn-pad":`7px`,"--gn-gap":`6px`,"--gn-font":`16px`,"--gn-x":`20px`,"--gn-y":`11px`}},l=`relative inline-flex max-w-full text-[length:var(--gn-font)] leading-[1.2]`,u=`rounded-full p-[var(--gn-pad)] backdrop-blur-[20px] backdrop-saturate-[1.6] [background:var(--gn-frame)] [box-shadow:var(--gn-frame-shadow)]`,d=`m-0 flex list-none flex-wrap gap-[var(--gn-gap)] p-0`,f=`relative ${d}`,p=`${d} pointer-events-none invisible absolute inset-0 text-[var(--gn-active-ink)] [clip-path:inset(100%)]`,m=`inline-flex items-center gap-2 whitespace-nowrap rounded-full border-none bg-transparent px-[var(--gn-x)] py-[var(--gn-y)] [font-family:inherit] [font-size:inherit] [line-height:inherit] font-medium no-underline`,h=`${m} cursor-pointer text-[var(--gn-muted)] transition-colors duration-200 [-webkit-tap-highlight-color:transparent] group-data-[active]:text-[var(--gn-ink)] hover:text-[var(--gn-ink)] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[var(--gn-ink)]`,g=`${m} text-inherit`,_=`inline-flex flex-none [&_svg]:h-[1.15em] [&_svg]:w-[1.15em]`,v=`pointer-events-none absolute inset-0 rounded-[inherit] [box-shadow:inset_0_0_0_1px_var(--gn-frame-edge),inset_0_1px_0_var(--gn-frame-highlight)]`,y=[{label:`Home`,href:`#`},{label:`Work`,href:`#`},{label:`About`,href:`#`},{label:`Contact`,href:`#`}],b=32,x=4,S=72,C=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}
`,w=`#version 300 es
precision highp float;

uniform vec2 uSize;
uniform float uRatio;
uniform vec4 uPills[${x}];
uniform vec4 uHover;
uniform vec4 uDrops[${b}];
uniform vec2 uTails[${b}];
uniform vec3 uTints[${b}];
uniform int uCount;
uniform float uSmooth;
uniform vec3 uPill;
uniform vec4 uHoverColor;
uniform float uShadow;

out vec4 outColor;

float sdPill(vec2 p, vec4 box) {
  vec2 extent = max(box.zw, vec2(0.0));
  float r = min(extent.x, extent.y);
  vec2 q = abs(p - box.xy) - extent + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float sdCapsule(vec2 p, vec2 a, vec2 b, float r) {
  vec2 pa = p - a;
  vec2 ba = b - a;
  float h = clamp(dot(pa, ba) / max(dot(ba, ba), 0.0001), 0.0, 1.0);
  return length(pa - ba * h) - r;
}

vec4 blend(vec4 a, vec4 b, float k) {
  float h = clamp(0.5 + 0.5 * (b.w - a.w) / k, 0.0, 1.0);
  return vec4(mix(b.rgb, a.rgb, h), mix(b.w, a.w, h) - k * h * (1.0 - h));
}

vec4 field(vec2 p) {
  vec4 shape = vec4(uPill, 1e5);
  for (int i = 0; i < ${x}; i++) {
    vec4 pill = uPills[i];
    if (pill.z <= 0.0) continue;
    shape = blend(shape, vec4(uPill, sdPill(p, pill)), uSmooth);
  }
  for (int i = 0; i < ${b}; i++) {
    if (i >= uCount) break;
    vec4 drop = uDrops[i];
    if (drop.z <= 0.0) continue;
    float d = sdCapsule(p, drop.xy, drop.xy - uTails[i], drop.z);
    if (d > shape.w + uSmooth) continue;
    shape = blend(shape, vec4(uTints[i], d), uSmooth);
  }
  return shape;
}

void main() {
  vec2 p = vec2(gl_FragCoord.x, uSize.y * uRatio - gl_FragCoord.y) / uRatio;
  vec4 shape = field(p);
  float d = shape.w;
  float aa = max(fwidth(d), 0.35);
  float body = clamp(0.5 - d / aa, 0.0, 1.0);

  vec2 grad = vec2(dFdx(d), -dFdy(d));
  vec2 n = length(grad) > 0.0001 ? normalize(grad) : vec2(0.0, 1.0);
  float rim = (1.0 - smoothstep(0.0, 1.6, -d)) * max(0.0, -n.y) * 0.3;
  vec3 fill = mix(shape.rgb, vec3(1.0), rim) * (1.0 - 0.06 * max(0.0, n.y) * (1.0 - smoothstep(0.0, 6.0, -d)));

  float lifted = field(p - vec2(0.0, 3.0)).w;
  float shadow = (1.0 - smoothstep(-3.0, 9.0, lifted)) * uShadow * (1.0 - body);

  float hover = clamp(0.5 - sdPill(p, uHover) / aa, 0.0, 1.0) * uHoverColor.a;

  vec4 color = vec4(0.0, 0.0, 0.0, shadow);
  color = vec4(uHoverColor.rgb * hover, hover) + color * (1.0 - hover);
  color = vec4(fill * body, body) + color * (1.0 - body);
  outColor = color;
}
`,T=e=>{let t=/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(String(e).trim());if(t){let e=t[1].length===3?t[1].replace(/./g,e=>e+e):t[1];return[0,2,4].map(t=>parseInt(e.slice(t,t+2),16)/255).concat(1)}let n=/rgba?\(([^)]+)\)/i.exec(String(e));if(n){let e=n[1].split(`,`).map(e=>parseFloat(e));return[e[0]/255,e[1]/255,e[2]/255,e[3]??1]}return[1,1,1,1]},E=e=>.2126*e[0]+.7152*e[1]+.0722*e[2]>.55?`#18161d`:`#ffffff`,D=e=>Math.min(1,Math.max(0,e)),O=e=>{let t=D(e);return t<.5?4*t*t*t:1-(-2*t+2)**3/2},k=(e,t,n,r,i)=>{let a=1-i;return a*a*a*e+3*a*a*i*t+3*a*i*i*n+i*i*i*r},ee=(e,t,n,r)=>{if(n<=.5||r<=.5)return``;let i=Math.min(n,r)/2;return`M${e+i},${t}H${e+n-i}A${i},${i} 0 0 1 ${e+n},${t+i}V${t+r-i}A${i},${i} 0 0 1 ${e+n-i},${t+r}H${e+i}A${i},${i} 0 0 1 ${e},${t+r-i}V${t+i}A${i},${i} 0 0 1 ${e+i},${t}Z`},A=(e,t,n)=>{let r=e.createShader(t);return e.shaderSource(r,n),e.compileShader(r),r},j=[`uSize`,`uRatio`,`uPills`,`uHover`,`uDrops`,`uTails`,`uTints`,`uCount`,`uSmooth`,`uPill`,`uHoverColor`,`uShadow`],te=e=>{let t=e.createProgram();if(e.attachShader(t,A(e,e.VERTEX_SHADER,C)),e.attachShader(t,A(e,e.FRAGMENT_SHADER,w)),e.linkProgram(t),!e.getProgramParameter(t,e.LINK_STATUS))return e.deleteProgram(t),null;let n=Object.fromEntries(j.map(n=>[n,e.getUniformLocation(t,n)])),r=e.createBuffer();return e.bindBuffer(e.ARRAY_BUFFER,r),e.bufferData(e.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),e.STATIC_DRAW),{program:t,uniforms:n,buffer:r,position:e.getAttribLocation(t,`aPosition`)}},M=({items:e=y,initialActiveIndex:t=0,activeIndex:n,onChange:d,theme:m=`dark`,color:C,activeTextColor:w,colors:A=[],size:j=`md`,frame:M=!0,animationTime:N=600,particleCount:P=15,timeVariance:F=300,spread:I=56,gooeyness:L=.5,wobble:R=.5,hoverEffect:z=!0,className:B=``,style:ne})=>{let[re,ie]=(0,r.useState)(t),V=Math.min(Math.max(0,n??re),Math.max(0,e.length-1)),H=(0,r.useRef)(null),U=(0,r.useRef)(null),W=(0,r.useRef)(null),G=(0,r.useRef)(null),K=(0,r.useRef)(null),q=(0,r.useRef)(null),J=(0,r.useRef)(V);J.current=V;let Y=m===`light`?`light`:`dark`,X=C||s[Y].color,Z=T(X),Q={animationTime:N,particleCount:P,timeVariance:F,spread:I,gooeyness:L,wobble:R,hoverEffect:z,pillRgb:Z,tints:A.map(T),hoverRgb:T(s[Y].hover),shadow:s[Y].shadow},$=(0,r.useRef)(Q);$.current=Q;let ae=t=>{t!==V&&(n===void 0&&ie(t),d?.(t,e[t]))};a(()=>{let e=H.current,t=U.current,n=W.current,r=G.current,i=K.current;if(!e||!t||!n||!r||!i)return;let a=window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,o=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1}),s=o?te(o):null;i.style.display=s?`none`:`block`,t.style.display=s?`block`:`none`;let c={width:0,height:0},l=[],u=-1,d=new Map,f=[],p={x:0,y:0,w:0,h:0,alpha:0,index:-1},m=new Float32Array(16),h=new Float32Array(128),g=new Float32Array(64),_=new Float32Array(96),v=0,y=0,C=!1,w=()=>{let r=e.getBoundingClientRect(),i=Math.min(window.devicePixelRatio||1,2);c.width=r.width,c.height=r.height;let a=r.width+144,o=r.height+144;Object.assign(t.style,{left:`-72px`,top:`-72px`,width:`${a}px`,height:`${o}px`});let s=Math.max(1,Math.round(a*i)),u=Math.max(1,Math.round(o*i));(t.width!==s||t.height!==u)&&(t.width=s,t.height=u),l=Array.from(n.children).map(e=>{let t=e.getBoundingClientRect();return{x:t.left-r.left,y:t.top-r.top,w:t.width,h:t.height}})},T=(e,t,n)=>{let r=(r,i)=>{let a=1e5,o=e=>{let t=D(.5+.5*(e-a)/n);a=e+(a-e)*t-n*t*(1-t)};for(let t of e){let e=Math.min(t.hw,t.hh),n=Math.abs(r-t.cx)-t.hw+e,a=Math.abs(i-t.cy)-t.hh+e;o(Math.hypot(Math.max(n,0),Math.max(a,0))+Math.min(Math.max(n,a),0)-e)}for(let e of t){let t=r-e.x,s=i-e.y,c=-e.tx,l=-e.ty,u=c*c+l*l,d=u>1e-4?D((t*c+s*l)/u):0,f=Math.hypot(t-c*d,s-l*d)-e.r;f>a+n||o(f)}return a},i=[];for(let e=0;e<c.height;e+=1){let t=e+.5,n=r(0,t),a=n<0?0:null;for(let o=2;o<=c.width+2;o+=2){let s=r(Math.min(o,c.width),t);if(n<0!=s<0){let t=o-2+2*n/(n-s);s<0?a=t:a!==null&&(i.push(`M${a.toFixed(1)},${e}H${t.toFixed(1)}V${e+1}H${a.toFixed(1)}Z`),a=null)}n=s}a!==null&&i.push(`M${a.toFixed(1)},${e}H${c.width}V${e+1}H${a.toFixed(1)}Z`)}return i.join(``)},E=e=>(d.has(e)||d.set(e,{mass:0,scale:0,velocity:0,outgoing:0}),d.get(e)),A=(e,t)=>{let n=l[e];if(!n||t<=.002)return null;let r=n.h*Math.min(1.08,.42+.58*Math.sqrt(Math.max(0,t))),i=Math.max(r,n.w*Math.max(0,t)**.75);return{x:n.x+n.w/2-i/2,y:n.y+n.h/2-r/2,w:i,h:r}},j=(e,t,n,r)=>{let i=$.current,a=l[t];if(!a)return;let o=Math.max(0,i.spread),s=a.x+a.w/2+(Math.random()-.5)*a.w*.45,c=a.y+a.h/2+(Math.random()-.5)*a.h*.2,u=Math.max(.15,i.animationTime/1e3),d=(Math.random()-.5)*(Math.max(0,i.timeVariance)/1e3),f=Math.max(.15,u*(.62+Math.random()*.32)+d*.6),p=Math.random()*Math.PI*2,m=Math.random()*Math.PI*2,h=o*(.7+Math.random()*.6),g=o*(.55+Math.random()*.55),_=Math.min(f/3,.12);e.index=t,e.start=n,e.duration=f,e.path=[e.x,e.y,r?e.x+Math.cos(p)*h*1.6:e.x+e.vx*_,r?e.y+Math.sin(p)*h*1.6:e.y+e.vy*_,s+Math.cos(m)*g*1.5,c+Math.sin(m)*g*1.5,s,c]},M=(e,t,n)=>{let r=$.current,i=d.get(e),a=l[e];if(!i||!a||!l[t])return;let o=i.mass-i.outgoing;if(o<=.002)return;let s=b-f.length,c=Math.min(s,Math.max(1,Math.round(Math.max(1,r.particleCount)*o)));if(c<=0)return;let u=Math.max(.15,r.animationTime/1e3)*.16;for(let s=0;s<c;s++){let s=o/c;i.outgoing+=s,f.push({x:a.x+a.w/2+(Math.random()-.5)*a.w*.6,y:a.y+a.h/2+(Math.random()-.5)*a.h*.3,vx:0,vy:0,mass:s,size:.8+Math.random()*.4,given:0,source:e,index:t,leave:n+Math.random()*u*1e3,emerged:0,absorbed:0,state:`waiting`,tint:r.tints.length?r.tints[Math.floor(Math.random()*r.tints.length)]:null})}},N=()=>{let e=$.current,n=l[u]?.h??l[0]?.h??36,a=n*(.18+.5*D(e.gooeyness)),v=[],y=[];for(let[e,t]of d){let n=A(e,t.scale);n&&v.push({cx:n.x+n.w/2,cy:n.y+n.h/2,hw:n.w/2,hh:n.h/2})}for(let e of f){if(e.state===`waiting`)continue;let t=.26*n*e.size*Math.min(e.emerged,1-e.absorbed);if(t<=.05)continue;let r=Math.hypot(e.vx,e.vy),i=Math.min(t*1.1,r*.018);y.push({x:e.x,y:e.y,r:t,tx:r>.01?e.vx/r*i:0,ty:r>.01?e.vy/r*i:0,tint:e.tint})}if(v.length===1&&!y.length){let e=v[0];r.style.clipPath=`path('${ee(e.cx-e.hw,e.cy-e.hh,e.hw*2,e.hh*2)}')`}else r.style.clipPath=`path('${T(v,y,a)||`M0,0Z`}')`;if(r.style.visibility=`visible`,!s||!o){let e=A(u,1);e&&(i.style.transform=`translate(${e.x.toFixed(2)}px, ${e.y.toFixed(2)}px)`,i.style.width=`${e.w}px`,i.style.height=`${e.h}px`),i.style.opacity=e?`1`:`0`;return}let C=0;for(let e of v){if(C>=x)break;m[C*4]=e.cx+S,m[C*4+1]=e.cy+S,m[C*4+2]=e.hw,m[C*4+3]=e.hh,C+=1}m.fill(0,C*4);let w=0;for(let t of y){if(w>=b)break;h[w*4]=t.x+S,h[w*4+1]=t.y+S,h[w*4+2]=t.r,h[w*4+3]=0,g[w*2]=t.tx,g[w*2+1]=t.ty;let n=t.tint||e.pillRgb;_[w*3]=n[0],_[w*3+1]=n[1],_[w*3+2]=n[2],w+=1}let{program:E,uniforms:O,buffer:k,position:j}=s;o.viewport(0,0,t.width,t.height),o.clearColor(0,0,0,0),o.clear(o.COLOR_BUFFER_BIT),o.useProgram(E),o.bindBuffer(o.ARRAY_BUFFER,k),o.enableVertexAttribArray(j),o.vertexAttribPointer(j,2,o.FLOAT,!1,0,0),o.uniform2f(O.uSize,c.width+144,c.height+144),o.uniform1f(O.uRatio,t.width/Math.max(1,c.width+144)),o.uniform4fv(O.uPills,m),o.uniform4f(O.uHover,p.x+S,p.y+S,p.w/2,p.h/2),o.uniform4fv(O.uDrops,h),o.uniform2fv(O.uTails,g),o.uniform3fv(O.uTints,_),o.uniform1i(O.uCount,w),o.uniform1f(O.uSmooth,a),o.uniform3f(O.uPill,e.pillRgb[0],e.pillRgb[1],e.pillRgb[2]),o.uniform4f(O.uHoverColor,e.hoverRgb[0],e.hoverRgb[1],e.hoverRgb[2],e.hoverRgb[3]*p.alpha),o.uniform1f(O.uShadow,e.shadow),o.drawArrays(o.TRIANGLE_STRIP,0,4)},P=e=>{v=0;let t=$.current,n=Math.min(.05,(e-y)/1e3||0);y=e;let r=.09;for(let t=f.length-1;t>=0;t--){let i=f[t];if(i.state===`waiting`){if(e<i.leave)continue;i.state=`flying`,j(i,i.index,e,!0)}if(i.state===`flying`){i.emerged=Math.min(1,i.emerged+n/r);let t=d.get(i.source);if(t&&i.given<i.mass){let e=Math.min(i.mass*(n/r),i.mass-i.given);t.mass=Math.max(0,t.mass-e),t.outgoing=Math.max(0,t.outgoing-e),i.given+=e}let a=D((e-(i.start??e))/1e3/(i.duration??1)),o=O(a),[s,c,l,u,f,p,m,h]=i.path??[i.x,i.y,i.x,i.y,i.x,i.y,i.x,i.y],g=k(s,l,f,m,o),_=k(c,u,p,h,o);n>0&&(i.vx=(g-i.x)/n,i.vy=(_-i.y)/n),i.x=g,i.y=_,a>=1&&(i.state=`absorbing`)}if(i.state===`absorbing`){let e=Math.min(1-i.absorbed,n/.12);i.absorbed+=e,i.vx*=.8,i.vy*=.8;let r=E(i.index);r.mass=Math.min(1,r.mass+i.mass*e),i.absorbed>=1&&f.splice(t,1)}}let i=a?1:1-.72*D(t.wobble),o=Math.max(1,Math.ceil(n/(1/240))),s=n/o;for(let[e,t]of d){for(let e=0;e<o;e++)t.velocity+=(676*(t.mass-t.scale)-2*i*26*t.velocity)*s,t.scale+=t.velocity*s;e!==u&&t.mass<=.002&&t.outgoing<=.002&&Math.abs(t.scale)<.004&&d.delete(e)}if(p.index>=0&&l[p.index]){let e=l[p.index],t=1-Math.exp(-n/.06);p.x+=(e.x+e.w/2-p.x)*t,p.y+=(e.y+e.h/2-p.y)*t,p.w+=(e.w-p.w)*t,p.h+=(e.h-p.h)*t}let c=t.hoverEffect&&p.index>=0&&p.index!==u?1:0;p.alpha+=(c-p.alpha)*(1-Math.exp(-n/.08)),N();let m=d.get(u),h=f.length===0&&d.size===1&&m&&Math.abs(m.mass-m.scale)<8e-4&&Math.abs(m.velocity)<.004,g=l[p.index],_=Math.abs(c-p.alpha)>.003||g&&Math.abs(g.x+g.w/2-p.x)+Math.abs(g.w-p.w)>.1;!h||_?v=requestAnimationFrame(P):(m.mass=1,m.scale=1,m.velocity=0,p.alpha=c,N())},F=()=>{v||C||(y=performance.now(),v=requestAnimationFrame(P))},I=e=>{d.clear(),f.length=0,u=e;let t=E(e);t.mass=1,t.scale=1,t.velocity=0,N()},L=(e,t)=>{if(e===u)return;if(!l[e]||!t||a||u<0){I(e);return}let n=performance.now();u=e,E(e);for(let t of f)t.index=e,t.state===`flying`&&j(t,e,n,!1),t.state===`absorbing`&&(t.state=`flying`,t.mass*=1-t.absorbed,t.absorbed=0,j(t,e,n,!1));for(let t of[...d.keys()])t!==e&&M(t,e,n);F()},R=e=>{let t=e.target.closest(`[data-gooey-index]`);if(!t||!n.contains(t))return;let r=Number(t.dataset.gooeyIndex),i=l[r];i&&(p.alpha<.01&&(p.x=i.x+i.w/2,p.y=i.y+i.h/2,p.w=i.w,p.h=i.h),p.index=r,F())},z=()=>{p.index=-1,F()},B=new ResizeObserver(()=>{w(),f.length?N():I(u<0?J.current:u)});return B.observe(e),B.observe(n),n.addEventListener(`pointerover`,R),n.addEventListener(`pointerleave`,z),w(),I(J.current),document.fonts?.ready.then(()=>{C||(w(),f.length||I(u))}),q.current={go:e=>L(e,!0),refresh:()=>{N(),F()}},()=>{C=!0,cancelAnimationFrame(v),B.disconnect(),n.removeEventListener(`pointerover`,R),n.removeEventListener(`pointerleave`,z),o&&s&&(o.deleteBuffer(s.buffer),o.deleteProgram(s.program)),q.current=null}},[e.length]),(0,r.useEffect)(()=>{q.current?.go(V)},[V]),(0,r.useEffect)(()=>{q.current?.refresh()},[X,Y,L,j,M]);let oe=w||E(Z),se=t=>e.map((e,n)=>{let r=(0,i.jsxs)(i.Fragment,{children:[e.icon&&(0,i.jsx)(`span`,{className:_,children:e.icon}),e.label&&(0,i.jsx)(`span`,{children:e.label})]});if(!t)return(0,i.jsx)(`li`,{className:`flex`,children:(0,i.jsx)(`span`,{className:g,children:r})},n);let a={className:h,"aria-current":n===V?`page`:void 0,onClick:t=>{e.href&&e.href!==`#`||t.preventDefault(),ae(n)}};return(0,i.jsx)(`li`,{className:`group flex`,"data-gooey-index":n,"data-active":n===V?``:void 0,children:e.href?(0,i.jsx)(`a`,{href:e.href,...a,children:r}):(0,i.jsx)(`button`,{type:`button`,...a,children:r})},n)});return(0,i.jsxs)(`nav`,{className:`${l}${M?` ${u}`:``} ${B}`.trim(),style:{...c[j]??c.md,...o[Y],"--gn-pill":X,"--gn-active-ink":oe,...ne},children:[M&&(0,i.jsx)(`span`,{className:v}),(0,i.jsxs)(`div`,{ref:H,className:`relative max-w-full`,children:[(0,i.jsx)(`canvas`,{ref:U,className:`pointer-events-none absolute left-0 top-0`,"aria-hidden":`true`}),(0,i.jsx)(`span`,{ref:K,className:`pointer-events-none absolute left-0 top-0 hidden rounded-full bg-[var(--gn-pill)]`,"aria-hidden":`true`}),(0,i.jsx)(`ul`,{ref:W,className:f,children:se(!0)}),(0,i.jsx)(`ul`,{ref:G,className:p,"aria-hidden":`true`,children:se(!1)})]})]})};export{M as default};