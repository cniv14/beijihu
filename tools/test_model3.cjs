'use strict';
const {inspect,mount}=require('./model3-local.cjs'),assert=require('node:assert/strict');
const json=x=>Buffer.from(JSON.stringify(x));
const entry='local.model3.json',moc=Buffer.alloc(64),image=Buffer.alloc(33);
moc.write('MOC3');moc[4]=3;
image.write('89504e470d0a1a0a0000000d49484452','hex');image.writeUInt32BE(1,16);image.writeUInt32BE(1,20);
const refs={Moc:'local.moc3',Textures:['art.png'],Motions:{Idle:[{File:'motions/a.motion3.json'}]},
 Expressions:[{Name:'calm',File:'calm.exp3.json'}]};
const files=new Map([[entry,json({Version:3,FileReferences:refs})],['local.moc3',moc],['art.png',image],
 ['motions/a.motion3.json',json({Version:3,Meta:{Duration:1},Curves:[]})],
 ['calm.exp3.json',json({Type:'Live2D Expression',Parameters:[{Id:'Tilt',Value:.2}]})]]);
for(const file of ['../foo','/root','https://example.invalid','code.js']){
 assert.throws(()=>inspect(new Map(files).set(file,moc),entry),/PATH|EXTRA_ASSET/);
}
(async()=>{
 await assert.rejects(mount(files,entry,{version:1,mocVersions:[1]}),/RUNTIME_VERSION/);
 const events=[];
 const player=await mount(files,entry,{version:1,mocVersions:[3],open(assets,name){
  assert.equal(name,entry);assert.equal(assets.size,5);
  return {ranges:new Map([['Tilt',[-1,1]]]),playMotion:path=>events.push(path),
   setExpression:path=>events.push(path),setParameter:(n,v)=>events.push([n,v]),close:()=>events.push('closed')};
 }});
 player.playMotion('Idle',0);player.setExpression('calm');player.setParameter('Tilt',.3);
 assert.throws(()=>player.playMotion('Idle',1),/UNKNOWN_MOTION/);
 assert.throws(()=>player.setExpression('other'),/UNKNOWN_EXPRESSION/);
 assert.throws(()=>player.setParameter('Tilt',10),/RANGE/);
 assert.throws(()=>player.resume(),/UNSUPPORTED/);
 player.close();player.close();assert.throws(()=>player.playMotion('Idle',0),/CLOSED/);
 assert.deepEqual(events,['motions/a.motion3.json','calm.exp3.json',['Tilt',.3],'closed']);
 console.log('OK model3 driver protocol, synthetic metadata only');
})().catch(e=>{console.error(e);process.exitCode=1});
