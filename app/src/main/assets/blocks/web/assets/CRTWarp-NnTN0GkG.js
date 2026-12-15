import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=`relative h-full w-full overflow-hidden`,o=`absolute inset-0 block h-full w-full`,s={none:0,aperture:1,shadow:2,slot:3},c=.56,l=1.6,u=.8,d=Math.PI*2,f=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,p=`#version 300 es
precision highp float;
uniform vec2 uGrid;
uniform float uTime;
uniform float uAmplitude;
uniform float uFrequency;
uniform float uLevels;
uniform float uDecay;
uniform float uReveal;
uniform float uRise;
uniform vec4 uSeed;
uniform sampler2D uPrevious;
out vec4 outColor;

float field(vec2 uv, float t) {
  uv = (uv - 0.5) * uFrequency + 0.5;
  float f = 0.0;
  f += 0.7 * sin(0.5 * uv.x + t / 5.0 + uSeed.x);
  f += 3.0 * sin(1.6 * uv.y + t / 5.0 + uSeed.y);
  f += sin(10.0 * (uv.y * sin(t / 2.0 + uSeed.z) + uv.x * cos(t / 5.0)) + t / 2.0);
  float cx = uv.x + 0.5 * sin(t / 2.0 + uSeed.w);
  float cy = uv.y + 0.5 * cos(t / 4.0 + uSeed.x * 0.7);
  f += 0.4 * sin(sqrt(100.0 * cx * cx + 100.0 * cy * cy + 1.0) + t);
  f += 0.9 * sin(sqrt(75.0 * cx * cx + 25.0 * cy * cy + 1.0) + t);
  f -= 1.4 * sin(sqrt(256.0 * cx * cx + 25.0 * cy * cy + 1.0) + t);
  f += 0.3 * sin(0.5 * uv.y + uv.x + sin(t));
  return f;
}

void main() {
  vec2 cell = floor(gl_FragCoord.xy);
  vec2 uv = (cell + 0.5) / uGrid;
  float s = (0.5 + 0.499 * sin(field(uv, uTime) * uAmplitude)) * mix(1.0 / uLevels, 1.0, uReveal);
  float level = floor(s * uLevels) / max(uLevels - 1.0, 1.0);
  float previous = texelFetch(uPrevious, ivec2(cell), 0).r;
  float lifted = min(level, previous + uRise);
  outColor = vec4(max(lifted, previous * uDecay - 0.004), level, 0.0, 1.0);
}`,m=`#version 300 es
precision highp float;
uniform sampler2D uContent;
uniform vec2 uSize;
out vec4 outColor;

void main() {
  float v = texture(uContent, gl_FragCoord.xy / uSize).r;
  outColor = vec4(v * v, 0.0, 0.0, 1.0);
}`,h=`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uSize;
uniform vec2 uDirection;
uniform float uSigma;
out vec4 outColor;

void main() {
  vec2 uv = gl_FragCoord.xy / uSize;
  float stride = max(uSigma * 0.55, 0.5);
  float total = 0.0;
  float sum = 0.0;
  for (int i = -7; i <= 7; i++) {
    float x = float(i) * stride;
    float w = exp(-0.5 * x * x / (uSigma * uSigma));
    sum += texture(uSource, uv + uDirection * x / uSize).r * w;
    total += w;
  }
  outColor = vec4(sum / total, 0.0, 0.0, 1.0);
}`,g=`#version 300 es
precision highp float;
uniform sampler2D uContent;
uniform sampler2D uGlow;
uniform vec2 uGrid;
uniform vec2 uResolution;
uniform float uPixel;
uniform float uTime;
uniform vec3 uColor;
uniform vec3 uBackground;
uniform float uOpaque;
uniform float uLight;
uniform float uLines;
uniform float uScanline;
uniform float uCurve;
uniform float uCorners;
uniform int uMaskType;
uniform float uMask;
uniform float uBloom;
uniform float uBrightness;
uniform float uNoise;
uniform float uFlicker;
uniform float uInterference;
uniform float uVignette;
uniform float uShift;
uniform float uWarm;
uniform float uFocus;
uniform float uStatic;
uniform float uRoll;
uniform float uTear;
uniform float uGain;
uniform vec4 uMagnet;
uniform float uPurity;
out vec4 outColor;

float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

vec2 curve(vec2 uv) {
  if (uCurve <= 0.0) return uv;
  vec2 p = (uv - 0.5) * 2.0;
  float corner = uCurve / sqrt(max(uCurve * uCurve - 2.0, 0.001));
  p = uCurve * p / sqrt(max(uCurve * uCurve - dot(p, p), 0.001));
  p /= corner;
  return p * 0.5 + 0.5;
}

float lineValue(float x, float y) {
  if (x < 0.0 || x > 1.0 || y < 0.0 || y > 1.0) return 0.0;
  float cx = x * uGrid.x - 0.5;
  float c0 = floor(cx);
  int row = int(clamp(floor(y * uGrid.y), 0.0, uGrid.y - 1.0));
  float a = texelFetch(uContent, ivec2(int(clamp(c0, 0.0, uGrid.x - 1.0)), row), 0).r;
  float b = texelFetch(uContent, ivec2(int(clamp(c0 + 1.0, 0.0, uGrid.x - 1.0)), row), 0).r;
  float soft = mix(0.5, 0.14, uFocus);
  return pow(mix(a, b, smoothstep(0.5 - soft, 0.5 + soft, cx - c0)), 1.25);
}

float beam(vec2 uv) {
  float ly = uv.y * uLines - 0.5;
  float r0 = floor(ly);
  float f = ly - r0;
  float a = lineValue(uv.x, (r0 + 0.5) / uLines);
  float b = lineValue(uv.x, (r0 + 1.5) / uLines);
  float nearest = f < 0.5 ? a : b;
  float sa = mix(0.16, 0.34, sqrt(a));
  float sb = mix(0.16, 0.34, sqrt(b));
  float lit = a * exp(-0.5 * f * f / (sa * sa)) + b * exp(-0.5 * (1.0 - f) * (1.0 - f) / (sb * sb));
  return mix(nearest, lit * 1.18, uScanline * mix(0.3, 1.0, uFocus));
}

vec3 maskAt(vec2 px) {
  if (uMaskType == 0 || uMask <= 0.0) return vec3(1.0);
  float size = max(1.0, floor(uPixel + 0.5));
  vec2 q = floor(px / size);
  float low = 1.0 - uMask;
  vec3 m = vec3(low);
  float column = q.x;
  if (uMaskType == 2) column += mod(floor(q.y / 2.0), 2.0) * 1.5;
  int stripe = int(mod(floor(column), 3.0));
  if (stripe == 0) m.r = 1.0;
  else if (stripe == 1) m.g = 1.0;
  else m.b = 1.0;
  if (uMaskType == 2 && mod(q.y, 2.0) > 0.5) m *= mix(1.0, 0.72, uMask);
  if (uMaskType == 3) {
    float slot = mod(q.y + mod(floor(q.x / 3.0), 2.0) * 2.0, 4.0);
    if (slot < 1.0) m *= mix(1.0, 0.45, uMask);
  }
  return m / sqrt((1.0 + 2.0 * low) / 3.0);
}

vec3 phosphor(vec3 cov) {
  float peak = max(max(uColor.r, uColor.g), max(uColor.b, 0.001));
  vec3 weight = 1.0 - uColor / peak;
  return uColor * cov * pow(max(cov, vec3(0.0001)), 0.7 * weight);
}

void main() {
  vec2 frag = gl_FragCoord.xy / uResolution;
  float aspect = uResolution.x / uResolution.y;
  vec2 uv = curve(frag);
  float shape = 1.0;
  if (uCorners > 0.0) {
    float margin = uCorners * 0.035;
    float radius = uCorners * 0.1;
    vec2 p = (uv - 0.5) * vec2(aspect, 1.0);
    vec2 box = (0.5 - margin) * vec2(aspect, 1.0);
    vec2 q = abs(p) - box + radius;
    float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float aa = max(fwidth(sd), 0.0005);
    shape = (1.0 - smoothstep(-aa, aa, sd)) * mix(1.0, smoothstep(0.0, 0.06, -sd), 0.35);
    uv = (uv - 0.5) / (1.0 - 2.0 * margin) + 0.5;
  }
  float rolling = step(0.0001, abs(uRoll));
  uv.y += uRoll;
  float wrapped = fract(uv.y);
  uv.y = mix(uv.y, wrapped, rolling);
  float offset = fract(uRoll);
  float reach = smoothstep(0.0, 0.08, min(offset, 1.0 - offset));
  float blank = mix(1.0, smoothstep(0.0, 0.05, wrapped) * smoothstep(1.0, 0.95, wrapped), rolling * reach);

  float line = floor(uv.y * uLines);
  float tick = floor(uTime * 30.0);
  uv.x += uTear * (sin(uv.y * 21.0 + uTime * 37.0) * 0.6 + hash(vec2(line, tick)) - 0.5) * 0.05;
  uv.x += uInterference * 0.003 * (hash(vec2(line * 0.37, floor(uTime * 24.0))) - 0.5);

  vec2 dp = (frag - uMagnet.xy) * vec2(aspect, 1.0);
  float fall = exp(-dot(dp, dp) / max(uMagnet.w * uMagnet.w, 0.0001));
  vec2 swirl = vec2(-dp.y, dp.x) / vec2(aspect, 1.0) * fall * uMagnet.z * 0.5;
  vec3 spread = mix(vec3(0.85), vec3(1.0, 0.6, 0.2), uPurity);

  vec3 level = vec3(
    beam(uv + swirl * spread.r + vec2(uShift, 0.0)),
    beam(uv + swirl * spread.g),
    beam(uv + swirl * spread.b - vec2(uShift, 0.0))
  );

  float turn = uTime * 0.35;
  vec2 axis = vec2(cos(turn), sin(turn));
  float lobe = dot(dp, axis) / max(uMagnet.w, 0.0001);
  float side = dot(dp, vec2(-axis.y, axis.x)) / max(uMagnet.w, 0.0001);
  vec3 purity = vec3(lobe, -0.35 * lobe + 0.6 * side, -lobe);
  level *= 1.0 + uPurity * fall * uMagnet.z * 0.9 * purity;

  float glow = texture(uGlow, uv).r * uBloom;
  float hum = 1.0 - uInterference * 0.24 * smoothstep(0.2, 1.0, 0.5 + 0.5 * sin((frag.y - uTime * 0.09) * 6.2831853));
  float flick = 1.0 + uFlicker * 0.1 * (hash(vec2(floor(uTime * 60.0), 7.3)) - 0.5);
  float grain = hash(gl_FragCoord.xy + fract(uTime) * 173.0) - 0.5;
  vec2 v = frag - 0.5;
  float vignette = mix(1.0, smoothstep(0.0, 1.0, clamp(1.0 - dot(v, v) * 2.0, 0.0, 1.0)), uVignette);
  float gain = uBrightness * hum * flick * vignette * blank * uGain * uWarm;

  float noise = hash(floor(gl_FragCoord.xy / (uPixel * 1.5)) + fract(uTime * 13.7) * 91.0);
  level = mix(level, vec3(noise * noise * 1.15), uStatic);
  level *= gain * (1.0 + grain * uNoise * 2.0);
  level *= maskAt(gl_FragCoord.xy);
  glow *= gain * shape * (1.0 + 0.6 * (1.0 - uFocus));
  level *= shape;

  vec3 color;
  float alpha;
  if (uLight < 0.5) {
    vec3 cov = clamp(level, 0.0, 1.0);
    vec3 light = phosphor(cov) + uColor * glow * 0.5 * (1.0 - cov);
    vec3 excess = max(level - 1.1, 0.0);
    light += (1.0 - light) * (1.0 - exp(-excess * 0.6));
    light = clamp(light, 0.0, 1.0);
    color = uBackground + light * (1.0 - uBackground);
    alpha = max(max(light.r, light.g), light.b);
    if (uOpaque < 0.5) color = light;
  } else {
    vec3 cov = clamp(level * 0.86, 0.0, 0.88);
    cov += clamp(glow * 0.12, 0.0, 0.2) * (1.0 - cov);
    color = mix(uBackground, uColor, cov);
    alpha = max(max(cov.r, cov.g), cov.b);
    if (uOpaque < 0.5) color = uColor * cov;
  }
  outColor = uOpaque > 0.5 ? vec4(color, 1.0) : vec4(color, alpha);
}`,_=(e,t,n)=>Math.min(n,Math.max(t,e)),v=e=>e*e*(3-2*e),y=e=>e<.5?4*e*e*e:1-(-2*e+2)**3/2,b=null,x=(e,t)=>{if(e===`transparent`)return null;if(typeof document>`u`||(b||(b=document.createElement(`canvas`).getContext(`2d`)),!b))return t;b.fillStyle=`#000000`,b.fillStyle=e;let n=b.fillStyle;if(n.startsWith(`#`)){let e=parseInt(n.slice(1),16);return[(e>>16&255)/255,(e>>8&255)/255,(e&255)/255]}let r=/rgba?\(([\d.]+),\s*([\d.]+),\s*([\d.]+)(?:,\s*([\d.]+))?/.exec(n);return r?r[4]!==void 0&&Number(r[4])===0?null:[Number(r[1])/255,Number(r[2])/255,Number(r[3])/255]:t},S=e=>{let t=Math.sin(e*12.9898+1.7)*43758.5453,n=Math.sin(e*78.233+4.1)*24634.6345,r=Math.sin(e*37.719+2.9)*17431.7731,i=Math.sin(e*91.113+.3)*31337.1337,a=e=>(e-Math.floor(e))*d;return e===0?[0,0,0,0]:[a(t),a(n),a(r),a(i)]},C=e=>e>=l?[1,1,1]:[v(_(e/l,0,1)),v(_(e/.6,0,1)),v(_((e-.15)/1.4500000000000002,0,1))],w=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},T=(e,t,n)=>{let r=w(e,e.VERTEX_SHADER,f),i=w(e,e.FRAGMENT_SHADER,t);if(!r||!i)return null;let a=e.createProgram();if(!a)return null;if(e.attachShader(a,r),e.attachShader(a,i),e.bindAttribLocation(a,0,`aPosition`),e.linkProgram(a),e.deleteShader(r),e.deleteShader(i),!e.getProgramParameter(a,e.LINK_STATUS))return e.deleteProgram(a),null;let o={};return n.forEach(t=>{o[t]=e.getUniformLocation(a,t)}),{program:a,uniforms:o}},E=(e,t,n)=>{let r=e.createTexture();e.bindTexture(e.TEXTURE_2D,r),e.texImage2D(e.TEXTURE_2D,0,e.RGBA8,t,n,0,e.RGBA,e.UNSIGNED_BYTE,null),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_MIN_FILTER,e.LINEAR),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_MAG_FILTER,e.LINEAR),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_WRAP_S,e.CLAMP_TO_EDGE),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_WRAP_T,e.CLAMP_TO_EDGE);let i=e.createFramebuffer();return e.bindFramebuffer(e.FRAMEBUFFER,i),e.framebufferTexture2D(e.FRAMEBUFFER,e.COLOR_ATTACHMENT0,e.TEXTURE_2D,r,0),e.clearColor(0,0,0,1),e.clear(e.COLOR_BUFFER_BIT),{texture:r,framebuffer:i,width:t,height:n}},D=(e,t)=>{t&&(e.deleteTexture(t.texture),e.deleteFramebuffer(t.framebuffer))},O=()=>typeof window<`u`&&(window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1);function k({color:e=`#c755f7`,backgroundColor:t=`#120f17`,lightMode:n=!1,speed:f=.5,variation:v=0,waveAmplitude:b=.3,waveFrequency:w=2.5,levels:k=3,columns:A=80,persistence:j=.4,curvature:M=.25,corners:N=0,scanlineStrength:P=.6,scanlineFrequency:F=200,mask:I=`aperture`,maskStrength:L=.3,bloom:R=1.5,bloomRadius:z=1,rgbShift:B=.003,noise:V=.1,flicker:H=.15,interference:U=.2,vignette:W=.3,brightness:G=1,intro:K=!0,mouseReact:q=!0,mouseStrength:J=.5,changeOnClick:Y=!0,dpr:X=2,fps:ee=60,paused:te=!1,className:ne=``,style:re}){let Z=(0,r.useRef)(null),Q={ink:(0,r.useMemo)(()=>x(e,[.78,.33,.97])??[.78,.33,.97],[e]),paper:(0,r.useMemo)(()=>x(t,[.07,.06,.09]),[t]),lightMode:n,speed:f,variation:v,amplitude:Math.max(0,b)/.28,frequency:Math.max(.01,w)/2.2,levels:_(Math.round(k),2,12),columns:_(Math.round(A),8,400),persistence:_(j,0,.98),curve:M>.001?1.1+.42/M:0,corners:_(N,0,1),scanline:_(P,0,1),lines:_(F,20,1200),mask:s[I]??0,maskStrength:_(L,0,1),bloom:Math.max(0,R),bloomRadius:Math.max(.05,z),rgbShift:B,noise:Math.max(0,V),flicker:Math.max(0,H),interference:Math.max(0,U),vignette:_(W,0,1),brightness:Math.max(0,G),intro:K,mouseReact:q,mouseStrength:Math.max(0,J),changeOnClick:Y,dpr:Math.max(.5,X),fps:Math.max(1,ee),paused:te},$=(0,r.useRef)(Q);return $.current=Q,(0,r.useEffect)(()=>{let e=Z.current;if(!e)return;let t=document.createElement(`canvas`);t.className=o,e.appendChild(t);let n=t.getContext(`webgl2`,{alpha:!0,antialias:!1,depth:!1,stencil:!1,premultipliedAlpha:!0,powerPreference:`high-performance`});if(!n){t.remove();return}let r=T(n,p,[`uGrid`,`uTime`,`uAmplitude`,`uFrequency`,`uLevels`,`uDecay`,`uReveal`,`uRise`,`uSeed`,`uPrevious`]),i=T(n,m,[`uContent`,`uSize`]),a=T(n,h,[`uSource`,`uSize`,`uDirection`,`uSigma`]),s=T(n,g,`uContent.uGlow.uGrid.uResolution.uPixel.uTime.uColor.uBackground.uOpaque.uLight.uLines.uScanline.uCurve.uCorners.uMaskType.uMask.uBloom.uBrightness.uNoise.uFlicker.uInterference.uVignette.uShift.uWarm.uFocus.uStatic.uRoll.uTear.uGain.uMagnet.uPurity`.split(`.`));if(!r||!i||!a||!s){t.remove();return}let f=n.createVertexArray();n.bindVertexArray(f);let v=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,v),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let b={width:1,height:1,pixel:1,grid:[0,0],cells:[null,null],glows:[null,null],flip:0,time:0,clock:0,last:0,frame:0,raf:0,visible:!1,introAt:-1,flipAt:-1,flipped:!0,channel:0,pointer:[.5,.5],magnet:[.5,.5,0,0,0],magnetGoal:0,lost:!1,quiet:0,seen:null},x=()=>{let e=$.current.columns,t=_(Math.round(e*c*b.height/Math.max(b.width,1)),4,300);(e!==b.grid[0]||t!==b.grid[1])&&(b.cells.forEach(e=>D(n,e)),b.cells=[E(n,e,t),E(n,e,t)],b.grid=[e,t]);let r=Math.max(1,Math.round(b.width/4)),i=Math.max(1,Math.round(b.height/4)),a=b.glows[0];a&&a.width===r&&a.height===i||(b.glows.forEach(e=>D(n,e)),b.glows=[E(n,r,i),E(n,r,i)])},w=()=>{let n=$.current,r=Math.min(window.devicePixelRatio||1,n.dpr),i=Math.max(1,Math.round(e.clientWidth*r)),a=Math.max(1,Math.round(e.clientHeight*r));b.pixel=r,(i!==b.width||a!==b.height)&&(b.quiet=0,b.width=i,b.height=a,t.width=i,t.height=a)},k=(e,t,r)=>{n.bindFramebuffer(n.FRAMEBUFFER,e?e.framebuffer:null),n.viewport(0,0,t,r),n.drawArrays(n.TRIANGLES,0,3)},A=(e,t,r)=>{n.activeTexture(n.TEXTURE0+e),n.bindTexture(n.TEXTURE_2D,t),n.uniform1i(r,e)},j=(e,t)=>{let o=$.current;x();let[c,l]=b.grid,d=S(o.variation+b.channel),f=b.introAt<0?0:b.clock-b.introAt,[p,m,h]=o.intro&&!t?C(f):[1,1,1],g=b.cells[b.flip],v=b.cells[1-b.flip],[w,T]=b.glows;if(!g||!v||!w||!T)return;n.useProgram(r.program),n.uniform2f(r.uniforms.uGrid,c,l),n.uniform1f(r.uniforms.uTime,b.time),n.uniform1f(r.uniforms.uAmplitude,o.amplitude),n.uniform1f(r.uniforms.uFrequency,o.frequency),n.uniform1f(r.uniforms.uLevels,o.levels),n.uniform1f(r.uniforms.uDecay,t?0:o.persistence**(e*60)),n.uniform1f(r.uniforms.uReveal,p),n.uniform1f(r.uniforms.uRise,p<1?e/.22:1),n.uniform4f(r.uniforms.uSeed,d[0],d[1],d[2],d[3]),A(0,g.texture,r.uniforms.uPrevious),k(v,c,l),b.flip=1-b.flip,n.useProgram(i.program),n.uniform2f(i.uniforms.uSize,w.width,w.height),A(0,v.texture,i.uniforms.uContent),k(w,w.width,w.height);let E=Math.max(.6,w.height/48*o.bloomRadius);n.useProgram(a.program),n.uniform2f(a.uniforms.uSize,w.width,w.height),n.uniform1f(a.uniforms.uSigma,E),n.uniform2f(a.uniforms.uDirection,1,0),A(0,w.texture,a.uniforms.uSource),k(T,T.width,T.height),n.uniform2f(a.uniforms.uDirection,0,1),A(0,T.texture,a.uniforms.uSource),k(w,w.width,w.height);let D=0,O=0,j=0,M=1;if(b.flipAt>=0){let e=b.clock-b.flipAt;if(!b.flipped&&e>=.22&&(b.flipped=!0,b.channel+=1),e>=u)b.flipAt=-1;else{let t=e/u;D=y(t),O=Math.sin(Math.PI*_(e/.5,0,1))*.6,j=Math.sin(Math.PI*_(e/.55,0,1))*.75,M=1-.3*Math.sin(Math.PI*t)}}n.useProgram(s.program);let N=s.uniforms;A(0,v.texture,N.uContent),A(1,w.texture,N.uGlow),n.uniform2f(N.uGrid,c,l),n.uniform2f(N.uResolution,b.width,b.height),n.uniform1f(N.uPixel,b.pixel),n.uniform1f(N.uTime,t?0:b.clock),n.uniform3f(N.uColor,o.ink[0],o.ink[1],o.ink[2]);let P=o.paper??[0,0,0];n.uniform3f(N.uBackground,P[0],P[1],P[2]),n.uniform1f(N.uOpaque,+!!o.paper),n.uniform1f(N.uLight,+!!o.lightMode),n.uniform1f(N.uLines,o.lines),n.uniform1f(N.uScanline,o.scanline),n.uniform1f(N.uCurve,o.curve),n.uniform1f(N.uCorners,o.corners),n.uniform1i(N.uMaskType,o.mask),n.uniform1f(N.uMask,o.maskStrength),n.uniform1f(N.uBloom,o.bloom),n.uniform1f(N.uBrightness,o.brightness),n.uniform1f(N.uNoise,o.noise),n.uniform1f(N.uFlicker,t?0:o.flicker),n.uniform1f(N.uInterference,o.interference),n.uniform1f(N.uVignette,o.vignette),n.uniform1f(N.uShift,o.rgbShift),n.uniform1f(N.uWarm,m),n.uniform1f(N.uFocus,h),n.uniform1f(N.uStatic,j),n.uniform1f(N.uRoll,D),n.uniform1f(N.uTear,O),n.uniform1f(N.uGain,M),n.uniform4f(N.uMagnet,b.magnet[0],1-b.magnet[1],b.magnet[4]*o.mouseStrength*2,.24),n.uniform1f(N.uPurity,+(o.mask>0)),k(null,b.width,b.height)},M=e=>{if(b.raf=requestAnimationFrame(M),!b.visible||document.hidden||b.lost){b.last=e;return}let t=$.current,n=1e3/t.fps;if(b.last&&e-b.last<n-1)return;let r=b.last?Math.min((e-b.last)/1e3,.1):1/60;b.last=e;let i=O();b.clock+=r,b.introAt<0&&(b.introAt=b.clock),!t.paused&&!i&&(b.time+=r*t.speed);let a=b.magnet,o=d/.3;for(let e=0;e<2;e++){let t=-o*o*(a[e]-b.pointer[e])-2*o*a[2+e];a[2+e]+=t*r,a[e]+=a[2+e]*r}let s=t.mouseReact&&!i?b.magnetGoal:0;a[4]+=(s-a[4])*(1-Math.exp(-r/.18));let c=t.paused||i,u=Math.abs(a[4]-s)>.002||a[4]>.002&&(Math.abs(a[2])+Math.abs(a[3])>5e-4||Math.abs(a[0]-b.pointer[0])>5e-4),f=b.flipAt>=0||t.intro&&!i&&b.clock-b.introAt<l||u;b.seen!==t||f||!c?b.quiet=0:b.quiet+=1,b.seen=t,b.quiet>90||(w(),j(r,i))},N=t=>{let n=e.getBoundingClientRect();return{x:(t.clientX-n.left)/Math.max(n.width,1),y:(t.clientY-n.top)/Math.max(n.height,1),inside:t.clientX>=n.left&&t.clientX<=n.right&&t.clientY>=n.top&&t.clientY<=n.bottom}},P=e=>{let t=N(e);t.inside&&(b.magnetGoal===0&&b.magnet[4]<.02&&(b.magnet[0]=t.x,b.magnet[1]=t.y,b.magnet[2]=0,b.magnet[3]=0),b.pointer=[t.x,t.y]),b.magnetGoal=+!!t.inside},F=()=>{b.magnetGoal=0},I=e=>{$.current.changeOnClick&&e.button===0&&(e.target instanceof Element&&e.target.closest(`a, button, input, textarea, select, label, [role="button"]`)||N(e).inside&&(O()?b.channel+=1:b.flipAt>=0||(b.flipAt=b.clock,b.flipped=!1)))},L=e=>{e.preventDefault(),b.lost=!0},R=new IntersectionObserver(e=>{b.visible=e.some(e=>e.isIntersecting)});R.observe(e);let z=new ResizeObserver(()=>{b.quiet=0});return z.observe(e),w(),window.addEventListener(`pointermove`,P,{passive:!0}),window.addEventListener(`pointerdown`,I),document.documentElement.addEventListener(`pointerleave`,F),t.addEventListener(`webglcontextlost`,L),b.raf=requestAnimationFrame(M),()=>{cancelAnimationFrame(b.raf),R.disconnect(),z.disconnect(),window.removeEventListener(`pointermove`,P),window.removeEventListener(`pointerdown`,I),document.documentElement.removeEventListener(`pointerleave`,F),t.removeEventListener(`webglcontextlost`,L),b.cells.forEach(e=>D(n,e)),b.glows.forEach(e=>D(n,e)),[r,i,a,s].forEach(e=>n.deleteProgram(e.program)),n.deleteBuffer(v),n.deleteVertexArray(f),n.getExtension(`WEBGL_lose_context`)?.loseContext(),t.remove()}},[]),(0,i.jsx)(`div`,{ref:Z,className:[a,ne].filter(Boolean).join(` `),style:re})}export{k as default};