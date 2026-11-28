import {mkdirSync,writeFileSync,readFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
const root=fileURLToPath(new URL('../',import.meta.url));
const definitions=[
 ['jerboa_raw_meat','Raw Jerboa meat','RABBIT','uncommon',3,'consumable',2,2],
 ['jerboa_cooked_meat','Cooked Jerboa meat','COOKED_RABBIT','rare',6,'consumable',6,14],
 ['jerboa_stew','Jerboa stew','RABBIT_STEW','very_rare',9,'consumable',10,12],
 ['jerboa_hide','Jerboa hide','RABBIT_HIDE','common',1,'resource'],
 ['jerboa_water_vial','Vial of water','POTION','rare',6,'consumable'],
 ['polluted_refined_spice','Contaminated spice','ORANGE_DYE','rare',3,'resource'],
 ['worm_memorial_bone','Companion memorial bone','BONE','legendary',14,'resource'],
 ['jerboa_hide_paste','Jerboa Hide Paste','CLAY_BALL','common',2,'resource'],
 ['jerboa_leather','Jerboa Leather','LEATHER','uncommon',3,'resource'],
 ['rehydrated_steak','Rehydrated Steak','BEEF','rare',7,'consumable'],
 ['spice_paste','Spice Paste','SLIME_BALL','common',2,'resource'],
 ['bio_paste','Bio Paste','MAGMA_CREAM','very_rare',8,'resource'],
 ['spice_bread','Spice Bread','ENCHANTED_GOLDEN_APPLE','very_rare',9,'consumable'],
 ['spice_dough','Spice Dough','WHEAT','common',2,'resource'],
 ['jerboa_egg','Weirding Module','EGG','uncommon',3,'weapon'],
 ['chukka_egg','Chukka Egg','EGG','common',1,'resource'],
 ['chukka_raw_meat','Raw Chukka Drumstick','CHICKEN','common',1,'consumable',2,1],
 ['chukka_cooked_meat','Cooked Chukka Drumstick','COOKED_CHICKEN','common',2,'consumable',6,9],
 ['dunesponge','DuneSponge','SPONGE','common',2,'resource'],
 ['dunesponge_filled','Filled DuneSponge','WET_SPONGE','common',2,'resource'],
 ['farmers_bucket',"Farmer’s Bucket",'WATER_BUCKET','rare',7,'resource'],
 ['blood_vial','Blood Vial','POTION','common',1,'resource'],
 ['water_of_life','Water of Life','POTION','very_rare',7,'consumable'],
 ['spice_cake','Spice Cake','PUMPKIN_PIE','rare',7,'consumable',16,20],
 ['contaminated_spice_block','Contaminated Spice Block','DRIED_KELP_BLOCK','rare',4,'resource']
];
const roman={1:'I',2:'II',3:'III',4:'IV',6:'VI',7:'VII',8:'VIII',9:'IX',14:'XIV'},colours={common:'&f',uncommon:'&a',rare:'&9',very_rare:'&5',legendary:'&6'};
const extraIds=new Set(definitions.slice(7).map(d=>d[0]));
const cakeEffects=[{id:'minecraft:strength',amplifier:0,duration:1200},{id:'minecraft:regeneration',amplifier:0,duration:1200}];
const itemDir=root+'network/content-assets/executableitems/arrakis',recipeDir=root+'network/content-assets/executablecrafting/recipes';mkdirSync(itemDir,{recursive:true});mkdirSync(recipeDir,{recursive:true});
function lore(d){return [d[3].replace('_',' ').toUpperCase()+' | MK '+roman[d[4]],'S1 · ARRAKIS',...(d[0]==='jerboa_stew'?['Jerboa meat, enriched with contaminated spice.']:[])];}
function stack(id){
 const d=definitions.find(d=>d[0]===id);if(!d)throw Error('Unknown ingredient');
 const components={'minecraft:custom_data':{PublicBukkitValues:{'executableitems:ei-id':id,'score:usage':-1,'dunerealms:quality':d[3],'dunerealms:equipment_mark':String(d[4]),'dunerealms:item_class':d[5],'dunerealms:metadata_policy':'s1-item-metadata-v1'}},'minecraft:custom_name':{text:d[1],color:{common:'white',uncommon:'green',rare:'blue',very_rare:'dark_purple',legendary:'gold'}[d[3]],italic:false},'minecraft:lore':lore(d).map(text=>({text,color:'gray',italic:false}))};
 if(extraIds.has(id))components['minecraft:item_model']='dunerealms:ecology/'+(id==='contaminated_spice_block'?'spice_block':id);
 if(id==='jerboa_egg'){components['minecraft:max_stack_size']=1;components['minecraft:use_cooldown']={seconds:3,cooldown_group:'dunerealms:weirding_module'};}
 if(id==='jerboa_water_vial')components['minecraft:max_stack_size']=16;
 if(id==='spice_cake'){components['minecraft:food']={nutrition:16,saturation:20,can_always_eat:true};components['minecraft:consumable']={consume_seconds:2,animation:'eat',sound:'minecraft:entity.generic.eat',has_consume_particles:true,on_consume_effects:[{type:'minecraft:apply_effects',effects:cakeEffects}]};}
 // Paper 1.21.8 ItemFactory uses command component syntax, not legacy item{NBT}.
 return 'minecraft:'+d[2].toLowerCase()+'['+Object.entries(components).map(([key,value])=>key+'='+JSON.stringify(value)).join(',')+']';
}
for(const d of definitions){
 const item={name:colours[d[3]]+d[1],material:d[2],lore:lore(d).map((s,i)=>(i===0?colours[d[3]]:'&7')+s),glow:false,disableStack:false,keepItemOnDeath:false,storeItemInfo:false,canBeUsedOnlyByTheOwner:false,cancelEventIfNoPermission:false,config_5:true,config_update:false,usageFeatures:{usage:-1,isRefreshableClean:false,usageLimit:-1},hiders:{hideUsage:true},giveFirstJoinFeatures:{giveFirstJoin:false},activators:{},variables:{}};
 if(d[6]){item.foodFeatures={isMeat:true,nutrition:d[6],saturation:d[7],canAlwaysEat:false};item.consumableFeatures={enable:true,animation:'EAT',sound:'ENTITY_GENERIC_EAT',hasConsumeParticles:true,consumeSeconds:2};}
 if(extraIds.has(d[0]))item.itemModel='dunerealms:ecology/'+(d[0]==='contaminated_spice_block'?'spice_block':d[0]);
 if(d[0]==='jerboa_egg')item.disableStack=true;
 if(d[0]==='spice_bread')item.glow=true; // Native enchanted-apple consumable is retained intact.
 if(d[0]==='spice_cake'){item.foodFeatures.canAlwaysEat=true;item.consumableFeatures.potionEffects=Object.fromEntries(cakeEffects.map((effect,index)=>['effect'+index,{potionEffectType:effect.id.split(':')[1].toUpperCase(),duration:effect.duration,amplifier:effect.amplifier,isAmbient:false,hasParticles:true,hasIcon:true}]));}
 // JSON is a strict YAML subset; avoid ambiguous native command/JSON escaping.
 writeFileSync(itemDir+'/'+d[0]+'.yml',JSON.stringify(item,null,2)+'\n');
}
const checks={itemCheckerType:'CUSTOM_CHECKS',checkAmount:false,checkDisplayName:false,checkMaterial:true,checkCustomModelData:false,checkLore:false,checkDurability:false,checkExecutableItemID:true,checkExecutableItemUsage:false,checkExecutableItemVariables:false};
const recipe={recipeType:'CRAFTING',typeOfCraftingTableRecipe:'SHAPELESS',input1:stack('jerboa_cooked_meat'),input2:'minecraft:carrot',input3:'minecraft:baked_potato',input4:stack('polluted_refined_spice'),input5:'minecraft:bowl',result:stack('jerboa_stew'),itemCheckers:checks,playerConditions:{},blockConditions:{requiredItems:{},requiredExecutableItems:{}},placeholdersConditions:{},playerCommands:[],config_update:true};
writeFileSync(recipeDir+'/jerboa_stew.yml',JSON.stringify(recipe,null,2)+'\n');
writeFileSync(recipeDir+'/jerboa_cooked_meat.yml',JSON.stringify({recipeType:'FURNACE',input1:stack('jerboa_raw_meat'),result:stack('jerboa_cooked_meat'),experience:0.35,cookingTime:200,itemCheckers:checks,playerConditions:{},blockConditions:{requiredItems:{},requiredExecutableItems:{}},placeholdersConditions:{},playerCommands:[],config_update:true},null,2)+'\n');
writeFileSync(recipeDir+'/chukka_cooked_meat.yml',JSON.stringify({recipeType:'FURNACE',input1:stack('chukka_raw_meat'),result:stack('chukka_cooked_meat'),experience:0.35,cookingTime:200,itemCheckers:checks,playerConditions:{},blockConditions:{requiredItems:{},requiredExecutableItems:{}},placeholdersConditions:{},playerCommands:[],config_update:true},null,2)+'\n');
const hideRecipe={recipeType:'CRAFTING',typeOfCraftingTableRecipe:'SHAPELESS',input1:stack('jerboa_hide'),input2:stack('jerboa_water_vial'),result:stack('jerboa_hide_paste'),itemCheckers:checks,playerConditions:{},blockConditions:{requiredItems:{},requiredExecutableItems:{}},placeholdersConditions:{},playerCommands:[],config_update:true};
writeFileSync(recipeDir+'/jerboa_leather.yml',JSON.stringify(hideRecipe,null,2)+'\n');
function crafting(id,ingredients,result){const recipe={recipeType:'CRAFTING',typeOfCraftingTableRecipe:'SHAPELESS',...Object.fromEntries(ingredients.map((value,index)=>['input'+(index+1),value])),result:stack(result),itemCheckers:checks,playerConditions:{},blockConditions:{requiredItems:{},requiredExecutableItems:{}},placeholdersConditions:{},playerCommands:[],config_update:true};writeFileSync(recipeDir+'/'+id+'.yml',JSON.stringify(recipe,null,2)+'\n');}
crafting('jerboa_water_bucket',['minecraft:bucket',...Array(6).fill(stack('jerboa_water_vial'))],'farmers_bucket');
crafting('rehydrated_steak',['minecraft:rotten_flesh',stack('jerboa_water_vial')],'rehydrated_steak');
const smuggled='minecraft:orange_dye[minecraft:custom_data='+JSON.stringify({PublicBukkitValues:{'executableitems:ei-id':'smuggled_spice'}})+']';
crafting('dunesponge',['minecraft:sponge','minecraft:orange_dye'],'dunesponge');
crafting('dunesponge_smuggled',['minecraft:sponge',smuggled],'dunesponge');
for(const [suffix,spice]of [['','minecraft:orange_dye'],['_smuggled',smuggled]]){crafting('spice_paste'+suffix,['minecraft:acacia_sapling',spice],'spice_paste');crafting('spice_dough'+suffix,['minecraft:wheat',spice],'spice_dough');}
crafting('bio_paste',[stack('spice_paste'),stack('rehydrated_steak')],'bio_paste');
crafting('spice_cake',[stack('spice_dough'),stack('chukka_egg'),stack('chukka_egg'),stack('chukka_egg'),stack('jerboa_water_vial')],'spice_cake');
crafting('weirding_module',[stack('jerboa_hide_paste'),'minecraft:orange_dye'],'jerboa_egg');
crafting('weirding_module_smuggled',[stack('jerboa_hide_paste'),smuggled],'jerboa_egg');
crafting('contaminated_spice_block',Array(9).fill(stack('polluted_refined_spice')),'contaminated_spice_block');
writeFileSync(root+'JarvisConnector/src/main/resources/survival-food-recipes.json',JSON.stringify({version:1,smoker:[{id:'jerboa_leather',input:'jerboa_hide_paste',inputCommand:stack('jerboa_hide_paste'),result:'jerboa_leather',amount:4},{id:'spice_bread',input:'bio_paste',inputCommand:stack('bio_paste'),result:'spice_bread',amount:1},{id:'chukka_cooked_meat',input:'chukka_raw_meat',inputCommand:stack('chukka_raw_meat'),result:'chukka_cooked_meat',amount:1}]},null,2)+'\n');
const path=root+'JarvisConnector/src/main/resources/item-templates.json',policy=JSON.parse(readFileSync(path));
for(const d of definitions)policy.templates[d[0]]={policy:policy.policy,quality:d[3],equipmentMark:d[4],itemClass:d[5],material:d[2].toLowerCase()};
writeFileSync(path,JSON.stringify(policy,null,2)+'\n');
console.log('Generated native fauna item definitions, food recipes and smoker projection policy.');
