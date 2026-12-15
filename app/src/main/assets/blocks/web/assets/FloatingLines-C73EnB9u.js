import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=24,o=8,s=3,c=1.8,l=[`top`,`middle`,`bottom`],u={top:{x:10,y:.5,rotate:-.4},middle:{x:5,y:0,rotate:.2},bottom:{x:2,y:-.7,rotate:-1}},d={top:{offset:1,step:.2,light:.2,flip:1,depth:1,drift:.6},middle:{offset:2,step:.15,light:1,flip:0,depth:0,drift:1},bottom:{offset:1.5,step:.2,light:.32,flip:0,depth:.6,drift:1.4}},f=`#version 300 es
in vec2 aPosition;
void main() {
  gl_Position = vec4(aPosition, 0.0, 1.0);
}`,p=`#version 300 es
precision highp float;
precision highp int;
uniform vec2 uResolution;
uniform float uRatio;
uniform vec4 uWave[3];
uniform vec4 uShape[3];
uniform vec4 uParallax[3];
uniform int uCount[3];
uniform vec4 uLine[72];
uniform vec3 uLineColor[72];
uniform vec2 uMouseWarp[3];
uniform float uHaloReach;
uniform float uWidth;
uniform float uGlow;
uniform float uBrightness;
uniform float uFocus;
uniform float uEdgeFade;
uniform vec4 uMouse;
uniform float uBendRadius;
uniform float uBendStrength;
uniform vec4 uClicks[${s}];
uniform float uLight;
uniform float uOpaque;
uniform vec3 uBackground;
uniform float uOpacity;
uniform float uStyle;
uniform float uSpacing;
out vec4 outColor;

vec3 toSrgb(vec3 c) {
  return pow(max(c, 0.0), vec3(1.0 / 2.2));
}

vec3 inkOf(vec3 color) {
  float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
  return color * min(1.0, 0.16 / max(luma, 0.001));
}

vec2 warp(vec2 p, float rotate, float flip) {
  float angle = rotate * log(length(p) + 1.0);
  vec2 r = p * mat2(cos(angle), sin(angle), -sin(angle), cos(angle));
  if (flip > 0.5) r.x = -r.x;
  return r;
}

void main() {
  vec2 screen = (2.0 * gl_FragCoord.xy - uResolution) / uResolution.y;
  screen.y = -screen.y;
  for (int k = 0; k < ${s}; k++) {
    vec4 click = uClicks[k];
    if (click.w == 0.0) continue;
    float age = click.z;
    float turn = 1.9 * smoothstep(0.0, 0.23, age) * exp(-max(age - 0.23, 0.0) * 1.1) * click.w;
    float spread = 0.3 * (1.0 + age * 0.55);
    vec2 offset = screen - click.xy;
    float angle = turn * exp(-dot(offset, offset) / (spread * spread));
    screen = click.xy + mat2(cos(angle), sin(angle), -sin(angle), cos(angle)) * offset;
  }
  vec3 light = vec3(0.0);
  vec3 bloom = vec3(0.0);
  vec3 inkColor = vec3(0.0);
  float inkAlpha = 0.0;
  float aa = 0.75 * uRatio;
  float invSigma = 1.0 / max(uBendRadius * uBendRadius, 1e-4);
  float tight = 1.0 / (2.6 * uRatio);
  float wide = 1.0 / (11.0 * uRatio);

  for (int w = 0; w < 3; w++) {
    int count = uCount[w];
    if (count <= 0) continue;
    vec4 wave = uWave[w];
    vec4 shape = uShape[w];
    vec2 r = warp(screen + uParallax[w].xy, wave.z, shape.w);
    vec2 rm = uMouseWarp[w];
    float blur = uFocus * uParallax[w].z;
    float width = uWidth * (1.0 + blur * 2.5);
    float soft = aa * (1.0 + blur * 7.0);
    float energy = (uWidth + aa) / (width + soft) * shape.z;
    float cut = uHaloReach + width * 2.0 + soft;
    float sx = sin(r.x);
    float cx = cos(r.x);
    float along = r.x - rm.x;
    float pull = uMouse.z * exp(-along * along * invSigma);
    float level = r.y + wave.y;
    int first = w * ${a};

    for (int i = 0; i < ${a}; i++) {
      if (i >= count) break;
      vec4 line = uLine[first + i];
      float y = (sx * line.x + cx * line.y) * line.z;
      float near = 0.0;
      if (pull > 0.002) {
        float across = (y - wave.y) - rm.y;
        near = exp(-across * across * invSigma) * pull;
        float push = uBendStrength * near;
        y += across * (uBendStrength < 0.0 ? min(-push, 2.5) : -min(push, 0.9));
      }
      float m = level - y;
      float slope = length(vec2(dFdx(m), dFdy(m)));
      float d = abs(m) / max(slope, 1e-5);
      if (d < cut) {
        float gap = d;
        float size = width;
        if (uStyle > 0.5) {
          float period = uSpacing / (uResolution.y * 0.5);
          float cell = (fract((r.x + line.w) / period + float(i) * 0.37) - 0.5) * uSpacing;
          float span = uStyle > 1.5 ? max(uSpacing * 0.32 - width, 0.0) : 0.0;
          gap = length(vec2(max(abs(cell) - span, 0.0), d));
          size = uStyle > 1.5 ? width : width * 1.6;
        }
        float core = smoothstep(size + soft, size - soft, gap);
        float fall = 1.0 - d / cut;
        float halo = (exp(-gap * tight) * 0.3 + exp(-d * wide) * 0.02 * fall * fall) * uGlow;
        vec3 color = uLineColor[first + i];
        float lift = 1.0 + near * 0.8;
        light += color * core * energy * lift;
        bloom += color * halo * shape.z * lift;
        float a = clamp(clamp(core * energy * 1.15 + halo * shape.z * 0.12, 0.0, 1.0) * lift, 0.0, 1.0);
        inkColor = inkOf(color) * a + inkColor * (1.0 - a);
        inkAlpha = a + inkAlpha * (1.0 - a);
      }
    }
  }

  float edge = 1.0;
  if (uEdgeFade > 0.0) {
    float u = gl_FragCoord.x / uResolution.x;
    float fade = uEdgeFade * 0.45;
    float left = smoothstep(0.0, fade, u);
    float right = smoothstep(0.0, fade, 1.0 - u);
    edge = left * left * (3.0 - 2.0 * left) * right * right * (3.0 - 2.0 * right);
  }

  if (uLight > 0.5) {
    float alpha = inkAlpha * edge * uOpacity;
    vec3 ink = toSrgb(inkColor / max(inkAlpha, 1e-4));
    if (uOpaque > 0.5) {
      outColor = vec4(mix(uBackground, ink, alpha), 1.0);
    } else {
      outColor = vec4(ink * alpha, alpha);
    }
    return;
  }

  vec3 capped = 0.28 * (1.0 - exp(-bloom / 0.28));
  vec3 glow = toSrgb(1.0 - exp(-(light + capped) * uBrightness * 1.2)) * edge * uOpacity;
  if (uOpaque > 0.5) {
    outColor = vec4(uBackground + glow * (1.0 - uBackground), 1.0);
  } else {
    outColor = vec4(glow, max(glow.r, max(glow.g, glow.b)));
  }
}`,m=(e,t,n)=>Math.min(n,Math.max(t,e)),h=(e,t,n,r)=>{let i=n*Math.log(Math.hypot(e,t)+1),a=Math.cos(i),o=Math.sin(i),s=e*a+t*o;return[r>.5?-s:s,t*a-e*o]},g=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},_=e=>{let t=g(e,e.VERTEX_SHADER,f),n=g(e,e.FRAGMENT_SHADER,p),r=e.createProgram();return!t||!n||!r?null:(e.attachShader(r,t),e.attachShader(r,n),e.bindAttribLocation(r,0,`aPosition`),e.linkProgram(r),e.deleteShader(t),e.deleteShader(n),r)},v=(e,t)=>{if(!e.getProgramParameter(t,e.LINK_STATUS))return e.deleteProgram(t),null;let n={},r=e.getProgramParameter(t,e.ACTIVE_UNIFORMS);for(let i=0;i<r;i++){let r=e.getActiveUniform(t,i);r&&(n[r.name.replace(`[0]`,``)]=e.getUniformLocation(t,r.name))}return{program:t,uniforms:n}},y=(e,t,n)=>{t&&e.getProgramParameter(n,t.COMPLETION_STATUS_KHR)===!1?requestAnimationFrame(()=>y(e,t,n)):e.deleteProgram(n)},b=(e,t,n,r)=>typeof e==`number`?e:!Array.isArray(e)||e.length===0?r:e[t.indexOf(n)]??e[e.length-1]??r,x=({linesGradient:e=[`#e945f5`,`#ffffff`],enabledWaves:t=[`top`,`middle`,`bottom`],lineCount:n=10,lineDistance:f=6,topWavePosition:p,middleWavePosition:g,bottomWavePosition:x,animationSpeed:S=1,amplitude:C=1,lineWidth:w=1,lineStyle:T=`solid`,glow:E=1,brightness:D=1,depthOfField:O=.5,edgeFade:k=0,interactive:A=!0,bendRadius:j=5,bendStrength:M=-.5,mouseDamping:N=.05,parallax:P=!0,parallaxStrength:F=.2,clickSwirl:I=!0,intro:L=!0,mixBlendMode:R=`screen`,backgroundColor:z,lightMode:B=!1,opacity:V=1,dpr:H,className:U=``,style:W,...G})=>{let K=(0,r.useRef)(null),q=(0,r.useRef)(null),J=(0,r.useRef)(null),Y=Array.isArray(t)?t.filter(e=>l.includes(e)):l,X={stops:Array.isArray(e)&&e.length?e.slice(0,o):[`#ffffff`],waves:l.map(e=>{let t=Y.includes(e),r={...u[e],...e===`top`?p:e===`middle`?g:x};return{count:t?m(Math.round(b(n,Y,e,10)),0,a):0,distance:b(f,Y,e,6)*.01,position:r}}),animationSpeed:Math.max(0,S),amplitude:Math.max(0,C),lineWidth:Math.max(.1,w),style:T===`dashed`?2:+(T===`dotted`),glow:Math.max(0,E),brightness:Math.max(0,D),depthOfField:m(O,0,1),edgeFade:m(k,0,1),interactive:A,bendRadius:Math.max(.1,j),bendStrength:M,mouseDamping:m(N,0,1),parallax:P,parallaxStrength:Math.max(0,F),clickSwirl:I,intro:L,backgroundColor:z,lightMode:B,opacity:m(V,0,1),dpr:H},Z=(0,r.useRef)(X);return Z.current=X,(0,r.useEffect)(()=>{let e=K.current,t=q.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1});if(!e||!t||!n)return;let r=n.getExtension(`KHR_parallel_shader_compile`),i=_(n),o=i&&!r?v(n,i):null;if(!i||!r&&!o)return;o&&(i=null);let u=n.createBuffer(),f=n.createVertexArray();n.bindVertexArray(f),n.bindBuffer(n.ARRAY_BUFFER,u),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,3,-1,-1,3]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let p,g=new Map,b=(e,t)=>{if(!e)return t;let n=String(e),r=g.get(n);if(r)return r;let i=t,a=/^#([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(n);if(a){let e=a[1].length===3?a[1].replace(/./g,e=>e+e):a[1],t=parseInt(e,16);i=[(t>>16)/255,(t>>8&255)/255,(t&255)/255]}else if(p===void 0&&(p=document.createElement(`canvas`).getContext(`2d`,{willReadFrequently:!0})),p){p.clearRect(0,0,1,1),p.fillStyle=`#000000`,p.fillStyle=n,p.fillRect(0,0,1,1);let[e,t,r]=p.getImageData(0,0,1,1).data;i=[e/255,t/255,r/255]}return g.set(n,i),i},x=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,S={x:0,y:0,nx:0,ny:0,vx:0,inside:!1},C={x:0,y:0,influence:0,px:0,py:0},w=[],T=new Float32Array(12),E=new Float32Array(12),D=new Float32Array(12),O=new Int32Array(3),k=new Float32Array(288),A=new Float32Array(216),j=new Float32Array(6),M=new Float32Array(12),N=0,P=Z.current.intro&&!x?0:1,F=0,I=0,L=!0,R=()=>{if(!o)return;let r=o.uniforms,i=Z.current,s=t.width,c=t.height,u=P*P*(3-2*P),p=s/Math.max(1,e.clientWidth),g=i.stops.map(e=>b(e,[1,1,1]).map(e=>e**2.2)),_=(2*C.x-s)/c,v=-(2*C.y-c)/c;i.waves.forEach((e,t)=>{let n=d[l[t]],{x:r,y:o,rotate:s}=e.position,c=C.px*n.drift,f=-C.py*n.drift;T.set([r,o,s,0],t*4),E.set([n.offset,n.step,n.light,n.flip],t*4),D.set([c,f,n.depth,0],t*4),j.set(h(_+c,v+f,s,n.flip),t*2),O[t]=e.count;for(let o=0;o<e.count;o++){let s=n.offset+n.step*o,c=e.distance*o+r,l=c+s+N*.1,d=Math.sin(s+N*.2)*.3*i.amplitude*u,f=t*a+o;k.set([Math.cos(l),Math.sin(l),d,c],f*4);let p=(e.count>1?o/(e.count-1):0)*Math.max(g.length-1,0),h=Math.min(Math.floor(p),Math.max(g.length-2,0)),_=Math.min(h+1,g.length-1),v=m(p-h,0,1),y=v*v*(3-2*v);for(let e=0;e<3;e++)A[f*3+e]=g[h][e]+(g[_][e]-g[h][e])*y}}),M.fill(0),w.forEach((e,t)=>M.set([e.x,e.y,e.age,e.spin],t*4)),n.viewport(0,0,s,c),n.useProgram(o.program),n.bindVertexArray(f),n.uniform2f(r.uResolution,s,c),n.uniform1f(r.uRatio,p),n.uniform4fv(r.uWave,T),n.uniform4fv(r.uShape,E),n.uniform4fv(r.uParallax,D),n.uniform1iv(r.uCount,O),n.uniform4fv(r.uLine,k),n.uniform3fv(r.uLineColor,A),n.uniform2fv(r.uMouseWarp,j),n.uniform1f(r.uHaloReach,11*p*Math.log(160*i.glow+1)),n.uniform1f(r.uWidth,i.lineWidth*.5*p),n.uniform1f(r.uGlow,i.glow),n.uniform1f(r.uBrightness,i.brightness*u),n.uniform1f(r.uFocus,i.depthOfField),n.uniform1f(r.uEdgeFade,i.edgeFade),n.uniform4f(r.uMouse,C.x,C.y,C.influence,0),n.uniform1f(r.uBendRadius,i.bendRadius*.09),n.uniform1f(r.uBendStrength,i.bendStrength*2.5),n.uniform4fv(r.uClicks,M),n.uniform1f(r.uLight,+!!i.lightMode),n.uniform1f(r.uOpaque,+!!i.backgroundColor),n.uniform3fv(r.uBackground,b(i.backgroundColor,i.lightMode?[1,1,1]:[0,0,0])),n.uniform1f(r.uOpacity,i.opacity*u),n.uniform1f(r.uStyle,i.style),n.uniform1f(r.uSpacing,(i.style===2?22:9)*p),n.drawArrays(n.TRIANGLES,0,3)},z=e=>{if(F=0,!L||document.hidden)return;if(!o){if(!i||!r)return;if(!n.getProgramParameter(i,r.COMPLETION_STATUS_KHR)){F=requestAnimationFrame(z);return}if(o=v(n,i),i=null,!o)return}let t=Z.current,a=I?m((e-I)/1e3,5e-4,.05):1/60;I=e;let s=+!x;N+=a*t.animationSpeed*s,t.intro&&!x&&P<1?P=Math.min(1,P+a/c):(!t.intro||x)&&(P=1);let l=1-(1-t.mouseDamping)**(a*60),u=t.interactive&&S.inside&&!x;u&&(C.x+=(S.x-C.x)*l,C.y+=(S.y-C.y)*l),C.influence+=(+!!u-C.influence)*l;let d=t.parallax&&u?S.nx*t.parallaxStrength:0,f=t.parallax&&u?S.ny*t.parallaxStrength:0;C.px+=(d-C.px)*l,C.py+=(f-C.py)*l;for(let e=w.length-1;e>=0;e--)w[e].age+=a,w[e].age>4&&w.splice(e,1);R(),F=requestAnimationFrame(z)},B=()=>{!F&&L&&!document.hidden&&(F=requestAnimationFrame(z))},V=()=>{let n=Z.current,r=Math.max(1,e.clientWidth),i=Math.max(1,e.clientHeight),a=Math.min(n.dpr||window.devicePixelRatio||1,2);t.width=Math.max(1,Math.round(r*a)),t.height=Math.max(1,Math.round(i*a)),R(),B()},H=n=>{let r=e.getBoundingClientRect(),i=n.clientX-r.left,a=n.clientY-r.top,o=t.width/Math.max(1,r.width);S.inside=i>=0&&a>=0&&i<=r.width&&a<=r.height;let s=i*o;Math.abs(s-S.x)>.5&&(S.vx=s-S.x),S.x=s,S.y=(r.height-a)*o,S.nx=i/Math.max(1,r.width)-.5,S.ny=.5-a/Math.max(1,r.height)},U=e=>{let t=S.inside;H(e),S.inside&&!t&&C.influence<.05&&(C.x=S.x,C.y=S.y),B()},W=e=>{if(H(e),!S.inside||!Z.current.clickSwirl||x)return;let n=(2*S.x-t.width)/t.height,r=-(2*S.y-t.height)/t.height;w.unshift({x:n,y:r,age:0,spin:S.vx<0?-1:1}),w.length>s&&w.pop(),B()},G=e=>{e.pointerType!==`mouse`&&(S.inside=!1)},Y=()=>{S.inside=!1},X=()=>{I=0,B()},Q=new ResizeObserver(V);Q.observe(e);let $=new IntersectionObserver(e=>{L=e.some(e=>e.isIntersecting),L&&(I=0,B())});$.observe(e),window.addEventListener(`pointermove`,U,{passive:!0}),window.addEventListener(`pointerdown`,W,{passive:!0}),window.addEventListener(`pointerup`,G,{passive:!0}),window.addEventListener(`pointercancel`,G,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,Y),document.addEventListener(`visibilitychange`,X),V();let ee=Z.current.dpr;return J.current=()=>{let e=Z.current;e.dpr===ee?(F||R(),B()):(ee=e.dpr,V())},()=>{cancelAnimationFrame(F),J.current=null,Q.disconnect(),$.disconnect(),window.removeEventListener(`pointermove`,U),window.removeEventListener(`pointerdown`,W),window.removeEventListener(`pointerup`,G),window.removeEventListener(`pointercancel`,G),document.documentElement.removeEventListener(`pointerleave`,Y),document.removeEventListener(`visibilitychange`,X),o&&n.deleteProgram(o.program),n.deleteBuffer(u),n.deleteVertexArray(f),t.isConnected?i&&y(n,r,i):n.getExtension(`WEBGL_lose_context`)?.loseContext()}},[]),(0,r.useEffect)(()=>{J.current?.()}),(0,i.jsx)(`div`,{ref:K,className:[`relative h-full w-full overflow-hidden`,U].filter(Boolean).join(` `),style:{...W,mixBlendMode:B||z?`normal`:R},...G,children:(0,i.jsx)(`canvas`,{ref:q,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{x as default};