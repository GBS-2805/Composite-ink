import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=[`window`,`card`],o=1.24,s=`relative flex-none will-change-transform`,c=`pointer-events-none absolute top-[-12%] left-[-12%] block h-[124%] w-[124%]`,l=`absolute top-[8.33%] left-[8.33%] h-[83.33%] w-[83.33%] object-cover`,u=`pointer-events-none absolute right-[8.33%] bottom-[8.33%] left-[8.33%] p-5 text-white`,d=`#version 300 es
in vec2 position;
out vec2 vUv;
void main() {
  vUv = vec2(position.x * 0.5 + 0.5, 0.5 - position.y * 0.5);
  gl_Position = vec4(position, 0.0, 1.0);
}`,f=`#version 300 es
precision highp float;
uniform sampler2D uImage;
uniform vec2 uSize;
uniform vec2 uImageSize;
uniform float uUnit;
uniform float uScale;
uniform float uIdle;
uniform float uFrequency;
uniform int uOctaves;
uniform float uSeed;
uniform float uRadius;
uniform float uTime;
uniform float uFlow;
uniform float uChroma;
uniform float uGray;
uniform float uReady;
in vec2 vUv;
out vec4 fragColor;

vec4 permute(vec4 x) {
  return mod(((x * 34.0) + 1.0) * x, 289.0);
}

vec4 taylorInvSqrt(vec4 r) {
  return 1.79284291400159 - 0.85373472095314 * r;
}

float snoise(vec3 v) {
  const vec2 C = vec2(1.0 / 6.0, 1.0 / 3.0);
  const vec4 D = vec4(0.0, 0.5, 1.0, 2.0);
  vec3 i = floor(v + dot(v, C.yyy));
  vec3 x0 = v - i + dot(i, C.xxx);
  vec3 g = step(x0.yzx, x0.xyz);
  vec3 l = 1.0 - g;
  vec3 i1 = min(g.xyz, l.zxy);
  vec3 i2 = max(g.xyz, l.zxy);
  vec3 x1 = x0 - i1 + C.xxx;
  vec3 x2 = x0 - i2 + C.yyy;
  vec3 x3 = x0 - D.yyy;
  i = mod(i, 289.0);
  vec4 p = permute(permute(permute(i.z + vec4(0.0, i1.z, i2.z, 1.0)) + i.y + vec4(0.0, i1.y, i2.y, 1.0)) + i.x + vec4(0.0, i1.x, i2.x, 1.0));
  float n = 1.0 / 7.0;
  vec3 ns = n * D.wyz - D.xzx;
  vec4 j = p - 49.0 * floor(p * ns.z * ns.z);
  vec4 x_ = floor(j * ns.z);
  vec4 y_ = floor(j - 7.0 * x_);
  vec4 x = x_ * ns.x + ns.yyyy;
  vec4 y = y_ * ns.x + ns.yyyy;
  vec4 h = 1.0 - abs(x) - abs(y);
  vec4 b0 = vec4(x.xy, y.xy);
  vec4 b1 = vec4(x.zw, y.zw);
  vec4 s0 = floor(b0) * 2.0 + 1.0;
  vec4 s1 = floor(b1) * 2.0 + 1.0;
  vec4 sh = -step(h, vec4(0.0));
  vec4 a0 = b0.xzyw + s0.xzyw * sh.xxyy;
  vec4 a1 = b1.xzyw + s1.xzyw * sh.zzww;
  vec3 p0 = vec3(a0.xy, h.x);
  vec3 p1 = vec3(a0.zw, h.y);
  vec3 p2 = vec3(a1.xy, h.z);
  vec3 p3 = vec3(a1.zw, h.w);
  vec4 norm = taylorInvSqrt(vec4(dot(p0, p0), dot(p1, p1), dot(p2, p2), dot(p3, p3)));
  p0 *= norm.x;
  p1 *= norm.y;
  p2 *= norm.z;
  p3 *= norm.w;
  vec4 m = max(0.6 - vec4(dot(x0, x0), dot(x1, x1), dot(x2, x2), dot(x3, x3)), 0.0);
  m = m * m;
  return 42.0 * dot(m * m, vec4(dot(p0, x0), dot(p1, x1), dot(p2, x2), dot(p3, x3)));
}

float turbulence(vec2 p, float z) {
  float sum = 0.0;
  float amp = 1.0;
  for (int i = 0; i < 8; i++) {
    if (i >= uOctaves) break;
    sum += abs(snoise(vec3(p, z))) * amp;
    p = p * 2.0 + 19.19;
    amp *= 0.5;
  }
  return clamp(sum * 0.45 + 0.231, 0.0, 1.0);
}

float roundedBox(vec2 p, vec2 extent, float r) {
  vec2 q = abs(p) - extent + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

vec3 sampleImage(vec2 view) {
  vec2 uv = view / vec2(600.0, 750.0);
  float card = 600.0 / 750.0;
  float image = uImageSize.x / max(1.0, uImageSize.y);
  vec2 scale = card > image ? vec2(1.0, image / card) : vec2(card / image, 1.0);
  return texture(uImage, (uv - 0.5) * scale + 0.5).rgb;
}

void main() {
  vec2 view = vec2(300.0, 375.0) + (vUv * uSize - uSize * 0.5) / uUnit;
  float inside = min(min(view.x, 600.0 - view.x), min(view.y, 750.0 - view.y));
  float rim = 1.0 - smoothstep(0.0, 160.0, inside);
  float drift = snoise(vec3(view * 0.004 + uSeed * 0.37, uTime * 0.12)) * 0.5 + 0.5;
  float idle = uIdle * mix(smoothstep(0.55, 0.95, drift) * 0.5, 0.25 + 0.75 * smoothstep(0.3, 0.8, drift), rim);
  float scale = uScale * mix(0.2, 1.0, rim) + idle * 120.0;
  vec2 offset = vec2(0.0);
  if (scale > 0.01) {
    vec2 p = view * uFrequency + vec2(uSeed * 17.31, uSeed * 9.17);
    float z = uTime * (uFlow * 0.35 + uIdle * 0.5) + uSeed * 3.1;
    float red = turbulence(p, z);
    float blue = turbulence(p + vec2(31.7, 47.3), z + 5.3);
    offset = scale * (vec2(red, blue) - 0.5);
  }
  vec2 source = view + offset;
  float edge = roundedBox(source - vec2(300.0, 375.0), vec2(300.0, 375.0), uRadius);
  float alpha = (1.0 - smoothstep(-0.75 / uUnit, 0.75 / uUnit, edge)) * uReady;
  vec3 color = sampleImage(source);
  if (uChroma > 0.0) {
    vec2 split = offset * uChroma * 0.08 + vec2(uChroma * min(scale, 200.0) * 0.012, 0.0);
    color.r = sampleImage(source + split).r;
    color.b = sampleImage(source - split).b;
  }
  color = mix(color, vec3(dot(color, vec3(0.2126, 0.7152, 0.0722))), uGray);
  fragColor = vec4(color * alpha, alpha);
}`,p=(e,t,n)=>Math.min(n,Math.max(t,e)),m=(e,t)=>e>t?t+(e-t)*.2:e<-t?-t+(e+t)*.2:e,h=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},g=({image:e=`https://images.unsplash.com/photo-1762846818262-33c197852fa8?w=900&q=80&auto=format&fit=crop`,width:t=300,height:n=400,intensity:g=.5,sensitivity:_=.5,hoverDecay:v=.05,recovery:y=.6,grain:b=.25,detail:x=5,pattern:S=4,idle:C=.35,flow:w=0,chroma:T=0,travel:E=50,tilt:D=10,scope:O=`window`,radius:k=0,grayscale:A=!1,children:j,className:M=``,style:N})=>{let P=(0,r.useRef)(null),F=(0,r.useRef)(null),I=(0,r.useRef)(null),L=(0,r.useRef)(null),[R,z]=(0,r.useState)(!1),B={intensity:p(g,0,2),sensitivity:p(_,0,1),hoverDecay:p(v,0,1),recovery:Math.max(.05,y),frequency:.003+p(b,0,1)*.047,octaves:p(Math.round(x),1,8),seed:Math.round(S),idle:p(C,0,1),flow:p(w,0,2),chroma:p(T,0,2),travel:Math.max(0,E),tilt:p(D,0,45),scope:a.includes(O)?O:`window`,radius:Math.max(0,k),grayscale:A},V=(0,r.useRef)(B);return V.current=B,(0,r.useEffect)(()=>{let e=P.current,t=F.current;if(!e||!t)return;let n=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,r=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1}),i=null,a=null,s=null,c={};if(r){let e=h(r,r.VERTEX_SHADER,d),t=h(r,r.FRAGMENT_SHADER,f);if(e&&t&&(i=r.createProgram(),r.attachShader(i,e),r.attachShader(i,t),r.bindAttribLocation(i,0,`position`),r.linkProgram(i),r.deleteShader(e),r.deleteShader(t),r.getProgramParameter(i,r.LINK_STATUS)||(r.deleteProgram(i),i=null)),i){s=r.createBuffer(),r.bindBuffer(r.ARRAY_BUFFER,s),r.bufferData(r.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),r.STATIC_DRAW),r.enableVertexAttribArray(0),r.vertexAttribPointer(0,2,r.FLOAT,!1,0,0),a=r.createTexture(),r.bindTexture(r.TEXTURE_2D,a),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MIN_FILTER,r.LINEAR_MIPMAP_LINEAR),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MAG_FILTER,r.LINEAR),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_S,r.CLAMP_TO_EDGE),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_T,r.CLAMP_TO_EDGE),r.texImage2D(r.TEXTURE_2D,0,r.RGBA,1,1,0,r.RGBA,r.UNSIGNED_BYTE,new Uint8Array([0,0,0,0]));for(let e of[`uImage`,`uSize`,`uImageSize`,`uUnit`,`uScale`,`uIdle`,`uFrequency`,`uOctaves`,`uSeed`,`uRadius`,`uTime`,`uFlow`,`uChroma`,`uGray`,`uReady`])c[e]=r.getUniformLocation(i,e)}}i||z(!0);let l={x:0,y:0,rotate:0,level:0,time:0,cursorX:window.innerWidth/2,cursorY:window.innerHeight/2,lastX:window.innerWidth/2,lastY:window.innerHeight/2,seen:!1,hovered:!1,visible:!0,ready:!1,imageWidth:1,imageHeight:1},u=0,g=performance.now(),_=!0,v=0,y=0,b=()=>{if(!r||!i)return;let e=V.current,s=t.width,u=t.height;if(!s||!u)return;let d=Math.max(s/720,u/900)/o;r.viewport(0,0,s,u),r.clearColor(0,0,0,0),r.clear(r.COLOR_BUFFER_BIT),r.useProgram(i),r.activeTexture(r.TEXTURE0),r.bindTexture(r.TEXTURE_2D,a),r.uniform1i(c.uImage,0),r.uniform2f(c.uSize,s,u),r.uniform2f(c.uImageSize,l.imageWidth,l.imageHeight),r.uniform1f(c.uUnit,d),r.uniform1f(c.uScale,l.level*e.intensity*440),r.uniform1f(c.uIdle,e.idle),r.uniform1f(c.uFrequency,e.frequency),r.uniform1i(c.uOctaves,e.octaves),r.uniform1f(c.uSeed,e.seed),r.uniform1f(c.uRadius,Math.min(300,e.radius*(s/Math.max(1,t.clientWidth))/d)),r.uniform1f(c.uTime,l.time),r.uniform1f(c.uFlow,n?0:e.flow),r.uniform1f(c.uChroma,e.chroma),r.uniform1f(c.uGray,+!!e.grayscale),r.uniform1f(c.uReady,+!!l.ready),r.drawArrays(r.TRIANGLES,0,3)},x=t=>{if(u=0,!_)return;let r=V.current,i=Math.min(.05,Math.max(.001,(t-g)/1e3));g=t,l.time+=i;let a=Math.hypot(l.cursorX-l.lastX,l.cursorY-l.lastY)/i;l.lastX=l.cursorX,l.lastY=l.cursorY;let o=0,s=0;if(r.scope===`card`){if(l.hovered){let t=e.getBoundingClientRect();o=p((l.cursorX-t.left)/Math.max(1,t.width)*2-1,-1,1),s=p((l.cursorY-t.top)/Math.max(1,t.height)*2-1,-1,1)}}else l.seen&&(o=p(l.cursorX/Math.max(1,window.innerWidth)*2-1,-1,1),s=p(l.cursorY/Math.max(1,window.innerHeight)*2-1,-1,1));let c=1-Math.exp(-i/.16),d=n?0:m(o*120,r.travel),f=n?0:m(s*120,r.travel),h=n?0:o*r.tilt;l.x+=(d-l.x)*c,l.y+=(f-l.y)*c,l.rotate+=(h-l.rotate)*c;let S=r.scope===`window`||l.hovered?p(a/(2400-2100*r.sensitivity),0,1)**2:0;l.hovered&&(S=Math.max(S,r.hoverDecay));let C=S>l.level?.08:r.recovery;l.level+=(S-l.level)*(1-Math.exp(-i/C)),e.style.transform=`translate3d(${l.x.toFixed(2)}px, ${l.y.toFixed(2)}px, 0) rotate(${l.rotate.toFixed(3)}deg)`;let w=Math.abs(d-l.x)+Math.abs(f-l.y)+Math.abs(h-l.rotate)>.05||Math.abs(S-l.level)>.002||l.level>.002&&r.flow>0&&!n||a>1,T=r.idle>0&&!n;y=(y+1)%2,(w||!T||y===0)&&b(),v=w?0:v+i,l.visible&&(v<.25||T)&&(u=requestAnimationFrame(x))},S=()=>{!u&&_&&l.visible&&(v=0,g=performance.now(),u=requestAnimationFrame(x))};L.current=S;let C=()=>{let e=Math.min(window.devicePixelRatio||1,2),n=Math.max(1,Math.round(t.clientWidth*e)),r=Math.max(1,Math.round(t.clientHeight*e));(t.width!==n||t.height!==r)&&(t.width=n,t.height=r),b()};I.current=e=>{if(l.ready=!1,b(),!e)return;let t=new Image;t.crossOrigin=`anonymous`,t.decoding=`async`,t.onload=()=>{if(_){if(!r||!i)z(!0);else try{r.bindTexture(r.TEXTURE_2D,a),r.pixelStorei(r.UNPACK_FLIP_Y_WEBGL,!1),r.pixelStorei(r.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),r.texImage2D(r.TEXTURE_2D,0,r.RGBA,r.RGBA,r.UNSIGNED_BYTE,t),r.generateMipmap(r.TEXTURE_2D),l.imageWidth=t.naturalWidth||1,l.imageHeight=t.naturalHeight||1,l.ready=!0,z(!1),b()}catch{z(!0)}}},t.onerror=()=>{_&&z(!0)},t.src=e};let w=e=>{l.cursorX=e.clientX,l.cursorY=e.clientY,l.seen||(l.seen=!0,l.lastX=e.clientX,l.lastY=e.clientY),S()},T=()=>{l.hovered=!0,S()},E=()=>{l.hovered=!1,S()},D=new ResizeObserver(C);D.observe(t);let O=new IntersectionObserver(e=>{l.visible=e.some(e=>e.isIntersecting),l.visible&&S()});return O.observe(e),window.addEventListener(`pointermove`,w,{passive:!0}),e.addEventListener(`pointerenter`,T),e.addEventListener(`pointerleave`,E),C(),()=>{_=!1,cancelAnimationFrame(u),L.current=null,I.current=null,D.disconnect(),O.disconnect(),window.removeEventListener(`pointermove`,w),e.removeEventListener(`pointerenter`,T),e.removeEventListener(`pointerleave`,E),r&&(r.deleteTexture(a),r.deleteBuffer(s),r.deleteProgram(i))}},[]),(0,r.useEffect)(()=>{I.current?.(e)},[e]),(0,r.useEffect)(()=>{L.current?.()}),(0,i.jsxs)(`div`,{ref:P,className:`${s}${M?` ${M}`:``}`,style:{width:t,height:n,...N},children:[(0,i.jsx)(`canvas`,{ref:F,className:c,"aria-hidden":`true`}),R&&e&&(0,i.jsx)(`img`,{className:l,src:e,alt:``,style:{borderRadius:k,filter:A?`grayscale(1)`:void 0}}),j&&(0,i.jsx)(`div`,{className:u,children:j})]})};export{g as default};