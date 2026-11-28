package com.dunerealms.proxy;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.PlayerResourcePackStatusEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.player.ResourcePackInfo;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;

@Plugin(id = "dunecentralpack", name = "DuneRealms Central Pack", version = "1.0.0")
public final class CentralPackPlugin {
 private static final UUID PACK_ID=UUID.fromString("a7b5ab7d-d8d8-5b51-b016-71a5f4c00008");
 private static final MinecraftChannelIdentifier CHANNEL=MinecraftChannelIdentifier.from("dunerealms:pack_control");
 private final Map<UUID,OverlaySession> overlays=new ConcurrentHashMap<>();
 private volatile boolean deduplicateOverlays;
 private final ProxyServer proxy;
 private final Logger logger;
 private final Path directory;
 private final Map<UUID,Player> offered=new ConcurrentHashMap<>();
 private volatile ResourcePackInfo pack;

 @Inject
 public CentralPackPlugin(ProxyServer proxy, Logger logger, @DataDirectory Path directory){
  this.proxy=proxy;
  this.logger=logger;
  this.directory=directory;
 }

 @Subscribe
 public void initialize(ProxyInitializeEvent event){
  Path settings=directory.resolve("pack.properties");
  if(!Files.isRegularFile(settings))return;
  var properties=new Properties();
  try(var source=Files.newBufferedReader(settings)){
   properties.load(source);
   String url=properties.getProperty("url",""),hash=properties.getProperty("sha1","");
   deduplicateOverlays=Boolean.parseBoolean(properties.getProperty("deduplicate-material-packs","false"));
   if(deduplicateOverlays||!url.isEmpty())proxy.getChannelRegistrar().register(CHANNEL);
   if(url.isEmpty()&&hash.isEmpty())return;
   if(!url.matches("https://www\\.dunerealms\\.com/downloads/DuneRealms-Central-v[1-9][0-9]*\\.zip")||!hash.matches("[a-f0-9]{40}")){
    throw new IllegalArgumentException("Expected a versioned DuneRealms pack URL and SHA-1");
   }
   pack=proxy.createResourcePackBuilder(url).setId(PACK_ID).setHash(HexFormat.of().parseHex(hash)).build();
  }catch(IOException|IllegalArgumentException failure){
   logger.error("Central resource pack is disabled: {}",failure.getMessage());
  }
 }

 @Subscribe
 public void firstBackend(ServerPostConnectEvent event){
  ResourcePackInfo current=pack;
  Player player=event.getPlayer();
  if(current!=null&&player.isActive()&&offered.put(player.getUniqueId(),player)!=player){
   try{
    player.sendResourcePackOffer(current);
   }catch(RuntimeException failure){
    // No offer was queued. Permit a later attempt on this connection.
    offered.remove(player.getUniqueId(),player);
    logger.warn("Could not queue the central resource pack offer",failure);
   }
  }
 }

 @Subscribe
 public void packControl(PluginMessageEvent event){
  if(!CHANNEL.equals(event.getIdentifier()))return;
  event.setResult(PluginMessageEvent.ForwardResult.handled());
  if(!(event.getSource() instanceof ServerConnection backend)||!(event.getTarget() instanceof Player player)||
     !player.isActive()||backend.getPlayer()!=player||player.getCurrentServer().orElse(null)!=backend)return;
  byte[] bytes=event.getData();
  if(bytes.length>256)return;
  String message=new String(bytes,StandardCharsets.US_ASCII);
  if(message.equals("common-status")){
   ResourcePackInfo current=pack;
   boolean loaded=current!=null&&player.getAppliedResourcePacks().stream().anyMatch(applied->
       PACK_ID.equals(applied.getId())&&Arrays.equals(applied.getHash(),current.getHash()));
   tellArtworkStatus(backend,loaded?current:null);
   return;
  }
  if(!deduplicateOverlays)return;
  int split=message.indexOf('\t');
  if(split<0)return;
  String command=message.substring(0,split),pin=message.substring(split+1);
  if(!validOverlayPin(pin))return;
  synchronized(player){
   var session=overlays.compute(player.getUniqueId(),(id,current)->
       current!=null&&current.player==player?current:new OverlaySession(player));
   if(command.equals("overlay-request")){
    if(pin.equals(session.applied)&&session.pending==null)return;
    if(backend==session.pendingBackend&&pin.equals(session.pending))return;
    if(backend.sendPluginMessage(CHANNEL,ascii("apply\t"+pin))){
     session.pending=pin;
     session.pendingBackend=backend;
    }
   }else if(command.equals("overlay-applied")&&backend==session.pendingBackend&&pin.equals(session.pending)){
    session.applied=pin;
    session.pending=null;
    session.pendingBackend=null;
   }
  }
 }

 @Subscribe
 public void packStatus(PlayerResourcePackStatusEvent event){
  if(pack==null||!PACK_ID.equals(event.getPackId())||offered.get(event.getPlayer().getUniqueId())!=event.getPlayer()||
     event.getStatus().isIntermediate())return;
  event.getPlayer().getCurrentServer().ifPresent(backend->tellArtworkStatus(backend,
      event.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFUL?pack:null));
 }

 private static void tellArtworkStatus(ServerConnection backend,ResourcePackInfo loaded){
  backend.sendPluginMessage(CHANNEL,ascii(loaded!=null?"common-loaded":"common-unavailable"));
  backend.sendPluginMessage(CHANNEL,ascii("common-sha1	"+(loaded==null?"-":HexFormat.of().formatHex(loaded.getHash()))));
 }

 private static byte[] ascii(String message){return message.getBytes(StandardCharsets.US_ASCII);}

 static boolean validOverlayPin(String pin){
  if(pin.equals("-"))return true;
  String[] values=pin.split("\t",-1);
  if(values.length!=3)return false;
  String profile=values[0];
  return profile.matches("guild|arrakis|caladan|giedi_prime|giedi_prime_nether|kaitain|sigma_draconis_iv|sigma_draconis_iv_the_end")&&
      values[1].matches("https://www\\.dunerealms\\.com/downloads/DuneRealms-Materials-"+profile+"-v[1-9][0-9]*\\.zip")&&
      values[2].matches("[0-9a-f]{40}");
 }

 private static final class OverlaySession{
  final Player player;
  String applied="-",pending;
  ServerConnection pendingBackend;
  OverlaySession(Player player){this.player=player;}
 }

 @Subscribe
 public void disconnected(DisconnectEvent event){
  Player player=event.getPlayer();
  offered.remove(player.getUniqueId(),player);
  overlays.computeIfPresent(player.getUniqueId(),(id,current)->current.player==player?null:current);
 }
}
