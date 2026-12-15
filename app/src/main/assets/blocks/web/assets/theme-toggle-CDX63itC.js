import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{t}from"./moon-CFaItkbH.js";import{t as n}from"./sun-Bq79If-j.js";import{H as r,Pt as i,Ra as a,Va as o,bt as s,wn as c,wt as l}from"./block-preview-LALJAYkm.js";var u=e(o(),1),d=(e,t,n,r,i,a,o,s)=>{let c=document.documentElement,l=[`light`,`dark`];function u(t){(Array.isArray(e)?e:[e]).forEach(e=>{let n=e===`class`,r=n&&a?i.map(e=>a[e]||e):i;n?(c.classList.remove(...r),c.classList.add(a&&a[t]?a[t]:t)):c.setAttribute(e,t)}),d(t)}function d(e){s&&l.includes(e)&&(c.style.colorScheme=e)}function f(){return window.matchMedia(`(prefers-color-scheme: dark)`).matches?`dark`:`light`}if(r)u(r);else try{let e=localStorage.getItem(t)||n;u(o&&e===`system`?f():e)}catch{}},f=u.createContext(void 0),p={setTheme:e=>{},themes:[]},m=()=>u.useContext(f)??p;u.memo(({forcedTheme:e,storageKey:t,attribute:n,enableSystem:r,enableColorScheme:i,defaultTheme:a,value:o,themes:s,nonce:c,scriptProps:l})=>{let f=JSON.stringify([n,t,a,e,s,o,r,i]).slice(1,-1);return u.createElement(`script`,{...l,suppressHydrationWarning:!0,nonce:typeof window>`u`?c:``,dangerouslySetInnerHTML:{__html:`(${d.toString()})(${f})`}})});var h=a(),g={switchToLight:`Switch to light mode`,switchToDark:`Switch to dark mode`},_=`beui-theme-toggle-vt`,v=`cubic-bezier(0.4, 0, 0.2, 1)`,y=`
html[data-beui-vt="rect"]::view-transition-old(root) {
  animation: none;
  mix-blend-mode: normal;
}
html[data-beui-vt="rect"]::view-transition-new(root) {
  mix-blend-mode: normal;
  animation: beui-rect-reveal 400ms ease-out;
}
html[data-beui-vt="circle"]::view-transition-old(root),
html[data-beui-vt="circle-blur"]::view-transition-old(root) {
  animation: none;
  mix-blend-mode: normal;
}
html[data-beui-vt="circle"]::view-transition-new(root) {
  mix-blend-mode: normal;
  animation: beui-circle-reveal 700ms ${v};
}
html[data-beui-vt="circle-blur"]::view-transition-new(root) {
  mix-blend-mode: normal;
  animation: beui-circle-blur-reveal 700ms ${v};
}
html[data-beui-vt="blinds"]::view-transition-old(root) {
  animation: none;
  mix-blend-mode: normal;
}
/* Slats: a masked band widens inside every 72px tile, so the new theme opens
   across the page like a shutter. The band edge has to be a registered custom
   property - mask-image itself is not animatable, but it re-resolves every
   frame the property ticks. mask-size fixes the tile at 72px rather than
   letting a repeating gradient's last stop define it, which is what keeps the
   20px soft edge from dragging the tile wider than the slat and leaving a
   feathered gap that never closes; it also means both ends land clean, fully
   transparent at -20px and fully opaque at 72px. Falling back to no mask
   (unregistered property, so the var is invalid) reveals the page in one
   step. */
@property --beui-vt-slat {
  syntax: "<length>";
  inherits: false;
  initial-value: 72px;
}
html[data-beui-vt="blinds"]::view-transition-new(root) {
  mix-blend-mode: normal;
  mask-image: linear-gradient(
    90deg,
    #000 0 var(--beui-vt-slat),
    transparent calc(var(--beui-vt-slat) + 20px)
  );
  mask-size: 72px 100%;
  mask-repeat: repeat;
  animation: beui-blinds-reveal 700ms ${i};
}
@keyframes beui-rect-reveal {
  from { clip-path: var(--beui-vt-from, inset(100% 0 0 0)); }
  to   { clip-path: inset(0 0 0 0); }
}
@keyframes beui-circle-reveal {
  from { clip-path: circle(0% at var(--beui-vt-origin, 50% 100%)); }
  to   { clip-path: circle(150% at var(--beui-vt-origin, 50% 100%)); }
}
@keyframes beui-circle-blur-reveal {
  from { clip-path: circle(0% at var(--beui-vt-origin, 50% 100%)); filter: blur(8px); }
  to   { clip-path: circle(150% at var(--beui-vt-origin, 50% 100%)); filter: blur(0px); }
}
@keyframes beui-blinds-reveal {
  from { --beui-vt-slat: -20px; }
  to   { --beui-vt-slat: 72px; }
}
`,b={"top-left":`inset(0 100% 100% 0)`,"top-right":`inset(0 0 100% 100%)`,"bottom-left":`inset(100% 100% 0 0)`,"bottom-right":`inset(100% 0 0 100%)`,center:`inset(50% 50% 50% 50%)`,"bottom-up":`inset(100% 0 0 0)`},x={"top-left":`0% 0%`,"top-right":`100% 0%`,"bottom-left":`0% 100%`,"bottom-right":`100% 100%`,center:`50% 50%`,"bottom-up":`50% 100%`};function S({variant:e=`rectangle`,start:t=`bottom-up`}={}){let{setTheme:n,resolvedTheme:r}=m(),i=c()??!1,[a,o]=(0,u.useState)(!1);(0,u.useEffect)(()=>o(!0),[]),(0,u.useEffect)(()=>{if(document.getElementById(_))return;let e=document.createElement(`style`);e.id=_,e.textContent=y,document.head.appendChild(e)},[]);let s=a&&r===`dark`;return{isDark:s,mounted:a,toggle:()=>{let r=s?`light`:`dark`;if(i||!(`startViewTransition`in document)){n(r);return}let a=document.documentElement;e===`rectangle`?(a.style.setProperty(`--beui-vt-from`,b[t]),a.dataset.beuiVt=`rect`):e===`blinds`?a.dataset.beuiVt=`blinds`:(a.style.setProperty(`--beui-vt-origin`,x[t]),a.dataset.beuiVt=e),document.startViewTransition(()=>n(r)).finished.finally(()=>{delete a.dataset.beuiVt})}}}function C({variant:e=`rectangle`,start:i=`bottom-up`,className:a,iconClassName:o,labels:c,...u}){let d=l(`themeToggle`,g,c),{isDark:f,mounted:p,toggle:m}=S({variant:e,start:i});return(0,h.jsx)(`button`,{type:`button`,"aria-label":d(p&&f?`switchToLight`:`switchToDark`),onClick:m,className:s(`flex items-center justify-center`,a),...u,children:p?(0,h.jsx)(r,{value:f?`dark`:`light`,animation:`blur`,className:o,children:f?(0,h.jsx)(n,{className:o}):(0,h.jsx)(t,{className:o})}):(0,h.jsx)(`span`,{className:o,"aria-hidden":`true`})})}export{C as ThemeToggle};