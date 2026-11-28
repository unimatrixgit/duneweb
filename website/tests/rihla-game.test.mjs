import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createGameRihlaAPI,ensureRihlaAccount,RIHLA_SCHEMA} from '../node/rihla.mjs';
import {BankFixture} from './postbank-fixture.mjs';
import {createRihlaFeePoster} from '../node/rihla-postbank.mjs';

const actor='00000000-0000-0000-0000-000000000001';
const recipient='00000000-0000-0000-0000-000000000002';
const settings={GAME_LINK_SECRET:'r'.repeat(32)};
const resolve=async id=>id===actor?{id,username:'Alice'}:id===recipient?{id,username:'Bob'}:null;
const request=(body,token=settings.GAME_LINK_SECRET)=>new Request('https://example.test/internal/game/rihla',{
 method:'POST',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(body)
});

test('Rihla native quote uses current linked actors and central integer tax',async()=>{
 const handle=createGameRihlaAPI(null,{},settings,{resolve});
 for(const [amount,tax] of [['3000.00','3000'],['3000.01','15001'],['0.01','1']]){
  const response=await handle(request({action:'quote',uuid:actor,recipientUuid:recipient,amount}));
  assert.equal(response.status,200);
  const quote=await response.json();
  assert.equal(quote.taxMinor,tax);
  assert.equal(quote.recipientName,'Bob');
 }
 assert.equal((await handle(request({action:'quote',uuid:actor,recipientUuid:actor,amount:'1'}))).status,400);
 assert.equal((await handle(request({action:'read',uuid:actor,ownerId:recipient}))).status,400);
 assert.equal((await handle(request({action:'read',uuid:actor},'invalid'))).status,401);
 assert.equal((await handle(request({action:'read',uuid:'00000000-0000-0000-0000-000000000003'}))).status,403);
});

test('native statement binds all owner predicates to the linked account and preserves minor units',async()=>{
 const tx={
  first:async(sql,args)=>{
   assert.deepEqual(args,[actor]);
   return sql.includes('SUM(')?{total_minor:'250'}:
    {account_number:'RIA-OWNER',balance_minor:'9007199254740993',reserved_minor:'200'};
  },
  query:async(sql,args)=>{
   if(sql.startsWith('INSERT')){assert.equal(args[0],actor);return;}
   assert.deepEqual(args,[actor,actor]);
   return [{transaction_number:'RIA-TRANSFER',sender_id:recipient,sender_name:'Bob',
    recipient_name:'Alice',amount_minor:'250',tax_minor:'3',state:'created',created_at:1}];
  }
 };
 const handle=createGameRihlaAPI(null,{transaction:fn=>fn(tx)},settings,{resolve});
 const response=await handle(request({action:'read',uuid:actor}));
 assert.equal(response.status,200);
 assert.equal(response.headers.get('cache-control'),'no-store');
 const result=await response.json();
 assert.equal(result.balanceMinor,'9007199254740993');
 assert.equal(result.collectableMinor,'250');
 assert.deepEqual(result.transfers,[{number:'RIA-TRANSFER',direction:'received',counterparty:'Bob',
  amountMinor:'250',taxMinor:'3',state:'created',createdAt:1}]);
});

test('create holds amount plus tax once and only the sender can release it',async()=>{
 let reserved='0', transfer;
 const bank={transaction:fn=>fn({
  first:async(sql,args)=>{
   if(sql.includes('FROM ria_accounts'))return {balance_minor:'1000',reserved_minor:reserved};
   if(sql.includes('jarvis_instance_id'))return transfer?.id===args[0]?transfer:null;
   if(sql.includes('FROM ria_transfers'))return transfer?.transaction_number===args[0]&&transfer.sender_id===args[1]?transfer:null;
   throw Error(sql);
  },
  query:async(sql,args)=>{
   if(sql.startsWith('INSERT INTO ria_accounts'))return;
   if(sql.startsWith('INSERT INTO ria_transfers')){
    const [id,transaction_number,sender_id,recipient_id,,,amount_minor,tax_minor]=args;
    transfer={id,transaction_number,sender_id,recipient_id,amount_minor,tax_minor,state:'created'};
   }else if(sql.startsWith('UPDATE ria_accounts')){
    assert.equal(args[1],actor);
    reserved=args[0];
   }else if(sql.startsWith('UPDATE ria_transfers')){
    assert.equal(args[0],transfer.id);
    transfer.state='cancelled';
   }else throw Error(sql);
  }
 })};
 const handle=createGameRihlaAPI(null,bank,settings,{resolve,reservationsEnabled:true});
 const terms={uuid:actor,recipientUuid:recipient,amount:'9.00'};
 const quote=await (await handle(request({action:'quote',...terms}))).json();
 const send={action:'create',...terms,quoteReference:quote.quoteReference,
  requestId:'00000000-0000-0000-0000-000000000010'};
 const unavailable=createGameRihlaAPI(null,bank,settings,{resolve});
 assert.equal((await unavailable(request(send))).status,503);
 assert.equal((await handle(request({...send,amount:'9.01'}))).status,409);
 assert.equal(reserved,'0');
 const response=await handle(request(send));
 assert.equal(response.status,201);
 const posted=await response.json();
 assert.equal(reserved,'909');
 assert.deepEqual(await (await handle(request(send))).json(),posted);
 assert.equal(reserved,'909');
 assert.equal((await handle(request({...send,requestId:'00000000-0000-0000-0000-000000000011'}))).status,409);
 assert.equal((await handle(request({action:'cancel',uuid:recipient,number:posted.number}))).status,404);
 assert.equal(reserved,'909');
 const cancel={action:'cancel',uuid:actor,number:posted.number};
 assert.equal((await (await handle(request(cancel))).json()).state,'cancelled');
 assert.equal(reserved,'0');
 assert.equal((await (await handle(request(cancel))).json()).state,'cancelled');
 assert.equal(reserved,'0');
 assert.equal((await handle(request({action:'collect',uuid:recipient,number:posted.number}))).status,503);
});

test('competing requests cannot overspend and a failed reservation rolls back its transfer',async()=>{
 const bank=new BankFixture();
 try{
  for(const sql of RIHLA_SCHEMA)bank.sqlite.exec(sql.replace(/,INDEX \w+\([^)]*\)/g,'')
    .replace(' ENGINE=InnoDB DEFAULT CHARSET=utf8mb4',''));
  await ensureRihlaAccount(bank,actor);
  await bank.query('UPDATE ria_accounts SET balance_minor=1000 WHERE owner_id=?',[actor]);
  const handle=createGameRihlaAPI(null,bank,settings,{resolve,reservationsEnabled:true});
  const terms={uuid:actor,recipientUuid:recipient,amount:'9.00'};
  const quote=await (await handle(request({action:'quote',...terms}))).json();
  const send={action:'create',...terms,quoteReference:quote.quoteReference,
   requestId:'00000000-0000-0000-0000-000000000010'};
  bank.sqlite.exec(`CREATE TRIGGER fail_hold BEFORE UPDATE OF reserved_minor ON ria_accounts
    BEGIN SELECT RAISE(ABORT,'simulated hold failure'); END`);
  assert.equal((await handle(request(send))).status,503);
  assert.equal(await bank.first('SELECT id FROM ria_transfers'),null);
  bank.sqlite.exec('DROP TRIGGER fail_hold');
  const attempts=await Promise.all([
   handle(request(send)),
   handle(request({...send,requestId:'00000000-0000-0000-0000-000000000011'}))
  ]);
  assert.deepEqual(attempts.map(result=>result.status).sort(),[201,409]);
  assert.equal((await bank.first('SELECT reserved_minor FROM ria_accounts WHERE owner_id=?',[actor])).reserved_minor,909);
  const posted=await attempts.find(result=>result.status===201).json();
  const account=()=>bank.first('SELECT balance_minor,reserved_minor FROM ria_accounts WHERE owner_id=?',[actor]);
  const cancelled=await Promise.all(Array.from({length:2},()=>handle(request({action:'cancel',uuid:actor,number:posted.number}))));
  assert.deepEqual(cancelled.map(result=>result.status),[200,200]);
  const finalBalance=await account();
  assert.equal(finalBalance.balance_minor,1000);
  assert.equal(finalBalance.reserved_minor,0);
 }finally{bank.close();}
});

test('recipient collection and funded Postbank fee settle atomically and only once',async()=>{
 const bank=new BankFixture();
 try{
  for(const sql of RIHLA_SCHEMA)bank.sqlite.exec(sql.replace(/,INDEX \w+\([^)]*\)/g,'')
    .replace(' ENGINE=InnoDB DEFAULT CHARSET=utf8mb4',''));
  await ensureRihlaAccount(bank,actor);
  await bank.query('UPDATE ria_accounts SET balance_minor=1000 WHERE owner_id=?',[actor]);
  const postFee=createRihlaFeePoster({backingSystemKey:'sys_rihla_test'});
  const handle=createGameRihlaAPI(null,bank,settings,{resolve,postFee});
  const terms={uuid:actor,recipientUuid:recipient,amount:'9.00'};
  const quote=await (await handle(request({action:'quote',...terms}))).json();
  const res=await handle(request({action:'create',...terms,quoteReference:quote.quoteReference,
   requestId:'00000000-0000-0000-0000-000000000010'}));
  assert.equal(res.status,201);
  const {number}=await res.json();
  const collect={action:'collect',uuid:recipient,number};
  assert.equal((await handle(request({...collect,uuid:actor}))).status,404);
  assert.equal((await handle(request(collect))).status,503);
  const addAccount=key=>bank.query("INSERT INTO pb_accounts(system_key,type_code,display_name,balance_minor,created_at) VALUES(?,'999','Fixture',100,0)",[key]);
  await addAccount('sys_rihla_test');
  await addAccount('sys_tax_treasury');
  bank.sqlite.exec(`CREATE TRIGGER fail_settlement BEFORE UPDATE OF state ON ria_transfers
   BEGIN SELECT RAISE(ABORT,'simulated RIA settlement failure'); END`);
  assert.equal((await handle(request(collect))).status,503);
  assert.equal(await bank.first('SELECT id FROM pb_orders'),null);
  assert.equal((await bank.first('SELECT reserved_minor FROM ria_accounts WHERE owner_id=?',[actor])).reserved_minor,909);
  bank.sqlite.exec('DROP TRIGGER fail_settlement');
  const results=await Promise.all(Array.from({length:2},()=>handle(request(collect))));
  assert.deepEqual(results.map(result=>result.status),[200,200]);
  for(const result of results)assert.equal((await result.json()).state,'paid');
  const accounts=await bank.query('SELECT balance_minor,reserved_minor FROM ria_accounts ORDER BY owner_id');
  assert.deepEqual(accounts.map(row=>[row.balance_minor,row.reserved_minor]),[[91,0],[900,0]]);
  const bankAccounts=await bank.query('SELECT balance_minor FROM pb_accounts ORDER BY id');
  assert.deepEqual(bankAccounts.map(row=>row.balance_minor),[91,109]);
  const entries=await bank.query('SELECT amount_minor FROM pb_entries ORDER BY id');
  assert.deepEqual(entries.map(row=>row.amount_minor),[-9,9]);
  const order=await bank.first('SELECT actor_id,memo,state FROM pb_orders');
  assert.equal(order.memo,'Rihla settlement fee');
  assert.equal(order.state,'posted');
  assert(![actor,recipient].includes(order.actor_id));
 }finally{bank.close();}
});
