/* roadmap: puts the phases in rows that fit the screen, and opens a phase under its own row */
{const R=$('fz'),C=[...R.querySelectorAll('li')],P=document.createElement('div');let n=0,sel=C.findIndex(c=>c.querySelector('.fz-b'));P.id='fz-p';P.setAttribute('aria-live','polite');
 const seen=self.IntersectionObserver&&!matchMedia('(prefers-reduced-motion:reduce)').matches&&new IntersectionObserver(l=>l.forEach(x=>{if(x.isIntersecting){x.target.classList.remove('wt');seen.unobserve(x.target)}}),{rootMargin:'0px 0px -14% 0px'});
 const open=i=>{sel=i;C.forEach((c,k)=>c.firstElementChild.setAttribute('aria-expanded',k===i));if(i<0){P.remove();return}
  const r=C[i].closest('.fz-r'),c=C[i].getBoundingClientRect(),o=r.getBoundingClientRect(),x=c.left+c.width/2-o.left;P.replaceChildren(...C[i].lastElementChild.cloneNode(true).childNodes);r.append(P);
  const k=parseFloat(getComputedStyle(R).getPropertyValue('--k')),wide=n>4,m=wide?Math.max(k,Math.min(o.width-k-P.offsetWidth,x-90)):r.classList.contains('bk')&&r.nextSibling?k:0;P.style.setProperty('--m',m+'px');P.style.setProperty('--x',Math.max(26,Math.min(P.offsetWidth-26,x-m))+'px')};
 const rows=()=>{const m=innerWidth<621?4:innerWidth<1001?5:innerWidth<1280?8:9;if(m!==n){n=m;R.style.setProperty('--n',n);R.replaceChildren();
   for(let i=0;i<C.length;i+=n){const r=document.createElement('div'),l=document.createElement('ol'),part=C.slice(i,i+n);r.className='fz-r js'+(i/n%2?' bk':'')+(seen?' wt':'');l.append(...part);part.forEach((c,k)=>c.style.setProperty('--i',k));r.append(l);
    if(C[i+n]){const u=document.createElement('span');u.className='fz-u'+(C[i+n].classList.contains('fz-to')?' nx':'');r.prepend(u)}if(C.slice(i+n,i+2*n).some(c=>c.querySelector('.fz-b')))r.classList.add('up');if(C.slice(i+n,i+2*n).some(c=>c.classList.contains('fz-end')))r.classList.add('ed');R.append(r);if(seen)seen.observe(r)}}
  open(sel)};
 C.forEach((c,i)=>{const b=c.firstElementChild,x=C[i+1];b.setAttribute('aria-controls','fz-p');if(!x||x.classList.contains('fz-to'))c.classList.add('nx');b.onclick=()=>{const y=b.getBoundingClientRect().top;open(sel===i?-1:i);scrollBy({top:b.getBoundingClientRect().top-y,behavior:'instant'})}});
 R.style.overflowAnchor='none';rows();addEventListener('resize',rows)}
