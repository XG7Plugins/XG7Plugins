package com.xg7plugins.spigot.event.listener;

import com.xg7plugins.api.event.EventPriority;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.spigot.actor.BukkitPlayerRegistry;
import lombok.AllArgsConstructor;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@AllArgsConstructor
public class BukkitConnectionListener implements Listener {

    private final BukkitPlayerRegistry playerRegistry;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        playerRegistry.handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        playerRegistry.handleQuit(event.getPlayer());
    }

}
