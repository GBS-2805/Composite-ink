import{a as e}from"./rolldown-runtime-DoHqwKmD.js";import{Ra as t,Va as n,vn as r}from"./block-preview-LALJAYkm.js";var i=e(n(),1),a=t(),o=[{label:`home`,href:`#`,ariaLabel:`Home`,rotation:-8,hoverStyles:{bgColor:`#3b82f6`,textColor:`#ffffff`}},{label:`about`,href:`#`,ariaLabel:`About`,rotation:8,hoverStyles:{bgColor:`#10b981`,textColor:`#ffffff`}},{label:`projects`,href:`#`,ariaLabel:`Documentation`,rotation:8,hoverStyles:{bgColor:`#f59e0b`,textColor:`#ffffff`}},{label:`blog`,href:`#`,ariaLabel:`Blog`,rotation:8,hoverStyles:{bgColor:`#ef4444`,textColor:`#ffffff`}},{label:`contact`,href:`#`,ariaLabel:`Contact`,rotation:-8,hoverStyles:{bgColor:`#8b5cf6`,textColor:`#ffffff`}}];function s({logo:e,onMenuClick:t,className:n,style:s,menuAriaLabel:c=`Toggle menu`,menuBg:l=`#fff`,menuContentColor:u=`#111`,useFixedPosition:d=!1,items:f,animationEase:p=`back.out(1.5)`,animationDuration:m=.5,staggerDelay:h=.12}){let[g,_]=(0,i.useState)(!1),[v,y]=(0,i.useState)(!1),b=(0,i.useRef)(null),x=(0,i.useRef)([]),S=(0,i.useRef)([]),C=f?.length?f:o,w=[`bubble-menu`,d?`fixed`:`absolute`,`left-0 right-0 top-8`,`flex items-center justify-between`,`gap-4 px-8`,`pointer-events-none`,`z-[1001]`,n].filter(Boolean).join(` `);return(0,i.useEffect)(()=>{let e=b.current,t=x.current.filter(Boolean),n=S.current.filter(Boolean);e&&t.length&&(g?(r.set(e,{display:`flex`}),r.killTweensOf([...t,...n]),r.set(t,{scale:0,transformOrigin:`50% 50%`}),r.set(n,{y:24,autoAlpha:0}),t.forEach((e,t)=>{let i=t*h+r.utils.random(-.05,.05),a=r.timeline({delay:i});a.to(e,{scale:1,duration:m,ease:p}),n[t]&&a.to(n[t],{y:0,autoAlpha:1,duration:m,ease:`power3.out`},`-=`+m*.9)})):v&&(r.killTweensOf([...t,...n]),r.to(n,{y:24,autoAlpha:0,duration:.2,ease:`power3.in`}),r.to(t,{scale:0,duration:.2,ease:`power3.in`,onComplete:()=>{r.set(e,{display:`none`}),y(!1)}})))},[g,v,p,m,h]),(0,i.useEffect)(()=>{let e=()=>{if(g){let e=x.current.filter(Boolean),t=window.innerWidth>=900;e.forEach((e,n)=>{let i=C[n];if(e&&i){let n=t?i.rotation??0:0;r.set(e,{rotation:n})}})}};return window.addEventListener(`resize`,e),()=>window.removeEventListener(`resize`,e)},[g,C]),(0,a.jsxs)(a.Fragment,{children:[(0,a.jsx)(`style`,{children:`
        .bubble-menu .menu-line {
          transition: transform 0.3s ease, opacity 0.3s ease;
          transform-origin: center;
        }
        .bubble-menu-items .pill-list .pill-col:nth-child(4):nth-last-child(2) {
          margin-left: calc(100% / 6);
        }
        .bubble-menu-items .pill-list .pill-col:nth-child(4):last-child {
          margin-left: calc(100% / 3);
        }
        @media (min-width: 900px) {
          .bubble-menu-items .pill-link {
            transform: rotate(var(--item-rot));
          }
          .bubble-menu-items .pill-link:hover {
            transform: rotate(var(--item-rot)) scale(1.06);
            background: var(--hover-bg) !important;
            color: var(--hover-color) !important;
          }
          .bubble-menu-items .pill-link:active {
            transform: rotate(var(--item-rot)) scale(.94);
          }
        }
        @media (max-width: 899px) {
          .bubble-menu-items {
            padding-top: 120px;
            align-items: flex-start;
          }
          .bubble-menu-items .pill-list {
            row-gap: 16px;
          }
          .bubble-menu-items .pill-list .pill-col {
            flex: 0 0 100% !important;
            margin-left: 0 !important;
            overflow: visible;
          }
          .bubble-menu-items .pill-link {
            font-size: clamp(1.2rem, 3vw, 4rem);
            padding: clamp(1rem, 2vw, 2rem) 0;
            min-height: 80px !important;
          }
          .bubble-menu-items .pill-link:hover {
            transform: scale(1.06);
            background: var(--hover-bg);
            color: var(--hover-color);
          }
          .bubble-menu-items .pill-link:active {
            transform: scale(.94);
          }
        }
      `}),(0,a.jsxs)(`nav`,{className:w,style:s,"aria-label":`Main navigation`,children:[(0,a.jsx)(`div`,{className:`bubble logo-bubble inline-flex items-center justify-center rounded-full bg-white shadow-[0_4px_16px_rgba(0,0,0,0.12)] pointer-events-auto h-12 md:h-14 px-4 md:px-8 gap-2 will-change-transform`,"aria-label":`Logo`,style:{background:l,minHeight:`48px`,borderRadius:`9999px`},children:(0,a.jsx)(`span`,{className:`logo-content inline-flex items-center justify-center w-[120px] h-full`,style:{"--logo-max-height":`60%`,"--logo-max-width":`100%`},children:typeof e==`string`?(0,a.jsx)(`img`,{src:e,alt:`Logo`,className:`bubble-logo max-h-[60%] max-w-full object-contain block`}):e})}),(0,a.jsxs)(`button`,{type:`button`,className:[`bubble toggle-bubble menu-btn`,g?`open`:``,`inline-flex flex-col items-center justify-center`,`rounded-full`,`bg-white`,`shadow-[0_4px_16px_rgba(0,0,0,0.12)]`,`pointer-events-auto`,`w-12 h-12 md:w-14 md:h-14`,`border-0 cursor-pointer p-0`,`will-change-transform`].join(` `),onClick:()=>{let e=!g;e&&y(!0),_(e),t?.(e)},"aria-label":c,"aria-pressed":g,style:{background:l},children:[(0,a.jsx)(`span`,{className:`menu-line block mx-auto rounded-[2px]`,style:{width:26,height:2,background:u,transform:g?`translateY(4px) rotate(45deg)`:`none`}}),(0,a.jsx)(`span`,{className:`menu-line short block mx-auto rounded-[2px]`,style:{marginTop:`6px`,width:26,height:2,background:u,transform:g?`translateY(-4px) rotate(-45deg)`:`none`}})]})]}),v&&(0,a.jsx)(`div`,{ref:b,className:[`bubble-menu-items`,d?`fixed`:`absolute`,`inset-0`,`flex items-center justify-center`,`pointer-events-none`,`z-[1000]`].join(` `),"aria-hidden":!g,children:(0,a.jsx)(`ul`,{className:`pill-list list-none m-0 px-6 w-full max-w-[1600px] mx-auto flex flex-wrap gap-x-0 gap-y-1 pointer-events-auto`,role:`menu`,"aria-label":`Menu links`,children:C.map((e,t)=>(0,a.jsx)(`li`,{role:`none`,className:`pill-col flex justify-center items-stretch [flex:0_0_calc(100%/3)] box-border`,children:(0,a.jsx)(`a`,{role:`menuitem`,href:e.href,"aria-label":e.ariaLabel||e.label,className:`pill-link w-full rounded-[999px] no-underline bg-white text-inherit shadow-[0_4px_14px_rgba(0,0,0,0.10)] flex items-center justify-center relative transition-[background,color] duration-300 ease-in-out box-border whitespace-nowrap overflow-hidden`,style:{"--item-rot":`${e.rotation??0}deg`,"--pill-bg":l,"--pill-color":u,"--hover-bg":e.hoverStyles?.bgColor||`#f3f4f6`,"--hover-color":e.hoverStyles?.textColor||u,background:`var(--pill-bg)`,color:`var(--pill-color)`,minHeight:`var(--pill-min-h, 160px)`,padding:`clamp(1.5rem, 3vw, 8rem) 0`,fontSize:`clamp(1.5rem, 4vw, 4rem)`,fontWeight:400,lineHeight:0,willChange:`transform`,height:10},ref:e=>{e&&(x.current[t]=e)},children:(0,a.jsx)(`span`,{className:`pill-label inline-block`,style:{willChange:`transform, opacity`,height:`1.2em`,lineHeight:1.2},ref:e=>{e&&(S.current[t]=e)},children:e.label})})},t))})})]})}export{s as default};