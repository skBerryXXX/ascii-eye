const fsys=require('fs');
const {G,makeSpider,makeMandala,makeNebula,makeWaves,makePortal,makeJelly,makeRain,makeStar}=new Function(fsys.readFileSync(__dirname+'/scenes.js','utf8')+';return {G,makeSpider,makeMandala,makeNebula,makeWaves,makePortal,makeJelly,makeRain,makeStar};')();

const RAMP=' .:-=+*#%@';
const name=process.argv[2];
const W=parseFloat(process.argv[3]||393), H=parseFloat(process.argv[4]||873);
G.t=parseFloat(process.argv[5]||2400);
G.gx=parseFloat(process.argv[6]||0.35); G.gy=parseFloat(process.argv[7]||-0.2);
const density=1.0;

if(name.includes('legs'))globalThis.__legsOnly=true;
if(name.includes('web'))globalThis.__webOnly=true;
const scene = name.startsWith('legs')||name.startsWith('web')?makeSpider():(name==='mandala'?makeMandala():(name==='waves'?makeWaves():(name==='portal'?makePortal():(name==='jelly'?makeJelly():(name==='rain'?makeRain():(name==='star'?makeStar():makeNebula()))))));
const cols=Math.min(260,Math.max(60,Math.round(W/(3.4*density))));
const cw=W/cols, fs=cw/0.6, ch=fs*1.15;
const rows=Math.floor(H/ch), R=W*0.38, cx=W/2, cy=rows*ch/2;
G.vHalf=(H/2)/R;
G.cellU=cw/R; G.cellV=ch/R; G.uHalf=W/(2*R);
for(let i=0;i<10;i++){ G.dt=50; G.t+=50; scene.update(); }

const out=[];
for(let r=0;r<rows;r++){
  const v=((r+.5)*ch-cy)/R;
  let line='';
  for(let c=0;c<cols;c++){
    const u=((c+.5)*cw-cx)/R;
    const b=Math.pow(Math.min(0.999,Math.max(0,scene.shade(u,v))),.85);
    line+=RAMP[(b*RAMP.length)|0];
  }
  out.push(line);
}
fsys.writeFileSync(process.argv[8],JSON.stringify({W,H,cols,rows,cw,ch,fs,lines:out}));
console.log(name,'grid',cols+'x'+rows, scene.sx!==undefined?('spider '+scene.sx.toFixed(2)+','+scene.sy.toFixed(2)):'');
