import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import org.bukkit.*;
import org.bukkit.event.*;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Read-only plugin lifecycle receipt for a disposable, credential-free staging server. */
public final class NativePluginStatusProbe extends JavaPlugin implements Listener {
 public void onEnable(){if(!Boolean.getBoolean("dune.native.probe")){Bukkit.getPluginManager().disablePlugin(this);return;}Bukkit.getPluginManager().registerEvents(this,this);}
 @EventHandler public void loaded(ServerLoadEvent event){Bukkit.getScheduler().runTaskLater(this,()->{
  try{
   JsonObject plugins=new JsonObject();boolean passed=true;
   for(String name:System.getProperty("dune.native.required","").split(",")){
    if(name.isBlank())continue;boolean enabled=Bukkit.getPluginManager().isPluginEnabled(name);plugins.addProperty(name,enabled);passed&=enabled;
   }
   JsonObject receipt=new JsonObject();receipt.addProperty("passed",passed);receipt.addProperty("targetVersion",Bukkit.getVersion());receipt.add("plugins",plugins);
   JsonArray worlds=new JsonArray();for(var world:Bukkit.getWorlds())worlds.add(world.getName());receipt.add("worldAliases",worlds);
   Files.writeString(Path.of("plugin-status.json"),new GsonBuilder().setPrettyPrinting().create().toJson(receipt));getLogger().info("NATIVE_PLUGIN_STATUS "+receipt);
  }catch(Exception error){getLogger().severe("NATIVE_PLUGIN_STATUS_FAIL "+error);}
  finally{Bukkit.shutdown();}
 },40);}
}
