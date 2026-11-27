import test from 'node:test';import assert from 'node:assert/strict';
import {createDevKeyAuthority} from '../jarvis-dev-key.mjs';
const dev={id:'developer'},manifest={action:'clan-reset',state:'planned',deleteClanIds:['test'],retainClanIds:['official','mine']};
const setup=(extra={})=>createDevKeyAuthority({secret:'ab'.repeat(32),environment:'test',authorize:async actor=>actor.id===dev.id,...extra});
test('dev key binds exact manifest, actor and environment, and audit contains no secret',async()=>{
 const service=setup(),issued=await service.issue(dev,manifest);
 assert.equal((await service.verify(dev,issued.key,manifest)).id,issued.record.id);
 assert(!JSON.stringify(issued.audit).includes(issued.key));assert(!Object.hasOwn(issued.audit,'key'));
 await assert.rejects(service.verify(dev,issued.key,{...manifest,deleteClanIds:['mine']}),/manifest/);
 await assert.rejects(setup({environment:'production'}).verify(dev,issued.key,manifest),/unavailable/);
 await assert.rejects(service.verify({id:'staff'},issued.key,manifest),/Developer access/);
});
test('expiry, tampering and unavailable developer privileges reject before execution',async()=>{
 let now=10000;const service=setup({clock:()=>now}),issued=await service.issue(dev,manifest,{ttlMs:100});
 const parts=issued.key.split('.');parts[2]=(parts[2][0]==='0'?'1':'0')+parts[2].slice(1);
 await assert.rejects(service.verify(dev,parts.join('.'),manifest),/Invalid/);
 now=10100;await assert.rejects(service.verify(dev,issued.key,manifest),/unavailable/);
 await assert.rejects(setup({authorize:async()=>false}).issue(dev,manifest),/Developer access/);
});
test('tariff publication keys bind exact public file hashes and reject unrelated developer actions',async()=>{
 const service=setup(),publication={action:'tariff-publication',state:'planned',files:[{path:'/rates-and-charges.html',sha256:'ab'.repeat(32)}],changesBalances:false};
 const issued=await service.issue(dev,publication);assert.equal((await service.verify(dev,issued.key,publication)).manifest.changesBalances,false);
 await assert.rejects(service.verify(dev,issued.key,{...publication,files:[{path:'/other.html',sha256:'ab'.repeat(32)}]}),/manifest/);
 await assert.rejects(service.issue(dev,{action:'arbitrary-sql',state:'planned'}),/Invalid developer batch/);
});
