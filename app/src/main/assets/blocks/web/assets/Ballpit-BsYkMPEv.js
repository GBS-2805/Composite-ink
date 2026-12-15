import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n}from"./block-preview-LALJAYkm.js";var r=e(n(),1),i=t(),a=50,o=20,s=1.5,c=16,l=12,u=.01,d={satin:{roughness:.42,metalness:0,coat:.35,coatRoughness:.22,scatter:1,frost:0},matte:{roughness:.92,metalness:0,coat:0,coatRoughness:.5,scatter:.5,frost:0},gloss:{roughness:.2,metalness:0,coat:1,coatRoughness:.08,scatter:1,frost:0},frosted:{roughness:.55,metalness:0,coat:.6,coatRoughness:.18,scatter:1.5,frost:1},metal:{roughness:.3,metalness:1,coat:0,coatRoughness:.2,scatter:0,frost:0}},f=`#version 300 es
precision highp float;
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec4 aSphere;
layout(location = 2) in vec4 aColor;
layout(location = 3) in vec4 aShade;
uniform mat4 uProj;
uniform float uCameraZ;
uniform float uPixel;
out vec3 vPoint;
flat out vec3 vCenter;
flat out float vRadius;
flat out vec4 vColor;
flat out vec4 vShade;
void main() {
  vec3 c = vec3(aSphere.xy, aSphere.z - uCameraZ);
  float r = aSphere.w;
  float d = length(c);
  vec3 toCamera = -c / d;
  vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), toCamera));
  vec3 up = cross(toCamera, right);
  float reach = r * d / sqrt(max(d * d - r * r, 1e-4)) + uPixel * d * 2.0;
  vec3 p = c + (right * aCorner.x + up * aCorner.y) * reach;
  vPoint = p;
  vCenter = c;
  vRadius = r;
  vColor = aColor;
  vShade = aShade;
  gl_Position = uProj * vec4(p, 1.0);
}`,p=`#version 300 es
precision highp float;
in vec3 vPoint;
flat in vec3 vCenter;
flat in float vRadius;
flat in vec4 vColor;
flat in vec4 vShade;
uniform mat4 uProj;
uniform vec3 uLightPos;
uniform vec3 uLight;
uniform float uExposure;
uniform float uShadow;
uniform vec4 uSurface;
uniform vec2 uExtra;
out vec4 outColor;

const float PI = 3.14159265;

float lobe(vec3 d, vec3 axis, float sharp) {
  return pow(max(dot(d, axis), 0.0), sharp) * (sharp + 1.0) * 0.16;
}

vec3 studio(vec3 d, float rough) {
  float r = clamp(rough, 0.0, 1.0);
  float sharp = mix(60.0, 1.2, sqrt(r));
  vec3 col = mix(vec3(0.085, 0.085, 0.09), vec3(0.38, 0.38, 0.39), smoothstep(-0.7, 0.9, d.y));
  col += vec3(1.0, 0.99, 0.97) * 2.6 * lobe(d, normalize(vec3(-0.42, 0.78, 0.47)), sharp);
  col += vec3(0.97, 0.98, 1.0) * 1.1 * lobe(d, normalize(vec3(0.78, 0.22, 0.58)), sharp * 0.7);
  col += vec3(1.0) * 1.3 * lobe(d, normalize(vec3(0.15, 0.55, -0.82)), sharp * 0.8);
  return col;
}

vec2 envBRDF(float NoV, float rough) {
  vec4 c0 = vec4(-1.0, -0.0275, -0.572, 0.022);
  vec4 c1 = vec4(1.0, 0.0425, 1.04, -0.04);
  vec4 r = rough * c0 + c1;
  float a = min(r.x * r.x, exp2(-9.28 * NoV)) * r.x + r.y;
  return vec2(-1.04, 1.04) * a + r.zw;
}

float ggx(float NoH, float a) {
  float a2 = a * a;
  float d = NoH * NoH * (a2 - 1.0) + 1.0;
  return a2 / (PI * d * d);
}

float smith(float NoV, float NoL, float a) {
  float k = a * 0.5;
  return 0.25 / max((NoV * (1.0 - k) + k) * (NoL * (1.0 - k) + k), 1e-4);
}

vec3 aces(vec3 x) {
  return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
  vec3 rd = normalize(vPoint);
  float b = dot(vCenter, rd);
  float h = length(vCenter - rd * b);
  float r = vRadius;
  float aa = max(fwidth(h), 1e-5);
  float cover = clamp((r - h) / aa + 0.5, 0.0, 1.0);
  if (cover <= 0.002) discard;
  float hc = min(h, r * 0.9995);
  float t = b - sqrt(r * r - hc * hc);
  vec3 pos = rd * t;
  vec3 n = normalize(pos - vCenter);
  vec4 clip = uProj * vec4(pos, 1.0);
  gl_FragDepth = clamp(clip.z / clip.w * 0.5 + 0.5, 0.0, 1.0);

  vec3 v = -rd;
  vec3 albedo = vColor.rgb;
  bool lamp = vColor.a > 0.5;
  vec3 dn = fwidth(n);
  float rough = sqrt(min(uSurface.x * uSurface.x + dot(dn, dn) * 0.6, 1.0));
  float metal = uSurface.y;
  float coat = uSurface.z;
  float coatRough = sqrt(min(uSurface.w * uSurface.w + dot(dn, dn) * 0.6, 1.0));
  float NoV = clamp(dot(n, v), 1e-4, 1.0);
  vec3 R = reflect(-v, n);

  float occlusion = vShade.w * smoothstep(-0.15, 0.9, dot(n, vShade.xyz));
  float ao = 1.0 - uShadow * occlusion;
  float specAo = 1.0 - uShadow * occlusion * 0.7;

  vec3 L = uLightPos - pos;
  float dist2 = dot(L, L);
  L *= inversesqrt(dist2);
  vec3 radiance = lamp ? vec3(0.0) : uLight / (dist2 + 1.0);
  float NoL = clamp(dot(n, L), 0.0, 1.0);
  vec3 H = normalize(L + v);
  float NoH = clamp(dot(n, H), 0.0, 1.0);
  float VoH = clamp(dot(v, H), 0.0, 1.0);

  vec3 F0 = mix(vec3(0.04), albedo, metal);
  vec2 ab = envBRDF(NoV, rough);
  vec3 Fr = max(vec3(1.0 - rough), F0) - F0;
  vec3 kS = F0 + Fr * pow(1.0 - NoV, 5.0);
  vec3 diffuseColor = albedo * (1.0 - metal);
  vec3 irradiance = studio(n, 1.0) * 1.15;
  vec3 envSpec = studio(R, rough) * (F0 * ab.x + ab.y);
  vec3 col = diffuseColor * irradiance * (1.0 - kS) * ao + envSpec * specAo;
  vec3 F = F0 + (1.0 - F0) * pow(1.0 - VoH, 5.0);
  float a = max(rough * rough, 0.06);
  vec3 spec = ggx(NoH, a) * smith(NoV, NoL, a) * F;
  float wrap = clamp((dot(n, L) + 0.3) / 1.3, 0.0, 1.0);
  col += (diffuseColor * (1.0 - F) / PI * wrap + spec * NoL) * radiance;
  vec3 sh = normalize(L + n * 0.1);
  float scatter = pow(clamp(dot(v, -sh), 0.0, 1.0), 2.0) * 10.0 + 0.04;
  col += scatter * albedo * radiance * 0.03 * uExtra.x;
  float alpha = 1.0;
  if (uExtra.y > 0.5) {
    float rim = pow(1.0 - NoV, 2.5);
    col += albedo * (studio(-R, 1.0) * 0.35 + 0.06) * (1.0 - rim);
    col += radiance * albedo * pow(max(dot(-v, L), 0.0), 3.0) * 0.08;
    alpha = mix(0.5, 0.96, rim);
  }
  if (coat > 0.0) {
    float Fc = 0.04 + 0.96 * pow(1.0 - NoV, 5.0);
    float ca = max(coatRough * coatRough, 0.03);
    vec3 coatEnv = studio(R, coatRough) * Fc;
    float coatSpec = ggx(NoH, ca) * smith(NoV, NoL, ca) * (0.04 + 0.96 * pow(1.0 - VoH, 5.0)) * NoL;
    col = col * (1.0 - Fc * coat) + (coatEnv * specAo + radiance * coatSpec) * coat;
    alpha = mix(alpha, 1.0, Fc * coat);
  }
  if (lamp) col += uLight * 0.0025 * (0.4 + 0.6 * albedo);
  col = aces(col * uExposure);
  col = pow(col, vec3(1.0 / 2.2));
  col += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
  float a2 = alpha * cover;
  outColor = vec4(col * a2, a2);
}`,m=(e,t,n)=>Math.min(n,Math.max(t,e)),h=(e,t,n)=>{let r=e.createShader(t);return r?(e.shaderSource(r,n),e.compileShader(r),e.getShaderParameter(r,e.COMPILE_STATUS)?r:(e.deleteShader(r),null)):null},g=e=>{let t=h(e,e.VERTEX_SHADER,f),n=h(e,e.FRAGMENT_SHADER,p),r=e.createProgram();if(!t||!n||!r)return null;if(e.attachShader(r,t),e.attachShader(r,n),e.linkProgram(r),e.deleteShader(t),e.deleteShader(n),!e.getProgramParameter(r,e.LINK_STATUS))return e.deleteProgram(r),null;let i={},a=e.getProgramParameter(r,e.ACTIVE_UNIFORMS);for(let t=0;t<a;t++){let n=e.getActiveUniform(r,t);n&&(i[n.name]=e.getUniformLocation(r,n.name))}return{program:r,uniforms:i}},_=e=>{let t;if(typeof e==`number`)t=[(e>>16&255)/255,(e>>8&255)/255,(e&255)/255];else{let n=String(e||`#ffffff`).replace(`#`,``).trim();(n.length===3||n.length===4)&&(n=n.slice(0,3).split(``).map(e=>e+e).join(``));let r=parseInt(n.slice(0,6),16);t=Number.isNaN(r)?[1,1,1]:[(r>>16&255)/255,(r>>8&255)/255,(r&255)/255]}return t.map(e=>e**2.2)},v=({count:e=200,colors:t=[`#ffffff`],material:n=`satin`,minSize:f=.5,maxSize:p=1,gravity:h=.5,friction:v=.9975,wallBounce:y=.95,bounce:b=.85,depth:x=2,drift:S=0,followCursor:C=!0,cursorSize:w=1,grab:T=!0,clickEffect:E=`burst`,lightColor:D=`#ffffff`,lightIntensity:O=1,exposure:k=1,shadows:A=.6,intro:j=!0,dpr:M,className:N=``,style:P})=>{let ee=(0,r.useRef)(null),F=(0,r.useRef)(null),I=(0,r.useRef)(null),L=(0,r.useRef)(0),R={count:Math.round(m(e,1,4e3)),colors:Array.isArray(t)&&t.length?t:[`#ffffff`],material:d[n]?n:`satin`,minSize:Math.max(.05,Math.min(f,p)),maxSize:Math.max(.05,Math.max(f,p)),gravity:h,friction:m(v,.5,1),wallBounce:m(y,0,1),bounce:m(b,0,1),depth:Math.max(0,x),drift:Math.max(0,S),followCursor:C,cursorSize:Math.max(0,w),grab:T,clickEffect:E,lightColor:D,lightIntensity:O>20?O/200:Math.max(0,O),exposure:Math.max(0,k),shadows:m(A,0,1),intro:j,dpr:M},z=(0,r.useRef)(R);return z.current=R,(0,r.useEffect)(()=>{window.clearTimeout(L.current);let e=ee.current,t=F.current,n=t?.getContext(`webgl2`,{alpha:!0,premultipliedAlpha:!0,antialias:!1,depth:!0,stencil:!1,powerPreference:`high-performance`});if(!e||!t||!n)return;let r=g(n);if(!r)return;let i=r.uniforms,f=window.matchMedia?.(`(prefers-reduced-motion: reduce)`).matches??!1,p={width:1,height:1,ratio:1,halfW:9,halfH:9,fit:1,tan:Math.tan(a*Math.PI/360)},h=new Float32Array(16),v=n.createVertexArray();n.bindVertexArray(v);let y=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,y),n.bufferData(n.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),n.STATIC_DRAW),n.enableVertexAttribArray(0),n.vertexAttribPointer(0,2,n.FLOAT,!1,0,0);let b=n.createBuffer();n.bindBuffer(n.ARRAY_BUFFER,b);for(let e=0;e<3;e++)n.enableVertexAttribArray(1+e),n.vertexAttribPointer(1+e,4,n.FLOAT,!1,48,e*16),n.vertexAttribDivisor(1+e,1);n.bindVertexArray(null);let x=0,S=0,C=new Float32Array,w=new Float32Array,T=new Float32Array,E=new Float32Array,D=new Float32Array,O=new Float32Array,k=new Float32Array,A=new Float32Array,j=new Float32Array,M=new Float32Array,N=new Float32Array,P=new Float32Array,R=new Uint16Array,B=new Uint8Array,te=new Int32Array,ne=new Int32Array,V=new Int32Array(1),H=new Float32Array(l),U=new Int32Array(2),re=new Int32Array(2),ie=[],ae=``,oe=``,se=e=>{let t=(t,n=1)=>{let r=new Float32Array(e*n);return r.set(t.subarray(0,Math.min(t.length,r.length))),r},r=t=>{let n=new Uint8Array(e);return n.set(t.subarray(0,Math.min(t.length,n.length))),n};C=t(C),w=t(w),T=t(T),E=t(E),D=t(D),O=t(O),k=t(k),A=t(A),j=t(j),M=t(M),N=t(N,4),P=t(P,3);let i=new Uint16Array(e);i.set(R.subarray(0,Math.min(R.length,e))),R=i,B=r(B),te=new Int32Array(e),ne=new Int32Array(e),V=new Int32Array(e+1),H=new Float32Array((e+1)*l),x=e,n.bindBuffer(n.ARRAY_BUFFER,b),n.bufferData(n.ARRAY_BUFFER,H.byteLength,n.DYNAMIC_DRAW)},W={x:0,y:0,inside:!1,down:!1,downX:0,downY:0,downAt:0,moved:!1},G={x:0,y:0,z:0,r:0,tx:0,ty:0,vx:0,vy:0},K={x:0,y:5,z:6,flash:0},q={index:-1,ox:0,oy:0,tx:0,ty:0,vx:0,vy:0},ce=0,le=0,ue=0,de=0,fe=!0,pe=0,me=(e,t,n)=>{let r=k[e],i=Math.max(t.depth-r,0);if(B[e]=1,n&&t.gravity>.05)C[e]=(Math.random()*2-1)*Math.max(p.halfW-r,.01),w[e]=p.halfH+r+Math.random()*p.halfH*2.2,T[e]=(Math.random()*2-1)*i,E[e]=(Math.random()-.5)*2,D[e]=-(4+Math.random()*5),O[e]=0,B[e]=0;else if(n){let t=(Math.random()*2-1)*Math.max(p.halfW-r,.01),n=(Math.random()*2-1)*Math.max(p.halfH-r,.01),a=(Math.random()*2-1)*i;C[e]=(Math.random()*2-1)*.6,w[e]=(Math.random()*2-1)*.6,T[e]=(Math.random()*2-1)*Math.min(i,.3),E[e]=(t-C[e])*2.2,D[e]=(n-w[e])*2.2,O[e]=(a-T[e])*2.2,le=1}else C[e]=(Math.random()*2-1)*Math.max(p.halfW-r,.01),w[e]=(Math.random()*2-1)*Math.max(p.halfH-r,.01),T[e]=(Math.random()*2-1)*i,E[e]=0,D[e]=0,O[e]=0},he=e=>{for(let t=0;t<S;t++)k[t]=(e.minSize+j[t]*(e.maxSize-e.minSize))*p.fit,A[t]=1/(k[t]*k[t]*k[t])},ge=e=>{ie=e.colors.map(_),ae=e.colors.join(`|`)},_e=(e,t)=>{let n=`${e.minSize}:${e.maxSize}:${p.fit}`;if(e.count!==S){e.count>x&&se(Math.max(e.count,Math.ceil(x*1.5)));let n=S;S=e.count;for(let r=n;r<S;r++)j[r]=Math.random(),R[r]=r,M[r]=Math.random()*Math.PI*2,k[r]=(e.minSize+j[r]*(e.maxSize-e.minSize))*p.fit,A[r]=1/(k[r]*k[r]*k[r]),me(r,e,(!t||e.intro)&&!f);for(let e=0;e<=S;e++)V[e]=e}n!==oe&&(oe=n,he(e)),e.colors.join(`|`)!==ae&&ge(e)},J=0,Y=0,X=new Int32Array,Z=new Float32Array,ve=new Float64Array,ye=new Float32Array,Q={scale:1,x0:0,y0:0,z0:0,nx:1,ny:1,nz:1},be=(e,t)=>{Q.scale=1/e,Q.x0=-p.halfW-e,Q.y0=-p.halfH-e,Q.z0=-Math.max(t.depth,t.maxSize)-e,Q.nx=Math.max(1,Math.ceil((p.halfW*2+e*2)*Q.scale)+1),Q.ny=Math.max(1,Math.ceil((p.halfH*2+e*2)*Q.scale)+1),Q.nz=Math.max(1,Math.ceil((Math.max(t.depth,t.maxSize)*2+e*2)*Q.scale)+1);let n=Q.nx*Q.ny*Q.nz;U.length<n+1&&(U=new Int32Array(n+1),re=new Int32Array(n+1)),U.fill(0,0,n+1);for(let e=0;e<S;e++){let t=m(Math.floor((C[e]-Q.x0)*Q.scale),0,Q.nx-1),n=m(Math.floor((w[e]-Q.y0)*Q.scale),0,Q.ny-1),r=(m(Math.floor((T[e]-Q.z0)*Q.scale),0,Q.nz-1)*Q.ny+n)*Q.nx+t;te[e]=r,U[r+1]++}for(let e=1;e<=n;e++)U[e]+=U[e-1];re.set(U.subarray(0,n+1));for(let e=0;e<S;e++)ne[re[te[e]]++]=e},xe=(e,t,n,r,i,a,o,s)=>{if(t>=o||Y>=J)return;let c=E[e]*n+D[e]*r+O[e]*i,l=Y,u=Math.fround(t);X[l*2]=e,X[l*2+1]=-2,Z[l*3]=n,Z[l*3+1]=r,Z[l*3+2]=i,ve[l]=u>0?-u/s:Math.fround(c<-1.5?-a*c:0),ye[l]=0,Y++},Se=(e,t,n,r)=>{let i=q.index,{nx:a,ny:o,nz:s}=Q,c=C,l=w,u=T,d=E,f=D,h=O,g=k,_=N,v=te,y=U,b=ne,x=X,A=Z,j=ve,M=ye,P=J,ee=e.bounce;Y=0;for(let C=0;C<S;C++){let S=v[C],w=S%a,T=Math.floor(S/a)%o,E=Math.floor(S/(a*o)),D=c[C],O=l[C],k=u[C],N=g[C],F=w>0?w-1:w,I=w<a-1?w+2:w+1;for(let e=E>0?-1:0;e<=+(E<s-1);e++)for(let s=T>0?-1:0;s<=+(T<o-1);s++){let p=((E+e)*o+T+s)*a,v=y[p+I];for(let e=y[p+F];e<v;e++){let a=b[e];if(a<=C)continue;let o=c[a]-D,s=l[a]-O,p=u[a]-k,v=o*o+s*s+p*p,y=N+g[a],S=Math.max(y+r,n?y*1.4:0);if(v>=S*S||v<1e-12)continue;let w=Math.sqrt(v),T=o/w,E=s/w,F=p/w;if(n){let e=m(1-(w-y)/(y*.4),0,1);_[C*4]+=T*e,_[C*4+1]+=E*e,_[C*4+2]+=F*e,_[C*4+3]+=e,_[a*4]-=T*e,_[a*4+1]-=E*e,_[a*4+2]-=F*e,_[a*4+3]+=e}if(w>=y+r||Y>=P||C===i&&a===i)continue;let I=(d[a]-d[C])*T+(f[a]-f[C])*E+(h[a]-h[C])*F,L=Y,R=Math.fround(w-y);x[L*2]=C,x[L*2+1]=a,A[L*3]=T,A[L*3+1]=E,A[L*3+2]=F,j[L]=R>0?-R/t:Math.fround(I<-1.5?-ee*I:0),M[L]=0,Y++}}if(C!==i){let n=N,i=Math.max(e.depth-n,0);xe(C,D+p.halfW-n,1,0,0,e.wallBounce,r,t),xe(C,p.halfW-n-D,-1,0,0,e.wallBounce,r,t),xe(C,O+p.halfH-n,0,1,0,e.wallBounce,r,t),B[C]&&xe(C,p.halfH-n-O,0,-1,0,e.wallBounce,r,t),xe(C,k+i,0,0,1,e.wallBounce,r,t),xe(C,i-k,0,0,-1,e.wallBounce,r,t)}if(G.r>.01&&C!==i&&Y<P){let e=D-G.x,n=O-G.y,i=k-G.z,a=N+G.r,o=e*e+n*n+i*i;if(o<(a+r)*(a+r)&&o>1e-12){let r=Math.sqrt(o),s=e/r,c=n/r,l=i/r,u=(d[C]-G.vx)*s+(f[C]-G.vy)*c+h[C]*l,p=Y,m=Math.fround(r-a);x[p*2]=C,x[p*2+1]=-1,A[p*3]=s,A[p*3+1]=c,A[p*3+2]=l,j[p]=m>0?-m/t:Math.fround(u<-1.5?-ee*u:0),M[p]=0,Y++}}}},Ce=()=>{let e=q.index,t=S>800?5:8,n=E,r=D,i=O,a=A,o=X,s=Z,c=ve,l=ye,u=Y,d=G.vx,f=G.vy;for(let p=0;p<t;p++)for(let t=0;t<u;t++){let u=o[t*2],p=o[t*2+1],m=s[t*3],h=s[t*3+1],g=s[t*3+2],_=c[t],v=l[t];if(p<0){let e=p===-1?(n[u]-d)*m+(r[u]-f)*h+i[u]*g:n[u]*m+r[u]*h+i[u]*g,a=Math.max(v+_-e,0),o=a-v;l[t]=a,n[u]+=o*m,r[u]+=o*h,i[u]+=o*g;continue}let y=u===e?0:a[u],b=p===e?0:a[p],x=y+b;if(x<=0)continue;let S=(n[p]-n[u])*m+(r[p]-r[u])*h+(i[p]-i[u])*g,C=Math.max(v+(_-S)/x,0),w=C-v;l[t]=C,n[u]-=w*y*m,r[u]-=w*y*h,i[u]-=w*y*g,n[p]+=w*b*m,r[p]+=w*b*h,i[p]+=w*b*g}},we=()=>{let e=q.index,t=C,n=w,r=T,i=k,a=A,o=X,s=Y,c=G.x,l=G.y,d=G.z,f=G.r;for(let p=0;p<2;p++)for(let p=0;p<s;p++){let s=o[p*2],m=o[p*2+1];if(m===-2)continue;if(m<0){let e=t[s]-c,a=n[s]-l,o=r[s]-d,p=Math.sqrt(e*e+a*a+o*o),m=i[s]+f-p-u;if(m<=0||p<1e-6)continue;let h=m*.5/p;t[s]+=e*h,n[s]+=a*h,r[s]+=o*h;continue}let h=t[m]-t[s],g=n[m]-n[s],_=r[m]-r[s],v=Math.sqrt(h*h+g*g+_*_),y=i[s]+i[m]-v-u;if(y<=0||v<1e-6)continue;let b=s===e?0:a[s],x=m===e?0:a[m],S=b+x;if(S<=0)continue;let C=y*.3/(v*S);t[s]-=h*C*b,n[s]-=g*C*b,r[s]-=_*C*b,t[m]+=h*C*x,n[m]+=g*C*x,r[m]+=_*C*x}},Te=e=>{let t=p.halfW,n=p.halfH,r=e.wallBounce;for(let i=0;i<S;i++){let a=k[i];C[i]<-t+a?(C[i]=-t+a,E[i]<0&&(E[i]=E[i]<-1.5?-E[i]*r:0)):C[i]>t-a&&(C[i]=t-a,E[i]>0&&(E[i]=E[i]>1.5?-E[i]*r:0)),w[i]<-n+a?(w[i]=-n+a,D[i]<0&&(D[i]=D[i]<-1.5?-D[i]*r:0),E[i]*=.995,O[i]*=.995):B[i]&&w[i]>n-a&&(w[i]=n-a,D[i]>0&&(D[i]=D[i]>1.5?-D[i]*r:0)),!B[i]&&w[i]<n-a&&(B[i]=1);let o=Math.max(e.depth-a,0);T[i]<-o?(T[i]=-o,O[i]<0&&(O[i]=O[i]<-1.5?-O[i]*r:0)):T[i]>o&&(T[i]=o,O[i]>0&&(O[i]=O[i]>1.5?-O[i]*r:0))}},Ee=(e,t,n)=>{let r=e.gravity*45,i=e.friction**(t*60)*(le>0?Math.exp(-2.2*t):1),a=f?0:e.drift*2.2,o=e.maxSize*p.fit,s=o*.3;J<S*12&&(J=S*12,X=new Int32Array(J*2),Z=new Float32Array(J*3),ve=new Float64Array(J),ye=new Float32Array(J));for(let e=0;e<S;e++){if(e===q.index){let n=1-Math.exp(-t/.02);E[e]=(q.tx-C[e])*n/t,D[e]=(q.ty-w[e])*n/t,O[e]=0;continue}if(D[e]-=r*t,a){let n=M[e];E[e]+=Math.sin(ce*.63+n)*a*t,D[e]+=Math.cos(ce*.47+n*1.7)*a*t,O[e]+=Math.sin(ce*.41+n*2.3)*a*t*.5}E[e]*=i,D[e]*=i,O[e]*=i;let n=E[e]*E[e]+D[e]*D[e]+O[e]*O[e];if(n>256){let t=c/Math.sqrt(n);E[e]*=t,D[e]*=t,O[e]*=t}}be(o*(n?2.8:2.3),e),n&&N.fill(0,0,S*4),Se(e,t,n,s),Ce();for(let e=0;e<S;e++)C[e]+=E[e]*t,w[e]+=D[e]*t,T[e]+=O[e]*t;if(we(),Te(e),n)for(let e=0;e<S;e++){let t=w[e]-k[e]+p.halfH,n=k[e]*.5;if(t>=n)continue;let r=1-Math.max(t,0)/n;N[e*4+1]-=r,N[e*4+3]+=r}if(q.index>=0){let e=q.index;q.vx+=(E[e]-q.vx)*(1-Math.exp(-t/.05)),q.vy+=(D[e]-q.vy)*(1-Math.exp(-t/.05))}},De=(t,n)=>{let r=e.getBoundingClientRect(),i=(t-r.left)/Math.max(r.width,1)*2-1,a=1-(n-r.top)/Math.max(r.height,1)*2;return[i*p.tan*(p.width/p.height),a*p.tan,-1]},Oe=(e,t)=>{let n=(t-o)/e[2];return[e[0]*n,e[1]*n]},ke=e=>{let t=Math.hypot(e[0],e[1],e[2]),n=e[0]/t,r=e[1]/t,i=e[2]/t,a=-1,s=1/0;for(let e=0;e<S;e++){let t=-C[e],c=-w[e],l=o-T[e],u=t*n+c*r+l*i,d=k[e]*1.15,f=t*t+c*c+l*l-d*d,p=u*u-f;if(p<0)continue;let m=-u-Math.sqrt(p);m>0&&m<s&&(s=m,a=e)}return a},Ae=(e,t)=>{let n=z.current,r=p.halfH*.7;for(let n=0;n<S;n++){let i=C[n]-e,a=w[n]-t,o=T[n],s=Math.hypot(i,a,o);if(s>=r||s<1e-4)continue;let c=(1-s/r)**2*26*(1+.6/(k[n]+.4));E[n]+=i/s*c,D[n]+=a/s*c+c*.25,O[n]+=o/s*c*.5}K.x=e,K.y=t,K.z=Math.max(n.depth,1)+1.5,K.flash=1},je=z.current.dpr,Me=()=>{let n=z.current;je=n.dpr,p.width=Math.max(1,e.clientWidth),p.height=Math.max(1,e.clientHeight),p.ratio=Math.min(n.dpr||window.devicePixelRatio||1,2),t.width=Math.max(1,Math.round(p.width*p.ratio)),t.height=Math.max(1,Math.round(p.height*p.ratio));let r=p.width/p.height,i=Math.tan(a*Math.PI/360);p.tan=r>s?i*s/r:i,p.halfH=p.tan*o,p.halfW=p.halfH*r,p.fit=m(Math.sqrt(p.halfW*p.halfH/(i*i*o*o*s)),.4,1);let c=1/p.tan;h.fill(0),h[0]=c/r,h[5]=c,h[10]=81/-79,h[11]=-1,h[14]=160/-79,S||_e(n,!0),Ne(),$()},Ne=()=>{let e=z.current,a=d[e.material],s=0,c=S+1;for(let e=1;e<c;e++){let t=V[e],n=t===S?G.z:T[t],r=e-1;for(;r>=0&&(V[r]===S?G.z:T[V[r]])>n;)V[r+1]=V[r],r--;V[r+1]=t}for(let t=0;t<c;t++){let n=V[t],r=s*l;if(n===S){if(G.r<.01||!e.followCursor)continue;let t=ie[0]||[1,1,1];H[r]=G.x,H[r+1]=G.y,H[r+2]=G.z,H[r+3]=G.r,H[r+4]=t[0],H[r+5]=t[1],H[r+6]=t[2],H[r+7]=1,H[r+8]=0,H[r+9]=0,H[r+10]=0,H[r+11]=0}else{let e=ie[R[n]%ie.length];H[r]=C[n],H[r+1]=w[n],H[r+2]=T[n],H[r+3]=k[n],H[r+4]=e[0],H[r+5]=e[1],H[r+6]=e[2],H[r+7]=0;let t=N[n*4+3],i=Math.hypot(N[n*4],N[n*4+1],N[n*4+2])||1;H[r+8]=N[n*4]/i,H[r+9]=N[n*4+1]/i,H[r+10]=N[n*4+2]/i,H[r+11]=Math.min(t*.55,1)}s++}if(n.viewport(0,0,t.width,t.height),n.clearColor(0,0,0,0),n.clearDepth(1),n.clear(n.COLOR_BUFFER_BIT|n.DEPTH_BUFFER_BIT),!s)return;n.enable(n.DEPTH_TEST),n.depthFunc(n.LEQUAL),n.enable(n.BLEND),n.blendFunc(n.ONE,n.ONE_MINUS_SRC_ALPHA),n.useProgram(r.program),n.uniformMatrix4fv(i.uProj,!1,h),n.uniform1f(i.uCameraZ,o),n.uniform1f(i.uPixel,2*p.tan/t.height);let u=_(e.lightColor),f=e.lightIntensity*60*(1+K.flash*3);n.uniform3f(i.uLight,u[0]*f,u[1]*f,u[2]*f),n.uniform3f(i.uLightPos,K.x,K.y,K.z-o),n.uniform1f(i.uExposure,e.exposure),n.uniform1f(i.uShadow,e.shadows),n.uniform4f(i.uSurface,a.roughness,a.metalness,a.coat,a.coatRoughness),n.uniform2f(i.uExtra,a.scatter,a.frost),n.bindBuffer(n.ARRAY_BUFFER,b),n.bufferSubData(n.ARRAY_BUFFER,0,H,0,s*l),n.bindVertexArray(v),n.drawArraysInstanced(n.TRIANGLE_STRIP,0,4,s),n.bindVertexArray(null)},Pe=e=>{if(ue=0,!fe||document.hidden)return;let t=z.current;t.dpr!==je&&Me();let n=de?m((e-de)/1e3,0,.05):1/60;de=e,ce+=n,le=Math.max(0,le-n),_e(t,!1);let r=t.followCursor&&W.inside&&q.index<0?t.cursorSize*p.fit:0;G.r+=(r-G.r)*(1-Math.exp(-n/.12));let i=1-Math.exp(-n/.06),a=G.x,o=G.y;G.x+=(G.tx-G.x)*i,G.y+=(G.ty-G.y)*i,G.vx=m((G.x-a)/Math.max(n,.001),-16,c),G.vy=m((G.y-o)/Math.max(n,.001),-16,c);let s=p.halfH*.75,l=t.depth+4,u=W.inside?[G.x,G.y,t.followCursor?G.z:1.5]:K.flash>.05?[K.x,K.y,K.z]:[0,s,l],d=1-Math.exp(-n/.08);if(K.x+=(u[0]-K.x)*d,K.y+=(u[1]-K.y)*d,K.z+=(u[2]-K.z)*d,K.flash*=Math.exp(-n/.3),n>1e-4){let e=Math.min(6,Math.max(1,Math.ceil(n/(1/180)))),r=n/e;for(let n=0;n<e;n++)Ee(t,r,n===e-1)}Ne();let h=0;for(let e=0;e<S;e++){let t=e*3,n=Math.abs(C[e]-P[t])+Math.abs(w[e]-P[t+1])+Math.abs(T[e]-P[t+2]);n>h&&(h=n),P[t]=C[e],P[t+1]=w[e],P[t+2]=T[e]}pe=h/Math.max(n,.001)>.6||W.inside||q.index>=0||K.flash>.01||le>0||G.r>.01||t.drift>0&&!f?0:pe+n,pe<.8&&(ue=requestAnimationFrame(Pe))};function $(){pe=0,!ue&&fe&&!document.hidden&&(de=0,ue=requestAnimationFrame(Pe))}let Fe=t=>{let n=e.getBoundingClientRect(),r=t.clientX-n.left,i=t.clientY-n.top;return r>=0&&i>=0&&r<=n.width&&i<=n.height},Ie=e=>{let t=De(e.clientX,e.clientY),[n,r]=Oe(t,G.z);if(G.tx=n,G.ty=r,q.index>=0){let[e,n]=Oe(t,T[q.index]);q.tx=e-q.ox,q.ty=n-q.oy}return t},Le=e=>{let t=W.inside;W.inside=Fe(e)||q.index>=0,W.inside&&(Ie(e),t||(G.x=G.tx,G.y=G.ty),W.down&&Math.hypot(e.clientX-W.downX,e.clientY-W.downY)>6&&(W.moved=!0)),(W.inside||t)&&$()},Re=e=>e instanceof Element&&e.closest(`a, button, input, textarea, select, label, [role="button"]`),ze=e=>{if(e.button!==0||!Fe(e)||Re(e.target))return;let t=z.current;W.down=!0,W.moved=!1,W.downX=e.clientX,W.downY=e.clientY,W.downAt=performance.now();let n=Ie(e);if(t.grab){let t=ke(n);if(t>=0){let[r,i]=Oe(n,T[t]);q.index=t,q.ox=r-C[t],q.oy=i-w[t],q.tx=C[t],q.ty=w[t],q.vx=0,q.vy=0,e.pointerType===`mouse`&&e.preventDefault()}}$()},Be=e=>{let t=z.current;if(q.index>=0){let e=q.index,t=Math.hypot(q.vx,q.vy),n=t>22?22/t:1;E[e]=q.vx*n,D[e]=q.vy*n,q.index=-1,B[e]=1}else if(e&&W.down&&!W.moved&&performance.now()-W.downAt<400&&t.clickEffect===`burst`&&!f&&Fe(e)){let[t,n]=Oe(De(e.clientX,e.clientY),0);Ae(t,n)}W.down=!1,$()},Ve=e=>Be(e),He=()=>Be(null),Ue=()=>{W.inside=q.index>=0,$()},We=()=>$(),Ge=new ResizeObserver(Me);Ge.observe(e);let Ke=new IntersectionObserver(e=>{fe=e.some(e=>e.isIntersecting),fe&&$()});return Ke.observe(e),window.addEventListener(`pointermove`,Le,{passive:!0}),window.addEventListener(`pointerdown`,ze),window.addEventListener(`pointerup`,Ve,{passive:!0}),window.addEventListener(`pointercancel`,He,{passive:!0}),document.documentElement.addEventListener(`pointerleave`,Ue),document.addEventListener(`visibilitychange`,We),Me(),I.current=$,()=>{cancelAnimationFrame(ue),I.current=null,Ge.disconnect(),Ke.disconnect(),window.removeEventListener(`pointermove`,Le),window.removeEventListener(`pointerdown`,ze),window.removeEventListener(`pointerup`,Ve),window.removeEventListener(`pointercancel`,He),document.documentElement.removeEventListener(`pointerleave`,Ue),document.removeEventListener(`visibilitychange`,We),n.deleteBuffer(y),n.deleteBuffer(b),n.deleteVertexArray(v),n.deleteProgram(r.program),L.current=window.setTimeout(()=>n.getExtension(`WEBGL_lose_context`)?.loseContext(),0)}},[]),(0,r.useEffect)(()=>{I.current?.()}),(0,i.jsx)(`div`,{ref:ee,className:[`relative w-full h-full overflow-hidden`,N].filter(Boolean).join(` `),style:P,children:(0,i.jsx)(`canvas`,{ref:F,className:`block w-full h-full`,"aria-hidden":`true`})})};export{v as default};