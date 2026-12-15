import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=` .'\`^",:;Il!i~+_-?][}{1)(|/tfjrxnuvczXYUJCLQ0OZmwqpdbkhao*#MW&8%B@$`,o=`'IBM Plex Mono', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace`,s=40,c=64,l=256,u=4,d=`#version 300 es
in vec2 position;
void main() {
  gl_Position = vec4(position, 0.0, 1.0);
}`,f=`#version 300 es
precision highp float;
#define RIPPLES ${u}
uniform sampler2D uText;
uniform sampler2D uGlyphs;
uniform vec2 uSize;
uniform vec2 uCell;
uniform float uGlyphCount;
uniform float uTextAspect;
uniform float uPlaneHeight;
uniform vec2 uTilt;
uniform float uTime;
uniform float uWaves;
uniform float uWaveSpeed;
uniform float uChroma;
uniform float uBlocks;
uniform vec3 uColors[3];
uniform float uHue;
uniform vec2 uPointer;
uniform float uHover;
uniform float uScramble;
uniform vec4 uRipples[RIPPLES];
uniform float uIntro;
uniform float uLight;
uniform float uReady;
out vec4 fragColor;

float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

vec3 hueRotate(vec3 color, float angle) {
  const vec3 axis = vec3(0.57735);
  float c = cos(angle);
  return color * c + cross(axis, color) * sin(angle) + axis * dot(axis, color) * (1.0 - c);
}

vec4 scene(vec2 pixel) {
  vec2 ndc = vec2(pixel.x / uSize.x * 2.0 - 1.0, 1.0 - pixel.y / uSize.y * 2.0);
  float tanHalf = 0.41421356;
  vec3 dir = normalize(vec3(ndc.x * tanHalf * uSize.x / uSize.y, ndc.y * tanHalf, -1.0));
  vec3 origin = vec3(0.0, 0.0, 30.0);
  float cx = cos(uTilt.x);
  float sx = sin(uTilt.x);
  float cy = cos(uTilt.y);
  float sy = sin(uTilt.y);
  mat3 rotation = mat3(1.0, 0.0, 0.0, 0.0, cx, sx, 0.0, -sx, cx) * mat3(cy, 0.0, -sy, 0.0, 1.0, 0.0, sy, 0.0, cy);
  vec3 normal = rotation * vec3(0.0, 0.0, 1.0);
  float facing = dot(dir, normal);
  if (abs(facing) < 0.0001) return vec4(0.0);
  vec3 hit = origin + dir * (-dot(origin, normal) / facing);
  vec3 local = transpose(rotation) * hit;
  float planeHeight = 24.8528 * uPlaneHeight;
  float planeWidth = planeHeight * uTextAspect;
  float wave = 5.0 * sin(uTime * uWaveSpeed);
  local.x -= sin(wave + local.y) * 0.5 * uWaves;
  local.y -= cos(wave) * 0.15 * uWaves;
  local.xy /= 1.0 + sin(wave + local.x) * uWaves / 30.0;
  vec2 uv = vec2(local.x / planeWidth + 0.5, 0.5 - local.y / planeHeight);
  float t = sin(uTime);
  float red = texture(uText, uv + cos(t + uv.x) * 0.01 * uChroma).r;
  float green = texture(uText, uv + clamp(tan(uv.x - t * 0.5), -3.0, 3.0) * 0.01 * uChroma).g;
  float blue = texture(uText, uv - cos(t * 3.0 + uv.y) * 0.01 * uChroma).b;
  vec4 base = texture(uText, uv);
  float inside = step(0.0, uv.x) * step(uv.x, 1.0) * step(0.0, uv.y) * step(uv.y, 1.0);
  return vec4(red, green, blue, base.a) * inside;
}

void main() {
  vec2 pixel = vec2(gl_FragCoord.x, uSize.y - gl_FragCoord.y);
  vec2 cell = floor(pixel / uCell);
  vec2 local = fract(pixel / uCell);
  vec2 center = (cell + 0.5) * uCell;
  float tick = floor(uTime * 18.0);

  float ring = 0.0;
  vec2 push = vec2(0.0);
  for (int i = 0; i < RIPPLES; i++) {
    vec4 ripple = uRipples[i];
    if (ripple.w <= 0.0) continue;
    float radius = ripple.z * max(uSize.x, uSize.y) * 0.75;
    float gap = abs(distance(center, ripple.xy) - radius);
    float band = max(uCell.y * 3.0, 24.0);
    float strength = (1.0 - smoothstep(0.0, 1.2, ripple.z)) * (1.0 - smoothstep(0.0, band, gap));
    ring = max(ring, strength);
    push += normalize(center - ripple.xy + 0.001) * strength * uCell.y * 1.5;
  }

  vec4 base = scene(center - push);
  float content = step(0.02, base.a);
  float gray = clamp(dot(base.rgb, vec3(0.3, 0.6, 0.1)), 0.0, 1.0);
  float index = content > 0.0 ? max(1.0, floor(gray * (uGlyphCount - 1.0) + 0.5)) : 0.0;
  float randomGlyph = 1.0 + floor(hash(cell * 1.7 + tick * 0.37) * (uGlyphCount - 1.0));

  float reach = uSize.y * 0.18 * (0.5 + uScramble);
  float scramble = uHover * uScramble * (1.0 - smoothstep(reach * 0.35, reach, distance(center, uPointer)));
  if (content > 0.0 && hash(cell + tick * 7.13) < scramble * 0.8) index = randomGlyph;
  if (hash(cell + tick * 3.1) < ring) index = randomGlyph;
  float decoding = step(hash(cell * 0.37 + 2.1), uIntro);
  if (content > 0.0 && decoding > 0.0) index = randomGlyph;

  float mask = texture(uGlyphs, vec2((index + local.x) / uGlyphCount, local.y)).a;
  float glyphAlpha = mask * max(content * (1.0 - decoding * 0.35), ring * 0.75);

  float spread = length((pixel - uSize * 0.5) / (uSize * 0.5)) * 0.7071;
  vec3 tint = mix(mix(uColors[0], uColors[1], smoothstep(0.0, 0.5, spread)), uColors[2], smoothstep(0.5, 1.0, spread));
  float blockAlpha = base.a * uBlocks * (1.0 - uIntro);
  vec3 under = base.rgb * blockAlpha;
  vec3 color = mix(under, abs(tint - under), glyphAlpha);
  float alpha = max(blockAlpha, glyphAlpha) * uReady;
  color = clamp(hueRotate(color, uHue), 0.0, 1.0) * uReady;
  if (uLight > 0.5) color = vec3(alpha) - color;
  fragColor = vec4(color, alpha);
}`,p=(e,t,n)=>Math.min(n,Math.max(t,e)),m=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},h=e=>{let t=document.createElement(`canvas`).getContext(`2d`);if(!t)return[1,1,1];t.fillStyle=`#ffffff`,t.fillStyle=e;let n=String(t.fillStyle);if(n.startsWith(`#`)){let e=parseInt(n.slice(1,7),16);return[(e>>16&255)/255,(e>>8&255)/255,(e&255)/255]}let r=n.match(/[\d.]+/g)?.map(Number)??[255,255,255];return[r[0]/255,r[1]/255,r[2]/255]},g=(e,t,n,r)=>{let i=document.createElement(`canvas`),a=i.getContext(`2d`);if(!a)return null;let o=`${n} ${l}px ${t}`;a.font=o;let s=Math.max(l*.6,a.measureText(e||` `).width);return i.width=Math.ceil(s+l*.3),i.height=Math.ceil(l*1.3),a.font=o,a.fillStyle=r,a.textAlign=`center`,a.textBaseline=`middle`,a.fillText(e,i.width/2,i.height/2),i},_=(e,t)=>{let n=document.createElement(`canvas`),r=n.getContext(`2d`);return r?(n.width=e.length*s,n.height=c,r.font=`500 ${c*.74}px ${t}`,r.fillStyle=`#ffffff`,r.textAlign=`center`,r.textBaseline=`middle`,Array.from(e).forEach((e,t)=>{r.fillText(e,t*s+s/2,34.56)}),n):null};function v({text:e=`Hey!`,asciiFontSize:t=8,charset:n=a,fontFamily:s=o,fontWeight:u=600,textColor:v=`#fdf9f3`,colors:y=[`#ff6188`,`#fc9867`,`#ffd866`],textScale:b=1,blocks:x=.9,waves:S=1,waveSpeed:C=1,chroma:w=1,tilt:T=1,hueShift:E=1,scramble:D=.6,clickRipple:O=!0,intro:k=!0,idle:A=!0,interactive:j=!0,theme:M=`dark`,className:N=``,style:P}){let F=(0,r.useRef)(null),I=(0,r.useRef)(null),L=(0,r.useRef)(null),[R,z]=(0,r.useState)(!1),B=Array.from(n).length>1?n:a,V=(y?.length?y:[`#ffffff`]).slice(0,3),H={cellSize:Math.max(3,t),textScale:p(b,.1,3),blocks:p(x,0,1),waves:Math.max(0,S),waveSpeed:Math.max(0,C),chroma:Math.max(0,w),tilt:Math.max(0,T),hueShift:p(E,0,2),scramble:p(D,0,1),clickRipple:O,intro:k,idle:A,interactive:j,light:M===`light`,colors:[V[0],V[1]??V[0],V[2]??V[1]??V[0]]},U=(0,r.useRef)(H);return U.current=H,(0,r.useEffect)(()=>{let e=F.current,t=I.current;if(!e||!t)return;let n=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,r=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1}),i=null,a=null,o=null,s=null,c={};if(r){let e=m(r,r.VERTEX_SHADER,d),t=m(r,r.FRAGMENT_SHADER,f);if(e&&t&&(i=r.createProgram(),r.attachShader(i,e),r.attachShader(i,t),r.bindAttribLocation(i,0,`position`),r.linkProgram(i),r.deleteShader(e),r.deleteShader(t),r.getProgramParameter(i,r.LINK_STATUS)||(r.deleteProgram(i),i=null)),i){a=r.createBuffer(),r.bindBuffer(r.ARRAY_BUFFER,a),r.bufferData(r.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),r.STATIC_DRAW),r.enableVertexAttribArray(0),r.vertexAttribPointer(0,2,r.FLOAT,!1,0,0),o=r.createTexture(),s=r.createTexture();for(let e of[`uText`,`uGlyphs`,`uSize`,`uCell`,`uGlyphCount`,`uTextAspect`,`uPlaneHeight`,`uTilt`,`uTime`,`uWaves`,`uWaveSpeed`,`uChroma`,`uBlocks`,`uColors`,`uHue`,`uPointer`,`uHover`,`uScramble`,`uRipples`,`uIntro`,`uLight`,`uReady`])c[e]=r.getUniformLocation(i,e)}}if(!r||!i){z(!0);return}let l=(e,t,n)=>{r.bindTexture(r.TEXTURE_2D,e),r.pixelStorei(r.UNPACK_FLIP_Y_WEBGL,!1),r.pixelStorei(r.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),r.texImage2D(r.TEXTURE_2D,0,r.RGBA,r.RGBA,r.UNSIGNED_BYTE,t),r.generateMipmap(r.TEXTURE_2D),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MIN_FILTER,n?r.LINEAR_MIPMAP_LINEAR:r.NEAREST),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_MAG_FILTER,n?r.LINEAR:r.NEAREST),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_S,r.CLAMP_TO_EDGE),r.texParameteri(r.TEXTURE_2D,r.TEXTURE_WRAP_T,r.CLAMP_TO_EDGE)},u={ready:!1,textAspect:1,glyphCount:1,time:0,tiltX:0,tiltY:0,hue:0,hover:0,intro:0,pointerX:0,pointerY:0,targetX:0,targetY:0,inside:!1,visible:!0,ripples:[],introPlayed:!1},v=new Float32Array(16),y=new Float32Array(9),b=``,x=0,S=performance.now(),C=!0,w=(e,t,r,i,a,c)=>{let d=g(e,t,r,i),f=_(a,t);d&&f&&(l(o,d,!1),l(s,f,!0),u.textAspect=d.width/d.height,u.glyphCount=Array.from(a).length,u.ready=!0,c&&U.current.intro&&!u.introPlayed&&!n&&(u.introPlayed=!0,u.intro=1))},T=!1,E=()=>{let n=Math.min(window.devicePixelRatio||1,2),r=Math.max(1,Math.round(e.clientWidth*n)),i=Math.max(1,Math.round(e.clientHeight*n));(t.width!==r||t.height!==i)&&(t.width=r,t.height=i)},D=()=>{T=!0,k()},O=a=>{if(x=0,T&&(T=!1,E()),!C)return;let l=U.current,d=Math.min(.05,Math.max(.001,(a-S)/1e3));S=a,u.time+=n?0:d;let f=t.width/Math.max(1,e.clientWidth),p=0,m=0;l.interactive&&u.inside?(p=u.targetY*.5*l.tilt,m=u.targetX*.5*l.tilt):l.idle&&!n&&(p=Math.sin(u.time*.55)*.12*l.tilt,m=Math.sin(u.time*.4+1.3)*.2*l.tilt);let g=1-Math.exp(-d/.3);u.tiltX+=(p-u.tiltX)*g,u.tiltY+=(m-u.tiltY)*g;let _=Math.atan2(u.targetY,u.targetX),w=(l.interactive&&u.inside?_*l.hueShift:u.hue)-u.hue;w=Math.atan2(Math.sin(w),Math.cos(w)),u.hue+=w*(1-Math.exp(-d/.25)),u.hover+=((l.interactive&&u.inside?1:0)-u.hover)*(1-Math.exp(-d/.2)),u.intro>0&&(u.intro=Math.max(0,u.intro-d/1.4)),v.fill(0),u.ripples=u.ripples.filter(e=>(e.age+=d)<1.3),u.ripples.slice(-4).forEach((e,t)=>{v.set([e.x*f,e.y*f,e.age,1],t*4)});let D=t.width,k=t.height;r.viewport(0,0,D,k),r.clearColor(0,0,0,0),r.clear(r.COLOR_BUFFER_BIT),r.useProgram(i),r.activeTexture(r.TEXTURE0),r.bindTexture(r.TEXTURE_2D,o),r.uniform1i(c.uText,0),r.activeTexture(r.TEXTURE1),r.bindTexture(r.TEXTURE_2D,s),r.uniform1i(c.uGlyphs,1),r.uniform2f(c.uSize,D,k),r.uniform2f(c.uCell,l.cellSize*.62*f,l.cellSize*f),r.uniform1f(c.uGlyphCount,u.glyphCount),r.uniform1f(c.uTextAspect,u.textAspect),r.uniform1f(c.uPlaneHeight,.5*l.textScale),r.uniform2f(c.uTilt,u.tiltX,u.tiltY),r.uniform1f(c.uTime,u.time),r.uniform1f(c.uWaves,l.waves),r.uniform1f(c.uWaveSpeed,l.waveSpeed),r.uniform1f(c.uChroma,l.chroma),r.uniform1f(c.uBlocks,l.blocks);let A=l.colors.join();A!==b&&(b=A,y.set(l.colors.flatMap(h))),r.uniform3fv(c.uColors,y),r.uniform1f(c.uHue,u.hue),r.uniform2f(c.uPointer,u.pointerX*f,u.pointerY*f),r.uniform1f(c.uHover,u.hover),r.uniform1f(c.uScramble,l.scramble),r.uniform4fv(c.uRipples,v),r.uniform1f(c.uIntro,u.intro),r.uniform1f(c.uLight,+!!l.light),r.uniform1f(c.uReady,+!!u.ready),r.drawArrays(r.TRIANGLES,0,3),u.visible&&(x=requestAnimationFrame(O))},k=()=>{!x&&C&&u.visible&&(S=performance.now(),x=requestAnimationFrame(O))};L.current=(e,t,n,r,i)=>{w(e,t,n,r,i,!0),k()};let A=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;u.pointerX=r,u.pointerY=i,u.targetX=p(r/Math.max(1,n.width)*2-1,-1,1),u.targetY=p(i/Math.max(1,n.height)*2-1,-1,1)},j=e=>{A(e),u.inside=!0},M=()=>{u.inside=!1},N=e=>{let t=U.current;t.interactive&&t.clickRipple&&(A(e),u.ripples.push({x:u.pointerX,y:u.pointerY,age:0}))},P=new ResizeObserver(D);P.observe(e);let R=new IntersectionObserver(e=>{u.visible=e.some(e=>e.isIntersecting),u.visible&&k()});return R.observe(e),e.addEventListener(`pointermove`,j),e.addEventListener(`pointerdown`,N),e.addEventListener(`pointerleave`,M),D(),k(),()=>{C=!1,cancelAnimationFrame(x),L.current=null,P.disconnect(),R.disconnect(),e.removeEventListener(`pointermove`,j),e.removeEventListener(`pointerdown`,N),e.removeEventListener(`pointerleave`,M),r.deleteTexture(o),r.deleteTexture(s),r.deleteBuffer(a),r.deleteProgram(i)}},[]),(0,r.useEffect)(()=>{let t=!1,n=()=>{t||L.current?.(e,s,u,v,B)};n();let r=document.fonts;return r?.load&&Promise.all([r.load(`${u} ${l}px ${s}`,e||`A`),r.load(`500 ${c}px ${s}`,B)]).catch(()=>null).then(n),r?.addEventListener?.(`loadingdone`,n),()=>{t=!0,r?.removeEventListener?.(`loadingdone`,n)}},[e,s,u,v,B]),(0,i.jsxs)(`div`,{ref:F,className:`absolute inset-0 touch-pan-y${N?` ${N}`:``}`,style:P,"aria-label":e,role:`img`,children:[(0,i.jsx)(`canvas`,{ref:I,className:`absolute inset-0 block h-full w-full`}),R&&(0,i.jsx)(`div`,{style:{position:`absolute`,inset:0,display:`flex`,alignItems:`center`,justifyContent:`center`,fontFamily:s,fontWeight:u,fontSize:`${8*b}vw`,color:v},children:e})]})}export{v as default};