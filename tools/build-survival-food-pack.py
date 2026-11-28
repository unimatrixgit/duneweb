"""Append the new item art to the exact current network pack; preserve all old art."""
import pathlib,zipfile,hashlib,json,sys
ROOT=pathlib.Path(__file__).resolve().parents[1]
ITEMS=('jerboa_hide_paste','jerboa_leather','rehydrated_steak','spice_paste','bio_paste','spice_bread','spice_dough','jerboa_egg','spice_cake')
def build(base,output):
    assert hashlib.sha256(base.read_bytes()).hexdigest()=='fb837e7ee3a5afdda60fd8c73d817255c286adef0886f85312ba1ce1fb58a711'
    with zipfile.ZipFile(base) as source:entries={name:source.read(name) for name in source.namelist() if not name.endswith('/')}
    original=dict(entries)
    for item in ITEMS:
        data=(ROOT/'network/content-assets/ecology/food-icons'/f'{item}.png').read_bytes();assert data[:8]==b'\x89PNG\r\n\x1a\n' and data[25]==6
        entries[f'assets/dunerealms/textures/item/ecology/{item}.png']=data
        entries[f'assets/dunerealms/models/item/ecology/{item}.json']=json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'dunerealms:item/ecology/{item}'}}).encode()
        entries[f'assets/dunerealms/items/ecology/{item}.json']=json.dumps({'model':{'type':'minecraft:model','model':f'dunerealms:item/ecology/{item}'}}).encode()
    for name,data in original.items():assert entries[name]==data
    output.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(output,'w',zipfile.ZIP_DEFLATED) as target:
        for name,data in sorted(entries.items()):info=zipfile.ZipInfo(name,(2026,11,23,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED;target.writestr(info,data)
    data=output.read_bytes();return {'filename':output.name,'sha1':hashlib.sha1(data).hexdigest(),'sha256':hashlib.sha256(data).hexdigest(),'bytes':len(data),'entries':len(entries),'preservedEntries':len(original)}
if __name__=='__main__':print(json.dumps(build(pathlib.Path(sys.argv[1]),pathlib.Path(sys.argv[2]))))
