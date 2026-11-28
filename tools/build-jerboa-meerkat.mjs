// Runes and Dunes meerkat geometry, adapted for native item-display rendering.
// TheFluffycart55, MIT as declared by the author's Modrinth project.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
export function meerkatModels(){
 const source=fs.readFileSync(path.join(root,'network/content-assets/ecology/vendor/runes-and-dunes/MeerkatModel.java.txt'),'utf8');
 const parts=new Map([['partdefinition',{at:[0,0,0],rotation:[0,0,0]}]]),elements=[];
 const numbers=s=>s.split(',').map(x=>Number(x.trim().replace(/F$/,'')));
 for(const statement of source.split(';')){
  const declaration=statement.match(/PartDefinition (\w+) = (\w+)\.addOrReplaceChild\("([^"]+)"/);if(!declaration)continue;
  const [,name,parent]=declaration,pose=statement.match(/PartPose\.(offset(?:AndRotation)?)\(([^)]+)\)/);if(!pose)throw Error('Pose missing: '+name);
  const values=numbers(pose[2]),ancestor=parts.get(parent);if(!ancestor)throw Error('Parent missing: '+parent);
  const at=values.slice(0,3).map((v,i)=>v+ancestor.at[i]),angles=values.slice(3);parts.set(name,{at,rotation:angles});
  for(const box of statement.matchAll(/texOffs\((\d+), (\d+)\)\.addBox\(([-\d.F]+), ([-\d.F]+), ([-\d.F]+), ([-\d.F]+), ([-\d.F]+), ([-\d.F]+),/g)){
   const u=+box[1],v=+box[2],[x,y,z,w,h,d]=box.slice(3).map(n=>Number(n.replace('F',''))),uv=(a,b,c,e)=>[a,b,c,e].map(n=>n*16/36);
   const faces={west:{uv:uv(u,v+d,u+d,v+d+h)},north:{uv:uv(u+d,v+d,u+d+w,v+d+h)},east:{uv:uv(u+d+w,v+d,u+2*d+w,v+d+h)},south:{uv:uv(u+2*d+w,v+d,u+2*d+2*w,v+d+h)},up:{uv:uv(u+d,v,u+d+w,v+d)},down:{uv:uv(u+d+w,v,u+d+2*w,v+d)}};
   for(const face of Object.values(faces))face.texture='#fur';
   const element={from:[8+at[0]+x,24-at[1]-y-h,8+at[2]+z],to:[8+at[0]+x+w,24-at[1]-y,8+at[2]+z+d],faces};
   if(angles.some(a=>a!==0))element.rotation={origin:[8+at[0],24-at[1],8+at[2]],axis:'x',angle:Math.round(-angles[0]*180/Math.PI/22.5)*22.5};
   elements.push({part:name,element,at});
  }
 }
 if(elements.length!==12)throw Error('Upstream model geometry changed: '+elements.length);
 const make=frame=>({textures:{fur:'dunerealms:entity/jerboa'},elements:elements.map(({part,element,at})=>{
  const copy=structuredClone(element);if(frame&&/^(?:foot_left|foot_right|cube_r1|cube_r2)$/.test(part))copy.rotation={origin:[8+at[0],24-at[1],8+at[2]],axis:'x',angle:(part==='foot_left'||part==='cube_r2'?1:-1)*frame*22.5};return copy;
 })});
 return {jerboa:make(0),jerboa_walk_left:make(1),jerboa_walk_right:make(-1)};
}
