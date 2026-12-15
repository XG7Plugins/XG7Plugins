package com.xg7plugins.api.platform;

import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.command.CommandRegistrar;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.event.EventBus;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.actor.PlayerRegistry;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.scheduler.PlatformScheduler;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.TextProvider;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.UUID;

public interface Platform {

    PlatformType getPlatformType();
    PlatformAdapter getPlatformAdapter();

    CommandRegistrar getCommandRegistrar();
    EventBus getEventBus();
    PlatformScheduler getScheduler();
    TextProvider getTextProvider();
    PlayerRegistry<?> getPlayerRegistry();

    CorePlugin getCore();

    void initialize(CorePlugin plugin);
    void enable();

    CommandActor getConsoleActor();
    PlatformPlayer getPlayer(Object player);
    PlatformPlayer getPlayer(String name);
    default PlatformPlayer getPlayer(UUID id) {
        return getPlayerRegistry().get(id);
    }

    OfflinePlatformPlayer getOfflinePlatformPlayer(Object player);
    @NotNull
    OfflinePlatformPlayer getOfflinePlatformPlayer(String name);
    @NotNull
    OfflinePlatformPlayer getOfflinePlatformPlayer(UUID id);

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

    static Platform getInstance() {
        return CorePlugin.get().getPlatform();
    }

}
