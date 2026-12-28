const c=document.querySelector("canvas"),g=c.getContext("2d");
let frame,speed=0,t=0;
function paint(){
 const w=c.width,h=c.height;
 g.fillStyle="#0a0820";g.fillRect(0,0,w,h);
 t+=.01+speed;speed*=.94;
 for(let i=0;i<50;i++){
  g.beginPath();g.moveTo(0,h*(.55+.3*Math.sin(t+i*.03)));
  g.bezierCurveTo(w*.35,h*Math.cos(t*.8+i*.02),w*.65,h*(1+Math.sin(t+i*.035)),w,h*.45);
  g.strokeStyle="rgba(159,138,255,.19)";g.stroke();
 }
 frame=requestAnimationFrame(paint);
}
function resize(){c.width=innerWidth;c.height=innerHeight}
resize();addEventListener("resize",resize);paint();
if(window.Polar){
 Polar.on("beat",()=>speed=.09);
 Polar.on("visibility",({visible})=>{cancelAnimationFrame(frame);if(visible)paint()});
}
