/* ------------- rain ------------- */
function makeRain(){
  const R={wind:0};
  const LAYERS=[{sp:0.9,amp:0.55,w:0.20,col:0.30},{sp:1.7,amp:0.75,w:0.16,col:0.55},{sp:3.0,amp:1.0,w:0.12,col:1.0}];
  R.update=function(){
    R.wind+=(G.gx*0.22-R.wind)*0.05;
  };
  R.shade=function(u,v){
    const t=G.t;
    const cell=G.cellU;
    const x=u+R.wind;
    let b=0;
    for(let li=0;li<3;li++){
      const L=LAYERS[li];
      const col=Math.floor(x/cell*L.col);
      const h0=hash(col,li*7.1);
      if(h0>0.72) continue;
      const speed=L.sp*(0.6+0.8*hash(col,li*3.3+1));
      const phase=h0*3.7+hash(col,li*5.1+2);
      const yc=((v*0.5+t*speed*0.00035+phase)%1+1)%1;
      const d=Math.abs(yc-0.5);
      if(d<L.w){
        const slant=0.02*Math.sin(t/900+col*0.3);
        b=Math.max(b,L.amp*Math.exp(-Math.pow((d+slant)/(L.w*0.55),2)));
      }
    }
    b+=0.02;
    return b;
  };
  return R;
}
