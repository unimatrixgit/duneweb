package com.dunerealms.menus;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

final class MenuListener implements Listener {
    private static final NamespacedKey QUEST_CHARACTER = new NamespacedKey("dunerealms", "quest_character");
    private static final Set<String> WAR_MARSHAL_WORLDS =
            Set.of("arrakis", "caladan", "giedi_prime", "guild_lobby", "kaitain", "sigma_draconis_iv");
    private final Map<UUID, Long> last = new HashMap<>();
    private final DuneMenusPlugin plugin;

    MenuListener(DuneMenusPlugin plugin) { this.plugin = plugin; }

    static boolean isCodex(org.bukkit.inventory.ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        var data = item.getItemMeta().getPersistentDataContainer();
        var string = org.bukkit.persistence.PersistentDataType.STRING;
        return "menu_opener".equals(data.get(new org.bukkit.NamespacedKey("dunerealms", "item"), string))
                || "dr_imperial_codex".equals(data.get(new org.bukkit.NamespacedKey("executableitems", "ei-id"), string));
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST, ignoreCancelled = true)
    public void protectMenuViewer(org.bukkit.event.entity.EntityDamageEvent event) {
        if (event.getEntity() instanceof org.bukkit.entity.Player player && plugin.hasOpenMenu(player)) event.setCancelled(true);
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGHEST)
    public void openCodex(org.bukkit.event.player.PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND || !event.getAction().isRightClick()
                || !isCodex(event.getItem()) || !event.getPlayer().hasPermission("dunemenus.use")) return;
        event.setCancelled(true);
        plugin.create("hub", event.getPlayer(), null).open();
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.HIGH, ignoreCancelled = true)
    public void openWarMarshal(PlayerInteractEntityEvent event) {
        var player = event.getPlayer();
        if (!(event.getRightClicked() instanceof org.bukkit.entity.LivingEntity)
                || !WAR_MARSHAL_WORLDS.contains(player.getWorld().getName())
                || !"war_marshal".equals(event.getRightClicked().getPersistentDataContainer().get(
                        QUEST_CHARACTER, PersistentDataType.STRING))
                || !player.hasPermission("dunemenus.use")) return;
        event.setCancelled(true);
        if (event.getHand() == EquipmentSlot.HAND) plugin.create("war", player, null).open();
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        var top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);                                   // menu items can never be taken
        if (e.getClickedInventory() != top) return;
        long now = System.currentTimeMillis();
        Long before = last.put(e.getWhoClicked().getUniqueId(), now);
        if (before != null && now - before < 150) return;      // swallow double-clicks so nothing is bought twice
        menu.handle(e.getSlot(), e.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Menu menu) menu.closed();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        last.remove(e.getPlayer().getUniqueId());
        plugin.forgetPack(e.getPlayer());
        plugin.dismiss(e.getPlayer());
    }

    @EventHandler
    public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> plugin.requestPackStatus(event.getPlayer()), 5);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            var player = event.getPlayer();
            if (player.isOnline() && player.hasPermission("dunemenus.use")) plugin.backend().claimCodex(player);
        }, 40);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        plugin.dismiss(e.getPlayer());
    }
}
