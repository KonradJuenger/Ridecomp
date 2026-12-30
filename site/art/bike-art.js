/* added to the 3D scene by render.mjs: draws chosen parts of the bike from any side, on a clear background */
window.__ready=()=>!!M&&GX.ready();
window.__art=o=>{const {W,H,D,tg,yaw,el,d,ppm,px,py,parts:P}=o,I=GX.T(0,0,0),{BB,RA,FA}=GX.P,crank=GX.mul(I,GX.T(BB[0],BB[1],-BB[2]));Q=1;
  const cam=GX.camera(W,H,{eye:orbit(tg,yaw,el,d),yaw:-yaw,pitch:-el,f:ppm*d,px,py,near:.05}),L={...STUDIO,sun:[.55,.75,.4],mats:GX.mats({1:['#2a2422',.2],2:['#262120',1]})};
  const c=document.createElement('canvas');c.width=Math.round(W*D);c.height=Math.round(H*D);const x=c.getContext('2d',{willReadFrequently:true});
  const one=a=>{GX.begin(W,H,D,1);if(!o.noshadow)GX.shadow(L.sun,I,a);GX.wipe();GX.light(L,cam);
    for(const n of['frame','phone','screen'])if(P.includes(n))GX.put(n,I);
    for(const [k,q] of[['rear',RA],['front',FA]])if(P.includes(k))GX.put('wheel',GX.mul(GX.mul(I,GX.T(0,q[1],-q[2])),GX.RX(-a)));
    if(P.includes('rear')||P.includes('cassette'))GX.put('cassette',GX.mul(GX.mul(I,GX.T(0,RA[1],0)),GX.RX(-a)));
    if(P.includes('crank'))GX.put('crank',crank);if(P.includes('pedal'))GX.put('pedal',GX.mul(crank,GX.T(.108,0,0)));
    x.clearRect(0,0,c.width,c.height);GX.copy(x)};
  /* avg: the mean of many turns of the wheel is the blurred wheel */
  const N=o.avg||1;if(N>1){let S=null;for(let i=0;i<N;i++){one(i/N*6.28318);const q=x.getImageData(0,0,c.width,c.height).data;S=S||new Float32Array(q.length);for(let j=0;j<q.length;j+=4){const al=q[j+3];S[j]+=q[j]*al;S[j+1]+=q[j+1]*al;S[j+2]+=q[j+2]*al;S[j+3]+=al}}
    const r=x.createImageData(c.width,c.height);for(let j=0;j<S.length;j+=4){const al=S[j+3]||1;r.data[j]=S[j]/al;r.data[j+1]=S[j+1]/al;r.data[j+2]=S[j+2]/al;r.data[j+3]=S[j+3]/N}x.putImageData(r,0,0)}else one(o.a||0);
  return c.toDataURL('image/png')};
