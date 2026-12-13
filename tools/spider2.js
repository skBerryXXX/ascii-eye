const clamp=(x,a,b)=>Math.min(b,Math.max(a,x));
const sm=(a,b,x)=>{x=clamp((x-a)/(b-a),0,1);return x*x*(3-2*x)};
const hash=(x,y)=>{const n=Math.sin(x*127.1+y*311.7)*43758.5453;return n-Math.floor(n)};
const g=(d,s)=>Math.exp(-(d*d)/(s*s));
function segDist(px,py,ax,ay,bx,by){
  const vx=bx-ax, vy=by-ay, wx=px-ax, wy=py-ay;
  const L=vx*vx+vy*vy;
  let t = L>1e-9 ? (wx*vx+wy*vy)/L : 0; t=clamp(t,0,1);
  return Math.hypot(px-(ax+vx*t), py-(ay+vy*t));
}
const G={t:0,dt:16.7,gx:0,gy:0,vHalf:1.9,uHalf:1.6,cellU:0.023,cellV:0.05};

function makeSpider(){
  const S={sx:0.03,sy:0.02,heading:-2.0,phase:0,speed:0};
  const R=1.58, SPOKES=12, ROT=0.26, R0=0.22, TURNS=6;
  const BB=Math.log(R/R0)/(2*Math.PI*TURNS);
  const LEG=[0.34,0.96,1.86,2.44];

  S.update=function(){
    let tx=G.gx*0.70, ty=G.gy*0.70;
    if(Math.abs(G.gx)+Math.abs(G.gy)<0.06){
      tx+=0.10*Math.sin(G.t/4700);
      ty+=0.08*Math.sin(G.t/6200+1.3);
    }
    const tr=Math.hypot(tx,ty);
    const k=tr>0.86?0.86/tr:1;
    tx*=k; ty*=k;
    const dx=tx-S.sx, dy=ty-S.sy, dist=Math.hypot(dx,dy);
    const step=Math.min(1,G.dt/1000);
    const sp=Math.min(0.5,dist*1.5)*0.9*step;
    if(dist>0.008){
      const ux=dx/dist, uy=dy/dist;
      S.sx+=ux*sp; S.sy+=uy*sp;
      let d=Math.atan2(uy,ux)-S.heading;
      while(d>Math.PI)d-=2*Math.PI;
      while(d<-Math.PI)d+=2*Math.PI;
      S.heading+=d*Math.min(1,3.5*step);
      S.speed=sp/Math.max(step,1e-4);
    } else S.speed*=0.9;
    S.phase+=S.speed*24*step;
  };

  function web(u,v){
    const t=G.t;
    const r=Math.hypot(u,v);
    if(r>R*1.05) return 0;
    const sway=0.020*Math.sin(t/2300)+0.009*Math.sin(t/1050);
    const a=Math.atan2(v,u)+ROT+sway;
    const stepA=2*Math.PI/SPOKES;
    let f=a/stepA; f-=Math.floor(f);
    const sag=Math.sin(f*Math.PI);

    const arc=Math.min(f,1-f)*stepA*r;
    let b=0.26*g(arc,1.05*G.cellV)*(1-0.12*r/R);

    const lnr=Math.log(Math.max(r,1e-4)/R0);
    const kk=Math.round(lnr/BB - a/(2*Math.PI));
    const rk=R0*Math.exp(BB*(a+2*Math.PI*kk))-0.020*sag;
    if(rk>R0*1.25&&rk<R){
      const d=Math.abs(r-rk)/Math.sqrt(1+BB*BB);
      const shimmer=0.82+0.18*Math.sin(a*5.5+t/2600);
      b=Math.max(b,0.22*g(d,1.00*G.cellV)*shimmer*(1-0.14*rk/R));
    }

    if(r>R*0.94&&r<R*1.18){
      const an=0.5+0.5*Math.cos(a*6+0.7);
      if(an>0.88){
        const fade=1-sm(R*0.99,R*1.18,r);
        b=Math.max(b,0.24*fade*Math.pow((an-0.88)/0.12,2));
      }
    }

    for(let i=0;i<4;i++){
      const ai=ROT+hash(i,3.1)*6.283;
      const ri=R0+0.30+(R-R0-0.36)*hash(i,7.7);
      if(Math.abs(r-ri)>0.10) continue;
      let da=a-ai; da=da-2*Math.PI*Math.round(da/(2*Math.PI));
      const d2=Math.hypot(Math.abs(da)*ri,r-ri);
      b=Math.max(b,0.95*g(d2,0.95*G.cellV));
    }
    return b;
  }

  function spider(u,v,out){
    const bx=u-S.sx, by=v-S.sy;
    if(Math.abs(bx)>1.05||Math.abs(by)>1.05){ out[0]=0; out[1]=0; return; }
    const ch=Math.cos(S.heading), sh=Math.sin(S.heading);
    const fx=bx*ch+by*sh, fy=-bx*sh+by*ch;
    const sigL=1.45*G.cellV;

    let b=0, m=0;
    for(let i=0;i<4;i++){
      for(let q=0;q<2;q++){
        const side=q===0?1:-1;
        const front=i<2;
        const sw=0.09*Math.sin(S.phase+i*1.9+(side>0?0:Math.PI));
        const a1=side*LEG[i]+sw;
        const fem=(front?0.30:0.25)+0.014*Math.cos(S.phase+i*1.6);
        const tib=(front?0.25:0.21)+0.016*Math.sin(S.phase+i*2.4);
        const ax0=Math.cos(a1)*0.075, ay0=Math.sin(a1)*0.075;
        const ex=ax0+Math.cos(a1)*fem, ey=ay0+Math.sin(a1)*fem;
        const a2=a1-side*(front?1.05:0.85);
        const hx=ex+Math.cos(a2)*tib, hy=ey+Math.sin(a2)*tib;
        const d=Math.min(segDist(fx,fy,ax0,ay0,ex,ey),segDist(fx,fy,ex,ey,hx,hy));
        b=Math.max(b,0.62*g(d,sigL));
        m=Math.max(m,g(d,sigL*1.4));
        const kd=Math.hypot(fx-ex,fy-ey);
        if(kd<0.08){
          b=Math.max(b,0.78*g(kd,0.055));
          m=Math.max(m,g(kd,0.08));
        }
      }
    }

    const ccx=0.02, crx=0.135, cry=0.110;
    const qh=(fx-ccx)*(fx-ccx)/(crx*crx)+fy*fy/(cry*cry);
    if(qh<1.6){
      let cb=0.34+0.08*(1-Math.min(1,qh));
      cb=Math.max(cb,0.50*Math.exp(-Math.pow((qh-0.80)/0.12,2)));
      b=Math.max(b,cb);
      m=Math.max(m,1-Math.max(0,qh-1.02));
    }

    const acx=0.33, arx=0.250, ary=0.235;
    const q=(fx-acx)*(fx-acx)/(arx*arx)+fy*fy/(ary*ary);
    if(q<1.7){
      let ab=0.34+0.08*(1-Math.min(1,q));
      const ax=(fx-acx)/arx, ay=fy/ary;
      if(Math.abs(ax)<0.96){
        const w=0.10+0.58*(Math.abs(ax)/0.96);
        const hg=(1-sm(w*0.70,w,Math.abs(ay)))*sm(0.03,0.12,Math.abs(ax))*sm(0.03,0.12,1-Math.abs(ax));
        ab=Math.max(ab,0.28+0.44*hg);
      }
      ab=Math.max(ab,0.44*Math.exp(-Math.pow((q-0.90)/0.09,2)));
      const sp2=Math.hypot(fx-(acx-0.10),fy+0.125);
      ab=Math.max(ab,0.86*g(sp2,0.070));
      b=Math.max(b,ab);
      m=Math.max(m,1-Math.max(0,q-1.02));
    }

    for(let e=0;e<4;e++){
      const ex2=ccx-0.085+0.014*e;
      const ey2=(e%2===0?-1:1)*(0.020+0.012*Math.floor(e/2));
      const d=Math.hypot((fx-ex2)/0.9,fy-ey2);
      b=Math.max(b,0.95*g(d,0.024));
    }

    out[0]=b; out[1]=m;
  }

  const sp=[0,0];
  S.shade=function(u,v){
    const w=web(u,v);
    spider(u,v,sp);
    const m=clamp(sp[1],0,1);
    return w*(1-m)+sp[0]*m;
  };
  return S;
}

const RAMP=' .:-=+*#%@';
const W=parseFloat(process.argv[2]||393), H=parseFloat(process.argv[3]||873);
G.t=parseFloat(process.argv[4]||3200);
G.gx=parseFloat(process.argv[5]||0.0); G.gy=parseFloat(process.argv[6]||0.0);
const cols=Math.min(260,Math.max(60,Math.round(W/3.4)));
const cw=W/cols, fs=cw/0.6, ch=fs*1.15;
const rows=Math.floor(H/ch), rad=W*0.38, cx=W/2, cy=rows*ch/2;
G.vHalf=(H/2)/rad; G.uHalf=W/(2*rad); G.cellU=cw/rad; G.cellV=ch/rad;
const S=makeSpider();
for(let i=0;i<12;i++){ G.dt=50; G.t+=50; S.update(); }
const lines=[];
for(let r=0;r<rows;r++){
  const v=((r+.5)*ch-cy)/rad;
  let s='';
  for(let c=0;c<cols;c++){
    const u=((c+.5)*cw-cx)/rad;
    const b=Math.pow(clamp(S.shade(u,v),0,0.999),0.85);
    s+=RAMP[(b*RAMP.length)|0];
  }
  lines.push(s);
}
require('fs').writeFileSync(process.argv[7]||'widow.json', JSON.stringify({W,H,cols,rows,cw,ch,fs,lines}));
console.log('widow', cols+'x'+rows, 'at', S.sx.toFixed(2)+','+S.sy.toFixed(2), 'heading', (S.heading%(2*Math.PI)).toFixed(2));
