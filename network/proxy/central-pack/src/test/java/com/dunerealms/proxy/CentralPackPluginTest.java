package com.dunerealms.proxy;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.PlayerResourcePackStatusEvent;
import com.velocitypowered.api.event.player.PlayerResourcePackStatusEvent.Status;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.ChannelRegistrar;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.player.ResourcePackInfo;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;

import static org.junit.jupiter.api.Assertions.*;

class CentralPackPluginTest {
    @TempDir Path directory;

    @Test void packStatusNeverReoffersDuringTransfersButReconnectGetsOneNewOffer() throws Exception {
        var backend = proxy(RegisteredServer.class, (mock, method, args) -> null);
        for (Status[] replies : new Status[][] {
            {Status.ACCEPTED, Status.DOWNLOADED, Status.SUCCESSFUL},
            {Status.DECLINED},
            {Status.ACCEPTED, Status.FAILED_DOWNLOAD}
        }) {
            var plugin = initializedPlugin();
            var first = new Connection(UUID.randomUUID());
            dispatch(plugin, new ServerPostConnectEvent(first.player, null));
            for (Status reply : replies) {
                dispatch(plugin, new PlayerResourcePackStatusEvent(first.player, UUID.fromString("a7b5ab7d-d8d8-5b51-b016-71a5f4c00008"), reply, null));
                dispatch(plugin, new ServerPostConnectEvent(first.player, backend));
            }
            assertEquals(1, first.offers);
            dispatch(plugin, new DisconnectEvent(first.player, DisconnectEvent.LoginStatus.SUCCESSFUL_LOGIN));
            var reconnect = new Connection(first.id);
            dispatch(plugin, new ServerPostConnectEvent(reconnect.player, null));
            dispatch(plugin, new DisconnectEvent(first.player, DisconnectEvent.LoginStatus.SUCCESSFUL_LOGIN));
            dispatch(plugin, new ServerPostConnectEvent(reconnect.player, null));
            assertEquals(1, reconnect.offers);
        }
    }

    @Test void aSynchronousQueueFailureDoesNotConsumeTheConnectionOffer() throws Exception {
        var plugin = initializedPlugin();
        var connection = new Connection(UUID.randomUUID());
        connection.failOnce = true;
        dispatch(plugin, new ServerPostConnectEvent(connection.player, null));
        assertEquals(0, connection.offers);
        dispatch(plugin, new ServerPostConnectEvent(connection.player, null));
        dispatch(plugin, new ServerPostConnectEvent(connection.player, null));
        assertEquals(2, connection.attempts);
        assertEquals(1, connection.offers);
    }

    @Test void overlayUsesTheCurrentBackendAndDeduplicatesIdenticalPins() throws Exception {
        var plugin = initializedPlugin();
        var connection = new Connection(UUID.randomUUID());
        var firstMessages = new ArrayList<String>();
        var first = backend(connection, firstMessages);
        connection.backend = first;
        String arrakis = overlayPin("arrakis", "1");
        String caladan = overlayPin("caladan", "2");
        control(plugin, first, connection, "overlay-request\t"+arrakis);
        control(plugin, first, connection, "overlay-request\t"+arrakis);
        assertEquals(List.of("apply\t"+arrakis), firstMessages);
        control(plugin, first, connection, "overlay-applied\t"+arrakis);

        var secondMessages = new ArrayList<String>();
        var second = backend(connection, secondMessages);
        connection.backend = second;
        control(plugin, second, connection, "overlay-request\t"+arrakis);
        control(plugin, first, connection, "overlay-request\t"+caladan);
        control(plugin, connection.player, connection, "overlay-request\t"+caladan);
        control(plugin, second, connection, "overlay-request\t"+caladan.replace("www.dunerealms.com","example.com"));
        assertTrue(secondMessages.isEmpty());

        control(plugin, second, connection, "overlay-request\t"+caladan);
        control(plugin, second, connection, "overlay-applied\t"+caladan);
        control(plugin, second, connection, "overlay-request\t-");
        control(plugin, second, connection, "overlay-applied\t-");
        control(plugin, second, connection, "overlay-request\t-");
        assertEquals(List.of("apply\t"+caladan, "apply\t-"), secondMessages);
    }

    @Test void statusPublishesExactLoadedHashAndClearsItOnFailure() throws Exception {
        var plugin = initializedPlugin();
        var connection = new Connection(UUID.randomUUID());
        var messages = new ArrayList<String>();
        connection.backend = backend(connection,messages);
        dispatch(plugin,new ServerPostConnectEvent(connection.player,null));
        var packId=UUID.fromString("a7b5ab7d-d8d8-5b51-b016-71a5f4c00008");
        dispatch(plugin,new PlayerResourcePackStatusEvent(connection.player,packId,Status.SUCCESSFUL,null));
        dispatch(plugin,new PlayerResourcePackStatusEvent(connection.player,packId,Status.FAILED_DOWNLOAD,null));
        assertEquals(List.of("common-loaded","common-sha1	"+"1".repeat(40),
            "common-unavailable","common-sha1	-"),messages);
    }

    private static String overlayPin(String profile, String hex) {
        return profile+"\thttps://www.dunerealms.com/downloads/DuneRealms-Materials-"+profile+"-v3.zip\t"+hex.repeat(40);
    }

    private static ServerConnection backend(Connection connection, List<String> messages) {
        return proxy(ServerConnection.class, (mock, method, args) -> switch (method.getName()) {
            case "getPlayer" -> connection.player;
            case "sendPluginMessage" -> {
                messages.add(new String((byte[])args[1], StandardCharsets.US_ASCII));
                yield true;
            }
            default -> throw new UnsupportedOperationException(method.getName());
        });
    }

    private static void control(CentralPackPlugin plugin, com.velocitypowered.api.proxy.messages.ChannelMessageSource source,
                                Connection connection, String message) throws Exception {
        var event = new PluginMessageEvent(source, connection.player, MinecraftChannelIdentifier.from("dunerealms:pack_control"),
            message.getBytes(StandardCharsets.US_ASCII));
        dispatch(plugin, event);
        assertFalse(event.getResult().isAllowed());
    }

    private CentralPackPlugin initializedPlugin() throws Exception {
        Files.writeString(directory.resolve("pack.properties"),
            "url=https://www.dunerealms.com/downloads/DuneRealms-Central-v2.zip\nsha1=" + "1".repeat(40) + "\ndeduplicate-material-packs=true\n");
        var pack = proxy(ResourcePackInfo.class, (mock, method, args) -> method.getName().equals("getHash") ? java.util.HexFormat.of().parseHex("1".repeat(40)) : null);
        var builder = proxy(ResourcePackInfo.Builder.class, (mock, method, args) ->
            method.getName().equals("build") ? pack : mock);
        var registrar = proxy(ChannelRegistrar.class, (mock, method, args) -> null);
        var server = proxy(ProxyServer.class, (mock, method, args) -> method.getName().equals("getChannelRegistrar") ? registrar : builder);
        var log = proxy(Logger.class, (mock, method, args) -> null);
        var plugin = new CentralPackPlugin(server, log, directory);
        dispatch(plugin, new ProxyInitializeEvent());
        return plugin;
    }

    private static void dispatch(CentralPackPlugin plugin, Object event) throws Exception {
        for (var method : CentralPackPlugin.class.getDeclaredMethods())
            if (method.isAnnotationPresent(Subscribe.class) && method.getParameterTypes()[0].isInstance(event))
                method.invoke(plugin, event);
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static final class Connection {
        final UUID id;
        final Player player;
        int attempts;
        int offers;
        boolean failOnce;
        ServerConnection backend;

        Connection(UUID id) {
            this.id = id;
            this.player = proxy(Player.class, (mock, method, args) -> switch (method.getName()) {
                case "isActive" -> true;
                case "getUniqueId" -> this.id;
                case "getCurrentServer" -> Optional.ofNullable(backend);
                case "equals" -> mock == args[0];
                case "hashCode" -> System.identityHashCode(mock);
                case "sendResourcePackOffer" -> {
                    attempts++;
                    if (failOnce) {
                        failOnce = false;
                        throw new IllegalStateException("fixture queue failure");
                    }
                    offers++;
                    yield null;
                }
                default -> throw new UnsupportedOperationException(method.getName());
            });
        }
    }
}
