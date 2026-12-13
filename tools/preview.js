const RAMP=' .:-=+*#%@';
const f=Math.fround;
let gy=0,o=1,sx=1,ix=0.05,iy=0.02,pup=0.3;
const hash=(x,y)=>{const n=Math.sin(x*127.1+y*311.7)*43758.5453;return n-Math.floor(n)};
const sm=(a,b,x)=>{x=Math.min(1,Math.max(0,(x-a)/(b-a)));return x*x*(3-2*x)};
function shade(u,v){
  const s=1-u*u,sp=s>0?Math.pow(s,.85):0;
  const up=-.38*sp*o+gy*.05,lo=.27*sp*o;
  let b;
  if(s>0&&v>up&&v<lo){
    const eu=v-up,el=lo-v;
    b=.8-.42*u*u;
    b*=1-.65*Math.exp(-eu*10);b*=1-.35*Math.exp(-el*14);
    b-=.25*Math.max(0,-u-.7)*3;
    if(Math.abs(u)>.45&&Math.sin(u*40+v*90)*Math.sin(u*70-v*50)>.85)b-=.1;
    if(Math.abs(u)>.4&&Math.sin(u*55-v*70)*Math.sin(u*33+v*40)>.8)b-=.09;
    if(u<-.8)b=Math.max(b,.35+.3*Math.exp(-Math.pow((u+.9)/.08,2)));
    const dx=(u-ix)/(.3*sx),dy=(v-iy)/.3,rr=Math.hypot(dx,dy);
    if(rr<1){
      const a=Math.atan2(dy,dx);
      const f1=.5+.5*Math.sin(a*34+4*Math.sin(a*7+rr*5)),f2=.5+.5*Math.sin(a*61+rr*9);
      b=.2+.45*f1*f2+.25*Math.exp(-Math.pow((rr-.55)/.12,2));
      b+=.14*(hash(Math.floor(a*18),Math.floor(rr*9))-.5)*sm(.3,.7,rr);b*=1-.85*sm(.8,1,rr);b*=1-.25*sm(.55,.8,rr)*(.5+.5*f1);
      b*=sm(pup-.04,pup+.05,rr);
      b*=1-.7*Math.exp(-eu*10);
      const hd=Math.hypot(u-(ix-.12),v-(iy-.12));
      if(hd<.055)b=1;else b+=.5*Math.exp(-Math.pow(hd/.1,2));
      b+=.18*Math.exp(-Math.pow(Math.hypot(u-(ix+.09),v-(iy+.1))/.08,2));
    }
    return b;
  }
  const d=s>0?(v<up?up-v:v-lo):Math.hypot(Math.abs(u)-1,v);
  b=0;
  if(d<.03&&Math.abs(u)<1.02)b=.8;
  if(v>lo&&s>0&&d>=.03&&d<.065)b=.38;
  if(v<up&&s>0&&d>=.03&&d<.055)b=Math.max(b,.5);
  if(v>lo&&s>.05&&d<.09){let k2=(u+(v-lo)*.4*u)*34;k2-=Math.floor(k2);if(k2<.22&&d>.03)b=Math.max(b,.45*(1-d/.09));}
  if(v<up&&s>.02&&d<.2){
    let k=(u-(up-v)*.7*u)*26;k-=Math.floor(k);
    const len=.08+.1*Math.sqrt(sp);
    if(d<len&&k<.3)b=Math.max(b,.75*(1-d/len)+.2);
  }
  return b;
}
const W=parseFloat(process.argv[3]||1080), H=parseFloat(process.argv[4]||2400);
let cols=Math.max(90,Math.min(260,Math.round(W/3.4)));
const cw=W/cols, fs=cw/.6, ch=fs*1.15;
const rows=Math.floor(H/ch), R=W*0.38, cx=W/2, cy=rows*ch/2;
const out=[];
for(let r=0;r<rows;r++){
  const v=((r+.5)*ch-cy)/R;
  let line='';
  for(let c=0;c<cols;c++){
    const u=((c+.5)*cw-cx)/R;
    const b=Math.pow(Math.max(0,Math.min(.999,shade(u,v))),.85);
    line+=RAMP[(b*RAMP.length)|0];
  }
  out.push({r,v,line});
}
require('fs').writeFileSync(process.argv[2],JSON.stringify({cols,rows,cw,fs,ch,W,H,lines:out.map(o=>o.line)}));
console.log('grid',cols,'x',rows,'font',fs.toFixed(2),'cell',cw.toFixed(2),'x',ch.toFixed(2));
