package com.xg7plugins.spigot.event.listener;

import com.xg7plugins.api.event.EventPriority;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerPreLoginEvent;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.spigot.actor.BukkitPlayerRegistry;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import lombok.AllArgsConstructor;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@AllArgsConstructor
public class BukkitConnectionListener implements Listener {

    private final BukkitPlatform platform;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        platform.getPlayerRegistry().handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        platform.getPlayerRegistry().handleQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent nativeEvent) {
        PlatformPlayerPreLoginEvent event = new PlatformPlayerPreLoginEvent(
                nativeEvent.getUniqueId(),
                nativeEvent.getName()
        );
        platform.getEventBus().callEvent(event);

        if (!event.isAllowed()) nativeEvent.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, event.getDisallowReason());
        else nativeEvent.allow();

    }

}
