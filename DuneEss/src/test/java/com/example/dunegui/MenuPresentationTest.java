package com.example.dunegui;
import static org.mockito.Mockito.*;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;

public class MenuPresentationTest {
 public static class Receiver extends JavaPlugin { public void openSharedMenu(Player p,String title,Inventory model,Map<Integer,Runnable> actions){} }
 @Test void delegatesExistingActionsToReplacement(){
  try(var b=mockStatic(Bukkit.class)){
   var manager=mock(PluginManager.class);b.when(Bukkit::getPluginManager).thenReturn(manager);
   var receiver=mock(Receiver.class);when(receiver.isEnabled()).thenReturn(true);when(manager.getPlugin("DuneMenus")).thenReturn(receiver);
   var player=mock(Player.class);var model=mock(Inventory.class);Map<Integer,Runnable> actions=Map.of(13,()->{});
   MenuPresentation.inventory(mock(JavaPlugin.class),player,"Exchange",model,actions);
   verify(receiver).openSharedMenu(player,"Exchange",model,actions);verifyNoInteractions(player);
  }
 }
 @Test void absentProviderNeverOpensAnotherGui(){
  try(var b=mockStatic(Bukkit.class)){
   var manager=mock(PluginManager.class);b.when(Bukkit::getPluginManager).thenReturn(manager);
   var player=mock(Player.class);
   MenuPresentation.inventory(mock(JavaPlugin.class),player,"Exchange",mock(Inventory.class),Map.of());
   verify(player).sendMessage("DuneMenus is currently unavailable.");verifyNoMoreInteractions(player);
  }
 }
}
