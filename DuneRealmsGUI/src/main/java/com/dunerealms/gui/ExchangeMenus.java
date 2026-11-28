package com.dunerealms.gui;
import com.google.gson.*;
import java.util.*;
import java.util.function.*;
import java.math.BigDecimal;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Presentation only. Bank payments stay central; physical items use Core's checkpoint. */
final class ExchangeMenus implements Listener,AutoCloseable {
 private final JavaPlugin plugin;private final HouseBridge bridge;private final Consumer<Player> back;private final Predicate<Player> artwork;
 private final Map<UUID,UUID> pending=new HashMap<>();private final Set<UUID> delivering=new HashSet<>();
 private final Map<UUID,Purchase> retries=new HashMap<>();
 private record Draft(ItemStack item,int slot,int amount,long price){Draft quantity(int n){return new Draft(item,slot,n,price);}Draft price(long n){return new Draft(item,slot,amount,n);}}
 private record Purchase(JsonObject row,int amount,UUID request){Purchase quantity(int n){return new Purchase(row,n,UUID.randomUUID());}}
 private static final class Panel implements DuneMenuInventory {
  final UUID owner,world;final GuiSession gate;final Map<Integer,Runnable> actions=new HashMap<>();final List<BedrockForms.Choice> choices=new ArrayList<>();final Inventory inventory;final String title;final boolean artwork;String description="Central bank · J.A.R.V.I.S. Exchange";
  Panel(Player p,String title,boolean artwork,int screen){owner=p.getUniqueId();world=p.getWorld().getUID();gate=new GuiSession(owner);this.title=title;this.artwork=artwork;inventory=Bukkit.createInventory(this,54,artwork?Component.text(ExchangeArtwork.background(screen),NamedTextColor.WHITE).font(net.kyori.adventure.key.Key.key("dunerealms:exchange")):Component.text(title,NamedTextColor.GOLD));}
  public Inventory getInventory(){return inventory;}
 }
 private final java.util.concurrent.ConcurrentMap<UUID,org.bukkit.conversations.Conversation> priceInputs=new java.util.concurrent.ConcurrentHashMap<>();
 ExchangeMenus(JavaPlugin plugin,HouseBridge bridge,Consumer<Player> back,Predicate<Player> artwork){this.plugin=plugin;this.bridge=bridge;this.back=back;this.artwork=artwork;Bukkit.getPluginManager().registerEvents(this,plugin);Bukkit.getScheduler().runTaskTimer(plugin,()->{for(Player p:Bukkit.getOnlinePlayers())deliver(p,false);},80L,1200L);}
 void command(Player player,String[] args){
  if(args.length==0)open(player);
  else if(args.length==1&&args[0].equalsIgnoreCase("collect"))deliver(player,true);
  else if(args.length<=2&&Set.of("list","mine","kits").contains(args[0])){
   int page;
   try{page=args.length==1?1:Integer.parseInt(args[1]);}
   catch(NumberFormatException invalid){page=0;}
   if(page<1){player.sendMessage("Enter a positive page number.");return;}
   browseText(player,args[0],page-1);
  }else if(args.length==2&&args[0].equals("withdraw")){
   long listing;
   try{listing=Long.parseLong(args[1]);}catch(NumberFormatException invalid){listing=0;}
   if(listing<1){player.sendMessage("Use /exchange withdraw <listing-id>.");return;}
   withdrawListing(player,listing,false);
  }else if(args.length==3&&args[0].equalsIgnoreCase("sell")){
   try{
    int amount=Integer.parseInt(args[1]);long unitPrice=price(args[2]);
    var inventory=player.getInventory();var held=inventory.getItemInMainHand();
    if(held.isEmpty()||amount<1||amount>64||amount>held.getAmount())throw new IllegalArgumentException();
    publish(player,new Draft(held.clone(),inventory.getHeldItemSlot(),amount,unitPrice),false);
   }catch(IllegalArgumentException invalid){player.sendMessage("Hold the item and use /exchange sell <quantity> <price-per-item>.");}
  }else if((args.length==4||args.length==5)&&args[0].equalsIgnoreCase("buy")){
   try{
    long id=Long.parseLong(args[1]);int quantity=Integer.parseInt(args[2]);long unitPrice=price(args[3]);
    int page=args.length==5?Integer.parseInt(args[4]):1;
    if(id<1||quantity<1||quantity>64||page<1||page>10000)throw new IllegalArgumentException();
    buyFromPage(player,Long.toString(id),quantity,unitPrice,page-1,false);
   }catch(IllegalArgumentException invalid){player.sendMessage("Use /exchange buy <listing-id> <quantity> <price-per-item> [page].");}
  }else if((args.length==3||args.length==4)&&args[0].equalsIgnoreCase("buykit")){
   try{
    String id=UUID.fromString(args[1]).toString();long unitPrice=price(args[2]);
    int page=args.length==4?Integer.parseInt(args[3]):1;
    if(page<1||page>100)throw new IllegalArgumentException();
    buyFromPage(player,id,1,unitPrice,page-1,true);
   }catch(IllegalArgumentException invalid){player.sendMessage("Use /exchange buykit <kit-id> <price> [page].");}
  }else if(args.length==2&&args[0].equalsIgnoreCase("retry")&&args[1].equalsIgnoreCase("buy")){
   var retry=retries.get(player.getUniqueId());
   if(retry==null)player.sendMessage("No purchase is waiting for a retry.");
   else if(retry.row.has("kitsetId"))submitKitPurchase(player,retry,false);
   else submitPurchase(player,retry,false);
  }else player.sendMessage("Use /exchange collect, list, mine, kits, buy, buykit, sell, withdraw, or retry buy.");
 }
 private void buyFromPage(Player player,String id,int quantity,long expectedPrice,int page,boolean kit){
  if(retries.containsKey(player.getUniqueId())){player.sendMessage("Use /exchange retry buy before starting another purchase.");return;}
  var query=action(kit?"read_kits":"read");
  query.addProperty("page",page);
  if(!kit)query.addProperty("mine",false);
  request(player,query,data->{
   for(var listing:data.getAsJsonArray("listings")){
    var row=listing.getAsJsonObject();
    if(!id.equals(row.get(kit?"kitsetId":"id").getAsString()))continue;
    if(row.get("priceMinor").getAsLong()!=expectedPrice){player.sendMessage("The price changed. Check the current listing before buying.");return;}
    if(kit){
     if(!row.get("purchaseAvailable").getAsBoolean()){player.sendMessage("This kit is currently unavailable.");return;}
     submitKitPurchase(player,new Purchase(row,1,UUID.randomUUID()),false);
    }else{
     if(row.get("quantity").getAsInt()<quantity){player.sendMessage("The listing has fewer items available.");return;}
     try{bridge.exchangeIcon(row);}catch(Exception unsupported){player.sendMessage("This item cannot be delivered by your current version.");return;}
     submitPurchase(player,new Purchase(row,quantity,UUID.randomUUID()),false);
    }
    return;
   }
   player.sendMessage("That listing is unavailable on page "+(page+1)+".");
  });
 }
 private void browseText(Player player,String section,int page){
  boolean kits=section.equals("kits");
  var query=action(kits?"read_kits":"read");
  query.addProperty("page",page);
  if(!kits)query.addProperty("mine",section.equals("mine"));
  request(player,query,data->{
   var listings=data.getAsJsonArray("listings");
   if(listings.isEmpty()){player.sendMessage("No Exchange listings on this page.");return;}
   for(var value:listings){
    var row=value.getAsJsonObject();
    String id=row.get(kits?"kitsetId":"id").getAsString();
    String quantity=row.get(kits?"items":"quantity").getAsString();
    player.sendMessage("#"+id+" · "+row.get("title").getAsString()+" · "+money(row.get("priceMinor").getAsLong())+
      (kits?" per kit · "+quantity+" items":" each · "+quantity+" available"));
   }
   if(data.get("hasNext").getAsBoolean())player.sendMessage("Next page: /exchange "+section+" "+(page+2));
  });
 }
 void open(Player p){deliver(p,false);var retry=retries.get(p.getUniqueId());if(retry!=null){if(retry.row.has("title"))purchase(p,retry);else p.sendMessage("Use /exchange retry buy to resolve your pending purchase.");return;}list(p,false,0);}
 void openKits(Player p){deliver(p,false);kits(p,0);}
 private static String money(long value){return BigDecimal.valueOf(value,2).toPlainString()+" DM";}
 static long price(String text){return ExchangePrice.parse(text);}
 private static ItemStack icon(Material material,String title,String... lore){var item=new ItemStack(material);var meta=item.getItemMeta();meta.displayName(Component.text(title,NamedTextColor.GOLD));meta.lore(Arrays.stream(lore).map(s->Component.text(s,NamedTextColor.GRAY)).toList());item.setItemMeta(meta);return item;}
 private Panel panel(Player p,String title){int screen=title.endsWith("Your listings")?1:title.endsWith("Add item")?2:title.endsWith("Purchase details")?3:title.endsWith("Withdraw listing")?4:0;var s=new Panel(p,title,artwork.test(p)&&!BedrockForms.isBedrock(p),screen);if(!s.artwork){var pane=icon(Material.GREEN_STAINED_GLASS_PANE," ");for(int i=0;i<54;i++)s.inventory.setItem(i,pane);}return s;}
 private void button(Panel s,int slot,Material material,String title,String description,Runnable action){s.inventory.setItem(slot,icon(material,title,description));s.actions.put(slot,action);s.choices.add(new BedrockForms.Choice(title,description,action));}
 private void show(Player p,Panel s){
  if(BedrockForms.isBedrock(p)){s.gate.expire();BedrockForms.show(plugin,p,s.title,s.description,s.choices);return;}
  var style=switch(s.title){
   case "Exchange · Buy","Exchange · Your listings","Exchange · Kits" -> DecisionsViewTransport.Style.EXCHANGE;
   case "Exchange · Purchase details","Exchange · Add item","Exchange · Price","Exchange · Withdraw listing" ->
       DecisionsViewTransport.Style.EXCHANGE_CHECKOUT;
   default -> null;
  };
  if(style!=null&&NativeMenus.show(plugin,p,"development.fullscreen-exchange-viewers",s.title,s.description,s.inventory,s.actions,s.gate,style,null))return;
  if(MCGUIMenus.show(p,s.title,s.description,s.inventory,s.actions,s.gate))return;
  p.openInventory(s.inventory);
  Bukkit.getScheduler().runTaskLater(plugin,s.gate::expire,2400L);
 }
 private void request(Player p,JsonObject input,Consumer<JsonObject> success,Consumer<String> failure){
  UUID id=p.getUniqueId(),world=p.getWorld().getUID();if(pending.containsKey(id)){p.sendMessage("J.A.R.V.I.S. is processing your Exchange action.");return;}UUID token=UUID.randomUUID();pending.put(id,token);p.closeInventory();
  Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{JsonObject result=null;String error=null;try{result=bridge.exchange(id,input);}catch(Exception e){error=e.getMessage();}var response=result;String message=error;if(!plugin.isEnabled())return;Bukkit.getScheduler().runTask(plugin,()->{if(!token.equals(pending.get(id)))return;pending.remove(id);if(!p.isOnline()||!world.equals(p.getWorld().getUID()))return;if(response==null){failure.accept(message==null?"The Exchange is temporarily unavailable.":message);return;}if(response.has("rejectedStatus")){if(Set.of("buy","buy_kit").contains(input.get("action").getAsString()))retries.remove(id);failure.accept(response.has("message")?response.get("message").getAsString():"The Exchange rejected this action.");return;}success.accept(response);});});
 }
 private void request(Player p,JsonObject input,Consumer<JsonObject> done){request(p,input,done,p::sendMessage);}
 private JsonObject action(String action){var q=new JsonObject();q.addProperty("action",action);return q;}
 private void list(Player p,boolean mine,int page){var q=action("read");q.addProperty("mine",mine);q.addProperty("page",page);request(p,q,data->{var s=panel(p,mine?"Exchange · Your listings":"Exchange · Buy");button(s,1,Material.EMERALD,"Buy","Browse all available items",()->list(p,false,0));button(s,4,Material.NETHERITE_CHESTPLATE,"Kits","Published organisation stillsuit kits",()->kits(p,0));button(s,7,Material.CHEST,"Sell","Your listings and add held item",()->list(p,true,0));int index=0;for(var value:data.getAsJsonArray("listings")){var row=value.getAsJsonObject();int slot=10+(index/6)*9+index%6;index++;try{var item=bridge.exchangeIcon(row);var meta=item.getItemMeta();List<Component> lore=new ArrayList<>(meta.hasLore()?meta.lore():List.of());lore.add(Component.text(" "));lore.add(Component.text("Seller: "+row.get("seller").getAsString(),NamedTextColor.GRAY));lore.add(Component.text(row.get("quantity").getAsInt()+" available · "+money(row.get("priceMinor").getAsLong())+" each",NamedTextColor.GOLD));meta.lore(lore);item.setItemMeta(meta);s.inventory.setItem(slot,item);Runnable pick=()->{if(row.get("sellerUuid").getAsString().equals(p.getUniqueId().toString()))withdraw(p,row);else purchase(p,new Purchase(row,1,UUID.randomUUID()));};s.actions.put(slot,pick);s.choices.add(new BedrockForms.Choice(row.get("title").getAsString(),money(row.get("priceMinor").getAsLong())+" · "+row.get("quantity").getAsInt()+" available",pick));}catch(Exception unsupported){s.inventory.setItem(slot,icon(Material.BARRIER,"Unsupported item","This version cannot display the stored item."));}}
   if(index==0)s.inventory.setItem(22,icon(Material.PAPER,"No listings",mine?"Hold an item and choose Add held item.":"Check again after players publish goods."));
   if(page>0)button(s,45,Material.ARROW,"Previous","Page "+page,()->list(p,mine,page-1));if(data.get("hasNext").getAsBoolean())button(s,53,Material.ARROW,"Next","More listings",()->list(p,mine,page+1));button(s,48,Material.BOOK,"Imperial Codex","Return to your services",()->back.accept(p));button(s,49,Material.HOPPER,"Add held item","List an item from your main hand",()->draft(p));button(s,50,Material.CHEST_MINECART,"Collect purchases","Deliver paid items waiting for inventory space",()->{deliver(p,true);list(p,mine,page);});show(p,s);
  });}
 private void draft(Player p){var item=p.getInventory().getItemInMainHand();if(item.isEmpty()){p.sendMessage("Hold the item you want to sell first.");return;}sell(p,new Draft(item.clone(),p.getInventory().getHeldItemSlot(),Math.min(64,item.getAmount()),100));}
 private void sell(Player p,Draft draft){var s=panel(p,"Exchange · Add item");s.description=draft.item.getType().name()+" · "+draft.amount+" items\n"+money(draft.price)+" per item\nTotal: "+money(draft.price*draft.amount);s.inventory.setItem(13,draft.item.clone());quantityPresets(s,Math.min(64,draft.item.getAmount()),amount->sell(p,draft.quantity(amount)));button(s,30,Material.RED_DYE,"− Quantity","Sell "+draft.amount+" items",()->sell(p,draft.quantity(Math.max(1,draft.amount-1))));button(s,31,Material.PAPER,"Quantity: "+draft.amount,"Maximum "+Math.min(64,draft.item.getAmount()),()->sell(p,draft));button(s,32,Material.LIME_DYE,"+ Quantity","Add one item",()->sell(p,draft.quantity(Math.min(Math.min(64,draft.item.getAmount()),draft.amount+1))));button(s,40,Material.GOLD_INGOT,"Price: "+money(draft.price),"Price per item · total "+money(draft.price*draft.amount),()->editPrice(p,draft));button(s,45,Material.ARROW,"Back","Return to your listings",()->list(p,true,0));button(s,49,Material.EMERALD,"Publish listing","Move "+draft.amount+" items into the Exchange",()->publish(p,draft,true));show(p,s);}
 private void editPrice(Player p,Draft draft){
  var s=panel(p,"Exchange · Price");s.description=money(draft.price)+" per item · "+draft.amount+" items\nTotal: "+money(draft.price*draft.amount);s.inventory.setItem(13,icon(Material.GOLD_INGOT,"Price: "+money(draft.price),"Per item · total "+money(draft.price*draft.amount)));
  long[] steps={1,100,1000,10000};for(int i=0;i<steps.length;i++){long step=steps[i];button(s,27+i,Material.RED_DYE,"− "+money(step),"Decrease the price per item",()->editPrice(p,draft.price(Math.max(1,draft.price-step))));button(s,32+i,Material.LIME_DYE,"+ "+money(step),"Increase the price per item",()->editPrice(p,draft.price(Math.min(100000000,draft.price+step))));}
  button(s,45,Material.ARROW,"Back to listing","Review the current price before publishing",()->sell(p,draft));button(s,49,Material.EMERALD,"Use price: "+money(draft.price),"Review the listing before publishing",()->sell(p,draft));button(s,53,Material.NAME_TAG,"Type exact price","Optional private text entry",()->typePrice(p,draft));show(p,s);
 }
 private void quantityPresets(Panel s,int available,IntConsumer choose){for(int i=0;i<3;i++){int amount=new int[]{16,32,64}[i];button(s,21+i,Material.CHEST,String.valueOf(amount),"Set quantity · maximum "+available,()->choose.accept(Math.min(amount,available)));}}
 private void typePrice(Player p,Draft draft){
  if(BedrockForms.isBedrock(p)){BedrockForms.input(plugin,p,"Listing price","Dunemarks per item",BigDecimal.valueOf(draft.price,2).toPlainString(),text->{try{sell(p,draft.price(price(text.trim())));}catch(IllegalArgumentException e){p.sendMessage(e.getMessage());sell(p,draft);}});return;}
  if(p.isConversing()){p.sendMessage("Finish your current text entry first, or type cancel.");return;}
  UUID owner=p.getUniqueId(),world=p.getWorld().getUID();p.closeInventory();
  var prompt=new org.bukkit.conversations.ValidatingPrompt(){
   public String getPromptText(org.bukkit.conversations.ConversationContext context){return "Type the price per item in chat, for example 1.00 DM (enter 1.00). Type cancel to return. Your price is private.";}
   protected boolean isInputValid(org.bukkit.conversations.ConversationContext context,String input){try{price(input.trim());return true;}catch(IllegalArgumentException invalid){return false;}}
   protected String getFailedValidationText(org.bukkit.conversations.ConversationContext context,String input){return "Enter a price from 0.01 to 1000000.00, such as 1.00, or type cancel.";}
   protected org.bukkit.conversations.Prompt acceptValidatedInput(org.bukkit.conversations.ConversationContext context,String input){context.setSessionData("priceMinor",price(input.trim()));return org.bukkit.conversations.Prompt.END_OF_CONVERSATION;}
  };
  var conversation=new org.bukkit.conversations.ConversationFactory(plugin).withModality(true).withLocalEcho(false).withTimeout(120).withEscapeSequence("cancel").withFirstPrompt(prompt).addConversationAbandonedListener(event->{
   priceInputs.computeIfPresent(owner,(id,current)->current.getContext()==event.getContext()?null:current);
   Object value=event.getContext().getSessionData("priceMinor");if(!plugin.isEnabled())return;
   Bukkit.getScheduler().runTask(plugin,()->{if(!p.isOnline()||!world.equals(p.getWorld().getUID()))return;if(event.gracefulExit()&&value instanceof Long amount){sell(p,draft.price(amount));}else{p.sendMessage("Price entry cancelled. Your listing has not been published.");sell(p,draft);}});
  }).buildConversation(p);
  priceInputs.put(owner,conversation);conversation.begin();
 }
 private void purchase(Player p,Purchase purchase){if(purchase.row.has("kitsetId")){kitPurchase(p,purchase);return;}var row=purchase.row;var s=panel(p,"Exchange · Purchase details");s.description=row.get("title").getAsString()+"\nSeller: "+row.get("seller").getAsString()+"\nQuantity: "+purchase.amount+" · Total: "+money(row.get("priceMinor").getAsLong()*purchase.amount);try{s.inventory.setItem(13,bridge.exchangeIcon(row));}catch(Exception bad){p.sendMessage("This item cannot be delivered by your current version.");return;}quantityPresets(s,Math.min(64,row.get("quantity").getAsInt()),amount->purchase(p,retries.containsKey(p.getUniqueId())?purchase:purchase.quantity(amount)));button(s,30,Material.RED_DYE,"− Quantity","Buy "+purchase.amount,()->purchase(p,retries.containsKey(p.getUniqueId())?purchase:purchase.quantity(Math.max(1,purchase.amount-1))));button(s,31,Material.PAPER,"Quantity: "+purchase.amount,money(row.get("priceMinor").getAsLong())+" per item",()->purchase(p,purchase));button(s,32,Material.LIME_DYE,"+ Quantity","Maximum "+Math.min(64,row.get("quantity").getAsInt()),()->purchase(p,retries.containsKey(p.getUniqueId())?purchase:purchase.quantity(Math.min(Math.min(64,row.get("quantity").getAsInt()),purchase.amount+1))));button(s,45,Material.ARROW,"Back","Return to the Exchange",()->{if(retries.containsKey(p.getUniqueId())){p.sendMessage("Retry the previous purchase first.");purchase(p,purchase);}else list(p,false,0);});button(s,49,Material.EMERALD,(retries.containsKey(p.getUniqueId())?"Retry purchase · ":"Buy · ")+money(row.get("priceMinor").getAsLong()*purchase.amount),"Pay from your central personal bank account",()->submitPurchase(p,purchase,true));show(p,s);}
 private void publish(Player player,Draft draft,boolean reopen){
  UUID id=UUID.randomUUID();
  var query=action("prepare_sale");
  query.addProperty("requestId",id.toString());
  query.addProperty("amount",draft.amount);
  query.addProperty("priceMinor",draft.price);
  request(player,query,permit->{
   try{
    bridge.exchangePublish(player,permit,id,draft.item,draft.slot,draft.amount,draft.price);
    player.sendMessage("Listing published. Items are held by the Exchange until sold or withdrawn.");
    if(reopen)list(player,true,0);
   }catch(Exception failure){player.sendMessage(failure.getMessage()==null?"The listing could not be published.":failure.getMessage());}
  });
 }
 private void submitPurchase(Player player,Purchase purchase,boolean reopen){
  UUID playerId=player.getUniqueId();
  if(pending.containsKey(playerId)){player.sendMessage("J.A.R.V.I.S. is processing your Exchange action.");return;}
  Purchase previous=retries.get(playerId);
  if(previous!=null&&!previous.request.equals(purchase.request)){
   player.sendMessage("Resolve your pending Exchange purchase before starting another.");return;
  }
  retries.put(playerId,purchase);
  var query=action("buy");
  query.addProperty("requestId",purchase.request.toString());
  query.addProperty("listingId",purchase.row.get("id").getAsString());
  query.addProperty("amount",purchase.amount);
  query.add("priceMinor",purchase.row.get("priceMinor"));
  query.addProperty("confirmed",true);
  request(player,query,receipt->{
   retries.remove(playerId);
   player.sendMessage("Purchase paid: "+money(receipt.get("totalMinor").getAsLong())+". Your items are ready for delivery.");
   if(receipt.has("rebateMinor")&&receipt.get("rebateMinor").getAsLong()>0)player.sendMessage("Ordos trade incentive credited: "+money(receipt.get("rebateMinor").getAsLong())+".");
   deliver(player,true);
   if(reopen)list(player,false,0);
  },error->{
   player.sendMessage(error);
   if(retries.containsKey(playerId))player.sendMessage("Use /exchange retry buy to retry the same purchase reference.");
   if(reopen)purchase(player,purchase);
  });
 }
 private void kits(Player p,int page){var q=action("read_kits");q.addProperty("page",page);request(p,q,data->{var s=panel(p,"Exchange · Kits");button(s,1,Material.EMERALD,"Buy items","Browse loose goods",()->list(p,false,0));button(s,4,Material.NETHERITE_CHESTPLATE,"Kits","Published organisation designs",()->kits(p,0));button(s,7,Material.CHEST,"Sell","Your listings",()->list(p,true,0));int index=0;for(var value:data.getAsJsonArray("listings")){var row=value.getAsJsonObject();int slot=10+(index/6)*9+index%6;index++;String title=row.get("title").getAsString(),description=row.get("seller").getAsString()+" · "+row.get("items").getAsInt()+" items · "+money(row.get("priceMinor").getAsLong());if(row.get("purchaseAvailable").getAsBoolean())button(s,slot,Material.NETHERITE_CHESTPLATE,title,description,()->kitPurchase(p,new Purchase(row.deepCopy(),1,UUID.randomUUID())));else{s.inventory.setItem(slot,icon(Material.GRAY_DYE,title,description,"Organisation banking is unavailable"));s.description+="\n"+title+" · unavailable";}}if(page>0)button(s,45,Material.ARROW,"Previous","Previous kits",()->kits(p,page-1));button(s,49,Material.ARROW,"Back","Imperial Codex",()->back.accept(p));if(data.get("hasNext").getAsBoolean())button(s,53,Material.ARROW,"Next","More kits",()->kits(p,page+1));show(p,s);});}
 private void kitPurchase(Player p,Purchase purchase){var row=purchase.row;var s=panel(p,"Exchange · Purchase details");s.description=row.get("title").getAsString()+"\nOrganisation: "+row.get("seller").getAsString()+"\n"+row.get("items").getAsInt()+" items · "+money(row.get("priceMinor").getAsLong());s.inventory.setItem(13,icon(Material.NETHERITE_CHESTPLATE,row.get("title").getAsString(),row.get("seller").getAsString(),row.get("items").getAsInt()+" items"));button(s,45,Material.ARROW,"Back","Kit catalogue",()->{if(retries.containsKey(p.getUniqueId())){p.sendMessage("Resolve the previous purchase with the same reference first.");kitPurchase(p,purchase);}else kits(p,0);});button(s,49,Material.EMERALD,(retries.containsKey(p.getUniqueId())?"Retry kit · ":"Buy kit · ")+money(row.get("priceMinor").getAsLong()),"Pay personally; proceeds go to the organisation",()->submitKitPurchase(p,purchase,true));show(p,s);}
 private void submitKitPurchase(Player player,Purchase purchase,boolean reopen){
  UUID playerId=player.getUniqueId();
  var previous=retries.get(playerId);
  if(pending.containsKey(playerId)||previous!=null&&!previous.request.equals(purchase.request)){
   player.sendMessage("Resolve your pending Exchange purchase first.");return;
  }
  retries.put(playerId,purchase);
  var query=action("buy_kit");
  query.addProperty("requestId",purchase.request.toString());
  for(String key:List.of("kitsetId","listingVersion","priceMinor"))query.add(key,purchase.row.get(key));
  query.addProperty("confirmed",true);
  request(player,query,receipt->{
   retries.remove(playerId);
   player.sendMessage("Kit purchased: "+money(receipt.get("totalMinor").getAsLong())+". Make room for the complete kit.");
   try{bridge.refreshKits(player);}catch(Exception unavailable){player.sendMessage("Your kit remains owed until the next inventory sync.");}
   if(reopen)kits(player,0);
  },error->{
   player.sendMessage(error);
   if(retries.containsKey(playerId))player.sendMessage("Use /exchange retry buy to retry the same purchase reference.");
   if(reopen)kitPurchase(player,purchase);
  });
 }
 private void withdraw(Player p,JsonObject row){var s=panel(p,"Exchange · Withdraw listing");s.description=row.get("title").getAsString()+"\n"+
   row.get("quantity").getAsInt()+" unsold\n"+money(row.get("priceMinor").getAsLong())+" each";try{s.inventory.setItem(13,bridge.exchangeIcon(row));}catch(Exception bad){p.sendMessage("This stored item cannot be decoded.");return;}button(s,45,Material.ARROW,"Back","Your listings",()->list(p,true,0));button(s,49,Material.CHEST,"Withdraw "+row.get("quantity").getAsInt()+" items","Return all unsold stock to your inventory",()->withdrawListing(p,Long.parseLong(row.get("id").getAsString()),true));show(p,s);}
 private void withdrawListing(Player player,long listing,boolean reopen){
  UUID id=UUID.randomUUID();var query=action("prepare_cancel");query.addProperty("requestId",id.toString());
  request(player,query,permit->{
   try{
    int quantity=bridge.exchangeCancel(player,permit,id,listing);
    player.sendMessage("Listing withdrawn. Returned "+quantity+" items.");
    if(reopen)list(player,true,0);
   }catch(Exception failure){player.sendMessage(failure.getMessage()==null?"The listing could not be withdrawn.":failure.getMessage());}
  });
 }
 private void deliver(Player p,boolean explain){if(!p.isOnline()||!delivering.add(p.getUniqueId()))return;UUID id=p.getUniqueId();var q=action("pending");Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{JsonObject response=null;try{response=bridge.exchange(id,q);}catch(Exception ignored){}var data=response;if(!plugin.isEnabled())return;Bukkit.getScheduler().runTask(plugin,()->{delivering.remove(id);if(!p.isOnline())return;if(data==null||!data.has("pending")){if(explain)p.sendMessage("Paid deliveries remain queued. Reopen the Exchange to try again.");return;}if(data.getAsJsonArray("pending").isEmpty()){if(explain)p.sendMessage("No paid items are waiting for delivery.");return;}try{int count=bridge.exchangeDeliver(p);if(explain||count>0)p.sendMessage(count>0?"J.A.R.V.I.S. delivered "+count+" purchased items.":"Make inventory space. Your paid items remain queued.");}catch(Exception unavailable){if(explain)p.sendMessage("Paid items remain queued until your shared inventory is ready.");}});});}
 @EventHandler public void join(PlayerJoinEvent e){Bukkit.getScheduler().runTaskLater(plugin,()->deliver(e.getPlayer(),false),60L);}
 @EventHandler(priority=EventPriority.HIGHEST) public void click(InventoryClickEvent e){var holder=e.getView().getTopInventory().getHolder();if(!(holder instanceof Panel s))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||!Set.of(ClickType.LEFT,ClickType.RIGHT).contains(e.getClick())||!s.owner.equals(p.getUniqueId())||!s.world.equals(p.getWorld().getUID())||!s.actions.containsKey(e.getRawSlot())||!s.gate.claim(p.getUniqueId()))return;Bukkit.getScheduler().runTask(plugin,s.actions.get(e.getRawSlot()));}
 @EventHandler(priority=EventPriority.HIGHEST) public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Panel)e.setCancelled(true);}
 @EventHandler public void changeWorld(PlayerChangedWorldEvent e){var conversation=priceInputs.remove(e.getPlayer().getUniqueId());if(conversation!=null)conversation.abandon();}
 @EventHandler public void quit(PlayerQuitEvent e){var conversation=priceInputs.remove(e.getPlayer().getUniqueId());if(conversation!=null)conversation.abandon();pending.remove(e.getPlayer().getUniqueId());delivering.remove(e.getPlayer().getUniqueId());}
 @Override public void close(){for(var conversation:List.copyOf(priceInputs.values()))conversation.abandon();priceInputs.clear();pending.clear();delivering.clear();retries.clear();for(Player p:Bukkit.getOnlinePlayers())if(p.getOpenInventory().getTopInventory().getHolder() instanceof Panel)p.closeInventory();}
}
