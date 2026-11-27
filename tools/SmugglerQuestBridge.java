package com.example.dunenpc;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Additive native receipt hook; called only after DuneNPC's paid, saved cargo delivery. */
public final class SmugglerQuestBridge {
 private static final NamespacedKey EI=new NamespacedKey("executableitems","ei-id"),FINITE=new NamespacedKey("dunerealms","finite_arrakis_water"),INTERDICTED=new NamespacedKey("dunerealms","last_bounty_interdiction");
 private static final NamespacedKey GUILD=new NamespacedKey("dunerealms","guild"),CHARACTER=new NamespacedKey("dunerealms","quest_character");
 private SmugglerQuestBridge(){}
 /** The normal service click is unchanged. Sneak-click opens the corresponding quest dialogue. */
 public static boolean questInteraction(PlayerInteractEntityEvent event){if(event.getHand()!=EquipmentSlot.HAND||!event.getPlayer().isSneaking())return false;var data=event.getRightClicked().getPersistentDataContainer();String role=data.has(GUILD,PersistentDataType.BYTE)?"guild_navigator":"esmar_tuek".equals(data.get(CHARACTER,PersistentDataType.STRING))?"esmar_tuek":null;if(role==null)return false;if(event.isCancelled())return true;var gui=Bukkit.getPluginManager().getPlugin("DunerealmsGUI");if(gui==null||!gui.isEnabled())return false;try{gui.getClass().getMethod("openNativeQuestContact",Player.class,String.class).invoke(gui,event.getPlayer(),role);event.setCancelled(true);return true;}catch(ReflectiveOperationException unavailable){return false;}}
 public static boolean spongeCargo(ItemStack item,String commodity){return "water".equals(commodity)&&item!=null&&item.getType()==Material.WET_SPONGE&&item.hasItemMeta()&&"dunesponge_filled".equals(item.getItemMeta().getPersistentDataContainer().get(EI,PersistentDataType.STRING))&&!item.getItemMeta().getPersistentDataContainer().has(new NamespacedKey("dunerealms","preview_only"));}
 private static int finiteBuckets(ItemStack[] items){int count=0;for(var i:items)if(i!=null&&i.getType()==Material.WATER_BUCKET&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(FINITE,PersistentDataType.BYTE))count+=i.getAmount();return count;}
 public static int legacyRefund(ItemStack[] before,ItemStack[] after){return Math.max(0,finiteBuckets(before)-finiteBuckets(after));}
 public static void delivered(Player p,Entity destination,String commodity,int amount,UUID source,double x,double z,long expiresAt){
  if(p==null||destination==null||source==null||source.equals(destination.getUniqueId())||!p.getWorld().getName().equalsIgnoreCase("arrakis"))return;
  int distance=(int)Math.floor(Math.hypot(destination.getLocation().getX()-x,destination.getLocation().getZ()-z));if(distance<64)return;
  long hit=p.getPersistentDataContainer().getOrDefault(INTERDICTED,PersistentDataType.LONG,0L);boolean opposed=hit>=expiresAt-30*60_000L&&hit<=expiresAt;
  UUID id=UUID.nameUUIDFromBytes(("smuggler-contract:"+p.getUniqueId()+":"+source+":"+expiresAt+":"+commodity+":"+amount).getBytes(StandardCharsets.UTF_8));
  var translator=Bukkit.getPluginManager().getPlugin("JarvisTranslator");if(translator==null||!translator.isEnabled())return;
  try{translator.getClass().getMethod("recordSmugglerDelivery",Player.class,UUID.class,String.class,int.class,int.class,boolean.class,UUID.class,UUID.class,long.class).invoke(translator,p,id,commodity,amount,distance,opposed,source,destination.getUniqueId(),expiresAt-30*60_000L);}catch(ReflectiveOperationException failure){translator.getLogger().warning("Native smuggler delivery receipt unavailable");}
 }
}
