import {readFileSync,writeFileSync,readdirSync} from 'node:fs';
import {createHash} from 'node:crypto';
const root=new URL('../',import.meta.url),read=p=>readFileSync(new URL(p,root)),hash=b=>createHash('sha256').update(b).digest('hex');
const names=['rates-and-charges.html','bank-rates.css','bank-rates.js','downloads/rates-guide-manifest.json','downloads/dunerealms-rates-guide-20261118.pdf'];
const files=Object.fromEntries(names.map(name=>{
 let bytes=read('website/web/'+name);const mime=name.endsWith('.html')?'text/html; charset=utf-8':name.endsWith('.css')?'text/css; charset=utf-8':name.endsWith('.js')?'text/javascript; charset=utf-8':name.endsWith('.json')?'application/json; charset=utf-8':'application/pdf';
 if(name.endsWith('.html')){const key=JSON.stringify('/'+name)+':';let prepared=null;for(const shard of [...read('website/dist/server/index.js').toString().matchAll(/from "\.\/(assets-[a-f0-9]+\.mjs)"/g)].map(m=>m[1])){const source=read('website/dist/server/'+shard).toString();const start=source.indexOf(key);if(start>=0){const end=source.indexOf('],',start);prepared=JSON.parse(source.slice(start+key.length,end+1));break;}}if(!prepared)throw Error('Build prepared tariff HTML first');bytes=Buffer.from(prepared[1],'base64');}
 return[name,{mime,data:bytes.toString('base64'),sha256:hash(bytes)}];
}));
const helpers=Object.fromEntries(['jarvis-dev-key.mjs','jarvis-dev-tariff-receipt.mjs'].map(name=>{const b=read('tools/'+name);return[name,{data:b.toString('base64'),sha256:hash(b)}];}));
const template=read('tools/tariff-hotfix-template.py').toString().replace('__FILES_JSON__',JSON.stringify(JSON.stringify(files))).replace('__HELPERS_JSON__',JSON.stringify(JSON.stringify(helpers)));
if(!process.argv[2])throw Error('Specify staged script path');writeFileSync(process.argv[2],template);console.log(JSON.stringify({files:names,script:process.argv[2],containsSecrets:false}));
