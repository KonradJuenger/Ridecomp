/* light and colour of the scenes */
const cl=GX?GX.hex:0,TAU=Math.PI*2;
const DAY=GX&&{sun:[.42,.42,-.55],sc:[1,.86,.66],hi:[.95,.74,.56],lo:[.36,.17,.09],fog:cl('#ffb473'),fk:1/250,sky:['#ffdca8','#ffa455','#fc6a1e'].map(cl),ramp:['#a93203','#e4520d','#ff8d49','#ffc893'].map(cl),sunc:[.5,.34,.16],land:['#dd4f08','#ff8a3a'].map(cl),road:cl('#6f2709'),line:cl('#ffe9cf'),mats:GX.mats({10:['#7d2b08',0],11:['#d24a08',0],4:['#fff2e4',.3]})};
const DUSK=GX&&{sun:[.3,.5,.6],sc:[.5,.34,.24],hi:[.44,.27,.2],lo:[.15,.07,.05],fog:cl('#5b1e08'),fk:1/170,sky:['#ff7a2c','#8a2c0a','#1a0f0a'].map(cl),ramp:['#0f0805','#1e0e07','#3a1508','#8f330a'].map(cl),sunc:[.35,.12,.02],land:['#1c0e08','#2a140a'].map(cl),road:cl('#1b1310'),line:cl('#b59a86'),dusk:1,glow:1,mats:GX.mats({10:['#140a06',0],11:['#1d0e07',0],4:['#e9d9cb',.3]})};
const STUDIO=GX&&{sun:[.55,.75,.4],sc:[.72,.68,.64],hi:[.78,.75,.74],lo:[.26,.23,.21],mats:GX.mats({1:['#2a2422',.15],2:['#262120',.9]})};
/* sharp first; a scene that this device cannot keep smooth gets fewer pixels, and gets them back when it recovers */
Q=1;let sum=0,cnt=0,rest=500;const pace=(ms,a)=>{if(ms>1000||!a){rest=500;sum=cnt=0;return}if(rest>0){rest-=ms;return}sum+=ms;cnt++;if(sum<750)return;const m=sum/cnt,q=a.q,phone=innerWidth<861;if(m>(a.half?26:21)){if(phone&&!a.half){if(++a.late>1||m>34)a.half=1}else{if(!a.cut)a.m=m;if(a.cut===3&&m>a.m*.9){a.q=1;a.cut=9}else if(a.cut<9&&q>.45){a.q=Math.max(.45,q*(m>45?.7:.86));a.cut++}}}else{a.late=0;if(m<17.6&&q<1&&a.ups<2){a.q=Math.min(1,q/.86);a.ups++;a.cut=0}}sum=cnt=0;rest=q===a.q?0:170};
const MIST=GX&&cl('#ffe6c4');
const cap=(w,h)=>Q*Math.min(devicePixelRatio||1,innerWidth<861?2.25:2,Math.sqrt((innerWidth<861?2e6:7.4e6)/(w*h)));
const fit=(cv,D)=>{const w=cv.clientWidth,h=cv.clientHeight,W=Math.round(w*D),H=Math.round(h*D);if(cv.width!==W||cv.height!==H){cv.width=W;cv.height=H}const c=cv.getContext('2d');c.setTransform(1,0,0,1,0,0);return c};
const orbit=(tg,yaw,el,d)=>[tg[0]+d*Math.cos(el)*Math.sin(yaw),tg[1]+d*Math.sin(el),-tg[2]+d*Math.cos(el)*Math.cos(yaw)];
/* a small bike on its own, for the chart and the map */
function sprite(c,D,x,y,px,o){const w=px*1.7,h=px*1.5,d=9,f=px/1.68*d,cam=GX.camera(w,h,{eye:orbit([0,.45,.5],o.yaw,o.el,d),yaw:-o.yaw,pitch:-o.el,f,px:w/2,py:h/2,near:1}),p=cam.to([0,0,.495],o.M),X=Math.round((x-p[0])*D),Y=Math.round((y-p[1])*D);
  const sun=[.5,.8,.4];if(o.shade){GX.begin(w,h,D);GX.light({...STUDIO,sun,sc:[0,0,0],hi:[0,0,0],lo:[0,0,0],mats:o.dark},cam);const s=GX.Sc(1,.004,1);s[4]=-.45;s[6]=.2;GX.bike(GX.mul(o.M,s),o.a);c.globalAlpha=o.shade;GX.copy(c,X,Y)}
  GX.begin(w,h,D);GX.light({...STUDIO,mats:o.mats||STUDIO.mats},cam);GX.bike(o.M,o.a,{screen:1});c.globalAlpha=o.al||1;GX.copy(c,X,Y);c.globalAlpha=1}
const BLACK=GX&&GX.mats(Object.fromEntries([...Array(19).keys()].map(i=>[i,['#120d0a',0]]))),PALE=GX&&GX.mats(Object.fromEntries([...Array(19).keys()].map(i=>[i,[i===1||i===2?'#d9edff':'#ffffff',.6]])));

/* the ride screen of the app, drawn once for the phone on the 3D bike */
function appScreen(){if(!GX||!M)return;const w=480,h=1024,cv=document.createElement('canvas');Object.defineProperties(cv,{clientWidth:{value:w},clientHeight:{value:h}});
  const s=2350,p=at(s),d=draw(cv,{x:p[0],y:p[1],h:heading('scr',s,150,0),t:.5,k:.95},DK,[w*.5,h*.5]);if(!d)return;d.seg(s-900,s,'#2fa8ff',11);d.seg(s,s+2600,'#fc6a1e',11);d.dot(s,15,'#fff','#000');
  const c=d.c,box=(x,y,a,b,r,f)=>{c.fillStyle=f;c.beginPath();c.roundRect(x,y,a,b,r);c.fill()},txt=(t,x,y,size,f,al='left',wt=700)=>{c.font=`${wt} ${size}px Roboto,system-ui,sans-serif`;c.textAlign=al;c.fillStyle=f;c.fillText(t,x,y)};
  c.fillStyle='#000';c.fillRect(0,0,w,64);txt('07:12',34,44,25,'#fff');box(w-112,17,80,36,18,'#ff4d4d');txt('REC',w-72,43,20,'#fff','center');
  box(16,76,w-32,124,24,'#fff');c.strokeStyle='#000';c.lineWidth=10;c.lineCap=c.lineJoin='round';c.beginPath();c.moveTo(58,170);c.lineTo(58,128);c.quadraticCurveTo(58,112,76,112);c.lineTo(108,112);c.moveTo(92,94);c.lineTo(110,112);c.lineTo(92,130);c.stroke();txt('120 m',142,136,46,'#000','left',800);txt(en()?'Turn right':'Belok kanan',142,176,27,'#000','left',600);
  c.fillStyle='#262628';c.fillRect(0,h-330,w,190);for(const [x,a,u,v] of[[0,en()?'TO GO':'SISA JARAK','km',nf(8.6,1)],[w/2,en()?'SPEED':'KECEPATAN','km/h',nf(27.4,1)]]){txt(a,x+20,h-292,20,'#c3c3c3');txt(u,x+w/2-18,h-292,20,'#c3c3c3','right');txt(v,x+w/4,h-190,86,'#fff','center',800)}
  c.fillStyle='#000';c.fillRect(0,h-140,w,140);box(18,h-124,292,92,24,'#fc6a1e');txt('PAUSE',164,h-68,28,'#000','center',800);box(326,h-124,136,92,24,'#262627');txt('LAP',394,h-68,28,'#fff','center',800);
  const o=document.createElement('canvas');o.width=512;o.height=1024;const q=o.getContext('2d');q.beginPath();q.roundRect(0,0,512,1024,[62,62,62,62]);q.clip();q.drawImage(cv,0,0,512,1024);GX.setScreen(o)}

/* the bike, part by part: the camera follows the scroll */
const tour=$('tour'),mt=$('mt'),sm=u=>{u=Math.max(0,Math.min(1,u));return u*u*(3-2*u)};
const KF=GX&&[{g:[0,.5,.5],y:1.2,e:.12,s:1.95},{g:GX.add(GX.PH.c,[0,-.035,0]),y:.3,e:.74,s:.46},{g:[.05,.27,.43],y:1.38,e:.1,s:.62,p:[.05,.27,.404]},{g:[.05,.31,.08],y:1.0,e:.2,s:.8,p:[.05,.38,0]},{g:[0,.51,.55],y:1.95,e:.1,s:.72},{g:[0,.52,.5],y:2.42,e:.1,s:1.95,p:[0,.827,.967]}];
const m2x=(a,b,k)=>a.map((x,i)=>x+(b[i]-x)*k);const says=all('li>div',tour);let tp=0,level=1,slosh=0,beam=1;function tourDraw(t){
  const r=tour.getBoundingClientRect(),W=mt.clientWidth,H=mt.clientHeight,small=innerWidth<861,n=KF.length-1,step=(tour.offsetHeight-H)/n,q=Math.max(0,Math.min(n,-r.top/step));tp=still?q:tp+(q-tp)*.22;
  const i=Math.min(n-1,tp|0),u=sm((tp-i-.12)/.76),a=KF[i],b=KF[i+1],mx=(x,y)=>x+(y-x)*u,g=[0,1,2].map(k=>mx(a.g[k],b.g[k])),yaw=mx(a.y,b.y)+Math.sin(t*.45)*.06,el=mx(a.e,b.e),s=Math.exp(mx(Math.log(a.s),Math.log(b.s))),dk=sm((tp-4.3)/.4);
  const f=small?W*1.9:W*.95,area=small?W*.98:Math.min(W*.6,H*1.15),d=s*f/area,cam=GX.camera(W,H,{eye:orbit(g,yaw,el,d),yaw:-yaw,pitch:-el,f,px:small?W*.5:W*.68,py:small?Math.max(120,(H-375)*.54):H*.5,near:.05});
  const D=cap(W,H),m=(x,y)=>x.map((k,j)=>k+(y[j]-k)*dk),wh=tp*7+t*1.3,I=GX.T(0,0,0);{const A=[236,230,224],B=[240,104,34],Z=[18,13,10],k=dk*2,q=k<1?m2x(A,B,k):m2x(B,Z,k-1);tour.style.backgroundColor=`rgb(${q.map(Math.round)})`;tour.classList.toggle('night',dk>.62)}
  GX.begin(W,H,D,1);if(s>1.1){const q=GX.Sc(1,.002,1);q[4]=-.5;q[6]=.25;GX.floor({...STUDIO,sc:[0,0,0],hi:[0,0,0],lo:[0,0,0],mats:BLACK},cam,q,wh)}
  const sun=m([.55,.75,.4],[-.5,.55,-.6]);GX.shadow(sun,I,wh);GX.wipe();if(s>1.1)GX.paste(.2*(1-dk)+.5*dk);GX.light({...STUDIO,sun,sc:m(STUDIO.sc,[1.05,.74,.54]),hi:m(STUDIO.hi,[.72,.56,.5]),lo:m(STUDIO.lo,[.22,.16,.14]),glow:dk*beam,wat:[.462+.143*level,slosh*Math.sin(t*8.5),-.585]},cam);GX.bike(I,wh,{screen:1});
  const lk=dk*beam;if(lk>.01){const h=cam.to([0,.827,.97]),k=cam.to([0,.30,3.4]);GX.glow(h[0],h[1],(small?.6:1)*192,lk,Math.atan2(k[1]-h[1],k[0]-h[0]),k[2]>0?W*.9:0)}
  says.forEach((x,j)=>{const e=q-j;x.style.opacity=(1-sm((Math.abs(e)-.3)/.18)).toFixed(2);x.style.pointerEvents=Math.abs(e)<.4?'auto':'none';x.style.transform=`translateY(${(e*(step-H*(small?.12:.4))).toFixed(1)}px)`});
  const near=Math.round(tp),kf=KF[near],vis=kf.p&&near<5?1-Math.min(1,Math.abs(tp-near)*3.2):0;if(vis>0){const z=cam.to(kf.p);GX.mark(z[0],z[1],17+5*Math.sin(t*3.2),vis)}
  if(small)GX.fade(385,80);else GX.fade(Math.max(innerWidth*.045,18,innerWidth*.5-680)+445,innerWidth*.17,1);GX.show(mt)
}

/* the two reminders, in fast forward: twenty minutes of riding, and the last hour before sunset. A tap takes over */
const drink=$('drink'),dusk=$('dusk'),lamp=$('lamp');let water=1,left=1200,span=1200,due=0,sunAt=0,mine=false,seenD=false;
const mid=el=>{const b=el.getBoundingClientRect();return Math.abs(b.top+b.height/2-innerHeight/2)<innerHeight*.45};
const setDue=v=>{due=v;drink.classList.toggle('due',v>0)};
const sip=()=>{water=water<.35?1:water-.24;slosh=.32;left=span=1200;setDue(0);if(still)level=water};
const setLamp=v=>lamp.setAttribute('aria-checked',v);
$('sip').onclick=()=>{sip();clockD();if(still&&GX)tourDraw(0)};$('sno').onclick=()=>{left=span=300;setDue(0);clockD()};lamp.onclick=()=>{mine=true;setLamp(lamp.getAttribute('aria-checked')!=='true');if(still){beam=+(lamp.getAttribute('aria-checked')==='true');if(GX)tourDraw(0)}};
function clockD(){const m=Math.max(0,Math.ceil(left));$('dn').textContent=Math.floor(m/60)+':'+String(m%60).padStart(2,'0')}
const sunX=u=>22+u*330,sunY=u=>62-54*(1-Math.pow(u,1.7));$('sa').setAttribute('d','M'+Array.from({length:41},(_,i)=>sunX(i/40).toFixed(1)+' '+sunY(i/40).toFixed(1)).join('L'));
function clockL(u){const m=1000+Math.round(u*78),x=sunX(u),y=sunY(u);$('lc').textContent=Math.floor(m/60)+(en()?':':'.')+String(m%60).padStart(2,'0');for(const c of[$('s0'),$('s1')]){c.setAttribute('cx',x.toFixed(1));c.setAttribute('cy',y.toFixed(1))}dusk.classList.toggle('due',m>=1048);return m>=1048}
function remindD(t,dt){level+=(water-level)*Math.min(1,dt*3.2);slosh*=Math.exp(-dt*1.5);if(!mid(drink))return;if(due){due+=dt;if(due>4.5)sip()}else{left-=dt*span/5;if(left<=0){left=0;setDue(.001)}}clockD()}
function remindL(t,dt){const on=mid(dusk);if(!on){if(sunAt>=1||!seenD){sunAt=0;mine=false}seenD=false}else{seenD=true;sunAt=Math.min(1,sunAt+dt/6)}const d=clockL(sunAt);if(!mine)setLamp(d);beam+=((lamp.getAttribute('aria-checked')==='true'?1:0)-beam)*Math.min(1,dt*9)}
clockL(still?48/78:0);onLang.push(()=>clockL(still?48/78:sunAt));

/* climb chart: plays by itself until someone takes hold of it */
const prof=$('prof'),cs=$('cs');const cb=$('cb');let held=false,cspin=0,cu0=0,HD=170,pw=0,ph=0,bars=[],cu=0;
const col=g=>g<1?'#b9b1ab':g<3?'#ffd9a8':g<6?'#ffb338':g<8?'#ff8a1f':'#f04e00';
function profBuild(){if(!M)return;pw=prof.clientWidth;ph=prof.clientHeight;HD=innerWidth<861?128:205;const n=M.z.length-1,w=pw/n,gap=w>7?2:.8;prof.setAttribute('viewBox',`0 0 ${pw} ${ph}`);
  prof.innerHTML=M.z.slice(0,n).map((z,i)=>{const e=(z+M.z[i+1])/2,h=52+(e-575)/307*(ph-HD);return `<rect x="${(i*w).toFixed(2)}" y="${(ph-h).toFixed(1)}" width="${(w-gap).toFixed(2)}" height="${(h-30).toFixed(1)}"/>`}).join('')+[2,4,6,8,10].map(k=>`<text class="km" x="${(k*1000/M.len*pw).toFixed(1)}" y="${ph-9}" text-anchor="middle">${k} km</text>`).join('');
  bars=all('rect',prof);bars.forEach((b,i)=>b._c=col((M.z[i+1]-M.z[i])/(M.len/n)*100));cu=-1;climbAt(cs.value/1000)}
function climbAt(u){if(!M||!bars.length)return;const n=bars.length,i=Math.min(n-1,u*n|0),s=u*M.len,h=ele(s),x=u*pw,y=ph-52-(h.e-575)/307*(ph-HD);
  if(i!==cu){bars.forEach((b,j)=>{b.setAttribute('fill',b._c);b.setAttribute('opacity',j<=i?1:.3)});cu=i;$('cg').textContent=(h.g<-.05?'−':'')+nf(Math.abs(h.g),1)+'%';let up=0;for(let j=0;j<i;j++)up+=Math.max(0,M.z[j+1]-M.z[j]);$('cu').textContent=nf(Math.round(up))+' m'}
  $('cd').textContent=nf(s/1000,1)+' km';$('ce').textContent=nf(Math.round(h.e))+' m';
  if(!GX?.ready(still))return;const w=innerWidth<861?.055:.03,Y=q=>ph-52-(ele(Math.max(0,Math.min(.9999,q))*M.len).e-575)/307*(ph-HD),sm3=q=>(Y(q-.012)+Y(q)+Y(q+.012))/3,a=Math.atan2(sm3(u-w)-sm3(u+w),2*w*pw),size=innerWidth<861?118:186,X=Math.max(size*.5,Math.min(pw-size*.5,x));cspin+=Math.abs(u-cu0)<.2?Math.abs(u-cu0)*pw/size*5.2:0;cu0=u;
  const D=Math.min(2,devicePixelRatio||1),yb=sm3(u),c=fit(cb,D);cs.style.setProperty('--x',X.toFixed(1)+'px');cs.style.setProperty('--y',yb.toFixed(1)+'px');c.clearRect(0,0,cb.width,cb.height);sprite(c,D,X,yb+OV-1,size,{yaw:1.36,el:.07,M:GX.RX(a),a:cspin,mats:LITE})}
const OV=60,LITE=GX&&GX.mats({1:['#6a5c55',.4],2:['#7a6b63',1],3:['#ffffff',2]});
cs.addEventListener('input',()=>{held=true;cu=-1;climbAt(cs.value/1000)});

/* ghost: two riders on the same road, seen from above */
function ghostDraw(t,dt){
  const G=150+46*Math.sin(t*.55),s=1500+t*22,small=innerWidth<861,p=M?at(s-G/2):[0,0];
  const cm={x:p[0],y:p[1],h:(M?heading('g',s-G/2,220,dt):0)-(small?.5:1.05),t:.86,k:small?1.5:2.5},d=draw(m2,cm,BL,[m2.clientWidth*(small?.5:.47),m2.clientHeight*(small?.56:.56)]);
  if(!d)return;d.seg(s-1500,s+1500,'#fff',9);d.seg(s-G,s,'#120d0a',9);
  const tag=(q,a,ink)=>{if(!q)return;const c=d.c;c.font='700 '+(small?15:18)+'px Roboto,system-ui,sans-serif';const w=c.measureText(a).width+24,h=small?30:36,x=Math.min(d.W-w-8,q[0]+24),y=q[1]-h/2;c.beginPath();c.roundRect(x,y,w,h,9);c.fillStyle=ink?'#120d0a':'#fff';c.fill();c.fillStyle=ink?'#fff':'#120d0a';c.textBaseline='middle';c.fillText(a,x+12,y+h/2+1)};
  const D=m2.width/m2.clientWidth,put=(q,s,al,mats,sz)=>{if(!q||!GX)return;const a=at(s-9),b=at(s+9),h=Math.atan2(b[0]-a[0],b[1]-a[1])-cm.h;d.c.setTransform(1,0,0,1,0,0);sprite(d.c,D,q[0],q[1],sz,{yaw:0,el:Math.PI/2-.86,M:GX.RY(-h),a:s/2.2,mats,al,shade:al<1?0:.3,dark:BLACK});d.c.setTransform(D,0,0,D,0,0)};
  const z=small?132:230,g=d.dot(s-G,small?5:7,'#fff','#2fa8ff');put(g,s-G,.85,PALE,z);const y=d.dot(s,small?5:7,'#120d0a','#fff');put(y,s,1,null,z*.98);const lift=q=>q&&[q[0]+(small?26:52),q[1]-(small?30:56)];tag(lift(g),'Ghost',false);tag(lift(y),en()?'You':'Kamu',true);
  $('gap').textContent='−'+ms(G/4.5)}

/* download: the same road at dusk, the bike waiting beside it */
const m3=$('m3');function endDraw(t){const small=innerWidth<861,W=m3.clientWidth,H=m3.clientHeight;
  if(!GX){const d=draw(m3,{x:0,y:2150,h:0,t:.35,k:.2},{bg:'#120d0a',w:['#5b1e08','#35150a','#26100a','#26100a']},[W*.7,H*.5]);if(d)d.seg(0,M.len-1,'#fc6a1e',11);return}
  const yaw=(small?.62:.72)+Math.sin(t*.16)*.16,el=.13,f=small?W*1.35:W*.7,d=small?3.7:3.5,tg=[0,.62,.45],cam=GX.camera(W,H,{eye:orbit(tg,yaw,el,d),yaw:-yaw,pitch:-el,f,px:small?W*.54:W*.71,py:small?H-W*.56:H*.62}),D=cap(W,H);
  const B=GX.RZ(.05);GX.begin(W,H,D,1);GX.shadow([.6,.5,.62],B,.6);GX.wipe();GX.light({...DUSK,fk:0,sun:[.6,.5,.62],sc:[.9,.62,.44],hi:[.62,.42,.32],lo:[.2,.11,.08]},cam);GX.bike(B,.6,{screen:1});GX.road(cam,DUSK,64,{az:small?46:58,zoom:small?.7:1,sun:[22,1],t,dens:.62,from:34});GX.show(m3)}

/* only what is on screen runs */
const acts=[];const io=new IntersectionObserver(es=>es.forEach(e=>{acts.find(a=>a.el===e.target).on=e.isIntersecting}),{rootMargin:'-1px'});
const act=(el,f,big)=>{acts.push({el,f,on:false,t:0,w:0,q:1,ups:0,cut:0,half:0,late:0,big});io.observe(el)};let last=0,odd=0,lr=0,turn=0;
function loop(n){requestAnimationFrame(loop);if(GX&&!GX.ready()){lr=last=n;return}const big=acts.filter(a=>a.on&&a.big);pace(n-lr,big.length===1&&big[0]);lr=n;odd^=1;if(innerWidth<861&&(big[0]?.half?odd:n-last<9.5))return;const dt=Math.min(.06,(n-last)/1000);last=n;if(document.hidden||GX?.lost())return;turn++;for(const a of acts)if(a.on){a.w+=dt;if(a.big&&big.length>1&&big[turn%big.length]!==a)continue;Q=a.q;a.t+=a.w;a.f(a.t,a.w);a.w=0}}
let w0=0;function size(){if(innerWidth===w0&&M===size.m)return;w0=innerWidth;size.m=M;profBuild();if(still&&M){GX?.ready(1);ghostDraw(4,0);endDraw(20);climbAt(.42);if(GX)tourDraw(0)}}
addEventListener('resize',size);onLang.push(()=>{appScreen();cu=-1;climbAt(cs.value/1000);if(still&&M)ghostDraw(4,0)});
if(!still){act(m2,ghostDraw,1);act(m3,endDraw,1);if(GX)act(tour,tourDraw,1);act(drink,remindD);act(dusk,remindL);act(prof,t=>{if(held)return;const u=(t%22)/22;cs.value=u*1000;climbAt(u)});requestAnimationFrame(loop)}
appScreen();size();
document.fonts?.ready.then(()=>{if(GX){GX.letters();appScreen();if(still)size.m=0,size()}});
if(GX){const i=$('pano'),go=p=>{GX.setPano(p);if(still)size.m=0,size()};fetch(i.src).then(r=>r.blob()).then(b=>createImageBitmap(b,{premultiplyAlpha:'none'})).then(go,()=>i.decode().then(()=>go(i)));if(still)addEventListener('scroll',()=>tourDraw(0),{passive:true})}else document.body.classList.add('nogl');

