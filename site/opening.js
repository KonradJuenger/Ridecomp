/* opening: a rider sets off, climbs and rolls down again; the big number follows the slope.
   Finished pictures of our own 3D bike and rider, moved by the page. The road counts in widths of the bike picture (1.8 m), the rider in metres from the rear axle */
{const box=$('ride'),bike=$('bk'),gr=$('gr'),c=gr.getContext('2d'),fx=$('fx'),e=fx.getContext('2d'),sharp=[...bike.querySelectorAll('.sh')],blur=[...bike.querySelectorAll('.bl')],reel=[...box.querySelectorAll('.o-reel i')],num=box.querySelector('.o-big'),gd=$('gd');
  const RX=.2222,FX=.7722,TAU=2*Math.PI,hill=u=>.084*Math.sin(TAU*u/7.6)+.022*Math.sin(TAU*u/3.3+.6),START=20.98;
  let W=1,X0=0,GW=1,GH=1,base=1,D=1,L0=0,FH=1,u=START,v=0,wa=0,ca=2.2,push=0,tk=1,seen=true,T=0,lean=-.1,tuck=0,hard=0,slope=0;
  const size=()=>{W=bike.offsetWidth;GW=box.clientWidth;const p=bike.offsetParent;X0=bike.offsetLeft+p.offsetLeft;base=parseFloat(getComputedStyle(box).getPropertyValue('--b'))*p.offsetWidth;GH=Math.ceil(base+W*.13);D=Math.min(devicePixelRatio||1,1.75);gr.style.height=GH+'px';gr.width=Math.round(GW*D);gr.height=Math.round(GH*D);
    L0=Math.min(X0,W*.75);FH=W*1.22;fx.style.cssText=`left:${X0-L0}px;bottom:${base-W*.17}px;width:${L0+W*1.12}px;height:${FH}px`;fx.width=Math.round(L0+W*1.12);fx.height=Math.round(FH)};
  /* the rider: every part is a picture turned around its joint. [width, height, joint x, joint y, angle as drawn] */
  const RIG={"torso":[0.618,0.54,0.137,0.425,0],"head":[0.337,0.329,0.065,0.298,0],"upper":[0.206,0.387,0.07,0.066,-1.25],"fore":[0.377,0.228,0.036,0.044,-0.36],"thigh":[0.568,0.3,0.097,0.097,-0.35],"shin":[0.251,0.489,0.1905,0.0398,-1.9],"foot":[0.278,0.147,0.102,0.019,-0.2],"pedal":[0.067,0.018,0.034,0.007,0]},part={};
  for(const q of bike.querySelectorAll('[data-p]')){const[w,h,x,y,a]=RIG[q.dataset.p];q.style.cssText=`width:${w/18*1000}%;transform-origin:${x/w*100}% ${y/h*100}%`;part[q.id||q.dataset.p]={q,x,y,a}}
  const set=(n,p,a)=>{const t=part[n],k=W/1.8;t.q.style.transform=`translate(${((p[0]+.4-t.x)*k).toFixed(2)}px,${((1.12-p[1]-t.y)*k).toFixed(2)}px) rotate(${(t.a-a).toFixed(4)}rad)`};
  const go=(p,a,l)=>[p[0]+l*Math.cos(a),p[1]+l*Math.sin(a)],dir=(a,b)=>Math.atan2(b[1]-a[1],b[0]-a[0]);
  const bend=(a,b,l,m,s)=>{const d=Math.min(Math.hypot(b[0]-a[0],b[1]-a[1]),l+m-1e-4);return go(a,dir(a,b)+s*Math.acos((l*l+d*d-m*m)/(2*l*d)),l)};
  const B=[.404,.27],REACH=[.948,.968];
  function leg(H,c,n){const th=.26+.17*Math.sin(c),P=[B[0]-.172*Math.sin(c),B[1]-.172*Math.cos(c)],A=[P[0]+Math.sin(th)*.106-Math.cos(th)*.105,P[1]+Math.cos(th)*.106+Math.sin(th)*.105],K=bend(H,A,.437,.428,1);set('thigh'+n,H,dir(H,K));set('shin'+n,K,dir(K,A));set('foot'+n,A,-th);set('pedal'+n,P,0)}
  function rider(){
    const beat=Math.sin(ca*2+.6),H=[.222+.004*hard*Math.sin(ca),1.062+(.002+.007*hard)*beat],l=lean+(.006+.022*hard)*beat,co=Math.cos(l),si=Math.sin(l),S=[H[0]+.392*co-.302*si,H[1]+.392*si+.302*co],E=bend(S,REACH,.292,.268,-1);
    leg(H,ca,1);leg(H,ca+Math.PI,2);set('torso',H,l);set('head',S,l*.35-.03-.05*hard-.02*hard*beat+.05*tuck);set('upper',S,dir(S,E));set('fore',E,dir(E,REACH));
    ck.style.transform=arm.style.transform=`rotate(${(ca%TAU).toFixed(4)}rad)`;return S}
  const ck=$('ck'),arm=$('arm');
  /* the counter turns like the one on an old bike computer: a new reading every second, then a quick roll */
  const digit=(q,p,blank)=>{q.style.transform=`translateY(${(-p*100/11).toFixed(3)}%)`;q.style.opacity=blank?0:1};
  const at0=[0,0,0],to=[0,0,0];let read=1,ten=false;const count=dt=>{read+=dt;if(read>=1){read=0;const n=Math.round(v*10);to[0]=Math.floor(n/100)%10;to[1]=Math.floor(n/10)%10;to[2]=n%10;ten=n>=100}
    for(let i=0;i<3;i++){let d=(to[i]-at0[i]+15)%10-5;at0[i]=Math.abs(d)<.03?to[i]:(at0[i]+d*(1-Math.exp(-dt*21))+10)%10;digit(reel[i],at0[i],!i&&!ten)}};
  /* dust from the tyres, sweat on the climb */
  const puff=document.createElement('canvas');puff.width=puff.height=64;{const p=puff.getContext('2d'),g=p.createRadialGradient(32,32,0,32,32,32);g.addColorStop(0,'#fff3e2ff');g.addColorStop(.45,'#ffedd68c');g.addColorStop(1,'#ffedd600');p.fillStyle=g;p.fillRect(0,0,64,64)}
  const bits=[];let due=0,wet=0,dirty=false;
  function effects(dt,S,tilt,lift){
    const k=W/1.8,ox=L0+.497*W,oy=FH-W*.17,cs=Math.cos(tilt),sn=Math.sin(tilt),xy=(x,y)=>{const a=(x+.4)*k-.497*W,b=y*k;return[ox+a*cs-b*sn,oy-lift*W-(a*sn+b*cs)]},go=v/27.4*.62*W;
    due+=dt*Math.max(0,v-6)*(.55+1.6*Math.max(0,v-30)/20+1.1*hard);while(due>1){due--;if(bits.length<90){const f=Math.random()<.25,[x,y]=xy(f?.96:-.03,.012);bits.push({x,y,vx:-go*(.35+Math.random()*.4),vy:-W*(.03+Math.random()*.1),r:W*(.012+Math.random()*.012),g:W*(.05+Math.random()*.06),a:.62,l:0,t:.6+Math.random()*.7})}}
    wet+=dt*hard*7;while(wet>1){wet--;const[x,y]=xy(S[0]+.19+Math.random()*.05,S[1]+.07+Math.random()*.03);bits.push({x,y,vx:-W*(.12+Math.random()*.14),vy:-W*.05,r:W*.0042,g:0,a:.95,l:0,t:.75,w:1})}
    if(!bits.length){if(dirty){e.clearRect(0,0,fx.width,FH+1);dirty=false}return}dirty=true;e.clearRect(0,0,fx.width,FH+1);
    for(let i=bits.length;i--;){const b=bits[i];b.l+=dt;if(b.l>b.t){bits.splice(i,1);continue}b.x+=b.vx*dt;b.y+=b.vy*dt;b.vx*=1-dt*(b.w?.4:1.3);b.vy+=(b.w?W*.62:W*.05)*dt;const q=b.l/b.t;e.globalAlpha=b.a*(b.w?1-q*q:(1-q)*(1-q));if(b.w){e.fillStyle='#fff';e.beginPath();e.ellipse(b.x,b.y,b.r*1.6,b.r,Math.atan2(b.vy,b.vx),0,7);e.fill()}else{const r=b.r+b.g*Math.sqrt(q);e.drawImage(puff,b.x-r,b.y-r,r*2,r*2)}}
    e.globalAlpha=1}
  /* the wind blows over the whole first screen, behind the words. Close to the ground it is lifted over the rider's back and helmet */
  const air=$('air'),w=air.getContext('2d'),hero=box.parentNode;let AW=1,AH=1,AX=0,AY=0,AD=1,gusts=[],windy=false,calm=[];
  const gust=(g,x)=>{const n=Math.random();g.n=n;g.y=Math.random();g.l=W*(.55+n*.95)*(.75+Math.random()*.5);g.x=x;g.p=Math.random()*6.3;return g};
  function sizeAir(){AW=hero.clientWidth;AH=hero.clientHeight;AD=AW<861?.7:1; /* soft lines need few pixels */air.width=Math.round(AW*AD);air.height=Math.round(AH*AD);AX=box.offsetLeft+X0+.4*W/1.8;AY=box.offsetTop+box.offsetHeight-base;{const o=hero.getBoundingClientRect();/* fainter where small words stand */calm=[...hero.querySelectorAll('nav,.lead,.facts')].map(q=>{const r=q.getBoundingClientRect();return[r.top-o.top-10,r.bottom-o.top+10,r.right-o.left]})}const n=Math.round(Math.max(16,Math.min(34,AW*AH/28000)));gusts=[...Array(n)].map(()=>gust({},Math.random()*AW*1.3-AW*.15))}
  function wind(dt,S,lift){
    const f=Math.max(0,Math.min(1,(v-7)/27));if(!f){if(windy){w.clearRect(0,0,air.width,air.height);windy=false}return}windy=true;w.setTransform(AD,0,0,AD,0,0);w.clearRect(0,0,AW,AH);w.fillStyle='#fff';
    const k=W/1.8,g=AY-lift*W,hx=AX+(S[0]+.1)*k,top=(S[1]+.36)*k,N=18,flow=x=>{const q=(x-hx)/k;return top*Math.exp(-(q>0?q*q/.2:q*q/.95))};
    for(const b of gusts){b.x-=v/27.4*W*(1.25+b.n*1.75)*dt;if(b.x+b.l<0)gust(b,AW+Math.random()*AW*.35);
      const y0=b.y*(g-6),h0=g-y0,m=Math.exp(-h0/(top*.62)),r=(.7+b.n*2.1)*(.75+f*.5)*Math.max(1,W/420),up=[],down=[];let al=(.16+b.n*.5)*(.3+.7*f);
      for(let i=0;i<=N;i++){const t=i/N,x=b.x+t*b.l,y=y0-flow(x)*m+Math.sin(x/W*3.1+b.p+T*.7)*W*.012,o=r*Math.pow(Math.sin(Math.PI*Math.pow(t,.7)),.8);up.push(x,y-o);down.push(x,y+o)}
      {const my=(up[N+1]+down[N+1])/2,mx=b.x+b.l/2;for(const[a,z,r]of calm)if(my>a&&my<z)al*=1-.72*Math.max(0,Math.min(1,(r+AW*.15-mx)/(AW*.3)))}
      w.globalAlpha=al;w.beginPath();w.moveTo(up[0],up[1]);for(let i=2;i<up.length;i+=2)w.lineTo(up[i],up[i+1]);for(let i=down.length-2;i>=0;i-=2)w.lineTo(down[i],down[i+1]);w.fill()}
    w.globalAlpha=1}
  function show(dt){
    const a=hill(u+RX),b=hill(u+FX),tilt=Math.atan2(b-a,FX-RX),lift=(a+b)/2,shake=Math.max(0,v-36)*.00011*W;
    bike.style.transform=`translate(${(shake*Math.sin(T*47)).toFixed(2)}px,${(-lift*W+shake*Math.sin(T*61)).toFixed(2)}px) rotate(${(-tilt).toFixed(5)}rad)`;
    const near=Math.min(1,v/9),far=Math.max(.34,Math.min(1,1.25-v/24));for(const q of sharp){q.style.transform=`rotate(${(wa%TAU).toFixed(4)}rad)`;q.style.opacity=far}for(const q of blur)q.style.opacity=near;
    const S=rider();if(!still){effects(dt,S,tilt,lift);wind(dt,S,lift)}num.style.transform=`skewX(${(-Math.max(-2,Math.min(9,(v-24)*.5))).toFixed(2)}deg)`;
    c.setTransform(D,0,0,D,0,0);c.clearRect(0,0,GW,GH);const y=x=>GH-base-hill(u+(x-X0)/W)*W,path=o=>{c.beginPath();for(let x=-12;x<=GW+12;x+=12)c.lineTo(x,y(x)+o)};
    path(0);c.lineTo(GW+12,GH+2);c.lineTo(-12,GH+2);c.closePath();c.fillStyle='#120d0a';c.fill();
    path(W*.05);c.lineWidth=Math.max(3,W*.0085);c.strokeStyle='#fff';c.setLineDash([W*.16,W*.14]);c.lineDashOffset=(u*W)%(W*.3);c.stroke();c.setLineDash([]);
    if(tk>=.5){tk=0;const p=Math.round((hill(u+FX+.12)-hill(u+RX+.12))/(FX-RX)*100),id=document.documentElement.lang!=='en';gd.textContent=Math.abs(p)<3?(id?'Datar':'Flat'):p>0?`${id?'Tanjakan':'Climb'} ${p}%`:`${id?'Turunan':'Descent'} ${-p}%`}
  }
  function step(dt){
    T+=dt;const s=slope=(hill(u+FX)-hill(u+RX))/(FX-RX),goal=Math.max(9.5,27.4-s*(s>0?135:215)),near=(x,y,r)=>x+(y-x)*(1-Math.exp(-dt*r));v=near(v,goal,v<20&&s<.05?1.1:.9);
    hard=near(hard,Math.max(0,Math.min(1,(s-.045)/.05)),2);tuck=near(tuck,Math.max(0,Math.min(1,(v-30)/9)),2.2);lean=-.1+.045*hard-.13*tuck;
    /* rolling down: stop pedalling with the cranks level */
    const roll=s<-.03&&v>25;push=near(push,roll?0:s>.05?6.4:9,roll?3:2.4);if(roll&&push<3){const q=Math.ceil((ca-Math.PI/2)/Math.PI-.02)*Math.PI+Math.PI/2;ca=near(ca,q,2.6)}else ca+=Math.min(push,1.5+v*.42)*dt;
    u+=v/27.4*.8*dt;wa+=v*.36*dt;tk+=dt;count(dt);show(dt)}
  size();sizeAir();if(still)v=27.4;count(still?9:0);show(0);
  Promise.all([...bike.querySelectorAll('img')].map(i=>i.decode().catch(()=>0))).then(()=>{box.classList.add('ok');if(still)return;
    new IntersectionObserver(q=>seen=q.at(-1).isIntersecting).observe(box);let l=0,wait=.35;
    requestAnimationFrame(function f(n){requestAnimationFrame(f);const dt=Math.min(.05,(n-l)/1000);l=n;if(!seen||document.hidden)return;if(wait>0){wait-=dt;return}step(dt)})});
  addEventListener('resize',()=>{const a=GW;size();if(a!==GW||AH!==hero.clientHeight)sizeAir();show(0)});onLang.push(()=>{tk=1;show(0)})}
const wide=matchMedia('(min-width:861px)'),drift=all('[data-drift]');
function onScroll(){const h=document.querySelector('.hero .cta').getBoundingClientRect(),g=$('unduh').getBoundingClientRect();$('bar').classList.toggle('on',h.bottom<0);$('bar').classList.toggle('end',g.top<=innerHeight*.75);
  if(!still)for(const f of drift)f.style.transform=wide.matches?`translateY(${((f.parentNode.getBoundingClientRect().top+300-innerHeight/2)/innerHeight*+f.dataset.drift*2).toFixed(1)}px)`:''}
addEventListener('scroll',onScroll,{passive:true});onScroll();

/* the 3D bike further down starts at the first scroll or touch, or when the page has been open for a while */
let GX;{let on=false;const go=()=>{if(on)return;on=true;start3d()};for(const e of['scroll','pointerdown','wheel','touchstart','keydown'])addEventListener(e,go,{once:true,passive:true});addEventListener('load',()=>setTimeout(()=>self.requestIdleCallback?requestIdleCallback(go,{timeout:2000}):go(),7000))}
