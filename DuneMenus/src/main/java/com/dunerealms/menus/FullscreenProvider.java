package com.dunerealms.menus;

import java.util.List;
import java.util.function.IntConsumer;
import org.bukkit.entity.Player;

/**
 * Optional Bukkit service. Register an implementation (for example one that renders the HTML/CSS in /web
 * through MCGUI or DuneFullscreenPaper) and set fullscreen.enabled: true. DuneMenus then hands every
 * Java-edition menu to it; if open() returns false the player simply gets the chest menu.
 */
public interface FullscreenProvider {
    /** id is the template name, for example "travel" or "exchange" (matches web/templates/<id>.html). */
    record Screen(String id, String title, String subtitle, List<Card> cards, List<String> info) {}

    /** Server thread. Call exactly one of select / close later, never inside open(). */
    boolean open(Player viewer, Screen screen, IntConsumer select, Runnable close);
}
