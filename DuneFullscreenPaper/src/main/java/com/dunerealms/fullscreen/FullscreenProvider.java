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
