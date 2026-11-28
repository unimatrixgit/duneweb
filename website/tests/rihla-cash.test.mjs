import {test} from 'node:test';
import assert from 'node:assert/strict';
import {BankFixture} from './postbank-fixture.mjs';
import {ensureRihlaAccount,RIHLA_SCHEMA} from '../node/rihla.mjs';
import {createRihlaCashLedger,RIHLA_CASH_SCHEMA} from '../node/rihla-cash.mjs';

test('funded notes issue once and only exact committed native surrender creates a private RIA voucher',async()=>{
 const bank=new BankFixture();
 try{
  for(const sql of [...RIHLA_SCHEMA,...RIHLA_CASH_SCHEMA])bank.sqlite.exec(sql.replace(/,INDEX \w+\([^)]*\)/g,'')
   .replace(/ ENGINE=InnoDB DEFAULT CHARSET=utf8mb4$/,''));
  const actor={id:'10000000-0000-0000-0000-000000000001'};
  const other={id:'10000000-0000-0000-0000-000000000002'};
  const uuid='10000000-0000-0000-0000-000000000003',server='arrakis';
  const withdrawal='10000000-0000-0000-0000-000000000004';
  const deposit='10000000-0000-0000-0000-000000000005';
  const next='10000000-0000-0000-0000-000000000006';
  const receipts=new Map();
  const cash=createRihlaCashLedger(bank,{readReceipt:(_tx,id)=>receipts.get(id),clock:()=>100});
  await ensureRihlaAccount(bank,actor.id);
  await bank.query('UPDATE ria_accounts SET balance_minor=1000 WHERE owner_id=?',[actor.id]);
  const prepare=(requestId,direction,pieces,owner=actor)=>cash(owner,{action:'cash_prepare',uuid,server,requestId,direction,pieces});
  const settle=(requestId,owner=actor)=>cash(owner,{action:'cash_settle',uuid,server,requestId});
  const nativeReceipt=permit=>({actor_uuid:uuid,kind:permit.action.replace('prepare_','').replace('_','-'),
   fingerprint:permit.fingerprint,listing_id:permit.amountMinor,created_at:101});
  const forged={serial:next,denomination:'coin_001'};
  await assert.rejects(prepare(next,'deposit',[forged]),/unknown, spent or already held/);
  await assert.rejects(prepare(next,'withdraw',['coin_1dm_gold']),/Invalid cash denomination/);
  const plan=await prepare(withdrawal,'withdraw',['note_5','coin_001']);
  assert.equal(plan.amountMinor,'501');
  assert.deepEqual((await prepare(withdrawal,'withdraw',['coin_001','note_5'])).pieces,plan.pieces);
  await assert.rejects(prepare(next,'deposit',plan.pieces),/unknown, spent or already held/);
  await assert.rejects(settle(withdrawal),/exact committed native cash receipt/);
  receipts.set(withdrawal,{...nativeReceipt(plan),fingerprint:'forged'});
  await assert.rejects(settle(withdrawal),/exact committed native cash receipt/);
  receipts.set(withdrawal,nativeReceipt(plan));
  const issuance=await Promise.all([settle(withdrawal),settle(withdrawal)]);
  assert.deepEqual(issuance.map(view=>view.state),['committed','committed']);
  assert.equal((await bank.first('SELECT balance_minor FROM ria_accounts WHERE owner_id=?',[actor.id])).balance_minor,499);
  await assert.rejects(prepare(deposit,'deposit',[...plan.pieces,plan.pieces[0]]),/Duplicate cash serial/);
  const surrender=await prepare(deposit,'deposit',plan.pieces);
  assert.equal(surrender.voucher,null);
  assert.equal((await prepare(deposit,'deposit',plan.pieces)).voucher,null);
  await assert.rejects(prepare(next,'deposit',plan.pieces),/unknown, spent or already held/);
  await assert.rejects(settle(deposit,other),/unavailable/);
  receipts.set(deposit,nativeReceipt(surrender));
  const issued=await settle(deposit);
  assert.match(issued.voucher,/^RIA-[A-F0-9]{32}$/);
  assert.equal((await settle(deposit)).voucher,issued.voucher);
  const otherUuid='10000000-0000-0000-0000-000000000007';
  const lookup={action:'cash_lookup',uuid:otherUuid,voucher:issued.voucher};
  assert.deepEqual(await cash(other,lookup),{ok:true,voucher:issued.voucher,amountMinor:'501'});
  const redeem={...lookup,action:'cash_redeem_bank',requestId:next,server};
  const redeemed=await Promise.all([cash(other,redeem),cash(other,redeem)]);
  assert.deepEqual(redeemed.map(result=>result.state),['redeemed','redeemed']);
  await assert.rejects(cash(other,lookup),/unavailable/);
  await assert.rejects(cash(actor,{...redeem,uuid}),/unavailable/);
  assert.equal((await bank.first('SELECT balance_minor FROM ria_accounts WHERE owner_id=?',[other.id])).balance_minor,501);
  await assert.rejects(prepare(next,'deposit',plan.pieces),/unknown, spent or already held/);
 }finally{bank.close();}
});
