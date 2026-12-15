import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{An as r,D as i,H as a,Ht as o,K as s,Mn as c,On as l,Rt as u,Sn as d,Tn as ee,Wt as f,an as te,dt as ne,h as re,in as ie,it as ae,kn as p,m as oe,ot as se,q as m,r as ce,x as le,yt as h}from"./three.module-fLgvj04k.js";var g=e(n(),1),_=t(),v=400,ue=160,de=80,y=1500,b=8,fe=[`straight`,`gentle`,`winding`,`hills`,`racing`,`deep`],x={dark:{background:`transparent`,road:`#08080a`,lines:`#25252d`,tail:[`#d856bf`,`#6750a2`,`#c247ac`],head:[`#03b3c3`,`#0e5ea5`,`#324555`],poles:[`#03b3c3`],dust:`#ffffff`},light:{background:`transparent`,road:`#efeff2`,lines:`#d0d0d7`,tail:[`#d856bf`,`#6750a2`,`#c247ac`],head:[`#03b3c3`,`#0e5ea5`,`#324555`],poles:[`#03b3c3`],dust:`#18181b`}},S=`
  uniform float uTime;
  uniform float uCurvature;
  uniform vec4 uCurveA;
  uniform float uCurveB;
  uniform float uFogNear;
  uniform float uFogFar;
  uniform float uPixel;
  #define PI 3.14159265358979
  float nsin(float v) { return sin(v) * 0.5 + 0.5; }
  vec3 gentle(float p) {
    return vec3(
      cos(p * PI * 5.0 + uTime) * 25.0 - cos(0.02 * PI * 5.0 + uTime) * 25.0,
      sin(p * PI * 2.0 + PI * 0.5 + uTime) * 15.0 - sin(0.02 * PI * 2.0 + PI * 0.5 + uTime) * 15.0,
      0.0
    );
  }
  float windX(float p) { return cos(PI * p * 4.0 + uTime) * 25.0 + pow(cos(PI * p * 8.0 + uTime * 2.0), 2.0) * 5.0; }
  float windY(float p) { return -nsin(PI * p * 8.0 + uTime) * 10.0 - pow(nsin(PI * p + uTime / 8.0), 5.0) * 10.0; }
  vec3 winding(float p) { return vec3(windX(p) - windX(0.0125), windY(p) - windY(0.0125), 0.0); }
  vec3 hills(float p) {
    return vec3(
      cos(p * PI * 3.0 + uTime) * 30.0 - cos(0.02 * PI * 3.0 + uTime) * 30.0,
      nsin(p * PI * 6.0 + uTime) * 30.0 - nsin(0.02 * PI * 6.0 + uTime) * 30.0,
      nsin(p * PI * 10.0 + uTime) * 20.0 - nsin(0.02 * PI * 10.0 + uTime) * 20.0
    );
  }
  vec3 racing(float p) {
    return vec3(
      sin(p * PI * 2.0 + uTime) * 35.0 - sin(0.0125 * PI * 2.0 + uTime) * 35.0,
      sin(p * PI * 3.0 + uTime) * 10.0 - sin(0.0125 * PI * 3.0 + uTime) * 10.0,
      0.0
    );
  }
  float deepX(float p) { return sin(p * PI * 4.0 + uTime) * 10.0; }
  float deepY(float p) { return pow(abs(p * 10.0), 2.0) + sin(p * PI * 8.0 + uTime) * 20.0; }
  vec3 deep(float p) { return vec3(deepX(p) - deepX(0.02), deepY(p) - deepY(0.02), 0.0); }
  vec3 bend(float p) {
    vec3 d = gentle(p) * uCurveA.x + winding(p) * uCurveA.y + hills(p) * uCurveA.z + racing(p) * uCurveA.w + deep(p) * uCurveB;
    return d * uCurvature;
  }
`,pe=`
  ${S}
  attribute vec4 aSeedA;
  attribute vec4 aSeedB;
  attribute float aPair;
  attribute float aTone;
  uniform float uTravel;
  uniform float uRoadX;
  uniform float uRoadWidth;
  uniform float uLanes;
  uniform float uDirection;
  uniform vec2 uSpeedRange;
  uniform float uTrail;
  uniform float uStretch;
  uniform float uSize;
  uniform float uRadiusScale;
  uniform float uMirror;
  uniform vec3 uColors[${b}];
  uniform float uColorCount;
  varying vec2 vUv;
  varying vec3 vNormal;
  varying vec3 vView;
  varying vec3 vColor;
  varying float vFog;
  varying float vAbove;
  varying float vThin;
  void main() {
    float laneWidth = uRoadWidth / uLanes;
    float lane = min(floor(aSeedA.x * uLanes), uLanes - 1.0);
    float laneX = (lane + 0.5) * laneWidth - uRoadWidth * 0.5 + (aSeedA.y - 0.5) * 0.5 * laneWidth;
    float carWidth = mix(0.3, 0.5, aSeedA.z) * laneWidth;
    float radius = mix(0.05, 0.14, aSeedA.w) * uSize;
    float len = mix(0.03, 0.2, aSeedB.x) * uTravel * uTrail * (1.0 + uStretch);
    float speed = mix(uSpeedRange.x, uSpeedRange.y, aSeedB.y) * uDirection;
    vec3 center = vec3(
      uRoadX + laneX + aPair * carWidth,
      aSeedB.w * 0.8 + radius * 1.3,
      position.z * len + len - mod(uTime * speed + aSeedB.z * uTravel, uTravel)
    );
    vAbove = center.y;
    center.y = mix(center.y, -center.y * 1.8, uMirror);
    center += bend(abs(center.z / uTravel));
    float depth = max(0.1, -(modelViewMatrix * vec4(center, 1.0)).z);
    float wanted = radius * uRadiusScale;
    float shown = max(wanted, depth * uPixel * 0.75);
    vThin = wanted / shown;
    vec3 p = center + vec3(position.x * shown, position.y * shown * mix(1.0, 2.2, uMirror), 0.0);
    vec4 mv = modelViewMatrix * vec4(p, 1.0);
    gl_Position = projectionMatrix * mv;
    vec3 n = normal;
    n.y *= 1.0 - 2.0 * uMirror;
    vNormal = normalize(normalMatrix * n);
    vView = -mv.xyz;
    vUv = uv;
    vColor = uColors[int(min(floor(aTone * uColorCount), uColorCount - 1.0))];
    vFog = smoothstep(uFogNear, uFogFar, -mv.z);
  }
`,me=`
  uniform vec2 uFade;
  uniform float uIntensity;
  uniform float uSharp;
  uniform float uCore;
  uniform float uMirror;
  varying vec2 vUv;
  varying vec3 vNormal;
  varying vec3 vView;
  varying vec3 vColor;
  varying float vFog;
  varying float vAbove;
  varying float vThin;
  void main() {
    float facing = abs(dot(normalize(vNormal), normalize(vView)));
    float alpha = pow(facing, uSharp) * smoothstep(uFade.x, uFade.y, vUv.x) * uIntensity * vThin * (1.0 - vFog);
    alpha *= mix(1.0, exp(-vAbove * 0.9), uMirror);
    if (alpha < 0.003) discard;
    gl_FragColor = vec4(mix(vColor, vec3(1.0), pow(facing, 12.0) * uCore), min(alpha, 1.0));
  }
`,he=`
  ${S}
  attribute vec4 aSeed;
  attribute float aIndex;
  attribute float aSide;
  uniform float uTravel;
  uniform float uCount;
  uniform float uEdge;
  uniform float uHeight;
  uniform float uRadiusScale;
  uniform float uMirror;
  uniform vec3 uColors[${b}];
  uniform float uColorCount;
  varying vec3 vNormal;
  varying vec3 vView;
  varying vec3 vColor;
  varying float vFog;
  varying float vAbove;
  varying float vHeight;
  varying float vThin;
  void main() {
    vHeight = position.y + 0.5;
    float width = mix(0.08, 0.22, aSeed.y);
    float height = mix(1.3, 1.9, aSeed.z) * uHeight;
    float spacing = uTravel / max(uCount, 1.0);
    vec3 center = vec3(
      aSide * uEdge,
      vHeight * height,
      -uTravel + mod(uTime * 120.0 + (aIndex + aSeed.x * 0.6) * spacing, uTravel)
    );
    vAbove = center.y;
    center.y = mix(center.y, -center.y * 1.6, uMirror);
    center += bend(abs(center.z / uTravel));
    float depth = max(0.1, -(modelViewMatrix * vec4(center, 1.0)).z);
    float wanted = width * uRadiusScale;
    float shown = max(wanted, depth * uPixel * 0.75);
    vThin = wanted / shown;
    vec3 p = center + vec3(position.x * shown, 0.0, position.z * shown);
    vec4 mv = modelViewMatrix * vec4(p, 1.0);
    gl_Position = projectionMatrix * mv;
    vNormal = normalize(normalMatrix * normal);
    vView = -mv.xyz;
    vColor = uColors[int(min(floor(aSeed.w * uColorCount), uColorCount - 1.0))];
    vFog = smoothstep(uFogNear, uFogFar, -mv.z);
  }
`,ge=`
  uniform float uIntensity;
  uniform float uSharp;
  uniform float uCore;
  uniform float uMirror;
  varying vec3 vNormal;
  varying vec3 vView;
  varying vec3 vColor;
  varying float vFog;
  varying float vAbove;
  varying float vHeight;
  varying float vThin;
  void main() {
    float facing = abs(dot(normalize(vNormal), normalize(vView)));
    float ends = smoothstep(0.0, 0.08, vHeight) * smoothstep(1.0, 0.9, vHeight);
    float alpha = pow(facing, uSharp) * ends * uIntensity * vThin * (1.0 - vFog);
    alpha *= mix(1.0, exp(-vAbove * 0.6), uMirror);
    if (alpha < 0.003) discard;
    gl_FragColor = vec4(mix(vColor, vec3(1.0), pow(facing, 12.0) * uCore), min(alpha, 1.0));
  }
`,_e=`
  ${S}
  attribute vec4 aSeed;
  attribute float aEnd;
  uniform float uTravel;
  uniform float uStretch;
  uniform float uSpread;
  varying float vAlpha;
  void main() {
    float x = (aSeed.x - 0.5) * uSpread;
    float y = mix(1.0, 42.0, aSeed.y * aSeed.y);
    float speed = mix(140.0, 260.0, aSeed.w);
    float z = -uTravel + mod(uTime * speed + aSeed.z * uTravel, uTravel);
    float len = (0.6 + uStretch * 7.0) * mix(0.6, 1.4, aSeed.w);
    vec3 p = vec3(x, y, z + aEnd * len);
    p += bend(abs(p.z / uTravel));
    vec4 mv = modelViewMatrix * vec4(p, 1.0);
    gl_Position = projectionMatrix * mv;
    vAlpha = aEnd * (1.0 - smoothstep(uFogNear, uFogFar, -mv.z));
  }
`,ve=`
  uniform vec3 uColor;
  uniform float uIntensity;
  varying float vAlpha;
  void main() {
    gl_FragColor = vec4(uColor, vAlpha * uIntensity);
  }
`,ye=`
  ${S}
  uniform float uTravel;
  uniform float uWidth;
  varying vec2 vRoad;
  varying float vFog;
  void main() {
    vec3 p = position;
    p.x *= uWidth;
    vRoad = vec2(p.x, p.z);
    p += bend(abs(p.z / uTravel));
    vec4 mv = modelViewMatrix * vec4(p, 1.0);
    gl_Position = projectionMatrix * mv;
    vFog = smoothstep(uFogNear, uFogFar, -mv.z);
  }
`,be=`
  uniform float uTime;
  uniform vec3 uRoadColor;
  uniform vec3 uLineColor;
  uniform vec3 uBackground;
  uniform float uRoadWidth;
  uniform float uMedian;
  uniform float uLanes;
  uniform float uTransparent;
  uniform float uOpacity;
  varying vec2 vRoad;
  varying float vFog;
  float stripe(float d, float w) {
    float aa = fwidth(d) * 1.2;
    return 1.0 - smoothstep(w - aa, w + aa, d);
  }
  void main() {
    float rx = abs(vRoad.x) - uMedian * 0.5;
    vec3 color = rx < 0.0 ? mix(uRoadColor, uLineColor, 0.12) : uRoadColor;
    if (rx >= 0.0) {
      float laneWidth = uRoadWidth / uLanes;
      float shoulder = max(stripe(abs(rx - 0.3), 0.07), stripe(abs(rx - (uRoadWidth - 0.3)), 0.07));
      float nearest = floor(rx / laneWidth + 0.5);
      float inner = step(0.5, nearest) * step(nearest, uLanes - 0.5);
      float dash = step(0.5, fract((vRoad.y - uTime * 120.0) / 14.0));
      float marks = max(shoulder, stripe(abs(rx - nearest * laneWidth), 0.06) * inner * dash);
      color = mix(color, uLineColor, marks);
    }
    float alpha = mix(1.0, 1.0 - vFog, uTransparent) * uOpacity;
    gl_FragColor = vec4(mix(color, uBackground, vFog * (1.0 - uTransparent)), alpha);
  }
`,xe=`
  varying vec2 vUv;
  void main() {
    vUv = uv;
    gl_Position = vec4(position.xy, 0.0, 1.0);
  }
`,Se=`
  uniform sampler2D uTexture;
  uniform vec2 uTexel;
  varying vec2 vUv;
  vec4 tap(vec2 offset) {
    return min(texture2D(uTexture, vUv + uTexel * offset), vec4(1.0));
  }
  void main() {
    vec4 sum = tap(vec2(0.0)) * 4.0 + tap(vec2(-1.0, -1.0)) + tap(vec2(1.0, -1.0)) + tap(vec2(-1.0, 1.0)) + tap(vec2(1.0, 1.0));
    gl_FragColor = sum * 0.125;
  }
`,C=`
  uniform sampler2D uTexture;
  uniform vec2 uTexel;
  varying vec2 vUv;
  vec4 tent() {
    vec4 sum = texture2D(uTexture, vUv + uTexel * vec2(-1.0, 0.0));
    sum += texture2D(uTexture, vUv + uTexel * vec2(1.0, 0.0));
    sum += texture2D(uTexture, vUv + uTexel * vec2(0.0, -1.0));
    sum += texture2D(uTexture, vUv + uTexel * vec2(0.0, 1.0));
    sum += texture2D(uTexture, vUv + uTexel * vec2(-0.5, -0.5)) * 2.0;
    sum += texture2D(uTexture, vUv + uTexel * vec2(0.5, -0.5)) * 2.0;
    sum += texture2D(uTexture, vUv + uTexel * vec2(-0.5, 0.5)) * 2.0;
    sum += texture2D(uTexture, vUv + uTexel * vec2(0.5, 0.5)) * 2.0;
    return sum / 12.0;
  }
`,Ce=`
  ${C}
  void main() {
    gl_FragColor = tent();
  }
`,we=`
  ${C}
  uniform float uStrength;
  uniform float uCeiling;
  uniform float uLight;
  void main() {
    vec4 color = tent() * uStrength;
    float peak = max(uLight > 0.5 ? color.a : max(color.r, max(color.g, color.b)), 0.0001);
    color *= uCeiling * (1.0 - exp(-peak / uCeiling)) / peak;
    gl_FragColor = uLight > 0.5 ? color : vec4(color.rgb, 0.0);
  }
`,w=null,T=e=>{if(w=w??document.createElement(`canvas`).getContext(`2d`),!w)return[1,1,1];w.fillStyle=`#000000`,w.fillStyle=e;let t=String(w.fillStyle);if(t.startsWith(`#`)){let e=parseInt(t.slice(1,7),16);return[(e>>16&255)/255,(e>>8&255)/255,(e&255)/255]}let n=t.match(/[\d.]+/g)?.map(Number)??[0,0,0];return[n[0]/255,n[1]/255,n[2]/255]},Te=(e,t,n)=>{let r=n.length?n:[`#ffffff`];for(let t=0;t<b;t++)e.value[t].fromArray(T(r[t%r.length]));t.value=Math.min(r.length,b)},Ee=e=>{let t=new m;return t.setIndex(e.index),Object.entries(e.attributes).forEach(([e,n])=>t.setAttribute(e,n)),t},E=e=>Math.sin(e)*.5+.5,D=(e,t)=>Math.cos(Math.PI*e*4+t)*25+Math.cos(Math.PI*e*8+t*2)**2*5,O=(e,t)=>-E(Math.PI*e*8+t)*10-E(Math.PI*e+t/8)**5*10,k=(e,t)=>Math.sin(e*Math.PI*4+t)*10,A=(e,t)=>Math.abs(e*10)**2+Math.sin(e*Math.PI*8+t)*20,j=(e,t)=>{let{PI:n,cos:r,sin:i}=Math;return[[r(e*n*5+t)*25-r(.02*n*5+t)*25,i(e*n*2+n*.5+t)*15-i(.02*n*2+n*.5+t)*15,0],[D(e,t)-D(.0125,t),O(e,t)-O(.0125,t),0],[r(e*n*3+t)*30-r(.02*n*3+t)*30,E(e*n*6+t)*30-E(.02*n*6+t)*30,E(e*n*10+t)*20-E(.02*n*10+t)*20],[i(e*n*2+t)*35-i(.0125*n*2+t)*35,i(e*n*3+t)*10-i(.0125*n*3+t)*10,0],[k(e,t)-k(.02,t),A(e,t)-A(.02,t),0]]},De=(e,t)=>{let n=.025,[r,,i,a]=j(n,e);return[[r[0]*t*2,r[1]*t*.4,-3],[(D(n,e)-D(.032,e))*t*-2,(O(n,e)-O(.032,e))*t*-5,-10],[i[0]*t*2,i[1]*t*2,i[2]*t*2-5],[a[0]*t,a[1]*t,-5],[(k(n,e)-k(.035,e))*t*-2,(A(n,e)-A(.035,e))*t*-4,-10]]},M=`absolute inset-0 overflow-hidden touch-pan-y select-none [-webkit-tap-highlight-color:transparent] [-webkit-touch-callout:none] [&>canvas]:block [&>canvas]:h-full [&>canvas]:w-full`,N=({curve:e=`winding`,curvature:t=1,speed:n=1,boost:m=3,fov:S=90,boostFov:C=130,lanes:w=3,roadWidth:E=10,medianWidth:D=2,density:O=40,trailLength:k=1,lightSize:A=1,poles:j=20,poleHeight:N=1,dust:Oe=100,glow:P=.6,reflections:ke=.5,steer:Ae=.35,tailColors:F,headColors:I,poleColors:L,roadColor:R,roadOpacity:z=.1,lineColor:B,background:je,theme:V=`dark`,interactive:Me=!0,boosting:H=!1,onBoostStart:Ne,onBoostEnd:U,className:W=``,style:Pe})=>{let Fe=(0,g.useRef)(null),G=x[V]??x.dark,K={light:V===`light`,curve:fe.includes(e)?e:`winding`,curvature:Math.max(0,t),speed:Math.max(0,n),boost:Math.max(1,m),fov:Math.min(170,Math.max(20,S)),boostFov:Math.min(170,Math.max(20,C)),lanes:Math.max(1,Math.round(w)),roadWidth:Math.max(1,E),medianWidth:Math.max(0,D),density:Math.min(ue,Math.max(0,Math.round(O))),trailLength:Math.max(.05,k),lightSize:Math.max(.1,A),poles:Math.min(de,Math.max(0,Math.round(j))),poleHeight:Math.max(.1,N),dust:Math.min(y,Math.max(0,Math.round(Oe))),glow:Math.max(0,P),reflections:Math.max(0,ke),steer:Math.max(0,Ae),tailColors:F?.length?F:G.tail,headColors:I?.length?I:G.head,poleColors:L?.length?L:G.poles,roadColor:R??G.road,roadOpacity:Math.min(1,Math.max(0,z)),lineColor:B??G.lines,background:je??G.background,dustColor:G.dust,interactive:Me,boosting:H},q=(0,g.useRef)(K);q.current=K;let Ie=(0,g.useRef)({onBoostStart:Ne,onBoostEnd:U});return Ie.current={onBoostStart:Ne,onBoostEnd:U},(0,g.useEffect)(()=>{let e=Fe.current;if(!e)return;let t=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,n=new ce({antialias:!0,alpha:!0,powerPreference:`high-performance`});n.outputColorSpace=ne,n.autoClear=!1,n.setPixelRatio(Math.min(window.devicePixelRatio||1,2)),e.appendChild(n.domElement);let m=new ie,g=new o(q.current.fov,1,.1,1e4);g.position.set(0,8,-5);let _={uTime:{value:0},uCurvature:{value:1},uCurveA:{value:new r},uCurveB:{value:0},uFogNear:{value:v*.22},uFogFar:{value:v*.95},uTravel:{value:v},uStretch:{value:0},uPixel:{value:.001}},x=[],S=[],C=(e,t,n,r={})=>{let i=new te({vertexShader:e,fragmentShader:t,uniforms:{..._,...n},transparent:!0,depthWrite:!1,...r});return x.push(i),i},w=()=>({value:Array.from({length:b},()=>new p(1,1,1))}),E=new f(1,v,1,220);E.rotateX(-Math.PI/2),E.translate(0,0,-200),x.push(E);let D={uWidth:{value:1},uRoadColor:{value:new p},uLineColor:{value:new p},uBackground:{value:new p},uRoadWidth:{value:10},uMedian:{value:2},uLanes:{value:3},uTransparent:{value:0},uOpacity:{value:1}},O=C(ye,be,D,{transparent:!0,depthWrite:!0}),k=new h(E,O);k.frustumCulled=!1,k.renderOrder=0,k.layers.enable(1),m.add(k);let A=new d(new ae(new p(0,0,0),new p(0,0,-1)),24,1,7,!1);x.push(A);let j=(e,t,n)=>{let r=Ee(A),i=new Float32Array(1280),a=new Float32Array(1280),o=new Float32Array(320),c=new Float32Array(320);for(let e=0;e<ue;e++){let t=[Math.random(),Math.random(),Math.random(),Math.random()],n=[Math.random(),Math.random(),Math.random(),Math.random()*Math.random()],r=Math.random();for(let s=0;s<2;s++){let l=e*2+s;i.set(t,l*4),a.set(n,l*4),o[l]=s?.5:-.5,c[l]=r}}r.setAttribute(`aSeedA`,new s(i,4)),r.setAttribute(`aSeedB`,new s(a,4)),r.setAttribute(`aPair`,new s(o,1)),r.setAttribute(`aTone`,new s(c,1)),r.instanceCount=0,x.push(r);let u={uRoadX:{value:0},uRoadWidth:{value:10},uLanes:{value:3},uDirection:{value:e},uSpeedRange:{value:new l(...n)},uTrail:{value:1},uSize:{value:1},uColors:w(),uColorCount:{value:1},uFade:{value:new l(...t)}},d=(e,t,n,i)=>{let a=C(pe,me,{...u,uRadiusScale:{value:e},uSharp:{value:t},uMirror:{value:n},uIntensity:{value:1},uCore:{value:0}},{depthTest:!n});S.push(a);let o=new h(r,a);return o.frustumCulled=!1,o.renderOrder=i,n||o.layers.enable(1),m.add(o),a};return{geometry:r,uniforms:u,reflection:d(2.1,1.2,1,1),core:d(1,.85,0,3)}},M=j(1,[0,.6],[60,80]),N=j(-1,[1,.4],[120,160]),Oe=new i(1,1,1,8,1,!0);x.push(Oe);let P=Ee(Oe),ke=new Float32Array(640),Ae=new Float32Array(160),F=new Float32Array(160);for(let e=0;e<de;e++)for(let t=0;t<2;t++){let n=e*2+t;ke.set([Math.random(),Math.random(),Math.random(),Math.random()],n*4),Ae[n]=e+(t?.5:0),F[n]=t?1:-1}P.setAttribute(`aSeed`,new s(ke,4)),P.setAttribute(`aIndex`,new s(Ae,1)),P.setAttribute(`aSide`,new s(F,1)),P.instanceCount=0,x.push(P);let I={uCount:{value:20},uEdge:{value:11},uHeight:{value:1},uColors:w(),uColorCount:{value:1}},L=(e,t,n,r)=>{let i=C(he,ge,{...I,uRadiusScale:{value:e},uSharp:{value:t},uMirror:{value:n},uIntensity:{value:1},uCore:{value:0}},{depthTest:!n});S.push(i);let a=new h(P,i);return a.frustumCulled=!1,a.renderOrder=r,n||a.layers.enable(1),m.add(a),i},R={reflection:L(2.4,1.2,1,1),core:L(1,.8,0,3)},z=new re,B=new Float32Array(y*2*4),je=new Float32Array(y*2);for(let e=0;e<y;e++){let t=[Math.random(),Math.random(),Math.random(),Math.random()];B.set(t,e*8),B.set(t,e*8+4),je[e*2+1]=1}z.setAttribute(`position`,new oe(new Float32Array(y*2*3),3)),z.setAttribute(`aSeed`,new oe(B,4)),z.setAttribute(`aEnd`,new oe(je,1)),z.setDrawRange(0,0),x.push(z);let V={uSpread:{value:140},uColor:{value:new p(1,1,1)},uIntensity:{value:.5}},Me=C(_e,ve,V);S.push(Me);let H=new se(z,Me);H.frustumCulled=!1,H.renderOrder=4,m.add(H);let Ne=n.extensions.has(`EXT_color_buffer_float`)||n.extensions.has(`EXT_color_buffer_half_float`),U=Array.from({length:5},(e,t)=>{let n=new c(1,1,{type:Ne?a:ee,depthBuffer:t===0});return x.push(n),n}),W=new ie,Pe=new u(-1,1,1,-1,0,1),G=new f(2,2);x.push(G);let K=new h(G);K.frustumCulled=!1,W.add(K);let Le=(e,t)=>{let n=new te({vertexShader:xe,fragmentShader:e,uniforms:{uTexture:{value:null},uTexel:{value:new l},uStrength:{value:1},uCeiling:{value:1},uLight:{value:0}},depthTest:!1,depthWrite:!1,...t});return x.push(n),n},Re=Le(Se,{blending:0}),ze=Le(Ce,{blending:5,blendSrc:201,blendDst:201,blendSrcAlpha:201,blendDstAlpha:201}),J=Le(we,{blending:5,blendSrc:201}),Be=(e,t,r)=>{K.material=e,e.uniforms.uTexture.value=t.texture,e.uniforms.uTexel.value.set(1/t.width,1/t.height),n.setRenderTarget(r),n.render(W,Pe)},Ve=new le,He=0,Y={boost:0,held:!1,boosted:!1,fov:q.current.fov,fovVelocity:0,steerX:0,steerY:0,pointerX:0,pointerY:0,weights:[0,0,0,0,0],visible:!0},X={tail:``,head:``,poles:``,surface:``,light:null},Z=new p,Q=0,Ue=performance.now(),We=!0,Ge=e=>{let t=e.tailColors.join();t!==X.tail&&(X.tail=t,Te(M.uniforms.uColors,M.uniforms.uColorCount,e.tailColors));let n=e.headColors.join();n!==X.head&&(X.head=n,Te(N.uniforms.uColors,N.uniforms.uColorCount,e.headColors));let r=e.poleColors.join();r!==X.poles&&(X.poles=r,Te(I.uColors,I.uColorCount,e.poleColors));let i=[e.roadColor,e.lineColor,e.background,e.dustColor].join();if(i!==X.surface){X.surface=i,D.uRoadColor.value.fromArray(T(e.roadColor)),D.uLineColor.value.fromArray(T(e.lineColor)),V.uColor.value.fromArray(T(e.dustColor));let t=e.background===`transparent`,n=t?[0,0,0]:T(e.background);D.uBackground.value.fromArray(n),D.uTransparent.value=+!!t,Ve.setRGB(...n,ne),He=+!t}X.light!==e.light&&(X.light=e.light,S.forEach(t=>{t.blending=e.light?1:2,t.needsUpdate=!0}),J.blendDst=e.light?205:201,J.blendSrcAlpha=e.light?201:200,J.blendDstAlpha=e.light?205:201,J.uniforms.uLight.value=+!!e.light)},Ke=!1,qe=()=>{let t=Math.max(1,e.clientWidth),r=Math.max(1,e.clientHeight);n.setSize(t,r,!1),U.forEach((e,n)=>e.setSize(Math.max(1,Math.round(t/2**(n+1))),Math.max(1,Math.round(r/2**(n+1))))),g.aspect=t/r,g.updateProjectionMatrix()},Je=()=>{Ke=!0,Xe()},Ye=e=>{if(Q=0,Ke&&(Ke=!1,qe()),!We)return;let r=q.current,i=Math.min(.05,Math.max(.001,(e-Ue)/1e3));Ue=e,Ge(r);let a=Y.held&&r.interactive||r.boosting?1:0;Y.boost+=(a-Y.boost)*(1-Math.exp(-i/(a>Y.boost?.28:.85)));let o=r.speed*(t?.3:1)*(1+(r.boost-1)*Y.boost);_.uTime.value+=i*o,_.uStretch.value=Y.boost*1.1,_.uCurvature.value=r.curvature;let s=fe.indexOf(r.curve)-1,c=1-Math.exp(-i/.6);Y.weights=Y.weights.map((e,t)=>e+(+(t===s)-e)*c),_.uCurveA.value.set(Y.weights[0],Y.weights[1],Y.weights[2],Y.weights[3]),_.uCurveB.value=Y.weights[4];let l=r.roadWidth/2+r.medianWidth/2,u=.45+.55*r.roadOpacity;[M,N].forEach((e,t)=>{e.geometry.instanceCount=r.density*2,e.uniforms.uRoadX.value=t?l:-l,e.uniforms.uRoadWidth.value=r.roadWidth,e.uniforms.uLanes.value=r.lanes,e.uniforms.uTrail.value=r.trailLength,e.uniforms.uSize.value=r.lightSize,e.core.uniforms.uIntensity.value=r.light?.95:1+.35*Y.boost,e.core.uniforms.uCore.value=r.light?0:.75,e.reflection.uniforms.uIntensity.value=r.reflections*(r.light?.22:.42)*u}),P.instanceCount=r.poles*2,I.uCount.value=Math.max(1,r.poles),I.uEdge.value=r.roadWidth+r.medianWidth/2+.8,I.uHeight.value=r.poleHeight,R.core.uniforms.uIntensity.value=r.light?.9:1,R.core.uniforms.uCore.value=r.light?0:.6,R.reflection.uniforms.uIntensity.value=r.reflections*(r.light?.2:.38)*u,z.setDrawRange(0,r.dust*2),V.uIntensity.value=(r.light?.35:.45)*(1+Y.boost),V.uSpread.value=(r.roadWidth*2+r.medianWidth)*5,D.uWidth.value=r.roadWidth*2+r.medianWidth+3,D.uRoadWidth.value=r.roadWidth,D.uMedian.value=r.medianWidth,D.uLanes.value=r.lanes,D.uOpacity.value=r.roadOpacity,O.depthWrite=r.roadOpacity>.5;let d=t?r.fov:r.fov+(r.boostFov-r.fov)*Y.boost;Y.fovVelocity+=((d-Y.fov)*90-Y.fovVelocity*13)*i,Y.fov+=Y.fovVelocity*i,g.fov=Y.fov,_.uPixel.value=2*Math.tan(Y.fov*Math.PI/360)/Math.max(1,n.domElement.height);let ee=1-Math.exp(-i/.35),f=r.interactive?r.steer:0;Y.steerX+=(Y.pointerX*f-Y.steerX)*ee,Y.steerY+=(Y.pointerY*f-Y.steerY)*ee,g.position.set(Y.steerX*r.roadWidth*.45,8-Y.steerY*2.5,-5);let te=De(_.uTime.value,r.curvature),ne=1-Y.weights.reduce((e,t)=>e+t,0);if(Z.set(0,0,-10*ne),te.forEach((e,t)=>{Z.x+=e[0]*Y.weights[t],Z.y+=e[1]*Y.weights[t],Z.z+=e[2]*Y.weights[t]}),Z.x+=Y.steerX*2.5,Z.add(g.position),g.lookAt(Z),g.updateProjectionMatrix(),n.setRenderTarget(null),n.setClearColor(Ve,He),n.clear(),n.render(m,g),r.glow>0){let e=_.uPixel.value;_.uPixel.value=e*(n.domElement.height/U[0].height),g.layers.set(1),O.colorWrite=!1,n.setRenderTarget(U[0]),n.setClearColor(0,0),n.clear(),n.render(m,g),O.colorWrite=!0,g.layers.set(0),_.uPixel.value=e;for(let e=1;e<U.length;e++)Be(Re,U[e-1],U[e]);for(let e=U.length-1;e>1;e--)Be(ze,U[e],U[e-1]);J.uniforms.uStrength.value=r.glow*(r.light?.5:1.4),J.uniforms.uCeiling.value=r.glow*(r.light?.3:.5),Be(J,U[1],null)}Y.visible&&(Q=requestAnimationFrame(Ye))},Xe=()=>{!Q&&We&&Y.visible&&(Ue=performance.now(),Q=requestAnimationFrame(Ye))},Ze=e=>{Y.held!==e&&(Y.held=e,q.current.interactive&&(e?Ie.current.onBoostStart?.():Ie.current.onBoostEnd?.()))},Qe=e=>{(e.button===0||e.pointerType!==`mouse`)&&Ze(!0)},$=()=>Ze(!1),$e=t=>{let n=e.getBoundingClientRect();Y.pointerX=(t.clientX-n.left)/n.width*2-1,Y.pointerY=(t.clientY-n.top)/n.height*2-1},et=()=>{Y.pointerX=0,Y.pointerY=0},tt=e=>{q.current.interactive&&e.preventDefault()},nt=new ResizeObserver(Je);nt.observe(e);let rt=new IntersectionObserver(e=>{Y.visible=e.some(e=>e.isIntersecting),Y.visible&&Xe()});return rt.observe(e),e.addEventListener(`pointerdown`,Qe),e.addEventListener(`pointermove`,$e),e.addEventListener(`pointerleave`,et),e.addEventListener(`contextmenu`,tt),window.addEventListener(`pointerup`,$),window.addEventListener(`pointercancel`,$),window.addEventListener(`blur`,$),Je(),()=>{We=!1,cancelAnimationFrame(Q),nt.disconnect(),rt.disconnect(),e.removeEventListener(`pointerdown`,Qe),e.removeEventListener(`pointermove`,$e),e.removeEventListener(`pointerleave`,et),e.removeEventListener(`contextmenu`,tt),window.removeEventListener(`pointerup`,$),window.removeEventListener(`pointercancel`,$),window.removeEventListener(`blur`,$),x.forEach(e=>e.dispose()),n.dispose(),n.domElement.remove()}},[]),(0,_.jsx)(`div`,{ref:Fe,className:`${M}${W?` ${W}`:``}`,style:Pe})};export{N as default};