import {readFile} from 'node:fs/promises';
import {identity} from '../node/auth.mjs';
import {can} from '../node/permissions.mjs';
export function createItemRegister(db,{authenticate=request=>identity(request,db),allowed=user=>can(db,user,'web.menu.items'),readCatalogue=()=>readFile(new URL('../web/assets/items/catalogue-v1.json',import.meta.url),'utf8')}={}){
 return async request=>{
  const reply=(body,status=200)=>Response.json(body,{status,headers:{'Cache-Control':'private, no-store',Vary:'Cookie'}});
  if(request.method!=='GET')return reply({message:'Method not allowed'},405);
  const user=await authenticate(request);if(!user)return reply({message:'Sign in first.'},401);if(!await allowed(user))return reply({message:'Item registry access required.'},403);
  try{const data=JSON.parse(await readCatalogue());if(data.schemaVersion!==1||!Array.isArray(data.items)||data.items.length>1000||!Array.isArray(data.qualityTiers))throw Error();return reply(data);}catch{return reply({message:'The published item catalogue is temporarily unavailable.'},503);}
 };
}
