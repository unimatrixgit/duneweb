import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
const root=new URL('../',import.meta.url),read=p=>JSON.parse(readFileSync(new URL(p,root)));
test('worm feed compresses nine genuine contaminated spice into Rare MK IV without accepting ordinary dye',()=>{
 const recipe=read('network/content-assets/executablecrafting/recipes/contaminated_spice_block.yml'),ingredients=Object.entries(recipe).filter(([k])=>/^input\d$/.test(k)).map(([,v])=>v);
 assert.equal(ingredients.length,9);assert.ok(ingredients.every(v=>v.includes('"ei-id"')||v.includes('executableitems:ei-id')));assert.ok(ingredients.every(v=>v.includes('polluted_refined_spice')));assert.equal(recipe.itemCheckers.checkExecutableItemID,true);
 const grade=read('JarvisConnector/src/main/resources/item-templates.json').templates.contaminated_spice_block;assert.equal(grade.equipmentMark,4);assert.equal(grade.quality,'rare');assert.ok(recipe.result.includes('contaminated_spice_block'));
});
test('stew consumes custom cooked Jerboa meat and contaminated spice; no mushroom',()=>{
 const r=read('network/content-assets/executablecrafting/recipes/jerboa_stew.yml'),inputs=Object.entries(r).filter(([k])=>/^input\d$/.test(k)).map(([,v])=>v);
 assert.equal(inputs.length,5);assert.ok(inputs[0].includes('jerboa_cooked_meat'));assert.ok(inputs[3].includes('polluted_refined_spice'));assert.ok(inputs.includes('minecraft:bowl'));assert.ok(!inputs.some(v=>v.includes('mushroom')));
 assert.equal(r.itemCheckers.checkExecutableItemID,true);assert.equal(r.itemCheckers.checkMaterial,true);
 for(const item of [...inputs,r.result].filter(v=>v.includes('minecraft:custom_data'))) {
  assert.match(item,/^minecraft:[a-z_]+\[minecraft:custom_data=/);
  assert.ok(!item.includes('"minecraft:custom_name":"{'));
 }
});
test('native food configuration uses the integer fields required by EI',()=>{
 for(const id of ['jerboa_raw_meat','jerboa_cooked_meat','jerboa_stew']){
  const item=read('network/content-assets/executableitems/arrakis/'+id+'.yml');assert.ok(Number.isInteger(item.foodFeatures.saturation));assert.ok(Number.isInteger(item.consumableFeatures.consumeSeconds));
 }
});
test('cooking retains the custom item identity and Rare MK VI grade',()=>{
 const r=read('network/content-assets/executablecrafting/recipes/jerboa_cooked_meat.yml');assert.equal(r.recipeType,'FURNACE');assert.ok(r.input1.includes('jerboa_raw_meat'));assert.ok(r.result.includes('jerboa_cooked_meat'));assert.ok(r.result.includes('"dunerealms:equipment_mark":"6"'));
});

test('a Farmer’s Bucket requires six genuine water vials and an empty bucket',()=>{
 const r=read('network/content-assets/executablecrafting/recipes/jerboa_water_bucket.yml');
 const inputs=Object.entries(r).filter(([key])=>/^input\d$/.test(key)).map(([,value])=>value);
 assert.equal(r.typeOfCraftingTableRecipe,'SHAPELESS');assert.equal(inputs.length,7);
 assert.equal(inputs.filter(value=>value.includes('"executableitems:ei-id":"jerboa_water_vial"')).length,6);
 assert.equal(inputs.filter(value=>value==='minecraft:bucket').length,1);
 assert.equal(r.itemCheckers.checkExecutableItemID,true);
 assert.match(r.result,/^minecraft:water_bucket\[/);assert.ok(r.result.includes('farmers_bucket'));assert.ok(r.result.includes('"dunerealms:equipment_mark":"7"'));assert.ok(r.result.includes('"dunerealms:quality":"rare"'));
});
test('DuneSponge uses one dry sponge and genuine spice',()=>{
 const r=read('network/content-assets/executablecrafting/recipes/dunesponge.yml');
 assert.equal(r.typeOfCraftingTableRecipe,'SHAPELESS');assert.equal(r.input1,'minecraft:sponge');assert.equal(r.input2,'minecraft:orange_dye');assert.equal(r.input3,undefined);assert.ok(r.result.includes('"executableitems:ei-id":"dunesponge"'));
 const s=read('network/content-assets/executablecrafting/recipes/dunesponge_smuggled.yml');assert.ok(s.input2.includes('smuggled_spice'));assert.equal(s.result,r.result);
});
test('stew and memorial grades agree with the shared lore catalogue',()=>{
 const p=read('JarvisConnector/src/main/resources/item-templates.json').templates;
 for(const [id,quality,mark] of [['jerboa_stew','very_rare',9],['worm_memorial_bone','legendary',14]]){
  const item=read('network/content-assets/executableitems/arrakis/'+id+'.yml');assert.equal(p[id].quality,quality);assert.equal(p[id].equipmentMark,mark);assert.ok(item.lore[0].includes(quality.replace('_',' ').toUpperCase()));
 }
});

test('hide becomes paste then four separate, ordinary-crafting-compatible Jerboa Leather',()=>{
 const r=read('network/content-assets/executablecrafting/recipes/jerboa_leather.yml');
 assert.ok(r.input1.includes('jerboa_hide'));assert.ok(r.input2.includes('jerboa_water_vial'));assert.equal(r.input3,undefined);assert.ok(r.result.includes('jerboa_hide_paste'));
 const native=read('JarvisConnector/src/main/resources/survival-food-recipes.json').smoker.find(r=>r.id==='jerboa_leather');assert.equal(native.input,'jerboa_hide_paste');assert.equal(native.amount,4);
 const paste=read('network/content-assets/executableitems/arrakis/jerboa_hide_paste.yml'),leather=read('network/content-assets/executableitems/arrakis/jerboa_leather.yml');assert.equal(leather.material,'LEATHER');assert.match(paste.lore[0],/COMMON \| MK II$/);assert.match(leather.lore[0],/UNCOMMON \| MK III$/);
});

test('Spice Bread inherits the exact enchanted golden apple consumable without scripted effects',()=>{
 const bread=read('network/content-assets/executableitems/arrakis/spice_bread.yml');assert.equal(bread.material,'ENCHANTED_GOLDEN_APPLE');assert.equal(bread.consumableFeatures,undefined);assert.equal(bread.foodFeatures,undefined);assert.deepEqual(bread.activators,{});assert.equal(bread.itemModel,'dunerealms:ecology/spice_bread');
});

test('Spice Cake requires three custom eggs and water, keeps Rare MK VII and rich food effects',()=>{
 const r=read('network/content-assets/executablecrafting/recipes/spice_cake.yml');assert.equal([r.input2,r.input3,r.input4].filter(x=>x.includes('chukka_egg')).length,3);assert.ok(r.input1.includes('spice_dough'));assert.ok(r.input5.includes('jerboa_water_vial'));assert.ok(r.result.includes('"dunerealms:equipment_mark":"7"'));
 const cake=read('network/content-assets/executableitems/arrakis/spice_cake.yml');assert.equal(cake.foodFeatures.nutrition,16);assert.equal(cake.foodFeatures.saturation,20);assert.deepEqual(Object.values(cake.consumableFeatures.potionEffects).map(x=>x.potionEffectType).sort(),['REGENERATION','STRENGTH']);
});
test('Chukka and the legacy Weirding Module have distinct identities and grades',()=>{
 const egg=read('network/content-assets/executableitems/arrakis/chukka_egg.yml'),module=read('network/content-assets/executableitems/arrakis/jerboa_egg.yml');
 assert.equal(egg.material,'EGG');assert.equal(egg.disableStack,false);assert.deepEqual(egg.activators,{});
 assert.equal(module.material,'EGG');assert.equal(module.disableStack,true);assert.equal(module.name,'&aWeirding Module');
 const recipe=read('network/content-assets/executablecrafting/recipes/weirding_module.yml');assert.ok(recipe.input1.includes('jerboa_hide_paste'));assert.equal(recipe.input2,'minecraft:orange_dye');assert.ok(recipe.result.includes('"minecraft:fake"')===false);assert.ok(recipe.result.includes('minecraft:max_stack_size=1'));assert.ok(recipe.result.includes('"seconds":3'));
 const cook=read('network/content-assets/executablecrafting/recipes/chukka_cooked_meat.yml');assert.ok(cook.input1.includes('chukka_raw_meat'));assert.ok(cook.result.includes('chukka_cooked_meat'));assert.ok(cook.result.includes('"dunerealms:equipment_mark":"2"'));
});

test('normal and smuggled spice have separate native ingredient checks for both plant recipes',()=>{
 for(const id of ['spice_paste','spice_dough']){const ordinary=read('network/content-assets/executablecrafting/recipes/'+id+'.yml'),smuggled=read('network/content-assets/executablecrafting/recipes/'+id+'_smuggled.yml');assert.equal(ordinary.input2,'minecraft:orange_dye');assert.ok(smuggled.input2.includes('"executableitems:ei-id":"smuggled_spice"'));assert.equal(ordinary.result,smuggled.result);assert.equal(ordinary.itemCheckers.checkExecutableItemID,true);}
});
