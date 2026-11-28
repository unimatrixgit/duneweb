package com.dunerealms.gui;

import java.util.List;
import java.util.function.IntConsumer;
import org.bukkit.entity.Player;

/**
 * Bukkit service for an optional Java fullscreen roleplay provider. It owns its
 * runtime-specific packet support and closes its scene before returning input.
 */
public interface DecisionsViewTransport {
    record Card(int slot, String title, List<String> lore, boolean actionable, String material) {
        public Card(int slot, String title, List<String> lore, boolean actionable) {
            this(slot, title, lore, actionable, "");
        }

        public Card {
            lore = List.copyOf(lore);
        }
    }

    record Document(String title, String description, List<Card> cards) {
        public Document {
            cards = List.copyOf(cards);
        }
    }

    /**
     * Called on the server thread. Return false on an unsupported runtime or if
     * opening fails. Release partial state before returning false. After a
     * successful open, call exactly one terminal callback on the server thread:
     * select a visible actionable slot, or close without selecting. Finish
     * transport cleanup before the callback. Never invoke it inside open.
     */
    boolean open(Player viewer, Document document, IntConsumer select, Runnable close);
}
