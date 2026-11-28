package com.dunerealms.menus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;

/** Routes menu-only calls made by the existing server commands and NPCs. */
final class NativeMenuRoutes implements AutoCloseable {
    private static final List<String> COMMANDS = List.of("dunecore:dune", "duneess:duneess", "duneess:exchange");
    private final List<Binding> bindings = new ArrayList<>();

    private record Binding(PluginCommand command, CommandExecutor original, CommandExecutor route) {}

    NativeMenuRoutes(DuneMenusPlugin plugin) {
        for (String name : COMMANDS) {
            PluginCommand command = plugin.getServer().getPluginCommand(name);
            if (command == null || !command.getPlugin().isEnabled()) continue;
            CommandExecutor original = command.getExecutor();
            CommandExecutor route = (sender, invoked, label, args) -> {
                String menu = menuFor(name, args);
                if (menu != null && sender instanceof Player player && player.hasPermission("dunemenus.use")) {
                    plugin.create(menu, player, null).open();
                    return true;
                }
                return original.onCommand(sender, invoked, label, args);
            };
            bindings.add(new Binding(command, original, route));
            command.setExecutor(route);
        }
    }

    static String menuFor(String command, String[] args) {
        if (args.length > 1) return null;
        if (command.equals("duneess:exchange")) return args.length == 0 ? "exchange" : null;
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (command.equals("dunecore:dune")) {
            return switch (action) {
                case "", "menu", "open", "gui" -> "hub";
                case "choose", "faction", "house" -> "house";
                case "quests", "quest" -> "missions";
                case "exchange" -> "exchange";
                case "politics" -> "politics";
                case "travel" -> "travel";
                case "bank" -> "bank";
                default -> null;
            };
        }
        if (command.equals("duneess:duneess")) {
            return switch (action) {
                case "travel" -> "travel";
                case "exchange" -> "exchange";
                default -> null;
            };
        }
        return null;
    }

    @Override public void close() {
        for (var binding : bindings) {
            if (binding.command().getExecutor() == binding.route()) binding.command().setExecutor(binding.original());
        }
        bindings.clear();
    }
}
