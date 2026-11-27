import {writeFile,mkdir} from 'node:fs/promises';
import {resolve,dirname} from 'node:path';
import {pathToFileURL} from 'node:url';
import {itemTemplateCatalogue} from '../website/control-panel/public/item-metadata-policy.mjs';
export const itemCatalogueJSON=()=>JSON.stringify(itemTemplateCatalogue(),null,2)+'\n';
if(process.argv[1]&&import.meta.url===pathToFileURL(resolve(process.argv[1])).href){const target=process.argv[2];if(!target)throw Error('Catalogue output required.');await mkdir(dirname(resolve(target)),{recursive:true});await writeFile(target,itemCatalogueJSON());console.log('Generated shared item metadata catalogue.');}
