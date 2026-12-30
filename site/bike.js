/* 3D: a road bike built from real measurements (metres), the road it rides on, and the real view of Mount Merapi.
   One WebGL canvas draws for every section; the finished picture is handed over whole, or copied where a browser cannot. */
const GX=(()=>{
const el=(w,h)=>Object.assign(document.createElement('canvas'),{width:w,height:h}),own=!/Android/.test(navigator.userAgent),opt={antialias:!own,depth:!own,stencil:!own,alpha:true};
let cv,gl,hand=false;try{if(self.OffscreenCanvas?.prototype.transferToImageBitmap&&el(1,1).getContext('bitmaprenderer')){cv=new OffscreenCanvas(300,150);gl=cv.getContext('webgl2',opt);hand=!!gl}}catch{}
if(!gl){cv=el(300,150);gl=cv.getContext('webgl2',opt)}if(!gl)return null;
const add=(a,b,k=1)=>[a[0]+b[0]*k,a[1]+b[1]*k,a[2]+b[2]*k],sub=(a,b)=>add(a,b,-1),dot=(a,b)=>a[0]*b[0]+a[1]*b[1]+a[2]*b[2],crs=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]],nrm=a=>{const l=Math.hypot(...a)||1;return[a[0]/l,a[1]/l,a[2]/l]},mix3=(a,b,t)=>[a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t];
/* model: x right, y up, z forward; written out with z turned round for the GL camera */
const V=[],I=[],PT={};let nv=0;
const vx=(p,n,m,u=0,v=0)=>{V.push(p[0],p[1],-p[2],n[0],n[1],-n[2],m,u,v);return nv++};
const part=(k,f)=>{const s=I.length;f();PT[k]=[s*4,I.length-s]};
const val=(r,t)=>typeof r==='function'?r(t):r;
/* how fine the shapes are: phones get fewer triangles */
const HQ=innerWidth<861?1.25:2.2,CQ=2;
const curve=(P,n=6)=>{n*=CQ;const o=[];for(let i=0;i<P.length-1;i++){const a=P[Math.max(0,i-1)],b=P[i],c=P[i+1],d=P[Math.min(P.length-1,i+2)];for(let j=0;j<n;j++){const t=j/n,t2=t*t,t3=t2*t;o.push([0,1,2].map(k=>.5*(2*b[k]+(c[k]-a[k])*t+(2*a[k]-5*b[k]+4*c[k]-d[k])*t2+(3*b[k]-a[k]-3*c[k]+d[k])*t3)))}}o.push(P.at(-1));return o};
function tube(P,ra,rb,seg,m,o={}){
  if(seg>5)seg=Math.round(seg*HQ);const n=P.length,rows=[],rad=P.map((_,i)=>[val(ra,i/(n-1)),val(rb,i/(n-1))]);let S=o.side||[1,0,0],len=0;
  for(let i=0;i<n;i++){const a=P[o.loop?(i+n-1)%n:Math.max(0,i-1)],b=P[o.loop?(i+1)%n:Math.min(n-1,i+1)],T=nrm(sub(b,a));S=nrm(add(S,T,-dot(S,T)));const N=crs(T,S),t=i/(n-1),[A,B]=rad[i],w=Math.hypot(...sub(b,a)),lo=rad[Math.max(0,i-1)],hi=rad[Math.min(n-1,i+1)],sl=o.loop?[0,0]:[0,1].map(k=>Math.max(-2.5,Math.min(2.5,(hi[k]-lo[k])/w)));if(i)len+=Math.hypot(...sub(P[i],P[i-1]));
    const r=[];for(let j=0;j<=seg;j++){const f=j/seg,th=(o.a0??0)+f*((o.a1??Math.PI*2)-(o.a0??0)),c=Math.cos(th),s=Math.sin(th);r.push(vx(add(add(P[i],S,c*A),N,s*B),nrm(add(nrm(add(add([0,0,0],S,c/A),N,s/B)),T,-(sl[0]*c*c+sl[1]*s*s))),m,o.uv?(o.flip?1-t:t):len,o.flip?f:1-f))}rows.push(r);
    if(!o.loop&&!o.uv&&(i===0||i===n-1)){const q=i?T:add([0,0,0],T,-1),c=vx(P[i],q,m,len),e=[];for(let j=0;j<=seg;j++){const th=j/seg*Math.PI*2;e.push(vx(add(add(P[i],S,Math.cos(th)*A),N,Math.sin(th)*B),q,m,len))}for(let j=0;j<seg;j++)I.push(c,e[j],e[j+1])}}
  if(o.loop)rows.push(rows[0]);for(let i=0;i<rows.length-1;i++)for(let j=0;j<seg;j++){const a=rows[i][j],b=rows[i][j+1],c=rows[i+1][j],d=rows[i+1][j+1];I.push(a,b,c,b,d,c)}}
const ring=(R,n,x=0)=>Array.from({length:n},(_,i)=>{const a=i/n*Math.PI*2;return[x,R*Math.cos(a),R*Math.sin(a)]});
function disc(ro,ri,x0,x1,n,m){const o=[];for(let i=0;i<=n;i++){const a=i/n*Math.PI*2,c=Math.cos(a),s=Math.sin(a),R=val(ro,i);o.push([vx([x1,R*c,R*s],[1,0,0],m),vx([x1,ri*c,ri*s],[1,0,0],m),vx([x0,R*c,R*s],[-1,0,0],m),vx([x0,ri*c,ri*s],[-1,0,0],m),vx([x1,R*c,R*s],[0,c,s],m),vx([x0,R*c,R*s],[0,c,s],m)])}for(let i=0;i<n;i++){const a=o[i],b=o[i+1];I.push(a[0],a[1],b[0],a[1],b[1],b[0],a[2],a[3],b[2],a[3],b[3],b[2],a[4],a[5],b[4],a[5],b[5],b[4])}}
/* a rounded slab: outline in its own plane (X,Y), thickness along N */
function slab(C,X,Y,N,w,h,r,t,mf,ms){const pl=[],b=Math.min(t*.3,r*.5,.0024),K=8,BV=[0,1,2,3].map(j=>j*Math.PI/6);for(let q=0;q<4;q++)for(let i=0;i<=K;i++){const a=(q+i/K)*Math.PI/2,sx=q===0||q===3?1:-1,sy=q<2?1:-1;pl.push([sx*(w/2-r)+r*Math.cos(a),sy*(h/2-r)+r*Math.sin(a),Math.cos(a),Math.sin(a)])}
  const at=(p,k,e)=>add(add(add(C,X,p[0]-p[2]*e),Y,p[1]-p[3]*e),N,k);for(const s of[1,-1]){const n=add([0,0,0],N,s),c=vx(add(C,N,s*t/2),n,mf),e=pl.map(p=>vx(at(p,s*t/2,b),n,mf));e.forEach((x,i)=>I.push(c,x,e[(i+1)%e.length]))}
  const rows=[...BV.map(a=>[a,1]),...BV.map(a=>[a,-1]).reverse()].map(([a,s])=>pl.map(p=>vx(at(p,s*(t/2-b*(1-Math.cos(a))),b*(1-Math.sin(a))),nrm(add(add(add([0,0,0],X,p[2]*Math.sin(a)),Y,p[3]*Math.sin(a)),N,s*Math.cos(a))),ms)));
  for(let k=0;k<rows.length-1;k++)pl.forEach((_,i)=>{const j=(i+1)%pl.length,a=rows[k][i],q=rows[k][j],c=rows[k+1][i],d=rows[k+1][j];I.push(a,q,c,q,d,c)})}
const both=f=>{f(1);f(-1)},dome=t=>t<.8?1:Math.sqrt(Math.max(.004,1-((t-.8)/.2)**2));
const smo=(a,b,x)=>{x=Math.max(0,Math.min(1,(x-a)/(b-a)));return x*x*(3-2*x)};
/* materials: 0 paint 1 rubber/tape 2 carbon 3 steel 4 white 5 front light 6 rear light 7 phone body 8 phone glass 9 lettering 10 trunk 11 leaves 12 bottle 13 app screen 14 tyre 15 bar tape 16 palm leaf 17 tyre wall 18 chain */
const BB=[0,.27,.404],RA=[0,.34,0],FA=[0,.34,.99],CR=[0,.681,.839],HT=[0,.822,.796],CL=[0,.867,.886],ST=[0,.75,.262];
/* where the bottles stand: resting on the down tube and the seat tube, clear of each other */
const WB=[[[0,.4814,.5157],[0,.6238,.6561],12],[[0,.452,.4155],[0,.6438,.3587],4]];
const beta=1.0,PH={c:[0,.992,.908],x:[1,0,0],y:[0,Math.sin(beta),Math.cos(beta)],n:[0,Math.cos(beta),-Math.sin(beta)],w:.0938,h:.2};
part('frame',()=>{
  tube([BB,mix3(BB,ST,.5),ST],.0165,.021,14,0);tube([[0,.7225,.276],[0,.756,.53],[0,.789,.806]],t=>.0152+.0035*Math.min(1,t*3),t=>.0178+.003*Math.min(1,t*3),14,0);
  tube([[0,.285,.42],[0,.49,.62],[0,.705,.835]],t=>.021+.004*Math.sin(t*3.1),t=>.030-.004*t,18,0);
  tube([[0,.672,.842],HT],t=>.026-.004*t,t=>.029-.004*t,18,0);tube([[-.036,.27,.404],[.036,.27,.404]],.024,.024,18,0,{side:[0,1,0]});
  both(s=>{tube(curve([[s*.02,.272,.385],[s*.031,.288,.29],[s*.057,.325,.09],[s*.0625,.34,0]],4),t=>.0085-.002*t,t=>.016-.007*t,10,0);
    /* dropouts, each with its axle bolt */ for(const z of[0,.99]){const x=z?.0565:.0615;tube([[s*(x-.0075),.34,z],[s*(x-.0065),.34,z],[s*(x+.0045),.34,z],[s*(x+.0058),.34,z]],t=>t>.3&&t<.7?.0132:.0115,t=>t>.3&&t<.7?.0132:.0115,18,0,{side:[0,1,0]});tube([[s*(x+.0055),.34,z],[s*(x+.0082),.34,z]],.0068,.0068,14,3,{side:[0,1,0]})}
    /* lettering on both sides of the down tube */ const A=[0,.352,.489],B=[0,.63,.763];tube([A,mix3(A,B,.5),B],.0262,.0302,8,9,{uv:1,flip:s<0,a0:s>0?-.62:Math.PI-.62,a1:s>0?.62:Math.PI+.62})});
  /* fork and seat stays: one bend each, from dropout to dropout, so no end shows */
  const arch=p=>[...p.map(([x,y,z])=>[-x,y,z]),...p.slice(0,-1).reverse()];
  tube(curve(arch([[.0565,.34,.99],[.0555,.405,.95],[.0525,.52,.898],[.0465,.62,.862],[.034,.668,.846],[.016,.686,.8395],[0,.690,.838]]),5),t=>{const k=Math.abs(2*t-1);return .0245-.0155*k*k},t=>{const k=Math.abs(2*t-1);return .0135-.0062*k},16,0,{side:[0,.42,.907]});
  tube([[0,.672,.842],[0,.6655,.844]],.0268,.0298,18,2);
  tube(curve(arch([[.0615,.34,0],[.0585,.372,.0275],[.0545,.44,.0945],[.041,.545,.196],[.026,.606,.2555],[.012,.632,.2835],[0,.638,.2935]]),5),t=>{const k=Math.abs(2*t-1);return .0098-.0032*k},t=>{const k=Math.abs(2*t-1);return .0085-.0028*k},12,0,{side:[0,-.69,.72]});
  tube([ST,[0,.935,.207]],.0125,.0165,14,2);tube([[0,.755,.2605],[0,.768,.2567]],.0185,.0225,14,2);
  tube([HT,[0,.835,.792]],.0205,.0205,16,2);tube([[0,.835,.792],[0,.876,.78]],.0175,.0175,16,2);
  tube([[0,.852,.787],[0,.861,.84],[0,.867,.886]],.0155,.0175,14,2);tube([[-.024,.867,.886],[.024,.867,.886]],.0215,.0215,18,2,{side:[0,1,0]});
  /* saddle */ tube(curve([[0,.966,.075],[0,.972,.1],[0,.966,.18],[0,.962,.26],[0,.957,.335],[0,.953,.35]],5),t=>{const w=1-smo(.14,.74,t);return(.0215+.0505*w)*Math.sqrt(Math.min(1,.10+t*8))*Math.sqrt(Math.max(.02,1-Math.pow(Math.max(0,t-.9)/.1,2)))},t=>.0155*Math.sqrt(Math.min(1,.15+t*7))*Math.sqrt(Math.max(.02,1-Math.pow(Math.max(0,t-.9)/.1,2))),16,1);
  both(s=>tube(curve([[s*.022,.957,.09],[s*.022,.935,.16],[s*.022,.933,.24],[s*.012,.95,.32]],5),.0035,.0035,6,3));
  /* bar, hoods, levers */
  both(s=>{const p=curve([[0,.867,.886],[s*.05,.867,.886],[s*.13,.868,.884],[s*.18,.868,.9],[s*.199,.866,.93],[s*.204,.858,.953],[s*.207,.832,.966],[s*.21,.795,.958],[s*.213,.76,.93],[s*.215,.745,.89],[s*.216,.742,.84]],10);tube(p.slice(0,14*CQ+1),.0155,.0155,18,2,{side:[0,1,0]});tube(p.slice(14*CQ),t=>.0168-(t<.012?.0012:0),t=>.0168-(t<.012?.0012:0),18,15,{side:[0,1,0]});
    tube(curve([[s*.199,.868,.925],[s*.201,.876,.965],[s*.202,.888,1.005],[s*.202,.914,1.035],[s*.202,.936,1.034]],10),t=>(.0185-.003*Math.sin(t*3.1)-.003*t)*dome(t),t=>(.022-.004*Math.sin(t*3.1)-.002*t)*dome(t),18,1);
    tube(curve([[s*.203,.893,1.03],[s*.206,.862,1.048],[s*.212,.812,1.036],[s*.216,.77,1.012]],5),t=>.0085-.002*t,.0055,8,2);
    tube(curve([[s*.186,.866,.914],[s*.165,.86,.958],[s*.10,.838,.992],[s*.04,.795,.945],[s*.016,.762,.872],[s*.009,.742,.836]],6),.0026,.0026,6,1)});
  /* bottles in their cages, on the down tube and the seat tube */
  const BR=x=>.0362*Math.sqrt(1-Math.pow(1-Math.min(1,x/.007),2)*.16)-.0032*smo(.092,.101,x)*smo(.128,.119,x)-.0115*Math.pow(smo(.142,.170,x),1.6);
  for(const [a,b,c] of WB){const u=nrm(sub(b,a)),e=t=>add(a,u,t),L=[0,.0008,.002,.004,.007,.02,.045,.07,.088,.093,.097,.101,.106,.112,.118,.122,.126,.131,.14,.145,.15,.155,.16,.164,.167,.17],Y=L.map(e),f=x=>t=>x(L[Math.round(t*(L.length-1))]);
    tube(Y,f(BR),f(BR),22,c);const K=[.168,.169,.1725,.177,.1785,.1795,.181,.186,.19,.1925,.1935],R=[.0245,.026,.0262,.0262,.0245,.0165,.0128,.0122,.0128,.0112,.007],g=t=>R[Math.round(t*(R.length-1))];tube(K.map(e),g,g,20,1);
    const w=nrm(crs(u,[1,0,0])),q=w[1]*(c===12?1:0)+(c===12?0:w[2])>0?w:add([0,0,0],w,-1);/* q points away from the frame tube */
    both(s=>tube(curve([add(e(.004),q,-.0385),add(add(e(.012),q,-.034),[s*.02,0,0]),add(add(e(.045),q,-.012),[s*.0372,0,0]),add(add(e(.078),q,.012),[s*.0368,0,0]),add(add(e(.098),q,.0325),[s*.0215,0,0]),add(e(.104),q,.039)],5),.0022,.0022,8,2));slab(add(e(.05),q,-.0392),[1,0,0],u,q,.016,.09,.006,.0034,2,2)}
  /* lights */ tube([[0,.826,.918],[0,.8262,.921],[0,.8265,.93],[0,.827,.957],[0,.827,.966]],t=>[.0085,.0115,.0135,.0135,.0145][Math.round(t*4)],t=>[.0085,.0115,.0135,.0135,.0145][Math.round(t*4)],18,2);tube([[0,.827,.9655],[0,.827,.9675]],.0125,.0125,18,5);tube([[0,.852,.899],[0,.838,.931]],.0045,.0065,10,2);
  slab([0,.8575,.2028],[1,0,0],[0,.9585,-.285],[0,-.285,-.9585],.021,.05,.009,.0135,6,2);tube([[0,.8545,.2308],[0,.868,.2268]],.0142,.0182,18,1);
  /* rear derailleur, chain, brakes */
  tube(curve([[.062,.332,-.004],[.0635,.305,-.004],[.0625,.283,.002],[.056,.262,.012]],5),.0055,t=>.011-.003*t,12,2);const ch=[],L=(c,R,a,b,n)=>{for(let i=0;i<=n;i++){const t=(a+(b-a)*i/n)*Math.PI/180;const z=c[2]+R*Math.cos(t);ch.push([.0409+.0058*Math.max(0,Math.min(1,(z-.05)/.24)),c[1]+R*Math.sin(t),z])}};
  L(RA,.0362,95,235,14);L([0,.262,.012],.013,60,-40,8);L([0,.212,.03],.013,170,280,9);L(BB,.1015,-96,92,40);{let len=0;const N=ch.length,rows=ch.map((p,i)=>{const T=nrm(sub(ch[(i+1)%N],ch[(i+N-1)%N])),q=nrm(crs(T,[1,0,0]));if(i)len+=Math.hypot(...sub(p,ch[i-1]));return[p,q,len]});const all=len+Math.hypot(...sub(ch[0],ch[N-1])),fit=Math.round(all/.0127)*.0127/all;rows.push([ch[0],rows[0][1],all]);
    for(const x of[-.0031,.0031]){const v=rows.map(([p,q,l])=>[1,-1].map(k=>vx(add(add(p,q,k*.0047),[x,0,0]),[Math.sign(x),0,0],18,l*fit+.0001,k>0?1:0)));for(let i=0;i<N;i++){const a=v[i],b=v[i+1];I.push(a[0],a[1],b[0],a[1],b[1],b[0])}}}tube(ch,.0024,.0027,6,3,{loop:1});
  for(const y of[[.262,.012],[.212,.03]])tube([[.0385,...y],[.0433,...y]],.0112,.0112,12,2,{side:[0,1,0]});for(const x of[.0365,.0455])slab([x,.237,.021],[0,.342,-.94],[0,.94,.342],[1,0,0],.021,.077,.0104,.0018,2,2);
  for(const [y,z,a] of[[.4022,.0595,.76],[.4085,.9345,2.46]])slab([-.0405,y,z],[0,Math.cos(a),Math.sin(a)],[0,-Math.sin(a),Math.cos(a)],[1,0,0],.026,.056,.009,.021,2,2);
});
part('phone',()=>{slab(PH.c,PH.x,PH.y,PH.n,PH.w+.004,PH.h+.004,.0145,.0095,8,7);const q=add(PH.c,PH.n,-.0115);slab(q,PH.x,PH.y,PH.n,.046,.046,.02,.0135,2,2);tube(curve([add(PH.c,PH.n,-.012),add(PH.c,PH.n,-.034),[0,.925,.906],[0,.888,.893]],5),.008,.0125,12,2);tube([[-.013,.867,.886],[.013,.867,.886]],.0245,.0245,20,2,{side:[0,1,0]});
  both(s=>tube([add(add(PH.c,PH.x,s*(PH.w/2+.0028)),PH.y,.02),add(add(PH.c,PH.x,s*(PH.w/2+.0028)),PH.y,s>0?.052:.035)],.0012,.002,6,7))});
/* what the phone shows, for the views where it is too small for the live screen */
part('screen',()=>{const q=[[-1,1],[1,1],[1,-1],[-1,-1]].map(([i,j])=>vx(add(add(add(PH.c,PH.x,i*PH.w*.49),PH.y,j*PH.h*.4925),PH.n,.0053),PH.n,13,i>0?1:0,j>0?0:1));I.push(q[0],q[1],q[2],q[0],q[2],q[3])});
part('wheel',()=>{tube(ring(.3265,HQ>2?160:96),.0138,.0142,14,14,{loop:1});tube(ring(.2935,HQ>2?160:96),.0118,.0225,14,2,{loop:1});tube([[-.05,0,0],[-.034,0,0],[-.03,0,0],[.022,0,0],[.026,0,0],[.05,0,0]],t=>[.009,.009,.017,.013,.02,.009][Math.round(t*5)],t=>[.009,.009,.017,.013,.02,.009][Math.round(t*5)],14,2,{side:[0,1,0]});
  for(let i=0;i<20;i++){const a=i/20*Math.PI*2,b=a+(i%4<2?.42:-.42),x=i%2?.024:-.03;tube([[x,.017*Math.cos(b*1.0),.017*Math.sin(b)],[0,.274*Math.cos(a),.274*Math.sin(a)]],.0013,.0013,4,3)}
  both(s=>{for(let k=0;k<2;k++){const a=k*Math.PI+.25,R=.2935,P=[];for(let i=0;i<=28;i++){const t=a+(i/28-.5)*.95;P.push([s*.0004,R*Math.cos(t),R*Math.sin(t)])}tube(P,.0121,.0085,6,4,{a0:s>0?-.5:Math.PI-.5,a1:s>0?.5:Math.PI+.5,uv:1})}});
  disc(.08,.064,-.0397,-.038,96,3);for(let i=0;i<6;i++){const a=i/6*Math.PI*2;tube([[-.0388,.011*Math.cos(a),.011*Math.sin(a)],[-.0388,.0655*Math.cos(a+.35),.0655*Math.sin(a+.35)]],.0009,t=>.0052-.0014*t,6,2)}tube([[-.0415,0,0],[-.036,0,0]],.0185,.0185,16,2,{side:[0,1,0]})});
part('cassette',()=>{for(let i=0;i<9;i++){const R=.024+i*.0036;const z=Math.round(R*495);disc(j=>R+(j%4===1||j%4===2?.0024:0),.0125,.05-i*.0033,.0517-i*.0033,z*4,3)}});
part('crank',()=>{disc(j=>.0995+(j%4===1||j%4===2?.0033:0),.086,.0455,.0481,200,3);disc(j=>.0675+(j%4===1||j%4===2?.0033:0),.057,.0385,.0405,136,3);tube([[.052,0,0],[.0655,0,0],[.0665,0,0]],t=>t>.9?.0145:.0165,t=>t>.9?.0145:.0165,18,2,{side:[0,1,0]});tube([[.0664,0,0],[.0674,0,0]],.0085,.0085,14,3,{side:[0,1,0]});for(let i=0;i<4;i++){const a=i*Math.PI/2+.45;tube([[.047,0,0],[.047,.088*Math.cos(a),.088*Math.sin(a)]],.005,t=>.016-.006*t,8,2)}
  tube([[.052,.012,0],[.06,-.09,0],[.064,-.172,0]],.0075,t=>.0165-.004*t,12,2,{side:[1,0,0]});tube([[-.052,-.012,0],[-.06,.09,0],[-.064,.172,0]],.0075,t=>.0165-.004*t,12,2,{side:[1,0,0]});tube([[-.052,0,0],[.056,0,0]],.0145,.0145,14,2,{side:[0,1,0]})});
part('pedal',()=>{slab([0,0,0],[1,0,0],[0,0,1],[0,1,0],.058,.066,.014,.016,1,2);tube([[-.04,0,0],[.02,0,0]],.0045,.0045,8,3,{side:[0,1,0]})});
/* roadside */
let far=1;const blob=(c,R,sq,m)=>{const rows=[],U=Math.round((HQ>2?18:12)*far),W=Math.round((HQ>2?28:18)*far);for(let i=0;i<=U;i++){const r=[],a=i/U*Math.PI,q=Math.sin(a);for(let j=0;j<=W;j++){const b=j/W*Math.PI*2,k=1+q*(.1*Math.sin(b*3+a*4)+.06*Math.sin(b*5-a*7)+.045*Math.sin(b*8+a*9)+.03*Math.sin(b*13-a*12));const n=[Math.sin(a)*Math.cos(b),Math.cos(a),Math.sin(a)*Math.sin(b)];r.push(vx([c[0]+n[0]*R*k,c[1]+n[1]*R*sq*k,c[2]+n[2]*R*k],n,m))}rows.push(r)}for(let i=0;i<U;i++)for(let j=0;j<W;j++){const a=rows[i][j],b=rows[i][j+1],c=rows[i+1][j],d=rows[i+1][j+1];I.push(a,b,c,b,d,c)}};
const tree=()=>{tube([[0,-.5,0],[.1,1.6,0],[0,3.4,.1]],t=>.2-.08*t,t=>.2-.08*t,7,10);blob([0,4.9,0],1.9,.95,11);blob([1.2,4,.5],1.25,.85,11);blob([-1.1,4.2,-.5],1.35,.85,11);blob([.2,6.2,.2],1.2,.9,11)};part('tree',tree);far=.7;part('tree1',tree);far=.5;part('tree2',tree);far=1;
part('palm',()=>{tube(curve([[0,-.5,0],[.15,2.4,0],[.55,5,0],[1.2,7.4,0]],4),t=>.19-.09*t,t=>.19-.09*t,7,10);for(let i=0;i<15;i++){const a=i/15*Math.PI*2+.3,l=2.7+(i%3)*.35,up=.5+(i%5)*.2,d=[Math.cos(a),0,Math.sin(a)],sd=[-d[2],0,d[0]],rows=[],Z=12;for(let k=0;k<=Z;k++){const t=k/Z,p=[1.2+d[0]*l*t,7.4+up*t*2.2-3.3*t*t,d[2]*l*t],w=.46*Math.sin(Math.min(1,t*1.25+.12)*Math.PI*.92)+.02;rows.push([vx(add(add(p,sd,w),[0,-.5*w,0]),[d[0]*.3,.9,d[2]*.3],16,t,1),vx(p,[0,1,0],16,t,0),vx(add(add(p,sd,-w),[0,-.5*w,0]),[d[0]*.3,.8,d[2]*.3],16,t,1)])}for(let k=0;k<Z;k++)for(let j=0;j<2;j++){const a=rows[k][j],b=rows[k][j+1],c=rows[k+1][j],e=rows[k+1][j+1];I.push(a,b,c,b,e,c)}}blob([1.2,7.25,0],.24,1,10)});
part('post',()=>{slab([0,.38,0],[1,0,0],[0,1,0],[0,0,-1],.16,.9,.07,.12,4,4);slab([0,.62,-.062],[1,0,0],[0,1,0],[0,0,-1],.1,.14,.02,.01,0,0)});

/* shaders */
const PG=[],sh=(vs,fs)=>{const p=gl.createProgram(),o=[[gl.VERTEX_SHADER,vs],[gl.FRAGMENT_SHADER,fs]].map(([t,s])=>{const o=gl.createShader(t);gl.shaderSource(o,'#version 300 es\nprecision highp float;\n'+s);gl.compileShader(o);gl.attachShader(p,o);return o});gl.linkProgram(p);PG.push({p,u:{},o});return PG.at(-1)};
/* asking about a program makes the page wait for it, and on a phone that takes long: let the GPU finish them on the side first. now = do wait */
const par=gl.getExtension('KHR_parallel_shader_compile');let built=false;const ready=now=>{if(built)return true;if(!now&&(!pano||par&&!PG.every(x=>gl.getProgramParameter(x.p,par.COMPLETION_STATUS_KHR))))return false;
  for(const {p,u,o} of PG){if(!gl.getProgramParameter(p,gl.LINK_STATUS))throw Error(o.map(o=>gl.getShaderInfoLog(o)).join('')+gl.getProgramInfoLog(p));for(let i=gl.getProgramParameter(p,gl.ACTIVE_UNIFORMS)-1;i>=0;i--){const n=gl.getActiveUniform(p,i).name;u[n.replace('[0]','')]=gl.getUniformLocation(p,n)}}return built=true};
const FOG='uniform vec3 uFog;uniform float uFK;vec3 fog(vec3 c,float d){return mix(c,uFog,1.-exp(-pow(d*uFK,1.35)));}';
const NS='float h(vec2 p){return fract(sin(dot(p,vec2(41.3,289.1)))*43758.5);}float ns(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}';
/* shadows the bike throws on itself and on the road */
const SHD='uniform vec2 uS;uniform highp sampler2DShadow uSh;float lit(vec3 q,float b){if(uS.x==0.||q.x<0.||q.y<0.||q.x>1.||q.y>1.)return 1.;float s=0.;for(int i=0;i<4;i++){float a=float(i)*1.5708+.6;s+=textureLod(uSh,vec3(q.xy+uS.y*vec2(cos(a),sin(a)),min(q.z,.9995)-b),0.);}if(s==0.||s==4.)return mix(1.,s*.25,uS.x);s=0.;for(int i=0;i<12;i++){float a=float(i)*2.39996,k=sqrt((float(i)+.5)/12.)*uS.y;s+=textureLod(uSh,vec3(q.xy+k*vec2(cos(a),sin(a)),min(q.z,.9995)-b),0.);}return mix(1.,s/12.,uS.x);}';
const shp=sh('layout(location=0)in vec3 p;uniform mat4 uVP,uM;void main(){gl_Position=uVP*uM*vec4(p,1.);}','void main(){}');
const obj=sh(`layout(location=0)in vec3 p;layout(location=1)in vec3 n;layout(location=2)in vec3 m;uniform mat4 uVP,uM,uSM;out vec3 vW,vN,vP,vS;out vec2 vT;flat out int vM;void main(){vec4 w=uM*vec4(p,1.);vW=w.xyz;vP=p;vN=mat3(uM)*n;vS=(uSM*w).xyz*.5+.5;vM=int(m.x+.5);vT=m.yz;gl_Position=uVP*w;}`,
`in vec3 vW,vN,vP,vS;in vec2 vT;flat in int vM;out vec4 o;uniform vec4 uMat[19];uniform vec3 uEye,uSun,uSC,uHi,uLo,uWat;uniform float uAl,uMir,uGlow;uniform sampler2D uTx,uScr;${FOG}${NS}${SHD}
float up(float a,float b,float x){return smoothstep(a,b,x);}float dn(float a,float b,float x){return 1.-smoothstep(a,b,x);}
/* the room the bike stands in: long soft boxes left, right and above, a darker horizon; g = how polished */
vec3 env(vec3 r,float g){return mix(uLo,uHi,up(-.35,.55,r.y))*(1.-.42*g*dn(.02,.10+mix(.24,.02,g),abs(r.y+.05)));}
vec3 box(vec3 r,float g){float b=mix(.24,.02,g);
 float side=dn(.075,.075+b,abs(r.y-.38))*up(.12,.5,abs(r.x)),top=up(.83-b,.83+b*.5,r.y)*(1.-.5*g*dn(.01,.04,abs(r.x)));
 return uSC*(side*mix(.42,.85,g)+top*mix(.25,.5,g)+mix(.5,2.6,g)*up(mix(.70,.976,g),mix(.99,.987,g),dot(r,uSun)));}
vec3 bump(vec3 n,float k){vec3 x=dFdx(vW),y=dFdy(vW),a=cross(y,n),b=cross(n,x);float d=dot(x,a);return normalize(abs(d)*n-sign(d)*(dFdx(k)*a+dFdy(k)*b));}
void main(){vec3 v=normalize(uEye-vW),n=normalize(vN);if(dot(n,v)<0.)n=-n;vec4 m=uMat[vM];vec3 a=m.rgb;vec2 fw=fwidth(vT);float rr=length(vP.yz),fr=fwidth(rr),fp=length(fwidth(vP)),hg=0.,nv=max(dot(n,v),0.),th=vT.y*6.28318;
 if(vM==13){vec4 t=texture(uScr,vT);if(t.a<.5)discard;o=vec4(min(t.rgb/t.a+(env(reflect(-v,n),.9)+box(reflect(-v,n),.9))*(.02+.5*pow(1.-nv,5.)),1.)*uAl,uAl);return;}
 if(vM==9){float t=texture(uTx,vT).a;a=mix(uMat[0].rgb,uMat[4].rgb,t);m.a=uMat[0].a;}
 if(vM==0||vM==9)a*=mix(.74,1.05,nv);
 if(vM==14){float c=abs(cos(th)),w=up(.80,.83,c),k=dn(.10,.45,fw.x/.0105)*(1.-w),g=up(.25,.30,c)*dn(.05,.09,abs(fract(vT.x/.0105+c*1.7)-.5));hg=-.0009*k*g;a*=1.-.45*k*g;a=mix(a,uMat[17].rgb*(1.-.12*dn(.2,.6,fw.y*160.)*step(.5,fract(vT.y*160.))),w);}
 if(vM==15){float p=fract(vT.x/.023+vT.y),k=dn(.10,.45,fw.x/.023);hg=.0011*k*(p-up(.88,1.,p));a*=1.-.4*k*dn(.0,.05,min(p,1.-p));vec2 q=vec2(vT.x/.0036,vT.y*28.);a*=1.-.5*dn(.25,.6,max(fw.x/.0036,fw.y*28.))*dn(.16,.30,length(fract(q)-.5));}
 if(vM==2&&vT.y>0.){vec2 q=vec2(vT.x/.0024,vT.y*48.);a*=1.+dn(.12,.42,max(fw.x/.0024,fw.y*48.))*(step(mod(floor(q.x)+floor(q.y),4.),1.5)*.26-.12);}
 if(vM==18){float q=abs(fract(vT.x*78.74)-.5)*2.,y=abs(vT.y-.5)*2.,k=dn(.15,.6,fw.x*78.);if(y>mix(.72,.60+.40*up(.35,1.,q),k))discard;a*=mix(.8,.62+.42*step(.5,fract(vT.x*39.37)),k)*(1.-.55*k*dn(.10,.20,length(vec2((1.-q)*1.35,y))));}
 if(vM==3){if(vT.x==0.){if(rr>.0632&&rr<.081&&vP.x<-.0379&&vP.x>-.0398){float i=atan(vP.z,vP.y)*5.093,l=floor(i);if(fr<.0016&&length(vec2((fract(i)-.5)/5.093*.072,rr-.072+(mod(l,2.)-.5)*.0052))<.0021)discard;}a*=1.+dn(.15,.7,fr*1500.)*.22*(ns(vec2(rr*1500.,1.))-.5);}}
 if(vM==12){float k=dn(.1,.5,fw.x*300.)*up(.012,.02,vT.x)*dn(.080,.088,vT.x);hg=.0004*k*up(.3,.6,abs(fract(vT.x*62.5)-.5)*2.);float l=uWat.x+uWat.y*(vW.z-uWat.z)-vW.y;a=mix(mix(a,vec3(.90,.95,.98),.80),a,up(-.0006,.0006,l));a+=.22*dn(.0006,.0028,abs(l));}
 if(vM==10)a*=.72+.56*ns(vec2(vT.y*16.,vT.x*5.));
 if(vM==11){float k=dn(.05,.30,fp),l=ns(vP.xy*3.3+vP.z*2.1)*.45+ns(vP.yz*7.7+vP.x*4.3)*.33+ns(vP.zx*17.+vP.y*9.)*.22;if(k>.05&&nv<k*(.62*l+.06))discard;if(k>.4&&l<.27)discard;a*=mix(1.,.40+1.2*l,k);hg=.16*l*k;}
 if(vM==16){float w=fwidth(vT.x*30.),k=dn(.35,1.1,w),q=fract(vT.x*30.-vT.y*2.2);if(vT.y>.10&&q>mix(1.,.60,k))discard;a*=.72+.42*q*k+.18*vT.x;}
 n=bump(n,hg);nv=max(dot(n,v),0.);bool metal=m.a>1.5;float g=metal?.78:clamp(m.a,0.,1.),nl=max(dot(n,uSun),0.),s=nl>0.?lit(vS,.0012+.0035*(1.-nl)):0.;s=max(s,1.-uS.x);
 vec3 c=a*(mix(uLo,uHi,.5+.5*n.y)*mix(.80,1.,s)+uSC*nl*s),r=reflect(-v,n),e=env(r,g),b=box(r,g);float f=pow(1.-nv,5.);
 if(metal){c=c*.22+a*(e+b)*1.05+e*f*.4;if(vM==3&&vT.x==0.){vec3 X=dFdx(vW),Y=dFdy(vW),G=dFdx(rr)*cross(Y,n)+dFdy(rr)*cross(n,X),T=normalize(cross(n,G)+1e-9);float q=dot(T,normalize(v+uSun));c+=a*uSC*(.62*pow(1.-q*q,36.)+.16)*mix(.4,1.,s);}}else c+=(e*(.05+.75*f)+b*(.05+.5*f)*mix(1.,6.5,g*g))*m.a*mix(.6,1.,s);
 if(vM==5)c=mix(c,vec3(1.,.97,.86)*1.6,uGlow);if(vM==6)c=mix(c,vec3(1.,.16,.1)*1.25,.35+.65*uGlow);
 c=fog(c,length(uEye-vW));float al=uAl;if(uMir>0.)al*=uMir*clamp(1.+vW.y/.62,0.,1.);o=vec4(min(c,1.)*al,al);}`);
const LANE=1.45,ROAD=`float cx(float s){return 9.*sin(s*.011)+5.*sin(s*.023+1.);}float hy(float s){return 1.5*sin(s*.012+.6)+.6*sin(s*.031);}float bp(vec2 p){return smoothstep(3.6,24.,abs(p.x))*(.3+.7*sin(p.x*.05+p.y*.021)+.5*sin(p.y*.045-p.x*.03));}`;
const cx=s=>9*Math.sin(s*.011)+5*Math.sin(s*.023+1),hy=s=>1.5*Math.sin(s*.012+.6)+.6*Math.sin(s*.031),bp=(x,s)=>{const t=Math.max(0,Math.min(1,(Math.abs(x)-3.6)/20.4));return t*t*(3-2*t)*(.3+.7*Math.sin(x*.05+s*.021)+.5*Math.sin(s*.045-x*.03))};
const land=sh(`layout(location=0)in vec2 g;uniform mat4 uVP,uSM;uniform float uAt;out vec3 vW,vS;out vec2 vG;${ROAD}void main(){float s=uAt+g.y;vW=vec3(cx(s)-cx(uAt)+g.x+${LANE},hy(s)-hy(uAt)+bp(vec2(g.x,s)),-g.y);vG=vec2(g.x,s);vS=(uSM*vec4(vW,1.)).xyz*.5+.5;gl_Position=uVP*vec4(vW,1.);}`,
`in vec3 vW,vS;in vec2 vG;out vec4 o;uniform vec3 uEye,uRoad,uLine,uL1,uL2,uSun;uniform float uGlow,uDusk;${FOG}${NS}${SHD}
float bar(float x,float w,float e){return 1.-smoothstep(w-e,w+e,abs(x));}
void main(){float d=length(uEye-vW),e=max(fwidth(vG.x),.004),es=fwidth(vG.y);vec3 n=normalize(cross(dFdx(vW),dFdy(vW)));if(n.y<0.)n=-n;
 float eg=abs(vG.x)+.07*(ns(vG*vec2(3.,2.))-.5)*smoothstep(.5,.1,e),k=smoothstep(3.25+e,3.25-e,eg);vec3 l=vec3(0.),r=l;
 if(k<1.){vec2 pc=floor(vG*vec2(.055,.034)+vec2(.5,0.));float pt=h(pc+3.);l=mix(uL1,uL2,.2+.6*pt+.3*(ns(vG*vec2(.2,.12))-.5));float rq=vG.x*4.4,rw=e*4.4;l*=1.+(.13+.17*pt)*(smoothstep(-.3,.5,sin(rq))*2.-1.)*smoothstep(2.4,.5,rw)*smoothstep(4.6,6.5,abs(vG.x));vec2 pe=abs(fract(vG*vec2(.055,.034)+vec2(.5,0.))-.5);l*=1.-.16*smoothstep(.475,.495,max(pe.x,pe.y))*smoothstep(6.,9.,abs(vG.x));l*=.72+.5*max(dot(n,uSun),0.)/max(uSun.y,.2)*.56;
 {float k=smoothstep(3.3,5.,abs(vG.x));l*=1.+k*.34*(ns(vG*vec2(7.,2.2))-.5)*smoothstep(1.1,.25,max(e*7.,es*2.2))+k*.34*(ns(vG*vec2(31.,11.))-.5)*smoothstep(1.1,.25,max(e*31.,es*11.));}}
 if(k>0.){r=uRoad*(1.+.16*(ns(vG*140.)-.5)*smoothstep(1.,.3,max(e,es)*140.)+.13*(ns(vG*37.+ns(vG*11.)*3.)-.5)*smoothstep(.6,.1,max(e,es)*37.)+.12*(ns(vG*vec2(1.6,.05))-.5));
 float ln=bar(abs(vG.x)-2.86,.055,e)+bar(vG.x,.055,e)*smoothstep(-es-.02,es+.02,1.5-abs(mod(vG.y,8.)-4.));r=mix(r,uLine,clamp(ln,0.,1.)*.92);}
 vec3 c=mix(l,r,k);
 /* shadow under the bike; the light it throws ahead at dusk */ vec2 q=vec2(vW.x-uSun.x*-.25,vW.z+.45);c*=1.-.24*(1.-uDusk)*exp(-dot(q*vec2(7.,1.5),q*vec2(7.,1.5)));c*=mix(.52,1.,lit(vS,.002));c*=1.-.6*uDusk*exp(-dot(q*vec2(6.,1.6),q*vec2(6.,1.6)));
 vec2 b=vec2(vW.x/(.35+.24*max(0.,-vW.z-1.)),(-vW.z-5.5)/4.2);c+=uGlow*vec3(1.,.82,.55)*.75*exp(-dot(b,b))*step(1.,-vW.z);vec2 rr=vec2(vW.x,vW.z-.7)*vec2(1.3,1.);c+=uGlow*vec3(.9,.08,.03)*.22*exp(-dot(rr,rr)*5.);
 o=vec4(fog(c,d),1.);}`);
const sky=sh(`out vec2 q;void main(){q=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);gl_Position=vec4(q,1.,1.);}`,
`in vec2 q;out vec4 o;uniform mat3 uR;uniform vec4 uC;uniform vec2 uZ;uniform vec3 uSA,uSB,uSCc,uT0,uT1,uT2,uT3,uSunC;uniform vec2 uSp;uniform float uDusk,uTm;uniform sampler2D uTx;
float h(vec2 p){return fract(sin(dot(p,vec2(41.3,289.1)))*43758.5);}
void main(){vec2 f=gl_FragCoord.xy;vec3 d=normalize(uR*vec3((f-uC.xy)/uC.z,-1.));float az=degrees(atan(d.x,-d.z))+uZ.x,el=degrees(asin(clamp(d.y,-1.,1.)));
 vec3 c=mix(uSA,uSB,smoothstep(0.,14.,el));c=mix(c,uSCc,smoothstep(9.,40.,el));vec2 s=vec2(az-uSp.x,el-uSp.y);float r=length(s);c+=uSunC*(.55*exp(-r*r/90.)+.25*exp(-r/22.));c=mix(c,vec3(1.,.95,.84),smoothstep(2.35,2.2,r)*(1.-uDusk));
 if(uDusk>0.){vec2 g=vec2(az,el)*2.4,i=floor(g);float a=h(i);vec2 p=fract(g)-.5-.6*(vec2(h(i+7.),h(i+3.))-.5);c+=uDusk*step(.86,a)*smoothstep(.09,.0,length(p))*(.55+.45*sin(uTm*1.3+a*90.))*smoothstep(6.,20.,el);}
 vec2 u=vec2((az-12.5)/uZ.y/150.+.5,1.-(el/uZ.y+1.5)/20.5);if(u.x>0.&&u.x<1.&&u.y>0.){vec4 t=texture(uTx,vec2(u.x,min(u.y,.97)));float k=t.r*3.;vec3 m=k<1.?mix(uT0,uT1,k):k<2.?mix(uT1,uT2,k-1.):mix(uT2,uT3,k-2.);c=mix(c,m,t.a);}
 o=vec4(min(c,1.),1.);}`);

const mist=sh(`void main(){gl_Position=vec4(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.,0.,1.);}`,
`out vec4 o;uniform vec4 uB;uniform vec3 uK;uniform vec2 uF;void main(){vec2 p=vec2(gl_FragCoord.x,uB.w-gl_FragCoord.y);float t=min(1.,length(max((p-uB.xy)/uF,0.))),a=1.-t;a=a*a*(3.-2.*a);a=mix(a,a*a,.45);a=max(a*.93,.74*(1.-smoothstep(uB.z*.8,uB.z*2.6,p.y)));o=vec4(uK*a,a);}`);
/* words end at x, y; nav = height of the bar on top; fx, fy = how far the mist takes to clear */
/* what is drawn inside keep() stays clear of the mist */
function keep(f){gl.enable(gl.STENCIL_TEST);gl.stencilFunc(gl.ALWAYS,1,1);gl.stencilOp(gl.KEEP,gl.KEEP,gl.REPLACE);f();gl.disable(gl.STENCIL_TEST)}
function haze(x,y,nav,H,k,fx,fy){const u=mist.u;gl.enable(gl.STENCIL_TEST);gl.stencilFunc(gl.EQUAL,0,1);gl.stencilOp(gl.KEEP,gl.KEEP,gl.KEEP);gl.useProgram(mist.p);gl.bindVertexArray(v0);gl.disable(gl.DEPTH_TEST);gl.uniform4f(u.uB,x*D,y*D,nav*D,H*D);gl.uniform2f(u.uF,fx*D,fy*D);v3(u.uK,k);gl.drawArrays(gl.TRIANGLES,0,3);gl.disable(gl.STENCIL_TEST);gl.enable(gl.DEPTH_TEST)}
/* effects on top of a picture: 0 paste a soft shadow, 1 blur, 2 lamp glow and beam, 3 marker, 4 fade towards the words */
const fx=sh(`void main(){gl_Position=vec4(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.,0.,1.);}`,
`out vec4 o;uniform int uK;uniform vec4 uA,uB;uniform sampler2D uTx;
vec4 pm(vec3 c,float a){return vec4(c/255.*a,a);}
void main(){vec2 f=gl_FragCoord.xy,p=vec2(f.x,uB.w-f.y);float r=length(p-uA.xy);o=vec4(0.);
 if(uK==0)o=vec4(0.,0.,0.,texture(uTx,f/uB.zw).a*uA.x);
 else if(uK==1){float s=0.,n=0.;for(int i=-7;i<=7;i++){float w=exp(-float(i*i)*.08);s+=w*texture(uTx,(f+uA.xy*float(i))/uB.zw).a;n+=w;}o=vec4(0.,0.,0.,s/n);}
 else if(uK==2){float t=r/uA.z,l=uA.w;o=t<.12?pm(mix(vec3(255.,236.,200.),vec3(255.,190.,110.),t/.12),l*mix(.95,.5,t/.12)):t<1.?pm(mix(vec3(255.,190.,110.),vec3(255.,120.,30.),(t-.12)/.88),l*.5*(1.-(t-.12)/.88)):o;
  if(uB.y>0.){vec2 d=vec2(cos(uB.x),sin(uB.x)),q=p-uA.xy;float x=dot(q,d),y=abs(dot(q,vec2(-d.y,d.x))),e=x*sin(.2)-y*cos(.2),u=r/uB.y;if(u<1.)o+=pm(mix(vec3(255.,214.,150.),vec3(255.,170.,90.),u),l*.34*(1.-u)*clamp(e+.5,0.,1.));}}
 else if(uK==3){float k=uB.x,w=1.25*k,i=clamp(6.*k-r+.5,0.,1.),a=max(clamp(w-abs(r-6.*k)+.5,0.,1.),clamp(w-abs(r-uA.z)+.5,0.,1.)),g=max(i,a);o=vec4(mix(vec3(18.,13.,10.)/255.,vec3(1.),a)*g,g)*uA.w;}
 else o=vec4(0.,0.,0.,clamp(uA.z>0.?(f.x-uA.x)/uA.y:(f.y-uA.x)/uA.y,0.,1.));}`);
function pass(k,a,b=[0,0]){const u=fx.u;gl.useProgram(fx.p);gl.bindVertexArray(v0);gl.disable(gl.DEPTH_TEST);gl.uniform1i(u.uK,k);gl.uniform4f(u.uA,...a);gl.uniform4f(u.uB,b[0],b[1],b[2]||VW,b[3]||VH);gl.drawArrays(gl.TRIANGLES,0,3);gl.enable(gl.DEPTH_TEST)}
/* a blurred shadow of the bike on the floor; half size is plenty for a blur of 5 px */
const soft=[0,1].map(()=>({t:gl.createTexture(),f:gl.createFramebuffer(),w:0,h:0}));
function floor(L,cam,M,a){const w=Math.ceil(cam.W/2),h=Math.ceil(cam.H/2),use=i=>{gl.bindFramebuffer(gl.FRAMEBUFFER,soft[i].f);gl.clear(gl.COLOR_BUFFER_BIT)};gl.activeTexture(gl.TEXTURE4);
  for(const s of soft)if(s.w!==w||s.h!==h){s.w=w;s.h=h;gl.bindTexture(gl.TEXTURE_2D,s.t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA8,w,h,0,gl.RGBA,gl.UNSIGNED_BYTE,null);for(const [k,v] of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE]])gl.texParameteri(gl.TEXTURE_2D,k,v);gl.bindFramebuffer(gl.FRAMEBUFFER,s.f);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.COLOR_ATTACHMENT0,gl.TEXTURE_2D,s.t,0)}
  const bx=[0,0,w,h];gl.viewport(0,0,w,h);gl.scissor(0,0,w,h);gl.bindTexture(gl.TEXTURE_2D,null);use(0);gl.disable(gl.DEPTH_TEST);light(L,cam);bike(M,a);
  gl.useProgram(fx.p);gl.uniform1i(fx.u.uTx,4);gl.blendFunc(gl.ONE,gl.ZERO);use(1);gl.bindTexture(gl.TEXTURE_2D,soft[0].t);pass(1,[1,0,0,0],bx);gl.bindTexture(gl.TEXTURE_2D,null);use(0);gl.bindTexture(gl.TEXTURE_2D,soft[1].t);pass(1,[0,1,0,0],bx);
  main();gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA)}
function paste(al){gl.activeTexture(gl.TEXTURE4);gl.bindTexture(gl.TEXTURE_2D,soft[0].t);gl.useProgram(fx.p);gl.uniform1i(fx.u.uTx,4);pass(0,[al,0,0,0])}
/* x, y, sizes in CSS pixels */
function glow(x,y,R,al,ang,len){gl.blendFunc(gl.ONE,gl.ONE);pass(2,[x*D,y*D,R*D,al],[ang,len*D]);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA)}
function mark(x,y,R,al){const r=Math.ceil((R+3)*D);gl.scissor(Math.round(x*D)-r,Math.round(VH-y*D)-r,2*r,2*r);pass(3,[x*D,y*D,R*D,al],[D,0]);gl.scissor(0,0,VW,VH)}
function fade(from,size,side){gl.blendFunc(gl.ZERO,gl.SRC_ALPHA);if(side)gl.scissor(0,0,Math.ceil((from+size)*D),VH);else gl.scissor(0,0,VW,Math.ceil((from+size)*D));pass(4,[from*D,size*D,side?1:0,0]);gl.scissor(0,0,VW,VH);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA)}
/* buffers */
const va=(d,ix,f)=>{const a=gl.createVertexArray();gl.bindVertexArray(a);gl.bindBuffer(gl.ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ARRAY_BUFFER,d,gl.STATIC_DRAW);gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,ix,gl.STATIC_DRAW);let o=0;f.forEach((n,i)=>{gl.enableVertexAttribArray(i);gl.vertexAttribPointer(i,n,gl.FLOAT,false,f.reduce((a,b)=>a+b)*4,o*4);o+=n});gl.bindVertexArray(null);return a};
const vb=va(new Float32Array(V),new Uint32Array(I),[3,3,3]);
const gv=[],gi=[],LX=[-160,-90,-55,-34,-22,-14,-9,-6,-4.4,-3.3,-1.6,0,1.6,3.3,4.4,6,9,14,22,34,55,90,160],LZ=[];for(let i=0;i<=74;i++)LZ.push(-4+Math.pow(i/74,2.6)*620);
LZ.forEach((z,i)=>LX.forEach((x,j)=>{gv.push(x,z);if(i&&j){const b=i*LX.length+j,a=b-LX.length;gi.push(a-1,a,b-1,a,b,b-1)}}));const vg=va(new Float32Array(gv),new Uint32Array(gi),[2]),v0=gl.createVertexArray();
const tex=(src,unit)=>{const t=gl.createTexture();gl.activeTexture(gl.TEXTURE0+unit);gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,src);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);gl.generateMipmap(gl.TEXTURE_2D);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR_MIPMAP_LINEAR)};
const word=document.createElement('canvas');word.width=1024;word.height=160;const letters=()=>{const c=word.getContext('2d');c.clearRect(0,0,1024,160);c.font='700 128px Archivo,"Arial Black",sans-serif';c.textAlign='center';c.textBaseline='middle';c.fillStyle='#fff';c.fillText('RideComp',512,84,980);tex(word,0)};letters();
let pano=false;const setPano=img=>{tex(img,1);pano=true},setScreen=cv=>tex(cv,2);setScreen(word);

/* matrices, column by column */
const mul=(a,b)=>{const o=new Float32Array(16);for(let c=0;c<4;c++)for(let r=0;r<4;r++)o[c*4+r]=a[r]*b[c*4]+a[4+r]*b[c*4+1]+a[8+r]*b[c*4+2]+a[12+r]*b[c*4+3];return o};
const T=(x,y,z)=>new Float32Array([1,0,0,0,0,1,0,0,0,0,1,0,x,y,z,1]),Sc=(x,y,z)=>new Float32Array([x,0,0,0,0,y,0,0,0,0,z,0,0,0,0,1]);
const RX=a=>{const c=Math.cos(a),s=Math.sin(a);return new Float32Array([1,0,0,0,0,c,s,0,0,-s,c,0,0,0,0,1])},RY=a=>{const c=Math.cos(a),s=Math.sin(a);return new Float32Array([c,0,-s,0,0,1,0,0,s,0,c,0,0,0,0,1])},RZ=a=>{const c=Math.cos(a),s=Math.sin(a);return new Float32Array([c,s,0,0,-s,c,0,0,0,0,1,0,0,0,0,1])};
/* camera: eye, yaw (to the right), pitch (up), roll, focal length and centre in CSS pixels */
function camera(W,H,c){const n=c.near||.04,f=900,P=new Float32Array([2*c.f/W,0,0,0,0,2*c.f/H,0,0,1-2*c.px/W,2*c.py/H-1,(f+n)/(n-f),-1,0,0,2*f*n/(n-f),0]);const R=mul(mul(RZ(-(c.roll||0)),RX(-c.pitch)),RY(c.yaw)),VP=mul(P,mul(R,T(-c.eye[0],-c.eye[1],-c.eye[2])));
  return{VP,R,c,W,H,to:(p,M)=>{let q=[p[0],p[1],-p[2],1];if(M)q=[0,1,2,3].map(r=>M[r]*q[0]+M[4+r]*q[1]+M[8+r]*q[2]+M[12+r]*q[3]);const w=VP[3]*q[0]+VP[7]*q[1]+VP[11]*q[2]+VP[15];return[(VP[0]*q[0]+VP[4]*q[1]+VP[8]*q[2]+VP[12])/w*W/2+W/2,H/2-(VP[1]*q[0]+VP[5]*q[1]+VP[9]*q[2]+VP[13])/w*H/2,w]}}}
const hex=h=>[1,3,5].map(i=>parseInt(h.substr(i,2),16)/255);
const mats=o=>{if(o[1])o={14:o[1],15:o[1],...o};if(o[11])o={16:o[11],...o};const d={0:['#fc6a1e',1],1:['#1b1614',.12],2:['#1d1a1a',.8],3:['#cfc9c6',2],4:['#fff6ee',.6],5:['#fff3dc',1],6:['#c81e12',1],7:['#4b4340',2],8:['#0b0a0b',.5],9:['#ffffff',1],10:['#7a2a08',0],11:['#d9500c',0],12:['#2fa8ff',.7],13:['#0b0a0b',0],14:['#1b1614',.12],15:['#1b1614',.12],16:['#d9500c',0],17:['#b98a55',.12],18:['#d6d0cc',2],...o};return new Float32Array(Object.values(d).flatMap(([h,g])=>[...hex(h),g]))};
const SS=innerWidth<861?1024:2048,sf=gl.createFramebuffer();gl.activeTexture(gl.TEXTURE3);gl.bindTexture(gl.TEXTURE_2D,gl.createTexture());gl.texStorage2D(gl.TEXTURE_2D,1,gl.DEPTH_COMPONENT24,SS,SS);
for(const [k,v] of[[gl.TEXTURE_MIN_FILTER,gl.LINEAR],[gl.TEXTURE_MAG_FILTER,gl.LINEAR],[gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE],[gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE],[gl.TEXTURE_COMPARE_MODE,gl.COMPARE_REF_TO_TEXTURE],[gl.TEXTURE_COMPARE_FUNC,gl.LEQUAL]])gl.texParameteri(gl.TEXTURE_2D,k,v);
gl.bindFramebuffer(gl.FRAMEBUFFER,sf);gl.framebufferTexture2D(gl.FRAMEBUFFER,gl.DEPTH_ATTACHMENT,gl.TEXTURE_2D,gl.getParameter(gl.TEXTURE_BINDING_2D),0);gl.drawBuffers([gl.NONE]);gl.readBuffer(gl.NONE);gl.bindFramebuffer(gl.FRAMEBUFFER,null);
let SM=new Float32Array(16),son=0,VW=0,VH=0,pu=obj.u;
/* the bike as the sun sees it; call it after begin() and before wipe() */
function shadow(sun,M,a,o){const w=nrm(sun),x=nrm(crs([0,1,0],w)),y=crs(w,x),R=1.02,C=[M[12]-.5*M[8]+.5*M[4],M[13]-.5*M[9]+.5*M[5],M[14]-.5*M[10]+.5*M[6]];SM=new Float32Array([x[0]/R,y[0]/R,-w[0]/R,0,x[1]/R,y[1]/R,-w[1]/R,0,x[2]/R,y[2]/R,-w[2]/R,0,-dot(C,x)/R,-dot(C,y)/R,dot(C,w)/R,1]);
  gl.bindFramebuffer(gl.FRAMEBUFFER,sf);gl.viewport(0,0,SS,SS);gl.scissor(0,0,SS,SS);gl.clear(gl.DEPTH_BUFFER_BIT);gl.enable(gl.POLYGON_OFFSET_FILL);gl.polygonOffset(1.5,4);gl.useProgram(shp.p);gl.bindVertexArray(vb);gl.uniformMatrix4fv(shp.u.uVP,false,SM);pu=shp.u;bike(M,a,o);pu=obj.u;gl.disable(gl.POLYGON_OFFSET_FILL);main();son=1}
const shade=u=>{gl.uniformMatrix4fv(u.uSM,false,SM);gl.uniform2f(u.uS,son,2.1/SS);gl.uniform1i(u.uSh,3)};
let D=1;
/* smooth edges: Android smooths inside the GPU's own tile memory at no cost. Elsewhere our own 4x buffer is a fifth faster than the browser's */
let MF=null,mr,mw=0,mh=0;const main=()=>{gl.bindFramebuffer(gl.FRAMEBUFFER,MF);gl.viewport(0,0,VW,VH);gl.scissor(0,0,VW,VH)};
function room(){if(!own||(mw===cv.width&&mh===cv.height))return;mw=cv.width;mh=cv.height;if(!MF){MF=gl.createFramebuffer();mr=[gl.createRenderbuffer(),gl.createRenderbuffer()]}gl.bindFramebuffer(gl.FRAMEBUFFER,MF);
  [[gl.RGBA8,gl.COLOR_ATTACHMENT0],[gl.DEPTH24_STENCIL8,gl.DEPTH_STENCIL_ATTACHMENT]].forEach(([f,a],i)=>{gl.bindRenderbuffer(gl.RENDERBUFFER,mr[i]);gl.renderbufferStorageMultisample(gl.RENDERBUFFER,Math.min(4,gl.getParameter(gl.MAX_SAMPLES)),f,mw,mh);gl.framebufferRenderbuffer(gl.FRAMEBUFFER,a,gl.RENDERBUFFER,mr[i])})}
function done(){if(!MF){gl.invalidateFramebuffer(gl.FRAMEBUFFER,[gl.DEPTH,gl.STENCIL]);return}gl.invalidateFramebuffer(gl.FRAMEBUFFER,[gl.DEPTH_STENCIL_ATTACHMENT]);gl.bindFramebuffer(gl.DRAW_FRAMEBUFFER,null);gl.blitFramebuffer(0,0,VW,VH,0,0,VW,VH,gl.COLOR_BUFFER_BIT,gl.NEAREST)}
/* the drawing buffer grows at once and shrinks after 60 pictures: copying from a buffer that is too big costs time */
let mW=0,mH=0,mN=0;function begin(w,h,d,whole){D=d;son=0;const W=VW=Math.round(w*d),H=VH=Math.round(h*d);if(whole&&hand){if(cv.width!==W||cv.height!==H){cv.width=W;cv.height=H}mN=mW=mH=0}mW=Math.max(mW,W);mH=Math.max(mH,H);if(++mN>60){if(cv.width*cv.height>1.4*mW*mH){cv.width=mW;cv.height=mH}mN=mW=mH=0}if(cv.width<W||cv.height<H){cv.width=Math.max(cv.width,W);cv.height=Math.max(cv.height,H)}room();gl.enable(gl.SCISSOR_TEST);main();gl.clearColor(0,0,0,0);gl.enable(gl.DEPTH_TEST);gl.depthMask(true);gl.enable(gl.BLEND);gl.blendFunc(gl.ONE,gl.ONE_MINUS_SRC_ALPHA);if(!whole)wipe()}
/* start of the picture itself. Shadows come before it: leaving a picture half-way makes the GPU store and reload all of it */
function wipe(){gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT|gl.STENCIL_BUFFER_BIT)}
function show(to){if(hand){done();(to.gx||(to.gx=to.getContext('bitmaprenderer'))).transferFromImageBitmap(cv.transferToImageBitmap());return}
  if(to.width!==VW||to.height!==VH){to.width=VW;to.height=VH}const c=to.getContext('2d');c.clearRect(0,0,VW,VH);copy(c)}
function copy(to,x=0,y=0){done();to.drawImage(cv,0,cv.height-VH,VW,VH,x,y,VW,VH)}
const v3=(l,a)=>gl.uniform3f(l,a[0],a[1],a[2]);
function light(L,cam,al=1){const u=obj.u;gl.useProgram(obj.p);gl.bindVertexArray(vb);gl.uniformMatrix4fv(u.uVP,false,cam.VP);v3(u.uEye,cam.c.eye);v3(u.uSun,nrm(L.sun));v3(u.uSC,L.sc);v3(u.uHi,L.hi);v3(u.uLo,L.lo);v3(u.uFog,L.fog||[0,0,0]);gl.uniform1f(u.uFK,L.fk||0);gl.uniform1f(u.uAl,al);gl.uniform1f(u.uMir,0);gl.uniform1f(u.uGlow,L.glow||0);gl.uniform1i(u.uTx,0);gl.uniform1i(u.uScr,2);shade(u);gl.uniform3f(u.uWat,...(L.wat||[9,0,0]));gl.uniform4fv(u.uMat,L.mats)}
const put=(k,M)=>{gl.uniformMatrix4fv(pu.uM,false,M);gl.drawElements(gl.TRIANGLES,PT[k][1],gl.UNSIGNED_INT,PT[k][0])};
/* a = wheel angle; the crank turns with it through the gear */
function bike(M,a,o={}){const c=a/2.9,cr=mul(M,T(BB[0],BB[1],-BB[2]));put('frame',M);if(!o.nophone)put('phone',M);if(o.screen)put('screen',M);for(const q of[RA,FA])put('wheel',mul(mul(M,T(0,q[1],-q[2])),RX(-a)));put('cassette',mul(mul(M,T(0,RA[1],0)),RX(-a)));put('crank',mul(cr,RX(-c)));
  both(s=>{const y=-s*.172*Math.cos(c),z=s*.172*Math.sin(c);put('pedal',mul(cr,mul(T(s*.108,y,z),Sc(s,1,1))))})}
const hash=n=>{const x=Math.sin(n*127.1)*43758.5453;return x-Math.floor(x)};
/* the road, its trees and the mountain; s = metres ridden. Nearest first, so what is hidden costs nothing: draw the bike before it */
function road(cam,L,s,o){
  const h=Math.atan(cx(s+.5)-cx(s-.5));
  light(L,cam);const G=11,i0=Math.floor(s/G),N=o.far||22;
  for(let i=i0-1;i<i0+N;i++)both(sd=>{const r=hash(i*2+(sd>0?1:0)),d=i*G+r*8-s;if(d<(o.from??-6))return;const near=sd<0&&o.left&&hash(i*8.3)<.62,far=sd<0&&o.left&&!near,l=sd*((far?o.left:near?5.4:o.right||6)+hash(i*3.7+sd)*(far?40:near?12:d>60?34:9)),k=near?.24+.16*hash(i*5.1):.75+.55*hash(i*5.1+sd),q=s+d;if(r>(o.dens??.85))return;const X=cx(q)-cx(s)+l+LANE,Y=hy(q)-hy(s)+bp(l,q),v=cam.to([X,Y+4*k,d]),w=v[2];if(w<-9||w>9&&Math.abs(v[0]-cam.W/2)>cam.W/2+7*cam.c.f/w)return;put(!near&&hash(i*9.3+sd)>.46?'palm':w>130*k?'tree2':w>70*k?'tree1':'tree',mul(T(X,Y,-d),mul(RY(r*6.28),Sc(k,k,k))))});
  for(let i=Math.floor(s/16);i<s/16+7;i++)both(sd=>{const q=i*16,d=q-s;if(d>-3)put('post',T(cx(q)-cx(s)+sd*3.7+LANE,hy(q)-hy(s),-d))});
  {const u=land.u;gl.useProgram(land.p);gl.bindVertexArray(vg);gl.uniformMatrix4fv(u.uVP,false,cam.VP);gl.uniform1f(u.uAt,s);shade(u);v3(u.uEye,cam.c.eye);v3(u.uRoad,L.road);v3(u.uLine,L.line);v3(u.uL1,L.land[0]);v3(u.uL2,L.land[1]);v3(u.uSun,nrm(L.sun));v3(u.uFog,L.fog);gl.uniform1f(u.uFK,L.fk);gl.uniform1f(u.uGlow,L.glow||0);gl.uniform1f(u.uDusk,L.dusk||0);gl.drawElements(gl.TRIANGLES,gi.length,gl.UNSIGNED_INT,0)}
  if(pano){const u=sky.u;gl.useProgram(sky.p);gl.bindVertexArray(v0);gl.depthFunc(gl.LEQUAL);const R=cam.R;gl.uniformMatrix3fv(u.uR,true,new Float32Array([R[0],R[1],R[2],R[4],R[5],R[6],R[8],R[9],R[10]]));gl.uniform4f(u.uC,cam.c.px*D,(cam.H-cam.c.py)*D,cam.c.f*D,0);gl.uniform2f(u.uZ,o.az,o.zoom);v3(u.uSA,L.sky[0]);v3(u.uSB,L.sky[1]);v3(u.uSCc,L.sky[2]);L.ramp.forEach((c,i)=>v3(u['uT'+i],c));v3(u.uSunC,L.sunc);gl.uniform2f(u.uSp,o.sun[0],o.sun[1]);gl.uniform1f(u.uDusk,L.dusk||0);gl.uniform1f(u.uTm,o.t||0);gl.uniform1i(u.uTx,1);gl.drawArrays(gl.TRIANGLES,0,3);gl.depthFunc(gl.LESS)}
  return h}
return{ready,lost:()=>gl.isContextLost(),begin,wipe,copy,show,hand,floor,paste,glow,mark,fade,camera,light,bike,shadow,put,road,haze,keep,setScreen,WB,mats,hex,mul,T,RX,RY,RZ,Sc,PH,P:{BB,RA,FA,CL},add,nrm,gl,cx,hy,letters,setPano,tris:I.length/3,uniMir:v=>gl.uniform1f(obj.u.uMir,v),alpha:v=>gl.uniform1f(obj.u.uAl,v)}})();
