package com.example.dunegui;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;

/** Compatibility entry point. Presentation belongs exclusively to the supplied DuneMenus module. */
public final class MenuPresentation {
    private MenuPresentation() {}
    public record Choice(String label,String description,Runnable action,String imageUrl) {
        public Choice(String label,String description,Runnable action){this(label,description,action,null);}
    }
    public static void inventory(JavaPlugin caller,Player player,String title,Inventory model,Map<Integer,Runnable> actions){
        var owner=Bukkit.getPluginManager().getPlugin("DuneMenus");
        if(owner==null||!owner.isEnabled()){player.sendMessage("DuneMenus is currently unavailable.");return;}
        try {owner.getClass().getMethod("openSharedMenu",Player.class,String.class,Inventory.class,Map.class)
                .invoke(owner,player,title,model,Map.copyOf(actions));}
        catch(ReflectiveOperationException failure){caller.getLogger().warning("DuneMenus presentation contract unavailable");player.sendMessage("The menu is currently unavailable.");}
    }
    public static void show(JavaPlugin caller,Player player,String title,List<Choice> choices){show(caller,player,title,"",choices);}
    public static void show(JavaPlugin caller,Player player,String title,String content,List<Choice> choices){page(caller,player,title,content,choices,0);}
    private static void page(JavaPlugin caller,Player player,String title,String content,List<Choice> choices,int page){
        Inventory model=Bukkit.createInventory(null,54,Component.text(title));
        Map<Integer,Runnable> actions=new HashMap<>();
        if(!content.isBlank())model.setItem(4,item(title,content));
        int start=page*36,end=Math.min(start+36,choices.size());
        for(int i=start;i<end;i++){Choice c=choices.get(i);int slot=9+i-start;model.setItem(slot,item(c.label(),c.description()));actions.put(slot,c.action());}
        if(page>0){model.setItem(45,item("Previous",""));actions.put(45,()->page(caller,player,title,content,choices,page-1));}
        if(end<choices.size()){model.setItem(53,item("Next",""));actions.put(53,()->page(caller,player,title,content,choices,page+1));}
        inventory(caller,player,title,model,actions);
    }
    private static ItemStack item(String name,String description){
        var item=new ItemStack(Material.PAPER);var meta=item.getItemMeta();meta.displayName(Component.text(name));
        meta.lore(description.lines().map(Component::text).toList());item.setItemMeta(meta);return item;
    }
}
