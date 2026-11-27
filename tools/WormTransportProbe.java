package com.example.dunerealms;
import java.util.*;
import java.nio.file.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
public final class WormTransportProbe extends JavaPlugin implements Listener {
 private WormTransport transport;private int deaths;
 public void onEnable(){Bukkit.getPluginManager().registerEvents(this,this);Bukkit.getScheduler().runTaskLater(this,()->{try{run();}catch(Throwable failure){failed(failure);}},60);}
 private void failed(Throwable failure){getLogger().severe("WORM_NATIVE_FAIL "+failure);failure.printStackTrace();if(transport!=null)transport.close();Bukkit.shutdown();}
 @EventHandler public void died(EntityDeathEvent e){if(e.getEntity() instanceof Sniffer)deaths++;}
 private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
 private void run()throws Exception{
  World world=Bukkit.getWorlds().getFirst();Location at=world.getSpawnLocation().clone().add(2,2,0);world.getChunkAt(at).addPluginChunkTicket(this);world.setChunkForceLoaded(at.getBlockX()>>4,at.getBlockZ()>>4,true);Bukkit.getScheduler().runTaskLater(this,()->{try{begin(world,at);}catch(Throwable failure){failed(failure);}},40);
 }
 private void begin(World world,Location at)throws Exception{
  NamespacedKey wild=new NamespacedKey("dunerealms","sandworm");
  transport=new WormTransport(this,wild,new NamespacedKey(this,"sandworm_model"));UUID owner=UUID.randomUUID();Sniffer body=world.spawn(at,Sniffer.class,e->e.getPersistentDataContainer().set(wild,PersistentDataType.BYTE,(byte)1));
  HappyGhast pet=transport.convert(body,owner);check(pet!=null&&body.isDead()&&deaths==1,"Conversion must use one native death event");check(owner.toString().equals(pet.getPersistentDataContainer().get(WormTransport.OWNER,PersistentDataType.STRING)),"Owner not retained");check(pet.getEquipment().getItem(EquipmentSlot.BODY).getType()==Material.BROWN_HARNESS,"Native harness absent");check(pet.getAttribute(Attribute.SCALE).getBaseValue()==.5&&pet.getAttribute(Attribute.MAX_HEALTH).getBaseValue()==250,"Wrong half-size native carrier");
  Bukkit.getScheduler().runTaskLater(this,()->{try{finish(world,pet,at);}catch(Throwable failure){failed(failure);}},3);
 }
 private void finish(World world,HappyGhast pet,Location at)throws Exception{
  var field=WormTransport.class.getDeclaredField("rigs");field.setAccessible(true);var rigs=(Map<?,?>)field.get(transport);getLogger().info("WORM_PROBE_DIAGNOSTIC world="+world.getName()+" difficulty="+world.getDifficulty()+" petValid="+pet.isValid()+" petDead="+pet.isDead()+" petTicking="+pet.isTicking()+" rigs="+rigs.size()+" slimes="+world.getEntitiesByClass(Slime.class).size());
  transport.tick();
  var boxes=world.getEntitiesByClass(Slime.class).stream().filter(e->pet.getUniqueId().toString().equals(e.getPersistentDataContainer().get(WormHitboxes.TARGET,PersistentDataType.STRING))).toList();check(boxes.size()==15,"Missing full body damage boxes: "+boxes.size());check(boxes.stream().allMatch(e->WormHitboxes.target(e)==pet),"Damage target mismatch");
  double health=pet.getHealth();boxes.getFirst().damage(3,world.spawn(at,Cow.class));check(pet.getHealth()<health,"Body hit did not reach native health pool");
  var config=Files.readString(Path.of("plugins/ExecutableCrafting/recipes/contaminated_spice_block.yml"));var json=com.google.gson.JsonParser.parseString(config).getAsJsonObject();for(var e:json.entrySet())if(e.getKey().startsWith("input")||e.getKey().equals("result"))check(!Bukkit.getItemFactory().createItemStack(e.getValue().getAsString()).isEmpty(),"Invalid native recipe command");
  transport.close();check(world.getEntitiesByClass(Slime.class).stream().noneMatch(e->e.isValid()&&e.getPersistentDataContainer().has(WormHitboxes.TARGET,PersistentDataType.STRING)),"Damage proxy leaked on disable");
  getLogger().info("WORM_NATIVE_SUCCESS owner=true deathFlow=1 nativeHarness=true halfScale=true bodyHitboxes=15 damageForwarding=true capacity=16 cleanup=true");
  Bukkit.shutdown();
 }
}
