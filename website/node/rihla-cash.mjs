import {createHash,randomBytes,randomUUID} from 'node:crypto';
import {validUuid} from './game-link.mjs';
import {ensureRihlaAccount} from './rihla.mjs';
import {NATIVE_SERVERS} from './native-server-scope.mjs';

export const RIHLA_CASH_SCHEMA=[
 `CREATE TABLE IF NOT EXISTS ria_cash_pieces(
  serial CHAR(36) PRIMARY KEY,denomination VARCHAR(24) NOT NULL,state VARCHAR(16) NOT NULL,operation_id CHAR(36) NOT NULL
 ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`,
 `CREATE TABLE IF NOT EXISTS ria_cash_operations(
  id CHAR(36) PRIMARY KEY,owner_id CHAR(36) NOT NULL,player_uuid CHAR(36) NOT NULL,server VARCHAR(32) NOT NULL,
  direction VARCHAR(12) NOT NULL,terms VARCHAR(64) NOT NULL,fingerprint CHAR(64) NOT NULL,amount_minor BIGINT NOT NULL,
  pieces_json TEXT NOT NULL,state VARCHAR(16) NOT NULL,voucher VARCHAR(40) UNIQUE NULL,created_at BIGINT NOT NULL,expires_at BIGINT NOT NULL
 ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`,
 `CREATE TABLE IF NOT EXISTS ria_cash_redemptions(
  id CHAR(36) PRIMARY KEY,voucher VARCHAR(40) NOT NULL UNIQUE,owner_id CHAR(36) NOT NULL,player_uuid CHAR(36) NOT NULL,
  amount_minor BIGINT NOT NULL,created_at BIGINT NOT NULL
 ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`
];
const values=Object.freeze({
 coin_001:1,coin_002:2,coin_005:5,coin_010:10,coin_020:20,coin_050:50,coin_1dm:100,coin_2dm:200,
 note_5:500,note_10:1000,note_20:2000,note_50:5000,note_100:10000,note_200:20000,
 note_500:50000,note_1000:100000,note_5000:500000
});
const hash=value=>createHash('sha256').update(value).digest('hex');
const sorted=pieces=>[...pieces].sort((a,b)=>a.serial.localeCompare(b.serial,'en'));
const kind=direction=>'rihla-'+direction;
const summary=row=>({ok:true,requestId:row.id,state:row.state,amountMinor:String(row.amount_minor),voucher:row.state==='committed'?(row.voucher??null):null});
const fail=message=>{throw Error(message);};
const same=(row,actor,input)=>row.owner_id===actor.id&&row.player_uuid===input.uuid&&row.server===input.server;
const permit=row=>({...summary(row),allowed:true,action:'prepare_rihla_'+row.direction,playerUuid:row.player_uuid,
 server:row.server,fingerprint:row.fingerprint,expiresAt:Number(row.expires_at),pieces:JSON.parse(row.pieces_json)});
const known=id=>typeof id==='string'&&Object.hasOwn(values,id);

export function createRihlaCashLedger(bank,{readReceipt,clock=Date.now}={}){
 if(typeof readReceipt!=='function')throw Error('An authoritative native inventory receipt reader is required.');

 async function prepare(actor,input){
  if(!['deposit','withdraw'].includes(input.direction)||!Array.isArray(input.pieces)||input.pieces.length<1||input.pieces.length>36)
   fail('Invalid cash request.');
  const deposit=input.direction==='deposit';
  let submitted;
  if(deposit){
   if(input.pieces.some(piece=>!piece||!validUuid(piece.serial)||!known(piece.denomination)))fail('Invalid cash serial.');
   submitted=sorted(input.pieces.map(({serial,denomination})=>({serial,denomination})));
   if(new Set(submitted.map(piece=>piece.serial)).size!==submitted.length)fail('Duplicate cash serial.');
  }else{
   if(input.pieces.some(piece=>!known(piece)))fail('Invalid cash denomination.');
   submitted=[...input.pieces].sort();
  }
  const terms=hash(JSON.stringify([input.direction,submitted]));
  return bank.transaction(async tx=>{
   await ensureRihlaAccount(tx,actor.id,{clock});
   const account=await tx.first('SELECT balance_minor,reserved_minor FROM ria_accounts WHERE owner_id=? FOR UPDATE',[actor.id]);
   const previous=await tx.first('SELECT * FROM ria_cash_operations WHERE id=? FOR UPDATE',[input.requestId]);
   if(previous){
    if(!same(previous,actor,input)||previous.terms!==terms)fail('Cash request reference was already used.');
    if(previous.state!=='prepared')return summary(previous);
    const expires_at=clock()+60_000;
    await tx.query('UPDATE ria_cash_operations SET expires_at=? WHERE id=?',[expires_at,previous.id]);
    return permit({...previous,expires_at});
   }
   const pieces=deposit?submitted:sorted(submitted.map(denomination=>({serial:randomUUID(),denomination})));
   const minor=pieces.reduce((total,piece)=>total+BigInt(values[piece.denomination]),0n);
   if(deposit){
    for(const piece of pieces){
     const row=await tx.first('SELECT state,denomination FROM ria_cash_pieces WHERE serial=? FOR UPDATE',[piece.serial]);
     if(!row||row.state!=='issued'||row.denomination!==piece.denomination)fail('Cash serial is unknown, spent or already held.');
     await tx.query("UPDATE ria_cash_pieces SET state='held',operation_id=? WHERE serial=?",[input.requestId,piece.serial]);
    }
   }else{
    const reserved=BigInt(account.reserved_minor);
    if(reserved<0n||BigInt(account.balance_minor)-reserved<minor)fail('Insufficient available Rihla balance.');
    await tx.query('UPDATE ria_accounts SET reserved_minor=? WHERE owner_id=?',[String(reserved+minor),actor.id]);
    for(const piece of pieces)await tx.query("INSERT INTO ria_cash_pieces(serial,denomination,state,operation_id) VALUES(?,?,'pending',?)",
     [piece.serial,piece.denomination,input.requestId]);
   }
   const fingerprint=hash([kind(input.direction),input.uuid,input.requestId,...pieces.map(piece=>piece.serial+':'+piece.denomination)].join('\n'));
   const created_at=clock(),expires_at=created_at+60_000,voucher=deposit?'RIA-'+randomBytes(16).toString('hex').toUpperCase():null;
   const pieces_json=JSON.stringify(pieces);
   await tx.query(`INSERT INTO ria_cash_operations(id,owner_id,player_uuid,server,direction,terms,fingerprint,amount_minor,pieces_json,state,voucher,created_at,expires_at)
    VALUES(?,?,?,?,?,?,?,?,?,'prepared',?,?,?)`,[input.requestId,actor.id,input.uuid,input.server,input.direction,terms,fingerprint,String(minor),
    pieces_json,voucher,created_at,expires_at]);
   return {...permit({id:input.requestId,player_uuid:input.uuid,server:input.server,direction:input.direction,fingerprint,
    amount_minor:minor,pieces_json,state:'prepared',expires_at}),voucher:null};
  });
 }

 async function settle(actor,input){
  return bank.transaction(async tx=>{
   const account=await tx.first('SELECT balance_minor,reserved_minor FROM ria_accounts WHERE owner_id=? FOR UPDATE',[actor.id]);
   const op=await tx.first('SELECT * FROM ria_cash_operations WHERE id=? FOR UPDATE',[input.requestId]);
   if(!op||!same(op,actor,input))fail('Cash request unavailable.');
   if(op.state==='committed')return summary(op);
   if(op.state!=='prepared')fail('Cash request cannot be settled.');
   const r=await readReceipt(tx,op.id);
   if(!r||r.actor_uuid!==op.player_uuid||r.kind!==kind(op.direction)||r.fingerprint!==op.fingerprint||
    String(r.listing_id)!==String(op.amount_minor)||Number(r.created_at)<Number(op.created_at)-5000||Number(r.created_at)>Number(op.expires_at))
    fail('An exact committed native cash receipt is required.');
   const deposit=op.direction==='deposit';
   if(!deposit){
    const amount=BigInt(op.amount_minor),reserved=BigInt(account?.reserved_minor??0),balance=BigInt(account?.balance_minor??0);
    if(reserved<amount||balance<reserved)fail('Cash withdrawal reservation is inconsistent.');
    await tx.query('UPDATE ria_accounts SET balance_minor=?,reserved_minor=? WHERE owner_id=?',
     [String(balance-amount),String(reserved-amount),actor.id]);
   }
   const pieces=JSON.parse(op.pieces_json);
   const update=await tx.query('UPDATE ria_cash_pieces SET state=? WHERE operation_id=? AND state=?',
    [deposit?'spent':'issued',op.id,deposit?'held':'pending']);
   if(update.affectedRows!==pieces.length)fail('Cash serial custody is inconsistent.');
   await tx.query("UPDATE ria_cash_operations SET state='committed' WHERE id=?",[op.id]);
   return summary({...op,state:'committed'});
  });
 }

 async function voucher(actor,input){
  if(typeof input.voucher!=='string'||!/^RIA-[A-F0-9]{32}$/.test(input.voucher))fail('Invalid cash voucher.');
  if(input.action==='cash_lookup'){
   const row=await bank.first(`SELECT o.amount_minor FROM ria_cash_operations o
    LEFT JOIN ria_cash_redemptions r ON r.voucher=o.voucher
    WHERE o.voucher=? AND o.direction='deposit' AND o.state='committed' AND r.id IS NULL`,[input.voucher]);
   if(!row)fail('Cash voucher is unavailable.');
   return {ok:true,voucher:input.voucher,amountMinor:String(row.amount_minor)};
  }
  return bank.transaction(async tx=>{
   await ensureRihlaAccount(tx,actor.id,{clock});
   const account=await tx.first('SELECT balance_minor FROM ria_accounts WHERE owner_id=? FOR UPDATE',[actor.id]);
   const deposit=await tx.first("SELECT amount_minor FROM ria_cash_operations WHERE voucher=? AND direction='deposit' AND state='committed' FOR UPDATE",
    [input.voucher]);
   if(!deposit)fail('Cash voucher is unavailable.');
   const previous=await tx.first('SELECT * FROM ria_cash_redemptions WHERE id=? OR voucher=? FOR UPDATE',[input.requestId,input.voucher]);
   if(previous){
    if(previous.id!==input.requestId||previous.voucher!==input.voucher||previous.owner_id!==actor.id||previous.player_uuid!==input.uuid)
     fail('Cash voucher is unavailable.');
    return {ok:true,requestId:previous.id,state:'redeemed',amountMinor:String(previous.amount_minor)};
   }
   const amount=BigInt(deposit.amount_minor),balance=BigInt(account.balance_minor)+amount;
   if(amount<=0n||balance>9223372036854775807n)fail('Cash voucher cannot be credited safely.');
   await tx.query('INSERT INTO ria_cash_redemptions(id,voucher,owner_id,player_uuid,amount_minor,created_at) VALUES(?,?,?,?,?,?)',
    [input.requestId,input.voucher,actor.id,input.uuid,String(amount),clock()]);
   await tx.query('UPDATE ria_accounts SET balance_minor=? WHERE owner_id=?',[String(balance),actor.id]);
   return {ok:true,requestId:input.requestId,state:'redeemed',amountMinor:String(amount)};
  });
 }

 return async (actor,input)=>{
  if(!validUuid(input.uuid))fail('Invalid native cash identity.');
  if(input.action==='cash_lookup')return voucher(actor,input);
  if(!validUuid(input.uuid)||!validUuid(input.requestId)||!NATIVE_SERVERS.includes(input.server))fail('Invalid native cash request.');
  if(input.action==='cash_prepare')return prepare(actor,input);
  if(input.action==='cash_settle')return settle(actor,input);
  if(input.action==='cash_redeem_bank')return voucher(actor,input);
  return fail('Unknown native cash action.');
 };
}
