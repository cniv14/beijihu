// Polar Live2D: Cubism 3.0, single unmasked ArtMesh, one linear parameter.
window.PolarLive2D={
 open(canvas,base64,url){
  const bytes=Uint8Array.from(atob(base64),c=>c.charCodeAt(0)).buffer;
  const off=new Uint32Array(bytes,64,160);
  const ints=(k,n)=>new Int32Array(bytes,off[k],n);
  const floats=(k,n)=>new Float32Array(bytes,off[k],n);
  const counts=ints(0,20),n=ints(43,1)[0],frames=counts[9];
  if(new Uint32Array(bytes)[0]!==0x33434f4d||new Uint8Array(bytes)[4]!==1||counts[4]!==1||counts[5]!==1||
     counts[1]||counts[17]||frames<2||frames>256||n<3||n>20000||counts[16]<3||counts[16]>150000)throw Error('Unsupported Live2D profile');
  const uv=floats(78,2*n),keys=floats(77,frames),pos=floats(71,counts[10]),offset=ints(70,frames);
  const idx=new Uint16Array(bytes,off[79],counts[16]);
  if(idx.length%3||idx.some(i=>i>=n)||offset.some(i=>i<0||i+2*n>pos.length)||
     keys.some((v,i)=>!Number.isFinite(v)||(i>0&&v<=keys[i-1]))||
     uv.some(v=>!Number.isFinite(v))||pos.some(v=>!Number.isFinite(v)))throw Error('Invalid mesh');
  const gl=canvas.getContext('webgl',{alpha:true,premultipliedAlpha:true,preserveDrawingBuffer:true,depth:false,antialias:false});
  if(!gl)throw Error('WebGL unavailable');
  const p=gl.createProgram();
  function shader(type,code){
    const sh=gl.createShader(type);gl.shaderSource(sh,code);gl.compileShader(sh);
    if(!gl.getShaderParameter(sh,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(sh));
    gl.attachShader(p,sh)
  }
  shader(gl.VERTEX_SHADER,'attribute vec2 v,uv;varying vec2 tex;void main(){tex=vec2(uv.x,1.-uv.y);gl_Position=vec4(v.x*.83,v.y*1.27,0.,1.);}');
  shader(gl.FRAGMENT_SHADER,'precision mediump float;varying vec2 tex;uniform sampler2D image;void main(){vec4 c=texture2D(image,tex);gl_FragColor=vec4(c.rgb*c.a,c.a);}');
  gl.linkProgram(p);if(!gl.getProgramParameter(p,gl.LINK_STATUS))throw Error('Invalid program');gl.useProgram(p);
  function attr(name,data){
    gl.bindBuffer(gl.ARRAY_BUFFER,gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER,data,gl.DYNAMIC_DRAW);
    const id=gl.getAttribLocation(p,name);gl.enableVertexAttribArray(id);gl.vertexAttribPointer(id,2,gl.FLOAT,false,0,0);
  }
  const vertices=new Float32Array(2*n);
  attr('uv',uv);attr('v',vertices);
  gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER,gl.createBuffer());gl.bufferData(gl.ELEMENT_ARRAY_BUFFER,idx,gl.STATIC_DRAW);
  gl.bindTexture(gl.TEXTURE_2D,gl.createTexture());
  gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR);
  for(const mode of [gl.TEXTURE_WRAP_S,gl.TEXTURE_WRAP_T])gl.texParameteri(gl.TEXTURE_2D,mode,gl.CLAMP_TO_EDGE);
  let ready=false;
  const image=new Image();
  image.onload=()=>{gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,image);ready=true};
  if(location.protocol!=='file:')image.crossOrigin='anonymous';
  image.src=url;
  return {update(value){
    if(!ready)return false;
    let i=1;while(i<frames-1&&keys[i]<value)i++;
    const a=offset[i-1],b=offset[i],r=Math.min(1,Math.max(0,(value-keys[i-1])/(keys[i]-keys[i-1])));
    for(let j=0;j<vertices.length;j++)vertices[j]=pos[a+j]*(1-r)+pos[b+j]*r;
    gl.bufferSubData(gl.ARRAY_BUFFER,0,vertices);
    gl.clear(gl.COLOR_BUFFER_BIT);gl.drawElements(gl.TRIANGLES,idx.length,gl.UNSIGNED_SHORT,0);
    return true;
  }}
 }
};

// Single-axis motion curves, not a Cubism motion3 parser.
window.PolarLive2D.load=function(canvas,model,texture){
 if(!/^data:image\/png;base64,/.test(texture)||texture.length>4000000||model.length>6000000)throw Error('LOCAL_ONLY');
 const head=atob(texture.slice(22,54));
 if(head.length!==24||head.slice(0,8)!=='\x89PNG\r\n\x1a\n'||head.slice(12,16)!=='IHDR')throw Error('PNG required');
 const header=new DataView(Uint8Array.from(head,c=>c.charCodeAt(0)).buffer);
 for(const i of [16,20])if(!header.getUint32(i)||header.getUint32(i)>1024)throw Error('Texture too large');
 const mesh=this.open(canvas,model,texture),clamp=(v,a,b)=>Math.min(b,Math.max(a,Number.isFinite(v)?v:0));
 let attempts=0,value=0,frame=0,paused=false,curve=null,start=0;
 function tick(t){
  if(paused)return;
  if(curve){
   const u=clamp((t-start)/curve.ms,0,1);
   value=curve.from+(curve.to-curve.from)*u;
   if(u===1)curve=null;
  }
  if((!mesh.update(value)&&attempts++<180)||curve)frame=requestAnimationFrame(tick);
 }
 function redraw(){cancelAnimationFrame(frame);if(!paused)frame=requestAnimationFrame(tick)}
 redraw();
 return Object.freeze({
  setParameter(v){curve=null;value=clamp(v,-1,1);redraw()},
  setExpression(v){this.setParameter(v)},
  playMotion(v,ms){curve={from:value,to:clamp(v,-1,1),ms:clamp(ms,16,5000)};start=performance.now();redraw()},
  transform(x,y,s){canvas.style.transform='translate('+clamp(x,-100,100)+'%,'+clamp(y,-100,100)+'%) scale('+clamp(s,.1,4)+')'},
  resize(w,h){canvas.width=clamp(w,1,1024);canvas.height=clamp(h,1,1024);const gl=canvas.getContext('webgl');gl.viewport(0,0,canvas.width,canvas.height);redraw()},
  hide(){canvas.hidden=true;this.pause()},show(){canvas.hidden=false;this.resume()},
  pause(){paused=true;cancelAnimationFrame(frame)},resume(){paused=false;redraw()}
 });
};
