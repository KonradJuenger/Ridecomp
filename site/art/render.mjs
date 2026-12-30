// node site/art/render.mjs <work folder>: draws every picture named in jobs.json as a png in that folder.
// The bike comes from the page's own 3D engine (site/bike.js), at a much higher quality than the page uses.
import {execFileSync} from 'node:child_process';import fs from 'node:fs';import http from 'node:http';import path from 'node:path';
import {open,sleep} from './cdp.mjs';
const here=import.meta.dirname,out=path.resolve(process.argv[2]),jobs=JSON.parse(fs.readFileSync(path.join(out,'jobs.json')));
execFileSync('python3',[path.join(here,'../build.py'),out]);let page=fs.readFileSync(path.join(out,'index.html'),'utf8');
const swap=(a,b)=>{if(page.split(a).length!==2)throw Error('not found once: '+a);page=page.replace(a,()=>b)};
swap('const HQ=innerWidth<861?1.25:2.2,','const HQ=4,');swap('const SS=innerWidth<861?1024:2048,','const SS=8192,');swap('/* roadmap: puts','start3d();/* roadmap: puts');swap('}\nstart3d();',fs.readFileSync(path.join(here,'bike-art.js'),'utf8')+'}\nstart3d();');
const server=http.createServer((q,r)=>{const f={'/':page,'/rider':fs.readFileSync(path.join(here,'rider.html'))}[q.url];r.writeHead(f?200:404,{'content-type':'text/html; charset=utf-8'});r.end(f)}).listen(0,'127.0.0.1');await new Promise(r=>server.once('listening',r));
const b=await open(['--window-size=1500,1000']),url=`http://127.0.0.1:${server.address().port}/`,save=(n,u)=>{fs.writeFileSync(path.join(out,n+'.png'),Buffer.from(u.split(',')[1],'base64'));console.log(n)};
const until=async x=>{for(let i=0;i<80;i++){if(await b.ev(x))return;await sleep(300)}throw Error('waited too long for '+x)};
await b.send('Emulation.setDeviceMetricsOverride',{width:1440,height:900,deviceScaleFactor:1,mobile:false});await b.send('Emulation.setEmulatedMedia',{features:[{name:'prefers-reduced-motion',value:'reduce'}]});
await b.send('Page.navigate',{url});await until('!!window.__ready&&__ready()');await sleep(1200);for(const [n,o] of Object.entries(jobs.bike))save(n,await b.ev(`__art(${JSON.stringify(o)})`));
await b.send('Page.navigate',{url:url+'rider'});await until('window.ready||window.fail||0');const bad=await b.ev('window.fail||""');if(bad)throw Error(bad);for(const [n,o] of Object.entries(jobs.rider))save(n,JSON.parse(await b.ev(`shot(${JSON.stringify(o)})`)).png);
await b.close();server.close();process.exit(0);
