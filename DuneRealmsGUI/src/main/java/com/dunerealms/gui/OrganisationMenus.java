package com.dunerealms.gui;

import com.google.gson.*;
import java.util.*;
import java.util.function.Consumer;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.event.ClickEvent;

/** One organisation panel, with separate Clan and Guild/Company presentation. */
final class OrganisationMenus implements Listener {
 private final JavaPlugin plugin;private final HouseBridge bridge;private final Consumer<Player> mentat,travel,house,quests,decisions,exchange,spice;
 private final java.util.function.Predicate<Player> artwork;
 private final Set<UUID> busy=new HashSet<>();
 private final Map<UUID,UUID> brandingRequests=new HashMap<>();


 private static final class Panel implements DuneMenuInventory {
  final UUID owner;final GuiSession gate;final Map<Integer,Runnable> actions=new HashMap<>();final Set<Integer> nativeReadOnly=new HashSet<>();final Map<Integer,BedrockForms.Choice> choices=new TreeMap<>();String title;String nativeSetting;DecisionsViewTransport.Style nativeStyle;boolean artwork;Inventory inventory;MenuDocument.Branding branding;
  Panel(Player p){owner=p.getUniqueId();gate=new GuiSession(owner);}
  public Inventory getInventory(){return inventory;}
 }
 OrganisationMenus(JavaPlugin plugin,HouseBridge bridge,Consumer<Player> mentat,Consumer<Player> travel,Consumer<Player> house,Consumer<Player> quests,Consumer<Player> decisions,Consumer<Player> exchange,Consumer<Player> spice,java.util.function.Predicate<Player> artwork){this.plugin=plugin;this.bridge=bridge;this.mentat=mentat;this.travel=travel;this.house=house;this.quests=quests;this.decisions=decisions;this.exchange=exchange;this.spice=spice;this.artwork=artwork;Bukkit.getPluginManager().registerEvents(this,plugin);}
 void console(Player p){var panel=panel(p,"Imperial Codex",0);panel.nativeStyle=DecisionsViewTransport.Style.CODEX;panel.nativeSetting="development.fullscreen-codex-viewers";put(panel,8,"Emergency rescue · 1,000 DM","Teleport to safety and heal · 24-hour cooldown",Material.TOTEM_OF_UNDYING,()->p.performCommand("duneess:rescue"));if(p.getWorld().getName().equals("arrakis"))put(panel,28,"Spice buyers","Spacing Guild · Smuggler · P&O payout",Material.ORANGE_DYE,()->spice.accept(p));put(panel,34,"Exchange","Buy, sell and collect your purchases",Material.CHEST,()->exchange.accept(p));var exchangeIcon=new ItemStack(Material.CHEST);var exchangeMeta=exchangeIcon.getItemMeta();exchangeMeta.displayName(Component.text("Exchange",NamedTextColor.GOLD));exchangeMeta.lore(List.of(Component.text("Buy · Sell · Add held item",NamedTextColor.GRAY)));exchangeIcon.setItemMeta(exchangeMeta);panel.inventory.setItem(34,exchangeIcon);put(panel,31,"Mission journal","Personal Experience and Reputation",Material.WRITABLE_BOOK,()->quests.accept(p));put(panel,32,"Decisions","Your current J.A.R.V.I.S. decisions",Material.ENCHANTED_BOOK,()->decisions.accept(p));put(panel,4,"Item lore archive","Preview the shared item lore cards",Material.WRITABLE_BOOK,()->lore(p));put(panel,19,"Clan","Your clan and Home Block",Material.GREEN_BANNER,()->open(p,"clans"));put(panel,22,"Company","Your companies and Home Blocks",Material.CYAN_BANNER,()->open(p,"companies"));put(panel,25,"POL","Your current political offices",Material.PURPLE_BANNER,()->open(p,"offices"));put(panel,37,"Your Mentat","Your personal briefing",Material.BOOK,()->mentat.accept(p));put(panel,40,"Spacing Guild","Transport and boarding windows",Material.COMPASS,()->travel.accept(p));put(panel,43,"Your House","Your allegiance and adviser",Material.NETHER_STAR,()->house.accept(p));close(panel,p);show(p,panel);}
 void open(Player p,String kind){
  if(!busy.add(p.getUniqueId()))return;
  Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{JsonObject data=null;try{data=bridge.organisations(p.getUniqueId());}catch(Exception ignored){}JsonObject result=data;if(!plugin.isEnabled())return;
   Bukkit.getScheduler().runTask(plugin,()->{busy.remove(p.getUniqueId());if(!p.isOnline())return;if(result==null){p.sendMessage("Your organisation keys are temporarily unavailable. Please reopen the menu.");return;}if(kind==null)start(p,result);else choose(p,result,kind);});
  });
 }
 void command(Player player,String kind,String[] args){
  if(args.length==0){open(player,kind);return;}
  String action=args[0].toLowerCase(Locale.ROOT);
  boolean deploy=action.equals("deploy");
  if(!Set.of("list","members","motd","home","sethome","claim","expand","warstatus","deployments","deploy").contains(action)||
    args.length>(action.equals("expand")||deploy?3:action.equals("list")?1:2)||deploy&&args.length<2||
    action.equals("expand")&&(args.length<2||!Set.of("north","east","south","west","all").contains(args[1].toLowerCase(Locale.ROOT)))){
   player.sendMessage("Use list, members, motd, home, sethome, claim, expand <direction>, warstatus, deployments, or deploy <war-key>. Add the organisation ID when you belong to several.");
   return;
  }
  if(!busy.add(player.getUniqueId()))return;
  UUID world=player.getWorld().getUID();
  Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{
   JsonObject data=null;
   try{data=bridge.organisations(player.getUniqueId());}catch(Exception ignored){}
   JsonObject result=data;
   if(!plugin.isEnabled())return;
   Bukkit.getScheduler().runTask(plugin,()->{
    busy.remove(player.getUniqueId());
    if(!player.isOnline()||!world.equals(player.getWorld().getUID()))return;
    if(result==null){player.sendMessage("Your organisation keys are temporarily unavailable.");return;}
    var rows=result.getAsJsonArray(kind);
    if(action.equals("list")){
     if(rows.isEmpty())player.sendMessage("You have no current organisations in this section.");
     for(var value:rows){var row=value.getAsJsonObject();player.sendMessage(name(row)+" · "+row.get("id").getAsString());}
     return;
    }
    int idIndex=action.equals("expand")||deploy?2:1;
    JsonObject row=null;
    if(args.length>idIndex){
     for(var value:rows){var candidate=value.getAsJsonObject();if(candidate.get("id").getAsString().equalsIgnoreCase(args[idIndex])){row=candidate;break;}}
    }else if(rows.size()==1)row=rows.get(0).getAsJsonObject();
    if(row==null){player.sendMessage("Use the list command to get an organisation ID.");return;}
    switch(action){
     case "members"->{
      if(row.has("members"))for(var value:row.getAsJsonArray("members")){
       var member=value.getAsJsonObject();player.sendMessage(member.get("name").getAsString()+" · "+member.get("role").getAsString());
      }
     }
     case "motd"->player.sendMessage(row.has("motd")?row.get("motd").getAsString():"No message has been published.");
     case "claim"->player.sendMessage("Claimed chunks: "+(row.has("usedChunks")?row.get("usedChunks").getAsString():"Unavailable"));
     case "warstatus"->warReportText(player);
     case "deployments","deploy"->deploymentCommand(player,kind,row,deploy?args[1]:null);
     case "home"->perform(player,kind,row,"travel-home",null,false);
     case "sethome","expand"->{
      if(!row.get("canManage").getAsBoolean()||!row.has("claimRevision")||row.get("claimRevision").isJsonNull()){
       player.sendMessage("A current management deed and claim revision are required.");return;
      }
      boolean expand=action.equals("expand");
      perform(player,kind,row,expand?"expand-claim":"set-home",expand?args[1].toLowerCase(Locale.ROOT):null,false);
     }
    }
   });
  });
 }
 void openHomeNpc(Player p,String kind,String id){
  if(!Set.of("clans","companies").contains(kind)||!busy.add(p.getUniqueId()))return;UUID world=p.getWorld().getUID();
  Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{JsonObject data=null;try{data=bridge.organisations(p.getUniqueId());}catch(Exception ignored){}JsonObject result=data;if(!plugin.isEnabled())return;
   Bukkit.getScheduler().runTask(plugin,()->{busy.remove(p.getUniqueId());if(!p.isOnline()||!world.equals(p.getWorld().getUID()))return;if(result!=null&&result.has(kind))for(var item:result.getAsJsonArray(kind)){var row=item.getAsJsonObject();if(row.has("id")&&id.equals(row.get("id").getAsString())){organisation(p,result,kind,row);return;}}p.sendMessage("This organisation contact is available to current authorised members.");});
  });
 }
 void lore(Player p){
  var panel=panel(p,"Item lore archive · Preview",false);panel.nativeStyle=DecisionsViewTransport.Style.ITEM_ARCHIVE;panel.nativeSetting="development.fullscreen-codex-viewers";String[] kinds={"MENU","EQUIPMENT","KIT","COMPONENT","TICKET","CASH","RIHLA","DEED","QUEST"};Material[] materials={Material.COMPASS,Material.IRON_SWORD,Material.CHEST,Material.AMETHYST_SHARD,Material.PAPER,Material.GOLD_NUGGET,Material.WRITABLE_BOOK,Material.MAP,Material.BOOK};
  for(int i=0;i<kinds.length;i++){String kind=kinds[i];Map<String,String> facts=switch(kind){case "EQUIPMENT"->Map.of("Grade","From issued equipment key","House","From House key","Durability","From actual item");case "KIT"->Map.of("Contents","From kit definition","State","Design preview");case "COMPONENT"->Map.of("Recipe","From crafting definition");case "TICKET"->Map.of("Route","From passage key","Departure",":00 / :20 / :40");case "CASH"->Map.of("Value","From bank withdrawal","State","Design preview");case "RIHLA"->Map.of("Recipient","From RIA key","Amount","From transfer record");case "DEED"->Map.of("Organisation","From registered deed","Holder","From current authority");case "QUEST"->Map.of("Objective","From mission key","Progress","From verified events");default->Map.of("Service","DuneRealms","Access","Current JARVIS keys");};try{panel.inventory.setItem(18+i,bridge.lorePreview(kind,materials[i],kind.equals("RIHLA")?"Rihla":kind.replace('_',' '),facts));}catch(Exception unavailable){p.sendMessage("The lore renderer is temporarily unavailable.");return;}}
  put(panel,45,"Back","Imperial Codex",Material.ARROW,()->console(p));close(panel,p);show(p,panel);
 }
 private void start(Player p,JsonObject data){
  var panel=organisationPanel(p,"Your organisations",false);put(panel,19,"Clan","Your clan and Home Block",Material.GREEN_BANNER,()->choose(p,data,"clans"));put(panel,22,"Company","Your companies and Home Blocks",Material.CYAN_BANNER,()->choose(p,data,"companies"));put(panel,25,"POL","Your current political offices",Material.PURPLE_BANNER,()->choose(p,data,"offices"));close(panel,p);show(p,panel);
 }
 private void choose(Player p,JsonObject data,String kind){
  var rows=data.getAsJsonArray(kind);if(rows.size()==1){organisation(p,data,kind,rows.get(0).getAsJsonObject());return;}
  var panel=organisationPanel(p,kind.equals("clans")?"Your clan":kind.equals("companies")?"Your companies":"Your political offices",!kind.equals("clans"));
  if(rows.isEmpty())put(panel,22,"No current organisation", "Create or join through the existing website flow",Material.WRITABLE_BOOK,()->website(p,kind));
  else for(int i=0;i<Math.min(rows.size(),36);i++){var row=rows.get(i).getAsJsonObject();put(panel,i,name(row),"Open organisation",Material.PAPER,()->organisation(p,data,kind,row));}
  put(panel,45,"Back","Your organisations",Material.ARROW,()->start(p,data));close(panel,p);show(p,panel);
 }
 private void organisation(Player p,JsonObject data,String kind,JsonObject row){
  if(!row.has("gameBranding")){
   UUID player=p.getUniqueId(),world=p.getWorld().getUID(),request=UUID.randomUUID();
   UUID id=UUID.fromString(row.get("id").getAsString());brandingRequests.put(player,request);
   String type=kind.equals("clans")?"clan":kind.equals("companies")?"company":"protected";
   Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{
    JsonObject branding;
    try{branding=bridge.organisationBranding(player,type,id);}
    catch(Exception unavailable){branding=new JsonObject();}
    JsonObject result=branding;
    if(plugin.isEnabled())Bukkit.getScheduler().runTask(plugin,()->{
     if(!brandingRequests.remove(player,request)||!p.isOnline()||!world.equals(p.getWorld().getUID()))return;
     row.add("gameBranding",result);
     organisation(p,data,kind,row);
    });
   });
   return;
  }
  boolean company=!kind.equals("clans"),manage=row.get("canManage").getAsBoolean();String title=name(row);var panel=panel(p,title,kind.equals("clans")?1:kind.equals("companies")?2:3);
  var identity=row.getAsJsonObject("gameBranding");
  String logo=identity.has("logoPng")&&!identity.get("logoPng").isJsonNull()?identity.get("logoPng").getAsString():"";
  var advisor=identity.has("mentat")&&identity.get("mentat").isJsonObject()?identity.getAsJsonObject("mentat"):null;
  String advisorName=advisor==null?"":advisor.get("name").getAsString();
  panel.branding=new MenuDocument.Branding(logo,advisorName,advisor==null?-1:advisor.get("portrait").getAsInt());
  int count=row.has("members")?row.getAsJsonArray("members").size():1;String role=manage?"Leader / manager":"Member";
  JsonObject home=row.has("homeBlock")&&!row.get("homeBlock").isJsonNull()?row.getAsJsonObject("homeBlock"):null;
  String homeText=home==null?"Not set":home.get("worldName").getAsString();
  put(panel,31,"Manage claims",row.has("usedChunks")?row.get("usedChunks").getAsInt()+" / "+(row.has("claimCapacity")&&!row.get("claimCapacity").isJsonNull()?row.get("claimCapacity").getAsInt():"?")+" chunks · Expand your estate":"View estate and unlocked claim capacity",Material.MAP,()->claims(p,data,kind,row));
  var claimIcon=new ItemStack(Material.MAP);var claimMeta=claimIcon.getItemMeta();claimMeta.displayName(Component.text("Manage claims",NamedTextColor.GOLD));claimMeta.lore(List.of(Component.text("North · East · South · West · All",NamedTextColor.GRAY)));claimIcon.setItemMeta(claimMeta);panel.inventory.setItem(31,claimIcon);
  put(panel,4,title,"Role: "+role+"\nMembers: "+count+"\nHome Block: "+homeText+"",company?Material.CYAN_BANNER:Material.GREEN_BANNER,()->organisation(p,data,kind,row));
  put(panel,19,"Set Home Block",manage?"Register your current planet position\nExisting deed and claim revision are rechecked":"Current organisation management required",manage?Material.GOLD_BLOCK:Material.GRAY_DYE,()->{if(manage)perform(p,kind,row,"set-home",null);else{p.sendMessage("Current organisation management is required.");organisation(p,data,kind,row);}});
  put(panel,22,"Travel Home",home==null?"Unavailable · no registered game Home Block":"Registered game Home Block\nBoarding :00–:05, :20–:25, :40–:45\nOrganisation passage · no fare charged",home==null?Material.GRAY_DYE:Material.ENDER_PEARL,()->{if(home!=null)perform(p,kind,row,"travel-home",null);else organisation(p,data,kind,row);});
  put(panel,25,"Members","View current key-linked roster",Material.PLAYER_HEAD,()->members(p,data,kind,row));
  put(panel,32,"Decisions","Your current J.A.R.V.I.S. decisions",Material.ENCHANTED_BOOK,()->decisions.accept(p));
  put(panel,37,"MOTD","Read your organisation message",Material.WRITABLE_BOOK,()->motd(p,data,kind,row));
  put(panel,40,"Your Mentat","Your existing personal briefing",Material.BOOK,()->mentat.accept(p));
  put(panel,49,"War report","Home Blocks conquered · Campaign progress\nWar control remains on the website",Material.IRON_SWORD,()->warStatus(p,()->organisation(p,data,kind,row)));
  boolean war=row.has("wars")&&!row.getAsJsonArray("wars").isEmpty();put(panel,43,"War Transport",war?"Deploy for an active war\nShared Imperial boarding windows":"Unavailable · no active clan war",war?Material.CROSSBOW:Material.GRAY_DYE,()->{if(war)wars(p,data,kind,row);else organisation(p,data,kind,row);});
  put(panel,45,"Back","Your organisations",Material.ARROW,()->start(p,data));close(panel,p);show(p,panel);
 }
 private void deploymentCommand(Player player,String kind,JsonObject row,String key){
  var wars=row.getAsJsonArray("wars");
  if(wars==null||wars.isEmpty()){player.sendMessage("No active deployments for this organisation.");return;}
  for(var value:wars){
   var war=value.getAsJsonObject();
   String id=war.get("keyId").getAsString();
   if(key==null)player.sendMessage(war.get("targetName").getAsString()+" · "+id);
   else if(id.equalsIgnoreCase(key)){perform(player,kind,row,"war-transport",id,false);return;}
  }
  if(key!=null)player.sendMessage("Choose a current key from your organisation's deployments.");
 }
 private void warReportText(Player player){
  UUID owner=player.getUniqueId(),world=player.getWorld().getUID();
  Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{
   JsonObject report;
   try{report=bridge.warReport(owner);}catch(Exception unavailable){report=null;}
   JsonObject result=report;
   if(!plugin.isEnabled())return;
   Bukkit.getScheduler().runTask(plugin,()->{
    if(!player.isOnline()||!world.equals(player.getWorld().getUID()))return;
    if(result==null){player.sendMessage("War reports are temporarily unavailable.");return;}
    var campaigns=result.getAsJsonArray("campaigns");
    if(campaigns==null||campaigns.isEmpty()){player.sendMessage("No active deployment.");return;}
    for(var value:campaigns)for(var teamValue:value.getAsJsonObject().getAsJsonArray("teams")){
     var team=teamValue.getAsJsonObject();
     player.sendMessage(team.get("name").getAsString()+" · "+team.get("homeBlocks").getAsInt()+" / "+
      team.get("totalHomeBlocks").getAsInt()+" Home Blocks · "+team.get("progressPercent").getAsInt()+"% control · "+
      team.get("players").getAsInt()+" / "+team.get("capacity").getAsInt()+" roster");
    }
   });
  });
 }
 private void warStatus(Player p,Runnable back){
  var screen=panel(p,"War report",false);screen.nativeStyle=DecisionsViewTransport.Style.ORGANISATION;screen.nativeSetting="development.fullscreen-organisation-viewers";JsonObject result;
  try{result=bridge.warReport(p.getUniqueId());}catch(Exception unavailable){p.sendMessage("War reports are temporarily unavailable.");return;}
  var campaigns=result.getAsJsonArray("campaigns");
  if(campaigns==null||campaigns.isEmpty())put(screen,22,"No active deployment","No current roster lease.\nArrange wars through your Clan or POL control panel.",Material.MAP,()->warStatus(p,back));
  else{int slot=9;for(var value:campaigns){var campaign=value.getAsJsonObject();for(var teamValue:campaign.getAsJsonArray("teams")){var team=teamValue.getAsJsonObject();if(slot>43)break;put(screen,slot++,team.get("name").getAsString(),team.get("homeBlocks").getAsInt()+" / "+team.get("totalHomeBlocks").getAsInt()+" Home Blocks\nCampaign control: "+team.get("progressPercent").getAsInt()+"%\nRoster: "+team.get("players").getAsInt()+" / "+team.get("capacity").getAsInt(),Material.FILLED_MAP,()->warStatus(p,back));}}}
  put(screen,45,"Back","Your organisation",Material.ARROW,back);put(screen,49,"Refresh","Read the latest verified campaign report",Material.COMPASS,()->warStatus(p,back));close(screen,p);show(p,screen);
 }
 void warObjective(Player p,JsonObject target,Runnable capture){
  var screen=organisationPanel(p,"Home Block deed",false);boolean allowed=target.get("canCapture").getAsBoolean();
  put(screen,4,target.get("name").getAsString(),"Held by: "+target.get("owner").getAsString()+"\nRegistered campaign province",Material.FILLED_MAP,()->warObjective(p,target,capture));
  put(screen,22,allowed?"Capture deed":"Deed secured",allowed?"Take control of this Home Block for your war side.\nYour current roster, position and claim are verified again.":"Only an opposing declared war roster can contest this deed.",allowed?Material.WRITABLE_BOOK:Material.GRAY_DYE,()->{if(allowed)capture.run();else p.closeInventory();});
  put(screen,49,"War report","Verified Home Block totals and campaign control",Material.IRON_SWORD,()->warStatus(p,p::closeInventory));close(screen,p);show(p,screen);
 }
 private void claims(Player p,JsonObject data,String kind,JsonObject row){
  var screen=organisationPanel(p,"Estate claims · "+name(row),!kind.equals("clans"));int used=row.has("usedChunks")?row.get("usedChunks").getAsInt():1,capacity=row.has("claimCapacity")&&!row.get("claimCapacity").isJsonNull()?row.get("claimCapacity").getAsInt():0;
  put(screen,4,"Estate capacity",used+" / "+(capacity>0?capacity:"Unavailable")+" chunks\nUses your existing paid claim entitlement\nNo native player claim permissions are granted",Material.MAP,()->claims(p,data,kind,row));
  screen.nativeReadOnly.add(4);
  int width=1,height=1;if(row.has("claimedChunks")&&row.getAsJsonArray("claimedChunks").size()>0){int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minZ=Integer.MAX_VALUE,maxZ=Integer.MIN_VALUE;for(var v:row.getAsJsonArray("claimedChunks")){var c=v.getAsJsonObject();int x=c.get("x").getAsInt(),z=c.get("z").getAsInt();minX=Math.min(minX,x);maxX=Math.max(maxX,x);minZ=Math.min(minZ,z);maxZ=Math.max(maxZ,z);}width=maxX-minX+1;height=maxZ-minZ+1;}
  String[] directions={"north","east","south","west","all"};int[] slots={13,23,31,21,22};int[] additions={width,height,width,height,2*width+2*height+4};
  boolean manage=row.get("canManage").getAsBoolean(),home=row.has("homeBlock")&&!row.get("homeBlock").isJsonNull();
  for(int i=0;i<directions.length;i++){String direction=directions[i];int addition=additions[i],next=used+addition;boolean allowed=manage&&home&&capacity>0&&next<=capacity;
   if(!allowed)screen.nativeReadOnly.add(slots[i]);
   put(screen,slots[i],"Expand "+direction,allowed?"Add "+addition+" adjacent chunks\nResult: "+next+" / "+capacity+"\nUses unlocked capacity":!manage?"Current organisation management required":!home?"Set your Home Block first":capacity==0?"Claim entitlement unavailable":"Needs "+next+" chunks; unlocked limit "+capacity,allowed?Material.LIME_DYE:Material.GRAY_DYE,()->{if(allowed)perform(p,kind,row,"expand-claim",direction);});
  }
  put(screen,45,"Back","Organisation",Material.ARROW,()->organisation(p,data,kind,row));show(p,screen);
 }
 private void wars(Player p,JsonObject data,String kind,JsonObject row){var panel=organisationPanel(p,"War deployments",false);int slot=9;for(var value:row.getAsJsonArray("wars")){var war=value.getAsJsonObject();if(slot>=45)break;put(panel,slot++,war.get("targetName").getAsString(),"Active war · deploy during boarding",Material.CROSSBOW,()->perform(p,kind,row,"war-transport",war.get("keyId").getAsString()));}put(panel,45,"Back","Organisation",Material.ARROW,()->organisation(p,data,kind,row));close(panel,p);show(p,panel);}
 private void perform(Player p,String kind,JsonObject row,String action,String war){perform(p,kind,row,action,war,true);}
 private void perform(Player p,String kind,JsonObject row,String action,String war,boolean reopen){
  if(!busy.add(p.getUniqueId()))return;var input=new JsonObject();input.addProperty("action",action);input.addProperty("kind",kind.equals("clans")?"clan":kind.equals("companies")?"company":"protected");input.addProperty("id",row.get("id").getAsString());input.add("authorityVersion",row.get("authorityVersion"));input.addProperty("requestId",UUID.randomUUID().toString());
  if(Set.of("set-home","expand-claim").contains(action)){input.addProperty("confirmed",true);input.addProperty("expectedRevision",row.get("claimRevision").getAsInt());}if(war!=null)input.addProperty(action.equals("expand-claim")?"direction":"warKeyId",war);
  p.closeInventory();p.sendMessage("Jarvis executing matrix");
  try{bridge.action(p,input).whenComplete((result,error)->{if(!plugin.isEnabled())return;Bukkit.getScheduler().runTask(plugin,()->{busy.remove(p.getUniqueId());if(!p.isOnline())return;if(error!=null){Throwable failure=error;while(failure.getCause()!=null)failure=failure.getCause();p.sendMessage(failure instanceof java.io.IOException?failure.getMessage():"Your organisation action could not be confirmed. Reopen the menu.");return;}if(result.has("message"))p.sendMessage(result.get("message").getAsString());if(reopen&&Set.of("set-home","expand-claim").contains(action))open(p,kind);});});}catch(Exception error){busy.remove(p.getUniqueId());p.sendMessage("The organisation connector is temporarily unavailable.");}
 }
 private void members(Player p,JsonObject data,String kind,JsonObject row){var panel=organisationPanel(p,"Members · "+name(row),!kind.equals("clans"));if(row.has("members")){int slot=0;for(var value:row.getAsJsonArray("members")){if(slot>=45)break;var person=value.getAsJsonObject();panel.nativeReadOnly.add(slot);put(panel,slot++,person.get("name").getAsString(),person.get("role").getAsString(),Material.PLAYER_HEAD,()->members(p,data,kind,row));}}put(panel,45,"Back","Organisation",Material.ARROW,()->organisation(p,data,kind,row));close(panel,p);show(p,panel);}
 private void motd(Player p,JsonObject data,String kind,JsonObject row){String message=row.has("motd")?row.get("motd").getAsString():"";var panel=organisationPanel(p,"MOTD · "+name(row),!kind.equals("clans"));put(panel,22,name(row),message.isBlank()?"No message has been published.":message,Material.WRITABLE_BOOK,()->motd(p,data,kind,row));panel.nativeReadOnly.add(22);put(panel,45,"Back","Organisation",Material.ARROW,()->organisation(p,data,kind,row));close(panel,p);show(p,panel);}
 private void website(Player p,String kind){p.closeInventory();String url=kind.equals("clans")?"https://clans.dunerealms.com/#clan/clan-overview":kind.equals("companies")?"https://clans.dunerealms.com/#company/company-overview":"https://clans.dunerealms.com/#politics/politics-overview";p.sendMessage(Component.text("Open organisation website →",NamedTextColor.GOLD).clickEvent(ClickEvent.openUrl(url)));}
 private static String name(JsonObject row){return row.get("name").getAsString();}
 private Panel organisationPanel(Player player,String title,boolean company){
  var screen=panel(player,title,company);
  screen.nativeSetting="development.fullscreen-organisation-viewers";
  screen.nativeStyle=DecisionsViewTransport.Style.ORGANISATION;
  return screen;
 }
 private Panel panel(Player p,String title,boolean company){var panel=new Panel(p);panel.title=title;panel.inventory=Bukkit.createInventory(panel,54,Component.text(title,company?NamedTextColor.AQUA:NamedTextColor.GOLD));for(int slot=0;slot<54;slot++)if(slot<9||slot>=45||slot%9==0||slot%9==8){var trim=new ItemStack(company?Material.CYAN_STAINED_GLASS_PANE:Material.GREEN_STAINED_GLASS_PANE);var meta=trim.getItemMeta();meta.displayName(Component.empty());trim.setItemMeta(meta);panel.inventory.setItem(slot,trim);}return panel;}
 private Panel panel(Player p,String title,int screen){if(!artwork.test(p)||BedrockForms.isBedrock(p))return panel(p,title,screen==2);var panel=new Panel(p);panel.title=title;panel.artwork=true;panel.inventory=Bukkit.createInventory(panel,54,Component.text(GuiArtwork.background(0xE340+screen),NamedTextColor.WHITE).font(net.kyori.adventure.key.Key.key("dunerealms:house_selector")));return panel;}
 private void put(Panel panel,int slot,String title,String description,Material material,Runnable action){var item=new ItemStack(panel.artwork?Material.PAPER:material);var meta=item.getItemMeta();meta.displayName(Component.text(title,NamedTextColor.GOLD));meta.lore(Arrays.stream(description.split("\n")).map(line->Component.text(line,NamedTextColor.GRAY)).toList());if(panel.artwork)meta.setItemModel(new NamespacedKey("dunerealms","drgui_transparent"));item.setItemMeta(meta);panel.inventory.setItem(slot,item);panel.actions.put(slot,action);if(panel.artwork&&Set.of(19,22,25,37,40,43).contains(slot))for(int alias:new int[]{slot-1,slot+1}){panel.inventory.setItem(alias,item.clone());panel.actions.put(alias,action);}panel.choices.put(slot,new BedrockForms.Choice(title,description,action));}
 private void close(Panel panel,Player p){put(panel,53,"Close","Return to the game",Material.BARRIER,p::closeInventory);}
 private void show(Player p,Panel panel){
  brandingRequests.remove(p.getUniqueId());
  if(BedrockForms.isBedrock(p)){
   BedrockForms.show(plugin,p,panel.title,panel.branding==null||panel.branding.mentat().isEmpty()?"Current organisation keys":"Mentat · "+panel.branding.mentat(),List.copyOf(panel.choices.values()));
   return;
  }
  var style=panel.nativeStyle;
  String setting=panel.nativeSetting;
  if(style==null&&panel.branding!=null){
   style=DecisionsViewTransport.Style.ORGANISATION;
   setting="development.fullscreen-organisation-viewers";
  }
  if(style!=null){
   var actions=new HashMap<>(panel.actions);
   panel.nativeReadOnly.forEach(actions::remove);
   if(NativeMenus.show(plugin,p,setting,panel.title,"",panel.inventory,actions,panel.gate,style,panel.branding))return;
  }
  if(MCGUIMenus.show(p,panel.title,"Current organisation keys",panel.inventory,panel.actions,panel.gate,panel.branding))return;
  p.openInventory(panel.inventory);
  Bukkit.getScheduler().runTaskLater(plugin,panel.gate::expire,2400L);
 }
 @EventHandler public void click(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Panel panel))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||!panel.owner.equals(p.getUniqueId())||e.getClickedInventory()!=panel.inventory||e.getClick()!=ClickType.LEFT)return;var action=panel.actions.get(e.getRawSlot());if(action!=null&&panel.gate.claim(p.getUniqueId()))Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline()&&p.getOpenInventory().getTopInventory()==panel.inventory)action.run();});}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Panel)e.setCancelled(true);}
 @EventHandler public void closed(InventoryCloseEvent e){if(e.getInventory().getHolder() instanceof Panel panel)panel.gate.expire();}
}
