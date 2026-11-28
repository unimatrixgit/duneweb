package com.dunerealms.jarvis;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

final class PlanetItemArtwork {
 private static final Set<Material> CUBE_ITEMS=loadCubeItems();

 private PlanetItemArtwork(){}

 private static Set<Material> loadCubeItems(){
  var input=PlanetItemArtwork.class.getResourceAsStream("/planet-cube-items.txt");
  if(input==null)throw new IllegalStateException("Missing planet-cube-items.txt");
  try(var reader=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8))){
   return reader.lines().map(String::trim).filter(line->!line.isEmpty())
    .map(line->Material.valueOf(line.toUpperCase(Locale.ROOT))).collect(Collectors.toUnmodifiableSet());
  }catch(IOException failure){throw new UncheckedIOException(failure);}
 }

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
