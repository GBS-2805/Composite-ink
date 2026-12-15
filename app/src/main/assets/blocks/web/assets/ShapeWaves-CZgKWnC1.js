import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{a as r,c as i,d as a,f as o,g as s,h as c,i as l,l as u,m as d,n as f,o as p,p as ee,r as te,t as ne,u as m}from"./dist-CB4dTKNr.js";var h=`
struct VgpuFullscreenVertexOut {
  @builtin(position) position: vec4f,
  @location(0) uv: vec2f,
};
@vertex fn vgpu_fullscreen_vs(@builtin(vertex_index) vi: u32) -> VgpuFullscreenVertexOut {
  var pos = array<vec2f, 3>(vec2f(-1.0, -1.0), vec2f(3.0, -1.0), vec2f(-1.0, 3.0));
  var uv = array<vec2f, 3>(vec2f(0.0, 1.0), vec2f(2.0, 1.0), vec2f(0.0, -1.0));
  var out: VgpuFullscreenVertexOut;
  out.position = vec4f(pos[vi], 0.0, 1.0);
  out.uv = uv[vi];
  return out;
}
`,g=_({name:`vgpu_fullscreen_vs`,mangledName:`vgpu_fullscreen_vs`,stage:`vertex`,bindings:[],samplingPairs:[],inputs:[]});function _(e){if(typeof e!=`object`||!e||Object.isFrozen(e))return e;for(let t of Object.values(e))_(t);return Object.freeze(e)}function v(e,t,n={}){if(`geometry`in n)throw s(`effect`,`effect() never accepts vertex buffers; use draw(gpu, { shader, geometry: geometry(gpu, descriptor) }).`);let r=d(e,`effect`),i=m(r);return new b(r.device,u(t),n,i.binds,void 0,i.pipelines,i.shaderModules,i.pipelineLayouts,e=>r.reportError(e),e=>{r.trackDelivery(e)})}var y=new WeakMap,b=class{get gpu(){return x(this).gpu}dispose(){x(this).dispose()}constructor(e,t,n={},r,i,a,o,s,l,u){let d=n.entry;if(d&&typeof d==`object`&&`vertex`in d)throw c(n.label??`effect`,`effect does not support vertex entry overrides.`,`effect`);let f=t.reflection.entryPoints.some(e=>e.stage===`vertex`)?void 0:{source:h,entry:g},ee=new p(e,t,{entry:d,set:n.set,label:n.label??`effect`,blend:n.blend,writeMask:n.writeMask},r,i,a,o,s,l,u,f);y.set(this,ee)}set(e){return x(this).set(e),this}draw(e={}){x(this).draw(e)}compile(e){return x(this).compile(e).then(()=>this)}compileSync(e){return x(this).compileSync(e),this}encode(e,t,n={},r){i(x(this),e,t,n,r)}get[o](){return x(this)[o]}};function x(e){let t=y.get(e);if(!t)throw TypeError(`Invalid Effect instance`);return t}var S=e(n(),1),C=t(),re={mixed:0,squares:1,circles:2,triangles:3},w=2,ie=1024,ae=32,oe=.1,se=1/60,ce=.42,le=.94,ue=.972,de=.01,T=.2,E=.3,D=.16,O=1.66,fe=`
struct Params {
  resolution: vec4f,
  placement: vec4f,
  grid: vec4f,
  field: vec4f,
  motion: vec4f,
  color: vec4f,
  hover: vec4f,
  background: vec4f,
}
@group(0) @binding(0) var<uniform> params: Params;
@group(0) @binding(1) var maskTexture: texture_2d<f32>;
@group(0) @binding(2) var maskSampler: sampler;
@group(0) @binding(3) var<storage, read> charges: array<f32>;

const SEED = vec2f(12.9898, 78.233);
const GLOW_THRESHOLD = 0.6;

fn mod289v3(x: vec3f) -> vec3f { return x - floor(x * (1.0 / 289.0)) * 289.0; }
fn mod289v4(x: vec4f) -> vec4f { return x - floor(x * (1.0 / 289.0)) * 289.0; }
fn permute(x: vec4f) -> vec4f { return mod289v4(((x * 34.0) + 10.0) * x); }
fn taylorInvSqrt(r: vec4f) -> vec4f { return 1.79284291400159 - 0.85373472095314 * r; }
fn fadeCurve(t: vec3f) -> vec3f { return t * t * t * (t * (t * 6.0 - 15.0) + 10.0); }

fn cnoise(P: vec3f) -> f32 {
  var Pi0 = floor(P);
  var Pi1 = Pi0 + vec3f(1.0);
  Pi0 = mod289v3(Pi0);
  Pi1 = mod289v3(Pi1);
  let Pf0 = fract(P);
  let Pf1 = Pf0 - vec3f(1.0);
  let ix = vec4f(Pi0.x, Pi1.x, Pi0.x, Pi1.x);
  let iy = vec4f(Pi0.yy, Pi1.yy);
  let iz0 = Pi0.zzzz;
  let iz1 = Pi1.zzzz;

  let ixy = permute(permute(ix) + iy);
  let ixy0 = permute(ixy + iz0);
  let ixy1 = permute(ixy + iz1);

  var gx0 = ixy0 * (1.0 / 7.0);
  var gy0 = fract(floor(gx0) * (1.0 / 7.0)) - 0.5;
  gx0 = fract(gx0);
  let gz0 = vec4f(0.5) - abs(gx0) - abs(gy0);
  let sz0 = step(gz0, vec4f(0.0));
  gx0 -= sz0 * (step(vec4f(0.0), gx0) - 0.5);
  gy0 -= sz0 * (step(vec4f(0.0), gy0) - 0.5);

  var gx1 = ixy1 * (1.0 / 7.0);
  var gy1 = fract(floor(gx1) * (1.0 / 7.0)) - 0.5;
  gx1 = fract(gx1);
  let gz1 = vec4f(0.5) - abs(gx1) - abs(gy1);
  let sz1 = step(gz1, vec4f(0.0));
  gx1 -= sz1 * (step(vec4f(0.0), gx1) - 0.5);
  gy1 -= sz1 * (step(vec4f(0.0), gy1) - 0.5);

  var g000 = vec3f(gx0.x, gy0.x, gz0.x);
  var g100 = vec3f(gx0.y, gy0.y, gz0.y);
  var g010 = vec3f(gx0.z, gy0.z, gz0.z);
  var g110 = vec3f(gx0.w, gy0.w, gz0.w);
  var g001 = vec3f(gx1.x, gy1.x, gz1.x);
  var g101 = vec3f(gx1.y, gy1.y, gz1.y);
  var g011 = vec3f(gx1.z, gy1.z, gz1.z);
  var g111 = vec3f(gx1.w, gy1.w, gz1.w);

  let norm0 = taylorInvSqrt(vec4f(dot(g000, g000), dot(g010, g010), dot(g100, g100), dot(g110, g110)));
  g000 *= norm0.x;
  g010 *= norm0.y;
  g100 *= norm0.z;
  g110 *= norm0.w;
  let norm1 = taylorInvSqrt(vec4f(dot(g001, g001), dot(g011, g011), dot(g101, g101), dot(g111, g111)));
  g001 *= norm1.x;
  g011 *= norm1.y;
  g101 *= norm1.z;
  g111 *= norm1.w;

  let n000 = dot(g000, Pf0);
  let n100 = dot(g100, vec3f(Pf1.x, Pf0.yz));
  let n010 = dot(g010, vec3f(Pf0.x, Pf1.y, Pf0.z));
  let n110 = dot(g110, vec3f(Pf1.xy, Pf0.z));
  let n001 = dot(g001, vec3f(Pf0.xy, Pf1.z));
  let n101 = dot(g101, vec3f(Pf1.x, Pf0.y, Pf1.z));
  let n011 = dot(g011, vec3f(Pf0.x, Pf1.yz));
  let n111 = dot(g111, Pf1);

  let f = fadeCurve(Pf0);
  let nz = mix(vec4f(n000, n100, n010, n110), vec4f(n001, n101, n011, n111), f.z);
  let ny = mix(nz.xy, nz.zw, f.y);
  return 2.2 * mix(ny.x, ny.y, f.x);
}

fn fbm(p: vec3f) -> f32 {
  var total = 0.0;
  var amplitude = 1.0;
  var weight = 0.0;
  var frequency = 1.0;
  for (var i = 0; i < 2; i++) {
    total += amplitude * cnoise(p * frequency);
    weight += amplitude;
    amplitude *= 0.5;
    frequency *= 2.0;
  }
  return total / weight;
}


fn sdIsoscelesTriangle(point: vec2f, q: vec2f) -> f32 {
  let p = vec2f(abs(point.x), point.y);
  let a = p - q * clamp(dot(p, q) / dot(q, q), 0.0, 1.0);
  let b = p - q * vec2f(clamp(p.x / q.x, 0.0, 1.0), 1.0);
  let s = -sign(q.y);
  let d = min(vec2f(dot(a, a), s * (p.x * q.y - p.y * q.x)), vec2f(dot(b, b), s * (p.y - q.y)));
  return -sqrt(d.x) * sign(d.y);
}

fn shapeDistance(p: vec2f, shape: i32, c: f32) -> f32 {
  if (shape == 0) { return max(abs(p.x), abs(p.y)) - c; }
  if (shape == 1) { return length(p) - c; }
  return sdIsoscelesTriangle(vec2f(p.x, p.y + c), vec2f(c, 2.0 * c));
}

fn hash21(p: vec2f) -> f32 {
  return fract(sin(dot(p, vec2f(127.1, 311.7))) * 43758.5453);
}

@fragment fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let resolution = params.resolution.xy;
  let cellPx = params.grid.x;
  let dotSize = params.grid.y;
  let mode = i32(params.grid.z + 0.5);
  let cols = i32(params.grid.w + 0.5);
  let background = params.background.rgb;
  let toSurface = params.hover.w < 0.5;

  let pixel = uv * resolution;
  let origin = params.placement.xy;
  let rows = i32(params.placement.z + 0.5);
  let cell = floor((pixel - origin) / cellPx);
  if (cell.y < 0.0 || i32(cell.y) >= rows || cell.x < 0.0 || i32(cell.x) >= cols) {
    return vec4f(background, select(0.0, 1.0, toSurface));
  }
  let center = origin + (cell + 0.5) * cellPx;
  let local = (pixel - center) / (cellPx * 0.5);
  let cellUv = center / resolution;

  if (params.motion.z > 0.5 && textureSampleLevel(maskTexture, maskSampler, cellUv, 0.0).r > 0.5) {
    return vec4f(background, select(0.0, 1.0, toSurface));
  }

  var level = 1.0;
  let fade = params.motion.w;
  if (fade > 0.0) {
    let q = abs(uv * 2.0 - 1.0);
    let radius = pow(pow(q.x, 2.5) + pow(q.y, 2.5), 1.0 / 2.5) / pow(2.0, 1.0 / 2.5);
    level = 1.0 - smoothstep(max(0.0, 1.0 - fade * 2.2), 1.0, radius);
  }
  let noise = fbm(vec3f((center + params.motion.xy) / params.field.x + SEED, params.field.w));
  let tone = clamp((noise * 0.5 + 0.5 - params.field.y) * params.field.z + 0.5, 0.0, 1.0);
  let band = i32(min(tone, 0.999999) * 3.0);

  var charge = 0.0;
  let index = i32(cell.y) * cols + i32(cell.x);
  if (index >= 0 && index < i32(arrayLength(&charges))) { charge = charges[index]; }
  let stepped = (band + i32(clamp(charge, 0.0, 0.999) * 3.0)) % 3;

  var shape = 2 - stepped;
  var size = dotSize;
  if (mode != 0) {
    shape = mode - 1;
    size = dotSize * mix(0.45, 1.0, f32(stepped) / 2.0);
  }
  let introProgress = params.placement.w;
  var front = 0.0;
  if (introProgress < ${O.toFixed(2)}) {
    let radial = length((center - resolution * 0.5) / (resolution * 0.5)) * 0.70710678;
    let warp = cnoise(vec3f(cellUv * vec2f(3.2, 2.4) + SEED, 4.7)) * ${E.toFixed(2)};
    let jitter = hash21(cell) * ${D.toFixed(2)};
    let spread = radial + warp + jitter + ${E.toFixed(2)};
    let band = ${T.toFixed(2)} * (0.6 + 0.8 * hash21(cell + vec2f(17.0, 9.0)));
    let t = clamp((introProgress - spread) / band, 0.0, 1.0);
    if (t <= 0.0) {
      return vec4f(background, select(0.0, 1.0, toSurface));
    }
    let back = t - 1.0;
    size = max(size * (1.0 + 2.70158 * back * back * back + 1.70158 * back * back), 0.02);
    front = 1.0 - smoothstep(0.0, 1.0, abs(introProgress - spread) / band);
  }
  let aa = 2.0 / cellPx;
  let coverage = smoothstep(aa, -aa, shapeDistance(local, shape, size));

  let tint = mix(params.color.rgb, params.hover.rgb, max(smoothstep(0.15, 0.85, charge), front * 0.35));

  let rgb = mix(background, tint, coverage * level);
  if (toSurface) { return vec4f(rgb, 1.0); }
  let luminance = dot(tint * level, vec3f(0.2126, 0.7152, 0.0722));
  let glow = max(0.0, (luminance - GLOW_THRESHOLD) / (1.0 - GLOW_THRESHOLD)) * coverage;
  return vec4f(rgb, glow);
}
`,pe=`
struct Blur { direction: vec4f }
@group(0) @binding(0) var<uniform> blur: Blur;
@group(0) @binding(1) var sourceTexture: texture_2d<f32>;
@group(0) @binding(2) var sourceSampler: sampler;

@fragment fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let sigma = blur.direction.z;
  let radius = i32(ceil(3.0 * sigma));
  var sum = vec3f(0.0);
  var weight = 0.0;
  for (var i = -radius; i <= radius; i++) {
    let offset = f32(i);
    let w = exp(-(offset * offset) / (2.0 * sigma * sigma));
    let sample = textureSampleLevel(sourceTexture, sourceSampler, uv + offset * blur.direction.xy, 0.0);
    sum += select(sample.rgb, sample.rgb * sample.a, blur.direction.w > 0.5) * w;
    weight += w;
  }
  return vec4f(sum / weight, 1.0);
}
`,me=`
struct Composite { strength: vec4f }
@group(0) @binding(0) var<uniform> composite: Composite;
@group(0) @binding(1) var sceneTexture: texture_2d<f32>;
@group(0) @binding(2) var glowTexture: texture_2d<f32>;
@group(0) @binding(3) var linearSampler: sampler;

@fragment fn fs_main(@location(0) uv: vec2f) -> @location(0) vec4f {
  let scene = textureSampleLevel(sceneTexture, linearSampler, uv, 0.0).rgb;
  let glow = textureSampleLevel(glowTexture, linearSampler, uv, 0.0).rgb;
  return vec4f(scene + glow * composite.strength.x, 1.0);
}
`,he=(e,t)=>{let n=typeof e==`string`?e.trim():``,r=(/^#?([\da-f]{3}|[\da-f]{6})$/i.exec(n)||/^#?([\da-f]{6})$/i.exec(t))[1];return r.length===3&&(r=r.replace(/./g,e=>e+e)),[0,2,4].map(e=>parseInt(r.slice(e,e+2),16)/255)};function k({text:e=``,fontFamily:t=`Geist, "Geist Sans", system-ui, sans-serif`,fontWeight:n=500,textSize:i=.6,shapes:o=`mixed`,cellSize:s=10,dotSize:c=.75,color:u=`#929292`,hoverColor:d=`#ffffff`,backgroundColor:p=`#000000`,speed:m=1,scale:h=1,contrast:g=1,brightness:_=.4,flow:y=0,direction:b=0,fade:x=.25,interactive:T=!0,splashRadius:E=40,splashStrength:D=.4,glow:k=.35,intro:A=!0,introDuration:j=1.6,introKey:M=0,paused:N=!1,onError:P,className:F=``}){let I=(0,S.useRef)(null),L=(0,S.useRef)(null),[R,ge]=(0,S.useState)(!1),z=(0,S.useRef)(null),B=(0,S.useRef)(()=>{}),V=(0,S.useRef)(()=>{}),H=(0,S.useRef)(P);z.current={text:String(e??``),fontFamily:t,fontWeight:n,textSize:i,shapes:o,cellSize:Math.max(2,s),dotSize:c,color:u,hoverColor:d,backgroundColor:p,speed:m,scale:Math.max(.05,h),contrast:g,brightness:_,flow:y,direction:b,fade:x,interactive:T,splashRadius:E,splashStrength:D,glow:k,intro:A,introDuration:Math.max(.1,j),introKey:M,paused:N},H.current=P;let U=[o,s,c,u,d,p,m,h,g,_,y,b,x,T,E,D,k,A,j,N].join(`|`),W=[e,t,n,i].join(`|`),_e=(0,S.useRef)(()=>{});return(0,S.useEffect)(()=>{B.current()},[U]),(0,S.useEffect)(()=>{V.current()},[W]),(0,S.useEffect)(()=>{M&&_e.current()},[M]),(0,S.useEffect)(()=>{let e=I.current,t=L.current;if(!e||!t)return;let n=!1,i=!1,o,s,c,u=0,d=0,p=0,m=[0,0],h=1,g=!0,_=!1,y=1,b=1,x=10,S=[0,0],C=new Float32Array(1),T=new Float32Array(1),E=new Float32Array(1),D=0,k=0,A=O,j=!1,M=!1,N=null,P,F,R,U=()=>{},W={x:0,y:0,at:0,inside:!1},G=window.matchMedia(`(prefers-reduced-motion: reduce)`),K=document.createElement(`canvas`),q=K.getContext(`2d`),J=()=>U(),ve=()=>{N=null},Y=(e,t,n)=>{let r=z.current,i=Math.max(.5,r.splashRadius*h/x*.5),a=Math.ceil(i*2.5),o=(e*h-S[0])/x-.5,s=(t*h-S[1])/x-.5,c=Math.max(0,Math.floor(s-a)),l=Math.min(b-1,Math.ceil(s+a)),u=Math.max(0,Math.floor(o-a)),d=Math.min(y-1,Math.ceil(o+a));for(let e=c;e<=l;e++){let t=e-s;for(let r=u;r<=d;r++){let a=r-o,s=n*Math.exp(-(a*a+t*t)/(2*i*i)),c=e*y+r;T[c]=Math.min(1.2,T[c]+s)}}M=!0},ye=t=>{if(!z.current.interactive)return;N||(N=e.getBoundingClientRect());let n=performance.now(),r=t.clientX-N.left,i=t.clientY-N.top,a=r>=0&&i>=0&&r<=N.width&&i<=N.height;if(a){let e=W.inside?Math.max(8,n-W.at):16,t=(W.inside?Math.hypot(r-W.x,i-W.y):0)/e*1e3;Y(r,i,Math.min(1,.22+t*6e-4)*z.current.splashStrength),U()}W.x=r,W.y=i,W.at=n,W.inside=a},be=e=>{if(n||i)return;i=!0,u&&cancelAnimationFrame(u),u=0,F?.disconnect(),R?.disconnect(),P?.(),B.current=()=>{},V.current=()=>{};let t=o;o=void 0,t?.dispose(),ge(!1),H.current?.(e instanceof Error?e:Error(String(e)))},xe=()=>(h=Math.min(window.devicePixelRatio||1,w),[Math.max(1,Math.round(t.clientWidth*h)),Math.max(1,Math.round(t.clientHeight*h))]);return(async()=>{try{let w=await ne({powerPreference:`low-power`});if(o=w,n)return w.dispose();P=w.onError(be);let N=xe(),I=navigator.gpu.getPreferredCanvasFormat(),L=ee(w,t,{dpr:h,size:N,autoResize:!1,format:I}),H=f(w,{resolution:[N[0],N[1],1/N[0],1/N[1]],placement:[0,0,1,0],grid:[10,.75,0,1],field:[320,.5,2.8,0],motion:[0,0,0,.25],color:[.573,.573,.573,1],hover:[1,1,1,0],background:[0,0,0,1]}),W=a(w,{minFilter:`linear`,magFilter:`linear`,addressModeU:`clamp-to-edge`,addressModeV:`clamp-to-edge`}),Y=(e,t)=>w.device.createTexture({size:[e,t],format:`rgba8unorm`,usage:[`texture_binding`,`copy_dst`,`render_attachment`],label:`shape-waves-mask`}),Se=Y(1,1);s=Se;let Ce=te(w,4,`read`);Ce.write(C),c=Ce;let X=v(w,fe,{label:`shape-waves-scene`,set:{params:H,maskTexture:Se,maskSampler:W,charges:Ce}}),Z=l(w,{size:N,format:`rgba8unorm`,label:`shape-waves-scene`}),we=e=>[Math.max(1,Math.ceil(e[0]/2)),Math.max(1,Math.ceil(e[1]/2))],Q=l(w,{size:we(N),format:`rgba8unorm`,label:`shape-waves-glow-a`}),$=l(w,{size:we(N),format:`rgba8unorm`,label:`shape-waves-glow-b`}),Te=f(w,{direction:[0,0,4,1]}),Ee=f(w,{direction:[0,0,4,0]}),De=v(w,pe,{label:`shape-waves-glow-x`,set:{blur:Te,sourceTexture:Z,sourceSampler:W}}),Oe=v(w,pe,{label:`shape-waves-glow-y`,set:{blur:Ee,sourceTexture:Q,sourceSampler:W}}),ke=f(w,{strength:[2,0,0,0]}),Ae=v(w,me,{label:`shape-waves-composite`,set:{composite:ke,sceneTexture:Z,glowTexture:$,linearSampler:W}});if(await Promise.all([X.compile({colors:[I]}),X.compile(Z),De.compile(Q),Oe.compile($),Ae.compile({colors:[I]})]),n)return;let je=()=>z.current.glow>0,Me=!1,Ne=()=>{let e=z.current,[t,n]=L.size,r=Math.max(1,Math.round(t/(e.cellSize*h)));x=t/r;let i=Math.max(1,Math.floor(n/x));if(S=[0,(n-i*x)/2],r===y&&i===b&&C.length===y*b)return;y=r,b=i,C=new Float32Array(y*b),T=new Float32Array(y*b),E=new Float32Array(y*b),M=!1;let a=te(w,C.byteLength,`read`);a.write(C),X.set({charges:a}),c?.destroy(),c=a},Pe=()=>{let e=y-1,t=b-1,n=0;for(let r=0;r<b;r++){let i=(r===0?r:r-1)*y,a=(r===t?r:r+1)*y,o=r*y;for(let t=0;t<y;t++){let r=o+t,s=o+(t===0?t:t-1),c=o+(t===e?t:t+1),l=T[r],u=T[s]+T[c]+T[i+t]+T[a+t]-4*l,d=(l+(l-E[r])*le+ce*u)*ue;E[r]=d;let f=Math.min(1,Math.max(0,d));C[r]=f,f>n&&(n=f)}}let r=T;return T=E,E=r,n},Fe=e=>{if(!M)return!1;D=Math.min(D+e,se*4);let t=1;for(;D>=se;)D-=se,t=Pe();return t<de&&(T.fill(0),E.fill(0),C.fill(0),M=!1),c?.write(C),M},Ie=()=>{let e=z.current;return g&&!document.hidden&&!e.paused&&e.speed>0&&!G.matches},Le=e=>{if(u=0,n||i)return;let t=z.current,a=d?Math.min(.1,(e-d)/1e3):0;d=e;let o=Ie();if(o){p+=a*oe*t.speed;let e=t.direction*Math.PI/180,n=t.flow*x*a;m=[m[0]+Math.cos(e)*n,m[1]+Math.sin(e)*n]}let s=g&&!document.hidden&&Fe(a);j&&(j=!1,k=e,A=0);let c=A<O;c&&(A=Math.min(O,(e-k)/1e3/t.introDuration*O)),H.set({placement:[S[0],S[1],b,A]}),H.set({field:[ae*x*t.scale,.5-(t.brightness-.5)*.4,2.8*t.contrast,p]}),H.set({motion:[m[0],m[1],+!!t.text.trim(),t.fade]});try{r(w,e=>{je()?(e.pass(Z,X),e.pass(Q,De),e.pass($,Oe),e.pass(L,Ae)):e.pass(L,X)})}catch(e){be(e);return}_||(_=!0,ge(!0)),o||s||c?u=requestAnimationFrame(Le):d=0};U=()=>{n||i||u||(u=requestAnimationFrame(Le))};let Re=()=>{let e=z.current,t=e.text.trim(),[n,r]=L.size,i=t.length>0,a=i?Math.min(1,ie/Math.max(n,r)):0,o=i?Math.max(1,Math.round(n*a)):1,c=i?Math.max(1,Math.round(r*a)):1;if(K.width=o,K.height=c,q.fillStyle=`#000`,q.fillRect(0,0,o,c),i){let n=Math.max(1,e.textSize*c);q.font=`${e.fontWeight} ${n}px ${e.fontFamily}`;let r=q.measureText(t).width,i=o*.9;r>i&&(n=Math.max(1,n*i/r),q.font=`${e.fontWeight} ${n}px ${e.fontFamily}`),q.textAlign=`center`,q.textBaseline=`alphabetic`;let a=q.measureText(t),s=(o+a.actualBoundingBoxLeft-a.actualBoundingBoxRight)/2,l=(c+a.actualBoundingBoxAscent-a.actualBoundingBoxDescent)/2;q.fillStyle=`#fff`,q.fillText(t,s,l)}let l=Y(o,c);w.gpu.queue.copyExternalImageToTexture({source:K},{texture:l.gpu},[o,c]),X.set({maskTexture:l}),s?.destroy(),s=l},ze=()=>{if(n||i)return;let e=z.current;Ne(),H.set({placement:[S[0],S[1],b,A],grid:[x,Math.min(1,Math.max(.1,e.dotSize)),re[e.shapes]??0,y],color:[...he(e.color,`#929292`),1],hover:[...he(e.hoverColor,`#ffffff`),+!!je()],background:[...he(e.backgroundColor,`#000000`),1]}),ke.set({strength:[2*e.glow,0,0,0]}),e.intro!==Me&&(Me=e.intro,e.intro&&!G.matches&&(j=!0)),!e.interactive&&M&&(T.fill(0),E.fill(0),C.fill(0),M=!1,c?.write(C)),U()},Be=()=>{if(n||i)return;Re(),ze();let e=z.current;e.text.trim()&&document.fonts?.load&&document.fonts.load(`${e.fontWeight} 32px ${e.fontFamily}`).then(()=>{n||i||(Re(),U())}).catch(()=>{})},Ve=()=>{if(n||i)return;ve();let e=xe();(e[0]!==L.size[0]||e[1]!==L.size[1])&&L.resize(e);let[t,r]=L.size;Z.resize([t,r]);let a=we([t,r]);Q.resize(a),$.resize(a),Te.set({direction:[1/a[0],0,4,1]}),Ee.set({direction:[0,1/a[1],4,0]}),H.set({resolution:[t,r,1/t,1/r]}),Re(),ze()};B.current=ze,V.current=Be,_e.current=()=>{n||i||!z.current.intro||G.matches||(j=!0,U())},F=new ResizeObserver(Ve),F.observe(e),R=new IntersectionObserver(e=>{g=e.some(e=>e.isIntersecting),g&&U()},{threshold:0}),R.observe(e),document.addEventListener(`visibilitychange`,J),G.addEventListener(`change`,J),window.addEventListener(`pointermove`,ye,{passive:!0}),window.addEventListener(`scroll`,ve,{capture:!0,passive:!0}),Ve(),Be()}catch(e){be(e)}})(),()=>{n=!0,U=()=>{},B.current=()=>{},V.current=()=>{},_e.current=()=>{},document.removeEventListener(`visibilitychange`,J),G.removeEventListener(`change`,J),window.removeEventListener(`pointermove`,ye),window.removeEventListener(`scroll`,ve,{capture:!0}),F?.disconnect(),R?.disconnect(),P?.(),u&&cancelAnimationFrame(u),s?.destroy(),c?.destroy(),o?.dispose()}},[]),(0,C.jsx)(`div`,{ref:I,className:`pointer-events-none relative isolate h-full w-full overflow-hidden ${F}`,"data-ready":R,style:{backgroundColor:p},"aria-hidden":`true`,children:(0,C.jsx)(`canvas`,{ref:L,className:`pointer-events-none absolute inset-0 block h-full w-full transition-opacity duration-[600ms] ease-[cubic-bezier(0.22,1,0.36,1)] motion-reduce:transition-none ${R?`opacity-100`:`opacity-0`}`})})}export{k as default};