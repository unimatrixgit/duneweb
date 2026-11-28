import fs from 'node:fs';
import {fileURLToPath} from 'node:url';

const source=fs.readFileSync(fileURLToPath(new URL('../network/content-assets/planet-artwork/flat-sand/default_sand.png',import.meta.url)));
const table=Array.from({length:256},(_,n)=>{for(let i=0;i<8;i++)n=(n&1)?0xedb88320^(n>>>1):n>>>1;return n>>>0;});
function crc(bytes){let n=0xffffffff;for(const b of bytes)n=table[(n^b)&255]^(n>>>8);return (n^0xffffffff)>>>0;}
// Palette-only build transform: preserve the source's exact grain and seamless tile.
export function palette(rgb,contrast=.3,darken=1){
 const out=Buffer.from(source);if(out[25]!==3)throw Error('Pinned indexed sand PNG required');
 for(let i=8;i<out.length;){const n=out.readUInt32BE(i),type=out.subarray(i+4,i+8).toString();
  if(type==='PLTE'){const start=i+8;let mean=0;for(let j=0;j<n;j+=3)mean+=(out[start+j]+out[start+j+1]+out[start+j+2])/3;mean/=n/3;
   for(let j=0;j<n;j+=3){const l=(out[start+j]+out[start+j+1]+out[start+j+2])/3-mean;for(let c=0;c<3;c++)out[start+j+c]=Math.max(0,Math.min(255,Math.round((rgb[c]+l*contrast)*darken)));}
   out.writeUInt32BE(crc(out.subarray(i+4,i+8+n)),i+8+n);
  }i+=12+n;
 }return out;
}
export const sandPalettes=Object.freeze({guild:[225,212,168],arrakis:[219,197,143],caladan:[228,222,191],giedi_prime:[138,130,105],giedi_prime_nether:[90,84,66],kaitain:[234,203,143],sigma_draconis_iv:[205,208,201],sigma_draconis_iv_the_end:[193,195,211]});
export function sandEntries(planet){
 const rgb=sandPalettes[planet];if(!rgb)throw Error('Unknown sand palette');const entries=new Map(),base='assets/minecraft/textures/block/';
 for(const name of ['sand','red_sand','suspicious_sand_0','suspicious_sand_1','suspicious_sand_2','suspicious_sand_3']){
  entries.set(base+name+'.png',palette(rgb,.3,name==='sand'?1:.93));
  // Explicitly mask lower-priority normal/specular maps; no shader relief or shine.
  entries.set(base+name+'_n.png',palette([128,128,255],0));
  entries.set(base+name+'_s.png',palette([0,0,0],0));
 }return entries;
}
