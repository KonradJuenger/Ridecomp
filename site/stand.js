/* the end of the road: a full grandstand. Drawn only while it is on screen, about 30 times a second */
{const V=$('fz-fan'),x=V.getContext('2d'),still=matchMedia('(prefers-reduced-motion:reduce)').matches,INK='#120d0a',mk=(w,h)=>{const c=document.createElement('canvas');c.width=Math.ceil(w);c.height=Math.ceil(h);return c};
 let W=0,H=0,D=1,k=1,back,front,crowd=[],flags=[],on=false,last=0,seed=7;const rnd=()=>(seed=(seed*16807)%2147483647)/2147483647,pick=a=>a[Math.floor(rnd()*a.length)];
 const SHIRT=['#fc6a1e','#fc6a1e','#fff','#fff','#ffd21f','#e3241b','#1b6fb8','#8fd2ff','#f2c7a5','#3a4a63','#2f8f6b'],SKIN=['#c98d5f','#a86c43','#8a5735','#dba77c'],HAIR=['#1b1411','#1b1411','#2c1d15','#fc6a1e','#fff','#e3241b'];
 /* a person is drawn once sitting and once with the arms up */
 const person=()=>{const s=pick(SHIRT),f=pick(SKIN),h=pick(HAIR),veil=rnd()<.24?pick(['#f4e9df','#e8a48c','#2d5f8a','#1b1411','#ffd21f','#b9c7d3']):0;return[0,1].map(up=>{const c=mk(20*k*D,26*k*D),g=c.getContext('2d');g.scale(k*D,k*D);g.lineCap='round';
   if(up){g.strokeStyle=s;g.lineWidth=2.7;g.beginPath();g.moveTo(6,16);g.lineTo(3.6,8.5);g.moveTo(14,16);g.lineTo(16.4,8.5);g.stroke();g.strokeStyle=f;g.lineWidth=2.4;g.beginPath();g.moveTo(3.6,8);g.lineTo(3.2,4.6);g.moveTo(16.4,8);g.lineTo(16.8,4.6);g.stroke()}
   g.fillStyle=s;g.beginPath();g.roundRect(4.2,13.6,11.6,14,4.4);g.fill();g.fillStyle='#0002';g.fillRect(4.2,20,11.6,6);
   if(veil){g.fillStyle=veil;g.beginPath();g.arc(10,9.4,4.9,0,7);g.fill();g.beginPath();g.roundRect(5.6,10,8.8,6.6,3);g.fill();g.fillStyle=f;g.beginPath();g.ellipse(10,9.6,2.9,3.4,0,0,7);g.fill()}
   else{g.fillStyle=f;g.fillRect(8.7,11,2.6,4);g.beginPath();g.arc(10,9.3,3.9,0,7);g.fill();g.fillStyle=h;g.beginPath();g.arc(10,8.7,4.2,Math.PI*1.02,Math.PI*1.98);g.fill()}return c})};
 const chk=(g,X,Y,w,h,n)=>{const q=h/n;g.save();g.beginPath();g.rect(X,Y,w,h);g.clip();g.fillStyle='#fff';g.fillRect(X,Y,w,h);g.fillStyle=INK;for(let i=0;i*q<w;i++)for(let j=0;j<n;j++)if((i+j)%2)g.fillRect(X+i*q,Y+j*q,q+.3,q+.3);g.restore()};
 const cloth=t=>{const c=mk(40*k*D,25*k*D),g=c.getContext('2d');g.scale(k*D,k*D);if(t===0)chk(g,0,0,40,25,5);else if(t===1){g.fillStyle='#e3241b';g.fillRect(0,0,40,12.5);g.fillStyle='#fff';g.fillRect(0,12.5,40,12.5)}else{g.fillStyle='#fc6a1e';g.fillRect(0,0,40,25);g.fillStyle=INK;g.font='700 8.6px Archivo,sans-serif';g.textAlign='center';g.textBaseline='middle';g.fillText('RideComp',20,13)}return c};
 function build(){W=V.clientWidth;H=V.clientHeight;D=Math.min(devicePixelRatio||1,W<700?2:1.5);k=H/300;V.width=Math.round(W*D);V.height=Math.round(H*D);seed=7;crowd=[];flags=[];const w=W/k,h=300,layer=()=>{const c=mk(W*D,H*D),g=c.getContext('2d');g.scale(D*k,D*k);return[c,g]};const cast=[...Array(40)].map(person);let b,f;[back,b]=layer();[front,f]=layer();
  /* hills behind, with a volcano */
  const hill=(col,base,amp,p,peak)=>{b.fillStyle=col;b.beginPath();b.moveTo(0,h);for(let X=0;X<=w+6;X+=6){let y=base-amp*(.5+.5*Math.sin(X/170+p))-amp*.35*Math.sin(X/61+p*2)-amp*.1*Math.sin(X/17+p);if(peak){const q=(X-w*peak)/(w<700?125:230),d=Math.abs(q);y-=122*Math.exp(-d*1.5)*(d<.07?.95+q*.5:1)}b.lineTo(X,y)}b.lineTo(w,h);b.fill()};
  hill('#2899ee',150,22,1.1,w<700?.66:.72);hill('#208bdd',122,24,3.4);
  const tree=(X,s)=>{b.fillStyle='#125c96';b.fillRect(X-1.6,250-34*s,3.2,40*s);for(const[a,c,r]of[[0,-52,17],[-11,-40,13],[11,-41,13],[0,-34,15]]){b.beginPath();b.arc(X+a*s,250+c*s,r*s,0,7);b.fill()}};
  /* stands with gaps for trees and light masts */
  const gap=w<700?0:120,n=Math.max(1,Math.round((w+gap)/(690+gap))),sw=n===1&&w<700?w+60:(w+120-gap*(n-1))/n;
  for(let X=8;X<w;X+=23+rnd()*18)tree(X,.8+rnd()*.55);
  for(let s=0;s<n;s++){const L=(w<700?-30:-60)+s*(sw+gap),R=L+sw,ROW=6,T=132;
   if(s){const m=L-gap/2;b.fillStyle=INK;b.fillRect(m-3,70,6,190);b.fillRect(m-27,46,54,30);b.fillStyle='#fff';for(let i=0;i<4;i++)for(let j=0;j<2;j++){b.beginPath();b.arc(m-19.5+i*13,54+j*13,4.6,0,7);b.fill()}}
   b.fillStyle='#1d1512';b.beginPath();b.moveTo(L+16,T-14);b.lineTo(R-16,T-14);b.lineTo(R,252);b.lineTo(L,252);b.fill();
   for(let r=0;r<ROW;r++){const y=T+8+r*17.5,i0=L+20-r*2.6,i1=R-20+r*2.6;b.fillStyle=r%2?'#2a1f1a':'#33261f';b.fillRect(i0-8,y+8,i1-i0+16,17.5);
    for(let X=i0+(r%2?7:0);X<i1;X+=14.2){const a=(X-L)%176;if((a<13&&L+a>0)||rnd()<.05)continue;crowd.push({x:X-10+rnd()*2.4,y:y-9+rnd()*1.6,p:pick(cast),q:rnd()*6.3,r})}}
   for(let X=L+176;X<R-30;X+=176){b.fillStyle='#d9d0ca';for(let r=0;r<ROW*2;r++)b.fillRect(X+1,T+17+r*8.75,11,2.2)}
   /* roof, posts and flags stand in front of the people */
   const g=f.createLinearGradient(0,T-16,0,T+44);g.addColorStop(0,'#120d0acc');g.addColorStop(1,'#120d0a00');f.fillStyle=g;f.fillRect(L+10,T-16,sw-20,60);
   for(let X=L+88;X<R-20;X+=176){f.fillStyle=INK;f.fillRect(X-2.2,T-20,4.4,126)}
   f.fillStyle=INK;f.beginPath();f.moveTo(L-6,T-30);f.lineTo(R+6,T-30);f.lineTo(R-6,T-10);f.lineTo(L+6,T-10);f.fill();f.fillStyle='#fff';f.fillRect(L-3,T-30,sw+6,4);f.fillStyle='#fc6a1e';f.fillRect(L-1,T-26,sw+2,3);
   let t=s;for(let X=L+(w<700?58:44);X<R-40;X+=w<700?96:118){f.fillStyle=INK;f.fillRect(X-1.3,T-74,2.6,46);flags.push({x:X+1,y:T-73,t:t++%3,q:rnd()*6})}}
  /* boards, kerb and tarmac along the front */
  f.fillStyle='#fff';f.fillRect(0,246,w,30);let X=-20,i=0;f.textAlign='center';f.textBaseline='middle';while(X<w){const z=i%3===2?60:132;if(i%3===2)chk(f,X,246,z,30,4);else{f.fillStyle=i%3?'#fc6a1e':'#fff';f.fillRect(X,246,z,30);f.fillStyle=INK;f.font='700 19px Archivo,sans-serif';f.fillText('RideComp',X+z/2,262)}X+=z;i++}
  f.fillStyle=INK;f.fillRect(0,244,w,2.5);f.fillRect(0,276,w,30);f.fillStyle='#fff';f.fillRect(0,279,w,7);f.fillStyle='#e3241b';for(let X=0;X<w;X+=28)f.fillRect(X,279,14,7);
  flags.forEach(q=>q.c=cloth(q.t))}
 function draw(T){x.setTransform(1,0,0,1,0,0);x.clearRect(0,0,V.width,V.height);x.drawImage(back,0,0);const u=k*D,span=W/k+500,at=(T*330)%(span*1.5)-250;
  for(const p of crowd){const d=(p.x-at)/62,j=still?0:Math.exp(-d*d),y=p.y-j*9-(still?0:Math.max(0,Math.sin(T*3.1+p.q))*.9);x.drawImage(p.p[j>.3||still&&p.q<1?1:0],Math.round(p.x*u),Math.round(y*u))}
  if(!still)for(let i=0;i<3;i++){const p=crowd[Math.floor((Math.sin(Math.floor(T*2.3+i*.37)*91.7+i*13)*.5+.5)*crowd.length)],a=1-(T*2.3+i*.37)%1*3;if(p&&a>0){x.globalAlpha=a;x.fillStyle='#fff';const X=(p.x+14)*u,Y=(p.y+14)*u,r=7*u*a;x.beginPath();x.moveTo(X-r,Y);x.lineTo(X,Y-r*.22);x.lineTo(X+r,Y);x.lineTo(X,Y+r*.22);x.moveTo(X,Y-r);x.lineTo(X+r*.22,Y);x.lineTo(X,Y+r);x.lineTo(X-r*.22,Y);x.fill();x.globalAlpha=1}}
  x.drawImage(front,0,0);const N=22;for(const q of flags){const cw=q.c.width/N;for(let i=0;i<N;i++){const s=i/N,y=Math.sin(s*5.2-T*5.4+q.q)*s*4.4,sh=Math.cos(s*5.2-T*5.4+q.q)*s;x.drawImage(q.c,i*cw,0,cw,q.c.height,q.x*u+i*cw*.96,(q.y+y+s*2)*u,cw*.96+1,q.c.height);if(sh>0){x.fillStyle=`rgba(18,13,10,${(sh*.2).toFixed(3)})`;x.fillRect(q.x*u+i*cw*.96,(q.y+y+s*2)*u,cw*.96+.5,q.c.height)}}}}
 const tick=t=>{if(!on)return;requestAnimationFrame(tick);if(t-last<30)return;last=t;draw(t/1000)};
 const ready=()=>{build();draw(1.2)};let made=false;
 new IntersectionObserver(l=>{const v=l[l.length-1].isIntersecting;if(v&&!made){made=true;(document.fonts?document.fonts.load('700 19px Archivo'):Promise.resolve()).then(ready,ready).then(()=>{if(on&&!still)requestAnimationFrame(tick)})}else if(v&&!on&&!still)requestAnimationFrame(tick);on=v},{rootMargin:'160px'}).observe(V);
 addEventListener('resize',()=>{if(made&&V.clientWidth!==W)ready()})}
