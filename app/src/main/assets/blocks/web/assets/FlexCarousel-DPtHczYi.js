import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{a as r,i,n as a,o,r as s,t as c}from"./Triangle-CxvaD6kv.js";import{t as l}from"./RenderTarget-yTJj73BA.js";var u=class e extends o{constructor(t,{width:n=1,height:r=1,widthSegments:i=1,heightSegments:a=1,attributes:o={}}={}){let s=i,c=a,l=(s+1)*(c+1),u=s*c*6,d=new Float32Array(l*3),f=new Float32Array(l*3),p=new Float32Array(l*2),m=u>65536?new Uint32Array(u):new Uint16Array(u);e.buildPlane(d,f,p,m,n,r,0,s,c),Object.assign(o,{position:{size:3,data:d},normal:{size:3,data:f},uv:{size:2,data:p},index:{data:m}}),super(t,o)}static buildPlane(e,t,n,r,i,a,o,s,c,l=0,u=1,d=2,f=1,p=-1,m=0,h=0){let g=m,ee=i/s,_=a/c;for(let v=0;v<=c;v++){let te=v*_-a/2;for(let a=0;a<=s;a++,m++){let _=a*ee-i/2;if(e[m*3+l]=_*f,e[m*3+u]=te*p,e[m*3+d]=o/2,t[m*3+l]=0,t[m*3+u]=0,t[m*3+d]=o>=0?1:-1,n[m*2]=a/s,n[m*2+1]=1-v/c,v===c||a===s)continue;let y=g+a+v*(s+1),b=g+a+(v+1)*(s+1),x=g+a+(v+1)*(s+1)+1,S=g+a+v*(s+1)+1;r[h*6]=y,r[h*6+1]=b,r[h*6+2]=S,r[h*6+3]=b,r[h*6+4]=x,r[h*6+5]=S,h++}}}},d=e(n(),1),f=t(),p=e=>`https://images.unsplash.com/${e}?w=1200&q=80&auto=format&fit=max`,m=[{src:p(`photo-1737071371043-761e02b1ef95`),alt:`An iridescent chrome sculpture of a head`,title:`Iridescence`},{src:p(`photo-1693645325828-62cd35c8da8f`),alt:`A person in dark clothes standing in front of a white backdrop`,title:`White Room`},{src:p(`photo-1739056238917-d89cd05c48d5`),alt:`A twisted chrome form on black`,title:`Liquid Metal`},{src:p(`photo-1747191092806-c7da11881986`),alt:`A clay bust shown in profile`,title:`Clay Study`},{src:p(`photo-1605034313761-73ea4a0cfbf3`),alt:`Black and white low top sneakers`,title:`Low Tops`},{src:p(`photo-1495462911434-be47104d70fa`),alt:`A woman in a wide black hat`,title:`Brim`},{src:p(`photo-1786835568925-20cd20007ed0`),alt:`Three swirling shapes in white, gold and silver on grey`,title:`Three Forms`},{src:p(`photo-1770249196550-ff6c641165cb`),alt:`A chrome humanoid sculpture`,title:`Automaton`},{src:p(`photo-1787181875088-087d612262a7`),alt:`A black textured sculpture with an opening at its center`,title:`Obsidian`},{src:p(`photo-1770062422885-2dfcbe8fb65b`),alt:`A woman in a white shirt crouching on a dark set`,title:`Poise`},{src:p(`photo-1726910133626-9b573eca70ff`),alt:`Black curved shapes stacked like a fan`,title:`Fins`},{src:p(`photo-1604854574958-59047362c165`),alt:`A white plaster bust on a black table`,title:`Plaster`}],h={liquid:{lensWidth:.74,lensHeight:1.18,tilt:62,roundness:1,bend:.34,reach:.38,curl:`twist`,dispersion:.45,liquid:0,followCursor:!1},ribbon:{lensWidth:.8,lensHeight:.8,tilt:0,roundness:1,bend:.34,reach:.34,curl:`twist`,dispersion:.4,liquid:0,followCursor:!1},vortex:{lensWidth:.7,lensHeight:.95,tilt:30,roundness:1,bend:.46,reach:.3,curl:`twist`,dispersion:.5,liquid:0,followCursor:!1},arch:{lensWidth:.8,lensHeight:.8,tilt:0,roundness:1,bend:.3,reach:.36,curl:`rise`,dispersion:.4,liquid:0,followCursor:!1}},g=`
@keyframes flex-carousel-title { from { opacity: 0; transform: translateY(8px); } to { opacity: 1; transform: translateY(0); } }
@keyframes flex-carousel-reveal { from { opacity: 0; } to { opacity: 1; } }
`,ee={portrait:.75,square:1,landscape:4/3},_=12,v=45e5,te={rise:2.1,bloom:1.6,spin:2.2,deal:1.5,fade:.35},y=(e,t)=>((e+t/2)%t+t)%t-t/2,b=e=>Math.min(Math.max(e,0),1),x=e=>1-(1-b(e))**3,S=e=>1-(1-b(e))**5,ne=e=>{let t=b(e);return t<.5?4*t*t*t:1-(-2*t+2)**3/2},re=`#version 300 es
in vec3 position;
in vec2 uv;
uniform vec4 uRect;
uniform vec2 uResolution;
out vec2 vUv;
out vec2 vLocal;
void main() {
  vUv = uv;
  vLocal = vec2(position.x, -position.y) * uRect.zw;
  vec2 px = uRect.xy + vLocal;
  gl_Position = vec4(px.x / uResolution.x * 2.0 - 1.0, 1.0 - px.y / uResolution.y * 2.0, 0.0, 1.0);
}
`,ie=`#version 300 es
precision highp float;
uniform sampler2D tMap;
uniform vec2 uSize;
uniform vec2 uImage;
uniform float uRadius;
uniform float uAlpha;
uniform float uReady;
uniform float uShift;
uniform float uDpr;
uniform vec3 uPlaceholder;
in vec2 vUv;
in vec2 vLocal;
out vec4 fragColor;

float roundedBox(vec2 p, vec2 b, float r) {
  vec2 q = abs(p) - b + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
  float sd = roundedBox(vLocal, uSize * 0.5, min(uRadius, min(uSize.x, uSize.y) * 0.5));
  float mask = clamp(0.5 - sd * uDpr, 0.0, 1.0);
  vec2 local = vLocal / uSize + 0.5;
  float cardAspect = uSize.x / uSize.y;
  float imageAspect = uImage.x / max(uImage.y, 1.0);
  vec2 scale = imageAspect > cardAspect ? vec2(cardAspect / imageAspect, 1.0) : vec2(1.0, imageAspect / cardAspect);
  scale /= 1.08;
  vec2 uv = vec2(local.x, 1.0 - local.y);
  uv = (uv - 0.5) * scale + 0.5;
  uv.x += uShift * (1.0 - scale.x) * 0.5;
  vec3 image = texture(tMap, uv).rgb;
  vec3 color = mix(uPlaceholder, image, uReady);
  float alpha = mask * uAlpha;
  fragColor = vec4(color * alpha, alpha);
}
`,ae=`#version 300 es
in vec2 position;
void main() {
  gl_Position = vec4(position, 0.0, 1.0);
}
`,oe=`#version 300 es
precision highp float;
uniform sampler2D tScene;
uniform vec2 uResolution;
uniform float uDpr;
uniform vec2 uCenter;
uniform vec2 uHalf;
uniform float uAngle;
uniform float uExponent;
uniform float uInner;
uniform float uOuter;
uniform float uFlow;
uniform float uCurl;
uniform float uDispersion;
uniform float uStrength;
uniform float uSceneAlpha;
out vec4 fragColor;

void main() {
  vec2 frag = gl_FragCoord.xy / uDpr;
  vec2 uv = frag / uResolution;
  vec2 rel = frag - vec2(uCenter.x, uResolution.y - uCenter.y);
  float ca = cos(uAngle);
  float sa = sin(uAngle);
  vec2 local = vec2(ca * rel.x + sa * rel.y, -sa * rel.x + ca * rel.y);
  vec2 k = max(abs(local) / uHalf, vec2(1e-5));
  float nd = pow(pow(k.x, uExponent) + pow(k.y, uExponent), 1.0 / uExponent);
  vec2 grad = pow(k, vec2(uExponent - 1.0)) * sign(local) / uHalf * pow(nd, 1.0 - uExponent);
  float glen = max(length(grad), 1e-6);
  float edge = (nd - 1.0) / glen;
  vec2 outward = grad / glen;
  vec2 normal = vec2(ca * outward.x - sa * outward.y, sa * outward.x + ca * outward.y);
  vec2 along = vec2(-normal.y, normal.x);

  float t = clamp((edge + uInner) / (uInner + uOuter), 0.0, 1.0);
  float ramp = t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
  float slope = 16.0 * t * t * (1.0 - t) * (1.0 - t);
  float reachX = rel.x / (uResolution.x * 0.5);
  float side = smoothstep(0.02, 0.3, abs(reachX)) * (uCurl == 0.0 ? sign(reachX) : uCurl);
  float lift = ramp * side * uFlow * uStrength;
  vec2 swirl = along * along.y * side * slope * uFlow * uStrength * 0.35;
  vec2 drift = vec2(0.0, -lift) - swirl;
  vec2 shifted = uv + drift / uResolution;

  vec2 texels = uResolution * uDpr;
  vec2 gx = dFdx(shifted);
  vec2 gy = dFdy(shifted);
  gx *= min(1.0, 3.0 / max(length(gx * texels), 1e-4));
  gy *= min(1.0, 3.0 / max(length(gy * texels), 1e-4));

  vec4 color = textureGrad(tScene, shifted, gx, gy);
  vec2 spread = vec2(0.0, side * slope * uFlow * uStrength) / uResolution * uDispersion;
  float spreadPx = length(spread * texels);
  if (color.a > 0.002 && spreadPx > 0.25) {
    vec3 base = color.rgb / color.a;
    vec3 sumColor = vec3(0.0);
    vec3 sumWeight = vec3(0.0);
    for (int i = 0; i < ${_}; i++) {
      float s = (float(i) + 0.5) / float(${_});
      vec4 c = textureGrad(tScene, shifted + spread * (s - 0.5), gx, gy);
      vec3 w = max(1.0 - abs(vec3(s) - vec3(0.15, 0.5, 0.85)) * 2.6, 0.0) * c.a;
      sumColor += c.rgb * (w / max(c.a, 0.002));
      sumWeight += w;
    }
    vec3 split = mix(base, sumColor / max(sumWeight, vec3(1e-4)), clamp(sumWeight * 2.0, 0.0, 1.0));
    color.rgb = mix(color.rgb, clamp(split, 0.0, 1.0) * color.a, smoothstep(0.25, 1.5, spreadPx));
  }

  fragColor = color * uSceneAlpha;
}
`,C=({value:e})=>(0,f.jsx)(`span`,{className:`inline-flex`,children:String(e).padStart(2,`0`).split(``).map((e,t)=>(0,f.jsx)(`span`,{className:`inline-block h-[1em] overflow-hidden`,children:(0,f.jsx)(`span`,{className:`flex flex-col transition-transform duration-[600ms] ease-[cubic-bezier(0.22,1,0.36,1)] motion-reduce:transition-none`,style:{transform:`translateY(${-Number(e)*10}%)`},children:`0123456789`.split(``).map(e=>(0,f.jsx)(`span`,{className:`h-[1em]`,children:e},e))})},t))}),w=({items:e=m,preset:t=`liquid`,intro:n=`rise`,cardHeight:o=.5,gap:p=12,radius:_=0,fit:w=`natural`,lensWidth:T,lensHeight:E,tilt:D,roundness:O,bend:k,reach:se,curl:A,dispersion:ce,liquid:j,followCursor:M,squeeze:N=.2,focusOnClick:P=!0,autoplay:F=!1,interval:le=4,captions:ue=!0,captureWheel:I=!0,onChange:L,onSelect:R,className:de=``,style:fe})=>{let z=(0,d.useRef)(null),B=(0,d.useRef)(null),V=(0,d.useRef)(e),H=(0,d.useRef)(null),pe=(0,d.useRef)({onChange:L,onSelect:R}),[U,me]=(0,d.useState)(0),[W,he]=(0,d.useState)(!1),[ge,G]=(0,d.useState)(!1),K=h[t]||h.liquid,q=(e,t)=>e??K[t],J=e&&e.length?e:m,Y=J.map(e=>e.src).join(`|`);(0,d.useEffect)(()=>{V.current=J,pe.current={onChange:L,onSelect:R},B.current={intro:n,cardHeight:o,gap:p,radius:_,fit:w,lensWidth:q(T,`lensWidth`),lensHeight:q(E,`lensHeight`),tilt:q(D,`tilt`),roundness:q(O,`roundness`),bend:q(k,`bend`),reach:q(se,`reach`),curl:q(A,`curl`),dispersion:q(ce,`dispersion`),liquid:q(j,`liquid`),followCursor:q(M,`followCursor`),squeeze:N,focusOnClick:P,autoplay:F,interval:le,captureWheel:I},H.current?.wake()}),(0,d.useEffect)(()=>{H.current?.setItems(V.current)},[Y]),(0,d.useEffect)(()=>{let e=z.current;if(!e)return;let t=new i({dpr:Math.min(window.devicePixelRatio||1,2),alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1}),n=t.gl;if(!t.isWebgl2){n.getExtension(`WEBGL_lose_context`)?.loseContext();return}n.clearColor(0,0,0,0);let o=n.canvas;o.style.display=`block`,o.style.width=`100%`,o.style.height=`100%`,o.setAttribute(`aria-hidden`,`true`),e.prepend(o);let d=new r(n,{vertex:re,fragment:ie,transparent:!0,depthTest:!1,depthWrite:!1,uniforms:{tMap:{value:new a(n)},uRect:{value:[0,0,1,1]},uResolution:{value:[1,1]},uSize:{value:[1,1]},uImage:{value:[1,1]},uRadius:{value:16},uAlpha:{value:1},uReady:{value:0},uShift:{value:0},uDpr:{value:1},uPlaceholder:{value:[.5,.5,.5]}}});d.setBlendFunc(n.ONE,n.ONE_MINUS_SRC_ALPHA);let f=new s(n,{geometry:new u(n),program:d}),p=new l(n,{width:2,height:2,depth:!1,minFilter:n.LINEAR_MIPMAP_LINEAR,magFilter:n.LINEAR}),m={tScene:{value:p.texture},uResolution:{value:[1,1]},uDpr:{value:1},uCenter:{value:[0,0]},uHalf:{value:[1,1]},uAngle:{value:0},uExponent:{value:2},uInner:{value:60},uOuter:{value:80},uFlow:{value:0},uCurl:{value:0},uDispersion:{value:0},uStrength:{value:0},uSceneAlpha:{value:0}},h=new s(n,{geometry:new c(n),program:new r(n,{vertex:ae,fragment:oe,uniforms:m,depthTest:!1,depthWrite:!1})}),g=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,_=t.getExtension(`EXT_texture_filter_anisotropic`)?8:0,C=[],w=1,T=1,E=0,D=0,O=0,k=`spring`,se=0,A=0,ce=performance.now(),j=!0,M=!0,N=!0,P=-1,F=-1/0,le=performance.now(),ue=!1,I=0,L=0,R=null,de=!1,fe=``,U=1,W=0,ge=0,K={x:0,y:0,vx:0,vy:0,ready:!1},q={x:0,y:0,over:!1,down:!1,id:-1,startX:0,startY:0,startPos:0,dragging:!1,touch:!1,samples:[]},J={kind:`none`,t:0,running:!1,done:!1,readyAt:0},Y={index:-1,pending:-1,t:0,v:0,target:0},X=[],_e=(e,t)=>{let r=new a(n,{generateMipmaps:!0,minFilter:n.LINEAR_MIPMAP_LINEAR,magFilter:n.LINEAR,anisotropy:_}),i={item:e,index:t,texture:r,aspect:.8,loaded:!1,failed:!1,ready:0,color:[.5,.5,.5],image:[1,1],dispose:()=>{}},o=new Image;return o.crossOrigin=`anonymous`,o.decoding=`async`,o.onload=()=>{if(M&&C.includes(i)){r.image=o,r.update(),i.image=[o.naturalWidth||1,o.naturalHeight||1],i.aspect=i.image[0]/i.image[1];try{let e=document.createElement(`canvas`);e.width=8,e.height=8;let t=e.getContext(`2d`,{willReadFrequently:!0});if(t){t.drawImage(o,0,0,8,8);let e=t.getImageData(0,0,8,8).data,n=[0,0,0];for(let t=0;t<e.length;t+=4)n[0]+=e[t],n[1]+=e[t+1],n[2]+=e[t+2];i.color=n.map(e=>e/64/255)}}catch{i.color=[.5,.5,.5]}i.loaded=!0,N=!0,$()}},o.onerror=()=>{M&&(i.failed=!0,N=!0,$())},o.src=e.src,i.dispose=()=>{o.onload=null,o.onerror=null,n.deleteTexture(r.texture)},i},ve=e=>{C.forEach(e=>e.dispose()),C=e.map(_e),P=-1,R=null,de=!0,Y.target=0,Y.t=0,Y.v=0,Y.pending=-1,G(!1),J.readyAt=performance.now(),N=!0,$()},ye=e=>{let t=Math.max(24,e.cardHeight*T),n=ee[e.fit],r=C.map(e=>(n||e.aspect)*t),i=[],a=0;for(let t=0;t<r.length;t++)i.push(a+r[t]/2),a+=r[t]+e.gap;return{cardH:t,widths:r,centers:i,gap:e.gap,loop:Math.max(a,1)}},be=(e,t)=>{let n=0,r=1/0;for(let i=0;i<e.centers.length;i++){let a=Math.abs(y(e.centers[i]-t,e.loop));a<r&&(r=a,n=i)}return n},Z=(e,t)=>{let n=be(e,t);return t+y(e.centers[n]-t,e.loop)},xe=(e,t,n)=>{let r=be(e,n),i=y(n-e.centers[r],e.loop);return Math.round((n-i-e.centers[r])/e.loop)*t.loop+t.centers[r]+i*(t.widths[r]/e.widths[r])},Se=(e,t)=>{let n=Z(e,O),r=be(e,n),i=e.centers.length;for(let a=0;a<Math.abs(t);a++){let a=(r+(t>0?1:i-1))%i,o=t>0?e.widths[r]/2+e.gap+e.widths[a]/2:-(e.widths[a]/2+e.gap+e.widths[r]/2);n+=o,r=a}O=n,k=`spring`,N=!0,$()},Ce=(e,t)=>{let n=(t%e.centers.length+e.centers.length)%e.centers.length;O+=y(e.centers[n]-O,e.loop),k=`spring`,N=!0,$()},we=e=>{Y.index=e,Y.pending=-1,Y.target=1,G(!0),N=!0,$()},Q=()=>(Y.pending=-1,Y.target!==0&&(Y.target=0,G(!1),N=!0,$(),!0)),Te=()=>{J.running&&(J.t=1)},Ee=()=>{let e=J.running?J.t:+!!J.done,t={sceneAlpha:1,strength:1,card:null};if(!J.done&&!J.running)return t.sceneAlpha=0,t.strength=0,t;if(e>=1)return t;let n=J.kind;return n===`rise`?(t.strength=ne((e-.3)/.65),t.card=t=>{let n=Math.min(Math.abs(t)/(w*.6),1)*.34,r=b((e-n)/.6);return{alpha:b(r*4),x:0,y:(1-S(r))*T*.62,scale:.5+.5*ne((r-.18)/.82)}}):n===`bloom`?(t.strength=ne((e-.2)/.8),t.card=t=>{let n=Math.min(Math.abs(t)/(w*.6),1)*.25,r=x((e-n)/.55);return{alpha:r,x:0,y:0,scale:.92+.08*r}}):n===`spin`?(t.sceneAlpha=x(e/.25),t.strength=x((e-.55)/.45)):n===`deal`?(t.strength=x((e-.45)/.5),t.card=t=>{let n=Math.min(Math.abs(t)/(w*.6),1)*.3,r=x((e-.12-n)/.5);return{alpha:x((e-n)/.12),x:-t*(1-r),y:0,scale:1}}):(t.sceneAlpha=x(e),t.strength=x(e)),t},De=(e,t)=>{let n=g&&e.intro!==`none`?`fade`:e.intro;if(J.kind=te[n]?n:`none`,J.running=J.kind!==`none`,J.done=!J.running,J.t=0,J.done&&he(!0),J.kind===`spin`){let e=t.loop*1.6+w;E=O+e,D=-e*3,k=`spring`}},Oe=!1,ke=()=>{w=Math.max(1,e.clientWidth),T=Math.max(1,e.clientHeight),t.dpr=Math.min(window.devicePixelRatio||1,2,Math.sqrt(v/(w*T))),t.setSize(w,T),p.setSize(Math.max(2,Math.round(w*t.dpr)),Math.max(2,Math.round(T*t.dpr))),m.tScene.value=p.texture,N=!0},Ae=()=>{Oe=!0,$()},je=r=>{if(A=0,Oe&&(Oe=!1,ke()),!M)return;let i=B.current,a=Math.min(.05,Math.max(.001,(r-ce)/1e3));if(ce=r,!i||!C.length){j&&(A=requestAnimationFrame(je));return}let o=ye(i),s=C.length,c=!1;if(de?(O=Z(o,O),E=O,D=0,de=!1):R&&R.loop!==o.loop&&(E=xe(R,o,E),O=xe(R,o,O),q.startPos=E+(q.x-q.startX),c=!0),R=o,!J.running&&!J.done&&(C.every(e=>e.loaded||e.failed)||r-J.readyAt>3500)&&(O=Z(o,O),E=O,De(i,o)),J.running&&(J.t=Math.min(1,J.t+a/(te[J.kind]||1)),J.t>=1&&(J.running=!1,J.done=!0,he(!0)),c=!0),k===`wheel`&&r-se>150&&(O=Z(o,O),k=`spring`),q.dragging)c=!0;else{let e=J.running&&J.kind===`spin`?9:k===`wheel`?80:55,t=2*Math.sqrt(e),n=Math.ceil(a/(1/240)),r=a/n;for(let i=0;i<n;i++){let n=e*(O-E)-t*D;D+=n*r,E+=D*r}Math.abs(O-E)<.05&&Math.abs(D)<.5?(E=O,D=0):c=!0}if(Math.abs(E)>o.loop*8){let e=Math.round(E/o.loop)*o.loop;E-=e,O-=e,q.startPos-=e}let l=be(o,E);l!==P&&(P=l,me(l),pe.current.onChange?.(l,V.current[l])),Y.pending>=0&&k===`spring`&&Math.abs(O-E)<1.5&&Math.abs(D)<30&&(l===Y.pending?we(l):Y.pending=-1),i.autoplay&&!g&&J.done&&Y.target===0&&Y.t<.01&&!q.over&&!q.down&&!ue&&k===`spring`&&Math.abs(O-E)<1&&r-F>3e3&&r-le>i.interval*1e3&&(le=r,Se(o,1)),i.autoplay&&!g&&(c=!0);let u=Math.abs(E-ge)/a;ge=E;let ee=g?0:Math.min(u/2600,1);W+=(ee-W)*(1-Math.exp(-a/(ee>W?.07:.35))),W>.001&&(c=!0);let _=g?0:i.liquid,v=Math.max(-1,Math.min(1,D/2200)),x=2*Math.sqrt(120)*.32;L+=(120*(v-I)-x*L)*a,I+=L*a,(Math.abs(I)>5e-4||Math.abs(L)>.005)&&(c=!0),Y.v+=(64*(Y.target-Y.t)-16*Y.v)*a,Y.t+=Y.v*a,Math.abs(Y.target-Y.t)<5e-4&&Math.abs(Y.v)<.001?(Y.t=Y.target,Y.v=0):c=!0;let S=b(Y.t),re=ne(S),ie=Y.index>=0&&Y.index<s?o.widths[Y.index]:o.cardH,ae=Math.max(1,Math.min(1.3,T*.84/o.cardH,w*.92/ie)),oe=1+(ae-1)*re;Math.abs(oe-U)>5e-4&&(U=oe,e.style.setProperty(`--flex-carousel-lift`,U.toFixed(4)));let z=Ee(),H=w/2,G=T/2,_e=i.followCursor&&q.over&&!q.dragging&&!q.touch&&Y.target===0,ve=_e?q.x:H,Ce=_e?q.y:G;K.ready||(K.x=H,K.y=G,K.ready=!0);let Q=2*Math.sqrt(110)*.8;K.vx+=(110*(ve-K.x)-Q*K.vx)*a,K.vy+=(110*(Ce-K.y)-Q*K.vy)*a,K.x+=K.vx*a,K.y+=K.vy*a,(Math.abs(ve-K.x)+Math.abs(Ce-K.y)>.2||Math.abs(K.vx)+Math.abs(K.vy)>.5)&&(c=!0);let Te=o.cardH,Ae=i.lensWidth*w/2,$=i.lensHeight*w/2,Me=Math.abs(I)*_;Ae*=1+Me*.16,$*=1-Me*.08;let Ne=K.x-I*14*_;for(let e=0;e<s;e++){let t=C[e];t.loaded&&t.ready<1&&(t.ready=Math.min(1,t.ready+a/.45),c=!0)}let Pe=!J.done;if(N||c||q.dragging){N=!1,X=[];let e=t.dpr;d.uniforms.uResolution.value=[w,T],d.uniforms.uDpr.value=e,d.uniforms.uRadius.value=i.radius;let r=1-b(i.squeeze)*W,a=[];for(let e=0;e<s;e++){let t=o.widths[e],n=y(o.centers[e]-E,o.loop);for(let i=-3;i<=3;i++){let s=n+i*o.loop;if(Math.abs(s)-t/2>w+40)continue;let c=z.card?z.card(s):null,l=H+s+(c?c.x:0),u=r*(c?c.scale:1),d=c?c.alpha:1;if(S>0){if(e===Y.index&&Math.abs(s)<t)u*=1+(ae-1)*re;else{let e=Math.min(Math.abs(s)/w,1)*.25,t=ne(S*1.25-e);l+=Math.sign(s)*t*w*.7,d*=1-t}}let f=t*u;d<=.001||l+f/2<-40||l-f/2>w+40||a.push({i:e,rel:s,x:l,y:G+(c?c.y:0),cw:f,ch:Te*u,alpha:d})}}a.sort((e,t)=>Math.abs(t.rel)-Math.abs(e.rel));let c=!0;for(let e of a){let n=C[e.i];d.uniforms.tMap.value=n.texture,d.uniforms.uRect.value=[e.x,e.y,e.cw+2,e.ch+2],d.uniforms.uSize.value=[e.cw,e.ch],d.uniforms.uImage.value=n.image,d.uniforms.uAlpha.value=e.alpha,d.uniforms.uReady.value=n.ready,d.uniforms.uShift.value=g?0:Math.max(-1,Math.min(1,e.rel/(w*.75))),d.uniforms.uPlaceholder.value=n.color,t.render({scene:f,target:p,clear:c}),c=!1,X.push({index:e.i,x0:e.x-e.cw/2,x1:e.x+e.cw/2,y0:e.y-e.ch/2,y1:e.y+e.ch/2})}c&&(t.bindFramebuffer(p),n.viewport(0,0,p.width,p.height),n.clear(n.COLOR_BUFFER_BIT)),t.bindFramebuffer(),p.texture.bind(),n.generateMipmap(n.TEXTURE_2D),m.uResolution.value=[w,T],m.uDpr.value=e,m.uCenter.value=[Ne,K.y],m.uHalf.value=[Math.max(Ae,1),Math.max($,1)],m.uAngle.value=i.tilt*Math.PI/180,m.uExponent.value=2+(1-b(i.roundness))**1.5*10;let l=Math.max(Ae,1),u=Math.max($,1),ee=Math.max(4,i.reach*(l+u)*.5);m.uInner.value=ee,m.uOuter.value=ee*1.6,m.uFlow.value=i.bend*(l+u)*.45,m.uCurl.value=i.curl===`rise`?1:i.curl===`fall`?-1:0,m.uDispersion.value=i.dispersion*.12*(1+Math.abs(I)*_*1.2),m.uStrength.value=z.strength*(1-re),m.uSceneAlpha.value=z.sceneAlpha,t.render({scene:h})}let Fe=``;if(q.over&&!q.dragging&&J.done&&i.focusOnClick){let e=X.find(e=>q.x>=e.x0&&q.x<=e.x1&&q.y>=e.y0&&q.y<=e.y1);Y.target>0?Fe=`close`:e&&(Fe=`open`)}Fe!==fe&&(fe=Fe,fe?e.setAttribute(`data-hover`,fe):e.removeAttribute(`data-hover`)),j&&(c||Pe||N||q.down)&&(A=requestAnimationFrame(je))},$=()=>{!A&&j&&M&&(ce=performance.now(),A=requestAnimationFrame(je))},Me=t=>{let n=e.getBoundingClientRect();return[t.clientX-n.left,t.clientY-n.top]},Ne=e=>{if(e.button!==void 0&&e.button>0)return;Te();let[t,n]=Me(e);q.down=!0,q.id=e.pointerId,q.touch=e.pointerType===`touch`,q.startX=t,q.startY=n,q.x=t,q.y=n,q.startPos=E,q.dragging=!1,q.samples=[{x:t,t:performance.now()}],F=performance.now(),Math.abs(D)>40&&(O=E,D=0),N=!0,$()},Pe=t=>{let[n,r]=Me(t);if(q.x=n,q.y=r,q.over=!0,q.down&&t.pointerId===q.id){let i=n-q.startX,a=r-q.startY,o=q.touch?10:5;if(!q.dragging){if(q.touch&&Math.abs(a)>o&&Math.abs(a)>Math.abs(i)){q.down=!1;return}if(Math.abs(i)>o){q.dragging=!0,q.startX=n,q.startPos=E,Q();try{e.setPointerCapture(t.pointerId)}catch{q.dragging=!0}e.setAttribute(`data-dragging`,``)}}if(q.dragging){E=q.startPos-(n-q.startX),O=E,D=0;let e=performance.now();for(q.samples.push({x:n,t:e});q.samples.length>2&&e-q.samples[0].t>100;)q.samples.shift()}}N=!0,$()},Fe=t=>{if(!q.down||t.pointerId!==q.id)return;q.down=!1,e.removeAttribute(`data-dragging`);let n=B.current;if(!n)return;let r=ye(n);if(F=performance.now(),q.dragging){q.dragging=!1;let e=performance.now(),t=q.samples[0],n=q.samples[q.samples.length-1],i=0;t&&n&&n.t>t.t&&e-n.t<70&&(i=-((n.x-t.x)/(n.t-t.t))*1e3),D=i;let a=Z(r,E+i*.32);O=a,Math.abs(i)>400&&Math.abs(a-E)<1&&Se(r,i>0?1:-1),k=`spring`,$();return}if(Q())return;let[i,a]=Me(t),o=X.find(e=>i>=e.x0&&i<=e.x1&&a>=e.y0&&a<=e.y1);if(o){if(o.index===P&&Math.abs(O-E)<2)pe.current.onSelect?.(o.index,V.current[o.index]),n.focusOnClick&&we(o.index);else{let e=(o.x0+o.x1)/2-w/2;O=Z(r,E+e),k=`spring`,n.focusOnClick&&(Y.pending=o.index),$()}}},Ie=()=>{q.over=!1,N=!0,$()},Le=()=>{q.down=!1,q.dragging=!1,e.removeAttribute(`data-dragging`);let t=B.current;t&&(O=Z(ye(t),E),k=`spring`,$())},Re=e=>{let t=B.current;if(!t||e.ctrlKey)return;let n=e.deltaX,r=e.deltaY;e.shiftKey&&Math.abs(n)<Math.abs(r)&&(n=r,r=0);let i=e.deltaMode===1?16:e.deltaMode===2?T:1,a=Math.abs(n)>Math.abs(r);if(!a&&!t.captureWheel||(e.preventDefault(),Te(),F=performance.now(),Q()))return;let o=Math.max(-120,Math.min(120,(a?n:r)*i));O+=o*1.25,k=`wheel`,se=performance.now(),$()},ze=e=>{let t=B.current;if(!t)return;let n=ye(t);if(e.key===`ArrowRight`||e.key===`ArrowDown`)e.preventDefault(),Te(),Q(),F=performance.now(),Se(n,1);else if(e.key===`ArrowLeft`||e.key===`ArrowUp`)e.preventDefault(),Te(),Q(),F=performance.now(),Se(n,-1);else if(e.key===`Home`)e.preventDefault(),Q(),Ce(n,0);else if(e.key===`End`)e.preventDefault(),Q(),Ce(n,C.length-1);else if(e.key===`Escape`)Q()&&e.preventDefault();else if(e.key===`Enter`||e.key===` `){if(e.preventDefault(),Q()||P<0)return;pe.current.onSelect?.(P,V.current[P]),t.focusOnClick&&we(P)}},Be=()=>{ue=!0},Ve=()=>{ue=!1},He=()=>{document.hidden||$()};e.addEventListener(`pointerdown`,Ne),e.addEventListener(`pointermove`,Pe),e.addEventListener(`pointerup`,Fe),e.addEventListener(`pointerleave`,Ie),e.addEventListener(`pointercancel`,Le),e.addEventListener(`wheel`,Re,{passive:!1}),e.addEventListener(`keydown`,ze),e.addEventListener(`focus`,Be),e.addEventListener(`blur`,Ve),document.addEventListener(`visibilitychange`,He);let Ue=new ResizeObserver(Ae);Ue.observe(e);let We=new IntersectionObserver(([e])=>{j=e.isIntersecting,$()});return We.observe(e),H.current={wake:()=>{N=!0,$()},setItems:ve},Ae(),ve(V.current),()=>{M=!1,j=!1,H.current=null,cancelAnimationFrame(A),Ue.disconnect(),We.disconnect(),e.removeEventListener(`pointerdown`,Ne),e.removeEventListener(`pointermove`,Pe),e.removeEventListener(`pointerup`,Fe),e.removeEventListener(`pointerleave`,Ie),e.removeEventListener(`pointercancel`,Le),e.removeEventListener(`wheel`,Re),e.removeEventListener(`keydown`,ze),e.removeEventListener(`focus`,Be),e.removeEventListener(`blur`,Ve),document.removeEventListener(`visibilitychange`,He),C.forEach(e=>e.dispose()),C=[],n.getExtension(`WEBGL_lose_context`)?.loseContext(),o.parentNode&&o.parentNode.removeChild(o)}},[]);let X=J[U]||J[0],_e=X?X.title||X.alt||`Image ${U+1}`:``;return(0,f.jsxs)(`div`,{ref:z,className:`relative h-full w-full cursor-grab touch-pan-y select-none overflow-hidden overscroll-contain outline-none [-webkit-tap-highlight-color:transparent] focus-visible:shadow-[inset_0_0_0_2px_rgba(128,128,140,0.55)] data-[hover=open]:cursor-zoom-in data-[hover=close]:cursor-zoom-out data-[dragging]:cursor-grabbing ${de}`.trim(),style:{...fe,"--flex-carousel-half":`${Math.min(Math.max(o,.05),1)*50}%`},role:`region`,"aria-roledescription":`carousel`,"aria-label":`Image carousel`,tabIndex:0,children:[(0,f.jsx)(`style`,{children:g}),ue&&X&&W&&(0,f.jsxs)(`div`,{className:`pointer-events-none absolute inset-x-0 top-[calc(50%_+_var(--flex-carousel-half)_*_var(--flex-carousel-lift,1)_+_22px)] flex flex-col items-center gap-1.5 px-4 text-center animate-[flex-carousel-reveal_900ms_ease_both] motion-reduce:animate-none`,"aria-hidden":`true`,children:[(0,f.jsxs)(`span`,{className:`flex max-w-full flex-col items-center text-[15px] font-medium leading-[1.35] animate-[flex-carousel-title_520ms_cubic-bezier(0.22,1,0.36,1)] motion-reduce:animate-none`,children:[X.title||X.alt,X.subtitle&&(0,f.jsx)(`span`,{className:`font-normal opacity-60`,children:X.subtitle})]},U),(0,f.jsxs)(`span`,{className:`inline-flex items-center gap-[3px] text-[12px] leading-none tabular-nums opacity-50 transition-opacity duration-[400ms] data-[hidden]:opacity-0`,"data-hidden":ge?``:void 0,children:[(0,f.jsx)(C,{value:U+1}),(0,f.jsx)(`span`,{className:`opacity-60`,children:`/`}),(0,f.jsx)(`span`,{children:String(J.length).padStart(2,`0`)})]})]}),(0,f.jsx)(`div`,{className:`sr-only`,"aria-live":`polite`,"aria-atomic":`true`,children:`${_e}, ${U+1} of ${J.length}`})]})};export{w as default};