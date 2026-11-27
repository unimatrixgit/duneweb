package com.example.dunerealms;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.*;
import com.google.gson.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.enchantments.Enchantment;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/** Synthetic compatibility fixture only: never opens a network-profile database. */
public final class NetworkCodecProbe extends JavaPlugin {
 public void onEnable(){Bukkit.getScheduler().runTaskLater(this,()->{try{run();}catch(Throwable failure){getLogger().severe("NETWORK_CODEC_FAIL "+failure);failure.printStackTrace();}finally{Bukkit.shutdown();}},20);}
 private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
 private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
 private Object codec()throws Exception{var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);return ((sun.misc.Unsafe)field.get(null)).allocateInstance(SharedDatabase.class);}
 private static JsonObject describe(ItemStack item){var result=new JsonObject();if(item==null){result.addProperty("empty",true);return result;}result.addProperty("material",item.getType().name());result.addProperty("amount",item.getAmount());var meta=item.getItemMeta();if(meta!=null){result.addProperty("name",meta.displayName()==null?"":PlainTextComponentSerializer.plainText().serialize(meta.displayName()));var lore=new JsonArray();for(var line:meta.lore()==null?List.<Component>of():meta.lore())lore.add(PlainTextComponentSerializer.plainText().serialize(line));result.add("lore",lore);var data=new JsonObject();for(var key:meta.getPersistentDataContainer().getKeys()){var value=meta.getPersistentDataContainer().get(key,PersistentDataType.STRING);if(value!=null)data.addProperty(key.toString(),value);}result.add("data",data);var enchantments=new JsonObject();meta.getEnchants().forEach((key,value)->enchantments.addProperty(key.getKey().toString(),value));result.add("enchantments",enchantments);}return result;}
 private static ItemStack tagged(Material material,int amount,String name,String quality,String mark){var item=new ItemStack(material,amount);var meta=item.getItemMeta();meta.displayName(Component.text(name));meta.lore(List.of(Component.text(quality+" | MK "+mark),Component.text("Origin world: Arrakis")));for(var entry:Map.of("quality",quality,"equipment_mark",mark,"origin_world","arrakis","metadata_policy","s1-item-metadata-v1").entrySet())meta.getPersistentDataContainer().set(new NamespacedKey("dunerealms",entry.getKey()),PersistentDataType.STRING,entry.getValue());item.setItemMeta(meta);return item;}
 private void run()throws Exception{
  Object codec=codec();Method encode=SharedDatabase.class.getDeclaredMethod("encode",ItemStack[].class),decode=SharedDatabase.class.getDeclaredMethod("decode",String.class);encode.setAccessible(true);decode.setAccessible(true);
  Path path=Path.of(System.getProperty("dune.codec.fixture","codec-fixture.json"));String mode=System.getProperty("dune.codec.mode","export");JsonObject fixture;
  if(mode.equals("export")){
   ItemStack spice=tagged(Material.ORANGE_DYE,64,"Melange Spice","uncommon","1"),armour=tagged(Material.NETHERITE_CHESTPLATE,1,"Imperial Stillsuit","legendary","14"),bread=tagged(Material.ENCHANTED_GOLDEN_APPLE,8,"Spice Bread","very_rare","9");armour.addUnsafeEnchantment(Enchantment.PROTECTION,6);armour.addUnsafeEnchantment(Enchantment.UNBREAKING,4);var meta=spice.getItemMeta();meta.getPersistentDataContainer().set(new NamespacedKey("dunerealms","item"),PersistentDataType.STRING,"spice");spice.setItemMeta(meta);
   ItemStack[] inventory={new ItemStack(Material.DIRT,64),spice,armour,bread,new ItemStack(Material.COOKED_RABBIT,12),null,null};fixture=new JsonObject();fixture.addProperty("synthetic",true);fixture.addProperty("sourceVersion",Bukkit.getVersion());fixture.addProperty("inventory",(String)encode.invoke(codec,(Object)inventory));var nativePayloads=new JsonArray();var expected=new JsonArray();for(var item:inventory){expected.add(describe(item));nativePayloads.add(item==null?JsonNull.INSTANCE:new JsonPrimitive(Base64.getEncoder().encodeToString(item.serializeAsBytes())));}fixture.add("expected",expected);fixture.add("nativePayloads",nativePayloads);Files.writeString(path,JSON.toJson(fixture));
  }else fixture=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
  check(fixture.get("synthetic").getAsBoolean(),"Only synthetic inventory fixtures are allowed");
  if(Boolean.getBoolean("dune.codec.worldMigration")){
   World world=Bukkit.getWorlds().getFirst();
   if(mode.equals("export")){
    world.getBlockAt(13,80,13).setType(Material.DIAMOND_BLOCK);
    world.getBlockAt(14,80,13).setType(Material.GOLD_BLOCK);
    world.setGameRule(GameRule.WATER_SOURCE_CONVERSION,false);
    world.setGameRule(GameRule.DO_FIRE_TICK,false);
    JsonObject marker=new JsonObject();marker.addProperty("name",world.getName());marker.addProperty("uid",world.getUID().toString());fixture.add("world",marker);Files.writeString(path,JSON.toJson(fixture));world.save();
   }else{
    JsonObject marker=fixture.getAsJsonObject("world");check(marker!=null,"Missing synthetic world fixture");
    check(world.getName().equals(marker.get("name").getAsString()),"Legacy world name changed");
    check(world.getUID().toString().equals(marker.get("uid").getAsString()),"World identity changed");
    check(world.getBlockAt(13,80,13).getType()==Material.DIAMOND_BLOCK&&world.getBlockAt(14,80,13).getType()==Material.GOLD_BLOCK,"Existing blocks changed during storage migration");
    check(Boolean.FALSE.equals(world.getGameRuleValue(GameRule.WATER_SOURCE_CONVERSION))&&Boolean.FALSE.equals(world.getGameRuleValue(GameRule.DO_FIRE_TICK)),"World gamerules changed");
    getLogger().info("WORLD_MIGRATION_SUCCESS legacyName=true identity=true existingBlocks=true gamerules=true");
   }
  }
  ItemStack[] decoded=(ItemStack[])decode.invoke(codec,fixture.get("inventory").getAsString());var expected=fixture.getAsJsonArray("expected");var payloads=fixture.getAsJsonArray("nativePayloads");check(decoded.length==expected.size(),"Inventory slot count changed");
  for(int i=0;i<decoded.length;i++){check(describe(decoded[i]).equals(expected.get(i)),"Network inventory changed at slot "+i);if(!payloads.get(i).isJsonNull())check(describe(ItemStack.deserializeBytes(Base64.getDecoder().decode(payloads.get(i).getAsString()))).equals(expected.get(i)),"Exchange payload changed at slot "+i);}
  var receipt=new JsonObject();receipt.addProperty("mode",mode);receipt.addProperty("passed",true);receipt.addProperty("databaseConnected",false);receipt.addProperty("sourceVersion",fixture.get("sourceVersion").getAsString());receipt.addProperty("targetVersion",Bukkit.getVersion());receipt.addProperty("slots",decoded.length);Files.writeString(Path.of("codec-result.json"),JSON.toJson(receipt));getLogger().info("NETWORK_CODEC_SUCCESS "+JSON.toJson(receipt).replace('\n',' '));
 }
}
