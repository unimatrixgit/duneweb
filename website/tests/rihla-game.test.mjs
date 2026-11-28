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
