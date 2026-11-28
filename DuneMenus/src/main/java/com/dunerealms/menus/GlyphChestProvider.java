package com.dunerealms.menus;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * The DuneRealms full-screen menu for Java players. A 6-row chest whose title carries a painted 176x222 background
 * (resource pack font dunerealms:gui) and whose slots hold the menu's real items, so every menu keeps its own layout.
 * Clicks go back through the Menu's own button handlers, so all J.A.R.V.I.S. calls stay exactly as they were.
 *
 * Title layout: [-8 shift][background glyph][-177 shift][+8 shift][title text]. The glyph is 704x888 shown at height 222
 * (scale 0.25), so it is 176 px wide and advances 177. Run /dm calibrate in game once to confirm the alignment.
 */
final class GlyphChestProvider implements FullscreenProvider, Listener {
    private static final Key GUI_FONT = Key.key("dunerealms", "gui");
    private static final Key DEFAULT_FONT = Key.key("minecraft", "default");
    private static final String SHIFT = "" + "%s" + "" + "龜";   // -8, glyph, -177, +8

    /** menu id to background glyph (code points match assets/dunerealms/font/gui.json). */
    private static final Map<String, Character> BACKGROUNDS = Map.ofEntries(
            Map.entry("hub", ''), Map.entry("bank", ''), Map.entry("atm", ''), Map.entry("withdraw", ''),
            Map.entry("travel", ''), Map.entry("exchange", ''), Map.entry("clan", ''),
            Map.entry("company", ''), Map.entry("missions", ''), Map.entry("spice", ''),
            Map.entry("war", ''), Map.entry("politics", ''), Map.entry("house", ''),
            Map.entry("equipment", ''), Map.entry("calibrate", ''));
    private static final char DEFAULT_BACKGROUND = '';

    private static final class Session implements InventoryHolder {
        Inventory inventory;
        final Set<Integer> clickable = new HashSet<>();
        IntConsumer select;
        Runnable close;
        boolean handled;
        @Override public Inventory getInventory() { return inventory; }
    }

    private final DuneMenusPlugin plugin;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, Long> lastClick = new HashMap<>();

    GlyphChestProvider(DuneMenusPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean open(Player viewer, Screen screen, IntConsumer select, Runnable close) {
        Session session = new Session();
        session.select = select;
        session.close = close;
        Component title = Component.text(String.format(SHIFT, BACKGROUNDS.getOrDefault(screen.id(), DEFAULT_BACKGROUND)), NamedTextColor.WHITE)
                .font(GUI_FONT).decoration(TextDecoration.ITALIC, false)
                .append(Component.text(screen.title(), TextColor.fromHexString("#F5EAD0"))
                        .font(DEFAULT_FONT).decoration(TextDecoration.BOLD, true).decoration(TextDecoration.ITALIC, false));
        session.inventory = Bukkit.createInventory(session, 54, title);
        for (Card card : screen.cards()) if (card.slot() >= 0 && card.slot() < 54) session.clickable.add(card.slot());
        ItemStack[] contents = screen.contents();
        for (int i = 0; contents != null && i < Math.min(contents.length, 54); i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType().isAir() || blank(item)) continue;
            session.inventory.setItem(i, item);
        }
        Session old = sessions.put(viewer.getUniqueId(), session);
        if (old != null) old.handled = true;          // the new screen replaces the old one: do not report it as closed
        viewer.openInventory(session.inventory);
        return true;
    }

    /** Test screen: every slot is a named marker over the painted socket grid, so any misalignment is visible. */
    void calibrate(Player viewer) {
        ItemStack[] contents = new ItemStack[54];
        for (int i = 0; i < 54; i++) {
            contents[i] = Ui.item(Material.PAPER, "<yellow>R" + (i / 9 + 1) + " C" + (i % 9 + 1));
        }
        open(viewer, new Screen("calibrate", "Calibration", "", java.util.List.of(), java.util.List.of(), contents),
                slot -> { }, () -> { });
    }

    /** Backdrop panes and tooltip-less fillers are skipped so the painted art shows through. */
    private static boolean blank(ItemStack item) {
        if (item.getType().name().endsWith("_PANE")) return true;
        var meta = item.getItemMeta();
        return meta != null && meta.isHideTooltip();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Session session)) return;
        event.setCancelled(true);                                   // nothing in a menu can be taken or moved
        if (event.getClickedInventory() != event.getView().getTopInventory() || session.handled) return;
        if (!session.clickable.contains(event.getSlot())) return;
        UUID id = event.getWhoClicked().getUniqueId();
        long now = System.currentTimeMillis();
        Long before = lastClick.put(id, now);
        if (before != null && now - before < 150) return;           // swallow double-clicks so nothing is bought twice
        session.handled = true;                                      // Menu.handle will redraw (new session) or close
        session.select.accept(event.getSlot());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Session) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof Session session) || session.handled) return;
        session.handled = true;
        Session current = sessions.get(event.getPlayer().getUniqueId());
        if (current == session) sessions.remove(event.getPlayer().getUniqueId());
        session.close.run();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
        lastClick.remove(event.getPlayer().getUniqueId());
    }
}
