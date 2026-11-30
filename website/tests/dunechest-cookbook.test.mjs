import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {recipeCatalogue,recipeIcons} from '../scripts/recipe-catalogue.mjs';

test('DuneChest cookbook preserves shaped gaps, exact custom upgrade ingredients and all six outputs',()=>{
 const all=recipeCatalogue(),recipes=all.filter(r=>r.id.startsWith('dunechest_'));
 assert.equal(recipes.length,6);assert.equal(new Set(recipes.map(r=>r.output.id)).size,6);
 const by=id=>recipes.find(r=>r.id==='dunechest_'+id);
 const wrench=by('wrench');assert.deepEqual(wrench.grid.map(i=>i?.material??null),['iron_ingot',null,'iron_ingot',null,'iron_ingot',null,null,'stick',null]);assert.equal(wrench.inputs.length,4);
 for(const [tier,previous] of [[2,1],[3,2]]){
  const upgrade=by('speed_hopper_'+tier),core=upgrade.grid[4];assert.equal(core.id,'dunechest_speed_hopper_'+previous);assert.equal(core.custom,true);assert.ok(all.some(r=>r.output.id===core.id));
 }
 assert.equal(by('ender_chest').inputs.filter(i=>i.material==='obsidian').length,7);
 for(const r of recipes){assert.equal(r.grid.length,9);assert.equal(r.amount,1);assert.equal(r.shaped,true);assert.match(r.notes,/Not installed on Lobby/);assert.equal(r.output.quality,undefined);assert.equal(r.output.equipmentMark,undefined);}
 const icons=new Map(recipeIcons(recipes));assert.equal(icons.size,5);for(const bytes of icons.values())assert.equal(bytes.subarray(0,8).toString('hex'),'89504e470d0a1a0a');
 const provenance=JSON.parse(readFileSync(new URL('../data/cookbook/dunechest-source.json',import.meta.url)));assert.equal(provenance.sourceCommit,'56346a273d1b014fa256d26d34b4a4e33cc1d6b5');assert.equal(Object.keys(provenance.files).length,2);
 for(const [path,source] of Object.entries(provenance.icons))assert.equal(createHash('sha256').update(readFileSync(new URL('../data/cookbook/'+path,import.meta.url))).digest('hex'),source.sha256);
});
