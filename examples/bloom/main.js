const canvas=document.querySelector('canvas'), ctx=canvas.getContext('2d');
const options={petals:10,reach:1,life:480};
let flowers=[],frame=0;
function resize(){
 const d=Math.min(2,devicePixelRatio);
 canvas.width=innerWidth*d; canvas.height=innerHeight*d;
 ctx.scale(d,d);
}
function key(e){
 if(e.phase!=='down')return;
 const count=Math.round(options.petals);
 flowers.push({x:e.x,y:e.y,w:e.width,h:e.height,start:performance.now(),
  petals:Array.from({length:count},(_,i)=>[2*Math.PI*(i+.2*Math.random())/count,.68+Math.random()*.48,Math.random()*1.6])});
 if(flowers.length>20)flowers.shift();
 if(!frame)frame=requestAnimationFrame(draw);
}
function draw(now){
 frame=0;
 ctx.clearRect(0,0,innerWidth,innerHeight);
 flowers=flowers.filter(f=>now-f.start<options.life);
 for(const f of flowers){
  const p=Math.max(0,(now-f.start)/options.life),r=Math.min(f.w*innerWidth,f.h*innerHeight);
  ctx.save();ctx.translate(f.x*innerWidth,f.y*innerHeight);
  const halo=ctx.createRadialGradient(0,0,0,0,0,r*.94);
  halo.addColorStop(0,'#b592ff00');halo.addColorStop(.58,'#be9aff55');halo.addColorStop(1,'#d5baff00');
  ctx.globalAlpha=(1-p)**2;ctx.fillStyle=halo;ctx.fillRect(-r,-r,2*r,2*r);
  for(const [angle,s,wobble] of f.petals){
    ctx.save();ctx.rotate(angle+.16*p);
    ctx.translate(r*(.12+s*options.reach*(1-(1-p)**2)),r*.08*Math.sin(p*5+wobble));
    ctx.rotate(.4*Math.sin(wobble+p*4));ctx.scale(r*s*(1-p**2),r*s*(1-p**2));
    ctx.globalAlpha=.9*(1-p**1.5);ctx.fillStyle='#c4acff';
    ctx.beginPath();ctx.moveTo(-.14,0);ctx.bezierCurveTo(-.02,-.1,.21,-.09,.15,0);
    ctx.bezierCurveTo(.14,.07,-.01,.11,-.14,0);ctx.fill();ctx.restore();
  }
  ctx.restore();
 }
 if(flowers.length)frame=requestAnimationFrame(draw);
}
resize();window.addEventListener('resize',resize);
if(window.Polar){
 Object.assign(options,Polar.settings);
 Polar.on('settings',v=>Object.assign(options,v));
 Polar.on('key',key);
 Polar.on('visibility',e=>{if(!e.visible){flowers=[];ctx.clearRect(0,0,innerWidth,innerHeight)}});
}else canvas.onpointerdown=e=>key({phase:'down',x:e.clientX/innerWidth,y:e.clientY/innerHeight,width:.1,height:.25});
