const clamp=(x,a,b)=>Math.min(b,Math.max(a,x));
const sm=(a,b,x)=>{x=clamp((x-a)/(b-a),0,1);return x*x*(3-2*x)};
const hash=(x,y)=>{const n=Math.sin(x*127.1+y*311.7)*43758.5453;return n-Math.floor(n)};
function segDist(px,py,ax,ay,bx,by){
  const vx=bx-ax, vy=by-ay, wx=px-ax, wy=py-ay;
  const L=vx*vx+vy*vy;
  let t = L>1e-9 ? (wx*vx+wy*vy)/L : 0; t=clamp(t,0,1);
  return Math.hypot(px-(ax+vx*t), py-(ay+vy*t));
}
const G={t:0,dt:16.7,gx:0,gy:0,vHalf:1.9};

function makeSpider(){
  const S={sx:0,sy:0,heading:0,phase:0,speed:0};
  S.update=function(){
    const tx=G.gx*0.66, ty=G.gy*0.66;
    const tr=Math.hypot(tx,ty);
    const k=tr>1.02?1.02/tr:1;
    const tgx=tx*k, tgy=ty*k;
    const dx=tgx-S.sx, dy=tgy-S.sy, dist=Math.hypot(dx,dy);
    const step=Math.min(1,G.dt/1000);
    const sp=Math.min(0.4,dist*1.6)*0.9*step;
    if(dist>0.004){
      const ux=dx/dist, uy=dy/dist;
      S.sx+=ux*sp; S.sy+=uy*sp;
      let d=Math.atan2(uy,ux)-S.heading;
      while(d>Math.PI)d-=2*Math.PI;
      while(d<-Math.PI)d+=2*Math.PI;
      S.heading+=d*Math.min(1,5*step);
      S.speed=sp/Math.max(step,1e-4);
    } else S.speed=0;
    S.phase+=S.speed*22*step;
  };
  S.shade=function(u,v){
    const t=G.t;
    let b=0;
    // web, polar
    const R=1.45;
    const r=Math.hypot(u,v);
    if(r<R){
      const sway=0.03*Math.sin(t/2100)+0.015*Math.sin(t/900);
      const a=Math.atan2(v,u)+sway+0.42;
      const N=13;
      const stepA=2*Math.PI/N;
      let f=a/stepA; f-=Math.floor(f);
      const da=Math.min(f,1-f)*stepA*r;
      const sag=0.06*Math.sin(f*Math.PI);
      let w=0; const dbg=globalThis.__dbg;
      if(da<0.009*(1+0.6*r)) { if(dbg)dbg.push('spoke '+r.toFixed(2)); w=Math.max(w,0.5-0.17*r);}
      // rings with scallop
      const rings=5;
      const rr=r+0.022*Math.cos(a*N);
      const ringPos=(rr/R)*rings;
      const dr=Math.abs(ringPos-Math.round(ringPos))/rings*R;
      if(r>0.16&&r<R*0.99&&dr<0.007+0.004*r) { if(dbg)dbg.push('ring '+r.toFixed(2)); w=Math.max(w,0.42-0.10*r);}
      // spiral thread
      const sp=Math.abs(((a*0.35+r*9)%1+1)%1-0.5);
      if(r>0.1&&r<R*0.98&&sp<0.010) { if(dbg)dbg.push('spiral '+r.toFixed(2)); w=Math.max(w,0.16);}
      // outer anchor threads to corners
      const anc=0.5+0.5*Math.cos(a*5+0.4);
      if(r>R*0.94&&r<R*1.35&&anc>0.985&&Math.abs(r-R*1.0)<0.5) { if(dbg)dbg.push('anchor '+r.toFixed(2)); w=Math.max(w,0.3);}
      b=Math.max(b,w);
    }
    // spider (local)
    const bx=u-S.sx, by=v-S.sy;
    if(Math.abs(bx)<0.42&&Math.abs(by)<0.42){
      const ch=Math.cos(S.heading), sh=Math.sin(S.heading);
      const fx=bx*ch+by*sh, fy=-bx*sh+by*ch;
      // legs
      for(let i=0;i<8;i++){
        const side=i<4?1:-1, idx=i%4;
        const base=S.heading+side*(0.5+idx*0.44);
        const sw=0.42*Math.sin(S.phase+i*2.3);
        const a1=base+sw;
        const l1=0.115+0.018*Math.cos(S.phase+i*1.7);
        const ax=Math.cos(a1)*0.04, ay=Math.sin(a1)*0.04;
        const ex=Math.cos(a1)*l1, ey=Math.sin(a1)*l1;
        const a2=a1+side*(1.05+0.18*Math.sin(S.phase*1.4+i));
        const l2=0.155+0.026*Math.sin(S.phase+i*2.9);
        const hx=ex+Math.cos(a2)*l2, hy=ey+Math.sin(a2)*l2;
        const d1=segDist(fx,fy,ax,ay,ex,ey);
        const d2=segDist(fx,fy,ex,ey,hx,hy);
        const dd=Math.min(d1,d2);
        if(dd<0.015) b=Math.max(b,0.80-26*dd);
      }
      // abdomen
      const abx=fx+0.07, aby=fy;
      const q=(abx/0.118)**2+(aby/0.088)**2;
      if(q<1){
        const tex=0.72+0.14*(hash(Math.floor((fx+2)*40),Math.floor((fy+2)*40))-0.5);
        const ring=0.08*Math.cos(q*9);
        b=Math.max(b,Math.min(1,tex+ring));
      }
      // cephalothorax
      const q2=((fx-0.06)/0.062)**2+(fy/0.052)**2;
      if(q2<1) b=Math.max(b,0.86);
      // eyes glint
      const ed=Math.hypot(fx-0.098,fy);
      if(ed<0.016) b=1;
      else if(ed<0.036) b=Math.max(b,0.75);
      // body hairs
      if(q<1.5&&hash(Math.floor(fx*160),Math.floor(fy*160))>0.93) b=Math.max(b,0.5);
    }
    return b;
  };
  return S;
}

function makeMandala(){
  const M={rot:0,breath:1};
  M.update=function(){
    M.rot+=(G.dt/1000)*0.07;
    M.breath=1+0.045*Math.sin(G.t/2300);
  };
  M.shade=function(u,v){
    const t=G.t;
    const px=(u+G.gx*0.10)/M.breath, py=(v+G.gy*0.10)/M.breath;
    const r=Math.hypot(px,py);
    const R=1.28;
    if(r>R) return 0;
    const a=Math.atan2(py,px)+M.rot;
    const t1=0.5+0.5*Math.sin(a*12+r*5.5);
    const t2=0.5+0.5*Math.sin(a*24-r*13+t/3400);
    let b=0.10+0.62*t1*t2;
    const rings=0.5+0.5*Math.sin(r*24-t/1500);
    b*=0.5+0.5*rings;
    const spokes=0.5+0.5*Math.cos(a*12);
    b+=0.42*Math.pow(spokes,10)*(1-sm(0.15,1.05,r));
    const rims=0.5+0.5*Math.sin(r*13.5+1.2);
    b+=0.18*Math.pow(rims,16)*0.6;
    const core=Math.exp(-((r/0.11)**2));
    b=b*(1-core*0.92)+core*1.0;
    const halo=Math.exp(-(((r-0.16)/0.035)**2));
    b+=0.25*halo;
    b*=1-sm(0.98,1.28,r);
    return b;
  };
  return M;
}

function makeNebula(){
  const N={bx:[],by:[],sz:[]};
  for(let i=0;i<6;i++){
    N.sz.push(0.20+0.09*((i*37)%5)/4);
    N.bx.push(0);N.by.push(0);
  }
  N.update=function(){
    const t=G.t;
    for(let i=0;i<6;i++){
      const f=0.00008*(1+i*0.17);
      N.bx[i]=0.60*Math.sin(t*f+i*1.9)*(1+i*0.04);
      N.by[i]=0.55*Math.sin(t*f*0.83+i*2.7+i*0.3);
    }
  };
  N.shade=function(u,v){
    const t=G.t;
    const x=u+G.gx*0.07, y=v+G.gy*0.07;
    let f=0;
    for(let i=0;i<6;i++){
      const dx=x-N.bx[i], dy=y-N.by[i];
      const s=N.sz[i];
      f+=Math.exp(-(dx*dx+dy*dy)/(2*s*s))*(0.5+0.13*(i%3));
    }
    f+=0.10*(0.5+0.5*Math.sin(x*24+2.0*Math.sin(y*13+t/5000)));
    f+=0.06*(0.5+0.5*Math.sin(y*38-t/3600));
    let b=f*0.62;
    const sd=hash(Math.floor(u*140),Math.floor(v*140));
    if(sd>0.9865){
      const tw=0.5+0.5*Math.sin(t/240+sd*60);
      b=Math.max(b,0.35+0.6*tw);
    }
    const sd2=hash(Math.floor(u*140)+31,Math.floor(v*140)-17);
    if(sd2>0.9965) b=Math.max(b,0.95);
    return b;
  };
  return N;
}


module.exports={makeSpider,makeMandala,makeNebula,G};
