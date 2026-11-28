"""Package original artwork without changing vanilla items or other planets' mobs."""
import hashlib, json, pathlib, struct, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
ART = ROOT / 'network/content-assets/ecology'
ITEMS = ('jerboa_raw_meat', 'jerboa_cooked_meat', 'jerboa_hide', 'jerboa_stew', 'jerboa_water_vial')
FOOD_ITEMS = ('jerboa_hide_paste', 'jerboa_leather', 'rehydrated_steak', 'spice_paste', 'bio_paste', 'spice_bread', 'spice_dough', 'jerboa_egg', 'spice_cake')
RABBITS = ('salt', 'white_splotched', 'brown', 'toast', 'gold', 'caerbannog', 'black', 'white')
WOLVES = ('wolf', 'wolf_ashen', 'wolf_black', 'wolf_chestnut', 'wolf_rusty', 'wolf_snowy', 'wolf_spotted', 'wolf_striped', 'wolf_woods')

def png(name, size):
    data = (ART / (name + '.png')).read_bytes()
    assert data[:8] == b'\x89PNG\r\n\x1a\n'
    assert struct.unpack('>II', data[16:24]) == size, name
    assert data[25] == 6, 'RGBA transparency required: ' + name
    return data

def build(output, expanded=False):
    output.mkdir(parents=True, exist_ok=True)
    metadata = {'pack': {'pack_format': 64, 'supported_formats': [64, 75], 'min_format': 64, 'max_format': 75, 'description': 'DuneRealms original Arrakis ecology artwork'}}
    common = {'pack.mcmeta': json.dumps(metadata).encode()}
    items = dict(common)
    if expanded: items["pack.mcmeta"] = json.dumps({"pack": {**metadata["pack"], "supported_formats": [64, 97], "max_format": 97}}).encode()
    for item in ITEMS + (("smuggled_spice", "refined_smuggled_spice", "polluted_refined_smuggled_spice", "dr_smuggler_shovel") if expanded else ()):
        items[f'assets/dunerealms/textures/item/ecology/{item}.png'] = png(item, (32, 32))
        items[f'assets/dunerealms/models/item/ecology/{item}.json'] = json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dunerealms:item/ecology/{item}'}}).encode()
        items[f'assets/dunerealms/items/ecology/{item}.json'] = json.dumps({'model': {'type': 'minecraft:model', 'model': f'dunerealms:item/ecology/{item}'}}).encode()
    for item in FOOD_ITEMS:
        items[f'assets/dunerealms/textures/item/ecology/{item}.png'] = (ART / 'food-icons' / (item + '.png')).read_bytes()
        items[f'assets/dunerealms/models/item/ecology/{item}.json'] = json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'dunerealms:item/ecology/{item}'}}).encode()
        items[f'assets/dunerealms/items/ecology/{item}.json'] = json.dumps({'model': {'type': 'minecraft:model', 'model': f'dunerealms:item/ecology/{item}'}}).encode()
    for name in ('jerboa', 'jerboa_walk_left', 'jerboa_walk_right', 'jerboa_curled', 'tiny_worm'):
        model = (ART / 'models' / (name + '.json')).read_bytes()
        assert json.loads(model)['elements'], 'Real custom geometry required'
        items[f'assets/dunerealms/models/entity/{name}.json'] = model
        items[f'assets/dunerealms/items/entity/{name}.json'] = json.dumps({'model': {'type': 'minecraft:model', 'model': f'dunerealms:entity/{name}'}}).encode()
    items['assets/dunerealms/textures/entity/jerboa.png'] = (ART / 'textures/jerboa.png').read_bytes()
    items['assets/dunerealms/sounds.json'] = json.dumps({f'jerboa.{name}': {'sounds': [f'dunerealms:jerboa_{name}']} for name in ('idle', 'hurt')}).encode()
    for name in ('idle', 'hurt'):
        items[f'assets/dunerealms/sounds/jerboa_{name}.ogg'] = (ART / 'sounds' / f'jerboa_{name}.ogg').read_bytes()
    items['licenses/Runes-and-Dunes-MIT.txt'] = (ART / 'vendor/runes-and-dunes/NOTICE.txt').read_bytes()
    entities = dict(common)
    if expanded:
        texture=png('spice_block',(32,32))
        items['assets/dunerealms/textures/block/spice_block.png']=texture
        # The native kelp-block carrier is reserved for compressed spice.
        for face in ('top','side','bottom'):
            items[f'assets/minecraft/textures/block/dried_kelp_{face}.png']=texture
        for item in ('spice_block','smuggled_spice_block'):
            items[f'assets/dunerealms/models/item/ecology/{item}.json']=json.dumps({'parent':'minecraft:block/cube_all','textures':{'all':'dunerealms:block/spice_block'}}).encode()
            items[f'assets/dunerealms/items/ecology/{item}.json']=json.dumps({'model':{'type':'minecraft:model','model':f'dunerealms:item/ecology/{item}'}}).encode()
    creature_meta = {'pack': {**metadata['pack'], 'supported_formats': [64, 97], 'max_format': 97}}
    entities['pack.mcmeta'] = json.dumps(creature_meta).encode()
    for rabbit in RABBITS:
        entities[f'assets/minecraft/textures/entity/rabbit/{rabbit}.png'] = png('jerboa', (64, 32))
    for rabbit in RABBITS:
        entities[f'assets/minecraft/textures/entity/rabbit/rabbit_{rabbit}.png'] = png('jerboa_modern', (64, 64))
        entities[f'assets/minecraft/textures/entity/rabbit/rabbit_{rabbit}_baby.png'] = png('jerboa_baby', (32, 32))
    for wolf in WOLVES:
        for state in ('', '_tame', '_angry'):
            entities[f'assets/minecraft/textures/entity/wolf/{wolf}{state}.png'] = png('worm_pet', (64, 32))
    if expanded:
        entities["assets/minecraft/textures/entity/camel/camel.png"] = png("dune_camel", (128, 128))
        entities["assets/minecraft/textures/entity/camel/camel_baby.png"] = png("dune_camel_baby", (64, 64))
    result = {}
    for name, entries in [('DuneRealms-Ecology-Items-v2.zip' if expanded else 'DuneRealms-Ecology-Items-v1.zip', items), ('DuneRealms-Arrakis-Creatures-v3.zip' if expanded else 'DuneRealms-Arrakis-Creatures-v2.zip', entities)]:
        path = output / name
        with zipfile.ZipFile(path, 'w', zipfile.ZIP_DEFLATED) as archive:
            for key, value in sorted(entries.items()):
                info = zipfile.ZipInfo(key, (2026, 11, 23, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                archive.writestr(info, value)
        data = path.read_bytes()
        result[name] = {'sha1': hashlib.sha1(data).hexdigest(), 'sha256': hashlib.sha256(data).hexdigest(), 'bytes': len(data), 'entries': len(entries)}
    return result

if __name__ == '__main__':
    print(json.dumps(build(pathlib.Path(sys.argv[1]), "--expanded" in sys.argv[2:])))
