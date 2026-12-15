import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a={low:{sim:64,dye:512,iterations:10},medium:{sim:96,dye:1024,iterations:16},high:{sim:128,dye:1440,iterations:20}},o=256,s=4,c=.3,l=`pointer-events-none fixed inset-0 data-[contained]:absolute`,u=`block h-full w-full`,d=`#version 300 es
precision highp float;
in vec2 aPosition;
uniform vec2 texelSize;
out vec2 vUv;
out vec2 vL;
out vec2 vR;
out vec2 vT;
out vec2 vB;
void main() {
  vUv = aPosition * 0.5 + 0.5;
  vL = vUv - vec2(texelSize.x, 0.0);
  vR = vUv + vec2(texelSize.x, 0.0);
  vT = vUv + vec2(0.0, texelSize.y);
  vB = vUv - vec2(0.0, texelSize.y);
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,f=`#version 300 es
precision highp float;
precision highp sampler2D;
in vec2 vUv;
in vec2 vL;
in vec2 vR;
in vec2 vT;
in vec2 vB;
out vec4 outColor;
`,ee={copy:`uniform sampler2D uTexture;
void main() {
  outColor = texture(uTexture, vUv);
}`,clear:`uniform sampler2D uTexture;
uniform float value;
void main() {
  outColor = value * texture(uTexture, vUv);
}`,splat:`uniform sampler2D uTarget;
uniform float aspectRatio;
uniform vec3 color;
uniform vec2 pointA;
uniform vec2 pointB;
uniform float radius;
void main() {
  vec2 scale = vec2(aspectRatio, 1.0);
  vec2 pa = (vUv - pointA) * scale;
  vec2 ba = (pointB - pointA) * scale;
  float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-9), 0.0, 1.0);
  vec2 d = pa - ba * h;
  vec3 base = texture(uTarget, vUv).xyz;
  outColor = vec4(base + exp(-dot(d, d) / radius) * color, 1.0);
}`,burst:`uniform sampler2D uTarget;
uniform float aspectRatio;
uniform vec2 point;
uniform float radius;
uniform float strength;
uniform float seed;
void main() {
  vec2 d = (vUv - point) * vec2(aspectRatio, 1.0);
  float distance = length(d);
  vec2 direction = d / max(distance, 0.00001);
  float angle = atan(d.y, d.x);
  float petals = 0.78 + 0.22 * sin(angle * 5.0 + seed) * sin(angle * 3.0 - seed * 1.7);
  vec2 twist = vec2(-direction.y, direction.x) * 0.3 * sin(angle * 4.0 + seed * 2.3);
  float falloff = exp(-dot(d, d) / radius) * distance / sqrt(radius);
  outColor = vec4(texture(uTarget, vUv).xy + (direction * petals + twist) * falloff * strength, 0.0, 1.0);
}`,crown:`uniform sampler2D uTarget;
uniform float aspectRatio;
uniform vec2 point;
uniform float radius;
uniform vec3 colorA;
uniform vec3 colorB;
uniform float seed;
void main() {
  vec2 d = (vUv - point) * vec2(aspectRatio, 1.0);
  vec3 ink = exp(-dot(d, d) / (radius * 0.45)) * colorA;
  for (int i = 0; i < 7; i++) {
    float index = float(i);
    float angle = seed + index * 0.8975979 + sin(seed * 3.0 + index * 1.9) * 0.35;
    float reach = sqrt(radius) * (0.75 + 0.45 * fract(sin(seed * 7.1 + index * 3.7) * 43.7));
    float drop = radius * (0.08 + 0.12 * fract(sin(seed * 2.9 + index * 5.3) * 31.9));
    vec2 q = d - vec2(cos(angle), sin(angle)) * reach;
    ink += exp(-dot(q, q) / drop) * mix(colorA, colorB, fract(index * 0.37 + 0.2));
  }
  outColor = vec4(texture(uTarget, vUv).xyz + ink, 1.0);
}`,advection:`uniform sampler2D uVelocity;
uniform sampler2D uSource;
uniform vec2 texelSize;
uniform float dt;
uniform float dissipation;
void main() {
  vec2 coord = vUv - dt * texture(uVelocity, vUv).xy * texelSize;
  outColor = texture(uSource, coord) / (1.0 + dissipation * dt);
}`,divergence:`uniform sampler2D uVelocity;
void main() {
  float L = texture(uVelocity, vL).x;
  float R = texture(uVelocity, vR).x;
  float T = texture(uVelocity, vT).y;
  float B = texture(uVelocity, vB).y;
  vec2 C = texture(uVelocity, vUv).xy;
  if (vL.x < 0.0) L = -C.x;
  if (vR.x > 1.0) R = -C.x;
  if (vT.y > 1.0) T = -C.y;
  if (vB.y < 0.0) B = -C.y;
  outColor = vec4(0.5 * (R - L + T - B), 0.0, 0.0, 1.0);
}`,curl:`uniform sampler2D uVelocity;
void main() {
  float L = texture(uVelocity, vL).y;
  float R = texture(uVelocity, vR).y;
  float T = texture(uVelocity, vT).x;
  float B = texture(uVelocity, vB).x;
  outColor = vec4(0.5 * (R - L - T + B), 0.0, 0.0, 1.0);
}`,vorticity:`uniform sampler2D uVelocity;
uniform sampler2D uCurl;
uniform float curl;
uniform float dt;
void main() {
  float L = texture(uCurl, vL).x;
  float R = texture(uCurl, vR).x;
  float T = texture(uCurl, vT).x;
  float B = texture(uCurl, vB).x;
  float C = texture(uCurl, vUv).x;
  vec2 force = 0.5 * vec2(abs(T) - abs(B), abs(R) - abs(L));
  force /= length(force) + 0.0001;
  force *= curl * C;
  force.y *= -1.0;
  vec2 velocity = texture(uVelocity, vUv).xy + force * dt;
  outColor = vec4(clamp(velocity, -1000.0, 1000.0), 0.0, 1.0);
}`,pressure:`uniform sampler2D uPressure;
uniform sampler2D uDivergence;
void main() {
  float L = texture(uPressure, vL).x;
  float R = texture(uPressure, vR).x;
  float T = texture(uPressure, vT).x;
  float B = texture(uPressure, vB).x;
  float divergence = texture(uDivergence, vUv).x;
  outColor = vec4((L + R + B + T - divergence) * 0.25, 0.0, 0.0, 1.0);
}`,gradient:`uniform sampler2D uPressure;
uniform sampler2D uVelocity;
void main() {
  float L = texture(uPressure, vL).x;
  float R = texture(uPressure, vR).x;
  float T = texture(uPressure, vT).x;
  float B = texture(uPressure, vB).x;
  vec2 velocity = texture(uVelocity, vUv).xy - vec2(R - L, T - B);
  outColor = vec4(velocity, 0.0, 1.0);
}`,prefilter:`uniform sampler2D uTexture;
uniform vec3 curve;
uniform float threshold;
void main() {
  vec3 c = texture(uTexture, vUv).rgb;
  float br = max(c.r, max(c.g, c.b));
  float rq = clamp(br - curve.x, 0.0, curve.y);
  rq = curve.z * rq * rq;
  c *= max(rq, br - threshold) / max(br, 0.0001);
  outColor = vec4(c, 0.0);
}`,blur:`uniform sampler2D uTexture;
uniform float intensity;
void main() {
  vec4 sum = texture(uTexture, vL) + texture(uTexture, vR) + texture(uTexture, vT) + texture(uTexture, vB);
  outColor = sum * 0.25 * intensity;
}`,display:`uniform sampler2D uTexture;
uniform sampler2D uBloom;
uniform vec2 texelSize;
uniform float shading;
uniform float bloom;
uniform float light;
float hash(vec2 p) {
  vec3 q = fract(vec3(p.xyx) * 0.1031);
  q += dot(q, q.yzx + 33.33);
  return fract((q.x + q.y) * q.z);
}
void main() {
  vec3 c = texture(uTexture, vUv).rgb;
  if (shading > 0.0) {
    float dx = length(texture(uTexture, vR).rgb) - length(texture(uTexture, vL).rgb);
    float dy = length(texture(uTexture, vT).rgb) - length(texture(uTexture, vB).rgb);
    vec3 n = normalize(vec3(dx, dy, length(texelSize)));
    c *= mix(1.0, clamp(n.z + 0.7, 0.7, 1.0), shading);
  }
  if (bloom > 0.0) {
    c += max(texture(uBloom, vUv).rgb, 0.0) * bloom;
  }
  c = max(c, 0.0);
  float peak = max(c.r, max(c.g, c.b));
  float grain = (hash(gl_FragCoord.xy) - 0.5) / 255.0 * smoothstep(0.0, 0.03, peak);
  if (light > 0.5) {
    vec3 transmit = exp(-2.4 * c);
    float low = min(transmit.r, min(transmit.g, transmit.b));
    float alpha = clamp(1.0 - low + grain, 0.0, 1.0);
    outColor = vec4(min(transmit - low, vec3(alpha)), alpha);
  } else {
    c = max(c + grain, 0.0);
    float alpha = clamp(max(c.r, max(c.g, c.b)), 0.0, 1.0);
    outColor = vec4(min(c, vec3(alpha)), alpha);
  }
}`},p=(e,t,n)=>Math.min(n,Math.max(t,e)),m=e=>{let t=String(e).replace(`#`,``).trim();t.length===3&&(t=[...t].map(e=>e+e).join(``));let n=parseInt(t.slice(0,6),16);return Number.isNaN(n)?[1,1,1]:[(n>>16&255)/255,(n>>8&255)/255,(n&255)/255]},te=(e,t,n)=>{let r=Math.floor(e*6),i=e*6-r,a=n*(1-t),o=n*(1-i*t),s=n*(1-(1-i)*t),c=(r%6+6)%6;return c===0?[n,s,a]:c===1?[o,n,a]:c===2?[a,n,s]:c===3?[a,o,n]:c===4?[s,a,n]:[n,a,o]};function h({colors:e=[`#4f8cff`,`#2dd4bf`,`#ffd166`],rainbow:t=!0,colorSpeed:n=1,intensity:h=1,size:g=1,force:_=1,swirl:v=3,trail:ne=1,momentum:re=1,shading:y=1,glow:b=0,quality:x=`high`,clickSplash:S=!0,intro:C=!0,contained:w=!1,theme:T=`dark`,zIndex:E=50,className:D=``,style:O}){let k=(0,r.useRef)(null),ie=(0,r.useRef)(null),ae=(0,r.useRef)(0),[A,oe]=(0,r.useState)(0),j={palette:(Array.isArray(e)&&e.length?e:[`#ffffff`]).map(m),rainbow:t,colorSpeed:Math.max(0,n),intensity:Math.max(0,h),size:Math.max(.05,g),force:Math.max(0,_),swirl:Math.max(0,v),trail:Math.max(.05,ne),momentum:Math.max(.05,re),shading:p(y,0,1),glow:p(b,0,1),quality:a[x]?x:`high`,clickSplash:S,contained:w,light:T===`light`},M=(0,r.useRef)(j);M.current=j;let se=(0,r.useRef)(C);return(0,r.useEffect)(()=>{let e=k.current?.parentElement;if(!w||!e||getComputedStyle(e).position!==`static`)return;let t=e.style.position;return e.style.position=`relative`,()=>{e.style.position=t}},[w]),(0,r.useEffect)(()=>{window.clearTimeout(ae.current);let e=ie.current;if(!e)return;let t=e.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,preserveDrawingBuffer:!1});if(!t)return;t.getExtension(`EXT_color_buffer_float`),t.getExtension(`EXT_color_buffer_half_float`);let n=t.getExtension(`KHR_parallel_shader_compile`),r=(e,n)=>{let r=t.createTexture();t.bindTexture(t.TEXTURE_2D,r),t.texImage2D(t.TEXTURE_2D,0,e,4,4,0,n,t.HALF_FLOAT,null);let i=t.createFramebuffer();t.bindFramebuffer(t.FRAMEBUFFER,i),t.framebufferTexture2D(t.FRAMEBUFFER,t.COLOR_ATTACHMENT0,t.TEXTURE_2D,r,0);let a=t.checkFramebufferStatus(t.FRAMEBUFFER)===t.FRAMEBUFFER_COMPLETE;return t.bindFramebuffer(t.FRAMEBUFFER,null),t.deleteFramebuffer(i),t.deleteTexture(r),a},i={internal:t.RGBA16F,format:t.RGBA};if(!r(i.internal,i.format))return;let l=r(t.RG16F,t.RG)?{internal:t.RG16F,format:t.RG}:i,u=r(t.R16F,t.RED)?{internal:t.R16F,format:t.RED}:l,m=(e,n)=>{let r=t.createShader(e);return t.shaderSource(r,n),t.compileShader(r),r},h=m(t.VERTEX_SHADER,d),g={};Object.entries(ee).forEach(([e,n])=>{let r=m(t.FRAGMENT_SHADER,f+n),i=t.createProgram();t.attachShader(i,h),t.attachShader(i,r),t.bindAttribLocation(i,0,`aPosition`),t.linkProgram(i),t.deleteShader(r),g[e]={program:i,uniforms:{}}}),t.deleteShader(h);let _=!1,v=!1,ne=()=>!n||Object.values(g).every(e=>t.getProgramParameter(e.program,n.COMPLETION_STATUS_KHR)),re=()=>ne()?(Object.values(g).forEach(e=>{t.getProgramParameter(e.program,t.LINK_STATUS)||(v=!0);let n=t.getProgramParameter(e.program,t.ACTIVE_UNIFORMS);for(let r=0;r<n;r++){let n=t.getActiveUniform(e.program,r);n&&(e.uniforms[n.name]=t.getUniformLocation(e.program,n.name))}}),_=!0,!0):!1,y=t.createBuffer(),b=t.createVertexArray();t.bindVertexArray(b),t.bindBuffer(t.ARRAY_BUFFER,y),t.bufferData(t.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),t.STATIC_DRAW),t.enableVertexAttribArray(0),t.vertexAttribPointer(0,2,t.FLOAT,!1,0,0);let x=new Set,S=!1,C=!1,w=()=>{t.isContextLost()||(!_&&!ne()?requestAnimationFrame(w):Object.values(g).forEach(e=>t.deleteProgram(e.program)))},T=()=>{t.isContextLost()||(x.forEach(e=>{t.deleteFramebuffer(e.fbo),t.deleteTexture(e.texture)}),x.clear(),w(),t.deleteBuffer(y),t.deleteVertexArray(b))};if(n||re(),v){T();return}let E=e=>{let n=g[e];return t.useProgram(n.program),n.uniforms},D=e=>{e?(t.viewport(0,0,e.width,e.height),t.bindFramebuffer(t.FRAMEBUFFER,e.fbo)):(t.viewport(0,0,t.drawingBufferWidth,t.drawingBufferHeight),t.bindFramebuffer(t.FRAMEBUFFER,null)),t.drawArrays(t.TRIANGLE_STRIP,0,4)},O=(e,n,r,i)=>{t.activeTexture(t.TEXTURE0);let a=t.createTexture();t.bindTexture(t.TEXTURE_2D,a),t.texParameteri(t.TEXTURE_2D,t.TEXTURE_MIN_FILTER,i),t.texParameteri(t.TEXTURE_2D,t.TEXTURE_MAG_FILTER,i),t.texParameteri(t.TEXTURE_2D,t.TEXTURE_WRAP_S,t.CLAMP_TO_EDGE),t.texParameteri(t.TEXTURE_2D,t.TEXTURE_WRAP_T,t.CLAMP_TO_EDGE),t.texImage2D(t.TEXTURE_2D,0,r.internal,e,n,0,r.format,t.HALF_FLOAT,null);let o=t.createFramebuffer();t.bindFramebuffer(t.FRAMEBUFFER,o),t.framebufferTexture2D(t.FRAMEBUFFER,t.COLOR_ATTACHMENT0,t.TEXTURE_2D,a,0),t.viewport(0,0,e,n),t.clearColor(0,0,0,0),t.clear(t.COLOR_BUFFER_BIT);let s={texture:a,fbo:o,width:e,height:n,texelX:1/e,texelY:1/n,attach:e=>(t.activeTexture(t.TEXTURE0+e),t.bindTexture(t.TEXTURE_2D,a),e)};return x.add(s),s},k=e=>{e&&(t.deleteFramebuffer(e.fbo),t.deleteTexture(e.texture),x.delete(e))},A=(e,n,r,i)=>{t.bindTexture(t.TEXTURE_2D,e.texture),t.texImage2D(t.TEXTURE_2D,0,i.internal,n,r,0,i.format,t.HALF_FLOAT,null),e.width=n,e.height=r,e.texelX=1/n,e.texelY=1/r},j=(e,t,n,r)=>{let i={read:O(e,t,n,r),write:O(e,t,n,r),width:e,height:t,texelX:1/e,texelY:1/t,swap:()=>{let e=i.read;i.read=i.write,i.write=e}};return i},N=(e,n,r,i,a,o)=>{if(o){let o=O(n,r,i,a),s=E(`copy`);t.uniform1i(s.uTexture,e.read.attach(0)),D(o),k(e.read),e.read=o}else A(e.read,n,r,i);A(e.write,n,r,i),e.width=n,e.height=r,e.texelX=1/n,e.texelY=1/r},P=e=>{let n=t.drawingBufferWidth,r=t.drawingBufferHeight,i=Math.max(n,r)/Math.max(1,Math.min(n,r)),a=Math.round(e),o=Math.round(e*i);return n>r?{width:o,height:a}:{width:a,height:o}},ce=()=>{let t=Math.min(window.devicePixelRatio||1,2),n=Math.max(1,Math.floor(e.clientWidth*t)),r=Math.max(1,Math.floor(e.clientHeight*t));(e.width!==n||e.height!==r)&&(e.width=n,e.height=r)},le=()=>{let e=a[M.current.quality],n=Math.min(t.drawingBufferWidth,t.drawingBufferHeight);return{sim:P(e.sim),ink:P(Math.max(e.sim,Math.min(e.dye,n)))}};ce();let F=le(),I=j(F.ink.width,F.ink.height,i,t.LINEAR),L=j(F.sim.width,F.sim.height,l,t.LINEAR),R=j(F.sim.width,F.sim.height,u,t.NEAREST),z=O(F.sim.width,F.sim.height,u,t.NEAREST),B=O(F.sim.width,F.sim.height,u,t.NEAREST),V=null,H=[],ue=()=>{k(V),H.forEach(k),V=null,H=[]},de=()=>{if(V)return V;let e=P(o),n=O(e.width,e.height,i,t.LINEAR);for(let n=0;n<s;n++){let r=e.width>>n+1,a=e.height>>n+1;if(r<2||a<2)break;H.push(O(r,a,i,t.LINEAR))}return V=n,n},fe=()=>{ce();let e=le();(I.width!==e.ink.width||I.height!==e.ink.height)&&N(I,e.ink.width,e.ink.height,i,t.LINEAR,!0),(L.width!==e.sim.width||L.height!==e.sim.height)&&(N(L,e.sim.width,e.sim.height,l,t.LINEAR,!0),N(R,e.sim.width,e.sim.height,u,t.NEAREST,!1),A(z,e.sim.width,e.sim.height,u),A(B,e.sim.width,e.sim.height,u));let n=P(o);V&&(V.width!==n.width||V.height!==n.height)&&ue()},U=t=>{let n=e.width/e.height;return .2*M.current.size*t/100*(n>1?n:1)},pe=(n,r,i,a,o,s,c,l)=>{let u=E(`splat`);t.uniform1i(u.uTarget,L.read.attach(0)),t.uniform1f(u.aspectRatio,e.width/e.height),t.uniform2f(u.pointA,n,r),t.uniform2f(u.pointB,i,a),t.uniform3f(u.color,o,s,0),t.uniform1f(u.radius,l),D(L.write),L.swap(),t.uniform1i(u.uTarget,I.read.attach(0)),t.uniform3f(u.color,c[0],c[1],c[2]),D(I.write),I.swap()},W=(e,t)=>{let n=M.current,r=((e+t/1e3*n.colorSpeed*.6)%1+1)%1;if(n.rainbow)return te(r,1,1);let i=n.palette;if(i.length===1)return i[0];let a=r*i.length,o=i[Math.floor(a)%i.length],s=i[(Math.floor(a)+1)%i.length],c=a-Math.floor(a),l=c*c*(3-2*c);return[o[0]+(s[0]-o[0])*l,o[1]+(s[1]-o[1])*l,o[2]+(s[2]-o[2])*l]},G=(e,t)=>e.map(e=>(M.current.light?1-e:e)*t),me=(t,n,r)=>{let i=M.current,a=e.width/e.height,o=Math.hypot((t.x-t.px)*a,t.y-t.py);if(o>.35){t.px=t.x,t.py=t.y;return}let s=t.x-t.px,c=t.y-t.py;a<1?s*=a:c/=a;let l=U(1),u=1+o/(1.77*Math.sqrt(l)),d=6e3*i.force/Math.sqrt(u),f=.15*i.intensity*Math.min(n*60,1)/Math.sqrt(u),ee=G(W(t.offset,r),f);pe(t.px,t.py,t.x,t.y,s*d,c*d,ee,l),t.px=t.x,t.py=t.y},he=(n,r,i)=>{let a=M.current,o=Math.random()*Math.PI*2,s=e.width/e.height,c=E(`burst`);t.uniform1i(c.uTarget,L.read.attach(0)),t.uniform1f(c.aspectRatio,s),t.uniform2f(c.point,n,r),t.uniform1f(c.radius,U(3)),t.uniform1f(c.strength,1100*a.force),t.uniform1f(c.seed,o),D(L.write),L.swap();let l=Math.random(),u=1.6*a.intensity,d=G(W(l,i),u),f=G(W(l+.3,i),u);c=E(`crown`),t.uniform1i(c.uTarget,I.read.attach(0)),t.uniform1f(c.aspectRatio,s),t.uniform2f(c.point,n,r),t.uniform1f(c.radius,U(1.6)),t.uniform3f(c.colorA,d[0],d[1],d[2]),t.uniform3f(c.colorB,f[0],f[1],f[2]),t.uniform1f(c.seed,o),D(I.write),I.swap()},ge=e=>{let n=M.current,r=a[n.quality].iterations;t.disable(t.BLEND);let i=E(`curl`);t.uniform2f(i.texelSize,L.texelX,L.texelY),t.uniform1i(i.uVelocity,L.read.attach(0)),D(B),i=E(`vorticity`),t.uniform2f(i.texelSize,L.texelX,L.texelY),t.uniform1i(i.uVelocity,L.read.attach(0)),t.uniform1i(i.uCurl,B.attach(1)),t.uniform1f(i.curl,n.swirl),t.uniform1f(i.dt,e),D(L.write),L.swap(),i=E(`divergence`),t.uniform2f(i.texelSize,L.texelX,L.texelY),t.uniform1i(i.uVelocity,L.read.attach(0)),D(z),i=E(`clear`),t.uniform1i(i.uTexture,R.read.attach(0)),t.uniform1f(i.value,.1),D(R.write),R.swap(),i=E(`pressure`),t.uniform2f(i.texelSize,L.texelX,L.texelY),t.uniform1i(i.uDivergence,z.attach(0));for(let e=0;e<r;e++)t.uniform1i(i.uPressure,R.read.attach(1)),D(R.write),R.swap();i=E(`gradient`),t.uniform2f(i.texelSize,L.texelX,L.texelY),t.uniform1i(i.uPressure,R.read.attach(0)),t.uniform1i(i.uVelocity,L.read.attach(1)),D(L.write),L.swap(),i=E(`advection`),t.uniform2f(i.texelSize,L.texelX,L.texelY),t.uniform1i(i.uVelocity,L.read.attach(0)),t.uniform1i(i.uSource,L.read.attach(0)),t.uniform1f(i.dt,e),t.uniform1f(i.dissipation,2/n.momentum),D(L.write),L.swap(),t.uniform1i(i.uVelocity,L.read.attach(0)),t.uniform1i(i.uSource,I.read.attach(1)),t.uniform1f(i.dissipation,3.5/n.trail),D(I.write),I.swap()},_e=e=>{let n=de();if(!H.length)return;t.disable(t.BLEND);let r=E(`prefilter`),i=.21009999999999998;t.uniform3f(r.curve,.08990000000000001,i*2,.25/i),t.uniform1f(r.threshold,c),t.uniform1i(r.uTexture,I.read.attach(0)),D(n),r=E(`blur`),t.uniform1f(r.intensity,1);let a=n;H.forEach(e=>{t.uniform2f(r.texelSize,a.texelX,a.texelY),t.uniform1i(r.uTexture,a.attach(0)),D(e),a=e}),t.blendFunc(t.ONE,t.ONE),t.enable(t.BLEND);for(let e=H.length-2;e>=0;e--){let n=H[e];t.uniform2f(r.texelSize,a.texelX,a.texelY),t.uniform1i(r.uTexture,a.attach(0)),D(n),a=n}t.disable(t.BLEND),t.uniform1f(r.intensity,e),t.uniform2f(r.texelSize,a.texelX,a.texelY),t.uniform1i(r.uTexture,a.attach(0)),D(n)},ve=()=>{let e=M.current;e.glow>0&&_e(2*e.glow),t.disable(t.BLEND);let n=E(`display`);t.uniform2f(n.texelSize,1/t.drawingBufferWidth,1/t.drawingBufferHeight),t.uniform1i(n.uTexture,I.read.attach(0)),t.uniform1i(n.uBloom,(V??I.read).attach(1)),t.uniform1f(n.shading,e.shading),t.uniform1f(n.bloom,+(e.glow>0)),t.uniform1f(n.light,+!!e.light),D(null)},ye=()=>{t.bindFramebuffer(t.FRAMEBUFFER,null),t.viewport(0,0,t.drawingBufferWidth,t.drawingBufferHeight),t.clearColor(0,0,0,0),t.clear(t.COLOR_BUFFER_BIT)},K=new Map,be=[],xe=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,q={x:0,y:0,px:0,py:0,ready:!1,moved:!1,offset:Math.random()},J=se.current&&!xe?performance.now()+150:-1,Y=0,X=0,Z=performance.now(),Se=e=>{if(J<0)return;let t=(e-J)/1100;if(t<0)return;let n=Math.min(t,1),r=n*n*(3-2*n),i=.2+.6*r,a=.5+.12*Math.sin(r*Math.PI*2);q.ready?(q.x=i,q.y=a,q.moved=!0):(q.x=q.px=i,q.y=q.py=a,q.ready=!0),n>=1&&(J=-1),Z=e},Ce=()=>{let e=performance.now();J>=0&&(J=e+150),X=e,Z=e,K.forEach(e=>{e.px=e.x,e.py=e.y,e.moved=!1})},we=e=>{if(Y=0,S||C)return;if(!_){if(t.isContextLost())return;if(!re()){Ce(),Y=requestAnimationFrame(we);return}if(v){Fe();return}}let n=M.current,r=p((e-X)/1e3,0,1/60);X=e,fe(),Se(e),q.moved&&(q.moved=!1,me(q,r,e)),K.forEach(t=>{t.moved&&(t.moved=!1,me(t,r,e))}),be.splice(0).forEach(t=>he(t.x,t.y,e)),ge(r),ve();let i=(2.2*n.trail+.4)*1e3;J>=0||e-Z<i?Y=requestAnimationFrame(we):ye()},Te=()=>{Z=performance.now(),Y||S||C||(X=performance.now(),Y=requestAnimationFrame(we))},Ee=(t,n)=>{let r=e.getBoundingClientRect();if(!r.width||!r.height)return null;let i=(t-r.left)/r.width,a=1-(n-r.top)/r.height;return M.current.contained&&(i<0||i>1||a<0||a>1)?null:{x:i,y:a}},Q=(e,t,n)=>{let r=Ee(t,n),i=K.get(e);r?(i||(i={x:0,y:0,px:0,py:0,ready:!1,moved:!1,offset:Math.random()},K.set(e,i)),i.ready?(i.x=r.x,i.y=r.y,i.moved=!0,Te()):(i.x=i.px=r.x,i.y=i.py=r.y,i.ready=!0)):i&&(i.ready=!1)},De=(e,t)=>{if(!M.current.clickSplash)return;let n=Ee(e,t);n&&(be.push(n),Te())},Oe=e=>{e.pointerType!==`touch`&&Q(`p${e.pointerId}`,e.clientX,e.clientY)},ke=e=>{e.pointerType!==`touch`&&De(e.clientX,e.clientY)},Ae=e=>{Array.from(e.changedTouches).forEach(e=>{K.delete(`t${e.identifier}`),Q(`t${e.identifier}`,e.clientX,e.clientY),De(e.clientX,e.clientY)})},je=e=>{Array.from(e.changedTouches).forEach(e=>Q(`t${e.identifier}`,e.clientX,e.clientY))},$=e=>{Array.from(e.changedTouches).forEach(e=>K.delete(`t${e.identifier}`))},Me=()=>{K.forEach(e=>{e.ready=!1})},Ne=e=>{e.preventDefault(),C=!0,cancelAnimationFrame(Y),Y=0},Pe=()=>oe(e=>e+1);window.addEventListener(`pointermove`,Oe,{passive:!0}),window.addEventListener(`pointerdown`,ke,{passive:!0}),window.addEventListener(`touchstart`,Ae,{passive:!0}),window.addEventListener(`touchmove`,je,{passive:!0}),window.addEventListener(`touchend`,$,{passive:!0}),window.addEventListener(`touchcancel`,$,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,Me),e.addEventListener(`webglcontextlost`,Ne),e.addEventListener(`webglcontextrestored`,Pe);let Fe=()=>{S||(S=!0,cancelAnimationFrame(Y),window.removeEventListener(`pointermove`,Oe),window.removeEventListener(`pointerdown`,ke),window.removeEventListener(`touchstart`,Ae),window.removeEventListener(`touchmove`,je),window.removeEventListener(`touchend`,$),window.removeEventListener(`touchcancel`,$),document.documentElement.removeEventListener(`pointerleave`,Me),e.removeEventListener(`webglcontextlost`,Ne),e.removeEventListener(`webglcontextrestored`,Pe),T())};return _&&fe(),J>=0&&Te(),()=>{Fe(),ae.current=window.setTimeout(()=>{!e.isConnected&&!t.isContextLost()&&t.getExtension(`WEBGL_lose_context`)?.loseContext()},0)}},[A]),(0,i.jsx)(`div`,{ref:k,className:[l,D].filter(Boolean).join(` `),style:{zIndex:E,...O},"data-contained":w?``:void 0,"aria-hidden":`true`,children:(0,i.jsx)(`canvas`,{ref:ie,className:u})})}export{h as default};