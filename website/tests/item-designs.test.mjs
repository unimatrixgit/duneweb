import test from 'node:test';import assert from 'node:assert/strict';import {randomUUID} from 'node:crypto';
import {companyFixture} from './company-deed-fixture.mjs';
import {initializeItemDesigns,createItemDesigns} from '../node/item-designs.mjs';
import {defaultItemDesign} from '../control-panel/public/item-design-model.mjs';

test('versioned item drafts replay the same key and retain previous versions without issuing game inventory',async()=>{
 const f=await companyFixture();try{await initializeItemDesigns(f.db);const actor=f.people.Owner,service=createItemDesigns(f.db,f.keys,{authorize:async user=>user.id===actor.id}),id=randomUUID(),design=defaultItemDesign('dr_s1_spice_shovel_mk14');
 const first=await service.save(actor,{id,revision:0,design});assert.equal(first.revision,1);assert.equal(first.state,'draft');
 const retry=await service.save(actor,{id,revision:0,design});assert.equal(retry.keyId,first.keyId);assert.equal(retry.replayed,true);
 const reordered=Object.fromEntries(Object.entries(design).reverse());reordered.enchantments=Object.fromEntries(Object.entries(design.enchantments).reverse());assert.equal((await service.save(actor,{id,revision:0,design:reordered})).keyId,first.keyId);
 const second=await service.save(actor,{id,revision:1,design:{...design,name:'Dune Artisan'}});assert.equal(second.revision,2);assert.notEqual(second.keyId,first.keyId);
 assert.equal((await service.list(actor))[0].design.name,'Dune Artisan');assert.equal((await f.db.query('SELECT * FROM jarvis_item_design_versions')).length,2);
 await assert.rejects(service.save(actor,{id,revision:0,design:{...design,name:'Conflicting old request'}}),/conflict/i);
 await assert.rejects(service.save(f.people.Member,{id,revision:2,design}),/management required/);
 assert.equal((await f.db.query("SELECT * FROM organisation_keys WHERE key_type='item-definition'")).length,2);
 }finally{f.db.close();}
});

test('invalid item fields never create an item-definition key or draft',async()=>{
 const f=await companyFixture();try{await initializeItemDesigns(f.db);const service=createItemDesigns(f.db,f.keys,{authorize:async()=>true}),design=defaultItemDesign('dr_s1_legendary_mk14_helmet');
 await assert.rejects(service.save(f.people.Owner,{id:randomUUID(),revision:0,design:{...design,enchantments:{...design.enchantments,protection:255}}}),/limits/);
 assert.equal((await f.db.query('SELECT * FROM jarvis_item_designs')).length,0);assert.equal((await f.db.query("SELECT * FROM organisation_keys WHERE key_type='item-definition'")).length,0);
 }finally{f.db.close();}
});
