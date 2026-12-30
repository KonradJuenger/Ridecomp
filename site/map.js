/* everything that moves draws the same real map: roads around Kaliurang, one loop, its elevations */
let M=null; // {w:[[{p,cx,cy,r}]], r:Float32Array, cum, len, z}
const at=s=>{const {r,cum,len}=M;s=((s%len)+len)%len;let a=0,b=cum.length-1;while(b-a>1){const m=a+b>>1;cum[m]<=s?a=m:b=m}const f=(s-cum[a])/((cum[b]-cum[a])||1);return[r[a*2]+(r[b*2]-r[a*2])*f,r[a*2+1]+(r[b*2+1]-r[a*2+1])*f]};
const ele=s=>{const z=M.z,n=z.length-1,u=Math.max(0,Math.min(.99999,s/M.len))*n,i=u|0;return{e:z[i]+(z[i+1]-z[i])*(u-i),g:(z[i+1]-z[i])/(M.len/n)*100}};
const speed=g=>Math.max(9,Math.min(46,25-g*2.1));

/* world metres -> screen: turned to the heading, tilted away from the viewer */
function draw(cv,cam,pal,o){
  const c=cv.getContext('2d'),D=Math.min(devicePixelRatio||1,2)*(cv===m2?Q:1),W=cv.clientWidth,H=cv.clientHeight;
  if(cv.width!==Math.round(W*D)||cv.height!==Math.round(H*D)){cv.width=Math.round(W*D);cv.height=Math.round(H*D)}
  c.setTransform(D,0,0,D,0,0);c.fillStyle=pal.bg;c.fillRect(0,0,W,H);if(!M)return null;
  const co=Math.cos(cam.h),si=Math.sin(cam.h),ct=Math.cos(cam.t),st=Math.sin(cam.t),F=900,k=cam.k;
  let X=0,Y=0,Z=1,ok=false;const pr=(x,y)=>{const dx=x-cam.x,dy=y-cam.y,a=(dx*co-dy*si)*k,b=(dx*si+dy*co)*k,q=F+b*st;ok=q>140;if(!ok)return;const s=Z=F/q;X=o[0]+a*s;Y=o[1]-b*ct*s};
  const line=(p,from=0,to=p.length)=>{let pen=false;for(let i=from;i<to;i+=2){pr(p[i],p[i+1]);if(!ok){pen=false;continue}pen?c.lineTo(X,Y):c.moveTo(X,Y);pen=true}};
  c.lineJoin='round';c.lineCap='round';const far=2300/Math.sqrt(k/.5),z=Math.pow(k/.55,.6);
  for(const cl of[3,2,1,0]){const near=[],away=[];for(const w of M.w[cl]){const dx=w.cx-cam.x,dy=w.cy-cam.y,b=dx*si+dy*co;if(Math.hypot(dx,dy)-w.r>far*1.5)continue;(b>620/k*.55?away:near).push(w)}
    for(const [set,f] of[[away,.6],[near,1]]){if(!set.length)continue;c.beginPath();for(const w of set)line(w.p);c.strokeStyle=pal.w[cl];c.lineWidth=[8,4.6,1.8,4][cl]*f*z;c.stroke()}}
  const seg=(s0,s1,col,wd)=>{c.strokeStyle=col;const n=Math.max(2,Math.ceil((s1-s0)/24));let pen=false;c.beginPath();for(let i=0;i<=n;i++){const p=at(s0+(s1-s0)*i/n);pr(p[0],p[1]);if(!ok){pen=false;continue}pen?c.lineTo(X,Y):c.moveTo(X,Y);pen=true;if(i%6===5||i===n){c.lineWidth=wd*z*Math.max(.28,Math.min(1.5,Z));c.stroke();c.beginPath();c.moveTo(X,Y)}}};
  const dot=(s,r,fill,ring)=>{const p=at(s);pr(p[0],p[1]);if(!ok)return null;c.beginPath();c.arc(X,Y,r,0,7);c.fillStyle=fill;c.fill();c.lineWidth=r*.42;c.strokeStyle=ring;c.stroke();return[X,Y]};
  return{c,seg,dot,W,H};
}
const BL={bg:'#2fa8ff',w:['#1183dc','#1c92ea','#279df5','#259cf3']}, DK={bg:'#0e0e10',w:['#77777f','#45454c','#2a2a2f','#12324d']};
const ease=u=>1-Math.pow(1-u,4), lerp=(a,b,u)=>a+(b-a)*u;
let hd={};const heading=(id,s,look,dt)=>{const a=at(s-look*.4),b=at(s+look),h=Math.atan2(b[0]-a[0],b[1]-a[1]);if(hd[id]===undefined||!dt)return hd[id]=h;let d=h-hd[id];d=Math.atan2(Math.sin(d),Math.cos(d));return hd[id]+=d*Math.min(1,dt*1.5)};

const m2=$('m2');let Q=1;
{const j=JSON.parse($('geo').textContent);
  const w=j.w.map(c=>c.map(f=>{const p=new Float32Array(f.length);let x=0,y=0,a=1e9,b=-1e9,e=1e9,g=-1e9;for(let i=0;i<f.length;i+=2){x+=f[i];y+=f[i+1];p[i]=x;p[i+1]=y;a=Math.min(a,x);b=Math.max(b,x);e=Math.min(e,y);g=Math.max(g,y)}return{p,cx:(a+b)/2,cy:(e+g)/2,r:Math.hypot(b-a,g-e)/2}}));
  const r=Float32Array.from(j.r),cum=[0];for(let i=2;i<r.length;i+=2)cum.push(cum.at(-1)+Math.hypot(r[i]-r[i-2],r[i+1]-r[i-1]));
  M={w,r,cum,len:cum.at(-1),z:j.z};}

