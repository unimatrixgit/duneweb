package com.dunerealms.jarvis;

import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

final class PlanetItemArtwork {
 private static final Set<Material> CUBE_ITEMS=Set.of(
  Material.STONE,Material.SAND,Material.RED_SAND,Material.COBBLESTONE,Material.DIRT,Material.OAK_PLANKS);

 private PlanetItemArtwork(){}

 static void apply(Material material,ItemMeta meta,boolean enabled){
  var model=meta.getItemModel();
  boolean managed=model!=null&&model.getNamespace().equals("dunerealms")&&model.getKey().startsWith("planets/");
  if(model!=null&&!managed)return;
  String origin=meta.getPersistentDataContainer().get(ItemOrigin.WORLD,PersistentDataType.STRING);
  String profile=profile(origin);
  if(enabled&&profile!=null&&CUBE_ITEMS.contains(material)){
   meta.setItemModel(new NamespacedKey("dunerealms","planets/"+profile+"/"+material.name().toLowerCase(Locale.ROOT)));
  }else if(managed){
   meta.setItemModel(null);
  }
 }

 private static String profile(String origin){
  if(origin==null)return null;
  return switch(origin){
   case "lobby","guild_lobby"->"guild";
   case "arrakis","arrakduin"->"arrakis";
   case "caladan","kaladam"->"caladan";
   case "giedi-prime","giedi_prime","giedermark"->"giedi_prime";
   case "kaitain","kaiterhof"->"kaitain";
   case "sigma-draconis-iv","sigma_draconis_iv","sigmadraken-iv","sigmadraken_iv"->"sigma_draconis_iv";
   default->null;
  };
 }
}
