import {spawn} from 'node:child_process';import fs from 'node:fs';import os from 'node:os';import path from 'node:path';
/* drives a headless browser. BROWSER=path picks another one than Brave */
const APP=process.env.BROWSER||'/Applications/Brave Browser.app/Contents/MacOS/Brave Browser';
export async function open(flags=[]){const prof=fs.mkdtempSync(path.join(os.tmpdir(),'brv-'));
const p=spawn(APP,['--headless=new','--remote-debugging-port=0','--user-data-dir='+prof,'--no-first-run','--hide-scrollbars','--window-size=600,1100',...flags,'about:blank'],{stdio:['ignore','ignore','pipe']});
const u=await new Promise(r=>{let b='';p.stderr.on('data',d=>{b+=d;const m=/ws:\/\/\S+/.exec(b);if(m)r(m[0])})});const port=new URL(u).port;let tab;
for(let i=0;i<50&&!tab;i++){tab=(await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(t=>t.type==='page');if(!tab)await sleep(100)}
const ws=new WebSocket(tab.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);let id=0;const w={};
ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)w[m.id](m)};
const send=(method,params={})=>new Promise((r,j)=>{w[++id]=m=>m.error?j(new Error(method+': '+m.error.message)):r(m.result);ws.send(JSON.stringify({id,method,params}))});
const ev=async x=>{const r=await send('Runtime.evaluate',{expression:x,returnByValue:true,awaitPromise:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description);return r.result.value};
await send('Page.enable');await send('Runtime.enable');await send('Emulation.setDeviceMetricsOverride',{width:390,height:844,deviceScaleFactor:2,mobile:true});await send('Emulation.setTouchEmulationEnabled',{enabled:true});
await send('Emulation.setUserAgentOverride',{userAgent:'Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36',acceptLanguage:'id-ID'});
const shot=async f=>fs.writeFileSync(f,Buffer.from((await send('Page.captureScreenshot',{format:'jpeg',quality:75})).data,'base64'));
return{send,ev,shot,close:async()=>{ws.close();p.kill();await new Promise(r=>p.once('exit',r));fs.rmSync(prof,{recursive:true,force:true,maxRetries:5,retryDelay:200})}}}
export const sleep=ms=>new Promise(r=>setTimeout(r,ms));
