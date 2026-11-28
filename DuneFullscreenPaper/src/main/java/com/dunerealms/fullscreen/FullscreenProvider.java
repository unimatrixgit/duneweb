package com.dunerealms.fullscreen;

import com.dunerealms.services.DecisionsViewTransport;
import io.papermc.paper.ServerBuildInfo;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

public final class FullscreenProvider extends JavaPlugin {
    private PaperDecisionsScene scenes;

    @Override
    public void onEnable() {
        var build = ServerBuildInfo.buildInfo();
        if (!build.minecraftVersionId().equals("26.2") || build.buildNumber().orElse(-1) != 135 ||
            !build.isBrandCompatible(ServerBuildInfo.BRAND_PAPER_ID)) {
            getLogger().info("Fullscreen Decisions requires Paper 26.2 build 135.");
            return;
        }
        try {
            scenes = new PaperDecisionsScene(this);
            Bukkit.getPluginManager().registerEvents(scenes, this);
            Bukkit.getServicesManager().register(DecisionsViewTransport.class, scenes, this, ServicePriority.Normal);
            com.dunerealms.menus.FullscreenProvider menus = (viewer, screen, select, close) -> {
                var cards = new java.util.ArrayList<DecisionsViewTransport.Card>();
                for (var card : screen.cards()) {
                    cards.add(new DecisionsViewTransport.Card(card.slot(), card.title(), card.lore(), true, card.material()));
                }
                int infoSlot = 54;
                for (String line : screen.info()) {
                    cards.add(new DecisionsViewTransport.Card(infoSlot++, line, java.util.List.of(), false));
                }
                return scenes.open(viewer, new DecisionsViewTransport.Document(screen.title(), screen.subtitle(), cards), select, close);
            };
            Bukkit.getServicesManager().register(com.dunerealms.menus.FullscreenProvider.class, menus, this, ServicePriority.Normal);
        } catch (LinkageError unavailable) {
            getLogger().warning("Fullscreen Decisions runtime is unavailable: " + unavailable.getClass().getSimpleName());
        }
    }

    @Override
    public void onDisable() {
        Bukkit.getServicesManager().unregisterAll(this);
        if (scenes != null) scenes.close();
    }
}
