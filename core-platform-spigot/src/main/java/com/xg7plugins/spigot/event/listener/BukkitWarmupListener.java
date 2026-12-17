package com.xg7plugins.spigot.event.listener;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.event.EventPriority;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.countdown.command.warmup.WarmupProcessor;
import com.xg7plugins.spigot.actor.BukkitPlatformPlayer;
import lombok.AllArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@AllArgsConstructor
public class BukkitWarmupListener implements Listener {

    private final Platform platform;

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        PlatformPlayer actor = BukkitPlatformPlayer.of(event.getPlayer());
        dispatch(actor, WarmupProcessor::cancelOnMove);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        PlatformPlayer actor = BukkitPlatformPlayer.of((Player) event.getEntity());
        dispatch(actor, WarmupProcessor::cancelOnDamage);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        PlatformPlayer actor = BukkitPlatformPlayer.of(event.getPlayer());
        dispatch(actor, WarmupProcessor::cancelAllFor);
    }

    private void dispatch(PlatformPlayer actor, WarmupAction action) {
        if (platform.getCore() == null) return;

        for (Plugin plugin : platform.getCore().getPlugins().values()) {
            CommandManager manager = plugin.getCommandManager();
            if (manager == null) continue;

            CommandProcessor processor = manager.getExecutionProcessors().get(WarmupProcessor.class);
            if (processor instanceof WarmupProcessor) {
                action.cancel((WarmupProcessor) processor, plugin, actor);
            }
        }
    }

    @FunctionalInterface
    private interface WarmupAction {
        void cancel(WarmupProcessor controller, Plugin plugin, PlatformPlayer player);
    }
}
