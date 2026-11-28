import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createGameRihlaAPI} from '../node/rihla.mjs';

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
 assert.equal((await handle(request({action:'collect',uuid:recipient,number:posted.number}))).status,400);
});
