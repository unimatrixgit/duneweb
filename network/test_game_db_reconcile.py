import importlib.util,pathlib,unittest,copy
spec=importlib.util.spec_from_file_location('reconcile',pathlib.Path(__file__).with_name('game-db-reconcile.py'));m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
def table(columns,rows):return {'columns':columns,'pk':[columns[0]],'rows':rows}
class ReconcileTest(unittest.TestCase):
 def setUp(self):
  self.a={'host':'Debian-bookworm-latest-amd64-base','tables':{'dune_players':table(['uuid','inventory','session_open'],[['u','retired','0']]),'dune_exchange_listings':table(['id','seller','payload'],[['1','u','shovel']])}}
  self.b={'host':'ubuntu-4gb-fsn1-1','tables':{'dune_players':table(['uuid','inventory','session_open'],[['u','central-with-withdrawn-item','0']]),'dune_exchange_listings':table(['id','seller','payload'],[]),'dune_exchange_inventory_ops':table(['id','listing_id','actor_uuid','kind'],[['op','1','u','cancel']])}}
 def test_committed_withdrawal_is_never_resurrected(self):
  p=m.plan(self.a,self.b);self.assertEqual(p['additions']['dune_players'],[]);self.assertEqual(p['inventoryVariants'][0]['retained'],'central');self.assertNotIn('dune_exchange_listings',m.sql_for(p,self.a))
 def test_unexplained_stock_difference_denied(self):
  self.b['tables']['dune_exchange_inventory_ops']['rows']=[]
  with self.assertRaises(ValueError):m.plan(self.a,self.b)
 def test_active_writer_denied(self):
  self.a['tables']['dune_players']['rows'][0][2]='1'
  with self.assertRaises(ValueError):m.plan(self.a,self.b)
 def test_money_conflict_denied(self):
  self.a['tables']['dune_economy_balances']=table(['uuid','amount'],[['u','9']]);self.b['tables']['dune_economy_balances']=table(['uuid','amount'],[['u','10']])
  with self.assertRaises(ValueError):m.plan(self.a,self.b)
 def test_recovery_data_is_not_logged(self):
  self.assertNotIn('central-with-withdrawn-item',str(m.plan(self.a,self.b)))
 def test_exact_quest_key_comparison_ignores_server_collation(self):
  sql=m.sql_for({'additions':{},'schedule':[(('buried-thunder',),'123')]},self.a)
  self.assertIn('WHERE BINARY quest_key=BINARY ',sql)
if __name__=='__main__':unittest.main()
