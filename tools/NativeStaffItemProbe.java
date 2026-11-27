import java.lang.reflect.*;import java.util.*;
import org.bukkit.*;import org.bukkit.entity.Player;import org.bukkit.inventory.*;import org.bukkit.inventory.meta.Damageable;import org.bukkit.plugin.java.JavaPlugin;import org.bukkit.enchantments.Enchantment;
/** Isolated actual-Bukkit item tests; proxy inventory never belongs to a real player. */
public final class NativeStaffItemProbe {
 public static void run(JavaPlugin probe)throws Exception{
  ItemStack[] slots=new ItemStack[41];var inventory=(PlayerInventory)Proxy.newProxyInstance(PlayerInventory.class.getClassLoader(),new Class<?>[]{PlayerInventory.class},(p,m,a)->switch(m.getName()){
   case "getStorageContents"->Arrays.copyOf(slots,36);case "setStorageContents"->{System.arraycopy((ItemStack[])a[0],0,slots,0,36);yield null;}
   case "getSize"->41;case "getItem"->slots[(Integer)a[0]];case "setItem"->{slots[(Integer)a[0]]=(ItemStack)a[1];yield null;}default->null;
  });
  var player=(Player)Proxy.newProxyInstance(Player.class.getClassLoader(),new Class<?>[]{Player.class},(p,m,a)->m.getName().equals("getInventory")?inventory:null);
  var translator=Bukkit.getPluginManager().getPlugin("JarvisTranslator");var created=translator.getClass().getMethod("markCreatedItem",ItemStack.class);
  var spice=new ItemStack(Material.ORANGE_DYE,17);var meta=spice.getItemMeta();meta.getPersistentDataContainer().set(new NamespacedKey("dunerealms","item"),org.bukkit.persistence.PersistentDataType.STRING,"spice");spice.setItemMeta(meta);created.invoke(translator,spice);slots[0]=spice;
  var plainDye=new ItemStack(Material.ORANGE_DYE,9);created.invoke(translator,plainDye);slots[1]=plainDye.clone();
  var cls=probe.getClass().getClassLoader().loadClass("com.example.duneess.StaffItemTools");var ctor=cls.getDeclaredConstructor(JavaPlugin.class);ctor.setAccessible(true);var instance=ctor.newInstance(probe);var condense=cls.getDeclaredMethod("condense",Player.class);condense.setAccessible(true);
  if(!Integer.valueOf(1).equals(condense.invoke(instance,player)))throw new IllegalStateException("Staff compression count wrong");int raw=0,blocks=0,dye=0;
  for(var item:slots)if(item!=null){if(item.getType()==Material.DRIED_KELP_BLOCK)blocks+=item.getAmount();else if(item.isSimilar(spice))raw+=item.getAmount();else if(item.isSimilar(plainDye))dye+=item.getAmount();}
  if(raw!=8||blocks!=1||dye!=9)throw new IllegalStateException("Condense lost items or compressed dye");
  var helmet=new ItemStack(Material.IRON_HELMET);var hm=(Damageable)helmet.getItemMeta();hm.setDamage(7);hm.setLore(List.of("Retain this lore"));hm.addEnchant(Enchantment.UNBREAKING,3,true);helmet.setItemMeta(hm);slots[39]=helmet;
  var shovel=new ItemStack(Material.WOODEN_SHOVEL);var sm=(Damageable)shovel.getItemMeta();sm.setDamage(5);shovel.setItemMeta(sm);slots[40]=shovel;
  var repair=cls.getDeclaredMethod("repair",Player.class);repair.setAccessible(true);if(!Integer.valueOf(2).equals(repair.invoke(null,player))||((Damageable)slots[39].getItemMeta()).getDamage()!=0||((Damageable)slots[40].getItemMeta()).getDamage()!=0||slots[39].getEnchantmentLevel(Enchantment.UNBREAKING)!=3||!slots[39].getItemMeta().getLore().equals(List.of("Retain this lore")))throw new IllegalStateException("Repair lost lore/enchantments or skipped armour/offhand");
  probe.getLogger().info("STAFF_ITEM_PROBE_PASS condensed=1 rawRemainder=8 dyeRetained=9 repaired=2 armourAndOffhand=true metadataRetained=true");
 }
}
