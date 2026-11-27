package com.dunerealms.jarvis;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.plugin.java.JavaPlugin;

/** Isolated Paper smoke probe. Never install on a production server. */
public final class WarObjectiveProbe extends JavaPlugin {
 private WarCampaignWorker worker;private SharedGameApi api;
 @Override public void onEnable(){Bukkit.getScheduler().runTaskLater(this,this::probe,20);}
 private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
 private void probe(){
  var result=new JsonObject();result.addProperty("productionChanged",false);
  try{
   World world=Bukkit.getWorlds().getFirst();world.getChunkAt(0,0);world.getChunkAt(2,0);
   Material before=world.getBlockAt(0,90,0).getType(),below=world.getBlockAt(0,89,0).getType();
   api=new SharedGameApi(getDataFolder().toPath().resolve("intentionally-unconfigured.yml").toFile());worker=new WarCampaignWorker(this,api,"arrakis");
   long now=System.currentTimeMillis();UUID campaignId=UUID.randomUUID(),player=UUID.randomUUID();var campaign=new JsonObject();campaign.addProperty("id",campaignId.toString());campaign.addProperty("leaseUntil",now+40000);campaign.addProperty("endsAt",now+60000);
   JsonArray teams=new JsonArray(),provinces=new JsonArray(),reportProvinces=new JsonArray(),reportTeams=new JsonArray();
   for(int i=0;i<2;i++){
    var team=new JsonObject();team.addProperty("id","side-"+i);var roster=new JsonArray();var member=new JsonObject();member.addProperty("uuid",(i==0?player:UUID.randomUUID()).toString());roster.add(member);team.add("roster",roster);teams.add(team);
    UUID home=UUID.randomUUID();var province=new JsonObject();province.addProperty("id",home.toString());province.addProperty("name","Probe Home "+i);province.addProperty("server","arrakis");province.addProperty("ownerSideId","side-"+i);province.addProperty("claimRevision",1);var block=new JsonObject();block.addProperty("id",home.toString());block.addProperty("worldUuid",world.getUID().toString());var pos=new JsonObject();pos.addProperty("x",i*32);pos.addProperty("y",90);pos.addProperty("z",0);block.add("position",pos);province.add("homeBlock",block);provinces.add(province);
    var p=new JsonObject();p.addProperty("id",home.toString());reportProvinces.add(p);var rt=new JsonObject();rt.addProperty("id","side-"+i);rt.addProperty("name","Probe side "+i);reportTeams.add(rt);
   }
   campaign.add("teams",teams);campaign.add("provinces",provinces);var report=new JsonObject();report.addProperty("id",campaignId.toString());report.addProperty("revision",1);report.add("provinces",reportProvinces);report.add("teams",reportTeams);campaign.add("report",report);
   var view=new JsonObject();view.addProperty("ok",true);view.addProperty("observedAt",now);var rows=new JsonArray();rows.add(campaign);view.add("campaigns",rows);
   var apply=WarCampaignWorker.class.getDeclaredMethod("apply",JsonObject.class);apply.setAccessible(true);apply.invoke(worker,view);
   var marker=new NamespacedKey(this,"war_objective");var entities=world.getEntities().stream().filter(e->e.getPersistentDataContainer().has(marker,org.bukkit.persistence.PersistentDataType.BYTE)).toList();
   require(entities.stream().filter(e->e instanceof Interaction).count()==2,"Missing native deed hitboxes");require(entities.stream().filter(e->e instanceof ItemDisplay).count()==2,"Missing native chest displays");require(entities.stream().filter(e->e instanceof BlockDisplay).count()==2,"Missing native bedrock displays");require(entities.stream().filter(e->e instanceof TextDisplay).count()==2,"Missing native deed labels");require(entities.stream().noneMatch(Entity::isPersistent),"Objective entities must not persist in world data");
   require(world.getBlockAt(0,90,0).getType()==before&&world.getBlockAt(0,89,0).getType()==below,"Objective changed building blocks");require(worker.report(player).getAsJsonArray("campaigns").size()==1,"Roster report missing");
   worker.close();worker=null;require(world.getEntities().stream().noneMatch(e->e.getPersistentDataContainer().has(marker,org.bukkit.persistence.PersistentDataType.BYTE)),"Objective cleanup left entities");
   result.addProperty("passed",true);result.addProperty("nativeObjectiveEntities",entities.size());result.addProperty("worldBlocksUnchanged",true);result.addProperty("cleanupVerified",true);result.addProperty("realPlayerCombatTested",false);
  }catch(Throwable failure){result.addProperty("passed",false);result.addProperty("failure",failure.getClass().getSimpleName()+": "+failure.getMessage());getLogger().severe("DUNE WAR OBJECTIVE PROBE FAILED: "+failure.getClass().getSimpleName());}
  finally{if(worker!=null)worker.close();if(api!=null)api.close();try{Files.writeString(Path.of(System.getProperty("dune.probe.output","war-objective-result.json")),result.toString());}catch(Exception ignored){}getLogger().info("DUNE WAR OBJECTIVE PROBE "+result);Bukkit.shutdown();}
 }
}
