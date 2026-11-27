package com.dunerealms.jarvis;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Furnace;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
public final class CookingProbe extends JavaPlugin {
 ItemMetadataOverlay overlay;final List<Furnace> ovens=new ArrayList<>();final List<ItemStack> expected=new ArrayList<>();
 @Override public void onEnable(){
  try{
   new EquipmentLoreStyle(this);
   var raw=new ItemStack(Material.RABBIT);var meta=raw.getItemMeta();meta.getPersistentDataContainer().set(new NamespacedKey("probe","custom"),PersistentDataType.STRING,"raw");raw.setItemMeta(meta);
   var cooked=new ItemStack(Material.COOKED_RABBIT);meta=cooked.getItemMeta();meta.getPersistentDataContainer().set(new NamespacedKey("executableitems","ei-id"),PersistentDataType.STRING,"probe_custom_cooked");cooked.setItemMeta(meta);
   Bukkit.addRecipe(new FurnaceRecipe(new NamespacedKey("probe","custom"),cooked,new RecipeChoice.ExactChoice(raw),0.7f,20));
   overlay=new ItemMetadataOverlay(this);
   Bukkit.getScheduler().runTaskLater(this,()->setup(raw,cooked),40L);
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 void oven(int index,Material block,ItemStack input,ItemStack output){
  var world=Bukkit.getWorlds().getFirst();world.getChunkAt(0,0).setForceLoaded(true);var b=world.getBlockAt(index+1,180,1);b.setType(block);
  overlay.stamp(input);var f=(Furnace)b.getState();f.getInventory().clear();f.getInventory().setSmelting(input);f.getInventory().setFuel(new ItemStack(Material.COAL,2));ovens.add(f);overlay.stamp(output);expected.add(output);
 }
 void setup(ItemStack raw,ItemStack cooked){
  try{
   int items=0;for(var material:Material.values())if(material.isItem()&&!material.isAir()){var a=new ItemStack(material);overlay.stamp(a);if(!a.getItemMeta().getPersistentDataContainer().has(ItemMetadataOverlay.QUALITY))throw new IllegalStateException("No grade "+material);items++;}
   getLogger().info("PROBE all vanilla items classified: "+items);
   oven(0,Material.FURNACE,new ItemStack(Material.COBBLESTONE,2),new ItemStack(Material.STONE,2));
   oven(1,Material.FURNACE,new ItemStack(Material.OAK_LOG,2),new ItemStack(Material.CHARCOAL,2));
   oven(2,Material.BLAST_FURNACE,new ItemStack(Material.IRON_ORE,2),new ItemStack(Material.IRON_INGOT,2));
   oven(3,Material.SMOKER,new ItemStack(Material.BEEF,2),new ItemStack(Material.COOKED_BEEF,2));
   raw.setAmount(2);cooked.setAmount(2);oven(4,Material.FURNACE,raw,cooked);
   Bukkit.getScheduler().runTaskLater(this,this::verify,500L);
  }catch(Throwable e){failed(e);}
 }
 void verify(){try{
  for(int index=0;index<ovens.size();index++){
   var output=ovens.get(index).getInventory().getResult();var wanted=expected.get(index);
   if(output==null||output.getAmount()!=2||!output.isSimilar(wanted))throw new IllegalStateException("Oven "+index+" expected "+wanted+" got "+output);
   getLogger().info("PROBE oven "+index+" PASS two "+output.getType()+" with matching metadata");
  }
  getLogger().info("PROBE SUCCESS native furnace/smoker/blast and custom recipe priority");Bukkit.shutdown();
 }catch(Throwable e){failed(e);}}
 void failed(Throwable e){getLogger().log(java.util.logging.Level.SEVERE,"PROBE FAILED",e);Bukkit.shutdown();}
}


