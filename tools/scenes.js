const clamp=(x,a,b)=>Math.min(b,Math.max(a,x));
const sm=(a,b,x)=>{x=clamp((x-a)/(b-a),0,1);return x*x*(3-2*x)};
const hash=(x,y)=>{const n=Math.sin(x*127.1+y*311.7)*43758.5453;return n-Math.floor(n)};
function segDist(px,py,ax,ay,bx,by){
  const vx=bx-ax, vy=by-ay, wx=px-ax, wy=py-ay;
  const L=vx*vx+vy*vy;
  let t = L>1e-9 ? (wx*vx+wy*vy)/L : 0; t=clamp(t,0,1);
  return Math.hypot(px-(ax+vx*t), py-(ay+vy*t));
}
const G={t:0,dt:16.7,gx:0,gy:0,vHalf:1.9,cellU:0.023,cellV:0.05};

/* ---------------- spider on a web ---------------- */
function makeSpider(){
  const S={sx:0,sy:0,heading:1.2,phase:0,speed:0};
  const NW=10, ROT=0.314, R=1.55;
  const gauss=(d,sig)=>Math.exp(-(d*d)/(sig*sig));

  S.update=function(){
    let tx=G.gx*0.80, ty=G.gy*0.80;
    if(Math.abs(G.gx)+Math.abs(G.gy)<0.06){
      tx+=0.10*Math.sin(G.t/4600);
      ty+=0.08*Math.sin(G.t/6100+1.3);
    }
    const tr=Math.hypot(tx,ty);
    const k=tr>0.95?0.95/tr:1;
    tx*=k; ty*=k;
    const dx=tx-S.sx, dy=ty-S.sy, dist=Math.hypot(dx,dy);
    const step=Math.min(1,G.dt/1000);
    const sp=Math.min(0.5,dist*1.6)*0.9*step;
    if(dist>0.008){
      const ux=dx/dist, uy=dy/dist;
      S.sx+=ux*sp; S.sy+=uy*sp;
      let d=Math.atan2(uy,ux)-S.heading;
      while(d>Math.PI)d-=2*Math.PI;
      while(d<-Math.PI)d+=2*Math.PI;
      S.heading+=d*Math.min(1,4*step);
      S.speed=sp/Math.max(step,1e-4);
    } else S.speed*=0.9;
    S.phase+=S.speed*26*step;
  };

  function web(u,v){
    const r=Math.hypot(u,v);
    if(r>R*1.02) return 0;
    const sway=0.02*Math.sin(G.t/2100)+0.01*Math.sin(G.t/900);
    const a=Math.atan2(v,u)+ROT+sway;
    const stepA=2*Math.PI/NW;
    let f=a/stepA; f-=Math.floor(f);
    const spokeDist=Math.min(f,1-f)*stepA*r;
    let b=0.40*gauss(spokeDist,0.62*G.cellV)*(1-0.18*r);
    const rings=4;
    const ringPos=(r/R)*rings;
    const ringDist=Math.abs(ringPos-Math.round(ringPos))/rings*R;
    if(r>0.17){
      b=Math.max(b,0.34*gauss(ringDist,0.58*G.cellV)*(1-0.16*r));
    }
    return b;
  }

  function spider(u,v,out){
    const bx=u-S.sx, by=v-S.sy;
    if(Math.abs(bx)>0.95||Math.abs(by)>0.95){ out[0]=0; out[1]=0; return; }
    const ch=Math.cos(S.heading), sh=Math.sin(S.heading);
    const fx=bx*ch+by*sh, fy=-bx*sh+by*ch;
    const sigL=0.78*G.cellV;
    let b=0, m=0;
    for(let i=0;i<4;i++){
      for(let q2=0;q2<2;q2++){
        const side=q2===0?1:-1;
        const sw=0.15*Math.sin(S.phase+i*1.9+(side>0?0:Math.PI));
        const a1=side*(0.42+i*0.56)+sw;
        const l1=0.30+0.05*(i<2?1:0)+0.03*Math.cos(S.phase+i*1.6);
        const ax=Math.cos(a1)*0.06, ay=Math.sin(a1)*0.06;
        const ex=ax+Math.cos(a1)*l1, ey=ay+Math.sin(a1)*l1;
        const a2=a1-side*0.16;
        const l2=0.25+0.04*(i<2?1:0)+0.03*Math.sin(S.phase+i*2.4);
        const hx=ex+Math.cos(a2)*l2, hy=ey+Math.sin(a2)*l2;
        const d=Math.min(segDist(fx,fy,ax,ay,ex,ey),segDist(fx,fy,ex,ey,hx,hy));
        const g=gauss(d,sigL);
        b=Math.max(b,0.62*g+0.30*gauss(d,sigL*2.6));
        m=Math.max(m,gauss(d,sigL*1.5));
        const kd=Math.hypot(fx-ex,fy-ey);
        if(kd<0.06){ b=Math.max(b,0.80*gauss(kd,0.045)); m=Math.max(m,0.9*gauss(kd,0.06)); }
      }
    }
    for(let pi=0;pi<2;pi++){
      const sd=pi===0?1:-1;
      const pa=-0.34*sd+0.05*Math.sin(S.phase*0.9+pi);
      const pax=Math.cos(pa)*0.10, pay=Math.sin(pa)*0.10;
      const pex=Math.cos(pa-0.40*sd)*0.25, pey=Math.sin(pa-0.40*sd)*0.25;
      const pd=segDist(fx,fy,pax,pay,pex,pey);
      b=Math.max(b,0.58*gauss(pd,sigL*0.9));
      m=Math.max(m,gauss(pd,sigL*1.4));
    }
    const abx=fx+0.125, q=(abx/0.170)**2+(fy/0.118)**2;
    if(q<2.2){
      const core=Math.exp(-q*1.6);
      const rim=Math.exp(-Math.pow((q-0.80)/0.28,2));
      b=Math.max(b,0.20+0.55*core+0.42*rim);
      m=Math.max(m,1-Math.max(0,q-1.05));
    }
    const qh=((fx-0.05)/0.082)**2+(fy/0.068)**2;
    if(qh<1.8){
      const core2=Math.exp(-qh*1.5);
      b=Math.max(b,0.30+0.52*core2);
      m=Math.max(m,1-Math.max(0,qh-0.95));
    }
    const ed=Math.hypot(fx-0.09,fy+0.035);
    b=Math.max(b,0.95*gauss(ed,0.028));
    m=Math.max(m,0.9*gauss(ed,0.035));
    out[0]=b; out[1]=m;
  }

  const sp=[0,0];
  S.shade=function(u,v){
    if(globalThis.__legsOnly){ spider(u,v,sp); return sp[0]; }
    if(globalThis.__webOnly) return web(u,v);
    const w=web(u,v);
    spider(u,v,sp);
    const m=Math.min(1,Math.max(0,sp[1]));
    return w*(1-m)+sp[0]*m;
  };
  return S;
}

/* ---------------- mandala ---------------- */
function makeMandala(){
  const M={rot:0,breath:1};
  M.update=function(){
    M.rot+=(G.dt/1000)*0.055;
    M.breath=1+0.035*Math.sin(G.t/2600);
  };
  const TAU=Math.PI*2;
  function rosette(x,y,rot,n,scale,gain){
    const r=Math.hypot(x,y)/scale;
    if(r>1.2) return 0;
    const a=Math.atan2(y,x)+rot;
    const petal=Math.pow(Math.max(0,Math.cos(a*n)),1.5);
    const rings=3;
    const ringMask=Math.pow(0.5+0.5*Math.cos(r*rings*TAU),3.2);
    let b=petal*(0.30+0.80*ringMask);
    const core=Math.exp(-(r*r*scale*scale)/0.020);
    b+=0.9*core;
    b*=1-sm(0.92,1.16,r);
    return b*gain;
  }
  M.shade=function(u,v){
    const x=u+G.gx*0.09, y=v+G.gy*0.09;
    const br=M.breath;
    let b=0;
    b=Math.max(b,rosette(x,y,M.rot,12,0.95*br,1.0));
    b=Math.max(b,rosette(x,y,-M.rot*1.4+0.26,6,0.62*br,0.55));
    const r=Math.hypot(x,y);
    const dots=Math.pow(0.5+0.5*Math.cos(Math.atan2(y,x)*24),10)*Math.exp(-Math.pow((r-1.0)/0.035,2));
    b=Math.max(b,0.85*dots);
    const halo=Math.exp(-Math.pow((r-0.155)/0.030,2));
    b=Math.max(b,0.35*halo);
    return b;
  };
  return M;
}

/* ---------------- aurora waves ---------------- */
function makeWaves(){
  const Wv={};
  Wv.update=function(){};
  Wv.shade=function(u,v){
    const t=G.t;
    const x=u+G.gx*0.07, y=v+G.gy*0.07;
    let f=0;
    for(let k=0;k<5;k++){
      const baseY=(k-2)*0.62;
      const yk=y-baseY-0.30*Math.sin(x*0.9+t/4200+k*1.7)-0.10*Math.sin(x*2.3-t/2600+k*0.7);
      const thick=0.13+0.018*k;
      f+=Math.exp(-(yk*yk)/(thick*thick))*(0.52-0.05*k);
    }
    const drift=0.72+0.28*Math.sin(x*1.7-t/3200);
    return f*drift+0.012;
  };
  return Wv;
}

/* ---------------- portal ---------------- */
function makePortal(){
  const P={rot:0};
  const TAU=Math.PI*2;
  P.update=function(){ P.rot+=(G.dt/1000)*0.045; };
  P.shade=function(u,v){
    const t=G.t;
    const x=u+G.gx*0.10, y=v+G.gy*0.10;
    const r=Math.hypot(x,y);
    if(r>1.3) return 0;
    const a=Math.atan2(y,x)+P.rot;
    let b=0;
    const n=32, stepA=TAU/n;
    let f=a/stepA; f-=Math.floor(f);
    const darc=Math.min(f,1-f)*stepA*r;
    const ray=Math.exp(-Math.pow(darc/(0.75*G.cellV),2));
    const fade=sm(0.16,0.34,r)*(1-sm(0.95,1.22,r));
    b=Math.max(b,0.55*ray*fade);
    const amps=[0.50,0.34,0.46,0.28,0.40];
    for(let i=0;i<5;i++){
      const ri=0.22+i*0.19;
      const d=Math.abs(r-ri);
      b=Math.max(b,amps[i]*Math.exp(-Math.pow(d/(0.70*G.cellV),2)));
    }
    const core=Math.exp(-Math.pow(r/0.075,2));
    b=Math.max(b,0.95*core);
    b=Math.max(b,0.30*Math.exp(-Math.pow((r-0.135)/0.022,2)));
    return b;
  };
  return P;
}

/* ---------------- nebula ---------------- */
function makeNebula(){
  const N={bx:[],by:[],sz:[]};
  for(let i=0;i<7;i++){
    N.sz.push(0.30+0.16*((i*37)%5)/4);
    N.bx.push(0);N.by.push(0);
  }
  N.update=function(){
    const t=G.t;
    for(let i=0;i<7;i++){
      const f=0.000075*(1+i*0.13);
      N.bx[i]=0.95*Math.sin(t*f+i*1.9)*(1+i*0.03);
      N.by[i]=1.10*Math.sin(t*f*0.79+i*2.7+0.6);
    }
  };
  N.shade=function(u,v){
    const t=G.t;
    const x=u+G.gx*0.08, y=v+G.gy*0.08;
    let f=0;
    for(let i=0;i<7;i++){
      const dx=x-N.bx[i], dy=y-N.by[i], s=N.sz[i];
      f+=Math.exp(-(dx*dx+dy*dy)/(2*s*s))*(0.42+0.10*(i%3));
    }
    f*=0.55;
    f+=0.10*(0.5+0.5*Math.sin(x*7.0+1.6*Math.sin(y*4.0+t/6000)));
    let b=f;
    const sd=hash(Math.floor(u*150),Math.floor(v*150));
    if(sd>0.9982){
      const tw=0.5+0.5*Math.sin(t/260+sd*70);
      b=Math.max(b,0.35+0.55*tw);
    }
    return b;
  };
  return N;
}

/* ------------- jellyfish ------------- */
function makeJelly(){
  const J={cx:0,cy:-0.05,phase:0};
  J.update=function(){
    J.cx+=(G.gx*0.55-J.cx)*0.04;
    J.cy+=(-0.05+G.gy*0.40-J.cy)*0.04;
  };
  J.shade=function(u,v){
    const t=G.t;
    const pulse=1+0.06*Math.sin(t/900);
    const cx=J.cx, cy=J.cy;
    const rb=0.46*pulse, rt=0.66*pulse;
    const dx=(u-cx)/rt;
    const dy=(v-cy)/(rb*1.15);
    let b=0;
    const q=dx*dx+dy*dy;
    if(dy>-0.15){
      // bell as half-ellipse with flat bottom
      const qq=(u-cx)*(u-cx)/(rt*rt)+(v-cy)*(v-cy)/(rb*rb);
      if(qq<1.6){
        const rimDist=Math.abs(Math.sqrt(qq)-0.94);
        const inner=Math.exp(-qq*1.1);
        b=Math.max(b,0.30+0.52*inner);
        b=Math.max(b,0.92*Math.exp(-Math.pow(rimDist/0.055,2)));
      }
      if(qq<1.0){
        b+=0.10*(0.5+0.5*Math.sin(Math.atan2(v-cy,u-cx)*8+t/700))*Math.exp(-qq*2.2);
      }
    }
    // oral arms
    for(let i=0;i<4;i++){
      const x0=cx+(i-1.5)*0.115;
      const y0=cy+rb*0.78;
      const len=0.52*(1-0.12*i);
      if(v>y0&&v<y0+len){
        const xx=x0+0.16*Math.sin((v-y0)*9+t/900+i*1.7)*((v-y0)/len);
        const d=Math.abs(u-xx);
        const fade=1-(v-y0)/len;
        b=Math.max(b,0.62*fade*Math.exp(-Math.pow(d/(0.75*G.cellV),2)));
      }
    }
    // tentacles
    for(let i=0;i<7;i++){
      const x0=cx+(i-3)*0.105;
      const y0=cy+rb*0.95;
      const len=1.5+0.25*Math.sin(i*1.3);
      if(v>y0&&v<y0+len){
        const xx=x0+0.13*Math.sin((v-y0)*5.5+t/1100+i*1.1)+0.05*Math.sin((v-y0)*11-t/800+i*2.3);
        const d=Math.abs(u-xx);
        const fade=Math.pow(1-(v-y0)/len,1.6);
        b=Math.max(b,0.52*fade*Math.exp(-Math.pow(d/(0.7*G.cellV),2)));
      }
    }
    // halo
    b=Math.max(b,0.16*Math.exp(-((u-cx)*(u-cx)+(v-cy)*(v-cy))/0.55));
    return b;
  };
  return J;
}

/* ------------- rain ------------- */
function makeRain(){
  const R={wind:0};
  const LAYERS=[
    {step:1,dens:0.22,amp:0.28,sp:1.1,len:0.20},
    {step:1,dens:0.17,amp:0.52,sp:1.6,len:0.34},
    {step:2,dens:0.13,amp:0.85,sp:2.2,len:0.55}
  ];
  R.update=function(){
    R.wind+=(G.gx*0.25-R.wind)*0.05;
  };
  R.shade=function(u,v){
    const t=G.t;
    const x=u-R.wind;
    const col=Math.floor((x+G.uHalf)/G.cellU);
    const vh=G.vHalf;
    let b=0.012;
    for(let li=0;li<LAYERS.length;li++){
      const L=LAYERS[li];
      if(((col%L.step)+L.step)%L.step!==0) continue;
      const h=hash(col*0.77,li*13.1);
      if(h>L.dens) continue;
      const sp=L.sp*(0.75+0.5*hash(col*1.31,li*3.3+1));
      const per=2.0/sp;
      const cyc=Math.floor(t/1000/per + h*10);
      const yp=((t/1000/per + h*10)-cyc);
      const yp2=yp*2;
      const head=-vh+yp2*(vh*1.05);
      const d=head-v;
      if(d>=0&&d<L.len){
        const fade=Math.pow(1-d/L.len,1.3);
        b=Math.max(b,L.amp*fade);
      }
    }
    return b;
  };
  return R;
}

/* ------------- star mandala ------------- */
function makeStar(){
  const S={rot:0};
  S.update=function(){ S.rot+=(G.dt/1000)*0.05; };
  S.shade=function(u,v){
    const t=G.t;
    const x=u+G.gx*0.09, y=v+G.gy*0.09;
    const r=Math.hypot(x,y);
    if(r>1.25) return 0;
    const a=Math.atan2(y,x)+S.rot;
    const breath=1+0.03*Math.sin(t/2400);
    let b=0;
    const rs=(0.46+0.40*Math.pow(Math.abs(Math.cos(a*6)),0.55))*breath;
    b=Math.max(b,0.80*Math.exp(-Math.pow((r-rs)/(0.75*G.cellV),2)));
    const rs2=(0.26+0.10*Math.pow(Math.abs(Math.cos(a*6+0.26)),0.7))*breath;
    b=Math.max(b,0.45*Math.exp(-Math.pow((r-rs2)/(0.70*G.cellV),2)));
    // spokes to tips
    let f=a/(2*Math.PI/12); f-=Math.floor(f);
    const darc=Math.min(f,1-f)*(2*Math.PI/12)*r;
    if(r<0.62*breath) b=Math.max(b,0.30*Math.exp(-Math.pow(darc/(0.65*G.cellV),2)));
    // tip dots
    b=Math.max(b,0.80*Math.exp(-Math.pow((r-0.90*breath)/0.040,2))*Math.pow(Math.abs(Math.cos(a*6)),4));
    // core
    const core=Math.exp(-Math.pow(r/0.06,2));
    b=Math.max(b,core);
    b=Math.max(b,0.22*Math.exp(-Math.pow((r-0.115)/0.018,2)));
    b*=1-sm(1.05,1.25,r);
    return b;
  };
  return S;
}
