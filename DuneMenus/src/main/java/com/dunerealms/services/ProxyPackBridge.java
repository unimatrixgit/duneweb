package com.dunerealms.services;

import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

final class ProxyPackBridge {
    static final String CHANNEL = "dunerealms:pack_control";
    private final JavaPlugin plugin;
    private final boolean common;
    private final boolean overlays;
    private BiConsumer<Player,String> overlayDirective;

    ProxyPackBridge(JavaPlugin plugin, BiConsumer<Player,Boolean> artworkStatus) {
        this.plugin = plugin;
        common = plugin.getConfig().getBoolean("development.proxy-owns-common-pack", false);
        overlays = plugin.getConfig().getBoolean("development.proxy-deduplicates-material-packs", false);
        if (!common && !overlays) return;
        var messenger = plugin.getServer().getMessenger();
        messenger.registerOutgoingPluginChannel(plugin, CHANNEL);
        messenger.registerIncomingPluginChannel(plugin, CHANNEL, (channel, player, bytes) -> {
            if (bytes.length > 256) return;
            String message = new String(bytes, StandardCharsets.US_ASCII);
            if (common && message.equals("common-loaded")) artworkStatus.accept(player, true);
            else if (common && message.equals("common-unavailable")) artworkStatus.accept(player, false);
            else if (overlays && message.startsWith("apply	") && overlayDirective != null)
                overlayDirective.accept(player, message.substring(6));
        });
    }

    boolean ownsCommon() { return common; }
    boolean deduplicatesOverlays() { return overlays; }
    void onOverlayDirective(BiConsumer<Player,String> receiver) { overlayDirective = receiver; }
    void requestStatus(Player player) { send(player, "common-status"); }

    void send(Player player, String message) {
        player.sendPluginMessage(plugin, CHANNEL, message.getBytes(StandardCharsets.US_ASCII));
    }
}
