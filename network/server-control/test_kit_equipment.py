import copy
import json
from pathlib import Path
import unittest
from kit_equipment import default_equipment, validate_equipment, validate_upgrade
import player_kits


class KitEquipmentTest(unittest.TestCase):
    def test_upgrades_reject_wrong_kind_duplicates_and_unbalanced_points(self):
        value = {'policy': 'legendary-player-v1', 'points': 2,
                 'bonuses': [{'piece': 'helmet', 'enchantment': 'protection', 'levels': 2}]}
        self.assertEqual(validate_upgrade(value, 'legendary', 'personal_sale'), value)
        for quality, kind in [('rare', 'personal_sale'), ('legendary', 'server_sale')]:
            with self.assertRaises(ValueError):
                validate_upgrade(value, quality, kind)
        for change in [dict(value, points=3), dict(value, bonuses=value['bonuses'] * 2)]:
            with self.assertRaises(ValueError):
                validate_upgrade(change, 'legendary', 'personal_sale')

    def setUp(self):
        self.fixtures = json.loads(Path(__file__).with_name('kit-equipment-fixtures.json').read_text())

    def test_browser_and_native_contracts_agree(self):
        self.assertEqual(validate_equipment(self.fixtures['valid']), self.fixtures['normalized'])
        for value in self.fixtures['invalid']:
            with self.subTest(value=value), self.assertRaises(ValueError):
                validate_equipment(value)

    def test_lore_keeps_blank_lines_and_independent_piece_edits(self):
        item = default_equipment({'lore': ['First', '', 'Third']})
        item['armor']['helmet']['lore'][0]['text'] = 'Edited'
        self.assertEqual(item['armor']['boots']['lore'][0]['text'], 'First')
        self.assertEqual(item['armor']['boots']['lore'][1]['text'], '')
        self.assertFalse(item['armor']['boots']['lore'][0]['italic'])

    def test_office_blueprints_validate_equipment_without_accepting_identity_overrides(self):
        body = {'uuid': '11111111-1111-4111-8111-111111111111', 'office': 'emperor',
                'term': 'current-term', 'version': 1, 'name': 'Imperial Regalia',
                'color': '#bca05b', 'lore': ['Duty endures.'], 'equipment': self.fixtures['valid']}
        self.assertEqual(player_kits.validate(body)['equipment'], self.fixtures['normalized'])
        invalid = copy.deepcopy(body)
        invalid['buyerUuid'] = '22222222-2222-4222-8222-222222222222'
        with self.assertRaises(ValueError):
            player_kits.validate(invalid)
        invalid = copy.deepcopy(body)
        invalid['equipment']['armor']['helmet']['lore'][0]['clickEvent'] = {'action': 'run_command'}
        with self.assertRaises(ValueError):
            player_kits.validate(invalid)


if __name__ == '__main__':
    unittest.main()
