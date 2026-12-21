package com.xg7plugins.api.platform;

import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.command.CommandRegistrar;
import com.xg7plugins.api.dependency.PlatformPluginHandler;
import com.xg7plugins.api.event.EventBus;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.actor.PlayerRegistry;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.api.server.NetworkMessenger;
import com.xg7plugins.api.server.ServerConnector;
import com.xg7plugins.api.server.ServerInfo;
import com.xg7plugins.api.tasks.PlatformScheduler;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.TextProvider;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Collectors;

public interface Platform {

    PlatformType getPlatformType();
    PlatformAdapter getPlatformAdapter();
    PlatformPluginHandler getPluginHandler();
    MinecraftVersion getMinecraftVersion();

    ServerInfo getServerInfo();
    ServerInfo getDefaultServerInfo();
    void setServerInfo(ServerInfo serverInfo);

    ServerConnector getServerConnector();
    NetworkMessenger getNetworkMessenger();

    CommandRegistrar getCommandRegistrar();
    EventBus getEventBus();
    PlatformScheduler getScheduler();
    TextProvider getTextProvider();
    PlayerRegistry<?> getPlayerRegistry();

    CorePlugin getCore();

    void initialize(CorePlugin plugin);
    void enable();

    default List<Module> requiredModules() throws ClassNotFoundException {
        return Collections.emptyList();
    }

    CommandActor getConsoleActor();
    @NotNull PlatformPlayer getPlayer(Object player);
    PlatformPlayer getPlayer(String name);
    default PlatformPlayer getPlayer(UUID id) {
        return getPlayerRegistry().get(id);
    }

    @NotNull OfflinePlatformPlayer getOfflinePlatformPlayer(Object player);
    @NotNull OfflinePlatformPlayer getOfflinePlatformPlayer(String name);
    @NotNull OfflinePlatformPlayer getOfflinePlatformPlayer(UUID id);

    default void onPluginLoad(Plugin plugin) {}
    default void onPluginEnable(Plugin plugin) {}
    default void onPluginDisable(Plugin plugin) {}

    default Collection<PlatformPlayer> getOnlinePlayers() {
        return getPlayerRegistry().online();
    }

    void broadcastMessage(Text text, boolean processActor);
    default void broadcastMessage(Text text) {
        broadcastMessage(text, false);
    }

    default void broadcastAdmins(Text text, boolean processActor) {
        List<CommandActor> actors = new ArrayList<>();
        actors.add(getConsoleActor());
        actors.addAll(getOnlinePlayers().stream().filter(CommandActor::isOp).collect(Collectors.toSet()));
        actors.forEach(a -> {
            if (processActor && a.isPlayer()) text.processFor(getCore().getHost(), a);
            a.sendMessage(text);
        });
    }

    default void broadcastAdmins(Text text) {
        broadcastAdmins(text, false);
    }

    static Platform getInstance() {
        return CorePlugin.get().getPlatform();
    }

}
