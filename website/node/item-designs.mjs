import {createHash} from 'node:crypto';
import {STAFF_OFFICE_ACCOUNT_ID} from './organisation-keys.mjs';
import {validateItemDesign} from '../control-panel/public/item-design-model.mjs';

export const ITEM_DESIGN_SCHEMA=[
 'CREATE TABLE IF NOT EXISTS jarvis_item_designs(id CHAR(36) PRIMARY KEY,revision INT NOT NULL,key_id CHAR(36) NOT NULL,author_id CHAR(36) NOT NULL,design_json TEXT NOT NULL,fingerprint CHAR(64) NOT NULL,created_at BIGINT NOT NULL,updated_at BIGINT NOT NULL)',
 'CREATE TABLE IF NOT EXISTS jarvis_item_design_versions(key_id CHAR(36) PRIMARY KEY,design_id CHAR(36) NOT NULL,revision INT NOT NULL,author_id CHAR(36) NOT NULL,design_json TEXT NOT NULL,fingerprint CHAR(64) NOT NULL,created_at BIGINT NOT NULL,UNIQUE KEY item_design_revision(design_id,revision))'
];
export async function initializeItemDesigns(db){for(const sql of ITEM_DESIGN_SCHEMA)await db.query(sql+' ENGINE=InnoDB DEFAULT CHARSET=utf8mb4');}
const uuid=value=>typeof value==='string'&&/^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i.test(value);
const first=async(store,sql,args=[])=>(await store.query(sql,args))[0]||null;
const hash=raw=>createHash('sha256').update(raw).digest('hex');
function record(row){if(!row)return null;if(hash(row.design_json)!==row.fingerprint)throw Error('Item definition requires review.');return {id:row.design_id||row.id,revision:Number(row.revision),keyId:row.key_id,authorId:row.author_id,design:JSON.parse(row.design_json),state:'draft'};}

// Drafts and their immutable versions reuse the system-key transaction. They do
// not publish a native file, issue inventory, charge money or unlock a rarity.
export function createItemDesigns(db,keys,{authorize,clock=Date.now}={}){
 if(typeof authorize!=='function'||!keys)throw TypeError('A current item-editor authority adapter is required.');
 const allowed=async(actor,store)=>{if(!uuid(actor?.id)||await authorize(actor,store)!==true)throw Error('Item definition management required.');};
 return Object.freeze({
  async list(actor){await allowed(actor,db);return (await db.query('SELECT * FROM jarvis_item_designs ORDER BY updated_at DESC,id LIMIT 1000')).map(record);},
  async version(actor,{id,revision}){
   await allowed(actor,db);if(!uuid(id)||!Number.isSafeInteger(revision)||revision<1||revision>999999)throw TypeError('Choose a saved item definition revision.');
   const row=await first(db,'SELECT v.*,k.account_id issuer,k.key_type,k.scope_id,k.revoked_at FROM jarvis_item_design_versions v JOIN organisation_keys k ON k.id=v.key_id WHERE v.design_id=? AND v.revision=?',[id.toLowerCase(),revision]);
   if(!row||row.issuer!==STAFF_OFFICE_ACCOUNT_ID||row.key_type!=='item-definition'||row.revoked_at!==null||row.scope_id!==`item:${id.toLowerCase()}:v${revision}`)throw Error('Item definition revision unavailable.');
   const saved=record(row);saved.design=validateItemDesign(saved.design);return saved;
  },
  async save(actor,{id,revision,design}){
   await allowed(actor,db);if(!uuid(id)||!Number.isSafeInteger(revision)||revision<0||revision>=999999)throw TypeError('Use the current item definition and revision.');
   id=id.toLowerCase();const validated=validateItemDesign(design),raw=JSON.stringify(validated),fingerprint=hash(raw),next=revision+1,now=clock();
   const grant=await keys.issue({accountId:STAFF_OFFICE_ACCOUNT_ID,keyType:'item-definition',scopeId:`item:${id}:v${next}`,authorize:async(tx,{keyId})=>{
    await allowed(actor,tx);
    const prior=await first(tx,'SELECT * FROM jarvis_item_design_versions WHERE design_id=? AND revision=?',[id,next]);
    if(prior){if(prior.fingerprint!==fingerprint||prior.author_id!==actor.id)throw Error('Item definition revision conflict. Refresh before saving.');return;}
    const current=await first(tx,'SELECT * FROM jarvis_item_designs WHERE id=? FOR UPDATE',[id]);
    if(Number(current?.revision||0)!==revision)throw Error('Item definition changed. Refresh before saving.');
    await tx.query('INSERT INTO jarvis_item_design_versions(key_id,design_id,revision,author_id,design_json,fingerprint,created_at) VALUES(?,?,?,?,?,?,?)',[keyId,id,next,actor.id,raw,fingerprint,now]);
    if(current)await tx.query('UPDATE jarvis_item_designs SET revision=?,key_id=?,author_id=?,design_json=?,fingerprint=?,updated_at=? WHERE id=?',[next,keyId,actor.id,raw,fingerprint,now,id]);
    else await tx.query('INSERT INTO jarvis_item_designs(id,revision,key_id,author_id,design_json,fingerprint,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?)',[id,next,keyId,actor.id,raw,fingerprint,now,now]);
   }});
   const saved=await first(db,'SELECT * FROM jarvis_item_design_versions WHERE key_id=?',[grant.id]);
   if(!saved||saved.design_id!==id||saved.fingerprint!==fingerprint||saved.author_id!==actor.id)throw Error('Item definition revision conflict. Refresh before saving.');
   return {...record(saved),replayed:!grant.created};
  }
 });
}
