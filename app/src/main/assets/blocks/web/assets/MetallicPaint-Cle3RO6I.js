import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=512,o=2048,s=8192e3,c=1<<18,l=1<<21,u=`#version 300 es
layout(location = 0) in vec2 a_position;
uniform vec2 u_resolution;
uniform float u_imageAspect;
uniform float u_scale;
uniform float u_rotation;
out vec2 v_imageUV;

void main() {
  gl_Position = vec4(a_position, 0.0, 1.0);
  vec2 uv = a_position * 0.5;
  float r = u_rotation * 3.14159265358979323846 / 180.0;
  mat2 turn = mat2(cos(r), sin(r), -sin(r), cos(r));
  vec2 imageBox;
  imageBox.x = min(u_resolution.x / u_imageAspect, u_resolution.y) * u_imageAspect;
  imageBox.y = imageBox.x / u_imageAspect;
  v_imageUV = uv * (u_resolution / imageBox) / u_scale;
  v_imageUV.x *= u_imageAspect;
  v_imageUV = turn * v_imageUV;
  v_imageUV.x /= u_imageAspect;
  v_imageUV += 0.5;
  v_imageUV.y = 1.0 - v_imageUV.y;
}`,d=`#version 300 es
precision highp float;

uniform sampler2D u_image;
uniform vec2 u_resolution;
uniform float u_time;
uniform vec4 u_colorBack;
uniform vec4 u_colorTint;
uniform float u_softness;
uniform float u_repetition;
uniform float u_shiftRed;
uniform float u_shiftBlue;
uniform float u_distortion;
uniform float u_contour;
uniform float u_angle;
uniform vec2 u_tilt;
uniform float u_reveal;
uniform float u_light;

in vec2 v_imageUV;

out vec4 fragColor;

#define PI 3.14159265358979323846

vec2 rotate(vec2 uv, float th) {
  return mat2(cos(th), sin(th), -sin(th), cos(th)) * uv;
}

vec3 permute(vec3 x) { return mod(((x * 34.0) + 1.0) * x, 289.0); }

float snoise(vec2 v) {
  const vec4 C = vec4(0.211324865405187, 0.366025403784439, -0.577350269189626, 0.024390243902439);
  vec2 i = floor(v + dot(v, C.yy));
  vec2 x0 = v - i + dot(i, C.xx);
  vec2 i1 = (x0.x > x0.y) ? vec2(1.0, 0.0) : vec2(0.0, 1.0);
  vec4 x12 = x0.xyxy + C.xxzz;
  x12.xy -= i1;
  i = mod(i, 289.0);
  vec3 p = permute(permute(i.y + vec3(0.0, i1.y, 1.0)) + i.x + vec3(0.0, i1.x, 1.0));
  vec3 m = max(0.5 - vec3(dot(x0, x0), dot(x12.xy, x12.xy), dot(x12.zw, x12.zw)), 0.0);
  m = m * m;
  m = m * m;
  vec3 x = 2.0 * fract(p * C.www) - 1.0;
  vec3 h = abs(x) - 0.5;
  vec3 ox = floor(x + 0.5);
  vec3 a0 = x - ox;
  m *= 1.79284291400159 - 0.85373472095314 * (a0 * a0 + h * h);
  vec3 g;
  g.x = a0.x * x0.x + h.x * x0.y;
  g.yz = a0.yz * x12.xz + h.yz * x12.yw;
  return 130.0 * dot(m, g);
}

float getColorChanges(float c1, float c2, float stripe, vec3 w, float blur, float bump, float tint) {
  float ch = mix(c2, c1, smoothstep(0.0, 2.0 * blur, stripe));
  float border = w[0];
  ch = mix(ch, c2, smoothstep(border, border + 2.0 * blur, stripe));
  bump = smoothstep(0.2, 0.8, bump);
  border = w[0] + 0.4 * (1.0 - bump) * w[1];
  ch = mix(ch, c1, smoothstep(border, border + 2.0 * blur, stripe));
  border = w[0] + 0.5 * (1.0 - bump) * w[1];
  ch = mix(ch, c2, smoothstep(border, border + 2.0 * blur, stripe));
  border = w[0] + w[1];
  ch = mix(ch, c1, smoothstep(border, border + 2.0 * blur, stripe));
  float gradientT = (stripe - w[0] - w[1]) / w[2];
  float gradient = mix(c1, c2, smoothstep(0.0, 1.0, gradientT));
  ch = mix(ch, gradient, smoothstep(border, border + 0.5 * blur, stripe));
  ch = mix(ch, 1.0 - min(1.0, (1.0 - ch) / max(tint, 0.0001)), u_colorTint.a);
  return ch;
}

float getImgFrame(vec2 uv, float th) {
  float frame = 1.0;
  frame *= smoothstep(0.0, th, uv.y);
  frame *= 1.0 - smoothstep(1.0 - th, 1.0, uv.y);
  frame *= smoothstep(0.0, th, uv.x);
  frame *= 1.0 - smoothstep(1.0 - th, 1.0, uv.x);
  return frame;
}

float blurEdge3x3(sampler2D tex, vec2 uv, vec2 dudx, vec2 dudy, float radius, float centerSample) {
  vec2 texel = 1.0 / vec2(textureSize(tex, 0));
  vec2 r = radius * texel;
  float sum = 4.0 * centerSample;
  sum += 2.0 * textureGrad(tex, uv + vec2(0.0, -r.y), dudx, dudy).r;
  sum += 2.0 * textureGrad(tex, uv + vec2(0.0, r.y), dudx, dudy).r;
  sum += 2.0 * textureGrad(tex, uv + vec2(-r.x, 0.0), dudx, dudy).r;
  sum += 2.0 * textureGrad(tex, uv + vec2(r.x, 0.0), dudx, dudy).r;
  sum += textureGrad(tex, uv + vec2(-r.x, -r.y), dudx, dudy).r;
  sum += textureGrad(tex, uv + vec2(r.x, -r.y), dudx, dudy).r;
  sum += textureGrad(tex, uv + vec2(-r.x, r.y), dudx, dudy).r;
  sum += textureGrad(tex, uv + vec2(r.x, r.y), dudx, dudy).r;
  return sum / 16.0;
}

void main() {
  const float firstFrameOffset = 2.8;
  float t = 0.3 * (u_time + firstFrameOffset);

  vec2 uv = v_imageUV;
  vec2 dudx = dFdx(v_imageUV);
  vec2 dudy = dFdy(v_imageUV);
  vec4 img = textureGrad(u_image, uv, dudx, dudy);

  float cycleWidth = u_repetition;

  vec2 rotatedUV = uv - vec2(0.5);
  float angle = (-u_angle + 70.0) * PI / 180.0;
  float cosA = cos(angle);
  float sinA = sin(angle);
  rotatedUV = vec2(rotatedUV.x * cosA - rotatedUV.y * sinA, rotatedUV.x * sinA + rotatedUV.y * cosA) + vec2(0.5);

  float edge = blurEdge3x3(u_image, uv, dudx, dudy, 6.0, img.r);
  edge = pow(edge, 1.6);
  edge *= smoothstep(0.0, 0.4, u_contour);

  float opacity = img.g * getImgFrame(v_imageUV, 0.0);
  float depth = img.r;

  float diagBLtoTR = rotatedUV.x - rotatedUV.y;
  float diagTLtoBR = rotatedUV.x + rotatedUV.y;

  vec3 color1 = mix(vec3(0.98, 0.98, 1.0), vec3(0.9, 0.9, 0.93), u_light);
  vec3 color2 = vec3(0.1, 0.1, 0.1 + 0.1 * smoothstep(0.7, 1.3, diagTLtoBR));

  vec2 gradUV = uv - 0.5 - u_tilt * vec2(0.18, -0.12);
  float dist = length(gradUV + vec2(0.0, 0.2 * diagBLtoTR));
  gradUV = rotate(gradUV, (0.25 - 0.2 * diagBLtoTR) * PI);
  float direction = gradUV.x;

  float bump = pow(1.8 * dist, 1.2);
  bump = 1.0 - bump;
  bump *= pow(uv.y, 0.3);

  float thinStrip1 = 0.12 / cycleWidth * (1.0 - 0.4 * bump);
  float thinStrip2 = 0.07 / cycleWidth * (1.0 + 0.4 * bump);
  float wideStrip = 1.0 - thinStrip1 - thinStrip2;

  float noise = snoise(uv - t);
  edge += (1.0 - edge) * u_distortion * noise;

  direction += diagBLtoTR;
  direction -= 2.0 * noise * diagBLtoTR * (smoothstep(0.0, 1.0, edge) * (1.0 - smoothstep(0.0, 1.0, edge)));
  direction *= mix(1.0, 1.0 - edge, smoothstep(0.5, 1.0, u_contour));
  direction -= 1.7 * edge * smoothstep(0.5, 1.0, u_contour);
  direction += 0.2 * pow(u_contour, 4.0) * (1.0 - smoothstep(0.0, 1.0, edge));

  bump *= clamp(pow(uv.y, 0.1), 0.3, 1.0);
  direction *= 0.1 + (1.1 - edge) * bump;
  direction *= 0.4 + 0.6 * (1.0 - smoothstep(0.5, 1.0, edge));
  direction += 0.18 * (smoothstep(0.1, 0.2, uv.y) * (1.0 - smoothstep(0.2, 0.4, uv.y)));
  direction += 0.03 * (smoothstep(0.1, 0.2, 1.0 - uv.y) * (1.0 - smoothstep(0.2, 0.4, 1.0 - uv.y)));
  direction *= 0.5 + 0.5 * pow(uv.y, 2.0);
  direction *= cycleWidth;
  direction -= t + dot(u_tilt, vec2(0.35, 0.2));

  float colorDispersion = clamp(1.0 - bump, 0.0, 1.0);
  float dispersionRed = colorDispersion;
  dispersionRed += 0.03 * bump * noise;
  dispersionRed += 5.0 * (smoothstep(-0.1, 0.2, uv.y) * (1.0 - smoothstep(0.1, 0.5, uv.y))) * (smoothstep(0.4, 0.6, bump) * (1.0 - smoothstep(0.4, 1.0, bump)));
  dispersionRed -= diagBLtoTR;

  float dispersionBlue = colorDispersion * 1.3;
  dispersionBlue += (smoothstep(0.0, 0.4, uv.y) * (1.0 - smoothstep(0.1, 0.8, uv.y))) * (smoothstep(0.4, 0.6, bump) * (1.0 - smoothstep(0.4, 0.8, bump)));
  dispersionBlue -= 0.2 * edge;

  dispersionRed *= u_shiftRed / 20.0;
  dispersionBlue *= u_shiftBlue / 20.0;

  float softness = 0.05 * u_softness;
  float blur = softness + 0.5 * smoothstep(1.0, 10.0, u_repetition) * smoothstep(0.0, 1.0, edge);
  float smallCanvas = 1.0 - smoothstep(100.0, 500.0, min(u_resolution.x, u_resolution.y));
  blur += smallCanvas * smoothstep(0.0, 1.0, edge);
  float rExtraBlur = softness * (0.05 + 0.1 * (u_shiftRed / 20.0) * bump);
  float gExtraBlur = softness * 0.05 / max(0.001, abs(1.0 - diagBLtoTR));

  vec3 w = vec3(thinStrip1 * cycleWidth, thinStrip2 * cycleWidth, wideStrip);
  w[1] -= 0.02 * smoothstep(0.0, 1.0, edge + bump);
  float stripeR = fract(direction + dispersionRed);
  float r = getColorChanges(color1.r, color2.r, stripeR, w, blur + fwidth(stripeR) + rExtraBlur, bump, u_colorTint.r);
  float stripeG = fract(direction);
  float g = getColorChanges(color1.g, color2.g, stripeG, w, blur + fwidth(stripeG) + gExtraBlur, bump, u_colorTint.g);
  float stripeB = fract(direction - dispersionBlue);
  float b = getColorChanges(color1.b, color2.b, stripeB, w, blur + fwidth(stripeB), bump, u_colorTint.b);

  vec3 sheen = mix(vec3(1.0), u_colorTint.rgb, 0.45 * u_colorTint.a);
  r *= sheen.r;
  g *= sheen.g;
  b *= sheen.b;

  float rim = smoothstep(0.78, 1.0, depth) * u_light;
  r *= 1.0 - rim * 0.62;
  g *= 1.0 - rim * 0.62;
  b *= 1.0 - rim * 0.58;

  float pour = u_reveal * 1.25 - 0.1;
  opacity *= smoothstep(1.0 - pour, 1.15 - pour, depth) * smoothstep(0.0, 0.25, u_reveal);

  vec3 color = vec3(r, g, b) * opacity;
  vec3 back = u_colorBack.rgb * u_colorBack.a;
  color += back * (1.0 - opacity);
  opacity += u_colorBack.a * (1.0 - opacity);
  color += 1.0 / 256.0 * (fract(sin(dot(0.014 * gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453123) - 0.5);
  fragColor = vec4(color, opacity);
}`,f=(e,t,n)=>Math.min(n,Math.max(t,e)),p=(()=>{let e=null;return(t,n)=>{if(typeof document>`u`||(e??(e=document.createElement(`canvas`).getContext(`2d`,{willReadFrequently:!0})),!e))return n;e.clearRect(0,0,1,1),e.fillStyle=`rgba(0, 0, 0, 0)`,e.fillStyle=String(t),e.fillRect(0,0,1,1);let[r,i,a,o]=e.getImageData(0,0,1,1).data;return[r/255,i/255,a/255,o/255]}})(),m=e=>new Promise((t,n)=>{let r=new Image;r.crossOrigin=`anonymous`,r.onload=()=>t(r),r.onerror=()=>n(Error(`MetallicPaint: failed to load the image`)),r.src=e}),h=async e=>{if(/\.svg($|[?#])/i.test(e)||e.startsWith(`data:image/svg+xml`))return!0;if(!e.startsWith(`blob:`))return!1;try{return(await(await fetch(e)).blob()).type===`image/svg+xml`}catch{return!1}},g=async e=>{let[t,n]=await Promise.all([m(e),h(e)]),r=t.naturalWidth||t.width||o,i=t.naturalHeight||t.height||o,a=Math.max(r,i),s=n?o/a:f(1024/a,1,o/a);r=Math.max(1,Math.round(r*s)),i=Math.max(1,Math.round(i*s));let c=document.createElement(`canvas`);c.width=r,c.height=i;let l=c.getContext(`2d`,{willReadFrequently:!0});l.drawImage(t,0,0,r,i);let u=l.getImageData(0,0,r,i),d=!0;for(let e=3;e<u.data.length;e+=4)if(u.data[e]<250){d=!1;break}if(d){for(let e=0;e<u.data.length;e+=4){let t=Math.min(u.data[e],u.data[e+1],u.data[e+2]);u.data[e+3]=Math.round(f((250-t)/30,0,1)*255)}l.putImageData(u,0,0)}return c},_=async(e,t,n)=>{let r=`${n} 320px ${t}`;try{await document.fonts?.load(r,e)}catch{return null}let i=document.createElement(`canvas`).getContext(`2d`);i.font=r;let a=i.measureText(e),o=a.actualBoundingBoxAscent||256,s=a.actualBoundingBoxDescent||64,c=a.actualBoundingBoxLeft||0,l=a.actualBoundingBoxRight||a.width,u=38.4,d=document.createElement(`canvas`);d.width=Math.ceil(c+l+u*2),d.height=Math.ceil(o+s+u*2);let f=d.getContext(`2d`);return f.font=r,f.fillStyle=`#000`,f.textBaseline=`alphabetic`,f.fillText(e,u+c,u+o),d},v=()=>new Promise(e=>{let t=new MessageChannel;t.port1.onmessage=()=>{t.port1.close(),e()},t.port2.postMessage(0)}),y=(e,t,n)=>{let r=[];for(let i=0;i<n;i++)for(let a=0;a<t;a++){let o=i*t+a;e[o]&&a!==0&&i!==0&&a!==t-1&&i!==n-1&&e[o-1]&&e[o+1]&&e[o-t]&&e[o+t]&&e[o-t-1]&&e[o-t+1]&&e[o+t-1]&&e[o+t+1]&&r.push(o)}let i=new Float32Array(t*n),a=[],o=[];return r.forEach(e=>(e%t+Math.floor(e/t))%2==0?a.push(e):o.push(e)),{field:i,red:a,black:o,relax:e=>{for(let n=0;n<e.length;n++){let r=e[n],a=i[r+1]+i[r-1]+i[r-t]+i[r+t];i[r]=1.9*((.01+a)/4)-.9*i[r]}},peak:()=>{let e=0;return r.forEach(t=>{i[t]>e&&(e=i[t])}),e||1}}},b=async(e,t,n,r)=>{let{field:i,red:a,black:o,relax:s,peak:c}=y(e,t,n);if(await v(),!r())return null;let u=f(Math.floor(l/Math.max(1,a.length+o.length)),1,8);for(let e=0;e<40;e++)if(s(a),s(o),e%u===u-1&&e<39&&(await v(),!r()))return null;return{field:i,peak:c()}},x=(e,t,n)=>{let r=document.createElement(`canvas`);r.width=t,r.height=n;let i=r.getContext(`2d`,{willReadFrequently:!0});i.drawImage(e,0,0,t,n);let a=i.getImageData(0,0,t,n).data,o=new Uint8Array(t*n);for(let e=0;e<o.length;e++)o[e]=+(a[e*4+3]>0);return{small:r,smallCtx:i,mask:o}},S=async({small:e,smallCtx:t,mask:n},{field:r,peak:i},a,o,s,l,u)=>{let d=t.createImageData(a,o);for(let e=0;e<n.length;e++){let t=e*4,a=n[e]?255*(1-r[e]/i):255;d.data[t]=a,d.data[t+1]=a,d.data[t+2]=a,d.data[t+3]=n[e]?255:0}t.putImageData(d,0,0);let f=document.createElement(`canvas`);f.width=s,f.height=l;let p=f.getContext(`2d`,{willReadFrequently:!0});if(p.imageSmoothingEnabled=!0,p.imageSmoothingQuality=`high`,s<=a||l<=o)return p.drawImage(e,0,0,a,o,0,0,s,l),p.getImageData(0,0,s,l);let m=p.createImageData(s,l),h=Math.max(1,Math.floor(c/s));for(let t=0;t<l;t+=h){let n=Math.min(h,l-t);if(p.save(),p.beginPath(),p.rect(0,t,s,n),p.clip(),p.drawImage(e,0,0,a,o,0,0,s,l),p.restore(),m.data.set(p.getImageData(0,t,s,n).data,t*s*4),t+n<l&&(await v(),!u()))return null}return m},C=async(e,t,n,r,i)=>{let a=t.getContext(`2d`,{willReadFrequently:!0}).getImageData(0,0,n,r).data,o=[n,r,-1,-1],s=Math.max(1,Math.floor(c/n));for(let t=0,c=0;t<r;t++){if(t&&t%s===0&&(await v(),!i()))return null;for(let r=0;r<n;r++,c+=4){let n=a[c+3];n===0?(e.data[c]=255,e.data[c+1]=0):(e.data[c]=e.data[c+3]===0?0:e.data[c],e.data[c+1]=n,r<o[0]&&(o[0]=r),r>o[2]&&(o[2]=r),t<o[1]&&(o[1]=t),o[3]=t),e.data[c+2]=255,e.data[c+3]=255}}return o},w=async(e,t)=>{if(await v(),!t())return null;let n=e.width,r=e.height,i=a/Math.min(n,r),o=Math.max(2,Math.round(n*i)),s=Math.max(2,Math.round(r*i)),c=x(e,o,s);if(await v(),!t())return null;let l=await b(c.mask,o,s,t);if(!l||(await v(),!t()))return null;let u=await S(c,l,o,s,n,r,t);if(!u||(await v(),!t()))return null;let d=await C(u,e,n,r,t);return d?{image:u,bounds:d}:null},T=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null};function E({imageSrc:e,text:t,fontFamily:n=`system-ui, sans-serif`,fontWeight:a=800,color:o=`#ffffff`,backgroundColor:c=`transparent`,density:l=2,softness:m=.1,dispersion:h=.3,distortion:v=.07,edgeBend:y=.6,angle:b=70,speed:x=1,scale:S=.6,rotation:C=0,mouseTilt:E=.5,lightMode:D=!1,intro:O=!0,paused:k=!1,dpr:A,className:j=``,style:M}){let N=(0,r.useRef)(null),P=(0,r.useRef)(null),F=(0,r.useRef)(null),I=(0,r.useRef)(null);return I.current={tint:p(o,[1,1,1,1]),back:p(c,[0,0,0,0]),density:f(l,.5,12),softness:f(m,0,1),dispersion:f(h,-1,1),distortion:f(v,0,1),edgeBend:f(y,0,1),angle:b,speed:x,scale:Math.max(.05,S),rotation:C,mouseTilt:f(E,0,1.5),lightMode:D,intro:O,paused:k,dpr:A},(0,r.useEffect)(()=>{let e=N.current,t=P.current;if(!e||!t)return;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1});if(!n)return;let r=n.getExtension(`KHR_parallel_shader_compile`),i=T(n,n.VERTEX_SHADER,u),a=T(n,n.FRAGMENT_SHADER,d),o=n.createProgram();if(!i||!a||!o){n.deleteShader(i),n.deleteShader(a),n.deleteProgram(o);return}n.attachShader(o,i),n.attachShader(o,a),n.linkProgram(o);let c={},l=()=>{let e=n.getProgramParameter(o,n.LINK_STATUS);if(n.deleteShader(i),n.deleteShader(a),!e)return!1;n.useProgram(o);let t=n.getProgramParameter(o,n.ACTIVE_UNIFORMS);for(let e=0;e<t;e++){let t=n.getActiveUniform(o,e);t&&(c[t.name]=n.getUniformLocation(o,t.name))}return n.uniform1i(c.u_image,0),!0};if(!r&&!l()){n.deleteProgram(o);return}let p=n.createVertexArray(),m=n.createBuffer();n.bindVertexArray(p),n.bindBuffer(n.ARRAY_BUFFER,m),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let h=n.createTexture();n.activeTexture(n.TEXTURE0),n.bindTexture(n.TEXTURE_2D,h),n.texImage2D(n.TEXTURE_2D,0,n.RGBA,1,1,0,n.RGBA,n.UNSIGNED_BYTE,new Uint8Array([255,0,255,255])),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR);let g=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,_={raf:0,last:0,time:0,visible:!0,ready:!r,queued:void 0,pending:!1,hasImage:!1,imageAspect:1,imageWidth:1,imageHeight:1,bounds:null,width:0,height:0,revealStart:-1,reveal:I.current.intro&&!g?0:1,tiltX:0,tiltY:0,velocityX:0,velocityY:0,targetX:0,targetY:0,alive:!0},v=()=>{let r=I.current,i=e.getBoundingClientRect(),a=r.dpr??Math.min(window.devicePixelRatio||1,2),o=Math.max(a,2),c=i.width*i.height*o*o;c>s&&(o*=Math.sqrt(s/c));let l=Math.max(1,Math.round(i.width*o)),u=Math.max(1,Math.round(i.height*o));(l!==_.width||u!==_.height)&&(_.width=l,_.height=u,t.width=l,t.height=u,n.viewport(0,0,l,u))},y=e=>{let t=_.bounds;if(!t||t[2]<t[0])return null;let n=_.imageAspect,r=Math.min(_.width/n,_.height)*e.scale,i=e.rotation*Math.PI/180,a=Math.cos(i),o=Math.sin(i),s=1/0,c=-1/0,l=1/0,u=-1/0;for(let e=0;e<4;e++){let i=(e&1?t[2]+1:t[0])/_.imageWidth,d=(e&2?t[3]+1:t[1])/_.imageHeight,f=(i-.5)*n,p=.5-d,m=(a*f+o*p)*r+_.width/2,h=(a*p-o*f)*r+_.height/2;s=Math.min(s,m),c=Math.max(c,m),l=Math.min(l,h),u=Math.max(u,h)}let d=8+2*r/_.imageHeight,f=Math.max(0,Math.floor((s-d)/2)*2),p=Math.max(0,Math.floor((l-d)/2)*2),m=Math.min(_.width,Math.ceil((c+d)/2)*2),h=Math.min(_.height,Math.ceil((u+d)/2)*2);return[f,p,Math.max(0,m-f),Math.max(0,h-p)]},b=()=>{let e=I.current;if(!_.ready||_.pending||!_.hasImage){n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT);return}n.useProgram(o),n.uniform2f(c.u_resolution,_.width,_.height),n.uniform1f(c.u_time,_.time),n.uniform1f(c.u_imageAspect,_.imageAspect),n.uniform1f(c.u_scale,e.scale),n.uniform1f(c.u_rotation,e.rotation),n.uniform4f(c.u_colorBack,e.back[0],e.back[1],e.back[2],e.back[3]),n.uniform4f(c.u_colorTint,e.tint[0],e.tint[1],e.tint[2],e.tint[3]),n.uniform1f(c.u_softness,e.softness),n.uniform1f(c.u_repetition,e.density),n.uniform1f(c.u_shiftRed,e.dispersion),n.uniform1f(c.u_shiftBlue,e.dispersion),n.uniform1f(c.u_distortion,e.distortion),n.uniform1f(c.u_contour,e.edgeBend),n.uniform1f(c.u_angle,e.angle),n.uniform2f(c.u_tilt,_.tiltX,_.tiltY),n.uniform1f(c.u_reveal,_.reveal),n.uniform1f(c.u_light,+!!e.lightMode);let t=e.back[3]===1,r=t||e.back[3]===0?y(e):null;r&&t?n.clearColor(e.back[0],e.back[1],e.back[2],1):n.clearColor(0,0,0,0),n.clear(n.COLOR_BUFFER_BIT),(!r||r[2]!==0&&r[3]!==0)&&(n.bindVertexArray(p),r?(n.enable(n.SCISSOR_TEST),n.scissor(r[0],r[1],r[2],r[3]),n.drawArrays(n.TRIANGLE_STRIP,0,4),n.disable(n.SCISSOR_TEST)):n.drawArrays(n.TRIANGLE_STRIP,0,4))},x=e=>{if(_.raf=0,!_.alive)return;let t=I.current,n=_.last?Math.min(.05,(e-_.last)/1e3):1/60;_.last=e;let r=!t.paused&&!g&&t.speed!==0;r&&(_.time+=n*t.speed);let i=r;if(_.reveal<1&&!_.pending){_.revealStart<0&&(_.revealStart=e);let t=f((e-_.revealStart)/1600,0,1);_.reveal=1-(1-t)**3,r&&(_.time+=n*2.4*(1-t)**2),i=!0}let a=Math.max(1,Math.ceil(n/(1/240))),o=n/a;for(let e=0;e<a;e++)_.velocityX+=(60*(_.targetX*t.mouseTilt-_.tiltX)-14*_.velocityX)*o,_.velocityY+=(60*(_.targetY*t.mouseTilt-_.tiltY)-14*_.velocityY)*o,_.tiltX+=_.velocityX*o,_.tiltY+=_.velocityY*o;(Math.abs(_.targetX*t.mouseTilt-_.tiltX)>5e-4||Math.abs(_.targetY*t.mouseTilt-_.tiltY)>5e-4||Math.abs(_.velocityX)+Math.abs(_.velocityY)>5e-4)&&(i=!0),b(),i&&_.visible?_.raf=requestAnimationFrame(x):_.last=0},S=()=>{!_.raf&&_.alive&&_.visible&&(_.raf=requestAnimationFrame(x))},C=()=>{_.alive=!1,cancelAnimationFrame(_.raf),O.disconnect(),k.disconnect(),t.removeEventListener(`webglcontextlost`,A),e.removeEventListener(`pointermove`,E),e.removeEventListener(`pointerleave`,D),F.current===M&&(F.current=null),n.deleteShader(i),n.deleteShader(a),n.deleteTexture(h),n.deleteBuffer(m),n.deleteVertexArray(p),n.deleteProgram(o)},w=e=>{_.raf=0,_.alive&&(r&&!n.getProgramParameter(o,r.COMPLETION_STATUS_KHR)?_.raf=requestAnimationFrame(w):l()?(_.ready=!0,_.queued!==void 0&&(j(_.queued),_.queued=void 0),x(e)):C())},E=t=>{let n=e.getBoundingClientRect();_.targetX=f((t.clientX-n.left)/n.width*2-1,-1.2,1.2),_.targetY=f((t.clientY-n.top)/n.height*2-1,-1.2,1.2),S()},D=()=>{_.targetX=0,_.targetY=0,S()},O=new ResizeObserver(()=>{v(),b()});O.observe(e);let k=new IntersectionObserver(e=>{_.visible=e.some(e=>e.isIntersecting),_.visible&&S()});k.observe(e);let A=e=>{e.preventDefault(),_.alive=!1,cancelAnimationFrame(_.raf)};t.addEventListener(`webglcontextlost`,A),e.addEventListener(`pointermove`,E),e.addEventListener(`pointerleave`,D);let j=e=>{if(_.pending=!1,n.bindTexture(n.TEXTURE_2D,h),e){let t=e.image;n.texImage2D(n.TEXTURE_2D,0,n.RGBA,n.RGBA,n.UNSIGNED_BYTE,t),n.generateMipmap(n.TEXTURE_2D),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR_MIPMAP_LINEAR),_.imageAspect=t.width/t.height,_.imageWidth=t.width,_.imageHeight=t.height,_.bounds=e.bounds,_.hasImage=!0}else n.texImage2D(n.TEXTURE_2D,0,n.RGBA,1,1,0,n.RGBA,n.UNSIGNED_BYTE,new Uint8Array([255,0,255,255])),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),_.imageAspect=1,_.bounds=null,_.hasImage=!1},M={setPending:e=>{_.pending=e,e&&(_.queued=void 0),b()},setImage:e=>{_.ready?(j(e),b(),S()):_.queued=e},wake:S,redraw:()=>{v(),b(),S()}};return F.current=M,v(),b(),_.ready?S():_.raf=requestAnimationFrame(w),C},[]),(0,r.useEffect)(()=>{let r=!0,i=t?_(t,n,a):e?g(e):null;if(!i)F.current?.setImage(null);else return F.current?.setPending(!0),i.then(e=>r&&e?w(e,()=>r):null).then(e=>{r&&e&&F.current?.setImage(e)}).catch(()=>{r&&F.current?.setImage(null)}),()=>{r=!1}},[e,t,n,a]),(0,r.useEffect)(()=>{F.current?.redraw()}),(0,i.jsx)(`div`,{ref:N,className:`relative h-full w-full ${j}`.trim(),style:M,children:(0,i.jsx)(`canvas`,{ref:P,className:`block h-full w-full`})})}export{E as default};