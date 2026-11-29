import {createHash} from 'node:crypto';
import {OFFICIAL_ACCOUNT} from './official-account.mjs';
import {createStaffHomeBlockKeys} from './staff-homeblock-keys.mjs';
const first=async(db,sql,args=[])=>db.first?db.first(sql,args):(await db.query(sql,args))[0]||null;
const digest=value=>createHash('sha256').update(value).digest('hex');
export async function ownerHomeBlockAuthority(db,clanId=null){
 const actor=await first(db,"SELECT a.id,a.username FROM site_accounts a JOIN org_control_principals p ON p.user_id=a.id WHERE a.id=? AND a.username='unimatrix999' AND a.password_hash NOT LIKE '!%' AND p.principal_kind='owner'",[OFFICIAL_ACCOUNT.ownerId]);
 if(!actor)throw Error('Existing protected Owner authority required');
 const clans=await db.query('SELECT id,name FROM site_clans WHERE owner_id=? AND active=1',[actor.id]);
 if(clans.length!==1||clanId&&clans[0].id!==clanId)throw Error('Exactly one matching active owned clan required');
 return {actor,clan:clans[0]};
}
export async function ownerHomeBlockPlan(db){
 const {actor,clan}=await ownerHomeBlockAuthority(db);
 const row=await first(db,"SELECT snapshot_json,revision FROM site_claim_registry WHERE organisation_kind='clan' AND organisation_id=?",[clan.id]);
 if(!row||!JSON.parse(row.snapshot_json).homeBlock)throw Error('The clan has no Home Block to release');
 return {actorId:actor.id,clanId:clan.id,clanName:clan.name,revision:Number(row.revision),snapshotHash:digest(row.snapshot_json),homeBlockId:JSON.parse(row.snapshot_json).homeBlock.id};
}
export async function applyOwnerHomeBlockRelease(db,keys,plan,{requestId}={}){
 const {actor}=await ownerHomeBlockAuthority(db,plan.clanId);
 if(plan.actorId!==actor.id)throw Error('Owner release plan identity mismatch');
 const prior=await first(db,"SELECT fields_json,manifest_json,state FROM jarvis_generated_instructions WHERE request_id=? AND action_id='claims.remove-homeblock'",[requestId]);
 if(prior){const fields=JSON.parse(prior.fields_json),manifest=JSON.parse(prior.manifest_json);if(fields.kind!=='clan'||fields.id!==plan.clanId||fields.expectedRevision!==plan.revision||manifest.actorId!==actor.id||manifest.snapshotHash!==plan.snapshotHash)throw Error('Release reference belongs to another instruction');}
 else{const current=await ownerHomeBlockPlan(db);if(JSON.stringify(current)!==JSON.stringify(plan))throw Error('Home Block changed; review a fresh release plan');}
 const service=createStaffHomeBlockKeys(db,keys,{authorizeStaff:async(user,tx)=>{
  await tx.query('SELECT id FROM site_accounts WHERE id=? FOR UPDATE',[actor.id]);
  await tx.query('SELECT user_id FROM org_control_principals WHERE user_id=? FOR SHARE',[actor.id]);
  await tx.query('SELECT id FROM site_clans WHERE id=? FOR UPDATE',[plan.clanId]);
  if(!prior){const current=await first(tx,"SELECT snapshot_json,revision FROM site_claim_registry WHERE organisation_kind='clan' AND organisation_id=?",[plan.clanId]);if(!current||Number(current.revision)!==plan.revision||digest(current.snapshot_json)!==plan.snapshotHash)throw Error('Home Block changed; review a fresh release plan');}
  return user.id===(await ownerHomeBlockAuthority(tx,plan.clanId)).actor.id;
 }});
 const key=await service.issue(actor,{kind:'clan',id:plan.clanId,expectedRevision:plan.revision,ticketId:'owner-home-reset',reason:'Owner requested a free Home Block reset',requestId});
 await service.apply(actor,{keyId:key.keyId,requestId});
 const saved=await first(db,'SELECT manifest_json FROM jarvis_generated_instructions WHERE key_id=?',[key.keyId]);
 return {released:true,...JSON.parse(saved.manifest_json).receipt};
}
