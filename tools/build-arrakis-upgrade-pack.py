"""Build only from the installed native 1.21.11 data and existing biome pack.
No generated region files are read or changed.
"""
import json,pathlib,sys,zipfile,hashlib
server=pathlib.Path(sys.argv[1]);output=pathlib.Path(sys.argv[2])
with zipfile.ZipFile(server/'versions/1.21.11/paper-1.21.11.jar') as native,zipfile.ZipFile(server/'arrakis/datapacks/DuneRealms-Dune-Highlands-Datapack.zip') as existing:
    read=lambda path:json.loads(native.read(path))
    files={'pack.mcmeta':{'pack':{'min_format':[94,0],'max_format':[94,1],'description':'DuneRealms Arrakis · wildlife, caves and abandoned desert settlements'}}}
    biome_ids=['minecraft:desert','dunerealms:dense-spice','dunerealms:dune-highlands']
    for biome in biome_ids:
        namespace,name=biome.split(':');path=f'data/{namespace}/worldgen/biome/{name}.json'
        data=json.loads((native if namespace=='minecraft' else existing).read(path))
        data['spawners']={key:[] for key in data['spawners']}
        data['spawners']['creature']=[{'type':'minecraft:rabbit','weight':24,'minCount':4,'maxCount':8},{'type':'minecraft:camel','weight':2,'minCount':1,'maxCount':2}]
        data['creature_spawn_probability']=0.2
        files[path]=data
    for structure in ['desert_pyramid','mineshaft','village_desert']:
        files[f'data/minecraft/tags/worldgen/biome/has_structure/{structure}.json']={'replace':False,'values':biome_ids if structure=='mineshaft' else ['minecraft:desert']}
    pool='data/minecraft/worldgen/template_pool/village/desert/town_centers.json'
    data=read(pool);data['elements']=[row for row in data['elements'] if '/zombie/' in row['element'].get('location','')]
    assert data['elements'],'Native abandoned desert town templates unavailable'
    for row in data['elements']:row['weight']=1
    files[pool]=data
    # Native abandoned desert towns keep their matching ruined templates.
    output.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(output,'w',compression=zipfile.ZIP_DEFLATED) as target:
        for name,value in files.items():target.writestr(name,json.dumps(value,separators=(',',':'))+'\n')
print(json.dumps({'artifact':str(output),'sha256':hashlib.sha256(output.read_bytes()).hexdigest(),'biomes':biome_ids,'nativeAbandonedTownTemplates':len(data['elements'])}))
