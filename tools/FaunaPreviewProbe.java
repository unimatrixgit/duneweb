package com.dunerealms.jarvis;
import org.bukkit.*;
import org.bukkit.block.BrewingStand;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import com.example.duneterrain.ArrakisEcology;
public final class FaunaPreviewProbe extends JavaPlugin implements Listener {
 private SurvivalFoodRecipes recipes; private org.bukkit.block.Block bloodBlock,boostBlock; private int brews;
 private static void require(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
 @Override public void onEnable(){try{var metadata=new ItemMetadataOverlay(this);recipes=new SurvivalFoodRecipes(this,metadata);new ArrakisBrewing(this,metadata,recipes);ArrakisEcology.start(this);Bukkit.getPluginManager().registerEvents(this,this);Bukkit.getScheduler().runTaskLater(this,()->{try{setup();}catch(Throwable t){fail(t);}},60);}catch(Throwable t){fail(t);}}
 private void fail(Throwable t){getLogger().severe("FAUNA_PREVIEW_FAIL "+t);t.printStackTrace();Bukkit.shutdown();}
 private static ItemStack spice(){var s=new ItemStack(Material.ORANGE_DYE);var m=s.getItemMeta();m.getPersistentDataContainer().set(new NamespacedKey("dunerealms","item"),PersistentDataType.STRING,"spice");s.setItemMeta(m);return s;}
 private void setup()throws Exception{
  var world=Bukkit.getWorld("arrakis");require(world!=null,"world absent");
  for(String id:new String[]{"blood_vial","water_of_life","dunesponge","dunesponge_filled","farmers_bucket","chukka_egg","chukka_raw_meat","chukka_cooked_meat","jerboa_egg","jerboa_water_vial"}){var item=recipes.nativeItem(id);require(id.equals(item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey("executableitems","ei-id"),PersistentDataType.STRING)),"item missing "+id);}
  var p=new Location(world,8,81,8);p.getChunk().setForceLoaded(true);for(int x=2;x<15;x++)for(int z=2;z<15;z++)world.getBlockAt(x,80,z).setType(Material.STONE); bloodBlock=p.getBlock();boostBlock=p.clone().add(2,0,0).getBlock();
  var blood=recipes.nativeItem("blood_vial");var potion=new ItemStack(Material.POTION);var m=(PotionMeta)potion.getItemMeta();m.setBasePotionType(PotionType.STRONG_STRENGTH);potion.setItemMeta(m);ItemOrigin.created(potion,"caladan");require(ArrakisBrewing.boostable(potion),"import eligibility");
  makeStand(bloodBlock,blood);makeStand(boostBlock,potion);
  var at=p.clone().add(0,1,3);world.spawn(at,Rabbit.class);var chicken=world.spawn(at,Chicken.class,c->{c.setPersistent(true);c.setRemoveWhenFarAway(false);c.getPersistentDataContainer().set(new NamespacedKey("dunerealms","chukka"),PersistentDataType.BYTE,(byte)1);});
  Bukkit.getScheduler().runTaskLater(this,()->{try{require(chicken.isValid(),"chukka missing");require(world.getEntitiesByClass(Armadillo.class).stream().anyMatch(e->e.getPersistentDataContainer().has(new NamespacedKey("dunerealms","jerboa"))),"jerboa carrier absent");require(world.getEntitiesByClass(ItemDisplay.class).stream().anyMatch(e->e.getPersistentDataContainer().has(new NamespacedKey("dunerealms","fauna_model_for"))),"jerboa display absent");getLogger().info("FAUNA_MOBS_PASS");}catch(Throwable t){fail(t);}},80);
  Bukkit.getScheduler().runTaskLater(this,()->{try{require(brews>=2,"native brew events absent: "+brews);for(int i=0;i<3;i++){var r=((BrewingStand)boostBlock.getState()).getInventory().getItem(i);require(r!=null&&r.getItemMeta() instanceof PotionMeta pm&&pm.getAllEffects().stream().anyMatch(e->e.getType().equals(PotionEffectType.STRENGTH)&&e.getAmplifier()==2),"imported potion boost incorrect");} getLogger().info("FAUNA_PREVIEW_PASS native brewing, item identities and carrier/display");Bukkit.shutdown();}catch(Throwable t){fail(t);}},540);
 }
 private void makeStand(org.bukkit.block.Block b,ItemStack input){b.setType(Material.BREWING_STAND);var stand=(BrewingStand)b.getState();stand.setFuelLevel(20);stand.update();var inv=((BrewingStand)b.getState()).getInventory();for(int i=0;i<3;i++)inv.setItem(i,input.clone());inv.setIngredient(spice());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void brew(BrewEvent e){if(e.getBlock().equals(bloodBlock)||e.getBlock().equals(boostBlock)){brews++;getLogger().info("FAUNA_BREW_EVENT "+e.getResults().size());}}
}
