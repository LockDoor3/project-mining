const fs=require("fs"),assert=require("assert")
const root="src/main/resources/",a=root+"assets/project_mining/"
const read=p=>JSON.parse(fs.readFileSync(p,"utf8"))
const files=p=>fs.readdirSync(p,{recursive:true}).map(s=>s.replaceAll('\\','/'))
for(const f of files(root))if(f.endsWith('.json'))read(root+f)
const all=files(a),locales=all.filter(x=>x.startsWith('lang/'))
assert.equal(locales.length,15)
for(const l of locales)assert.deepEqual(Object.keys(read(a+l)).sort(),Object.keys(read(a+'lang/en_us.json')).sort())
assert.equal(all.filter(x=>x.startsWith("models/item/")).length,17)
for(const file of all.filter(x=>x.startsWith("models/")&&x.endsWith(".json"))){
 let m=read(a+file)
 if(m.parent.startsWith('project_mining:'))assert(fs.existsSync(a+'models/'+m.parent.split(':')[1]+'.json'))
 for(const t of Object.values(m.textures||{}))if(t!=='mekanism:block/sps_port')assert(fs.existsSync(a+'textures/'+t.split(':')[1]+'.png'))
 if(file.startsWith("models/block/server_cassette_")){
  assert.equal(m.elements.length,1);
  const panel=m.elements[0];
  assert.deepEqual(panel.from,[2,6,3]);
  assert.deepEqual(panel.to,[14,10,3]);
  assert.deepEqual(Object.keys(panel.faces),["north"]);
  assert.deepEqual(panel.faces.north.uv,[2,6,14,10]);
  assert.equal(panel.faces.north.texture,"#front");
  continue;
 }
 if(file.includes("server_mining_rig")||file.includes("gpu_module_170hx")){
  const resolve=(t,seen=[])=>{
   assert(t&&!seen.includes(t),"Unresolved face texture in "+file+": "+[...seen,t].join(" -> "));
   if(t.startsWith("#"))return resolve(m.textures[t.slice(1)],[...seen,t]);
   if(t.startsWith("project_mining:"))assert(fs.existsSync(a+"textures/"+t.split(":")[1]+".png"), "Missing texture "+t);
  };
  for(const element of m.elements||[])for(const face of Object.values(element.faces))resolve(face.texture);
  continue;
 }
 for(const p of m.elements||[]){
  assert(p.to.every((x,i)=>x>p.from[i]&&x<=16&&p.from[i]>=0))
  assert.equal(Object.keys(p.faces).length,6)
  assert([...p.from,...p.to].every(Number.isInteger))
  const [dx,dy,dz]=p.to.map((v,k)=>v-p.from[k])
  for(const [side,{uv,texture}] of Object.entries(p.faces)){
   if(texture==='#socket'){assert.deepEqual(uv,[5,5,11,11]);continue}
   const [u,v,u2,v2]=uv
   assert.equal((u2-u)*4,['east','west'].includes(side)?dz:dx)
   assert.equal((v2-v)*4,['up','down'].includes(side)?dz:dy)
  }
  if(file.startsWith('models/block/')){
   const socket=m.elements.find(e=>e.from.join()==='5,5,15')
   assert.deepEqual(socket.to,[11,11,16])
  }
 }
}
const states=read(a+'blockstates/basic_mining_rig.json').variants
assert.equal(Object.keys(states).length,12)
for(let s of Object.values(states))assert(fs.existsSync(a+'models/'+s.model.split(':')[1]+'.json'))
const tall=read(a+'blockstates/server_mining_rig.json').variants
assert.equal(Object.keys(tall).length,24)
for(const state of Object.values(tall))assert(fs.existsSync(a+'models/'+state.model.split(':')[1]+'.json'))
assert.equal(read(root+'data/project_mining/recipes/gpu_module_170hx.json').type,'project_mining:gpu_module_170hx')
const ops=read(root+'data/project_mining/loot_tables/blocks/basic_mining_rig.json').pools[0].entries[0].functions[0].ops
for(const key of 'UpgradeInput UpgradeOutput Install Public Owner OwnerName To Name Items Energy Serial Seq Work Remainders Paused Ticks Coin Mode On'.split(' '))assert(ops.some(x=>x.source===key&&x.target==='BlockEntityTag.'+key))
const asic=read(a+'blockstates/asic_rock.json').variants
assert.equal(Object.keys(asic).length,12)
for(let s of Object.values(asic))assert(fs.existsSync(a+'models/'+s.model.split(':')[1]+'.json'))
const ao=read(root+'data/project_mining/loot_tables/blocks/asic_rock.json').pools[0].entries[0].functions[0].ops
for(const key of 'Public Owner OwnerName To Name Energy Serial Seq Work Remainders Paused Ticks Coin Mode On'.split(' '))assert(ao.some(x=>x.source===key&&x.target==='BlockEntityTag.'+key))
console.log("Resources verified: 15 locales, 17 item models, paired-rack states and cassette recipe")
