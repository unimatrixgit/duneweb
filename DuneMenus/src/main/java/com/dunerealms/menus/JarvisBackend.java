package com.dunerealms.menus;

import com.dunerealms.jarvis.JarvisTranslator;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.ItemStack;

final class JarvisBackend implements Backend {
    private final JavaPlugin plugin;
    private final JarvisTranslator jarvis;
    private final Set<UUID> pending = new HashSet<>();
    private final Map<UUID, Purchase> retries = new HashMap<>();

    private record Purchase(Listing offer, int amount, UUID reference) {}
    @FunctionalInterface private interface Call<T> {
        T run() throws Exception;
    }

    private JarvisBackend(JavaPlugin plugin, JarvisTranslator jarvis) {
        this.plugin = plugin;
        this.jarvis = jarvis;
    }

    static Backend create(JavaPlugin plugin) {
        var bridge = Bukkit.getPluginManager().getPlugin("JarvisTranslator");
        if (bridge instanceof JarvisTranslator jarvis && jarvis.isEnabled()) return new JarvisBackend(plugin, jarvis);
        plugin.getLogger().warning("J.A.R.V.I.S. is unavailable. Menu actions are disabled.");
        return new Backend() {};
    }

    private <T> CompletableFuture<T> remote(Player player, Call<T> call) {
        if (!Bukkit.isPrimaryThread() || !player.isOnline() || !jarvis.isEnabled())
            return CompletableFuture.failedFuture(new Unavailable());
        UUID world = player.getWorld().getUID();
        var future = new CompletableFuture<T>();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                T value = call.run();
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline() && world.equals(player.getWorld().getUID())) future.complete(value);
                    else future.completeExceptionally(new Unavailable());
                });
            } catch (Exception failure) {
                Bukkit.getScheduler().runTask(plugin, () -> future.completeExceptionally(failure));
            }
        });
        return future;
    }

    private CompletableFuture<Result> once(Player player, Call<CompletableFuture<Result>> callback) {
        UUID id = player.getUniqueId();
        if (!pending.add(id)) return CompletableFuture.completedFuture(Result.no("J.A.R.V.I.S. is processing your action."));
        try {
            return callback.run().whenComplete((value, error) -> pending.remove(id));
        } catch (Exception failure) {
            pending.remove(id);
            return CompletableFuture.failedFuture(failure);
        }
    }

    @Override public CompletableFuture<Page> listings(Player player, String tab, int page) {
        if (!Set.of("buy", "kits", "mine").contains(tab) || page < 0)
            return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid Exchange page."));
        var input = action(tab.equals("kits") ? "read_kits" : "read");
        input.addProperty("page", page);
        if (!tab.equals("kits")) input.addProperty("mine", tab.equals("mine"));
        UUID id = player.getUniqueId();
        return remote(player, () -> accepted(jarvis.requestExchange(id, input))).thenApply(data -> {
            var items = new ArrayList<Listing>();
            for (var entry : array(data, "listings")) {
                var row = entry.getAsJsonObject();
                boolean kit = tab.equals("kits");
                try {
                    var item = kit ? Material.NETHERITE_CHESTPLATE : jarvis.exchangeIcon(row).getType();
                    items.add(new Listing(text(row, kit ? "kitsetId" : "id"), display(row,"title"), item, display(row,"seller"),
                        row.get("priceMinor").getAsLong(), kit ? 1 : row.get("quantity").getAsInt(),
                        kit ? row.get("listingVersion").getAsInt() : null, !kit || yes(row,"purchaseAvailable")));
                } catch (RuntimeException invalid) {
                    plugin.getLogger().warning("Skipped an unsupported Exchange listing");
                }
            }
            return new Page(List.copyOf(items), yes(data,"hasNext"));
        });
    }

    @Override public CompletableFuture<Result> buy(Player player, Listing offer, int quantity) {
        UUID id = player.getUniqueId();
        return once(player, () -> {
            if (!offer.purchasable() || quantity < 1 || quantity > offer.quantity() || offer.priceMinor() < 1)
                return CompletableFuture.completedFuture(Result.no("This offer is unavailable."));
            var purchase = retries.computeIfAbsent(id, ignored -> new Purchase(offer, quantity, UUID.randomUUID()));
            if (!purchase.offer().equals(offer) || purchase.amount() != quantity)
                return CompletableFuture.completedFuture(Result.no("Retry the same listing and quantity before starting a new purchase."));
            var query = purchaseRequest(offer, quantity, purchase.reference());
            return remote(player, () -> jarvis.requestExchange(id, query)).thenApply(response -> {
                retries.remove(id);
                if (response.has("rejectedStatus")) return Result.no(reason(response));
                try {
                    if (offer.kitVersion() == null) jarvis.exchangeDeliver(player);
                    else jarvis.refreshKits(player);
                } catch (Exception unavailable) {
                    return Result.yes("Purchase paid. Delivery remains queued.");
                }
                return Result.yes("Purchase paid.");
            });
        });
    }

    @Override public CompletableFuture<Result> sell(Player player, ItemStack expected, int slot, long priceMinor) {
        return once(player, () -> {
            var held = expected.clone();
            if (held.isEmpty() || slot != player.getInventory().getHeldItemSlot() ||
                !held.equals(player.getInventory().getItemInMainHand()) || priceMinor < 1 || priceMinor > 100_000_000)
                return CompletableFuture.completedFuture(Result.no("Hold a valid listing item and choose a valid price."));
            int amount = Math.min(64, held.getAmount());
            UUID owner = player.getUniqueId(), reference = UUID.randomUUID();
            var query = action("prepare_sale");
            query.addProperty("requestId", reference.toString());
            query.addProperty("amount", amount);
            query.addProperty("priceMinor", priceMinor);
            return remote(player, () -> accepted(jarvis.requestExchange(owner, query))).thenApply(permit -> {
                try {
                    jarvis.exchangePublish(player, permit, reference, held, slot, amount, priceMinor);
                    return Result.yes("Listing published.");
                } catch (Exception failure) {
                    return Result.no("The listing was not confirmed.");
                }
            });
        });
    }

    @Override public CompletableFuture<Result> withdraw(Player player, Listing offer) {
        return once(player, () -> {
            if (offer.kitVersion() != null || !offer.id().matches("[1-9][0-9]{0,18}"))
                return CompletableFuture.completedFuture(Result.no("This listing cannot be withdrawn here."));
            long id = Long.parseLong(offer.id());
            UUID owner = player.getUniqueId(), reference = UUID.randomUUID();
            var query = action("prepare_cancel");
            query.addProperty("requestId", reference.toString());
            return remote(player, () -> accepted(jarvis.requestExchange(owner, query))).thenApply(permit -> {
                try {
                    return Result.yes("Returned " + jarvis.exchangeCancel(player, permit, reference, id) + " items.");
                } catch (Exception failure) {
                    return Result.no("Withdrawal was not confirmed.");
                }
            });
        });
    }

    @Override public CompletableFuture<Result> collectPurchases(Player player) {
        return once(player, () -> CompletableFuture.completedFuture(
            Result.yes("Collected " + jarvis.exchangeDeliver(player) + " items.")));
    }

    @Override public CompletableFuture<List<Mission>> missions(Player player) {
        UUID owner = player.getUniqueId();
        return remote(player, () -> {
            var result = new ArrayList<Mission>();
            for (String kind : List.of("personal","pol")) for (var entry : quests(owner,kind)) {
                var row = entry.getAsJsonObject();
                boolean claim = yes(row,"canClaim") && !websiteOnly(row);
                String current = text(row,"state");
                String state = claim || current.equals("active") ? "ACTIVE" :
                    Set.of("completed","claimed").contains(current) ? "DONE" : canStart(row) ? "AVAILABLE" : "ACTIVE";
                long target = row.has("target") ? row.get("target").getAsLong() : 0;
                long progress = row.has("progress") ? row.get("progress").getAsLong() : 0;
                int percent = target <= 0 ? 0 : (int)Math.max(0, Math.min(100, Math.round(progress * 100d / target)));
                result.add(new Mission(kind+":"+text(row,"id"), display(row,"title"), Material.WRITABLE_BOOK,
                    state, percent, claim, display(row,"objective"), revision(row)));
            }
            return List.copyOf(result);
        });
    }

    @Override public CompletableFuture<Result> missionAction(Player player, Mission mission, boolean claim) {
        UUID owner = player.getUniqueId();
        return once(player, () -> remote(player, () -> {
            String[] key = mission.id().split(":", 2);
            if (key.length != 2 || !Set.of("personal","pol").contains(key[0])) return Result.no("Invalid mission.");
            for (var entry : quests(owner,key[0])) {
                var row = entry.getAsJsonObject();
                if (!key[1].equals(text(row,"id"))) continue;
                if (websiteOnly(row) || (claim ? !yes(row,"canClaim") : !canStart(row)))
                    return Result.no("That mission action is unavailable.");
                var query = action(claim ? "claim" : "start");
                query.addProperty("kind",key[0]);
                query.addProperty("definitionId",key[1]);
                query.addProperty("confirmed",true);
                query.addProperty("requestId",UUID.randomUUID().toString());
                if (claim) {
                    if (mission.revision() == null || !mission.revision().equals(revision(row)))
                        return Result.no("Mission progress changed. Reopen the journal.");
                    query.addProperty("revision",mission.revision());
                }
                accepted(jarvis.requestQuests(owner,query));
                return Result.yes(claim ? "Verified quest reward recorded." : "Mission accepted.");
            }
            return Result.no("That mission is no longer available.");
        }));
    }

    @Override public CompletableFuture<List<House>> houses(Player player) {
        UUID owner = player.getUniqueId();
        return remote(player, () -> {
            var data = accepted(jarvis.requestHouse(owner, null, 0, null));
            var choices = new ArrayList<House>();
            for (var entry : array(data,"choices")) {
                var house = entry.getAsJsonObject();
                String id = text(house,"id");
                Material banner = switch (id) {
                    case "atreides" -> Material.GREEN_BANNER;
                    case "corrino" -> Material.YELLOW_BANNER;
                    case "fremen" -> Material.ORANGE_BANNER;
                    case "harkonnen" -> Material.RED_BANNER;
                    case "ordos" -> Material.CYAN_BANNER;
                    default -> null;
                };
                if (banner != null) choices.add(new House(id,display(house,"name"),display(house,"motto"),
                    banner,data.get("version").getAsInt()));
            }
            return List.copyOf(choices);
        });
    }

    @Override public CompletableFuture<Result> chooseHouse(Player player, House choice) {
        UUID owner = player.getUniqueId();
        return once(player, () -> remote(player, () -> {
            accepted(jarvis.requestHouse(owner,choice.id(),choice.version(),UUID.randomUUID()));
            return Result.yes("House allegiance saved in J.A.R.V.I.S.");
        }));
    }

    private JsonArray quests(UUID owner, String kind) throws Exception {
        var query = action("read");
        query.addProperty("kind",kind);
        return array(accepted(jarvis.requestQuests(owner,query)),"quests");
    }

    private static Long revision(JsonObject row) {
        return row.has("revision")&&!row.get("revision").isJsonNull() ? row.get("revision").getAsLong() : null;
    }

    static JsonObject purchaseRequest(Listing offer, int quantity, UUID reference) {
        var query = action(offer.kitVersion() == null ? "buy" : "buy_kit");
        query.addProperty("requestId", reference.toString());
        query.addProperty("priceMinor", offer.priceMinor());
        query.addProperty("confirmed", true);
        if (offer.kitVersion() == null) {
            query.addProperty("listingId", offer.id());
            query.addProperty("amount", quantity);
        } else {
            query.addProperty("kitsetId", offer.id());
            query.addProperty("listingVersion", offer.kitVersion());
        }
        return query;
    }

    static boolean canStart(JsonObject row) {
        return !websiteOnly(row) && yes(row,"canStart") && !yes(row,"canClaim") &&
            !Set.of("active","completed","claimed").contains(text(row,"state")) &&
            (!row.has("cooldownUntil") || row.get("cooldownUntil").isJsonNull() ||
                row.get("cooldownUntil").getAsLong() <= System.currentTimeMillis());
    }

    private static boolean websiteOnly(JsonObject row) {
        if (!row.has("executionRequirements") || !row.get("executionRequirements").isJsonObject()) return false;
        var requirements = row.getAsJsonObject("executionRequirements");
        return yes(requirements,"website") && !yes(requirements,"minecraft");
    }

    private static JsonObject action(String name) {
        var input = new JsonObject();
        input.addProperty("action",name);
        return input;
    }

    private static JsonObject accepted(JsonObject response) throws IOException {
        if (response == null || response.has("rejectedStatus") || (response.has("ok") && !yes(response,"ok")))
            throw new IOException(reason(response));
        return response;
    }

    private static String reason(JsonObject response) {
        String message = response == null ? "" : text(response,"message");
        return message.isBlank() ? "J.A.R.V.I.S. rejected the request." : message;
    }

    private static JsonArray array(JsonObject row, String key) {
        return row.has(key) && row.get(key).isJsonArray() ? row.getAsJsonArray(key) : new JsonArray();
    }

    private static String text(JsonObject row, String key) {
        return row.has(key) && !row.get(key).isJsonNull() ? row.get(key).getAsString() : "";
    }

    private static String display(JsonObject row, String key) {
        return MiniMessage.miniMessage().escapeTags(text(row,key));
    }

    private static boolean yes(JsonObject row, String key) {
        return row.has(key) && !row.get(key).isJsonNull() && row.get(key).getAsBoolean();
    }
}
