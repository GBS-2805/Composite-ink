import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`relative h-full w-full min-h-0 min-w-0 overflow-hidden`,o=`absolute inset-0 block h-full w-full`,s=`#version 300 es
in vec2 aPosition;
out vec2 vUv;
void main() {
  vUv = aPosition * 0.5 + 0.5;
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,c=`#version 300 es
precision highp float;
uniform sampler2D uImage;
uniform sampler2D uField;
uniform vec2 uGrid;
uniform vec2 uCover;
uniform float uSoftness;
uniform float uChroma;
uniform float uReveal;
in vec2 vUv;
out vec4 outColor;

vec2 fieldAt(ivec2 cell) {
  return texelFetch(uField, clamp(cell, ivec2(0), ivec2(uGrid) - 1), 0).rg;
}

vec3 sampleImage(vec2 uv) {
  return texture(uImage, (uv - 0.5) * uCover + 0.5).rgb;
}

void main() {
  vec2 uv = vec2(vUv.x, 1.0 - vUv.y);
  vec2 g = uv * uGrid;
  vec2 blocky = fieldAt(ivec2(floor(g)));
  vec2 p = g - 0.5;
  ivec2 base = ivec2(floor(p));
  vec2 f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  vec2 soft = mix(
    mix(fieldAt(base), fieldAt(base + ivec2(1, 0)), f.x),
    mix(fieldAt(base + ivec2(0, 1)), fieldAt(base + ivec2(1, 1)), f.x),
    f.y
  );
  vec2 shift = mix(blocky, soft, uSoftness);
  float spread = uChroma * 0.35;
  vec3 color = vec3(
    sampleImage(uv - shift * (1.0 + spread)).r,
    sampleImage(uv - shift).g,
    sampleImage(uv - shift * (1.0 - spread)).b
  );
  outColor = vec4(color * uReveal, uReveal);
}`,l=[`drag`,`push`,`swirl`],u=18,d=1.6,f=(e,t,n)=>Math.min(n,Math.max(t,e)),p=(e,t,n)=>{let r=Math.imul(e,668265261)^Math.imul(t,374761393)^Math.imul(n,739982445);return r=Math.imul(r^r>>>15,0x85ebca6b),r=Math.imul(r^r>>>13,0xc2b2ae35),((r^r>>>16)>>>0)/0x80000000-1},m=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},h=({imageSrc:e,grid:t=15,radius:n=.18,strength:h=.15,relaxation:g=.96,mode:_=`drag`,softness:v=0,chroma:y=0,idle:b=.3,clickRipple:x=!0,intro:S=!0,className:C=``,style:w})=>{let T=(0,r.useRef)(null),E=(0,r.useRef)(null),D=(0,r.useRef)(null),O={grid:f(Math.round(t),2,120),radius:f(n,.01,1),strength:Math.max(0,h),relaxation:f(g,0,.995),mode:l.includes(_)?_:`drag`,softness:f(v,0,1),chroma:f(y,0,2),idle:f(b,0,1),clickRipple:x,intro:S},k=(0,r.useRef)(O);return k.current=O,(0,r.useEffect)(()=>{let e=T.current,t=E.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1});if(!e||!t||!n)return;let r=m(n,n.VERTEX_SHADER,s),i=m(n,n.FRAGMENT_SHADER,c),a=n.createProgram();if(!r||!i||!a||(n.attachShader(a,r),n.attachShader(a,i),n.linkProgram(a),!n.getProgramParameter(a,n.LINK_STATUS)))return;n.useProgram(a);let o=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,o),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),n.STATIC_DRAW);let l=n.getAttribLocation(a,`aPosition`);n.enableVertexAttribArray(l),n.vertexAttribPointer(l,2,n.FLOAT,!1,0,0);let h={};for(let e of[`uImage`,`uField`,`uGrid`,`uCover`,`uSoftness`,`uChroma`,`uReveal`])h[e]=n.getUniformLocation(a,e);n.uniform1i(h.uImage,0),n.uniform1i(h.uField,1);let g=n.createTexture();n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,g),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,1,1,0,n.RGBA,n.UNSIGNED_BYTE,new Uint8Array([0,0,0,0])),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.MIRRORED_REPEAT),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.MIRRORED_REPEAT),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR);let _=n.createTexture();n.activeTexture(n.TEXTURE1),n.bindTexture(n.TEXTURE_2D,_),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.NEAREST),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.NEAREST),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE);let v=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,y={x:0,y:0,px:0,py:0,inside:!1},b={width:1,height:1,cols:0,rows:0,sim:new Float32Array,out:new Float32Array,ripples:[],time:0,reveal:0,loaded:!1,imageAspect:1,request:0,lastMove:-10,phantom:1},x=0,S=0,C=!0,w=!0,O=()=>{let e=k.current.grid,t=Math.max(1,Math.round(e*b.height/b.width));(e!==b.cols||t!==b.rows)&&(b.cols=e,b.rows=t,b.sim=new Float32Array(e*t*2),b.out=new Float32Array(e*t*2),n.activeTexture(n.TEXTURE1),n.texImage2D(n.TEXTURE_2D,0,n.RG32F,e,t,0,n.RG,n.FLOAT,b.out))},A=()=>{let{sim:e,cols:t,rows:n,width:r,height:i}=b,a=Math.min(r,i)*.12;for(let o=0;o<n;o++)for(let n=0;n<t;n++){let s=(o*t+n)*2;e[s]=p(n+1,o+1,11)*a/r,e[s+1]=p(n+1,o+1,23)*a/i}},j=(e,t,n,r,i,a)=>{let{sim:o,cols:s,rows:c,width:l,height:d}=b,f=Math.max(1,e.radius*l),p=l/s,m=d/c,h=Math.hypot(r,i),g=(.25+e.strength)*.4*l,_=Math.max(0,Math.floor((t-f)/p)),v=Math.min(s-1,Math.floor((t+f)/p)),y=Math.max(0,Math.floor((n-f)/m)),x=Math.min(c-1,Math.floor((n+f)/m));for(let c=y;c<=x;c++)for(let y=_;y<=v;y++){let _=(y+.5)*p-t,v=(c+.5)*m-n,b=Math.hypot(_,v);if(b>=f)continue;let x=1-(b/f)**2,S=e.strength*u*a*x*x,C=r,w=i;if(e.mode!==`drag`){let t=b>0?_/b:0,n=b>0?v/b:0;C=e.mode===`push`?t*h:-n*h,w=e.mode===`push`?n*h:t*h}let T=(c*s+y)*2,E=o[T]*l+C*S,D=o[T+1]*d+w*S,O=Math.hypot(E,D),k=O>0?g*Math.tanh(O/g)/O:0;o[T]=E*k/l,o[T+1]=D*k/d}},M=e=>[b.width*(.5+.34*Math.sin(e*.43)+.08*Math.sin(e*1.21+1.7)),b.height*(.5+.3*Math.sin(e*.61+.9)+.08*Math.cos(e*1.03+.4))],N=(e,t)=>{let{sim:n}=b,r=e.relaxation**(t*60),i=0;for(let e=0;e<n.length;e++)n[e]*=r,Math.abs(n[e])<1e-5?n[e]=0:i=Math.max(i,Math.abs(n[e]));if(e.strength<=0)return i;let a=y.x-y.px,o=y.y-y.py;y.px=y.x,y.py=y.y,y.inside&&(a||o)&&(b.lastMove=b.time,j(e,y.x,y.y,a,o,1),i=Math.max(i,.001));let s=v?0:e.idle,c=b.time-b.lastMove>2.5;if(b.phantom=f(b.phantom+(c?t:-t*3),0,1),s>0&&b.phantom>0){let[n,r]=M(b.time),[i,a]=M(b.time-t);j(e,n,r,n-i,r-a,s*.6*b.phantom*b.phantom)}return i},P=e=>{let{sim:t,out:n,cols:r,rows:i,width:a,height:o,time:s}=b;if(n.set(t),b.ripples.length){let t=a/r,c=o/i,l=Math.hypot(a,o),u=Math.max(t,c)*1.2+l*.03,f=a*(.03+e.strength*.3);b.ripples=b.ripples.filter(e=>s-e.start<d);for(let e of b.ripples){let p=(s-e.start)/d,m=p*l*.75,h=(1-p)**2;for(let s=0;s<i;s++)for(let i=0;i<r;i++){let l=(i+.5)*t-e.x,d=(s+.5)*c-e.y,p=Math.hypot(l,d),g=Math.exp(-(((p-m)/u)**2))*h;if(g<.002||p===0)continue;let _=(s*r+i)*2;n[_]+=l/p*(g*f/a),n[_+1]+=d/p*(g*f/o)}}}},F=()=>{let{width:e,height:r}=b,i=e/r,a=i>b.imageAspect?[1,b.imageAspect/i]:[i/b.imageAspect,1];n.viewport(0,0,t.width,t.height),n.activeTexture(n.TEXTURE1),n.texSubImage2D(n.TEXTURE_2D,0,0,0,b.cols,b.rows,n.RG,n.FLOAT,b.out);let o=k.current;n.uniform2f(h.uGrid,b.cols,b.rows),n.uniform2f(h.uCover,a[0],a[1]),n.uniform1f(h.uSoftness,o.softness),n.uniform1f(h.uChroma,o.chroma),n.uniform1f(h.uReveal,b.reveal),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.drawArrays(n.TRIANGLES,0,3)},I=e=>{if(x=0,!w||!C)return;let t=k.current,n=S?Math.min(.05,(e-S)/1e3):1/60;S=e,b.time+=n,O(),b.loaded&&(b.reveal=v?1:Math.min(1,b.reveal+n/.6));let r=N(t,n);P(t),F(),r>0||b.ripples.length>0||t.idle>0&&!v||b.reveal<1?x=requestAnimationFrame(I):S=0},L=()=>{!x&&w&&C&&(x=requestAnimationFrame(I))},R=e=>{let t=++b.request;if(!e)return;let r=new Image;r.crossOrigin=`anonymous`,r.decoding=`async`,r.onload=()=>{w&&t===b.request&&(n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,g),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,r),n.generateMipmap(n.TEXTURE_2D),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR_MIPMAP_LINEAR),b.imageAspect=r.naturalWidth/Math.max(1,r.naturalHeight),O(),k.current.intro&&!v&&A(),b.loaded=!0,L())},r.src=e},z=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top,a=r>=0&&i>=0&&r<=n.width&&i<=n.height;a&&!y.inside&&(y.px=r,y.py=i),y.x=r,y.y=i,y.inside=a,a&&L()},B=t=>{if(!k.current.clickRipple||v)return;let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;r<0||i<0||r>n.width||i>n.height||(b.ripples.push({x:r,y:i,start:b.time}),b.ripples.length>4&&b.ripples.shift(),L())},V=()=>{let n=Math.min(window.devicePixelRatio||1,2);b.width=Math.max(1,e.clientWidth),b.height=Math.max(1,e.clientHeight),t.width=Math.round(b.width*n),t.height=Math.round(b.height*n),O(),P(k.current),F(),L()};D.current={load:R,wake:L};let H=new ResizeObserver(V);H.observe(e);let U=new IntersectionObserver(e=>{C=e.some(e=>e.isIntersecting),C&&(S=0,L())});return U.observe(e),window.addEventListener(`pointermove`,z,{passive:!0}),window.addEventListener(`pointerdown`,B,{passive:!0}),V(),()=>{w=!1,cancelAnimationFrame(x),D.current=null,H.disconnect(),U.disconnect(),window.removeEventListener(`pointermove`,z),window.removeEventListener(`pointerdown`,B),n.deleteTexture(g),n.deleteTexture(_),n.deleteBuffer(o),n.deleteProgram(a),n.deleteShader(r),n.deleteShader(i)}},[]),(0,r.useEffect)(()=>{D.current?.load(e)},[e]),(0,r.useEffect)(()=>{D.current?.wake()}),(0,i.jsx)(`div`,{ref:T,className:`${a}${C?` ${C}`:``}`,style:w,children:(0,i.jsx)(`canvas`,{ref:E,className:o,"aria-hidden":`true`})})};export{h as default};