import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`relative h-full w-full`,o=`pointer-events-none absolute inset-0 block h-full w-full`,s=`relative z-[1] flex h-full w-full items-center justify-center`,c=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,l=`#version 300 es
precision highp float;
uniform vec2 uResolution;
uniform float uDpr;
uniform int uShape;
uniform float uSides;
uniform vec2 uHalf;
uniform float uRadius;
uniform float uRound;
uniform sampler2D uFieldTexture;
uniform vec2 uField;
uniform float uThickness;
uniform float uFill;
uniform float uEchoes;
uniform float uSpacing;
uniform float uAngle;
out vec4 outColor;

const float PI = 3.14159265;

float sdRoundBox(vec2 p, vec2 b, float r) {
  vec2 q = abs(p) - b + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float sdPolygon(vec2 p, float r, float n) {
  float an = PI / n;
  vec2 acs = vec2(cos(an), sin(an));
  float bn = mod(atan(p.x, p.y), 2.0 * an) - an;
  p = length(p) * vec2(cos(bn), abs(sin(bn)));
  p -= r * acs;
  p.y += clamp(-p.y, 0.0, r * acs.y);
  return length(p) * sign(p.x);
}

float sdStar(vec2 p, float r, float n, float m) {
  float an = PI / n;
  float en = PI / m;
  vec2 acs = vec2(cos(an), sin(an));
  vec2 ecs = vec2(cos(en), sin(en));
  float bn = mod(atan(p.x, p.y), 2.0 * an) - an;
  p = length(p) * vec2(cos(bn), abs(sin(bn)));
  p -= r * acs;
  p += ecs * clamp(-dot(p, ecs), 0.0, r * acs.y / ecs.y);
  return length(p) * sign(p.x);
}

float shapeDistance(vec2 p) {
  if (uShape < 0) return 1e5;
  float c = cos(uAngle);
  float s = sin(uAngle);
  p = mat2(c, -s, s, c) * p;
  if (uShape == 0) return sdRoundBox(p, uHalf, uRound);
  if (uShape == 1) return length(p) - uRadius;
  if (uShape == 2) return sdPolygon(p, uRadius - uRound, uSides) - uRound;
  if (uShape == 3) return sdStar(p, uRadius - uRound, uSides, mix(2.0, uSides, 0.42)) - uRound;
  vec2 uv = p / (2.0 * uField.x) + 0.5;
  vec2 inside = clamp(uv, 0.0, 1.0);
  float d = texture(uFieldTexture, vec2(inside.x, 1.0 - inside.y)).r * uField.y;
  return d + length((uv - inside) * 2.0 * uField.x);
}

void main() {
  vec2 p = gl_FragCoord.xy / uDpr - 0.5 * uResolution;
  float d = shapeDistance(p);
  float aa = 1.0 / uDpr;
  float hw = 0.5 * uThickness;
  float cover = uFill > 0.5 ? clamp(0.5 - d / aa, 0.0, 1.0) : 0.0;
  for (int i = 0; i < 24; i++) {
    if (float(i) >= uEchoes) break;
    if (uFill > 0.5 && i == 0) continue;
    float x = uFill > 0.5 ? d - float(i) * uSpacing : d + float(i) * uSpacing;
    cover = max(cover, clamp((hw - abs(x)) / aa + 0.5, 0.0, 1.0));
  }
  outColor = vec4(cover, 0.0, 0.0, 1.0);
}`,u=`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform float uLod;
uniform vec2 uStep;
uniform vec2 uScale;
out vec4 outColor;

void main() {
  vec2 size = vec2(textureSize(uSource, int(uLod)));
  vec2 center = gl_FragCoord.xy * uScale;
  float sum = textureLod(uSource, center / size, uLod).r * 6.0;
  sum += textureLod(uSource, (center - uStep) / size, uLod).r * 4.0;
  sum += textureLod(uSource, (center + uStep) / size, uLod).r * 4.0;
  sum += textureLod(uSource, (center - 2.0 * uStep) / size, uLod).r;
  sum += textureLod(uSource, (center + 2.0 * uStep) / size, uLod).r;
  outColor = vec4(sum / 16.0, 0.0, 0.0, 1.0);
}`,d=`#version 300 es
precision highp float;
uniform sampler2D uPyramid;
uniform float uMaxLod;
uniform vec2 uResolution;
uniform float uDpr;
uniform float uThickness;
uniform float uFill;
uniform float uEchoes;
uniform float uSpacing;
uniform vec3 uColor;
uniform float uBackdrop;
uniform float uBlur;
uniform vec3 uLens;
uniform vec2 uLensShape;
uniform float uFocus;
uniform float uChroma;
out vec4 outColor;

float bspline(vec2 uv, float lod) {
  vec2 size = vec2(textureSize(uPyramid, int(lod)));
  vec2 st = uv * size - 0.5;
  vec2 i = floor(st);
  vec2 f = st - i;
  vec2 f2 = f * f;
  vec2 f3 = f2 * f;
  vec2 w0 = (1.0 - 3.0 * f + 3.0 * f2 - f3) / 6.0;
  vec2 w1 = (4.0 - 6.0 * f2 + 3.0 * f3) / 6.0;
  vec2 w2 = (1.0 + 3.0 * f + 3.0 * f2 - 3.0 * f3) / 6.0;
  vec2 w3 = f3 / 6.0;
  vec2 g0 = w0 + w1;
  vec2 g1 = w2 + w3;
  vec2 p0 = (i - 0.5 + w1 / g0) / size;
  vec2 p1 = (i + 1.5 + w3 / g1) / size;
  float a = textureLod(uPyramid, p0, lod).r;
  float b = textureLod(uPyramid, vec2(p1.x, p0.y), lod).r;
  float c = textureLod(uPyramid, vec2(p0.x, p1.y), lod).r;
  float d = textureLod(uPyramid, p1, lod).r;
  return g0.y * (g0.x * a + g1.x * b) + g1.y * (g0.x * c + g1.x * d);
}

float blurred(vec2 uv, float sigma) {
  if (sigma <= 0.6) return textureLod(uPyramid, uv, 0.0).r;
  float lod = sigma < 1.7 ? (sigma - 0.6) / 1.1 : log2(sigma / 0.866);
  lod = clamp(lod, 0.0, uMaxLod);
  float base = floor(lod);
  float t = lod - base;
  float a = base < 0.5 ? textureLod(uPyramid, uv, 0.0).r : bspline(uv, base);
  if (t < 0.001) return a;
  return mix(a, bspline(uv, min(base + 1.0, uMaxLod)), t);
}

void main() {
  vec2 texel = 1.0 / vec2(textureSize(uPyramid, 0));
  vec2 uv = gl_FragCoord.xy * texel;
  vec2 p = gl_FragCoord.xy / uDpr - 0.5 * uResolution;
  vec2 toLens = p - uLens.xy;
  float lensDistance = length(toLens);
  float lens = uLens.z * (1.0 - smoothstep(uLensShape.x * (1.0 - uLensShape.y), uLensShape.x, lensDistance));
  float amount = mix(lens, 1.0 - lens, uFocus);
  float sigma = uBlur * amount * uDpr;
  vec2 dir = lensDistance > 0.001 ? toLens / lensDistance : vec2(0.0);
  vec2 split = dir * uChroma * 0.3 * sigma * texel;
  vec3 cover = vec3(
    blurred(uv - split, sigma * (1.0 + uChroma * 0.25)),
    blurred(uv, sigma),
    blurred(uv + split, sigma * (1.0 - uChroma * 0.2))
  );
  if (uFill < 0.5) {
    float spread = sigma / uDpr;
    float reach = uEchoes > 1.5 ? min(spread, uSpacing) : spread;
    cover *= 1.0 + 0.6 * max(reach - 0.5, 0.0) / max(uThickness, 0.5);
  }
  cover = mix(cover, 0.85 + 0.15 * (1.0 - exp((0.85 - cover) / 0.15)), step(0.85, cover));
  float grain = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
  cover = clamp(cover + grain / 255.0, 0.0, 1.0);
  float alpha = max(max(cover.r, cover.g), cover.b);
  outColor = vec4(uColor * cover + (alpha - cover) * uBackdrop, alpha);
}`,f=[`rect`,`circle`,`polygon`,`star`],p=512,m=1e20,h=(e,t,n)=>Math.min(n,Math.max(t,e)),g=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},_=(e,t,n)=>{let r=g(e,e.FRAGMENT_SHADER,n),i=e.createProgram();return!r||!i?null:(e.attachShader(i,t),e.attachShader(i,r),e.bindAttribLocation(i,0,`aPosition`),e.linkProgram(i),e.deleteShader(r),e.getProgramParameter(i,e.LINK_STATUS)?i:(e.deleteProgram(i),null))},v=(e,t,n)=>{let r={};for(let i of n)r[i]=e.getUniformLocation(t,i);return r},y=(e,t,n,r,i,a,o)=>{for(let a=0;a<r;a++)i[a]=e[t+a*n];let s=0;a[0]=0,o[0]=-1e20,o[1]=m;for(let e=1;e<r;e++){let t=(i[e]+e*e-(i[a[s]]+a[s]*a[s]))/(2*(e-a[s]));for(;t<=o[s];)s--,t=(i[e]+e*e-(i[a[s]]+a[s]*a[s]))/(2*(e-a[s]));s++,a[s]=e,o[s]=t,o[s+1]=m}s=0;for(let c=0;c<r;c++){for(;o[s+1]<c;)s++;let r=c-a[s];e[t+c*n]=r*r+i[a[s]]}},b=(e,t)=>{let n=new Float64Array(t),r=new Int32Array(t),i=new Float64Array(t+1);for(let a=0;a<t;a++)y(e,a,t,t,n,r,i);for(let a=0;a<t;a++)y(e,a*t,1,t,n,r,i)},x=e=>{let t=document.createElement(`canvas`);t.width=p,t.height=p;let n=t.getContext(`2d`,{willReadFrequently:!0});if(!n)return null;let r=e.naturalWidth||p,i=e.naturalHeight||p,a=p/1.35/Math.max(r,i);n.drawImage(e,(p-r*a)/2,(p-i*a)/2,r*a,i*a);let o=n.getImageData(0,0,p,p).data,s=new Float64Array(p*p),c=new Float64Array(p*p);for(let e=0;e<p*p;e++){let t=o[e*4+3]/255,n=.5-t;s[e]=t>=.999?0:t<=.001?m:n>0?n*n:0,c[e]=t>=.999?m:t<=.001?0:n<0?n*n:0}b(s,p),b(c,p);let l=new Float32Array(p*p);for(let e=0;e<p*p;e++)l[e]=Math.sqrt(s[e])-Math.sqrt(c[e]);return l},S=({shape:e=`rect`,src:t,sides:n=6,size:m=.8,roundness:y=.2,thickness:b=2,fill:S=!1,echoes:C=1,spacing:w=12,color:T=`#ffffff`,blur:E=16,lensSize:D=.3,lensSoftness:O=.7,focus:k=!1,chroma:A=.3,rotation:j=0,spin:M=0,idle:N=!0,children:P,className:F=``,style:I})=>{let L=(0,r.useRef)(null),R=(0,r.useRef)(null),z=(0,r.useRef)(null),B={shape:Math.max(0,f.indexOf(e)),src:t||``,sides:h(Math.round(n),3,12),size:h(m,.05,1),roundness:h(y,0,1),thickness:h(b,.5,40),fill:S,echoes:h(Math.round(C),1,24),spacing:Math.max(1,w),color:T,blur:Math.max(0,E),lensSize:h(D,.02,2),lensSoftness:h(O,0,1),focus:k,chroma:h(A,0,1),rotation:j,spin:M,idle:N},V=(0,r.useRef)(B);return V.current=B,(0,r.useEffect)(()=>{let e=L.current,t=R.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1});if(!e||!t||!n)return;let r=g(n,n.VERTEX_SHADER,c);if(!r)return;let i=_(n,r,l),a=_(n,r,u),o=_(n,r,d);if(!i||!a||!o)return;let s=v(n,i,[`uResolution`,`uDpr`,`uShape`,`uSides`,`uHalf`,`uRadius`,`uRound`,`uFieldTexture`,`uField`,`uThickness`,`uFill`,`uEchoes`,`uSpacing`,`uAngle`]),f=v(n,a,[`uSource`,`uLod`,`uStep`,`uScale`]),m=v(n,o,[`uPyramid`,`uMaxLod`,`uResolution`,`uDpr`,`uThickness`,`uFill`,`uEchoes`,`uSpacing`,`uColor`,`uBackdrop`,`uBlur`,`uLens`,`uLensShape`,`uFocus`,`uChroma`]),h=n.createVertexArray();n.bindVertexArray(h);let y=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,y),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let b=n.getExtension(`EXT_color_buffer_float`)?n.R16F:n.R8,S=n.createFramebuffer(),C=n.createTexture();n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,C),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.texImage2D(n.TEXTURE_2D,0,n.R16F,1,1,0,n.RED,n.FLOAT,new Float32Array([1e4]));let w=document.createElement(`canvas`);w.width=1,w.height=1;let T=w.getContext(`2d`,{willReadFrequently:!0}),E=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,D={x:0,y:0,active:!1},O={x:0,y:0,power:0,placed:!1},k={texture:null,temps:[],sizes:[],levels:0,key:``},A={width:1,height:1,dpr:1,time:0,angle:0,color:[1,1,1],backdrop:0,colorKey:``,image:`none`,request:0},j=0,M=0,N=!0,P=!0,F=()=>{k.texture&&n.deleteTexture(k.texture),k.temps.forEach(e=>n.deleteTexture(e));let e=t.width,r=t.height;k.levels=Math.min(10,Math.floor(Math.log2(Math.max(e,r)))+1),k.sizes=[];for(let t=0;t<k.levels;t++)k.sizes.push([Math.max(1,e>>t),Math.max(1,r>>t)]);let i=()=>{n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE)};k.texture=n.createTexture(),n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,k.texture),n.texStorage2D(n.TEXTURE_2D,k.levels,b,e,r),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR_MIPMAP_NEAREST),i(),k.temps=[null];for(let e=1;e<k.levels;e++){let t=n.createTexture();n.bindTexture(n.TEXTURE_2D,t),n.texStorage2D(n.TEXTURE_2D,1,b,k.sizes[e][0],k.sizes[e-1][1]),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),i(),k.temps.push(t)}k.key=``},I=e=>{if(e===A.colorKey)return;A.colorKey=e,t.style.color=e;let n=getComputedStyle(t).color;if(t.style.color=``,!T)return;T.clearRect(0,0,1,1),T.fillStyle=n,T.fillRect(0,0,1,1);let[r,i,a]=T.getImageData(0,0,1,1).data;A.color=[r/255,i/255,a/255],A.backdrop=+(.2126*A.color[0]+.7152*A.color[1]+.0722*A.color[2]<.5)},B=e=>{let t=V.current,n=Math.min(A.width,A.height)/2,r=(1-t.size)*n,i=t.shape===0&&!t.src?A.width/2-r:t.size*n,a=t.shape===0&&!t.src?A.height/2-r:t.size*n;return[i*(.75*Math.sin(e*.37)+.2*Math.sin(e*1.13+1.7)),a*(.7*Math.sin(e*.53+.9)+.2*Math.cos(e*.91+.4))]},H=e=>{let{width:r,height:o}=A,c=Math.min(r,o)/2,l=(1-e.size)*c,u=Math.max(1,r/2-l),d=Math.max(1,o/2-l),m=e.size*c,h=m*1.35,g=e.shape;e.src&&(g=A.image===`ready`?4:A.image===`failed`?e.shape:-1);let _=g===0?e.roundness*Math.min(u,d):e.roundness*m*(g===3?.12:.3),v=(e.rotation+A.angle)*Math.PI/180,y=[t.width,t.height,g,e.sides,u,d,m,_,e.thickness,e.fill,e.echoes,e.spacing,v.toFixed(5)].join(`|`);if(y!==k.key){k.key=y,n.bindFramebuffer(n.FRAMEBUFFER,S),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,k.texture,0),n.viewport(0,0,k.sizes[0][0],k.sizes[0][1]),n.useProgram(i),n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,C),n.uniform1i(s.uFieldTexture,0),n.uniform2f(s.uResolution,r,o),n.uniform1f(s.uDpr,A.dpr),n.uniform1i(s.uShape,g),n.uniform1f(s.uSides,e.sides),n.uniform2f(s.uHalf,u,d),n.uniform1f(s.uRadius,m),n.uniform1f(s.uRound,_),n.uniform2f(s.uField,h,2*h/p),n.uniform1f(s.uThickness,e.thickness),n.uniform1f(s.uFill,+!!e.fill),n.uniform1f(s.uEchoes,e.echoes),n.uniform1f(s.uSpacing,e.spacing),n.uniform1f(s.uAngle,v),n.drawArrays(n.TRIANGLES,0,3),n.useProgram(a),n.uniform1i(f.uSource,0);for(let e=1;e<k.levels;e++)n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,k.temps[e],0),n.viewport(0,0,k.sizes[e][0],k.sizes[e-1][1]),n.bindTexture(n.TEXTURE_2D,k.texture),n.uniform1f(f.uLod,e-1),n.uniform2f(f.uStep,1,0),n.uniform2f(f.uScale,2,1),n.drawArrays(n.TRIANGLES,0,3),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,k.texture,e),n.viewport(0,0,k.sizes[e][0],k.sizes[e][1]),n.bindTexture(n.TEXTURE_2D,k.temps[e]),n.uniform1f(f.uLod,0),n.uniform2f(f.uStep,0,1),n.uniform2f(f.uScale,1,2),n.drawArrays(n.TRIANGLES,0,3);n.bindFramebuffer(n.FRAMEBUFFER,null)}},U=()=>{let e=V.current;if(!k.texture)return;I(e.color),n.bindVertexArray(h),n.disable(n.BLEND),H(e);let{width:r,height:i}=A;n.viewport(0,0,t.width,t.height),n.useProgram(o),n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,k.texture),n.uniform1i(m.uPyramid,0),n.uniform1f(m.uMaxLod,k.levels-1),n.uniform2f(m.uResolution,r,i),n.uniform1f(m.uDpr,A.dpr),n.uniform1f(m.uThickness,e.thickness),n.uniform1f(m.uFill,+!!e.fill),n.uniform1f(m.uEchoes,e.echoes),n.uniform1f(m.uSpacing,e.spacing),n.uniform3f(m.uColor,A.color[0],A.color[1],A.color[2]),n.uniform1f(m.uBackdrop,A.backdrop),n.uniform1f(m.uBlur,e.blur),n.uniform3f(m.uLens,O.x,O.y,O.power),n.uniform2f(m.uLensShape,e.lensSize*Math.min(r,i),e.lensSoftness),n.uniform1f(m.uFocus,+!!e.focus),n.uniform1f(m.uChroma,e.chroma),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.drawArrays(n.TRIANGLES,0,3)},W=e=>{if(j=0,!P||!N)return;let t=V.current,n=M?Math.min(.05,(e-M)/1e3):1/60;M=e,A.time+=n,E||(A.angle=(A.angle+t.spin*n)%360);let r=!D.active&&t.idle&&!E,i=O.x,a=O.y,o=0;D.active?(i=D.x,a=D.y,o=1):r&&([i,a]=B(A.time),o=.85),O.placed||(O.x=i,O.y=a,O.placed=!0);let s=1-Math.exp(-n*(D.active?10:3));O.x+=(i-O.x)*s,O.y+=(a-O.y)*s,O.power+=(o-O.power)*(1-Math.exp(-n*4)),U(),!(Math.abs(i-O.x)<.1&&Math.abs(a-O.y)<.1&&Math.abs(o-O.power)<.002)||r||t.spin&&!E?j=requestAnimationFrame(W):M=0},G=()=>{!j&&P&&N&&(j=requestAnimationFrame(W))},K=e=>{let t=++A.request;if(A.image=e?`loading`:`none`,G(),!e)return;let r=new Image;r.crossOrigin=`anonymous`,r.onload=()=>{if(!P||t!==A.request)return;let e=null;try{e=x(r)}catch{e=null}e?(n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,C),n.texImage2D(n.TEXTURE_2D,0,n.R16F,p,p,0,n.RED,n.FLOAT,e),A.image=`ready`,G()):(A.image=`failed`,G())},r.onerror=()=>{P&&t===A.request&&(A.image=`failed`,G())},r.src=e},q=t=>{let n=e.getBoundingClientRect(),r=V.current.lensSize*Math.min(n.width,n.height),i=t.clientX-n.left,a=t.clientY-n.top;D.active=i>-r&&a>-r&&i<n.width+r&&a<n.height+r,D.x=i-n.width/2,D.y=n.height/2-a,G()},J=()=>{D.active=!1,G()},Y=()=>{A.dpr=Math.min(window.devicePixelRatio||1,2),A.width=Math.max(1,e.clientWidth),A.height=Math.max(1,e.clientHeight),t.width=Math.round(A.width*A.dpr),t.height=Math.round(A.height*A.dpr),F(),U(),G()};z.current={load:K,wake:G};let X=new ResizeObserver(Y);X.observe(e);let Z=new IntersectionObserver(e=>{N=e.some(e=>e.isIntersecting),N&&(M=0,G())});return Z.observe(e),window.addEventListener(`pointermove`,q,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,J),Y(),()=>{P=!1,cancelAnimationFrame(j),z.current=null,X.disconnect(),Z.disconnect(),window.removeEventListener(`pointermove`,q),document.documentElement.removeEventListener(`pointerleave`,J),k.texture&&n.deleteTexture(k.texture),k.temps.forEach(e=>n.deleteTexture(e)),n.deleteTexture(C),n.deleteFramebuffer(S),n.deleteBuffer(y),n.deleteVertexArray(h),n.deleteProgram(i),n.deleteProgram(a),n.deleteProgram(o),n.deleteShader(r)}},[]),(0,r.useEffect)(()=>{z.current?.load(t||``)},[t]),(0,r.useEffect)(()=>{z.current?.wake()}),(0,i.jsxs)(`div`,{ref:L,className:`${a}${F?` ${F}`:``}`,style:I,children:[(0,i.jsx)(`canvas`,{ref:R,className:o,"aria-hidden":`true`}),P&&(0,i.jsx)(`div`,{className:s,children:P})]})};export{S as default};