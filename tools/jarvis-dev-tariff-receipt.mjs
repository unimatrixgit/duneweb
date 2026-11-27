// Root-only companion to the fixed-file publication script, never a web route.
import {createDevKeyAuthority} from './jarvis-dev-key.mjs';
import {randomBytes,randomUUID} from 'node:crypto';
import {createRequire} from 'node:module';
let raw='';for await(const part of process.stdin)raw+=part;
if(process.getuid?.()!==0||raw.length>65536||!['--issue','--complete','--failed'].includes(process.argv[2]))throw Error('Fixed developer publication command required');
const data=JSON.parse(raw),mode=process.argv[2],actor={id:'server-root'};
process.loadEnvFile('/home/dunerealms/.config/dunerealms.env');
const require=createRequire('/home/dunerealms/apps/dunerealms/current/node/mysql.mjs'),mysql=require('mysql2/promise');
const db=await mysql.createConnection({host:process.env.DB_HOST||'127.0.0.1',port:Number(process.env.DB_PORT||3306),user:process.env.DB_USER,password:process.env.DB_PASSWORD,database:process.env.DB_NAME,multipleStatements:false});
try{
 let details,action;
 if(mode==='--issue'){
  if(data.action!=='tariff-publication'||data.batchId!=='tariff-guide-20261118-v1'||!Array.isArray(data.files)||data.files.length!==5)throw Error('Unexpected tariff manifest');
  const authority=createDevKeyAuthority({secret:randomBytes(32).toString('hex'),environment:'production',authorize:async who=>who.id===actor.id&&process.getuid()===0});
  const issued=await authority.issue(actor,data),record=await authority.verify(actor,issued.key,data);
  details={...issued.audit,batchId:data.batchId};action='dev-key-issued';
  await db.execute('INSERT INTO account_audit(id,actor_id,action,details,created_at) VALUES(?,?,?,?,?)',[record.id,'f3ffda37-01e4-41ea-b89d-fbeda82e453e',action,JSON.stringify(details),Date.now()]);
  console.log(JSON.stringify({record,audit:issued.audit}));
 }else{
  if(data.record?.manifest?.batchId!=='tariff-guide-20261118-v1'||typeof data.record?.id!=='string')throw Error('Publication receipt required');
  action=mode==='--complete'?'dev-tariff-published':'dev-tariff-failed';details={keyId:data.record.id,batchId:data.record.manifest.batchId,manifestHash:data.record.manifestHash,fileCount:data.record.manifest.files.length};
  await db.execute('INSERT INTO account_audit(id,actor_id,action,details,created_at) VALUES(?,?,?,?,?)',[randomUUID(),'f3ffda37-01e4-41ea-b89d-fbeda82e453e',action,JSON.stringify(details),Date.now()]);
  console.log(JSON.stringify({keyId:data.record.id,state:mode==='--complete'?'completed':'failed'}));
 }
}finally{await db.end();}
