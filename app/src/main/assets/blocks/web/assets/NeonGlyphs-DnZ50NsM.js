import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=8,o=4,s=56,c=2400,l=6,u=2.4,d=1.6,f=64,p=16,m=[`#a6f3fa`,`#ea6fe0`,`#6fd6f7`,`#d351b6`,`#5aaef0`],h=`ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+=<>?!`,g=`"Geist Mono", ui-monospace, SFMono-Regular, Menlo, Consolas, monospace`,_=`#version 300 es
void main() {
  vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
  gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}`,v={scene:{source:`#version 300 es
precision highp float;
uniform sampler2D uAtlas;
uniform vec2 uRes;
uniform vec2 uAtlasGrid;
uniform float uCount;
uniform float uCell;
uniform mat3 uBasis;
uniform float uFocal;
uniform float uDepth;
uniform float uTime;
uniform float uGlyphTime;
uniform float uDensity;
uniform float uFlicker;
uniform float uBrightness;
uniform float uSeed;
uniform vec3 uColors[${a}];
uniform float uColorCount;
uniform vec4 uHover;
uniform vec4 uClicks[${o}];
uniform float uIntro;
out vec4 outColor;

float h21(vec2 p) {
  vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
  q += dot(q, q.yzx + 33.33);
  return fract((q.x + q.y) * q.z);
}

float h31(vec3 p) {
  p = fract(p * vec3(0.1031, 0.1030, 0.0973));
  p += dot(p, p.yxz + 33.33);
  return fract((p.x + p.y) * p.z);
}

vec3 pick(float h) {
  return uColors[int(min(floor(h * uColorCount), uColorCount - 1.0))];
}

float glyph(float id, vec2 local, float lod) {
  vec2 q = (floor(clamp(local, 0.0, 0.999) * 14.0) + 0.5) / 14.0;
  float index = min(floor(id * uCount), uCount - 1.0);
  float column = mod(index, uAtlasGrid.x);
  float row = floor(index / uAtlasGrid.x);
  vec2 uv = vec2((column + q.x) / uAtlasGrid.x, (row + 1.0 - q.y) / uAtlasGrid.y);
  return textureLod(uAtlas, uv, lod).a;
}

void main() {
  vec2 frag = gl_FragCoord.xy;
  vec2 p = (frag - 0.5 * uRes) / uRes.y;
  vec3 rd = normalize(vec3(p, -uFocal));
  vec3 U = uBasis[0];
  vec3 V = uBasis[1];
  vec3 N = uBasis[2];
  vec3 C = vec3(0.0, 0.0, -uFocal);
  float half_ = 0.5 * uDepth * uCell;
  float dn = dot(rd, N);
  float cn = dot(C, N);
  float tNear = 0.0;
  float tFar = 40.0 * uFocal;
  if (abs(dn) > 1e-5) {
    float ta = (cn - half_) / dn;
    float tb = (cn + half_) / dn;
    tNear = max(min(ta, tb), 0.0);
    tFar = max(ta, tb);
  } else if (abs(cn) > half_) {
    outColor = vec4(0.0, 0.0, 0.0, 1.0);
    return;
  }
  if (tFar <= tNear) {
    outColor = vec4(0.0, 0.0, 0.0, 1.0);
    return;
  }
  float stepLen = 0.5 * uCell;
  float count = min(ceil((tFar - tNear) / stepLen), ${s.toFixed(1)});
  vec3 right = normalize(cross(rd, vec3(0.0, 1.0, 0.0)));
  vec3 up = cross(right, rd);
  float jitter = fract(52.9829189 * fract(dot(frag, vec2(0.06711056, 0.00583715))));
  float t = tNear + stepLen * jitter;
  vec3 P0 = rd * t - C;
  vec3 L = vec3(dot(P0, U), dot(P0, V), dot(P0, N)) / uCell;
  vec3 dL = vec3(dot(rd, U), dot(rd, V), dot(rd, N)) * 0.5;
  float depthScale = uFocal * uRes.y * uCell / max(-rd.z, 0.05);
  vec3 flow = vec3(0.9 * sin(uTime * 0.05), uTime * 0.22, 0.6 * sin(uTime * 0.037));
  vec3 accum = vec3(0.0);

  for (int i = 0; i < ${s}; i++) {
    if (float(i) >= count) break;
    float tt = t + float(i) * stepLen;
    float layer = floor(L.z);
    vec3 Lp = L + vec3(h21(vec2(layer, 5.3) + uSeed), h21(vec2(layer, 8.1) + uSeed), 0.0) - flow;
    vec3 cell = floor(Lp);
    float appear = clamp((uIntro - abs(cell.x) * 0.012 - abs(cell.y) * 0.016 - h31(cell + uSeed + 19.0) * 0.7) / 0.35, 0.0, 1.0);
    if (appear > 0.0) {
      float cycle = uTime * (0.06 + 0.07 * h31(cell + uSeed + 2.7)) + h31(cell + uSeed + 4.9);
      float slot = floor(cycle);
      float phase = cycle - slot;
      vec3 id = cell + slot * 31.0;
      bool present = h31(id + uSeed + 13.7) < uDensity;
      float power = present ? (1.0 + 1.6 * h31(id + uSeed + 9.0)) * smoothstep(0.0, 0.2, phase) * (1.0 - smoothstep(0.7, 1.0, phase)) : 0.0;
      vec3 color = pick(h31(id + uSeed + 3.0));
      float rate = 4.0;
      if (uHover.w > 0.001) {
        vec2 hv = (cell.xy + 0.5 - uHover.xy) / uHover.z;
        float w = exp(-dot(hv, hv)) * uHover.w;
        if (present) {
          power *= 1.0 + 1.2 * w;
          rate += 10.0 * w;
        } else if (w > 0.02 && h31(cell + uSeed + 63.0) < w * 0.25) {
          present = true;
          power = 1.4 * w;
          rate = 12.0;
        }
      }
      for (int c = 0; c < ${o}; c++) {
        vec4 click = uClicks[c];
        if (click.w <= 0.0) continue;
        float reach = length(cell.xy + 0.5 - click.xy) - click.z * 16.0;
        float fade = 1.0 - click.z / ${d.toFixed(1)};
        float ring = exp(-reach * reach / 5.0) * fade * fade;
        if (ring < 0.03) continue;
        if (present) {
          power *= 1.0 + 2.5 * ring;
          color = mix(color, vec3(1.0), 0.4 * ring);
          rate = max(rate, 16.0);
        } else if (h31(cell + uSeed + float(c) * 5.1 + 71.0) < ring * 0.5) {
          present = true;
          power = 2.0 * ring;
          color = mix(color, vec3(1.0), 0.3);
          rate = 16.0;
        }
      }
      if (present && power > 0.001) {
        vec3 bob = 0.1 * sin(uTime * (0.4 + 0.5 * vec3(h31(id + 1.1), h31(id + 2.2), h31(id + 3.3))) + 6.2831 * vec3(h31(id + 4.4), h31(id + 5.5), h31(id + 6.6)));
        vec3 offset = (Lp - cell - 0.5 - bob) / 0.8;
        vec3 world = U * offset.x + V * offset.y + N * offset.z;
        vec2 local = vec2(dot(world, right), dot(world, up)) + 0.5;
        if (local.x > 0.0 && local.x < 1.0 && local.y > 0.0 && local.y < 1.0) {
          float pixels = depthScale / tt * 0.8;
          float lod = clamp(log2(64.0 / max(pixels, 1.0)), 2.0, 6.0);
          float seedHash = h31(id + uSeed + 11.0);
          float charId = h31(id * 1.31 + floor(uGlyphTime * rate + seedHash * 9.0) * 17.17 + uSeed);
          float ink = glyph(charId, local, lod);
          float cover = smoothstep(0.25, 0.45, ink) * ink;
          if (cover > 0.0) {
            float beat = floor(uTime * 3.5 + seedHash * 3.0);
            if (h31(id * 0.73 + beat * 9.13 + uSeed) > 1.0 - uFlicker) {
              power *= 5.5;
              color = mix(color, vec3(1.0), 0.4);
            }
            color = mix(color, pick(fract(seedHash + 0.37 + uTime * 0.05 + Lp.y * 0.012)), 0.25);
            float fog = exp(-tt / uCell * 0.0086);
            accum += color * cover * power * appear * fog * smoothstep(1.5, 4.0, pixels);
          }
        }
      }
    }
    L += dL;
  }

  outColor = vec4(accum * 0.3 * uBrightness, 1.0);
}`,uniforms:[`uAtlas`,`uRes`,`uAtlasGrid`,`uCount`,`uCell`,`uBasis`,`uFocal`,`uDepth`,`uTime`,`uGlyphTime`,`uDensity`,`uFlicker`,`uBrightness`,`uSeed`,`uColors`,`uColorCount`,`uHover`,`uClicks`,`uIntro`]},down:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uTexel;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy * 2.0 * uTexel;
  vec3 c = texture(uSource, uv + vec2(-0.5, -0.5) * uTexel).rgb;
  c += texture(uSource, uv + vec2(0.5, -0.5) * uTexel).rgb;
  c += texture(uSource, uv + vec2(-0.5, 0.5) * uTexel).rgb;
  c += texture(uSource, uv + vec2(0.5, 0.5) * uTexel).rgb;
  outColor = vec4(min(c * 0.25, vec3(2.0)), 1.0);
}`,uniforms:[`uSource`,`uTexel`]},blur:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform vec2 uStep;
uniform vec2 uSize;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uSize;
  vec3 c = texture(uSource, uv).rgb * 0.2270270;
  c += texture(uSource, uv + uStep * 1.3846154).rgb * 0.3162162;
  c += texture(uSource, uv - uStep * 1.3846154).rgb * 0.3162162;
  c += texture(uSource, uv + uStep * 3.2307692).rgb * 0.0702703;
  c += texture(uSource, uv - uStep * 3.2307692).rgb * 0.0702703;
  outColor = vec4(c, 1.0);
}`,uniforms:[`uSource`,`uStep`,`uSize`]},up:{source:`#version 300 es
precision highp float;
uniform sampler2D uSource;
uniform sampler2D uBase;
uniform vec2 uSize;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uSize;
  outColor = vec4(texture(uBase, uv).rgb + texture(uSource, uv).rgb * 0.8, 1.0);
}`,uniforms:[`uSource`,`uBase`,`uSize`]},accum:{source:`#version 300 es
precision highp float;
uniform sampler2D uScene;
uniform sampler2D uBloom;
uniform sampler2D uPrev;
uniform vec2 uRes;
uniform float uGlow;
uniform float uBlend;
out vec4 outColor;
void main() {
  vec2 uv = gl_FragCoord.xy / uRes;
  vec3 bloom = texture(uBloom, uv).rgb;
  vec3 current = texture(uScene, uv).rgb + bloom * uGlow;
  vec3 previous = texture(uPrev, uv).rgb;
  outColor = vec4(mix(previous, current, uBlend), 1.0);
}`,uniforms:[`uScene`,`uBloom`,`uPrev`,`uRes`,`uGlow`,`uBlend`]},composite:{source:`#version 300 es
precision highp float;
uniform sampler2D uScene;
uniform vec2 uRes;
uniform float uFade;
uniform float uAberration;
uniform float uLightMode;
uniform float uOpacity;
out vec4 outColor;

float feather(float x, float w) {
  if (w <= 0.0) return 1.0;
  float t = clamp(min(x, 1.0 - x) / w, 0.0, 1.0);
  return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
}

float mask(vec2 uv) {
  return feather(uv.x, uFade * 0.34) * feather(uv.y, uFade * 0.44);
}

vec3 lightAt(vec2 uv) {
  return texture(uScene, uv).rgb;
}

void main() {
  vec2 uv = gl_FragCoord.xy / uRes;
  float m = mask(uv);
  vec2 dir = (uv - 0.5) * vec2(uRes.x / uRes.y, 1.0);
  float edge = 1.0 - m;
  vec2 shift = dir * uAberration * (0.004 + 0.05 * edge * edge) / vec2(uRes.x / uRes.y, 1.0);
  vec2 ur = uv + shift;
  vec2 ub = uv - shift;
  vec3 c = vec3(lightAt(ur).r * mask(ur), lightAt(uv).g * m, lightAt(ub).b * mask(ub));
  float peak = max(max(c.r, c.g), c.b);
  if (peak <= 0.0005) {
    outColor = vec4(0.0);
    return;
  }
  float mapped = peak < 0.75 ? peak : 0.75 + 0.25 * (1.0 - exp(-(peak - 0.75) / 0.25));
  vec3 col = c * (mapped / peak);
  col = mix(col, vec3(mapped), smoothstep(0.9, 2.6, peak) * 0.55);
  float alpha;
  if (uLightMode > 0.5) {
    vec3 hue = c / peak;
    float lum = dot(hue, vec3(0.2126, 0.7152, 0.0722));
    hue = clamp(mix(vec3(lum), hue, 1.7), 0.0, 1.0);
    lum = dot(hue, vec3(0.2126, 0.7152, 0.0722));
    vec3 ink = clamp(hue * (0.46 / max(lum, 0.2)), 0.0, 1.0);
    float lift = max(peak - 0.14, 0.0) / 0.86;
    alpha = (1.0 - exp(-3.2 * lift)) * 0.95;
    col = ink * alpha;
  } else {
    alpha = max(max(col.r, col.g), col.b);
  }
  outColor = vec4(col, alpha) * uOpacity;
}`,uniforms:[`uScene`,`uRes`,`uFade`,`uAberration`,`uLightMode`,`uOpacity`]}},y=Object.keys(v),b=(e,t,n)=>Math.min(n,Math.max(t,e)),x=(e,t)=>{let n=Number(e);return Number.isFinite(n)?n:t},S=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),r):null},C=(e,t)=>{let n=S(e,e.VERTEX_SHADER,_),r=S(e,e.FRAGMENT_SHADER,t),i=n&&r?e.createProgram():null;return!n||!r||!i?(n&&e.deleteShader(n),r&&e.deleteShader(r),null):(e.attachShader(i,n),e.attachShader(i,r),e.linkProgram(i),{program:i,vertex:n,fragment:r})},w=(e,t,n)=>{let{program:r,vertex:i,fragment:a}=t,o=e.getProgramParameter(r,e.LINK_STATUS);if(!o&&!e.isContextLost()){let t=[i,a].filter(t=>!e.getShaderParameter(t,e.COMPILE_STATUS));t.length?t.forEach(t=>console.error(e.getShaderInfoLog(t))):console.error(e.getProgramInfoLog(r))}if(e.deleteShader(i),e.deleteShader(a),!o)return e.deleteProgram(r),null;let s={};for(let t of n)s[t]=e.getUniformLocation(r,t);return{program:r,uniforms:s}},T=(e,t,n)=>{let r=[...new Set([...t].filter(e=>e.trim()))];r.length||r.push(`#`);let i=Math.min(p,r.length),a=Math.ceil(r.length/i),o=document.createElement(`canvas`);o.width=f*i,o.height=f*a;let s=o.getContext(`2d`);s&&(s.font=`500 ${Math.round(f*.74)}px ${n}`,s.textAlign=`center`,s.textBaseline=`middle`,s.fillStyle=`#fff`,r.forEach((e,t)=>{let n=t%i,r=Math.floor(t/i);s.fillText(e,n*f+f/2,r*f+f/2+2)}));let c=e.createTexture();return e.bindTexture(e.TEXTURE_2D,c),e.pixelStorei(e.UNPACK_FLIP_Y_WEBGL,!1),e.pixelStorei(e.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),e.texImage2D(e.TEXTURE_2D,0,e.RGBA8,e.RGBA,e.UNSIGNED_BYTE,o),e.generateMipmap(e.TEXTURE_2D),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_MIN_FILTER,e.LINEAR_MIPMAP_LINEAR),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_MAG_FILTER,e.LINEAR),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_WRAP_S,e.CLAMP_TO_EDGE),e.texParameteri(e.TEXTURE_2D,e.TEXTURE_WRAP_T,e.CLAMP_TO_EDGE),{texture:c,count:r.length,grid:[i,a]}},E=(e,t,n)=>{let r=e*Math.PI/180,i=t*Math.PI/180,a=n*Math.PI/180,o=e=>[e[0]*Math.cos(a)-e[1]*Math.sin(a),e[0]*Math.sin(a)+e[1]*Math.cos(a),e[2]],s=e=>[e[0],e[1]*Math.cos(r)+e[2]*Math.sin(r),-e[1]*Math.sin(r)+e[2]*Math.cos(r)],c=e=>[e[0]*Math.cos(i)+e[2]*Math.sin(i),e[1],-e[0]*Math.sin(i)+e[2]*Math.cos(i)],l=e=>c(s(o(e)));return[l([1,0,0]),l([0,1,0]),l([0,0,1])]},D=({colors:e=m,characters:t=h,fontFamily:n=g,cellSize:s=16,depth:f=12,tilt:p=25,turn:_=0,rotation:S=0,perspective:D=60,sway:O=.5,speed:k=.15,density:A=.1,trails:j=.25,glow:M=.75,flicker:N=.5,scramble:P=.5,brightness:F=1,fade:I=.75,aberration:L=.5,variation:ee=0,opacity:R=1,intro:z=!0,mouseInteraction:B=!0,burstOnClick:V=!0,lightMode:H=!1,paused:U=!1,dpr:W,className:G=``,...K})=>{let q=(0,r.useRef)(null),J=(0,r.useRef)(null),Y=(0,r.useRef)(null),X=(0,r.useRef)(0),[Z,te]=(0,r.useState)(0),Q={colors:(Array.isArray(e)&&e.length?e:m).slice(0,a).map(String),characters:String(t||h),fontFamily:n||g,cellSize:b(x(s,16),6,80),depth:b(Math.round(x(f,12)),1,32),tilt:b(x(p,25),-80,80),turn:b(x(_,0),-80,80),rotation:x(S,0),perspective:b(x(D,60),10,120),sway:b(x(O,.5),0,2),speed:Math.max(0,x(k,.15)),density:b(x(A,.1),0,1),trails:b(x(j,.25),0,1),glow:b(x(M,.75),0,3),flicker:b(x(N,.5),0,1),scramble:b(x(P,.5),0,4),brightness:Math.max(0,x(F,1)),fade:b(x(I,.75),0,1),aberration:b(x(L,.5),0,2),variation:x(ee,0),opacity:b(x(R,1),0,1),intro:z,mouseInteraction:B,burstOnClick:V,lightMode:H,paused:U,dpr:W},$=(0,r.useRef)(Q);return $.current=Q,(0,r.useEffect)(()=>{Y.current?.()}),(0,r.useEffect)(()=>{let e=q.current,t=J.current;if(!e||!t)return;cancelAnimationFrame(X.current),X.current=0;let n=t.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!1,stencil:!1,powerPreference:`default`});if(!n)return;let r=n.getExtension(`KHR_parallel_shader_compile`),i=!!n.getExtension(`EXT_color_buffer_float`),a={},s={},f=!1;for(let e of y){let t=C(n,v[e].source);t?a[e]=t:f=!0}let p=()=>{for(let e of y){let t=a[e];if(!t)continue;delete a[e];let r=w(n,t,v[e].uniforms);r?s[e]=r:f=!0}return!f};r||p();let m=n.createVertexArray(),h=document.createElement(`canvas`);h.width=1,h.height=1;let g=h.getContext(`2d`,{willReadFrequently:!0}),_=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,b=new Float32Array(24),x=new Float32Array(16),S={time:0,glyphTime:0,clock:0,intro:$.current.intro&&!_&&!$.current.paused?0:u,width:1,height:1,ratio:1,paletteKey:``,colorCount:1,atlas:null,atlasKey:``,targets:null,flip:0,fresh:!0,pointer:{x:0,y:0,inside:!1},hover:{x:0,y:0,vx:0,vy:0,presence:0,placed:!1},lean:{x:0,y:0,vx:0,vy:0},angles:{tilt:0,turn:0},clicks:[]},D=0,O=0,k=!0,A=!0,j=!1,M=e=>{if(!g||!e)return[1,1,1];let t=/^[0-9a-f]{3,8}$/i.test(e)?`#${e}`:e;g.clearRect(0,0,1,1),g.fillStyle=`#000000`,g.fillStyle=t,g.fillRect(0,0,1,1);let[n,r,i]=g.getImageData(0,0,1,1).data;return[n/255,r/255,i/255]},N=e=>{let t=e.colors.join(`|`);t!==S.paletteKey&&(S.paletteKey=t,b.fill(0),e.colors.forEach((e,t)=>b.set(M(e),t*3)),S.colorCount=e.colors.length)},P=e=>{let t=`${e.fontFamily}|${e.characters}`;t===S.atlasKey&&S.atlas||(S.atlasKey=t,S.atlas&&n.deleteTexture(S.atlas.texture),S.atlas=T(n,e.characters,e.fontFamily),document.fonts?.load?.(`500 64px ${e.fontFamily}`,e.characters).then(()=>{A&&S.atlasKey===t&&!n.isContextLost()&&(S.atlas&&n.deleteTexture(S.atlas.texture),S.atlas=T(n,e.characters,e.fontFamily),Y.current?.())},()=>{}))},F=(e,t)=>{let r=n.createTexture();n.bindTexture(n.TEXTURE_2D,r),n.texImage2D(n.TEXTURE_2D,0,i?n.RGBA16F:n.RGBA8,e,t,0,n.RGBA,i?n.HALF_FLOAT:n.UNSIGNED_BYTE,null),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MIN_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_MAG_FILTER,n.LINEAR),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_S,n.CLAMP_TO_EDGE),n.texParameteri(n.TEXTURE_2D,n.TEXTURE_WRAP_T,n.CLAMP_TO_EDGE);let a=n.createFramebuffer();return n.bindFramebuffer(n.FRAMEBUFFER,a),n.framebufferTexture2D(n.FRAMEBUFFER,n.COLOR_ATTACHMENT0,n.TEXTURE_2D,r,0),n.clearColor(0,0,0,1),n.clear(n.COLOR_BUFFER_BIT),n.bindFramebuffer(n.FRAMEBUFFER,null),{texture:r,framebuffer:a,width:e,height:t}},I=e=>{n.deleteTexture(e.texture),n.deleteFramebuffer(e.framebuffer)},L=()=>{S.targets&&(I(S.targets.scene),S.targets.trail.forEach(I),S.targets.levels.forEach(e=>{I(e.a),I(e.b)}),S.targets=null)},ee=()=>{let e=t.width,n=t.height;if(S.targets&&S.targets.width===e&&S.targets.height===n)return;L();let r=Math.min(1,1.5/Math.max(S.ratio,1)),i=Math.max(1,Math.round(e*r)),a=Math.max(1,Math.round(n*r)),o=[],s=i,c=a;for(let e=0;e<l;e++)s=Math.max(1,Math.round(s/2)),c=Math.max(1,Math.round(c/2)),o.push({a:F(s,c),b:F(s,c)});S.targets={width:e,height:n,scene:F(i,a),trail:[F(e,n),F(e,n)],levels:o},S.flip=0,S.fresh=!0},R=()=>{let e=$.current,t=S.clock;S.angles.tilt=e.tilt+e.sway*4*Math.sin(t*.17+1.1)+S.lean.y,S.angles.turn=e.turn+e.sway*9*Math.sin(t*.11)+S.lean.x},z=(e,t)=>{let n=$.current,r=1/Math.tan(n.perspective*Math.PI/180/2),[i,a,o]=E(S.angles.tilt,S.angles.turn,n.rotation),s=[(e-S.width/2)/S.height,(S.height/2-t)/S.height,-r],c=s[0]*o[0]+s[1]*o[1]+s[2]*o[2];if(c>-1e-5)return null;let l=-r*o[2]/c,u=[s[0]*l,s[1]*l,s[2]*l+r],d=n.cellSize/S.height;return{x:(u[0]*i[0]+u[1]*i[1]+u[2]*i[2])/d,y:(u[0]*a[0]+u[1]*a[1]+u[2]*a[2])/d}},B=(e,t,r,i)=>{n.bindFramebuffer(n.FRAMEBUFFER,t?t.framebuffer:null),n.viewport(0,0,r,i),n.useProgram(e.program),n.drawArrays(n.TRIANGLES,0,3)},V=(e,t)=>{n.activeTexture(n.TEXTURE0+e),n.bindTexture(n.TEXTURE_2D,t)},H=e=>{let{scene:r,down:i,blur:a,up:o,accum:c,composite:l}=s;if(!r||!i||!a||!o||!c||!l||f||j)return;let u=$.current;if(N(u),P(u),ee(),!S.atlas||!S.targets)return;let d=S.targets,p=t.width,h=t.height;n.disable(n.BLEND),n.bindVertexArray(m),R();let g=r.uniforms;n.useProgram(r.program),V(0,S.atlas.texture),n.uniform1i(g.uAtlas,0),n.uniform2f(g.uRes,d.scene.width,d.scene.height),n.uniform2f(g.uAtlasGrid,S.atlas.grid[0],S.atlas.grid[1]),n.uniform1f(g.uCount,S.atlas.count);let _=u.cellSize/S.height;n.uniform1f(g.uCell,_);let[v,y,C]=E(S.angles.tilt,S.angles.turn,u.rotation);n.uniformMatrix3fv(g.uBasis,!1,[...v,...y,...C]),n.uniform1f(g.uFocal,1/Math.tan(u.perspective*Math.PI/180/2)),n.uniform1f(g.uDepth,u.depth),n.uniform1f(g.uTime,S.time),n.uniform1f(g.uGlyphTime,S.glyphTime),n.uniform1f(g.uDensity,u.density),n.uniform1f(g.uFlicker,u.flicker*.07),n.uniform1f(g.uBrightness,u.brightness),n.uniform1f(g.uSeed,u.variation%1e3*13.37),n.uniform3fv(g.uColors,b),n.uniform1f(g.uColorCount,S.colorCount),n.uniform4f(g.uHover,S.hover.x,S.hover.y,5.5,S.hover.presence),x.fill(0),S.clicks.forEach((e,t)=>{x[t*4]=e.x,x[t*4+1]=e.y,x[t*4+2]=S.clock-e.start,x[t*4+3]=1}),n.uniform4fv(g.uClicks,x),n.uniform1f(g.uIntro,S.intro),B(r,d.scene,d.scene.width,d.scene.height);let w=d.scene;d.levels.forEach(e=>{n.useProgram(i.program),V(0,w.texture),n.uniform1i(i.uniforms.uSource,0),n.uniform2f(i.uniforms.uTexel,1/w.width,1/w.height),B(i,e.a,e.a.width,e.a.height),n.useProgram(a.program),n.uniform1i(a.uniforms.uSource,0),n.uniform2f(a.uniforms.uSize,e.a.width,e.a.height),V(0,e.a.texture),n.uniform2f(a.uniforms.uStep,1/e.a.width,0),B(a,e.b,e.a.width,e.a.height),V(0,e.b.texture),n.uniform2f(a.uniforms.uStep,0,1/e.a.height),B(a,e.a,e.a.width,e.a.height),w=e.a});for(let e=d.levels.length-2;e>=0;e--){let t=d.levels[e];n.useProgram(o.program),V(0,d.levels[e+1].a.texture),V(1,t.a.texture),n.uniform1i(o.uniforms.uSource,0),n.uniform1i(o.uniforms.uBase,1),n.uniform2f(o.uniforms.uSize,t.b.width,t.b.height),B(o,t.b,t.b.width,t.b.height);let r=t.a;t.a=t.b,t.b=r}let T=d.trail[S.flip],D=d.trail[1-S.flip],O=c.uniforms;n.useProgram(c.program),V(0,d.scene.texture),V(1,d.levels[0].a.texture),V(2,T.texture),n.uniform1i(O.uScene,0),n.uniform1i(O.uBloom,1),n.uniform1i(O.uPrev,2),n.uniform2f(O.uRes,p,h),n.uniform1f(O.uGlow,u.glow*(u.lightMode?.25:1.8));let k=u.trails*.15;n.uniform1f(O.uBlend,S.fresh||k<=.001?1:1-Math.exp(-Math.max(e,1/240)/k)),B(c,D,p,h),S.flip=1-S.flip,S.fresh=!1;let A=l.uniforms;n.useProgram(l.program),V(0,D.texture),n.uniform1i(A.uScene,0),n.uniform2f(A.uRes,p,h),n.uniform1f(A.uFade,u.fade),n.uniform1f(A.uAberration,u.aberration),n.uniform1f(A.uLightMode,+!!u.lightMode),n.uniform1f(A.uOpacity,u.opacity),B(l,null,p,h),n.bindVertexArray(null)},U=()=>{let n=$.current,r=Math.max(1,e.clientWidth),i=Math.max(1,e.clientHeight),a=Math.min(n.dpr||window.devicePixelRatio||1,2),o=Math.max(r,i)*a,s=o>c?a*c/o:a,l=Math.max(1,Math.round(r*s)),u=Math.max(1,Math.round(i*s));(t.width!==l||t.height!==u)&&(t.width=l,t.height=u),S.width=r,S.height=i,S.ratio=u/i,S.fresh=!0,H(0)},W=()=>y.filter(e=>a[e]),G=()=>y.some(e=>{let t=a[e];return!!(t&&r&&!n.getProgramParameter(t.program,r.COMPLETION_STATUS_KHR))}),K=()=>f?!1:W().length?!r||G()?!1:p():!0,Z=e=>{if(D=0,!A||!k||document.hidden||j)return;if(!K()){!f&&W().length&&(D=requestAnimationFrame(Z));return}let t=$.current,n=O?Math.min(.05,(e-O)/1e3):0;O=e;let r=!t.paused&&!_;r?(S.clock+=n,S.intro+=n,S.time+=n*t.speed,S.glyphTime+=n*t.scramble,S.clicks=S.clicks.filter(e=>S.clock-e.start<d)):S.intro<u&&(S.intro=u);let{pointer:i,hover:a,lean:o}=S,s=t.mouseInteraction&&i.inside&&!_,c=s?(i.x/S.width*2-1)*5:0,l=s?(i.y/S.height*2-1)*3:0;n>0&&(o.vx+=(40*(c-o.x)-12*o.vx)*n,o.vy+=(40*(l-o.y)-12*o.vy)*n,o.x+=o.vx*n,o.y+=o.vy*n),R();let p=s?z(i.x,i.y):null;p&&(a.placed||(a.x=p.x,a.y=p.y,a.vx=0,a.vy=0,a.placed=!0),n>0&&(a.vx+=(90*(p.x-a.x)-18*a.vx)*n,a.vy+=(90*(p.y-a.y)-18*a.vy)*n,a.x+=a.vx*n,a.y+=a.vy*n));let m=+!!p;a.presence+=(m-a.presence)*(1-Math.exp(-n/(m>a.presence?.25:.6))),!p&&a.presence<.001&&(a.placed=!1),H(n);let h=r&&(t.speed>0||t.scramble>0||t.sway>0||S.clicks.length>0),g=Math.abs(m-a.presence)>.002||S.intro<u||Math.hypot(o.vx,o.vy)>.01||Math.hypot(c-o.x,l-o.y)>.01;h||g?D=requestAnimationFrame(Z):O=0},Q=()=>{!D&&A&&k&&!document.hidden&&!j&&(D=requestAnimationFrame(Z))},ne=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;return{x:r,y:i,inside:r>=0&&i>=0&&r<=n.width&&i<=n.height}},re=e=>{let t=ne(e);S.pointer.x=t.x,S.pointer.y=t.y,S.pointer.inside=t.inside,Q()},ie=e=>{let t=$.current;if(!t.mouseInteraction||!t.burstOnClick||e.button!==0||_||t.paused||e.target instanceof Element&&e.target.closest(`a, button, input, textarea, select, label, [role="button"]`))return;let n=ne(e);if(!n.inside)return;let r=z(n.x,n.y);if(r){for(S.clicks.push({x:r.x,y:r.y,start:S.clock});S.clicks.length>o;)S.clicks.shift();Q()}},ae=()=>{S.pointer.inside=!1,Q()},oe=()=>{O=0,Q()},se=e=>{e.preventDefault(),j=!0,cancelAnimationFrame(D),D=0},ce=()=>te(e=>e+1),le=new ResizeObserver(U);le.observe(e);let ue=new IntersectionObserver(e=>{k=e.some(e=>e.isIntersecting),k&&(O=0,Q())});return ue.observe(e),window.addEventListener(`pointermove`,re,{passive:!0}),window.addEventListener(`pointerdown`,ie),document.documentElement.addEventListener(`pointerleave`,ae),document.addEventListener(`visibilitychange`,oe),t.addEventListener(`webglcontextlost`,se),t.addEventListener(`webglcontextrestored`,ce),U(),Q(),Y.current=()=>{D||H(0),Q()},()=>{if(A=!1,cancelAnimationFrame(D),Y.current=null,le.disconnect(),ue.disconnect(),window.removeEventListener(`pointermove`,re),window.removeEventListener(`pointerdown`,ie),document.documentElement.removeEventListener(`pointerleave`,ae),document.removeEventListener(`visibilitychange`,oe),t.removeEventListener(`webglcontextlost`,se),t.removeEventListener(`webglcontextrestored`,ce),!n.isContextLost()){n.deleteVertexArray(m),L(),S.atlas&&n.deleteTexture(S.atlas.texture),y.forEach(e=>{let t=s[e];t&&n.deleteProgram(t.program)});let e=()=>{let t=W();t.length&&!n.isContextLost()&&(G()?requestAnimationFrame(e):t.forEach(e=>{let t=a[e];t&&(n.deleteShader(t.vertex),n.deleteShader(t.fragment),n.deleteProgram(t.program),delete a[e])}))};e()}let e=()=>{X.current=0,!t.isConnected&&!n.isContextLost()&&n.getExtension(`WEBGL_lose_context`)?.loseContext()};t.isConnected?X.current=requestAnimationFrame(e):e()}},[Z]),(0,i.jsx)(`div`,{ref:q,className:[`relative h-full w-full overflow-hidden`,G].filter(Boolean).join(` `),...K,children:(0,i.jsx)(`canvas`,{ref:J,className:`absolute inset-0 block h-full w-full`,"aria-hidden":`true`})})};export{D as default};