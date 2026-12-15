import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";import{On as r,Rt as i,Wt as a,an as o,b as s,in as c,kn as l,r as u,rn as d,yt as f}from"./three.module-fLgvj04k.js";var p=e(n(),1),m=t(),h=8,g=`
#define MAX_COLORS ${h}
uniform vec2 uCanvas;
uniform float uTime;
uniform float uSpeed;
uniform vec2 uRot;
uniform int uColorCount;
uniform vec3 uColors[MAX_COLORS];
uniform int uTransparent;
uniform float uScale;
uniform float uFrequency;
uniform float uWarpStrength;
uniform vec2 uPointer; // in NDC [-1,1]
uniform float uMouseInfluence;
uniform float uParallax;
uniform float uNoise;
uniform int uIterations;
uniform float uIntensity;
uniform float uBandWidth;
varying vec2 vUv;

void main() {
  float t = uTime * uSpeed;
  vec2 p = vUv * 2.0 - 1.0;
  p += uPointer * uParallax * 0.1;
  vec2 rp = vec2(p.x * uRot.x - p.y * uRot.y, p.x * uRot.y + p.y * uRot.x);
  vec2 q = vec2(rp.x * (uCanvas.x / uCanvas.y), rp.y);
  q /= max(uScale, 0.0001);
  q /= 0.5 + 0.2 * dot(q, q);
  q += 0.2 * cos(t) - 7.56;
  vec2 shift = vec2(0.2 * cos(t) - 7.56);
  vec2 toward = (uPointer - rp);
  q += toward * uMouseInfluence * 0.2;

    for (int j = 0; j < 5; j++) {
      if (j >= uIterations - 1) break;
      vec2 rr = sin(1.5 * (q.yx * uFrequency) + 2.0 * cos(q * uFrequency));
      q += (rr - q) * 0.15;
      shift *= 0.85;
    }

    vec3 col = vec3(0.0);
    float a = 1.0;

    if (uColorCount > 0) {
      vec2 s = q;
      vec3 sumCol = vec3(0.0);
      float cover = 0.0;
      for (int i = 0; i < MAX_COLORS; ++i) {
            if (i >= uColorCount) break;
            s -= 0.01;
            vec2 r = sin(1.5 * (s.yx * uFrequency) + 2.0 * cos(s * uFrequency));
            float m0 = length(r + sin(5.0 * r.y * uFrequency - 3.0 * t + float(i)) / 4.0);
            float kBelow = clamp(uWarpStrength, 0.0, 1.0);
            float kMix = pow(kBelow, 0.3); // strong response across 0..1
            float gain = 1.0 + max(uWarpStrength - 1.0, 0.0); // allow >1 to amplify displacement
            vec2 disp = (r - s) * kBelow;
            vec2 warped = s + disp * gain;
            float spare = 1.0 - kBelow * gain;
            if (spare != 0.0) warped -= shift * spare;
            float m1 = length(warped + sin(5.0 * warped.y * uFrequency - 3.0 * t + float(i)) / 4.0);
            float m = mix(m0, m1, kMix);
            float w = 1.0 - exp(-uBandWidth / exp(uBandWidth * m));
            sumCol += uColors[i] * w;
            cover = max(cover, w);
      }
      col = clamp(sumCol, 0.0, 1.0);
      a = uTransparent > 0 ? cover : 1.0;
    } else {
        vec2 s = q;
        for (int k = 0; k < 3; ++k) {
            s -= 0.01;
            vec2 r = sin(1.5 * (s.yx * uFrequency) + 2.0 * cos(s * uFrequency));
            float m0 = length(r + sin(5.0 * r.y * uFrequency - 3.0 * t + float(k)) / 4.0);
            float kBelow = clamp(uWarpStrength, 0.0, 1.0);
            float kMix = pow(kBelow, 0.3);
            float gain = 1.0 + max(uWarpStrength - 1.0, 0.0);
            vec2 disp = (r - s) * kBelow;
            vec2 warped = s + disp * gain;
            float spare = 1.0 - kBelow * gain;
            if (spare != 0.0) warped -= shift * spare;
            float m1 = length(warped + sin(5.0 * warped.y * uFrequency - 3.0 * t + float(k)) / 4.0);
            float m = mix(m0, m1, kMix);
            col[k] = 1.0 - exp(-uBandWidth / exp(uBandWidth * m));
        }
        a = uTransparent > 0 ? max(max(col.r, col.g), col.b) : 1.0;
    }

    col *= uIntensity;

    if (uNoise > 0.0001) {
      float n = fract(sin(dot(gl_FragCoord.xy + vec2(uTime), vec2(12.9898, 78.233))) * 43758.5453123);
      col += (n - 0.5) * uNoise;
      col = clamp(col, 0.0, 1.0);
    }

    vec3 rgb = (uTransparent > 0) ? col * a : col;
    gl_FragColor = vec4(rgb, a);
}
`,_=`
varying vec2 vUv;
void main() {
  vUv = uv;
  gl_Position = vec4(position, 1.0);
}
`;function v({className:e,style:t,rotation:n=90,speed:v=.2,colors:y=[],transparent:b=!0,autoRotate:x=0,scale:S=1,frequency:C=1,warpStrength:w=1,mouseInfluence:T=1,parallax:E=.5,noise:D=.15,iterations:O=1,intensity:k=1.5,bandWidth:A=6}){let j=(0,p.useRef)(null),M=(0,p.useRef)(null),N=(0,p.useRef)(null),P=(0,p.useRef)(null),F=(0,p.useRef)(null),I=(0,p.useRef)(n),L=(0,p.useRef)(x),R=(0,p.useRef)(new r(0,0)),z=(0,p.useRef)(new r(0,0)),B=(0,p.useRef)(8),V={speed:v,scale:S,frequency:C,warpStrength:w,mouseInfluence:T,parallax:E,noise:D,iterations:O,intensity:k,bandWidth:A,transparent:b},H=(0,p.useRef)(V);return H.current=V,(0,p.useEffect)(()=>{let e=j.current,t=H.current,n=new c,p=new i(-1,1,1,-1,0,1),m=new a(2,2),v=Array.from({length:h},()=>new l(0,0,0)),y=new o({vertexShader:_,fragmentShader:g,uniforms:{uCanvas:{value:new r(1,1)},uTime:{value:0},uSpeed:{value:t.speed},uRot:{value:new r(1,0)},uColorCount:{value:0},uColors:{value:v},uTransparent:{value:+!!t.transparent},uScale:{value:t.scale},uFrequency:{value:t.frequency},uWarpStrength:{value:t.warpStrength},uPointer:{value:new r(0,0)},uMouseInfluence:{value:t.mouseInfluence},uParallax:{value:t.parallax},uNoise:{value:t.noise},uIterations:{value:t.iterations},uIntensity:{value:t.intensity},uBandWidth:{value:t.bandWidth}},premultipliedAlpha:!0,transparent:!0});P.current=y;let b=new f(m,y);n.add(b);let x=new u({antialias:!1,powerPreference:`high-performance`,alpha:!0});M.current=x,x.outputColorSpace=d,x.setPixelRatio(Math.min(window.devicePixelRatio||1,2)),x.setClearColor(0,+!t.transparent),x.domElement.style.width=`100%`,x.domElement.style.height=`100%`,x.domElement.style.display=`block`,e.appendChild(x.domElement);let S=new s,C=()=>{let t=e.clientWidth||1,r=e.clientHeight||1;x.setSize(t,r,!1),y.uniforms.uCanvas.value.set(t,r),x.render(n,p)};if(C(),`ResizeObserver`in window){let t=new ResizeObserver(C);t.observe(e),F.current=t}else window.addEventListener(`resize`,C);let w=0,T=!0,E=!1,D=()=>{if(N.current=null,!T||document.hidden)return;let e=S.getDelta(),t=E?0:e;E=!1,w+=t,y.uniforms.uTime.value=w;let r=(I.current%360+L.current*w)*Math.PI/180,i=Math.cos(r),a=Math.sin(r);y.uniforms.uRot.value.set(i,a);let o=z.current,s=R.current,c=Math.min(1,t*B.current);o.lerp(s,c),y.uniforms.uPointer.value.copy(o),x.render(n,p),N.current=requestAnimationFrame(D)},O=()=>{N.current===null&&T&&!document.hidden&&(E=!0,N.current=requestAnimationFrame(D))},k=()=>{document.hidden||(E=!0,O())},A=new IntersectionObserver(e=>{T=e.some(e=>e.isIntersecting),O()});return A.observe(e),document.addEventListener(`visibilitychange`,k),N.current=requestAnimationFrame(D),()=>{N.current!==null&&cancelAnimationFrame(N.current),A.disconnect(),document.removeEventListener(`visibilitychange`,k),F.current?F.current.disconnect():window.removeEventListener(`resize`,C),m.dispose(),y.dispose(),x.dispose(),x.forceContextLoss(),x.domElement&&x.domElement.parentElement===e&&e.removeChild(x.domElement)}},[]),(0,p.useEffect)(()=>{let e=P.current,t=M.current;if(!e)return;I.current=n,L.current=x,e.uniforms.uSpeed.value=v,e.uniforms.uScale.value=S,e.uniforms.uFrequency.value=C,e.uniforms.uWarpStrength.value=w,e.uniforms.uMouseInfluence.value=T,e.uniforms.uParallax.value=E,e.uniforms.uNoise.value=D,e.uniforms.uIterations.value=O,e.uniforms.uIntensity.value=k,e.uniforms.uBandWidth.value=A;let r=(y||[]).filter(Boolean).slice(0,h).map(e=>{let t=e.replace(`#`,``).trim(),n=t.length===3?[parseInt(t[0]+t[0],16),parseInt(t[1]+t[1],16),parseInt(t[2]+t[2],16)]:[parseInt(t.slice(0,2),16),parseInt(t.slice(2,4),16),parseInt(t.slice(4,6),16)];return new l(n[0]/255,n[1]/255,n[2]/255)});for(let t=0;t<h;t++){let n=e.uniforms.uColors.value[t];t<r.length?n.copy(r[t]):n.set(0,0,0)}e.uniforms.uColorCount.value=r.length,e.uniforms.uTransparent.value=+!!b,t&&t.setClearColor(0,+!b)},[n,x,v,S,C,w,T,E,D,O,k,A,y,b]),(0,p.useEffect)(()=>{let e=P.current,t=j.current;if(!e||!t)return;let n=e=>{let n=t.getBoundingClientRect(),r=(e.clientX-n.left)/(n.width||1)*2-1,i=-((e.clientY-n.top)/(n.height||1)*2-1);R.current.set(r,i)};return t.addEventListener(`pointermove`,n),()=>{t.removeEventListener(`pointermove`,n)}},[]),(0,m.jsx)(`div`,{ref:j,className:`w-full h-full relative overflow-hidden ${e}`,style:t})}export{v as default};