// Deterministic Minecraft texture atlas and cuboid geometry. Node 18+
const fs=require('fs'),z=require('zlib'),path=require('path')
const root='src/main/resources/',mod='project_mining',a='assets/'+mod+'/',rig='basic_mining_rig'
function put(file,data){
 fs.mkdirSync(path.dirname(root+file),{recursive:true})
 fs.writeFileSync(root+file,Buffer.isBuffer(data)?data:JSON.stringify(data,null,2))
}
function int(n){let b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function chunk(type,data){
 let buf=Buffer.concat([Buffer.from(type),data]),crc=-1
 for(let c of buf){crc^=c;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}
 return Buffer.concat([int(data.length),buf,int(~crc)])
}
function texture(id,accent,base,mounted=false){
 let b=Buffer.alloc(64*193)
 function pixel(x,y,c,v=0){
  for(let i=0;i<3;i++)b[y*193+x*3+1+i]=Math.min(255,Math.max(0,((c>>(16-i*8))&255)+v))
 }
 const colors=[base,0x151d27,0x646f7b,accent,0x204944,0xc08638,0xc64e45,0x37ee9d,0xf5ab39,0x36434f,0x0d131e,0xdee7df,0x152534,0x394550,0x4e5e68,0x20323d]
 for(let i=0;i<16;i++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  let col=colors[i],v=(x*13+y*7+x*y*3)%9-4
  if(x==0||y==0)v+=17
  if(x==15||y==15)v-=16
  if(i==4){if((x%5==1&&y<11)||(y%6==1&&x>4))col=0x488878;if(x%5==1&&y%6==1)col=0xd6ac60}
  if(i==9)v+=x%3==0?-32:x%3==1?34:0
  if(i==10){
   const u=x<6?x:x-7
   const rotor=['#o+o#','oo+oo','oo@oo','o+o+o','#+o+#']
   const cutout=['#ooo#','ooooo','oo@oo','ooooo','#ooo#']
   col=({o:0x0b121a,'+':0x8293a5,'#':0x364252,'@':accent})[(mounted?cutout:rotor)[y]?.[u]]??0x404c59
   v=0
  }
  if(i==11){
   col=[0x333e49,0x141d29,accent,0x141d29,0x333e49][y]??base
  }
  if(i==12){
   const u=Math.min(x,13-x),w=Math.min(y,13-y)
   col=u===0||w===0?0x26323e:w===2||w===3||w===5||w===6?u>=2&&u<=5?0x17212b:0x434e58:0x434e58
   if(u===1&&w===1)col=0x76828b
   v=(u*3+w*7)%7-3
  }
  if(i==13){
   const u=Math.min(x,13-x),w=Math.min(y,13-y)
   col=u===0||w===0?0x273440:u===1&&w===1?0x647180:
    (u===2||u===4||u===6)&&(w===2||w===3)?0x111922:0x384551
   v=(u+w*2)%5-2
  }
  if(i==14&&((x+y)%8)<4)col=accent
  pixel(i%4*16+x,Math.floor(i/4)*16+y,col,v)
 }
 put(a+'textures/'+id+'.png',Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([int(64),int(64),Buffer.from([8,2,0,0,0])])),chunk('IDAT',z.deflateSync(b)),chunk('IEND',Buffer.alloc(0))]))
}
let parts
function box(from,to,i,over={}){
 let faces={}
 for(let d of ['north','south','west','east','up','down']){
  const [dx,dy,dz]=to.map((v,k)=>v-from[k]),t=over[d]??i
  const w=['west','east'].includes(d)?dz:dx,h=['up','down'].includes(d)?dz:dy
  const u=t%4*4,v=Math.floor(t/4)*4
  faces[d]={texture:'#skin',uv:[u,v,u+w/4,v+h/4]}
 }
 parts.push({from,to,faces})
}
function model(id,block=false){
 let skin=mod+':'+(block?'block/'+rig:id)
 put(a+'models/'+id+'.json',{parent:'minecraft:block/block',textures:{particle:skin,skin,...(block?{socket:'mekanism:block/sps_port'}:{})},elements:parts,...(block?{}:{display:{
 gui:{rotation:[20,-19,0],translation:[0,0,0],scale:[1.19,1.19,1.19]},
 ground:{rotation:[0,0,0],translation:[0,3,0],scale:[.5,.5,.5]},
 fixed:{rotation:[0,180,0],translation:[0,0,0],scale:[.9,.9,.9]},
 thirdperson_righthand:{rotation:[75,45,0],translation:[0,3,0],scale:[.55,.55,.55]},
 firstperson_righthand:{rotation:[0,-20,0],translation:[0,2,0],scale:[.6,.6,.6]}
 }})})
}
let ids=['rtx_2060_ti','rtx_3060_ti','rtx_3090_ti','rtx_4090_ti','rtx_5090_ti','cmp_170hx']
let colors=[0x57c699,0x4bc3ee,0xef643d,0xc7a3ff,0xdafb68,0xd39b4c]
for(let j=0;j<11;j++){
 let empty=j>=6,i=empty?[0,1,3,4,5][j-6]:j
 let id='item/'+(empty?['rtx_20','rtx_30','rtx_40','rtx_50','cmp'][j-6]+'_housing':ids[i])
 const base=[0x516a70,0x597789,0x575360,0x808996,0x414c5a,0x696e70][i]
 texture(id,colors[i],base)
 parts=[]
 // Shared outer shell, including the end plates and the top accent.
 for(let z=6;z<10;z++){
  const skin=z==6?1:z==9?2:11
  if(empty){
   for(const x of [2,13])box([x,6,z],[x+1,11,z+1],skin,{up:z==8?3:0})
   for(const y of [6,10])box([3,y,z],[13,y+1,z+1],0,{up:z==8?3:0})
  }else box([2,6,z],[14,11,z+1],skin,{up:z==8?3:0,down:1,south:z==9?10:1,north:z==6?10:1})
 }
 model(id)
 if(!empty){
  let name='running/'+ids[i]
  let sprite='item/'+name
  texture(sprite,colors[i],base,true)
  let f=a+'models/'+id+'.json',m=JSON.parse(fs.readFileSync(root+f))
  put(a+'models/'+name+'.json',{...m,textures:{particle:mod+':'+sprite,skin:mod+':'+sprite}})
  m.overrides=[{predicate:{[mod+':running']:1},model:mod+':'+name}]
  put(f,m)
 }
}
texture('block/'+rig,0x5bcfbc,0x536373)
let variants={}
for(let led=0;led<3;led++){
 parts=[]
 for(const x of [0,15])for(const z of [0,15])box([x,0,z],[x+1,16,z+1],0,{up:2,down:1})
 for(const y of [0,7,15]){
  for(const x of [0,15])box([x,y,1],[x+1,y+1,15],0,{up:2})
  box([1,y,0],[15,y+1,1],0,{up:2,north:y===7?1:0})
  if(y!==7)box([1,y,15],[15,y+1,16],0,{up:2})
 }
 for(const y of [1,8])box([1,y,1],[15,y+1,14],1,{up:4,north:9})
 box([1,1,14],[15,15,15],9,{north:12,south:13})
 box([5,5,15],[11,11,16],1)
 parts.at(-1).faces.south={texture:'#socket',uv:[5,5,11,11]}
 box([1,14,0],[3,15,1],[6,8,7][led])
 model('block/'+rig+led,true)
 ;['north','east','south','west'].forEach((d,i)=>variants['facing='+d+',led='+led]={model:mod+':block/'+rig+led,y:90*i})
}
put(a+'blockstates/'+rig+'.json',{variants})
put(a+'models/item/'+rig+'.json',{parent:mod+':block/'+rig+'0'})
put(a+'sounds.json',{hum:{sounds:[{name:'mekanism:item/gravitational_modulation_unit',attenuation_distance:16}]}})
put('data/minecraft/tags/blocks/mineable/pickaxe.json',{replace:false,values:[mod+':'+rig,mod+':asic_rock']})
put('data/'+mod+'/loot_tables/blocks/'+rig+'.json',{type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:mod+':'+rig,functions:[{function:'minecraft:copy_nbt',source:'block_entity',ops:['UpgradeInput','UpgradeOutput','Install','Public','Owner','OwnerName','To','Name','Items','Energy','Serial','Seq','Work','Paused','Remainders','Ticks','Coin','Mode','On'].map(k=>({source:k,target:'BlockEntityTag.'+k,op:'replace'}))}]}]}]})


