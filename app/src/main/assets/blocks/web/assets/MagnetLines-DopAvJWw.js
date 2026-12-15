import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`#version 300 es
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec2 aCenter;
layout(location = 2) in vec4 aState;
uniform mat3 uView;
uniform vec2 uCanvas;
uniform vec2 uOffset;
uniform vec2 uLine;
uniform float uStretch;
uniform float uHead;
uniform float uPad;
uniform float uFar;
out vec2 vLocal;
out vec2 vHalf;
out float vEmphasis;
out float vFlash;
out float vAngle;
out float vShown;
void main() {
  float angle = aState.x;
  float emphasis = aState.y;
  float halfLength = uLine.x * (1.0 + uStretch * emphasis);
  float halfWidth = uLine.y;
  vec2 extent = vec2(halfLength + uPad, max(halfWidth, uHead * halfLength) + uPad);
  vec2 local = aCorner * extent;
  vec2 axis = vec2(cos(angle), sin(angle));
  vec2 point = aCenter + axis * local.x + vec2(-axis.y, axis.x) * local.y;
  vec3 screen = uView * vec3(point, 1.0);
  vec2 scale = vec2(2.0 / uCanvas.x, -2.0 / uCanvas.y);
  vec2 shift = vec2(-1.0 + 2.0 * uOffset.x / uCanvas.x, 1.0 - 2.0 * uOffset.y / uCanvas.y);
  gl_Position = vec4(screen.xy * scale + shift * screen.z, 0.0, screen.z);
  float depth = (uView * vec3(aCenter, 1.0)).z;
  vLocal = local;
  vHalf = vec2(halfLength, halfWidth);
  vEmphasis = emphasis;
  vFlash = aState.z;
  vAngle = angle;
  vShown = aState.w * (1.0 - smoothstep(uFar * 0.45, uFar, depth));
}`,o=`#version 300 es
precision highp float;
in vec2 vLocal;
in vec2 vHalf;
in float vEmphasis;
in float vFlash;
in float vAngle;
in float vShown;
out vec4 fragColor;
uniform vec3 uColor;
uniform vec3 uAccent;
uniform float uAccentMix;
uniform float uOpacity;
uniform float uFade;
uniform int uShape;
uniform float uHead;
uniform float uRainbow;
uniform float uTone;
uniform float uPeriod;
uniform vec2 uCanvas;
uniform vec2 uOffset;
uniform vec2 uPixels;
uniform vec2 uEdge;

float ndot(vec2 a, vec2 b) {
  return a.x * b.x - a.y * b.y;
}

float rhombus(vec2 p, vec2 b) {
  p = abs(p);
  float h = clamp(ndot(b - 2.0 * p, b) / dot(b, b), -1.0, 1.0);
  float d = length(p - 0.5 * b * vec2(1.0 - h, 1.0 + h));
  return d * sign(p.x * b.y + p.y * b.x - b.x * b.y);
}

float triangle(vec2 p, vec2 q) {
  p.x = abs(p.x);
  vec2 a = p - q * clamp(dot(p, q) / dot(q, q), 0.0, 1.0);
  vec2 b = p - q * vec2(clamp(p.x / q.x, 0.0, 1.0), 1.0);
  float s = -sign(q.y);
  vec2 d = min(vec2(dot(a, a), s * (p.x * q.y - p.y * q.x)), vec2(dot(b, b), s * (p.y - q.y)));
  return -sqrt(d.x) * sign(d.y);
}

float capsule(vec2 p, float from, float to, float radius) {
  float x = clamp(p.x, from, to);
  return length(vec2(p.x - x, p.y)) - radius;
}

float feather(float distance, float zone) {
  if (zone <= 0.0) return 1.0;
  float t = clamp(distance / zone, 0.0, 1.0);
  return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
}

vec3 spectrum(float hue, float tone) {
  vec3 k = clamp(abs(fract(hue + vec3(0.0, 2.0, 1.0) / 3.0) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
  k = k * k * (3.0 - 2.0 * k);
  float chroma = (1.0 - abs(2.0 * tone - 1.0)) * 0.92;
  return tone + chroma * (k - 0.5);
}

void main() {
  vec2 p = vLocal;
  float aa = max(length(fwidth(p)) * 0.7071, 0.0001);
  float halfWidth = max(vHalf.y, aa * 0.5);
  float thin = vHalf.y / halfWidth;
  float halfLength = max(vHalf.x, halfWidth);
  float d;
  if (uShape == 1) {
    float head = min(halfLength * 0.9, max(halfWidth * 4.5, halfLength * 0.55));
    float wing = max(uHead * halfLength, halfWidth * 2.2);
    float shaft = capsule(p, -halfLength + halfWidth, halfLength - head * 0.6, halfWidth);
    float tip = triangle(vec2(p.y, halfLength - p.x), vec2(wing, head));
    d = min(shaft, tip);
  } else if (uShape == 2) {
    d = rhombus(p, vec2(halfLength, max(uHead * halfLength, halfWidth)));
  } else {
    d = capsule(p, -halfLength + halfWidth, halfLength - halfWidth, halfWidth);
  }
  float coverage = clamp(0.5 - d / aa, 0.0, 1.0) * thin;
  if (coverage <= 0.0) discard;

  float emphasis = clamp(vEmphasis + vFlash, 0.0, 1.0);
  vec3 color = mix(uColor, uAccent, uAccentMix * emphasis);
  if (uShape == 2) {
    float north = smoothstep(-aa, aa, p.x);
    color = mix(uColor, uAccent, north);
  }
  if (uRainbow > 0.5) {
    float hue = fract(vAngle / uPeriod);
    vec3 tint = spectrum(hue, uTone);
    color = uShape == 2 ? mix(tint, uColor, 1.0 - smoothstep(-aa, aa, p.x)) : tint;
  }
  float alpha = uOpacity * mix(1.0 - uFade, 1.0, clamp(vEmphasis, 0.0, 1.0));
  alpha = clamp(alpha + vFlash * 0.6, 0.0, 1.0) * coverage * vShown;
  vec2 point = vec2(gl_FragCoord.x, uPixels.y - gl_FragCoord.y) * (uCanvas / uPixels) - uOffset;
  vec2 inside = min(point, uCanvas - 2.0 * uOffset - point);
  alpha *= feather(inside.x, uEdge.x) * feather(inside.y, uEdge.y);
  fragColor = vec4(color * alpha, alpha);
}`,s=[`orbit`,`attract`,`spiral`,`dipole`],c={line:0,arrow:1,needle:2},l=Math.PI*2,u=520,d=.34,f=700,p=1.1,m=.65,h=4,g=3e4,_=(e,t,n)=>Math.min(n,Math.max(t,e)),v=e=>e*e*e*(e*(e*6-15)+10),y=(e,t)=>{let n=t/2;return((e+n)%t+t)%t-n},b=(e,t)=>{let n=Math.imul(e+40503,0x85ebca77)^Math.imul(t+9973,0xc2b2ae3d);return n=Math.imul(n^n>>>15,668265263),n=Math.imul(n^n>>>13,374761393),((n^n>>>16)>>>0)/4294967296*2-1},x=e=>{let t=String(e||``).trim(),n=/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(t);if(n){let e=n[1].length===3?n[1].replace(/./g,e=>e+e):n[1];return[0,2,4].map(t=>parseInt(e.slice(t,t+2),16)/255)}let r=/^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)/i.exec(t);if(r)return[r[1],r[2],r[3]].map(e=>_(parseFloat(e)/255,0,1));if(typeof document<`u`){let e=document.createElement(`canvas`).getContext(`2d`);if(e){e.fillStyle=`#000000`,e.fillStyle=t;let n=String(e.fillStyle);if(n!==`#000000`||/^(#0{3}|#0{6}|black)$/i.test(t))return x(n)}}return[.94,.94,.94]},S=e=>(Math.max(...e)+Math.min(...e))/2,C=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},w=e=>{let t=C(e,e.VERTEX_SHADER,a),n=C(e,e.FRAGMENT_SHADER,o),r=t&&n?e.createProgram():null;return!t||!n||!r?(t&&e.deleteShader(t),n&&e.deleteShader(n),null):(e.attachShader(r,t),e.attachShader(r,n),e.linkProgram(r),{program:r,vertex:t,fragment:n})},T=(e,{program:t,vertex:n,fragment:r})=>{let i=e.getProgramParameter(t,e.LINK_STATUS);if(!i){let i=!0;for(let t of[n,r])e.getShaderParameter(t,e.COMPILE_STATUS)||(console.error(e.getShaderInfoLog(t)),i=!1);i&&console.error(e.getProgramInfoLog(t))}if(e.deleteShader(n),e.deleteShader(r),!i)return e.deleteProgram(t),null;let a={},o=e.getProgramParameter(t,e.ACTIVE_UNIFORMS);for(let n=0;n<o;n++){let r=e.getActiveUniform(t,n);r&&(a[r.name]=e.getUniformLocation(t,r.name))}return{program:t,uniforms:a}},E=(e,t,n)=>{t&&e.getProgramParameter(n.program,t.COMPLETION_STATUS_KHR)===!1?requestAnimationFrame(()=>E(e,t,n)):(e.deleteShader(n.vertex),e.deleteShader(n.fragment),e.deleteProgram(n.program))},D=(e,t)=>{let n=[];for(let r=0;r<3;r++)for(let i=0;i<3;i++)n.push(e[r*3]*t[i]+e[r*3+1]*t[i+3]+e[r*3+2]*t[i+6]);return n},O=e=>{let[t,n,r,i,a,o,s,c,l]=e,u=a*l-o*c,d=o*s-i*l,f=i*c-a*s,p=t*u+n*d+r*f;return[u,r*c-n*l,n*o-r*a,d,t*l-r*s,r*i-t*o,f,n*s-t*c,t*a-n*i].map(e=>e/p)},k=(e,t,n)=>{let r=e[6]*t+e[7]*n+e[8];return[(e[0]*t+e[1]*n+e[2])/r,(e[3]*t+e[4]*n+e[5])/r,r]},A=(e,t,n,r,i)=>{let a=e*Math.PI/180,o=t*Math.PI/180,s=Math.max(n,r)*1.25,c=[Math.cos(o),0,0,Math.sin(a)*Math.sin(o),Math.cos(a),0,Math.sin(o)*Math.cos(a)/s,-Math.sin(a)/s,1];if(i){let e=D([1,0,n/2,0,1,r/2,0,0,1],c);return{forward:e,inverse:O(e),minScale:1,maxScale:1}}let l=[[-n/2,-r/2],[n/2,-r/2],[n/2,r/2],[-n/2,r/2]].map(([e,t])=>k(c,e,t)),u=l.map(e=>e[0]),d=l.map(e=>e[1]),f=Math.max(...u)-Math.min(...u),p=Math.max(...d)-Math.min(...d),m=Math.min(1,n/Math.max(1,f),r/Math.max(1,p)),h=(Math.max(...u)+Math.min(...u))/2,g=(Math.max(...d)+Math.min(...d))/2,_=D([m,0,n/2-h*m,0,m,r/2-g*m,0,0,1],c),v=l.map(e=>m/Math.abs(e[2]));return{forward:_,inverse:O(_),minScale:Math.min(...v),maxScale:Math.max(...v)}},ee=(e,t,n,r,i)=>{let a=e.inverse,o=Math.max(r,i)*2,s=[[-o,-o],[t+o,-o],[t+o,n+o],[-o,n+o]],c=([e,t])=>a[6]*e+a[7]*t+a[8]-1/h,l=[];if(s.forEach((e,t)=>{let n=s[(t+1)%s.length],r=c(e),i=c(n);if(r>=0&&l.push(e),r>=0!=i>=0){let t=r/(r-i);l.push([e[0]+(n[0]-e[0])*t,e[1]+(n[1]-e[1])*t])}}),l.length<3)return null;let u=1/0,d=1/0,f=-1/0,p=-1/0;for(let[e,t]of l){let n=k(a,e,t);u=Math.min(u,n[0]),d=Math.min(d,n[1]),f=Math.max(f,n[0]),p=Math.max(p,n[1])}return{fromColumn:Math.floor((u+t/2)/r-.5)-1,toColumn:Math.ceil((f+t/2)/r-.5)+1,fromRow:Math.floor((d+n/2)/i-.5)-1,toRow:Math.ceil((p+n/2)/i-.5)+1}},te=e=>{let t=e.length,n=1/0,r=-1/0;for(let i=0;i<t;i++)n=Math.min(n,e[i]),r=Math.max(r,e[i]);let i=r>n?(t-1)/(r-n):0,a=new Uint32Array(t+1);for(let r=0;r<t;r++)a[Math.floor((e[r]-n)*i)+1]+=1;for(let e=0;e<t;e++)a[e+1]+=a[e];let o=new Uint32Array(t);for(let r=0;r<t;r++)o[a[Math.floor((e[r]-n)*i)]++]=r;for(let n=1;n<t;n++){let t=o[n],r=e[t],i=n-1;for(;i>=0&&e[o[i]]>r;)o[i+1]=o[i],--i;o[i+1]=t}return o},j=({spacing:e=30,rows:t,columns:n,containerSize:a,lineColor:o=`#efefef`,accentColor:C,lineWidth:D=2,lineHeight:O=18,baseAngle:j=-10,mode:M=`orbit`,shape:N=`line`,rainbow:P=!1,radius:F=200,fade:I=.65,edgeFade:ne=0,stretch:re=.4,reach:ie=0,scatter:L=0,inertia:R=.35,bounce:z=.3,ripple:B=.3,clickPulse:ae=!0,intro:V=!0,idle:H=!1,tiltX:U=0,tiltY:W=0,maxDevicePixelRatio:G=2,className:K=``,style:q})=>{let oe=(0,r.useRef)(null),se=(0,r.useRef)(null),ce=(0,r.useRef)(null),J=(0,r.useRef)(null),[Y,le]=(0,r.useState)(0),X=typeof a==`number`?`${a}px`:a,Z=!!X,Q=x(o),ue=C?x(C):null,de={square:Z,spacing:Math.max(4,Number(e)||30),rows:t?_(Math.round(t),1,400):0,columns:n?_(Math.round(n),1,400):0,lineWidth:D,lineHeight:O,baseAngle:j*Math.PI/180,mode:s.includes(M)?M:`orbit`,shape:c[N]===void 0?`line`:N,color:Q,accent:ue??(N===`needle`?x(`#f43f5e`):Q),accentMix:+!!ue,rainbow:P,tone:_(S(Q),.42,.66),radius:Math.max(1,F),fade:_(I,0,1),edgeFade:_(ne,0,1),stretch:_(re,0,2),reach:Math.max(0,ie),scatter:_(L,0,1),inertia:_(R,0,1),bounce:_(z,0,1),ripple:_(B,0,1),clickPulse:ae,intro:V,idle:H,tiltX:_(U,-70,70),tiltY:_(W,-70,70),maxRatio:_(G,.5,3)},fe=(0,r.useRef)(de);return fe.current=de,(0,r.useEffect)(()=>{J.current?.()}),(0,r.useEffect)(()=>{let e=oe.current,t=se.current,n=ce.current;if(!e||!t||!n)return;let r=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`default`}),i=r?r.getExtension(`KHR_parallel_shader_compile`):null,a=r?w(r):null,o=r&&a&&!i?T(r,a):null;if(!r||!a||!i&&!o)return;let s=window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,x=r.createVertexArray();r.bindVertexArray(x);let S=r.createBuffer();r.bindBuffer(r.ARRAY_BUFFER,S),r.bufferData(r.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),r.STATIC_DRAW),r.enableVertexAttribArray(0),r.vertexAttribPointer(0,2,r.FLOAT,!1,0,0);let C=r.createBuffer();r.bindBuffer(r.ARRAY_BUFFER,C),r.enableVertexAttribArray(1),r.vertexAttribPointer(1,2,r.FLOAT,!1,0,0),r.vertexAttribDivisor(1,1);let D=r.createBuffer();r.bindBuffer(r.ARRAY_BUFFER,D),r.enableVertexAttribArray(2),r.vertexAttribPointer(2,4,r.FLOAT,!1,0,0),r.vertexAttribDivisor(2,1),r.enable(r.BLEND),r.blendFunc(r.ONE,r.ONE_MINUS_SRC_ALPHA);let O={width:1,height:1,pad:0,ratio:1,view:null,length:20,thickness:2,fill:!0,edgePad:1,minScale:1,maxScale:1,introSpeed:f,bounds:[0,0,0,0],span:[0,0,0,0],key:``},j={x:0,y:0,vx:0,vy:0,time:0,seen:!1,inside:!1,away:0},M={x:0,y:0,heading:0},N=[],P=0,F=new Float32Array,I=new Int32Array,ne=new Float32Array,re=new Float32Array,ie=new Float32Array,L=new Float32Array,R=new Float32Array,z=new Float32Array,B=new Float32Array,ae=new Uint8Array,V=new Float32Array,H=-1,U=fe.current.intro&&!s&&Y===0,W=0,G=0,K=0,q=!0,X=document.visibilityState!==`hidden`,Z=!1,Q=!0,ue=e=>typeof e==`number`?e:(n.style.width=String(e),n.getBoundingClientRect().width),de=(e,t,n,i,a,o)=>{let s=e/i,c=t/a,l=o?ee(n,e,t,s,c):{fromColumn:0,toColumn:i-1,fromRow:0,toRow:a-1},u=n.forward,d=k(u,0,0),m=.49*Math.min(s,c),_=n=>{let r=0;if(!l)return r;for(let i=l.fromRow;i<=l.toRow;i++){let a=(i+.5)*c-t/2;for(let c=l.fromColumn;c<=l.toColumn;c++){let l=(c+.5)*s-e/2,d=u[6]*l+u[7]*a+u[8],f=(u[0]*l+u[1]*a+u[2])/d,p=(u[3]*l+u[4]*a+u[5])/d;if(o){if(d<=0||d>h)continue;let n=m/d;if(f<-n||f>e+n||p<-n||p>t+n)continue}n&&n(r,c,i,l,a,d,f,p),r+=1}}return r},v=_(null),y=Math.min(v,g),x=null;if(v>g){let e=new Float64Array(v);_((t,n,r,i,a,o)=>{e[t]=o});let t=te(e);x=new Int32Array(v).fill(-1);for(let e=0;e<y;e++)x[t[e]]=e}let[S,w,T,E]=O.span,A=new Int32Array(T*E);for(let e=0;e<P;e++)A[(I[e*2+1]-w)*T+I[e*2]-S]=e+1;let j={centers:new Float32Array(y*2),cells:new Int32Array(y*2),reveal:new Float32Array(y),seeds:new Float32Array(y),rests:new Float32Array(y),angles:new Float32Array(y),speeds:new Float32Array(y),seenX:new Float32Array(y),seenY:new Float32Array(y),pending:new Uint8Array(y)},M=0,N=1/0,H=0,U=[1/0,1/0,-1/0,-1/0],W=[1/0,1/0,-1/0,-1/0];_((e,t,n,r,i,a,o,s)=>{let c=x?x[e]:e;if(c<0)return;let l=Math.hypot(o-d[0],s-d[1]);j.centers[c*2]=r,j.centers[c*2+1]=i,j.cells[c*2]=t,j.cells[c*2+1]=n,j.reveal[c]=l,j.seeds[c]=b(t,n),M=Math.max(M,l),N=Math.min(N,a),H=Math.max(H,a),U[0]=Math.min(U[0],r),U[1]=Math.min(U[1],i),U[2]=Math.max(U[2],r),U[3]=Math.max(U[3],i),W[0]=Math.min(W[0],t),W[1]=Math.min(W[1],n),W[2]=Math.max(W[2],t),W[3]=Math.max(W[3],n);let u=t-S,f=n-w,p=u>=0&&u<T&&f>=0&&f<E?A[f*T+u]-1:-1;p<0?j.pending[c]=1:(j.angles[c]=L[p],j.speeds[c]=R[p],j.seenX[c]=z[p],j.seenY[c]=B[p])}),P=y,{centers:F,cells:I,reveal:ne,seeds:ie,rests:re,angles:L,speeds:R,seenX:z,seenY:B,pending:ae}=j,V=new Float32Array(y*4),O.introSpeed=Math.max(f,M/p),O.bounds=y?U:[0,0,0,0],O.span=y?[W[0],W[1],W[2]-W[0]+1,W[3]-W[1]+1]:[0,0,0,0],O.minScale=y?1/H:1,O.maxScale=y?1/N:1,r.bindBuffer(r.ARRAY_BUFFER,C),r.bufferData(r.ARRAY_BUFFER,F,r.STATIC_DRAW),r.bindBuffer(r.ARRAY_BUFFER,D),r.bufferData(r.ARRAY_BUFFER,V.byteLength||16,r.DYNAMIC_DRAW)},pe=()=>{let n=fe.current,r=e.getBoundingClientRect(),i=Math.max(1,r.width),a=Math.max(1,r.height),o=Math.max(1,ue(n.lineHeight)),s=Math.max(.25,ue(n.lineWidth)),c=!n.square,l=c&&(n.tiltX!==0||n.tiltY!==0),u=A(n.tiltX,n.tiltY,i,a,c),d=Math.min(window.devicePixelRatio||1,n.maxRatio),f=Math.max(1,Math.round(n.columns||(n.rows?n.rows*i/a:i/n.spacing))),p=Math.max(1,Math.round(n.rows||(n.columns?n.columns*a/i:a/n.spacing)));if(f*p>g){let e=Math.sqrt(f*p/g);f=Math.max(1,Math.floor(f/e)),p=Math.max(1,Math.floor(p/e))}let m=[c,f,p,i.toFixed(1),a.toFixed(1),l?`${n.tiltX},${n.tiltY}`:``].join(`|`);m!==O.key&&(O.key=m,de(i,a,u,f,p,l));let h=c?O.minScale:u.minScale,_=c?O.maxScale:u.maxScale,v=c?0:Math.ceil((o*(1+n.stretch)+s*2)*Math.max(1,_)+8),y=i+v*2,b=a+v*2;t.style.left=`${-v}px`,t.style.top=`${-v}px`,t.style.width=`${y}px`,t.style.height=`${b}px`;let x=Math.max(1,Math.round(y*d)),S=Math.max(1,Math.round(b*d));(t.width!==x||t.height!==S)&&(t.width=x,t.height=S),Object.assign(O,{width:i,height:a,pad:v,ratio:d,view:u,length:o,thickness:s,fill:c,edgePad:2/(d*Math.max(.05,h))})},me=(e,t,n,r)=>{let i=n-F[t*2],a=r-F[t*2+1];if(e.mode===`dipole`){let e=Math.hypot(i,a)||1,t=-i/e,n=-a/e,r=Math.cos(M.heading),o=Math.sin(M.heading),s=r*t+o*n;return Math.atan2(3*s*n-o,3*s*t-r)}let o=Math.atan2(a,i);return e.mode===`attract`?o:e.mode===`spiral`?o+Math.PI/4:o+Math.PI/2},he=e=>{if(W=0,Z)return;if(!o){if(!i||r.isContextLost())return;if(!r.getProgramParameter(a.program,i.COMPLETION_STATUS_KHR)){G=Math.max(G,e),q&&X&&(W=requestAnimationFrame(he));return}if(o=T(r,a),!o){Z=!0;return}}let n=fe.current,f=_((e-G)/1e3||0,0,.05);G=Math.max(G,e),K+=f,Q&&pe(),Q=!1;let p=n.shape===`line`?Math.PI:l,g=n.scatter*Math.PI*.5;for(let e=0;e<P;e++)re[e]=n.baseAngle+Math.PI/2+ie[e]*g;let b=n.idle&&!s&&(!j.seen||j.away>1.2);j.seen&&!j.inside&&(j.away+=f);let S=j.seen?j.x:0,C=j.seen?j.y:0;if(b){let e=Math.min(O.width,O.height)*.32;S=Math.cos(K*.37)*e+Math.sin(K*.21)*e*.35,C=Math.sin(K*.53+1.3)*e*.8}let w=1-Math.exp(-f/(j.seen&&!b?.035:.6));if(M.x+=(S-M.x)*w,M.y+=(C-M.y)*w,Math.hypot(j.vx,j.vy)>40){let e=y(Math.atan2(j.vy,j.vx)-M.heading,l);M.heading+=e*(1-Math.exp(-f/.25))}j.vx*=Math.exp(-f/.12),j.vy*=Math.exp(-f/.12),U&&H<0&&(H=K);let E=U?K-H:1/0,k=!1,A=n.inertia<=0||s?0:(6+42*(1-n.inertia)**2)**2,ee=A?2*Math.sqrt(A)*(1-.75*n.bounce):0,te=A?Math.max(1,Math.ceil(f/(1/240))):0,I=te?f/te:0,oe=s?0:n.ripple/900,se=n.radius,ce=n.reach*.55,J=n.reach;for(let e=N.length-1;e>=0;e--)K-N[e].start>N[e].life&&N.splice(e,1);let Y=!1;for(let e=0;e<P;e++){let t=F[e*2],r=F[e*2+1],i=ae[e]===1;if(i)z[e]=M.x,B[e]=M.y;else{let n=oe*Math.hypot(M.x-t,M.y-r),i=n>0?1-Math.exp(-f/n):1;z[e]+=(M.x-z[e])*i,B[e]+=(M.y-B[e])*i,Math.abs(M.x-z[e])+Math.abs(M.y-B[e])>.05&&(Y=!0)}let a=z[e],o=B[e],s=Math.hypot(a-t,o-r),c=me(n,e,a,o),h=re[e];if(J>0){let e=_((J-s)/Math.max(1,J-ce),0,1);c=h+y(c-h,p)*v(e)}let g=1;if(U){let t=(E-ne[e]/O.introSpeed)/m,n=v(_(t,0,1));t<1&&(k=!0),c=h+y(c-h,p)*n,g=_(t*2.5,0,1)}if(i)L[e]=U?h:c,R[e]=0,ae[e]=0;else if(!A)L[e]=L[e]+y(c-L[e],p),R[e]=0;else{let t=L[e],n=R[e];for(let e=0;e<te;e++)n+=(A*y(c-t,p)-ee*n)*I,t+=n*I;Math.abs(n)<.002&&Math.abs(y(c-t,p))<5e-4?(t+=y(c-t,p),n=0):Y=!0,(t>40||t<-40)&&(t=y(t,l)),L[e]=t,R[e]=n}let b=0,x=0;for(let e of N){let n=(K-e.start)*u,i=Math.hypot(t-e.x,r-e.y),a=(n-i)/(u*d);a>0&&a<1&&(b+=v(a)*p);let o=(n-i-u*d*.5)/60;x+=Math.exp(-o*o)*Math.max(0,1-(K-e.start)/e.life)}let S=Math.exp(-(s*s)/(se*se))*g;V[e*4]=L[e]+b,V[e*4+1]=S,V[e*4+2]=Math.min(1,x*.9)*g,V[e*4+3]=g}if(U&&!k&&K-H>.2&&(U=!1),Math.abs(S-M.x)+Math.abs(C-M.y)>.05&&(Y=!0),r.bindFramebuffer(r.FRAMEBUFFER,null),r.viewport(0,0,t.width,t.height),r.clearColor(0,0,0,0),r.clear(r.COLOR_BUFFER_BIT),P&&O.view){let e=o.uniforms;r.useProgram(o.program),r.uniformMatrix3fv(e.uView,!0,O.view.forward),r.uniform2f(e.uCanvas,O.width+O.pad*2,O.height+O.pad*2),r.uniform2f(e.uOffset,O.pad,O.pad),r.uniform2f(e.uLine,O.length/2,O.thickness/2),r.uniform1f(e.uStretch,n.stretch),r.uniform1f(e.uHead,n.shape===`needle`?.16:n.shape===`arrow`?.32:0),r.uniform1f(e.uPad,O.edgePad),r.uniform1f(e.uFar,O.fill?h:1e6),r.uniform3fv(e.uColor,n.color),r.uniform3fv(e.uAccent,n.accent),r.uniform1f(e.uAccentMix,n.accentMix),r.uniform1f(e.uOpacity,1),r.uniform1f(e.uFade,n.fade),r.uniform1i(e.uShape,c[n.shape]),r.uniform1f(e.uRainbow,+!!n.rainbow),r.uniform1f(e.uTone,n.tone),r.uniform1f(e.uPeriod,p),r.uniform2f(e.uPixels,t.width,t.height),r.uniform2f(e.uEdge,n.edgeFade*.34*O.width,n.edgeFade*.44*O.height),r.bindVertexArray(x),r.bindBuffer(r.ARRAY_BUFFER,D),r.bufferSubData(r.ARRAY_BUFFER,0,V),r.drawArraysInstanced(r.TRIANGLE_STRIP,0,4,P)}(Y||U||N.length>0||b)&&q&&X&&(W=requestAnimationFrame(he))},$=()=>{!W&&!Z&&q&&X&&(G=performance.now(),W=requestAnimationFrame(he))};J.current=()=>{Q=!0,$()};let ge=(t,n)=>{if(!O.view)return null;let r=e.getBoundingClientRect(),[i,a,o]=k(O.view.inverse,t-r.left,n-r.top);return o<=0?null:{x:i,y:a,inside:t>=r.left&&t<=r.right&&n>=r.top&&n<=r.bottom}},_e=e=>{let t=ge(e.clientX,e.clientY);if(!t)return;let n=performance.now(),r=Math.max(1,n-j.time)/1e3;j.seen&&r<.2&&(j.vx=j.vx*.6+(t.x-j.x)/r*.4,j.vy=j.vy*.6+(t.y-j.y)/r*.4),j.time=n,j.x=t.x,j.y=t.y,j.seen=!0,j.inside=t.inside,t.inside&&(j.away=0),$()},ve=e=>{if(_e(e),!fe.current.clickPulse||s||!P)return;let t=ge(e.clientX,e.clientY);if(!t||!(O.fill?t.inside:Math.abs(t.x)<=O.width/2&&Math.abs(t.y)<=O.height/2))return;let[n,r,i,a]=O.bounds,o=Math.max(Math.hypot(t.x-n,t.y-r),Math.hypot(t.x-i,t.y-r),Math.hypot(t.x-n,t.y-a),Math.hypot(t.x-i,t.y-a));N.push({x:t.x,y:t.y,start:K,life:Math.min(6,o/u+d+.1)}),N.length>6&&N.shift(),$()},ye=()=>{j.inside=!1,$()};window.addEventListener(`pointermove`,_e,{passive:!0}),window.addEventListener(`pointerdown`,ve,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,ye);let be=e=>{e.preventDefault(),Z=!0,cancelAnimationFrame(W),W=0},xe=()=>le(e=>e+1);t.addEventListener(`webglcontextlost`,be),t.addEventListener(`webglcontextrestored`,xe);let Se=new ResizeObserver(()=>{Q=!0,$()});Se.observe(e);let Ce=()=>{Q=!0,$()};window.addEventListener(`resize`,Ce);let we=new IntersectionObserver(e=>{q=e.some(e=>e.isIntersecting),$()});we.observe(e);let Te=()=>{X=document.visibilityState!==`hidden`,$()};return document.addEventListener(`visibilitychange`,Te),$(),()=>{cancelAnimationFrame(W),J.current=null,Se.disconnect(),we.disconnect(),window.removeEventListener(`pointermove`,_e),window.removeEventListener(`pointerdown`,ve),window.removeEventListener(`resize`,Ce),document.documentElement.removeEventListener(`pointerleave`,ye),document.removeEventListener(`visibilitychange`,Te),t.removeEventListener(`webglcontextlost`,be),t.removeEventListener(`webglcontextrestored`,xe),r.isContextLost()||(r.deleteBuffer(S),r.deleteBuffer(C),r.deleteBuffer(D),r.deleteVertexArray(x),t.isConnected?Z||E(r,i,a):r.getExtension(`WEBGL_lose_context`)?.loseContext())}},[Y]),(0,i.jsxs)(`div`,{ref:oe,className:`relative ${Z?`aspect-square max-w-full`:`h-full w-full overflow-hidden`}${K?` ${K}`:``}`,style:Z?{width:X,...q}:q,children:[(0,i.jsx)(`canvas`,{ref:se,className:`pointer-events-none absolute block`,"aria-hidden":`true`}),(0,i.jsx)(`span`,{ref:ce,className:`pointer-events-none invisible absolute left-0 top-0 h-0`,"aria-hidden":`true`})]})};export{j as default};