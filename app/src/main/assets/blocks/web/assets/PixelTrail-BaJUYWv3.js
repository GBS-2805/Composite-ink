import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=512,o=256,s={square:0,circle:1,diamond:2},c={fade:0,shrink:1,dither:2},l=e=>e,u=`#version 300 es
in vec2 a_position;
void main() {
  gl_Position = vec4(a_position, 0.0, 1.0);
}
`,d=`#version 300 es
precision highp float;
uniform sampler2D u_trail;
uniform sampler2D u_image;
uniform sampler2D u_age;
uniform vec2 u_resolution;
uniform float u_gridSize;
uniform float u_sigma;
uniform vec3 u_color;
uniform vec3 u_trailColor;
uniform float u_ramp;
uniform float u_shine;
uniform float u_glow;
uniform int u_shape;
uniform int u_decay;
uniform float u_gap;
uniform float u_sparkle;
uniform float u_time;
uniform float u_hasImage;
out vec4 outColor;

const float BAYER[16] = float[16](0.0, 8.0, 2.0, 10.0, 12.0, 4.0, 14.0, 6.0, 3.0, 11.0, 1.0, 9.0, 15.0, 7.0, 13.0, 5.0);
const vec3 LIGHT = vec3(-0.42, 0.58, 0.7);

float hash(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float erfApprox(float x) {
  float s = sign(x);
  x = abs(x);
  float t = 1.0 / (1.0 + 0.3275911 * x);
  float y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-x * x);
  return s * y;
}

float cellValue(ivec2 c) {
  vec2 center = (vec2(c) + 0.5) / u_gridSize;
  if (center.x < 0.0 || center.y < 0.0 || center.x > 1.0 || center.y > 1.0) return 0.0;
  float t = texelFetch(u_trail, clamp(ivec2(center * 512.0), ivec2(0), ivec2(511)), 0).r;
  if (t <= 0.0) return 0.0;
  if (u_sparkle > 0.0) {
    float n = hash(vec2(c) + floor(u_time * 14.0) * 7.31);
    float dim = 1.0 - t;
    if (n < u_sparkle * dim * 0.35) t = max(t, 0.85);
    else if (n > 1.0 - u_sparkle * dim * 0.5) t = 0.0;
  }
  if (u_decay == 2 && t * 2.2 <= (BAYER[(c.y & 3) * 4 + (c.x & 3)] + 0.5) / 16.0) return 0.0;
  return t;
}

vec3 baseColor(ivec2 owner, vec2 uv) {
  if (u_hasImage > 0.5) return texelFetch(u_image, clamp(owner, ivec2(0), ivec2(textureSize(u_image, 0)) - 1), 0).rgb;
  if (u_ramp > 0.5) return mix(u_trailColor, u_color, smoothstep(0.05, 0.95, texture(u_age, uv).r));
  return u_color;
}

vec3 tone(vec3 base, float strength) {
  vec3 body = mix(base * 0.55, base, smoothstep(0.3, 0.75, strength));
  return mix(body, mix(base, vec3(1.0), 0.22), smoothstep(0.85, 1.0, strength) * u_shine);
}

float seams(vec2 q, float cs) {
  if (u_gap <= 0.0) return 0.0;
  vec2 f = fract(q / cs);
  float border = min(min(f.x, 1.0 - f.x), min(f.y, 1.0 - f.y)) * cs;
  float width = max(1.0, u_gap * cs * 0.5);
  return 1.0 - smoothstep(width - 0.75, width + 0.75, border);
}

vec3 shade(vec3 base, vec3 n) {
  vec3 l = normalize(LIGHT);
  vec3 h = normalize(l + vec3(0.0, 0.0, 1.0));
  float lit = dot(n, l) - l.z;
  vec3 color = base * (1.0 + lit * 0.9 * u_shine);
  float spec = pow(max(dot(n, h), 0.0), 64.0) * 0.85 + pow(max(dot(n, h), 0.0), 10.0) * 0.08;
  color += spec * u_shine * mix(vec3(1.0), base, 0.15) * step(0.001, 1.0 - n.z);
  return clamp(color, 0.0, 1.0);
}

void main() {
  float maxRes = max(u_resolution.x, u_resolution.y);
  vec2 q = gl_FragCoord.xy - 0.5 * u_resolution + 0.5 * maxRes;
  vec2 uv = q / maxRes;
  float cs = maxRes / u_gridSize;
  ivec2 base = ivec2(floor(q / cs));

  float alpha = 0.0;
  vec3 color = vec3(0.0);

  if (u_sigma > 0.0) {
    float inv = 0.70710678 / u_sigma;
    float norm = 0.39894228 / u_sigma;
    float spread = 0.5 / (u_sigma * u_sigma);
    int reach = int(clamp(ceil(3.0 * u_sigma / cs), 1.0, 3.0));
    float field = 0.0;
    vec2 grad = vec2(0.0);
    float best = -1.0;
    ivec2 owner = base;
    float wx[7];
    float gx[7];
    float wy[7];
    float gy[7];
    for (int i = 0; i < 7; i++) {
      int offset = i - 3;
      if (abs(offset) > reach) continue;
      vec2 lo = vec2(base + ivec2(offset)) * cs - q;
      vec2 hi = lo + cs;
      wx[i] = 0.5 * (erfApprox(hi.x * inv) - erfApprox(lo.x * inv));
      wy[i] = 0.5 * (erfApprox(hi.y * inv) - erfApprox(lo.y * inv));
      gx[i] = norm * (exp(-lo.x * lo.x * spread) - exp(-hi.x * hi.x * spread));
      gy[i] = norm * (exp(-lo.y * lo.y * spread) - exp(-hi.y * hi.y * spread));
    }
    for (int j = 0; j < 7; j++) {
      if (abs(j - 3) > reach) continue;
      for (int i = 0; i < 7; i++) {
        if (abs(i - 3) > reach) continue;
        ivec2 c = base + ivec2(i - 3, j - 3);
        float t = cellValue(c);
        if (t <= 0.0) continue;
        float weight = t * wx[i] * wy[j];
        field += weight;
        grad += t * vec2(gx[i] * wy[j], wx[i] * gy[j]);
        if (weight > best) {
          best = weight;
          owner = c;
        }
      }
    }
    float edge = max(0.0263, length(grad) * 0.6);
    alpha = smoothstep(0.5 - edge, 0.5 + edge, field);
    if (alpha > 0.0) {
      vec3 n = normalize(vec3(-grad * cs * 0.55, 1.0));
      float strength = max(cellValue(base), field);
      vec3 body = tone(baseColor(owner, uv), strength);
      body *= 1.0 - seams(q, cs) * 0.32;
      color = shade(body, n);
    }
  } else {
    float t = cellValue(base);
    if (t > 0.0) {
      float halfSize = 0.5 * (1.0 - u_gap);
      float fade = t;
      if (u_decay == 1) {
        halfSize *= sqrt(clamp(t * 2.5, 0.0, 1.0));
        fade = 1.0;
      } else if (u_decay == 2) {
        fade = 1.0;
      }
      vec2 local = fract(q / cs) - 0.5;
      float d;
      vec2 dir;
      if (u_shape == 1) {
        d = length(local) - halfSize;
        dir = normalize(local + 1e-5);
      } else if (u_shape == 2) {
        d = (abs(local.x) + abs(local.y) - halfSize * 1.2) * 0.7071;
        dir = sign(local) * 0.7071;
      } else {
        vec2 a = abs(local) - halfSize;
        d = max(a.x, a.y);
        dir = a.x > a.y ? vec2(sign(local.x), 0.0) : vec2(0.0, sign(local.y));
      }
      float px = 1.0 / cs;
      float coverage = clamp(0.5 - d / px, 0.0, 1.0);
      alpha = coverage * fade;
      if (alpha > 0.0) {
        float bevel = smoothstep(-0.16 * (1.0 - u_gap), 0.0, d);
        vec3 n = normalize(vec3(dir * bevel * 0.9, 1.0));
        color = shade(tone(baseColor(base, uv), t), n);
      }
    }
  }

  vec4 pixel = vec4(color * alpha, alpha);
  if (u_glow > 0.0) {
    float glow = texture(u_trail, uv).r;
    float amount = smoothstep(0.0, 0.7, glow) * u_glow * 0.55 * (1.0 - alpha);
    vec3 tint = u_hasImage > 0.5 ? texture(u_image, uv).rgb : (u_ramp > 0.5 ? mix(u_trailColor, u_color, 0.5) : u_color);
    pixel += vec4(tint * amount, amount);
  }
  if (pixel.a <= 0.002) discard;
  outColor = pixel;
}
`,f=(()=>{let e=null;return(t,n)=>{if(typeof document>`u`)return n;if(!e){let t=document.createElement(`canvas`);t.width=1,t.height=1,e=t.getContext(`2d`,{willReadFrequently:!0})}if(!e)return n;e.clearRect(0,0,1,1),e.fillStyle=`#000`,e.fillStyle=t,e.fillRect(0,0,1,1);let[r,i,a]=e.getImageData(0,0,1,1).data;return[r/255,i/255,a/255]}})(),p=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null};function m({gridSize:e=40,trailSize:t=.1,maxAge:n=250,interpolate:m=5,easingFunction:h=l,gooeyFilter:g={strength:2},color:_=`#ffffff`,trailColor:v,shape:y=`square`,gap:b=.08,decay:x=`fade`,flow:S=0,gravity:C=0,sparkle:w=0,clickBurst:T=!1,shine:E=.6,glow:D=.4,imageSrc:O,dpr:k,className:A=``,style:j}){let M=(0,r.useRef)(null),N=(0,r.useRef)(null),P=(0,r.useRef)(null),F=(0,r.useRef)(null);return F.current={gridSize:Math.max(1,e),trailSize:Math.max(0,t),maxAge:Math.max(1,n),interpolate:m,ease:h||l,goo:g?Math.max(0,g.strength??2):0,color:f(_,[1,1,1]),trailColor:v?f(v,[1,1,1]):null,shape:s[y]??0,gap:Math.min(Math.max(b,0),.9),decay:c[x]??0,flow:Math.min(Math.max(S,0),1),gravity:Math.min(Math.max(C,-1),1),sparkle:Math.min(Math.max(w,0),1),clickBurst:T,shine:Math.min(Math.max(E,0),1),glow:Math.min(Math.max(D,0),1),dpr:k},(0,r.useEffect)(()=>{let e=M.current,t=N.current;if(!e||!t)return;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,powerPreference:`high-performance`});if(!n)return;let r=p(n,n.VERTEX_SHADER,u),i=p(n,n.FRAGMENT_SHADER,d),s=n.createProgram();if(!r||!i||!s||(n.attachShader(s,r),n.attachShader(s,i),n.linkProgram(s),n.deleteShader(r),n.deleteShader(i),!n.getProgramParameter(s,n.LINK_STATUS)))return;n.useProgram(s);let c={},l=n.getProgramParameter(s,n.ACTIVE_UNIFORMS);for(let e=0;e<l;e++){let t=n.getActiveUniform(s,e);t&&(c[t.name]=n.getUniformLocation(s,t.name))}let f=n.createVertexArray(),m=n.createBuffer();n.bindVertexArray(f),n.bindBuffer(n.ARRAY_BUFFER,m),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let h=e=>{let t=n.createTexture();return n.activeTexture(n.TEXTURE0+e),n.bindTexture(n.TEXTURE_2D,t),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.NEAREST),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.NEAREST),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,1,1,0,n.RGBA,n.UNSIGNED_BYTE,new Uint8Array([0,0,0,255])),t},g=h(0);n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR);let _=h(1),v=h(2);n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.uniform1i(c.u_trail,0),n.uniform1i(c.u_image,1),n.uniform1i(c.u_age,2);let y=document.createElement(`canvas`);y.width=a,y.height=a;let b=y.getContext(`2d`);if(!b)return;b.fillStyle=`black`,b.fillRect(0,0,a,a);let x=document.createElement(`canvas`);x.width=o,x.height=o;let S=x.getContext(`2d`);if(!S)return;let C={alive:!0,raf:0,last:0,time:0,visible:!0,width:1,height:1,ratio:1,points:[],force:0,image:null,imageReady:!1,imageCells:0,imageWidth:0,imageHeight:0,pointer:{x:0,y:0,at:0,vx:0,vy:0,inside:!1}},w=(e,t,n,r)=>{let i=F.current,{points:a}=C,o=a[a.length-1];if(o){let s=o.x-e,c=o.y-t,l=s*s+c*c,u=Math.max(.3,Math.min(l*1e4,1));if(C.force=u,i.interpolate){let e=Math.ceil(l/(i.trailSize*.5/i.interpolate)**2);if(e>1)for(let t=1;t<e;t++)a.push({x:o.x-s/e*t,y:o.y-c/e*t,age:0,force:u,vx:n,vy:r})}}a.push({x:e,y:t,age:0,force:C.force,vx:n,vy:r})},T=e=>{let t=F.current,n=e.x*a,r=(1-e.y)*a,i=1;i=e.age<t.maxAge*.3?t.ease(e.age/(t.maxAge*.3)):t.ease(1-(e.age-t.maxAge*.3)/(t.maxAge*.7)),i*=e.force,b.globalCompositeOperation=`screen`;let s=a*t.trailSize*i,c=b.createRadialGradient(n,r,Math.max(0,s*.25),n,r,Math.max(0,s));if(c.addColorStop(0,`rgba(255, 255, 255, 0.2)`),c.addColorStop(1,`rgba(0, 0, 0, 0.0)`),b.beginPath(),b.fillStyle=c,b.arc(n,r,Math.max(0,s),0,Math.PI*2),b.fill(),!t.trailColor||s<=0)return;let l=o/a,u=Math.round(255*Math.min(Math.max(1-e.age/t.maxAge,0),1)),d=S.createRadialGradient(n*l,r*l,0,n*l,r*l,s*l);d.addColorStop(0,`rgb(${u}, ${u}, ${u})`),d.addColorStop(.75,`rgb(${u}, ${u}, ${u})`),d.addColorStop(1,`rgba(0, 0, 0, 0)`),S.globalCompositeOperation=`lighten`,S.beginPath(),S.fillStyle=d,S.arc(n*l,r*l,s*l,0,Math.PI*2),S.fill()},E=e=>{let t=F.current;if(b.globalCompositeOperation=`source-over`,b.fillStyle=`black`,b.fillRect(0,0,a,a),t.trailColor&&(S.globalCompositeOperation=`source-over`,S.fillStyle=`black`,S.fillRect(0,0,o,o)),C.points.forEach((n,r)=>{n.age+=e*1e3,n.age>t.maxAge&&C.points.splice(r,1)}),C.points.length||(C.force=0),t.flow>0||t.gravity!==0){let n=Math.exp(-3*e);for(let r of C.points)r.vx*=n,r.vy=r.vy*n-t.gravity*1.6*e,r.x+=r.vx*e,r.y+=r.vy*e}C.points.forEach(T)},D=(e,t)=>{for(let n=0;n<14;n++){let r=n/14*Math.PI*2+Math.random()*.3,i=.35+Math.random()*.25;C.points.push({x:e,y:t,age:0,force:1,vx:Math.cos(r)*i,vy:Math.sin(r)*i})}},O=()=>{n.activeTexture(n.TEXTURE1),n.bindTexture(n.TEXTURE_2D,_);let e=C.image;if(!e){C.imageReady=!1;return}let t=F.current,r=Math.max(1,Math.round(t.gridSize)),i=document.createElement(`canvas`);i.width=r,i.height=r;let a=i.getContext(`2d`);if(!a)return;let o=Math.max(C.width,C.height)/Math.max(C.width/e.naturalWidth,C.height/e.naturalHeight);a.imageSmoothingQuality=`high`,a.drawImage(e,(e.naturalWidth-o)/2,(e.naturalHeight-o)/2,o,o,0,0,r,r),n.pixelStorei(n.UNPACK_FLIP_Y_WEBGL,!0),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,i),n.pixelStorei(n.UNPACK_FLIP_Y_WEBGL,!1),C.imageReady=!0,C.imageCells=r,C.imageWidth=C.width,C.imageHeight=C.height},k=()=>{let n=F.current,r=n.dpr??Math.min(window.devicePixelRatio||1,2),i=Math.max(1,e.clientWidth),a=Math.max(1,e.clientHeight);C.width=i,C.height=a,C.ratio=r;let o=Math.max(1,Math.floor(i*r)),s=Math.max(1,Math.floor(a*r));(t.width!==o||t.height!==s)&&(t.width=o,t.height=s),C.image&&(C.imageCells!==Math.max(1,Math.round(n.gridSize))||C.imageWidth!==i||C.imageHeight!==a)&&O()},A=()=>{let e=F.current;n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,g),n.pixelStorei(n.UNPACK_FLIP_Y_WEBGL,!0),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,y),e.trailColor&&(n.activeTexture(n.TEXTURE2),n.bindTexture(n.TEXTURE_2D,v),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,x)),n.pixelStorei(n.UNPACK_FLIP_Y_WEBGL,!1),n.uniform2f(c.u_resolution,C.width*C.ratio,C.height*C.ratio),n.uniform1f(c.u_gridSize,e.gridSize),n.uniform3fv(c.u_color,e.color),n.uniform3fv(c.u_trailColor,e.trailColor??e.color),n.uniform1f(c.u_ramp,+!!e.trailColor),n.uniform1f(c.u_sigma,e.goo*C.ratio),n.uniform1f(c.u_shine,e.shine),n.uniform1f(c.u_glow,e.glow),n.uniform1i(c.u_shape,e.shape),n.uniform1i(c.u_decay,e.decay),n.uniform1f(c.u_gap,e.gap),n.uniform1f(c.u_sparkle,e.sparkle),n.uniform1f(c.u_time,C.time),n.uniform1f(c.u_hasImage,+!!C.imageReady),n.bindVertexArray(f),n.drawArrays(n.TRIANGLE_STRIP,0,4)},j=e=>{if(C.raf=0,!C.alive)return;let t=C.last?(e-C.last)/1e3:1/60;C.last=e,C.time+=t,k(),E(t),A(),C.points.length&&C.visible?C.raf=requestAnimationFrame(j):C.last=0},I=()=>{!C.raf&&C.alive&&C.visible&&(C.raf=requestAnimationFrame(j))},L=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top,a=Math.max(n.width,n.height);return{x:(r-n.width/2)/a+.5,y:(n.height/2-i)/a+.5,inside:r>=0&&i>=0&&r<=n.width&&i<=n.height}},R=e=>{let{x:t,y:n,inside:r}=L(e),i=C.pointer,a=performance.now();if(r){let e=F.current,r=Math.max(.008,(a-i.at)/1e3);i.inside?(i.vx+=((t-i.x)/r-i.vx)*.5,i.vy+=((n-i.y)/r-i.vy)*.5):(i.vx=0,i.vy=0),w(t,n,i.vx*e.flow*.3,i.vy*e.flow*.3),I()}i.x=t,i.y=n,i.at=a,i.inside=r},z=e=>{let{x:t,y:n,inside:r}=L(e);r&&F.current.clickBurst&&(D(t,n),I())},B=()=>{C.pointer.inside=!1},V=new ResizeObserver(()=>{k(),A()});V.observe(e);let H=new IntersectionObserver(e=>{C.visible=e.some(e=>e.isIntersecting),C.visible&&I()});H.observe(e);let U=e=>{e.preventDefault(),C.alive=!1,cancelAnimationFrame(C.raf)};return t.addEventListener(`webglcontextlost`,U),window.addEventListener(`pointermove`,R,{passive:!0}),window.addEventListener(`pointerdown`,z,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,B),window.addEventListener(`blur`,B),P.current={setImage:e=>{C.image=e,O(),A()},redraw:()=>{k(),A()}},k(),A(),()=>{C.alive=!1,cancelAnimationFrame(C.raf),V.disconnect(),H.disconnect(),t.removeEventListener(`webglcontextlost`,U),window.removeEventListener(`pointermove`,R),window.removeEventListener(`pointerdown`,z),document.documentElement.removeEventListener(`pointerleave`,B),window.removeEventListener(`blur`,B),P.current=null,n.deleteTexture(g),n.deleteTexture(_),n.deleteTexture(v),n.deleteBuffer(m),n.deleteVertexArray(f),n.deleteProgram(s)}},[]),(0,r.useEffect)(()=>{if(!O){P.current?.setImage(null);return}let e=!0,t=new Image;return t.crossOrigin=`anonymous`,t.decoding=`async`,t.onload=()=>{e&&P.current?.setImage(t)},t.onerror=()=>{e&&P.current?.setImage(null)},t.src=O,()=>{e=!1}},[O]),(0,r.useEffect)(()=>{P.current?.redraw()}),(0,i.jsx)(`div`,{ref:M,className:`absolute z-1 ${A}`.trim(),style:{position:`relative`,width:`100%`,height:`100%`,overflow:`hidden`,pointerEvents:`none`,...j},children:(0,i.jsx)(`canvas`,{ref:N,style:{display:`block`,width:`100%`,height:`100%`}})})}export{m as default};