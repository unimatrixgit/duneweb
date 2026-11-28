// Runes and Dunes red panda, pinned MIT source, adapted as a small quadrupedal jerboa.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const vertices=(from,to)=>[from[0],to[0]].flatMap(x=>[from[1],to[1]].flatMap(y=>[from[2],to[2]].map(z=>[x,y,z])));
const bounds=points=>({from:[0,1,2].map(i=>Math.min(...points.map(p=>p[i]))),to:[0,1,2].map(i=>Math.max(...points.map(p=>p[i])))});
const uv=(...n)=>n.map(v=>v/4);
const scaleVec=([x,y,z])=>[8+(x-8)*.68,y*.68,8+(z-8)*.68];
export function redPandaJerboaModels(){
 const source=fs.readFileSync(path.join(root,'network/content-assets/ecology/vendor/runes-and-dunes/RedPandaModel.java.txt'),'utf8');
 const parts=new Map([['partdefinition',{at:[0,0,0]}]]),elements=[];
 const numbers=s=>s.split(',').map(x=>Number(x.trim().replace(/F$/,'')));
 for(const statement of source.split(';')){
  const declaration=statement.match(/PartDefinition (\w+) = (\w+)\.addOrReplaceChild\("([^"]+)"/);if(!declaration)continue;
  const [,name,parent]=declaration,pose=statement.match(/PartPose\.(offset(?:AndRotation)?)\(([^)]+)\)/);
  if(!pose||!parts.has(parent))throw Error('Source part missing: '+name);
  const values=numbers(pose[2]),ancestor=parts.get(parent),at=values.slice(0,3).map((v,i)=>v+ancestor.at[i]),angle=values[3]||0;
  parts.set(name,{at});
  for(const box of statement.matchAll(/texOffs\((\d+),\s*(\d+)\)\.addBox\(([-\d.F]+),\s*([-\d.F]+),\s*([-\d.F]+),\s*([-\d.F]+),\s*([-\d.F]+),\s*([-\d.F]+),/g)){
   const u=+box[1],v=+box[2],[x,y,z,w,h,d]=box.slice(3).map(n=>Number(n.replace('F','')));
   let faces={west:{uv:uv(u,v+d,u+d,v+d+h)},north:{uv:uv(u+d,v+d,u+d+w,v+d+h)},east:{uv:uv(u+d+w,v+d,u+2*d+w,v+d+h)},south:{uv:uv(u+2*d+w,v+d,u+2*d+2*w,v+d+h)},up:{uv:uv(u+d,v,u+d+w,v+d)},down:{uv:uv(u+d+w,v,u+d+2*w,v+d)}};
   const origin=[8+at[0],24-at[1],8+at[2]],from=[origin[0]+x,origin[1]-y-h,origin[2]+z],to=[origin[0]+x+w,origin[1]-y,origin[2]+z+d];
   let shape={from,to};
   if(angle){
    const sign=angle>0?-1:1; // bake source +/- 90-degree rotations into axis-aligned geometry.
    shape=bounds(vertices(from,to).map(([a,b,c])=>[a,origin[1]-sign*(c-origin[2]),origin[2]+sign*(b-origin[1])]));
    const map=sign>0?{north:'up',south:'down',up:'south',down:'north'}:{north:'down',south:'up',up:'north',down:'south'};
    faces=Object.fromEntries(Object.entries(faces).map(([key,face])=>[map[key]||key,face]));
   }
   if(name==='tail_r1'){const center=(shape.from[0]+shape.to[0])/2;shape.from[0]=center-1;shape.to[0]=center+1;}
   for(const face of Object.values(faces))face.texture='#fur';
   elements.push({part:name,element:{from:scaleVec(shape.from),to:scaleVec(shape.to),faces}});
  }
 }
 if(elements.length!==10||elements.filter(e=>/^leg_/.test(e.part)).length!==4)throw Error('Unexpected quadruped source geometry');
 const make=frame=>({textures:{fur:'dunerealms:entity/jerboa',particle:'#fur'},elements:elements.map(({part,element})=>{
  const copy=structuredClone(element);
  if(frame&&/^leg_/.test(part)){copy.rotation={origin:[(copy.from[0]+copy.to[0])/2,copy.to[1],(copy.from[2]+copy.to[2])/2],axis:'x',angle:22.5*frame*(['leg_l1','leg_rdr2'].includes(part)?1:-1)};}
  return copy;
 })});
 const curled=make(0);
 // Compress the same quadruped into a low defensive huddle without changing carrier mechanics.
 for(const element of curled.elements){for(const key of ['from','to']){element[key][1]*=.65;element[key][2]=8+(element[key][2]-8)*.55;}}
 return {jerboa:make(0),jerboa_walk_left:make(1),jerboa_walk_right:make(-1),jerboa_curled:curled};
}
