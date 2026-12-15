import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`relative h-full w-full overflow-hidden`,o=`absolute inset-0 block h-full w-full cursor-grab active:cursor-grabbing`,s=`#version 300 es
in vec2 aPosition;
in vec4 aPoster;
uniform mat4 uProjection;
uniform float uCamera;
uniform vec2 uPoster;
uniform float uDepth;
uniform float uSpacing;
uniform float uLoop;
uniform float uColumnGap;
uniform float uColumns;
uniform float uScroll;
uniform float uAlternate;
uniform float uViewHeight;
uniform float uRotation;
uniform float uDistortion;
uniform vec3 uAxis;
uniform float uLean;
out vec2 vUv;
out float vItem;
out float vFacing;
out float vScreenY;

mat4 rotationMatrix(vec3 axis, float angle) {
  axis = normalize(axis);
  float s = sin(angle);
  float c = cos(angle);
  float oc = 1.0 - c;
  return mat4(
    oc * axis.x * axis.x + c, oc * axis.x * axis.y - axis.z * s, oc * axis.z * axis.x + axis.y * s, 0.0,
    oc * axis.x * axis.y + axis.z * s, oc * axis.y * axis.y + c, oc * axis.y * axis.z - axis.x * s, 0.0,
    oc * axis.z * axis.x - axis.y * s, oc * axis.y * axis.z + axis.x * s, oc * axis.z * axis.z + c, 0.0,
    0.0, 0.0, 0.0, 1.0
  );
}

vec3 rotate(vec3 v, vec3 axis, float angle) {
  return (rotationMatrix(axis, angle) * vec4(v, 1.0)).xyz;
}

float qinticInOut(float t) {
  return t < 0.5 ? 16.0 * pow(t, 5.0) : -0.5 * abs(pow(2.0 * t - 2.0, 5.0)) + 1.0;
}

void main() {
  float column = aPoster.x;
  float direction = uAlternate > 0.5 && mod(column, 2.0) > 0.5 ? -1.0 : 1.0;
  float base = -uLoop * 0.5 + (aPoster.y + 0.5) * uSpacing + column * 0.41 * uSpacing;
  float y = mod(base - uScroll * direction + uLoop * 0.5, uLoop) - uLoop * 0.5;
  float x = (column - (uColumns - 1.0) * 0.5) * uColumnGap;
  float position = 5.0 + (y + uViewHeight) / (2.0 * uViewHeight) * 10.0;
  float offset = (dot(vec2(1.0, 1.0), aPosition) + 0.25) / 0.5;
  float progress = clamp(
    (clamp(position * 0.05, 0.0, 1.0) - 0.01 * uDistortion * offset) / (1.0 - 0.01 * uDistortion),
    0.0,
    2.0
  );
  float angle = qinticInOut(progress) * uRotation;
  vec3 local = rotate(vec3(aPosition, 0.0), uAxis, angle);
  vec3 normal = rotate(vec3(0.0, 0.0, 1.0), uAxis, angle);
  local = rotate(local * vec3(uPoster, uDepth), vec3(1.0, 0.0, 0.0), uLean * direction);
  normal = rotate(normal, vec3(1.0, 0.0, 0.0), uLean * direction);
  vec3 world = local + vec3(x, y, 0.0);
  gl_Position = uProjection * vec4(world.xy, world.z - uCamera, 1.0);
  vUv = aPosition + 0.5;
  vItem = aPoster.z;
  vFacing = normal.z;
  vScreenY = gl_Position.y / gl_Position.w;
}`,c=`#version 300 es
precision highp float;
uniform sampler2D uAtlas;
uniform float uCells;
uniform float uInset;
uniform vec2 uPoster;
uniform float uRadius;
uniform float uFade;
uniform float uShading;
uniform float uReveal;
in vec2 vUv;
in float vItem;
in float vFacing;
in float vScreenY;
out vec4 outColor;

void main() {
  vec2 p = (vUv - 0.5) * uPoster;
  float r = min(uRadius, 0.5 * min(uPoster.x, uPoster.y));
  vec2 q = abs(p) - (0.5 * uPoster - r);
  float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
  float aa = max(fwidth(d), 0.0001);
  float mask = r > 0.0 ? 1.0 - smoothstep(-aa, aa, d) : 1.0;
  vec2 cell = vec2(mod(vItem, uCells), floor(vItem / uCells));
  vec2 local = vec2(vUv.x, 1.0 - vUv.y);
  vec4 sampled = texture(uAtlas, (cell + uInset + local * (1.0 - 2.0 * uInset)) / uCells);
  vec3 color = sampled.rgb;
  color *= mix(1.0, 0.4 + 0.6 * abs(vFacing), uShading);
  float t = clamp((1.0 - abs(vScreenY)) / max(uFade, 0.0001), 0.0, 1.0);
  float fade = uFade > 0.0 ? t * t * t * (t * (t * 6.0 - 15.0) + 10.0) : 1.0;
  float alpha = sampled.a * mask * fade * uReveal;
  if (alpha < 0.002) discard;
  outColor = vec4(color * alpha, alpha);
}`,l={vertical:[0,1,0],horizontal:[1,0,0],diagonal:[1,1,0]},u=45*Math.PI/180,d=20,f=100,p=1,m=(e,t,n)=>Math.min(n,Math.max(t,e)),h=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},g=e=>typeof e==`string`?{image:e}:e||{image:``},_=({items:e=[],planeWidth:t=320,planeHeight:n=320,distortion:_=3,scrollEase:v=.01,cameraFov:y=45,cameraZ:b=20,gap:x,columns:S=1,columnGap:C=40,alternate:w=!0,radius:T=0,rotation:E=180,axis:D=`vertical`,speed:O=0,lean:k=0,fade:A=0,shading:j=0,wheel:M=!0,drag:N=!0,pageScroll:P=0,onItemClick:F,className:I=``,style:L})=>{let R=(0,r.useRef)(null),z=(0,r.useRef)(null),B=(0,r.useRef)(null),V={planeWidth:Math.max(10,t),planeHeight:Math.max(10,n),distortion:m(_,0,50),scrollEase:m(v,.001,1),cameraFov:m(y,10,120),cameraZ:Math.max(1,b),gap:x,columns:m(Math.round(S),1,8),columnGap:Math.max(0,C),alternate:w,radius:Math.max(0,T),rotation:E,axis:l[D]?D:`vertical`,speed:O,lean:m(k,0,2),fade:m(A,0,1),shading:m(j,0,1),wheel:M,drag:N,pageScroll:P},H=(0,r.useRef)(V);H.current=V;let U=(0,r.useRef)(e);U.current=e;let W=(0,r.useRef)(F);return W.current=F,(0,r.useEffect)(()=>{let e=R.current,t=z.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!0});if(!e||!t||!n)return;let r=h(n,n.VERTEX_SHADER,s),i=h(n,n.FRAGMENT_SHADER,c),a=n.createProgram();if(!r||!i||!a||(n.attachShader(a,r),n.attachShader(a,i),n.linkProgram(a),!n.getProgramParameter(a,n.LINK_STATUS)))return;n.useProgram(a);let o={};for(let e of[`uProjection`,`uCamera`,`uPoster`,`uDepth`,`uSpacing`,`uLoop`,`uColumnGap`,`uColumns`,`uScroll`,`uAlternate`,`uViewHeight`,`uRotation`,`uDistortion`,`uAxis`,`uLean`,`uAtlas`,`uCells`,`uInset`,`uRadius`,`uFade`,`uShading`,`uReveal`])o[e]=n.getUniformLocation(a,e);let _=[],v=[];for(let e=0;e<=p;e++)for(let t=0;t<=f;t++)_.push(t/f-.5,e/p-.5);for(let e=0;e<p;e++)for(let t=0;t<f;t++){let n=e*101+t;v.push(n+f+1,n,n+f+2,n,n+1,n+f+2)}let y=n.createVertexArray();n.bindVertexArray(y);let b=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,b),n.bufferData(n.ARRAY_BUFFER,new Float32Array(_),n.STATIC_DRAW);let x=n.getAttribLocation(a,`aPosition`);n.enableVertexAttribArray(x),n.vertexAttribPointer(x,2,n.FLOAT,!1,0,0);let S=n.createBuffer();n.bindBuffer(n.ELEMENT_ARRAY_BUFFER,S),n.bufferData(n.ELEMENT_ARRAY_BUFFER,new Uint16Array(v),n.STATIC_DRAW);let C=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,C);let w=n.getAttribLocation(a,`aPoster`);n.enableVertexAttribArray(w),n.vertexAttribPointer(w,4,n.FLOAT,!1,0,0),n.vertexAttribDivisor(w,1),n.bindVertexArray(null);let T=n.createTexture();n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,T),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR_MIPMAP_LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,1,1,0,n.RGBA,n.UNSIGNED_BYTE,new Uint8Array([0,0,0,0])),n.uniform1i(o.uAtlas,0);let E=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,D={canvas:document.createElement(`canvas`),cells:1,cell:512,images:[],aspect:0,dirty:!1},O={active:!1,id:-1,origin:0,startY:0,startX:0,start:0},k={width:1,height:1,dpr:1,scroll:0,target:0,velocity:0,lean:0,reveal:0,slots:0,count:0,layoutKey:``,pageY:window.scrollY},A=0,j=0,M=!0,N=!0,P=0,F=()=>{let e=H.current,t=e.cameraFov*Math.PI/180,n=k.height/(2*Math.tan(u/2)*d),r=e.cameraZ*n;return{fov:t,unit:n,spacing:e.planeHeight+(e.gap??5*n),distance:r,scale:2*r*Math.tan(t/2)/k.height}},I=()=>{let e=H.current,t=U.current,{spacing:r,scale:i}=F(),a=Math.max(t.length,Math.ceil((k.height*i+e.planeHeight)/r)+1),o=[a,e.columns,t.length].join(`|`);if(o===k.layoutKey)return;k.layoutKey=o,k.slots=a,k.count=a*e.columns;let s=Math.max(1,t.length),c=new Float32Array(k.count*4);for(let t=0;t<e.columns;t++)for(let e=0;e<a;e++)c.set([t,e,(e+t*2)%s,0],(t*a+e)*4);n.bindBuffer(n.ARRAY_BUFFER,C),n.bufferData(n.ARRAY_BUFFER,c,n.STATIC_DRAW)},L=()=>{let e=H.current,t=e.planeWidth/e.planeHeight,n=D.canvas.getContext(`2d`);n&&(D.aspect=t,n.clearRect(0,0,D.canvas.width,D.canvas.height),D.images.forEach((e,r)=>{if(!e)return;let i=D.cell,a=e.naturalWidth,o=e.naturalHeight;a/o>t?a=o*t:o=a/t;let s=r%D.cells*i,c=Math.floor(r/D.cells)*i;n.drawImage(e,(e.naturalWidth-a)/2,(e.naturalHeight-o)/2,a,o,s,c,i,i)}),D.dirty=!0)},V=()=>{D.dirty=!1,n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,T),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,D.canvas),n.generateMipmap(n.TEXTURE_2D)},ee=e=>{let t=++P,n=e.map(g),r=Math.max(1,n.length);D.cells=Math.ceil(Math.sqrt(r)),D.cell=m(Math.floor(4096/D.cells),128,1024),D.canvas.width=D.cells*D.cell,D.canvas.height=D.cells*D.cell,D.images=n.map(()=>null),L(),k.layoutKey=``,n.forEach((e,n)=>{let r=new Image;r.crossOrigin=`anonymous`,r.decoding=`async`,r.onload=()=>{N&&t===P&&(D.images[n]=r,L(),q())},r.src=e.image||``}),q()},te=(e,n)=>{let r=H.current,i=t.getBoundingClientRect(),{spacing:a,scale:o}=F(),s=(e-i.left-i.width/2)*o,c=(i.height/2-(n-i.top))*o,l=k.slots*a;for(let e=0;e<r.columns;e++){let t=r.alternate&&e%2==1?-1:1,n=(e-(r.columns-1)/2)*(r.planeWidth+r.columnGap);if(!(Math.abs(s-n)>r.planeWidth/2))for(let n=0;n<k.slots;n++){let i=((-l/2+(n+.5)*a+e*.41*a-k.scroll*t+l/2)%l+l)%l-l/2;if(Math.abs(c-i)<=r.planeHeight/2)return(n+e*2)%Math.max(1,U.current.length)}}return-1},G=()=>{let e=H.current,{fov:r,unit:i,spacing:s,distance:c}=F(),u=k.width/k.height,d=1/Math.tan(r/2),f=Math.max(.5,c*.02),p=c*4,m=new Float32Array(16);m[0]=d/u,m[5]=d,m[10]=(p+f)/(f-p),m[11]=-1,m[14]=2*p*f/(f-p);let h=l[e.axis];n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.disable(n.DEPTH_TEST),n.enable(n.BLEND),n.blendFunc(n.ONE,n.ONE_MINUS_SRC_ALPHA),n.useProgram(a),n.uniformMatrix4fv(o.uProjection,!1,m),n.uniform1f(o.uCamera,c),n.uniform2f(o.uPoster,e.planeWidth,e.planeHeight),n.uniform1f(o.uDepth,i),n.uniform1f(o.uSpacing,s),n.uniform1f(o.uLoop,k.slots*s),n.uniform1f(o.uColumnGap,e.planeWidth+e.columnGap),n.uniform1f(o.uColumns,e.columns),n.uniform1f(o.uScroll,k.scroll),n.uniform1f(o.uAlternate,+!!e.alternate),n.uniform1f(o.uViewHeight,k.height),n.uniform1f(o.uRotation,e.rotation*Math.PI/180),n.uniform1f(o.uDistortion,e.distortion),n.uniform3f(o.uAxis,h[0],h[1],h[2]),n.uniform1f(o.uLean,k.lean),n.uniform1f(o.uCells,D.cells),n.uniform1f(o.uInset,1.5/D.cell),n.uniform1f(o.uRadius,e.radius),n.uniform1f(o.uFade,e.fade),n.uniform1f(o.uShading,e.shading),n.uniform1f(o.uReveal,k.reveal),n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,T),n.bindVertexArray(y),n.drawElementsInstanced(n.TRIANGLES,v.length,n.UNSIGNED_SHORT,0,k.count),n.bindVertexArray(null)},K=e=>{if(A=0,!N||!M)return;let t=H.current,n=j?Math.min(.05,(e-j)/1e3):1/60;j=e,I(),D.aspect!==t.planeWidth/t.planeHeight&&L(),D.dirty&&V(),k.reveal=Math.min(1,k.reveal+n/(E?.01:.6)),!O.active&&!E&&(k.target-=t.speed*n);let r=k.scroll;k.scroll+=(k.target-k.scroll)*(1-(1-t.scrollEase)**(n*60)),k.velocity+=((k.scroll-r)/n-k.velocity)*(1-Math.exp(-n*8));let i=E?0:m(-k.velocity*t.lean*6e-4,-.5,.5);k.lean+=(i-k.lean)*(1-Math.exp(-n*6)),G(),t.speed!==0||Math.abs(k.target-k.scroll)>.05||Math.abs(k.lean)>5e-4||k.reveal<1||D.dirty?A=requestAnimationFrame(K):j=0},q=()=>{!A&&N&&M&&(A=requestAnimationFrame(K))},J=e=>{if(!H.current.wheel)return;e.preventDefault();let t=e.deltaMode===1?16:e.deltaMode===2?k.height:1;k.target+=e.deltaY*t*.01*F().unit,q()},Y=e=>{(e.pointerType!==`mouse`||e.button===0)&&(O.startX=e.clientX,O.startY=e.clientY,O.start=performance.now(),H.current.drag&&(t.setPointerCapture?.(e.pointerId),O.active=!0,O.id=e.pointerId,O.origin=k.scroll,q()))},X=e=>{O.active&&e.pointerId===O.id&&(k.target=O.origin+(O.startY-e.clientY)*.1*F().unit,q())},Z=e=>{let n=Math.hypot(e.clientX-O.startX,e.clientY-O.startY)<6&&performance.now()-O.start<450;if(O.active&&e.pointerId===O.id&&(O.active=!1,t.releasePointerCapture?.(e.pointerId)),n&&W.current){let t=te(e.clientX,e.clientY);t>=0&&W.current(g(U.current[t]),t)}q()},Q=()=>{let e=H.current.pageScroll,t=window.scrollY;e&&(k.target+=(t-k.pageY)*e,q()),k.pageY=t},$=()=>{k.dpr=Math.min(window.devicePixelRatio||1,2),k.width=Math.max(1,e.clientWidth),k.height=Math.max(1,e.clientHeight),t.width=Math.round(k.width*k.dpr),t.height=Math.round(k.height*k.dpr),k.layoutKey=``,I(),G(),q()};B.current={loadItems:ee,wake:q},t.addEventListener(`wheel`,J,{passive:!1}),t.addEventListener(`pointerdown`,Y),t.addEventListener(`pointermove`,X),t.addEventListener(`pointerup`,Z),t.addEventListener(`pointercancel`,Z),window.addEventListener(`scroll`,Q,{passive:!0});let ne=new ResizeObserver($);ne.observe(e);let re=new IntersectionObserver(e=>{M=e.some(e=>e.isIntersecting),M&&(j=0,q())});return re.observe(e),$(),()=>{N=!1,cancelAnimationFrame(A),B.current=null,t.removeEventListener(`wheel`,J),t.removeEventListener(`pointerdown`,Y),t.removeEventListener(`pointermove`,X),t.removeEventListener(`pointerup`,Z),t.removeEventListener(`pointercancel`,Z),window.removeEventListener(`scroll`,Q),ne.disconnect(),re.disconnect(),n.deleteTexture(T),n.deleteBuffer(b),n.deleteBuffer(S),n.deleteBuffer(C),n.deleteVertexArray(y),n.deleteProgram(a),n.deleteShader(r),n.deleteShader(i)}},[]),(0,r.useEffect)(()=>{B.current?.loadItems(e)},[e]),(0,r.useEffect)(()=>{B.current?.wake()}),(0,i.jsx)(`div`,{ref:R,className:`${a}${I?` ${I}`:``}`,style:L,children:(0,i.jsx)(`canvas`,{ref:z,className:o,style:{touchAction:N?`none`:`auto`,cursor:N?void 0:`default`}})})};export{_ as default};