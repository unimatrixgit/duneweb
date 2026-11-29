import test from 'node:test';
import assert from 'node:assert/strict';
import {randomUUID} from 'node:crypto';
import {BankFixture} from './postbank-fixture.mjs';
import {createOrganisationKeys,initializeOrganisationKeys,STAFF_OFFICE_ACCOUNT_ID} from '../node/organisation-keys.mjs';
import {entityId} from '../node/postbank-authority.mjs';
import {createImperialRaidCommerce,raidRecoveryId} from '../node/imperial-raid-commerce.mjs';
import {initializeImperialRaids,createImperialRaidOrders} from '../node/imperial-raid-orders.mjs';
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0');
async function fixture(){
 const db=new BankFixture(),query=db.query.bind(db);db.query=(sql,args=[])=>query(sql.replace(/\) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4/g,')').replace(/UNIQUE KEY \w+\(/g,'UNIQUE(').replace(/,INDEX \w+\([^)]*\)/g,''),args);
 await initializeImperialRaids(db);await initializeOrganisationKeys(db);let now=1000000000;
 for(const sql of ['CREATE TABLE site_accounts(id TEXT PRIMARY KEY,username TEXT,role TEXT,password_hash TEXT)','CREATE TABLE site_game_links(user_id TEXT,minecraft_uuid TEXT)','CREATE TABLE site_clans(id TEXT PRIMARY KEY)','CREATE TABLE site_clan_deeds(clan_id TEXT PRIMARY KEY)','CREATE TABLE site_clan_charters(clan_id TEXT PRIMARY KEY,key_id TEXT)','CREATE TABLE site_clan_members(user_id TEXT,clan_id TEXT)','CREATE TABLE site_claim_registry(organisation_kind TEXT,organisation_id TEXT)'])await db.query(sql);
 await db.query("INSERT INTO site_accounts VALUES(?,'synthetic_owner','citizen','synthetic-active-hash')",[id(10)]);await db.query('INSERT INTO site_game_links VALUES(?,?)',[id(10),id(1)]);
 for(const clan of [id(3),id(4)]){await db.query('INSERT INTO site_clans VALUES(?)',[clan]);await db.query('INSERT INTO site_clan_deeds VALUES(?)',[clan]);await db.query('INSERT INTO site_clan_charters VALUES(?,?)',[clan,randomUUID()]);}
 const entity=entityId('clan',id(3));await db.query("INSERT INTO pb_entities VALUES(?,'clan',?,'Synthetic clan',1,0)",[entity,id(3)]);await db.query("INSERT INTO pb_clients VALUES('CL0000000001',?,0)",[entity]);await db.query("INSERT INTO pb_packages VALUES(?,'CL0000000001','pb_connect',0,'synthetic',?,0,'active')",[id(20),id(10)]);
 await db.query("INSERT INTO pb_accounts(id,client_number,package_id,type_code,display_name,balance_minor,created_at) VALUES(1,'CL0000000001',?,'105','Synthetic clan account',10000000,0)",[id(20)]);await db.query("INSERT INTO pb_accounts(id,type_code,display_name,system_key,balance_minor,created_at) VALUES(2,'999','Synthetic Tax treasury','sys_tax_treasury',0,0)");
 const options={war:true,debit:true,protected:false,homeServer:'arrakis',version:1};
 const keys=createOrganisationKeys(db,{secret:'a'.repeat(64)});
 const commerce=createImperialRaidCommerce(db,db,keys,{clock:()=>now,verifyStorage:async()=>undefined,verifyCampaigns:false,warAuthority:async()=>({canManageWar:options.war}),bankAuthority:()=>async()=>({entities:[{id:entity,canPay:options.debit,canView:true}]}),readState:async()=>({wars:[],clans:[{id:id(3),name:'Ordering',lifecycle:'active',version:1,ownerUuid:id(1),members:[]},{id:id(4),name:'Target',lifecycle:'active',version:options.version,ownerUuid:id(9),protected:options.protected,members:[],claimRevision:1,homeServer:options.homeServer,homeBlock:{source:'minecraft',worldUuid:id(7),position:{x:12,y:80,z:30}}}]})});
 await commerce.ready();const service=createImperialRaidOrders(db,{...commerce,clock:()=>now});
 const intent=()=>({server:'arrakis',uuid:id(1),requestId:randomUUID(),orderingClanId:id(3),targetClanId:id(4),sourceAccountId:'1'});
 const accept=async()=>{const i=intent(),r=await service.execute({action:'prepare',...i});const response=await service.execute({action:'accept',server:'arrakis',orderId:r.order.id,eventId:randomUUID(),inputHash:r.order.inputHash,preflightNonce:r.order.preflightNonce,preflight:{...r.order.home,defendersOnline:0,spawnable:true,protected:false,observedAt:now}});return {intent:i,response};};
 const neutral=async p=>service.execute({action:'outcome',server:'arrakis',orderId:p.id,eventId:randomUUID(),outcome:'spawn_failed',startedAt:0,occurredAt:now,activeMillis:0});
 return{db,keys,commerce,service,intent,accept,neutral,options,close:()=>db.close()};
}
test('accepted raid uses the existing bank posting and scoped JARVIS key, with no key secret in the native receipt',async()=>{
 const f=await fixture();try{const {response:r}=await f.accept();assert.equal(r.state,'accepted');assert.equal((await f.db.first('SELECT balance_minor b FROM pb_accounts WHERE id=1')).b,7500000);assert.equal((await f.db.first('SELECT balance_minor b FROM pb_accounts WHERE id=2')).b,2500000);const key=await f.db.first('SELECT * FROM organisation_keys WHERE id=?',[r.order.receiptKeyId]);assert.equal(key.account_id,STAFF_OFFICE_ACCOUNT_ID);assert.equal(key.scope_id,'state:imperial-raid:'+r.order.id);assert.equal((await f.db.first('SELECT COUNT(*) n FROM pb_entries')).n,2);assert.equal(r.order.code,undefined);assert.equal(r.order.code_sealed,undefined);}finally{f.close();}
});
test('war authority, clan debit rights, protected targets and target backend are independent required guards',async()=>{
 for(const patch of [{war:false},{debit:false},{protected:true},{homeServer:'caladan'}]){const f=await fixture();try{Object.assign(f.options,patch);const r=await f.service.execute({action:'prepare',...f.intent()});assert.equal(r.state,'rejected');assert.equal(r.charged,false);assert.equal((await f.db.first('SELECT COUNT(*) n FROM pb_orders')).n,0);}finally{f.close();}}
});
test('a missing current game link cannot order or cancel another actor’s request',async()=>{
 const f=await fixture();try{await assert.rejects(f.service.execute({action:'prepare',...f.intent(),uuid:id(99)}),e=>e.status===403);assert.equal((await f.db.first('SELECT COUNT(*) n FROM organisation_keys')).n,0);}finally{f.close();}
});
test('neutral recovery reverses exactly the original fee once through the original accounts and receipt',async()=>{
 const f=await fixture();try{const {response:r}=await f.accept();await f.neutral(r.order);const row=await f.db.first('SELECT * FROM jarvis_imperial_raid_orders WHERE id=?',[r.order.id]);const refund=()=>f.db.transaction(tx=>f.commerce.refund(tx,row));const a=await refund(),b=await refund();assert.deepEqual(a,b);assert.equal(a.refundOrderId,raidRecoveryId(r.order.id));assert.equal((await f.db.first('SELECT balance_minor b FROM pb_accounts WHERE id=1')).b,10000000);assert.equal((await f.db.first('SELECT balance_minor b FROM pb_accounts WHERE id=2')).b,0);assert.equal((await f.db.first('SELECT COUNT(*) n FROM pb_orders')).n,2);assert.equal((await f.db.first('SELECT COUNT(*) n FROM pb_entries')).n,4);assert.equal((await f.db.first('SELECT COUNT(*) n FROM organisation_keys')).n,2);}finally{f.close();}
});
test('an unavailable treasury cannot mint or falsely mark a recovery paid',async()=>{
 const f=await fixture();try{const {response:r}=await f.accept();await f.neutral(r.order);await f.db.query('UPDATE pb_accounts SET balance_minor=1 WHERE id=2');const row=await f.db.first('SELECT * FROM jarvis_imperial_raid_orders WHERE id=?',[r.order.id]);await assert.rejects(f.db.transaction(tx=>f.commerce.refund(tx,row)),e=>e.status===409);assert.equal((await f.db.first('SELECT COUNT(*) n FROM pb_orders')).n,1);assert.equal((await f.db.first('SELECT COUNT(*) n FROM organisation_keys')).n,1);assert.equal((await f.db.first('SELECT state FROM jarvis_imperial_raid_jobs')).state,'queued');}finally{f.close();}
});
test('a refund cannot be redirected to a different account or amount',async()=>{
 const f=await fixture();try{const {response:r}=await f.accept();await f.neutral(r.order);const row=await f.db.first('SELECT * FROM jarvis_imperial_raid_orders WHERE id=?',[r.order.id]);for(const patch of [{sourceAccountId:'2'},{feeMinor:'5000000'}]){const changed={...row,accepted_json:JSON.stringify({...r.order,...patch})};await assert.rejects(f.db.transaction(tx=>f.commerce.refund(tx,changed)),e=>e.status===409);}assert.equal((await f.db.first('SELECT COUNT(*) n FROM pb_orders')).n,1);}finally{f.close();}
});
