import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=24e5,o=31.5,s=256,c=[`#5227FF`,`#FF9FFC`,`#B497CF`],l={capsule:0,sphere:1,box:2,tetrahedron:3},u={conic:0,radial:1,random:2},d=`#version 300 es
precision highp float;
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec4 aParticle;
layout(location = 2) in vec4 aSeed;
uniform vec2 uSize;
uniform float uPixel;
uniform vec2 uCursor;
uniform float uRing;
uniform float uBand;
uniform float uParticle;
uniform float uAmbient;
uniform float uTime;
uniform float uPulse;
uniform float uVariance;
uniform float uDepth;
uniform float uShape;
uniform float uColorMode;
uniform float uStops;
uniform float uHue;
uniform float uReveal;
uniform float uStreak;
uniform float uCharge;
out vec2 vLocal;
out vec2 vBounds;
out float vU;
out float vAlpha;
out float vSoft;

void main() {
  vec2 rel = aParticle.xy - uCursor;
  float dist = length(rel);
  vec2 radial = dist > 1e-3 ? rel / dist : vec2(1.0, 0.0);
  vec2 dir = radial;
  float speed = length(aParticle.zw);
  float streak = clamp(speed / uStreak, 0.0, 2.5);
  if (speed > 1e-3) {
    vec2 heading = aParticle.zw / speed * sign(dot(aParticle.zw, radial) + 1e-4);
    dir = normalize(mix(radial, heading, smoothstep(0.0, 1.0, streak)));
  }
  float ring = exp(-pow((dist - uRing) / uBand, 2.0));
  float z = aSeed.x;
  float depth = 1.0 + z * 0.32 * uDepth;
  float pulse = 1.0 + sin(uTime * uPulse + aSeed.y) * 0.22 * uVariance;
  float grow = uAmbient + (1.0 - uAmbient) * ring;
  float size = uParticle * depth * pulse * (0.85 + 0.3 * aSeed.w) * (1.0 + uCharge * 0.25 * ring);
  vec2 bounds;
  if (uShape < 0.5) {
    float width = size * 0.17 * mix(0.55, 1.0, ring);
    bounds = vec2(max(width, size * 0.5 * grow) * (1.0 + streak * 1.2), width);
  } else if (uShape < 1.5) {
    bounds = vec2(size * 0.22 * mix(0.45, 1.0, grow));
  } else {
    bounds = vec2(size * 0.26 * mix(0.45, 1.0, grow));
  }
  float soft = 1.0 + max(-z, 0.0) * 1.6 * uDepth;
  vec2 local = aCorner * (bounds + soft * 1.5 / uPixel);
  vec2 world = aParticle.xy + dir * local.x + vec2(-dir.y, dir.x) * local.y;
  gl_Position = vec4(world.x / uSize.x * 2.0 - 1.0, 1.0 - world.y / uSize.y * 2.0, 0.0, 1.0);
  vLocal = local * uPixel;
  vBounds = bounds * uPixel;
  vSoft = soft;
  if (uColorMode < 0.5) {
    vU = atan(radial.y, radial.x) / 6.28318530718 + uHue + (aSeed.z - 0.5) * 0.06;
  } else if (uColorMode < 1.5) {
    vU = clamp(dist / (uRing * 2.4), 0.0, 1.0) + (aSeed.z - 0.5) * 0.06;
  } else {
    vU = floor(aSeed.z * uStops) / max(uStops - 1.0, 1.0);
  }
  float fog = 1.0 - max(-z, 0.0) * 0.35 * uDepth;
  vAlpha = mix(uAmbient, 1.0, ring) * fog * uReveal;
}`,f=`#version 300 es
precision highp float;
uniform sampler2D uPalette;
uniform float uShape;
uniform float uColorMode;
uniform float uOpacity;
in vec2 vLocal;
in vec2 vBounds;
in float vU;
in float vAlpha;
in float vSoft;
out vec4 fragColor;

void main() {
  vec2 p = vLocal;
  float d;
  if (uShape < 0.5) {
    float r = vBounds.y;
    d = length(vec2(max(abs(p.x) - max(vBounds.x - r, 0.0), 0.0), p.y)) - r;
  } else if (uShape < 1.5) {
    d = length(p) - vBounds.x;
  } else if (uShape < 2.5) {
    float r = vBounds.x * 0.28;
    vec2 q = abs(p) - (vBounds - r);
    d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
  } else {
    float r = vBounds.x * 1.15;
    vec2 q = vec2(r * 0.5774 - p.x, abs(p.y));
    d = max(dot(q, vec2(0.5, 0.8660254)) - r * 0.5, -q.x - r * 0.5) * 1.2;
  }
  float alpha = clamp(0.5 - d / vSoft, 0.0, 1.0) * vAlpha * uOpacity;
  if (alpha < 0.002) discard;
  vec3 color = texture(uPalette, vec2(uColorMode < 0.5 ? fract(vU) : vU, uColorMode < 0.5 ? 0.25 : 0.75)).rgb;
  fragColor = vec4(color * alpha, alpha);
}`,p=(e,t,n)=>Math.min(n,Math.max(t,e)),m=e=>{let t=String(e||``).trim(),n=/^#?([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(t);if(n){let e=n[1].length===3?n[1].replace(/./g,e=>e+e):n[1];return[0,2,4].map(t=>parseInt(e.slice(t,t+2),16)/255)}let r=/^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)/i.exec(t);return r?[r[1],r[2],r[3]].map(e=>p(parseFloat(e)/255,0,1)):null},h=e=>e<=.04045?e/12.92:((e+.055)/1.055)**2.4,g=e=>e<=.0031308?e*12.92:1.055*Math.max(e,0)**(1/2.4)-.055,_=e=>{let[t,n,r]=e.map(h),i=Math.cbrt(.4122214708*t+.5363325363*n+.0514459929*r),a=Math.cbrt(.2119034982*t+.6806995451*n+.1073969566*r),o=Math.cbrt(.0883024619*t+.2817188376*n+.6299787005*r);return[.2104542553*i+.793617785*a-.0040720468*o,1.9779984951*i-2.428592205*a+.4505937099*o,.0259040371*i+.7827717662*a-.808675766*o]},v=([e,t,n])=>{let r=(e+.3963377774*t+.2158037573*n)**3,i=(e-.1055613458*t-.0638541728*n)**3,a=(e-.0894841775*t-1.291485548*n)**3;return[4.0767416621*r-3.3077115913*i+.2309699292*a,-1.2684380046*r+2.6097574011*i-.3413193965*a,-.0041960863*r-.7034186147*i+1.707614701*a].map(e=>p(g(e),0,1))},y=(e,t)=>{let n=[];e.forEach(e=>{let r=m(e);if(!r)return;let i=_(r),a=Math.atan2(i[2],i[1])*180/Math.PI,o=p(1-Math.abs(a-85)/40,0,1),s=.62+.14*o*o*(3-2*o);if(t&&i[0]>s){let e=1+(i[0]-s)*1.6;n.push([s,i[1]*e,i[2]*e])}else n.push(i)}),n.length||n.push(_(t?[.1,.1,.12]:[1,1,1]));let r=new Uint8Array(s*2*4);return[[...n,n[0]],n.length>1?n:[n[0],n[0]]].forEach((e,t)=>{for(let n=0;n<s;n++){let i=n/(s-(t===0?0:1))*(e.length-1),a=Math.min(Math.floor(i),e.length-2),o=i-a,c=o*o*(3-2*o),l=e[a],u=e[a+1],d=Math.hypot(l[1],l[2])*(1-c)+Math.hypot(u[1],u[2])*c,f=l[1]+(u[1]-l[1])*c,p=l[2]+(u[2]-l[2])*c,m=Math.hypot(f,p),h=m>1e-4?d/m:0,g=v([l[0]+(u[0]-l[0])*c,f*h,p*h]);for(let e=0;e<3;e++)r[(t*s+n)*4+e]=Math.round(g[e]*255);r[(t*s+n)*4+3]=255}}),r},b=e=>()=>{e|=0,e=e+0x6d2b79f5|0;let t=Math.imul(e^e>>>15,1|e);return t=t+Math.imul(t^t>>>7,61|t)^t,((t^t>>>14)>>>0)/4294967296},x=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},S=e=>{let t=x(e,e.VERTEX_SHADER,d),n=x(e,e.FRAGMENT_SHADER,f),r=t&&n?e.createProgram():null;return!t||!n||!r?(t&&e.deleteShader(t),n&&e.deleteShader(n),null):(e.attachShader(r,t),e.attachShader(r,n),e.linkProgram(r),{program:r,vertex:t,fragment:n})},C=(e,{program:t,vertex:n,fragment:r})=>{let i=e.getProgramParameter(t,e.LINK_STATUS);if(!i){let i=!0;for(let t of[n,r])e.getShaderParameter(t,e.COMPILE_STATUS)||(console.error(e.getShaderInfoLog(t)),i=!1);i&&console.error(e.getProgramInfoLog(t))}if(e.deleteShader(n),e.deleteShader(r),!i)return e.deleteProgram(t),null;let a={},o=e.getProgramParameter(t,e.ACTIVE_UNIFORMS);for(let n=0;n<o;n++){let r=e.getActiveUniform(t,n);r&&(a[r.name]=e.getUniformLocation(t,r.name))}return{program:t,uniforms:a}},w=(e,t,n)=>{t&&e.getProgramParameter(n.program,t.COMPLETION_STATUS_KHR)===!1?requestAnimationFrame(()=>w(e,t,n)):(e.deleteShader(n.vertex),e.deleteShader(n.fragment),e.deleteProgram(n.program))},T=({count:e=1500,magnetRadius:t=9,ringRadius:n=7,waveSpeed:d=.4,waveAmplitude:f=1,waveCount:m=3,particleSize:h=.9,lerpSpeed:g=.05,color:_,colors:v=c,colorMode:x=`conic`,colorSpeed:T=.05,autoAnimate:E=!0,particleVariance:D=1,rotationSpeed:O=0,depthFactor:k=1,pulseSpeed:A=3,particleShape:j=`capsule`,fieldStrength:M=10,ambient:N=.25,interactive:P=!0,clickBurst:F=!0,intro:I=!0,lightMode:L=!1,opacity:R=1,maxDevicePixelRatio:z=2,className:B=``,style:V})=>{let H=(0,r.useRef)(null),U=(0,r.useRef)(null),W=(0,r.useRef)(null),[G,K]=(0,r.useState)(0),q=_?[_]:Array.isArray(v)&&v.length?v:c,J={count:p(Math.round(e),1,2e4),magnet:Math.max(0,t),ring:Math.max(0,n),waveSpeed:d,waveAmplitude:Math.max(0,f),waveCount:Math.max(0,Math.round(m)),size:Math.max(0,h),follow:p(g,.001,1),palette:q,paletteKey:`${q.join(`,`)}|${L}`,colorMode:u[x]??u.conic,colorSpeed:T,autoAnimate:E,variance:Math.max(0,D),rotation:O,depth:Math.max(0,k),pulse:A,shape:l[j]??l.capsule,tightness:Math.max(0,M),ambient:p(N,0,1),interactive:P,clickBurst:F,intro:I,light:L,opacity:p(R,0,1),maxRatio:p(z,.5,3)},Y=(0,r.useRef)(J);return Y.current=J,(0,r.useEffect)(()=>{W.current?.()}),(0,r.useEffect)(()=>{let e=H.current,t=U.current;if(!e||!t)return;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`high-performance`}),r=n?n.getExtension(`KHR_parallel_shader_compile`):null,i=n?S(n):null,c=n&&i&&!r?C(n,i):null;if(!n||!i||!r&&!c)return;let l=window.matchMedia(`(prefers-reduced-motion: reduce)`).matches,u=n.createVertexArray();n.bindVertexArray(u);let d=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,d),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let f=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,f),n.enableVertexAttribArray(1),n.vertexAttribPointer(1,4,n.FLOAT,!1,0,0),n.vertexAttribDivisor(1,1);let m=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,m),n.enableVertexAttribArray(2),n.vertexAttribPointer(2,4,n.FLOAT,!1,0,0),n.vertexAttribDivisor(2,1);let h=n.createTexture();n.bindTexture(n.TEXTURE_2D,h),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.REPEAT),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE);let g={width:1,height:1,ratio:1},_={x:0,y:0,vx:0,vy:0,tx:0,ty:0,ready:!1},v={x:0,y:0,inside:!1,down:!1,moved:-1/0},x=null,T=``,E=0,D=0,O=0,k=Y.current.intro&&!l&&G===0?0:1/0,A=0,j=0,M=!0,N=document.visibilityState!==`hidden`,P=!1,F=e=>{e.paletteKey!==T&&(T=e.paletteKey,n.bindTexture(n.TEXTURE_2D,h),n.texImage2D(n.TEXTURE_2D,0,n.RGBA8,s,2,0,n.RGBA,n.UNSIGNED_BYTE,y(e.palette,e.light)))},I=(e,t,r,i)=>{let a=b(1337),o=.06,s=t*1.12,c=r*1.12,l=Math.max(1,Math.ceil(Math.sqrt(e*s/c))),u=Math.max(1,Math.ceil(e/l)),d=Array.from({length:l*u},(e,t)=>t);for(let e=d.length-1;e>0;e--){let t=Math.floor(a()*(e+1));[d[e],d[t]]=[d[t],d[e]]}let p=Array.from({length:e},()=>a()*2-1).sort((e,t)=>e-t),h={total:e,width:t,height:r,homeX:new Float32Array(e),homeY:new Float32Array(e),band:new Float32Array(e),phase:new Float32Array(e),agility:new Float32Array(e),delay:new Float32Array(e),orbit:new Float32Array(e),x:new Float32Array(e),y:new Float32Array(e),vx:new Float32Array(e),vy:new Float32Array(e),particles:new Float32Array(e*4),seeds:new Float32Array(e*4)};for(let n=0;n<e;n++){let e=d[n],f=-t*o+(e%l+.5+(a()-.5)*.85)/l*s,m=-r*o+(Math.floor(e/l)+.5+(a()-.5)*.85)/u*c;h.homeX[n]=f,h.homeY[n]=m,h.band[n]=a()*2-1,h.phase[n]=a()*Math.PI*2,h.agility[n]=.75+a()*.5,h.delay[n]=a(),i&&n<i.total?(h.x[n]=i.x[n]/i.width*t,h.y[n]=i.y[n]/i.height*r,h.vx[n]=i.vx[n],h.vy[n]=i.vy[n],h.orbit[n]=i.orbit[n]):(h.x[n]=f,h.y[n]=k===0?m+r*(.45+h.delay[n]*.4):m),h.seeds[n*4]=p[n],h.seeds[n*4+1]=h.phase[n],h.seeds[n*4+2]=a(),h.seeds[n*4+3]=a()}return n.bindBuffer(n.ARRAY_BUFFER,m),n.bufferData(n.ARRAY_BUFFER,h.seeds,n.STATIC_DRAW),n.bindBuffer(n.ARRAY_BUFFER,f),n.bufferData(n.ARRAY_BUFFER,h.particles.byteLength,n.DYNAMIC_DRAW),h},L=!1,R=()=>{let n=Y.current,r=e.getBoundingClientRect(),i=Math.max(1,r.width),o=Math.max(1,r.height),s=Math.min(window.devicePixelRatio||1,n.maxRatio,Math.sqrt(a/(i*o))),c=Math.max(1,Math.round(i*s)),l=Math.max(1,Math.round(o*s));(t.width!==c||t.height!==l)&&(t.width=c,t.height=l),g.width=i,g.height=o,g.ratio=c/i,_.ready||(_.x=_.tx=i/2,_.y=_.ty=o/2,_.ready=!0),(!x||x.total!==n.count||Math.abs(x.width-i)>.5||Math.abs(x.height-o)>.5)&&(x=I(n.count,i,o,x))},z=()=>{L=!0,J()},B=(e,t)=>{if(!x)return;let n=g.height/o,r=e.ring*n*(1-.38*O),i=Math.max(e.magnet*n,1),a=5/(e.tightness+.1)*n,s=e.waveAmplitude*n*.5,c=2.2+e.follow*80,u=(e.rotation+O*3)*(l?.3:1),d=g.width/2,f=g.height/2,m=i*.18,{homeX:h,homeY:v,band:y,phase:b,agility:S,delay:C,orbit:w,x:T,y:D,vx:A,vy:j,particles:M,seeds:N,total:P}=x;for(let o=0;o<P;o++){let l=1-N[o*4]*.12*e.depth,g=d+(_.x-d)*l,x=f+(_.y-f)*l,O=h[o],P=v[o]+Math.sin(E*.7+b[o])*n*.12*e.waveAmplitude,F=O-g,I=P-x,L=Math.sqrt(F*F+I*I),R=1-p((L-(i-m))/(m*2),0,1),z=R*R*(3-2*R),B=w[o]+u*z*t;B-=Math.atan2(Math.sin(B),Math.cos(B))*(1-z)*Math.min(1,t*2.5),w[o]=B;let V=O,H=P;if(z>0||Math.abs(B)>1e-4){let t=Math.atan2(I,F)+B,n=L+(r+s*(.6*Math.sin(t*e.waveCount-E*e.waveSpeed*2)+.4*Math.sin(b[o]+E*e.waveSpeed*1.3))+y[o]*a-L)*z;V=g+Math.cos(t)*n,H=x+Math.sin(t)*n}let U=k<C[o]*.9?0:c*S[o],W=1.64*U,G=U*U,K=Math.min(4,Math.max(1,Math.ceil(U*t*2))),q=t/K;for(let e=0;e<K;e++)A[o]+=((V-T[o])*G-A[o]*W)*q,j[o]+=((H-D[o])*G-j[o]*W)*q,T[o]+=A[o]*q,D[o]+=j[o]*q;M[o*4]=T[o],M[o*4+1]=D[o],M[o*4+2]=A[o],M[o*4+3]=j[o]}},V=(e,t)=>{if(!x)return;let n=g.height/o,r=Math.max(e.magnet,e.ring)*n*1.8,{x:i,y:a,vx:s,vy:c,agility:l,total:u}=x;for(let e=0;e<u;e++){let o=i[e]-_.x,u=a[e]-_.y,d=Math.sqrt(o*o+u*u)+.001,f=n*110*t*Math.exp(-((d/r)**2))*l[e];s[e]+=o/d*f,c[e]+=u/d*f}},q=e=>{if(A=0,!c){if(P||!r||n.isContextLost())return;if(!n.getProgramParameter(i.program,r.COMPLETION_STATUS_KHR)){j=Math.max(j,e),M&&N&&(A=requestAnimationFrame(q));return}if(c=C(n,i),!c){P=!0;return}}if(L&&(L=!1,R()),P||!x)return;let a=Y.current;F(a);let s=p((e-j)/1e3||0,0,1/30);j=Math.max(j,e);let d=l?.3:1;E+=s*d,D+=s*a.colorSpeed*d,k<3&&(k+=s),O=v.down?Math.min(1,O+s/.9):Math.max(0,O-s*4);let m=performance.now()-v.moved>2e3||!v.inside;a.autoAnimate&&!l&&(m||!a.interactive)?(_.tx=g.width/2+Math.sin(E*.5)*(g.width/4),_.ty=g.height/2+Math.cos(E)*(g.height/4)):a.interactive&&v.inside&&(_.tx=v.x,_.ty=v.y),_.vx+=((_.tx-_.x)*49-_.vx*14)*s,_.vy+=((_.ty-_.y)*49-_.vy*14)*s,_.x+=_.vx*s,_.y+=_.vy*s,B(a,s);let y=g.height/o;n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.enable(n.BLEND),n.blendFunc(n.ONE,n.ONE_MINUS_SRC_ALPHA),n.useProgram(c.program),n.bindVertexArray(u),n.bindBuffer(n.ARRAY_BUFFER,f),n.bufferSubData(n.ARRAY_BUFFER,0,x.particles);let b=c.uniforms;n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,h),n.uniform1i(b.uPalette,0),n.uniform2f(b.uSize,g.width,g.height),n.uniform1f(b.uPixel,g.ratio),n.uniform2f(b.uCursor,_.x,_.y),n.uniform1f(b.uRing,a.ring*y*(1-.38*O)),n.uniform1f(b.uBand,Math.max(y*6,1)),n.uniform1f(b.uParticle,a.size*y*.6),n.uniform1f(b.uAmbient,a.ambient),n.uniform1f(b.uTime,E),n.uniform1f(b.uPulse,a.pulse),n.uniform1f(b.uVariance,a.variance),n.uniform1f(b.uDepth,a.depth),n.uniform1f(b.uShape,a.shape),n.uniform1f(b.uColorMode,a.colorMode),n.uniform1f(b.uStops,a.palette.length),n.uniform1f(b.uHue,D),n.uniform1f(b.uReveal,k<3?p(k/.6,0,1):1),n.uniform1f(b.uStreak,y*30),n.uniform1f(b.uCharge,O),n.uniform1f(b.uOpacity,a.opacity),n.drawArraysInstanced(n.TRIANGLE_STRIP,0,4,x.total),M&&N&&(A=requestAnimationFrame(q))},J=()=>{!A&&!P&&M&&N&&(j=performance.now(),A=requestAnimationFrame(q))};W.current=()=>{z(),J()};let X=t=>{let n=e.getBoundingClientRect();return{x:t.clientX-n.left,y:t.clientY-n.top,inside:t.clientX>=n.left&&t.clientX<=n.right&&t.clientY>=n.top&&t.clientY<=n.bottom}},Z=e=>{let t=X(e);v.inside=t.inside,t.inside&&(v.x=t.x,v.y=t.y,v.moved=performance.now())},Q=e=>{let t=Y.current,n=X(e);n.inside&&t.interactive&&(v.x=n.x,v.y=n.y,v.inside=!0,v.moved=performance.now(),t.clickBurst&&!l&&(v.down=!0))},$=e=>{v.down&&V(Y.current,.45+O),v.down=!1,e.pointerType!==`mouse`&&(v.inside=!1)},ee=()=>{v.inside=!1,v.down=!1};window.addEventListener(`pointermove`,Z,{passive:!0}),window.addEventListener(`pointerdown`,Q,{passive:!0}),window.addEventListener(`pointerup`,$,{passive:!0}),window.addEventListener(`pointercancel`,$,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,ee);let te=e=>{e.preventDefault(),P=!0,cancelAnimationFrame(A),A=0},ne=()=>K(e=>e+1);t.addEventListener(`webglcontextlost`,te),t.addEventListener(`webglcontextrestored`,ne);let re=new ResizeObserver(()=>{z(),J()});re.observe(e);let ie=new IntersectionObserver(e=>{M=e.some(e=>e.isIntersecting),J()});ie.observe(e);let ae=()=>{N=document.visibilityState!==`hidden`,J()};return document.addEventListener(`visibilitychange`,ae),z(),J(),()=>{cancelAnimationFrame(A),W.current=null,re.disconnect(),ie.disconnect(),window.removeEventListener(`pointermove`,Z),window.removeEventListener(`pointerdown`,Q),window.removeEventListener(`pointerup`,$),window.removeEventListener(`pointercancel`,$),document.documentElement.removeEventListener(`pointerleave`,ee),document.removeEventListener(`visibilitychange`,ae),t.removeEventListener(`webglcontextlost`,te),t.removeEventListener(`webglcontextrestored`,ne),n.isContextLost()||(n.deleteBuffer(d),n.deleteBuffer(f),n.deleteBuffer(m),n.deleteTexture(h),n.deleteVertexArray(u),t.isConnected?P||w(n,r,i):n.getExtension(`WEBGL_lose_context`)?.loseContext())}},[G]),(0,i.jsx)(`div`,{ref:H,className:`relative h-full w-full overflow-hidden ${B}`.trim(),style:V,children:(0,i.jsx)(`canvas`,{ref:U,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{T as default};