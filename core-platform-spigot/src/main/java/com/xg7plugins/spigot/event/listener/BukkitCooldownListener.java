package com.xg7plugins.spigot.event.listener;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.event.EventPriority;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.cooldown.CooldownService;
import com.xg7plugins.spigot.actor.BukkitPlatformPlayer;
import lombok.AllArgsConstructor;
import org.bukkit.event.player.PlayerQuitEvent;

@AllArgsConstructor
public class BukkitCooldownListener implements Listener {

    private final Platform platform;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (platform.getCore() == null) return;

        CooldownService cooldownService = platform.getCore().getService(CooldownService.class);
        if (cooldownService == null) return;

        PlatformPlayer actor = BukkitPlatformPlayer.of(event.getPlayer());

        for (Plugin plugin : platform.getCore().getPlugins().values()) {
            cooldownService.clearFor(plugin, actor);
        }
    }

}
