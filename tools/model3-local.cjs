'use strict';
// Author-side, in-memory interface. Never import a runtime or script from a theme.
const check=(ok,code)=>{if(!ok)throw Error(code)};
const object=x=>x!==null&&typeof x==='object'&&!Array.isArray(x);
const id=x=>typeof x==='string'&&/^[A-Za-z0-9_. -]{1,64}$/.test(x);
const bounded=(v,min,max)=>Number.isFinite(v)&&v>=min&&v<=max;
function inspect(files,entry){
  check(files instanceof Map&&files.size<=64,'COUNT');
  const assets=new Map(),motions=new Map(),expressions=new Map();
  let total=0;
  for(const [path,data] of files){
    check(typeof path==='string'&&path.length<=160&&path.split('/').every(
      s=>/^[A-Za-z0-9_][A-Za-z0-9_ .-]{0,79}$/.test(s)&&!/[. ]$/.test(s)),'PATH');
    check(data instanceof Uint8Array&&data.length>0&&data.length<=8*1024*1024,'SIZE');
    total+=data.length;check(total<=24*1024*1024,'TOTAL');
  }
  function read(path,suffix){
    check(typeof path==='string'&&path.endsWith(suffix)&&files.has(path),'REFERENCE');
    if(!assets.has(path))assets.set(path,new Uint8Array(files.get(path)));
    return assets.get(path);
  }
  function json(path,suffix){
    const bytes=read(path,suffix);check(bytes.length<=1024*1024,'JSON_SIZE');
    const result=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes));
    check(object(result),'OBJECT');return result;
  }
  const model=json(entry,'.model3.json'),refs=model.FileReferences;
  check(!entry.includes('/')&&model.Version===3&&object(refs),'VERSION');
  check(Object.keys(refs).every(k=>['Moc','Textures','Motions','Expressions'].includes(k)),'UNSUPPORTED_COMPONENT');
  const moc=read(refs.Moc,'.moc3');
  check(moc.length>=64&&new DataView(moc.buffer).getUint32(0)===0x4d4f4333,'MOC');
  check(Array.isArray(refs.Textures)&&refs.Textures.length>=1&&refs.Textures.length<=4,'TEXTURES');
  let pixels=0;
  for(const path of refs.Textures){
    const png=read(path,'.png'),v=new DataView(png.buffer);
    check(png.length>=33&&v.getUint32(0)===0x89504e47&&v.getUint32(4)===0x0d0a1a0a&&v.getUint32(12)===0x49484452,'PNG');
    const w=v.getUint32(16),h=v.getUint32(20);
    check(bounded(w,1,2048)&&bounded(h,1,2048)&&(pixels+=w*h)<=8388608,'PIXELS');
  }
  check(object(refs.Motions??{})&&Array.isArray(refs.Expressions??[]),'SECTIONS');
  for(const [group,rows] of Object.entries(refs.Motions??{})){
    check(id(group)&&Array.isArray(rows)&&rows.length<=32,'GROUP');
    motions.set(group,rows.map(row=>{
      check(object(row)&&!('Sound' in row),'AUDIO_UNSUPPORTED');
      const m=json(row.File,'.motion3.json');
      check(m.Version===3&&Array.isArray(m.Curves)&&bounded(m.Meta?.Duration,0.001,120),'MOTION');
      return row.File;
    }));
  }
  for(const row of refs.Expressions??[]){
    check(object(row)&&id(row.Name)&&!expressions.has(row.Name),'EXPRESSION');
    const e=json(row.File,'.exp3.json');
    check(e.Type==='Live2D Expression'&&Array.isArray(e.Parameters)&&e.Parameters.length<=256&&
      e.Parameters.every(p=>id(p.Id)&&bounded(p.Value,-1000,1000)),'PARAMETERS');
    expressions.set(row.Name,row.File);
  }
  check(files.size===assets.size,'EXTRA_ASSET');
  return {assets,motions,expressions,entry,mocVersion:moc[4]};
}
async function mount(files,entry,driver){
  const bundle=inspect(files,entry);
  check(driver?.version===1&&driver.mocVersions?.includes(bundle.mocVersion),'RUNTIME_VERSION');
  const render=await driver.open(bundle.assets,entry);
  let closed=false;
  function invoke(op,...args){
    check(!closed,'CLOSED');check(typeof render[op]==='function','UNSUPPORTED');
    return render[op](...args);
  }
  return Object.freeze({
    capabilities:()=>['playMotion','setExpression','setParameter','transform','pause','resume','close']
      .filter(op=>!closed&&typeof render[op]==='function'),
    playMotion(group,index){
      const path=bundle.motions.get(group);
      check(path&&Number.isInteger(index)&&index>=0&&index<path.length,'UNKNOWN_MOTION');
      return invoke('playMotion',path[index]);
    },
    setExpression(name){
      check(bundle.expressions.has(name),'UNKNOWN_EXPRESSION');
      return invoke('setExpression',bundle.expressions.get(name));
    },
    setParameter(name,value){
      check(id(name)&&bounded(value,-1000,1000),'PARAMETER');
      const range=render.ranges?.get(name);
      check(range&&bounded(value,range[0],range[1]),'RANGE');
      return invoke('setParameter',name,value);
    },
    transform(x,y,scale){
      check(bounded(x,-1,1)&&bounded(y,-1,1)&&bounded(scale,.1,4),'TRANSFORM');
      return invoke('transform',x,y,scale);
    },
    pause:()=>invoke('pause'),resume:()=>invoke('resume'),
    close(){if(!closed){closed=true;return render.close?.()}}
  });
}
module.exports={inspect,mount};
