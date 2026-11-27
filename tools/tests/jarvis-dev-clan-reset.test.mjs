import test from 'node:test';import assert from 'node:assert/strict';import {randomUUID} from 'node:crypto';
import {BankFixture} from '../../website/tests/postbank-fixture.mjs';
import {createDevKeyAuthority} from '../jarvis-dev-key.mjs';
import {clanResetManifest,executeClanReset} from '../jarvis-dev-clan-reset.mjs';
function fixture(){const db=new BankFixture();db.sqlite.exec(`
 CREATE TABLE site_accounts(id TEXT PRIMARY KEY,username TEXT);
 CREATE TABLE site_clans(id TEXT PRIMARY KEY,name TEXT,owner_id TEXT,active INT,version INT,updated_at INT);
 CREATE TABLE site_clan_institutions(clan_id TEXT PRIMARY KEY,institution_key TEXT);
 CREATE TABLE site_clan_members(user_id TEXT PRIMARY KEY,clan_id TEXT,clan_role TEXT);
 CREATE TABLE site_clan_requests(clan_id TEXT,user_id TEXT,status TEXT,updated_at INT);
 CREATE TABLE account_audit(id TEXT PRIMARY KEY,actor_id TEXT,action TEXT,details TEXT,created_at INT);
 INSERT INTO site_accounts VALUES('owner','unimatrix999');
 INSERT INTO site_clans VALUES('mine','My house','owner',1,1,0),('official','Office','other',1,1,0),('test','Test','other',1,1,0);
 INSERT INTO site_clan_institutions VALUES('official','house');
 INSERT INTO site_clan_members VALUES('owner','mine','owner'),('blue','mine','member'),('office-member','official','member'),('test-member','test','member');
 INSERT INTO site_clan_requests VALUES('test','applicant','pending',0);`);return db;}
test('signed dev key executes actual clan SQL, keeps protected rosters, and cannot repeat the batch',async()=>{
 const db=fixture(),actor={id:'developer'},authority=createDevKeyAuthority({secret:'ab'.repeat(32),environment:'test',authorize:async u=>u.id===actor.id});
 try{const result=await db.transaction(async tx=>{
  const manifest=await clanResetManifest(tx,'unimatrix999'),issued=await authority.issue(actor,manifest),record=await authority.verify(actor,issued.key,manifest);
  const result=await executeClanReset(tx,{record,expectedManifest:manifest,batchId:'test-reset'});
  assert.equal((await executeClanReset(tx,{record,expectedManifest:manifest,batchId:'test-reset'})).replayed,true);return result;
 });assert.equal(result.archived,1);assert.equal((await db.first("SELECT active FROM site_clans WHERE id='test'")).active,0);
 assert.deepEqual((await db.query('SELECT user_id FROM site_clan_members ORDER BY user_id')).map(r=>r.user_id),['blue','office-member','owner']);
 assert.equal((await db.first("SELECT status FROM site_clan_requests WHERE clan_id='test'")).status,'closed');
 assert.equal((await db.query("SELECT id FROM account_audit WHERE action='dev-clan-reset-complete'")).length,1);
 }finally{db.close();}
});
test('failure rolls back all reset steps and audit, allowing a clean retry',async()=>{
 const db=fixture();try{await assert.rejects(db.transaction(async tx=>{
 const manifest=await clanResetManifest(tx,'unimatrix999');await executeClanReset(tx,{record:{id:randomUUID(),manifest,manifestHash:'test'},expectedManifest:manifest,batchId:'rollback'});throw Error('Injected');
 }),/Injected/);assert.equal((await db.first("SELECT active FROM site_clans WHERE id='test'")).active,1);assert.equal((await db.query('SELECT id FROM account_audit')).length,0);
 }finally{db.close();}
});
