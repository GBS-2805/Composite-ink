import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{a as r,i,n as a,r as o,t as s}from"./Triangle-CxvaD6kv.js";import{t as c}from"./RenderTarget-yTJj73BA.js";var l=e(n(),1),u=t(),d={swell:{scale:1.5,speed:.6,direction:250,chop:.55,stretch:0,glint:.7,contrast:1.25,perspective:.55,fog:.55},tide:{scale:1.3,speed:.5,direction:262,chop:.2,stretch:.12,glint:.45,contrast:1.1,perspective:.5,fog:.4},storm:{scale:.55,speed:1.6,direction:236,chop:1,stretch:.3,glint:1.3,contrast:1.8,perspective:.8,fog:.35},signal:{scale:.85,speed:1.2,direction:180,chop:.6,stretch:.85,glint:.25,contrast:1.2,perspective:0,fog:0}},f=96,ee=16,p=6900,te=3,ne=45e5,m=(e,t,n)=>Math.min(Math.max(e,t),n),h=(e,t)=>{try{let n=document.createElement(`canvas`).getContext(`2d`);if(!n)return t;n.fillStyle=`#000000`,n.fillStyle=e;let r=n.fillStyle;if(r.startsWith(`#`)){let e=parseInt(r.slice(1),16);return[(e>>16&255)/255,(e>>8&255)/255,(e&255)/255,1]}let i=r.match(/[\d.]+/g);return!i||i.length<3?t:[Number(i[0])/255,Number(i[1])/255,Number(i[2])/255,i[3]?Number(i[3]):1]}catch{return t}},re=`#version 300 es
in vec2 position;
void main() {
  gl_Position = vec4(position, 0.0, 1.0);
}
`,ie=`#version 300 es
in vec2 position;
uniform vec2 uTexel;
out vec2 vUv;
out vec2 vL;
out vec2 vR;
out vec2 vT;
out vec2 vB;
void main() {
  vUv = position * 0.5 + 0.5;
  vL = vUv - vec2(uTexel.x, 0.0);
  vR = vUv + vec2(uTexel.x, 0.0);
  vT = vUv + vec2(0.0, uTexel.y);
  vB = vUv - vec2(0.0, uTexel.y);
  gl_Position = vec4(position, 0.0, 1.0);
}
`,g=`#version 300 es
precision highp float;
in vec2 vUv;
in vec2 vL;
in vec2 vR;
in vec2 vT;
in vec2 vB;
out vec4 fragColor;
`,ae=`${g}
uniform sampler2D uTarget;
uniform float uAspect;
uniform vec2 uPoint;
uniform vec3 uValue;
uniform float uRadius;
void main() {
  vec2 offset = vUv - uPoint;
  offset.x *= uAspect;
  float falloff = exp(-dot(offset, offset) / uRadius);
  fragColor = vec4(texture(uTarget, vUv).xyz + uValue * falloff, 1.0);
}
`,oe=`${g}
uniform sampler2D uVelocity;
void main() {
  float left = texture(uVelocity, vL).y;
  float right = texture(uVelocity, vR).y;
  float top = texture(uVelocity, vT).x;
  float bottom = texture(uVelocity, vB).x;
  fragColor = vec4(0.5 * (right - left - top + bottom), 0.0, 0.0, 1.0);
}
`,se=`${g}
uniform sampler2D uVelocity;
uniform sampler2D uCurl;
uniform float uSwirl;
uniform float uDt;
void main() {
  float left = texture(uCurl, vL).x;
  float right = texture(uCurl, vR).x;
  float top = texture(uCurl, vT).x;
  float bottom = texture(uCurl, vB).x;
  float middle = texture(uCurl, vUv).x;
  vec2 force = 0.5 * vec2(abs(top) - abs(bottom), abs(right) - abs(left));
  force = force / (length(force) + 0.0001) * uSwirl * middle;
  force.y = -force.y;
  vec2 velocity = texture(uVelocity, vUv).xy + force * uDt;
  fragColor = vec4(clamp(velocity, -1000.0, 1000.0), 0.0, 1.0);
}
`,ce=`${g}
uniform sampler2D uVelocity;
void main() {
  vec2 middle = texture(uVelocity, vUv).xy;
  float left = vL.x < 0.0 ? -middle.x : texture(uVelocity, vL).x;
  float right = vR.x > 1.0 ? -middle.x : texture(uVelocity, vR).x;
  float top = vT.y > 1.0 ? -middle.y : texture(uVelocity, vT).y;
  float bottom = vB.y < 0.0 ? -middle.y : texture(uVelocity, vB).y;
  fragColor = vec4(0.5 * (right - left + top - bottom), 0.0, 0.0, 1.0);
}
`,le=`${g}
uniform sampler2D uPressure;
uniform sampler2D uDivergence;
void main() {
  float left = texture(uPressure, vL).x;
  float right = texture(uPressure, vR).x;
  float top = texture(uPressure, vT).x;
  float bottom = texture(uPressure, vB).x;
  float divergence = texture(uDivergence, vUv).x;
  fragColor = vec4((left + right + top + bottom - divergence) * 0.25, 0.0, 0.0, 1.0);
}
`,ue=`${g}
uniform sampler2D uPressure;
uniform sampler2D uVelocity;
void main() {
  float left = texture(uPressure, vL).x;
  float right = texture(uPressure, vR).x;
  float top = texture(uPressure, vT).x;
  float bottom = texture(uPressure, vB).x;
  vec2 velocity = texture(uVelocity, vUv).xy - vec2(right - left, top - bottom);
  fragColor = vec4(velocity, 0.0, 1.0);
}
`,de=`${g}
uniform sampler2D uVelocity;
uniform sampler2D uSource;
uniform vec2 uTexel;
uniform float uDt;
uniform float uFade;
void main() {
  vec2 from = vUv - uDt * texture(uVelocity, vUv).xy * uTexel;
  fragColor = texture(uSource, from) / (1.0 + uFade * uDt);
}
`,fe=`${g}
uniform sampler2D uSource;
uniform float uValue;
void main() {
  fragColor = texture(uSource, vUv) * uValue;
}
`,pe=`#version 300 es
precision highp float;
uniform vec2 uSize;
uniform vec4 uGrid;
uniform vec2 uOrigin;
uniform vec2 uSlat;
uniform float uTime;
uniform float uScale;
uniform float uDirection;
uniform float uChop;
uniform float uStretch;
uniform float uGlint;
uniform float uContrast;
uniform float uPerspective;
uniform float uFog;
uniform float uIntro;
uniform sampler2D tVelocity;
uniform sampler2D tInk;
uniform vec2 uFluidTexel;
uniform float uFluid;
uniform float uInk;
uniform float uLean;
out vec4 fragColor;

const float TURN[4] = float[4](0.0, -0.95, 0.78, 1.62);
const float LENGTH[4] = float[4](2.6, 1.7, 1.12, 0.76);
const float HEIGHT[4] = float[4](1.0, 0.75, 0.5, 0.3);
const float SHIFT[4] = float[4](0.0, 2.3, 4.1, 1.1);

void main() {
  vec2 cell = floor(gl_FragCoord.xy);
  float row = uGrid.y - 1.0 - cell.y;
  vec2 center = uOrigin + vec2(cell.x, row) * uGrid.zw + uSlat * 0.5;
  float v = clamp(center.y / uSize.y, 0.0, 1.0);

  vec2 flow = vec2(0.0);
  float ink = 0.0;
  if (uFluid > 0.5) {
    vec2 fluidUv = clamp(vec2(center.x / uSize.x, 1.0 - center.y / uSize.y), 0.0, 1.0);
    flow = texture(tVelocity, fluidUv).xy * uFluidTexel * uSize;
    ink = texture(tInk, fluidUv).x;
  }

  float horizon = mix(8.0, 0.5, uPerspective);
  float depth = (1.0 + horizon) / (v + horizon);
  vec2 world = vec2((center.x - uSize.x * 0.5) / uSize.y * depth, (depth - 1.0) * horizon * 2.2);
  world -= flow * 0.00018 * depth;
  world /= max(uScale, 0.05);

  float meander = 0.55 * sin(dot(world, vec2(0.23, 0.41)) * 0.9 + uTime * 0.13)
    + 0.3 * sin(dot(world, vec2(-0.37, 0.19)) * 1.4 - uTime * 0.09);

  float steep = uChop * 0.45;
  float height = 0.0;
  float total = 0.0;
  for (int i = 0; i < 4; i++) {
    float angle = uDirection + TURN[i];
    vec2 heading = vec2(cos(angle), sin(angle));
    float k = 6.2831853 / LENGTH[i];
    float omega = sqrt(9.81 * k) * 0.35;
    float theta = k * dot(world, heading) - omega * uTime + SHIFT[i] + meander * (0.6 + 0.3 * float(i));
    height += HEIGHT[i] * (cos(theta) + steep * cos(2.0 * theta));
    total += HEIGHT[i] * (1.0 + steep);
  }
  float level = clamp(0.5 + 0.5 * height / (total * 0.85), 0.0, 1.0);
  float crest = smoothstep(0.6, 1.0, level);
  float glint = crest * crest * uGlint;

  float haze = mix(1.0, 1.0 - uFog, pow(1.0 - v, 1.4));
  float light = (pow(level, uContrast) + glint * 0.8) * haze;
  float glow = 1.0 - exp(-max(ink, 0.0) * uInk * 1.6);
  light = 1.0 - (1.0 - clamp(light, 0.0, 1.0)) * (1.0 - glow);

  float front = uIntro * 1.35;
  float reveal = 1.0 - smoothstep(front - 0.35, front, v);
  float sweep = exp(-pow((v - front + 0.22) / 0.07, 2.0)) * (1.0 - uIntro);
  light = (light + sweep * 0.8) * reveal;
  light = max(light, 0.045 * reveal);
  float span = mix(1.0 - uStretch, 1.0, level) + glow * 0.3;
  span = clamp(span, 0.08, 1.0) * mix(0.1, 1.0, reveal);
  float tint = clamp(max(glint * 1.4, glow * 0.9) + sweep, 0.0, 1.0);
  float lean = clamp(flow.x / 1400.0, -1.0, 1.0) * uLean * reveal;

  fragColor = vec4(clamp(light, 0.0, 1.0), span, tint, 0.5 + 0.5 * lean);
}
`,me=`#version 300 es
precision highp float;
uniform sampler2D tField;
uniform vec2 uSize;
uniform float uDpr;
uniform vec4 uGrid;
uniform vec2 uOrigin;
uniform vec2 uSlat;
uniform float uRound;
uniform float uTilt;
uniform vec3 uColor;
uniform vec3 uGlintColor;
uniform vec4 uBackground;
out vec4 fragColor;

float pill(vec2 p, vec2 b, float r) {
  vec2 q = abs(p) - b + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
  vec2 p = vec2(gl_FragCoord.x, uSize.y * uDpr - gl_FragCoord.y) / uDpr;
  vec2 local = p - uOrigin;
  vec2 cell = floor(local / uGrid.zw);
  vec4 background = vec4(uBackground.rgb * uBackground.a, uBackground.a);
  vec4 slat = vec4(0.0);
  int reach = uTilt > 0.0 ? 1 : 0;
  for (int dx = -1; dx <= 1; dx++) {
    if (abs(dx) > reach) continue;
    vec2 neighbour = cell + vec2(float(dx), 0.0);
    if (neighbour.x < 0.0 || neighbour.y < 0.0 || neighbour.x >= uGrid.x || neighbour.y >= uGrid.y) continue;
    vec4 field = texelFetch(tField, ivec2(int(neighbour.x), int(uGrid.y - 1.0 - neighbour.y)), 0);
    vec2 offset = local - neighbour * uGrid.zw - uSlat * 0.5;
    float angle = (field.a - 0.5) * 2.0 * uTilt;
    float c = cos(angle);
    float s = sin(angle);
    vec2 turned = vec2(c * offset.x + s * offset.y, c * offset.y - s * offset.x);
    vec2 halfSize = vec2(uSlat.x * 0.5, uSlat.y * 0.5 * field.g);
    float radius = uRound * min(halfSize.x, halfSize.y);
    float alpha = clamp(0.5 - pill(turned, halfSize, radius) * uDpr, 0.0, 1.0) * field.r;
    if (alpha > slat.a) slat = vec4(mix(uColor, uGlintColor, field.b) * alpha, alpha);
  }
  fragColor = slat + background * (1.0 - slat.a);
}
`,_=({preset:e=`swell`,color:t=`#A855F7`,glintColor:n=`#ffffff`,backgroundColor:g=`#000000`,slatWidth:_=10,slatHeight:v=25,gap:he=3,roundness:y=.75,scale:ge,speed:b,direction:x,chop:S,stretch:C,glint:w,contrast:T,perspective:E,fog:D,interactive:O=!0,cursorStrength:k=1,cursorSize:A=40,swirl:j=0,trail:M=1.4,lean:N=0,intro:P=!0,introDuration:F=1.5,paused:I=!1,className:L=``,style:R})=>{let _e=(0,l.useRef)(null),z=(0,l.useRef)(null),B=(0,l.useRef)(null),V=d[e]||d.swell,H=(e,t)=>e??V[t],U=(0,l.useMemo)(()=>({color:h(t,[.66,.33,.97,1]),glintColor:h(n,[1,1,1,1]),backgroundColor:h(g,[0,0,0,1])}),[t,n,g]);return(0,l.useEffect)(()=>{z.current={...U,slatWidth:_,slatHeight:v,gap:he,roundness:y,scale:H(ge,`scale`),speed:H(b,`speed`),direction:H(x,`direction`),chop:H(S,`chop`),stretch:H(C,`stretch`),glint:H(w,`glint`),contrast:H(T,`contrast`),perspective:H(E,`perspective`),fog:H(D,`fog`),interactive:O,cursorStrength:k,cursorSize:A,swirl:j,trail:M,lean:N,intro:P,introDuration:F,paused:I},B.current?.()}),(0,l.useEffect)(()=>{let e=_e.current;if(!e)return;let t=new i({alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1}),n=t.gl;if(!t.isWebgl2){n.getExtension(`WEBGL_lose_context`)?.loseContext();return}n.clearColor(0,0,0,0);let l=n.canvas;l.style.display=`block`,l.style.width=`100%`,l.style.height=`100%`,l.setAttribute(`aria-hidden`,`true`),e.appendChild(l);let u=new s(n),d=new a(n),h=!!(n.getExtension(`EXT_color_buffer_float`)||n.getExtension(`EXT_color_buffer_half_float`)),g=e=>{n.deleteFramebuffer(e.buffer),n.deleteTexture(e.texture.texture)},_=new c(n,{width:1,height:1,depth:!1,minFilter:n.NEAREST,magFilter:n.NEAREST}),v={uSize:{value:[1,1]},uGrid:{value:[1,1,1,1]},uOrigin:{value:[0,0]},uSlat:{value:[1,1]},uTime:{value:0},uScale:{value:1},uDirection:{value:0},uChop:{value:.5},uStretch:{value:.3},uGlint:{value:1},uContrast:{value:1},uPerspective:{value:.7},uFog:{value:.5},uIntro:{value:0},tVelocity:{value:d},tInk:{value:d},uFluidTexel:{value:[1,1]},uFluid:{value:0},uInk:{value:1},uLean:{value:.5}},he=new o(n,{geometry:u,program:new r(n,{vertex:re,fragment:pe,uniforms:v,depthTest:!1,depthWrite:!1})}),y={tField:{value:_.texture},uSize:{value:[1,1]},uDpr:{value:1},uGrid:{value:[1,1,1,1]},uOrigin:{value:[0,0]},uSlat:{value:[1,1]},uRound:{value:1},uTilt:{value:0},uColor:{value:[1,1,1]},uGlintColor:{value:[1,1,1]},uBackground:{value:[0,0,0,1]}},ge=new o(n,{geometry:u,program:new r(n,{vertex:re,fragment:me,uniforms:y,depthTest:!1,depthWrite:!1})}),b={value:[1,1]},x=(e,t)=>new o(n,{geometry:u,program:new r(n,{vertex:ie,fragment:e,uniforms:{uTexel:b,...t},depthTest:!1,depthWrite:!1})}),S=x(ae,{uTarget:{value:d},uAspect:{value:1},uPoint:{value:[0,0]},uValue:{value:[0,0,0]},uRadius:{value:.01}}),C=x(oe,{uVelocity:{value:d}}),w=x(se,{uVelocity:{value:d},uCurl:{value:d},uSwirl:{value:20},uDt:{value:.016}}),T=x(ce,{uVelocity:{value:d}}),E=x(le,{uPressure:{value:d},uDivergence:{value:d}}),D=x(ue,{uPressure:{value:d},uVelocity:{value:d}}),O=x(de,{uVelocity:{value:d},uSource:{value:d},uDt:{value:.016},uFade:{value:1}}),k=x(fe,{uSource:{value:d},uValue:{value:0}}),A=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,j=1,M=1,N=0,P=performance.now(),F=0,I=0,L=!0,R=!0,V=null,H=0,U=!1,ve=0,W=[],G={x:0,y:0,tracked:!1},K=(e,n)=>t.render({scene:e,target:n,clear:!1}),q=(e,t)=>new c(n,{width:e,height:t,depth:!1,type:n.HALF_FLOAT,format:n.RGBA,internalFormat:n.RGBA16F,minFilter:n.LINEAR,magFilter:n.LINEAR}),J=(e,t)=>({read:q(e,t),write:q(e,t),swap(){let e=this.read;this.read=this.write,this.write=e}}),ye=()=>{V&&([V.velocity,V.ink,V.pressure].forEach(e=>{g(e.read),g(e.write)}),g(V.divergence),g(V.curl),V=null)},be=()=>{if(!h)return;let e=j/M,t=Math.max(8,Math.round(e>=1?f*e:f)),n=Math.max(8,Math.round(e>=1?f:f/e));V&&V.width===t&&V.height===n||(ye(),V={width:t,height:n,velocity:J(t,n),ink:J(t,n),pressure:J(t,n),divergence:q(t,n),curl:q(t,n)},b.value=[1/t,1/n])},Y=!1,xe=()=>{j=Math.max(1,e.clientWidth),M=Math.max(1,e.clientHeight),t.dpr=Math.min(window.devicePixelRatio||1,2,Math.sqrt(ne/(j*M))),t.setSize(j,M),be()},Se=()=>{Y=!0,Z()},Ce=e=>{let t=m(e.slatWidth,1,64),r=m(e.slatHeight,2,240),i=m(e.gap,0,64),a=t+i,o=r+i,s=Math.min(2048,Math.ceil((j+i)/a)+1),l=Math.min(2048,Math.ceil((M+i)/o)+1),u=(j-(s*a-i))/2,d=(M-(l*o-i))/2;return(_.width!==s||_.height!==l)&&(g(_),_=new c(n,{width:s,height:l,depth:!1,minFilter:n.NEAREST,magFilter:n.NEAREST}),y.tField.value=_.texture),{slatW:t,slatH:r,tilt:Math.min(.42,Math.asin(m((a*1.5-t*.5)/(r*.5),0,1))),grid:[s,l,a,o],origin:[u,d]}},X=(e,t,n,r)=>{let i=S.program.uniforms;i.uTarget.value=e.read.texture,i.uAspect.value=j/M,i.uPoint.value=t,i.uValue.value=n,i.uRadius.value=r,K(S,e.write),e.swap()},we=(e,t,n)=>{if(n.swirl>0){C.program.uniforms.uVelocity.value=e.velocity.read.texture,K(C,e.curl);let r=w.program.uniforms;r.uVelocity.value=e.velocity.read.texture,r.uCurl.value=e.curl.texture,r.uSwirl.value=m(n.swirl,0,2)*40,r.uDt.value=t,K(w,e.velocity.write),e.velocity.swap()}T.program.uniforms.uVelocity.value=e.velocity.read.texture,K(T,e.divergence),k.program.uniforms.uSource.value=e.pressure.read.texture,k.program.uniforms.uValue.value=.8,K(k,e.pressure.write),e.pressure.swap(),E.program.uniforms.uDivergence.value=e.divergence.texture;for(let t=0;t<ee;t++)E.program.uniforms.uPressure.value=e.pressure.read.texture,K(E,e.pressure.write),e.pressure.swap();D.program.uniforms.uPressure.value=e.pressure.read.texture,D.program.uniforms.uVelocity.value=e.velocity.read.texture,K(D,e.velocity.write),e.velocity.swap();let r=1/m(n.trail,.1,10),i=O.program.uniforms;i.uDt.value=t,i.uVelocity.value=e.velocity.read.texture,i.uSource.value=e.velocity.read.texture,i.uFade.value=r*1.4,K(O,e.velocity.write),e.velocity.swap(),i.uVelocity.value=e.velocity.read.texture,i.uSource.value=e.ink.read.texture,i.uFade.value=r,K(O,e.ink.write),e.ink.swap()},Te=e=>{k.program.uniforms.uValue.value=0,[e.velocity,e.ink,e.pressure].forEach(e=>{k.program.uniforms.uSource.value=e.read.texture,K(k,e.write),e.swap()})},Ee=e=>{if(N=0,Y&&(Y=!1,xe()),!R)return;let n=z.current,r=Math.min(.05,Math.max(0,(e-P)/1e3));if(P=e,!n)return;!n.paused&&!A&&(F+=r*n.speed),I=n.intro&&!A?I+r/Math.max(.2,n.introDuration):1;let i=Math.min(I,1),a=i<.5?4*i*i*i:1-(-2*i+2)**3/2;if(V&&W.length){let e=(m(n.cursorSize,4,600)/M)**2*.35,t=j/M;for(let[n,r,i,a,o]of W){if(o===null){X(V.velocity,[n,r],[i*p,a*p,0],e),X(V.ink,[n,r],[.13,0,0],e);continue}let s=e*.55,c=Math.sqrt(s*.5)*1.9,l=p*.08;for(let e=0;e<te;e++){let i=o+e/te*Math.PI*2,a=Math.cos(i),u=Math.sin(i),d=[n+a*c/t,r+u*c],f=[(a-u)*Math.SQRT1_2*l,(u+a)*Math.SQRT1_2*l,0];X(V.velocity,d,f,s),X(V.ink,d,[.75,0,0],s)}X(V.ink,[n,r],[.45,0,0],e)}W.length=0,U=!0}let o=V!==null&&e<H;V&&(o?we(V,Math.min(Math.max(r,1/240),1/30),n):U&&(Te(V),U=!1));let s=Ce(n);v.uSize.value=[j,M],v.uGrid.value=s.grid,v.uOrigin.value=s.origin,v.uSlat.value=[s.slatW,s.slatH],v.uTime.value=F,v.uScale.value=n.scale,v.uDirection.value=n.direction*Math.PI/180,v.uChop.value=m(n.chop,0,1.5),v.uStretch.value=m(n.stretch,0,.95),v.uGlint.value=Math.max(0,n.glint),v.uContrast.value=m(n.contrast,.2,4),v.uPerspective.value=m(n.perspective,0,1),v.uFog.value=m(n.fog,0,1),v.uIntro.value=a,v.uFluid.value=+!!o,v.tVelocity.value=V?V.velocity.read.texture:d,v.tInk.value=V?V.ink.read.texture:d,v.uFluidTexel.value=b.value,v.uInk.value=m(n.cursorStrength,0,3),v.uLean.value=m(n.lean,0,1),t.render({scene:he,target:_}),y.uSize.value=[j,M],y.uDpr.value=t.dpr,y.uGrid.value=s.grid,y.uOrigin.value=s.origin,y.uSlat.value=[s.slatW,s.slatH],y.uRound.value=m(n.roundness,0,1),y.uTilt.value=o&&n.lean>0?s.tilt:0,y.uColor.value=n.color.slice(0,3),y.uGlintColor.value=n.glintColor.slice(0,3),y.uBackground.value=n.backgroundColor,t.render({scene:ge});let c=!n.paused&&!A&&n.speed!==0||I<1;L&&(c||o||U)&&(N=requestAnimationFrame(Ee))},Z=()=>{!N&&L&&R&&(P=performance.now(),N=requestAnimationFrame(Ee))},De=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top,a=Math.max(1,n.width),o=Math.max(1,n.height);return{x:r,y:i,u:r/a,v:1-i/o,h:o,inside:r>=0&&i>=0&&r<=a&&i<=o}},Oe=(e,t,n,r,i)=>{W.length>32&&W.shift(),W.push([e,t,n,r,i]);let a=z.current;H=performance.now()+Math.max(1.5,(a?a.trail:1.4)*5)*1e3,Z()},ke=e=>{let t=z.current,n=De(e);!V||!t||!t.interactive||A||!n.inside?G.tracked=!1:(G.tracked&&(n.x!==G.x||n.y!==G.y)&&Oe(n.u,n.v,(n.x-G.x)/n.h,(G.y-n.y)/n.h,null),G.x=n.x,G.y=n.y,G.tracked=!0)},Q=e=>{let t=z.current,n=De(e);V&&t&&t.interactive&&!A&&n.inside&&(ve+=2.39996,Oe(n.u,n.v,0,0,ve))},$=()=>{G.tracked=!1},Ae=e=>{e.relatedTarget||$()},je=()=>{document.hidden||Z()};window.addEventListener(`pointermove`,ke,{passive:!0}),window.addEventListener(`pointerdown`,Q,{passive:!0}),window.addEventListener(`pointerout`,Ae,{passive:!0}),window.addEventListener(`blur`,$),document.addEventListener(`visibilitychange`,je);let Me=new ResizeObserver(Se);Me.observe(e);let Ne=new IntersectionObserver(([e])=>{L=e.isIntersecting,Z()});return Ne.observe(e),B.current=Z,Se(),()=>{R=!1,L=!1,cancelAnimationFrame(N),Me.disconnect(),Ne.disconnect(),window.removeEventListener(`pointermove`,ke),window.removeEventListener(`pointerdown`,Q),window.removeEventListener(`pointerout`,Ae),window.removeEventListener(`blur`,$),document.removeEventListener(`visibilitychange`,je),B.current=null,ye(),g(_),n.getExtension(`WEBGL_lose_context`)?.loseContext(),l.parentNode&&l.parentNode.removeChild(l)}},[]),(0,u.jsx)(`div`,{ref:_e,className:`relative h-full w-full overflow-hidden ${L}`.trim(),style:R})};export{_ as default};