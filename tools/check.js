const RAMP=' .:-=+*#%@';
let gy=0,o=1,sx=1,ix=0.03,iy=-0.01,pup=0.3;
const hash=(x,y)=>{const n=Math.sin(x*127.1+y*311.7)*43758.5453;return n-Math.floor(n)};
const sm=(a,b,x)=>{x=Math.min(1,Math.max(0,(x-a)/(b-a)));return x*x*(3-2*x)};
const f=Math.fround;
function ref(u,v){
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
const sq=x=>f(x*x);
function port(u,v){
  const s=f(1-f(u*u));
  const sp=s>0?f(Math.pow(s,.85)):0;
  const up=f(f(-.38*f(sp*o))+f(gy*.05));
  const lo=f(.27*f(sp*o));
  if(s>0&&v>up&&v<lo){
    const eu=f(v-up),el=f(lo-v);
    let b=f(.8-f(.42*f(u*u)));
    b=f(b*f(1-f(.65*f(Math.exp(f(-eu*10))))));
    b=f(b*f(1-f(.35*f(Math.exp(f(-el*14))))));
    b=f(b-f(.25*f(f(Math.max(0,f(-u-.7)))*3)));
    if(Math.abs(u)>.45&&f(Math.sin(f(f(u*40)+f(v*90))))*f(Math.sin(f(f(u*70)-f(v*50))))>.85)b=f(b-.1);
    if(Math.abs(u)>.4&&f(Math.sin(f(f(u*55)-f(v*70))))*f(Math.sin(f(f(u*33)+f(v*40))))>.8)b=f(b-.09);
    if(u<-.8)b=Math.max(b,f(.35+f(.3*f(Math.exp(-sq(f(f(u+.9)/.08)))))));
    const dx=f(f(u-ix)/f(.3*sx)),dy=f(f(v-iy)/.3),rr=f(Math.hypot(dx,dy));
    if(rr<1){
      const a=f(Math.atan2(dy,dx));
      const f1=f(.5+f(.5*f(Math.sin(f(f(a*34)+f(4*f(Math.sin(f(f(a*7)+f(rr*5))))))))));
      const f2=f(.5+f(.5*f(Math.sin(f(f(a*61)+f(rr*9))))));
      b=f(f(.2+f(.45*f(f1*f2)))+f(.25*f(Math.exp(-sq(f(f(rr-.55)/.12))))));
      b=f(b+f(.14*f(f(hash(Math.floor(f(a*18)),Math.floor(f(rr*9)))-.5)*sm(.3,.7,rr))));
      b=f(b*f(1-f(.85*sm(.8,1,rr))));
      b=f(b*f(1-f(f(.25*sm(.55,.8,rr))*f(.5+f(.5*f1)))));
      b=f(b*sm(f(pup-.04),f(pup+.05),rr));
      b=f(b*f(1-f(.7*f(Math.exp(f(-eu*10))))));
      const hd=f(Math.hypot(f(u-f(ix-.12)),f(v-f(iy-.12))));
      if(hd<.055)b=1;else b=f(b+f(.5*f(Math.exp(-sq(f(hd/.1))))));
      b=f(b+f(.18*f(Math.exp(-sq(f(f(Math.hypot(f(u-f(ix+.09)),f(v-f(iy+.1))))/.08))))));
    }
    return b;
  }
  const d=s>0?(v<up?f(up-v):f(v-lo)):f(Math.hypot(f(Math.abs(u)-1),v));
  let b=0;
  if(d<.03&&Math.abs(u)<1.02)b=.8;
  if(v>lo&&s>0&&d>=.03&&d<.065)b=.38;
  if(v<up&&s>0&&d>=.03&&d<.055)b=Math.max(b,.5);
  if(v>lo&&s>.05&&d<.09){let k2=f(f(u+f(f(v-lo)*f(.4*u)))*34);k2=f(k2-Math.floor(k2));if(k2<.22&&d>.03)b=Math.max(b,f(.45*f(1-f(d/.09))));}
  if(v<up&&s>.02&&d<.2){
    let k=f(f(u-f(f(up-v)*f(.7*u)))*26);k=f(k-Math.floor(k));
    const len=f(.08+f(.1*f(Math.sqrt(sp))));
    if(d<len&&k<.3)b=Math.max(b,f(f(.75*f(1-f(d/len)))+.2));
  }
  return b;
}
let maxd=0,mis=0,tot=0;
for(let vi=-1.3;vi<=1.3;vi+=0.013){
  for(let ui=-1.3;ui<=1.3;ui+=0.013){
    const u=f(ui),v=f(vi);
    const a=ref(u,v),b=port(u,v);
    maxd=Math.max(maxd,Math.abs(a-b));
    const ia=RAMP[Math.min(9,Math.max(0,Math.floor(Math.pow(Math.min(.999,Math.max(0,a)),.85)*10)))];
    const ib=RAMP[Math.min(9,Math.max(0,Math.floor(Math.pow(Math.min(.999,Math.max(0,b)),.85)*10)))];
    tot++; if(ia!==ib)mis++;
  }
}
console.log('max shade diff:',maxd.toFixed(6),' char mismatches:',mis,'/',tot,(100*mis/tot).toFixed(3)+'%');
