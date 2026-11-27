import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

spec = importlib.util.spec_from_file_location('upgrade', Path(__file__).with_name('upgrade-datapack-26.py'))
upgrade = importlib.util.module_from_spec(spec)
spec.loader.exec_module(upgrade)


class PackUpgradeTests(unittest.TestCase):
    def test_26_2_dripstone_migration_keeps_giedi_dry(self):
        source = {'type': 'minecraft:dripstone_cluster', 'config': {
            'chance_of_dripstone_column_at_max_distance_from_center': 0.1,
            'max_distance_from_edge_affecting_chance_of_dripstone_column': 3,
            'dripstone_block_layer_thickness': {'type': 'minecraft:uniform', 'min_inclusive': 2, 'max_inclusive': 4},
            'height': {'type': 'minecraft:uniform', 'min_inclusive': 3, 'max_inclusive': 6}, 'wetness': 0}}
        result = upgrade.convert_feature(source, '26.2')
        self.assertEqual(result['type'], 'minecraft:speleothem_cluster')
        self.assertEqual(result['config']['wetness'], 0)
        self.assertEqual(result['config']['height'], source['config']['height'])
        self.assertEqual(result['config']['pointed_block']['Name'], 'minecraft:pointed_dripstone')
        self.assertEqual(upgrade.convert_feature(result, '26.2'), result)

    def test_26_2_preserves_native_legacy_spawn_table(self):
        source = {'effects': {'sky_color': 8364543}, 'creature_spawn_probability': 0.07,
                  'spawners': {'creature': [], 'monster': [
                      {'type': 'minecraft:stray', 'minCount': 1, 'maxCount': 4, 'weight': 80}]}, 'spawn_costs': {}}
        result = upgrade.convert_biome(source, '26.2')
        self.assertEqual(result['spawners'], source['spawners'])
        self.assertEqual(result['creature_spawn_probability'], 0.07)
        self.assertNotIn('minecraft:gameplay/natural_mob_spawns', result['attributes'])
        self.assertEqual(result['attributes']['minecraft:visual/sky_color'], '#7fa1ff')

    def test_keeps_planet_features_and_empty_spawn_categories(self):
        source = {'features': [['minecraft:ore_coal_upper']], 'temperature': -0.5,
                  'effects': {'sky_color': 8364543, 'water_color': 4159204},
                  'spawners': {'creature': [], 'monster': [
                      {'type': 'minecraft:stray', 'minCount': 1, 'maxCount': 4, 'weight': 80}]}, 'spawn_costs': {}}
        result = upgrade.convert_biome(source)
        self.assertEqual(source['effects']['water_color'], 4159204)
        self.assertEqual(result['features'], source['features'])
        spawns = result['attributes']['minecraft:gameplay/natural_mob_spawns']['argument']['spawns_by_category']
        self.assertEqual(spawns['creature'], [])
        self.assertEqual(spawns['monster'][0]['count']['max_inclusive'], 4)
        self.assertEqual(result['effects']['water_color'], '#3f76e4')
        self.assertNotIn('spawners', result)
        self.assertEqual(upgrade.convert_biome(result), result)

    def test_unrelated_bytes_and_original_archive_are_preserved(self):
        with tempfile.TemporaryDirectory() as tmp:
            source, output = Path(tmp) / 'old.zip', Path(tmp) / 'new.zip'
            payload = b'original structure data\x00\xff'
            with zipfile.ZipFile(source, 'w') as z:
                z.writestr('pack.mcmeta', json.dumps({'pack': {'pack_format': 81, 'description': 'Dune'}}))
                z.writestr('data/dunerealms/structure/a.nbt', payload)
            before = source.read_bytes()
            upgrade.convert_pack(source, output)
            self.assertEqual(source.read_bytes(), before)
            with zipfile.ZipFile(output) as z:
                self.assertEqual(z.read('data/dunerealms/structure/a.nbt'), payload)
                self.assertEqual(json.loads(z.read('pack.mcmeta'))['pack']['min_format'], [121, 0])
            with self.assertRaises(ValueError):
                upgrade.convert_pack(source, output)


if __name__ == '__main__':
    unittest.main()
