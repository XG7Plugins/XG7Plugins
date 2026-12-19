package com.xg7plugins.spigot.event.conditions;

import com.xg7plugins.api.event.EventCondition;
import com.xg7plugins.api.event.RegisteredHandler;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.hooks.ConfiguredHandler;
import com.xg7plugins.modules.config.hooks.OnlyInEnabledWorlds;
import org.bukkit.entity.Entity;
import org.bukkit.event.block.BlockEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.world.WorldEvent;

import java.util.Collections;
import java.util.List;

public class ConfigEventCondition implements EventCondition {

    @Override
    public boolean canExecute(RegisteredHandler handler, Object event) {
        ConfiguredHandler configured = handler.getAnnotation(ConfiguredHandler.class);
        OnlyInEnabledWorlds onlyInWorld = handler.getAnnotation(OnlyInEnabledWorlds.class);

        if (onlyInWorld == null && configured == null || !configured.runOnlyOnEnabledWorlds()) return true;

        String worldName = worldName(event);
        if (worldName == null) return true;

        String configName = "config";
        String path = "enabled-worlds";

        if (onlyInWorld != null) {
            configName = onlyInWorld.configName();
            path = onlyInWorld.path();
        }

        ConfigFile config = ConfigManager.of(handler.getPlugin()).getConfig(configName);
        if (config == null) return false;

        List<String> enabledWorlds = config.root().getList(path, String.class).orElse(Collections.emptyList());
        return enabledWorlds.contains(worldName);
    }

    private String worldName(Object event) {
        if (event instanceof PlayerEvent) {
            return ((PlayerEvent) event).getPlayer().getWorld().getName();
        }
        if (event instanceof EntityEvent) {
            return ((EntityEvent) event).getEntity().getWorld().getName();
        }
        if (event instanceof WorldEvent) {
            return ((WorldEvent) event).getWorld().getName();
        }
        if (event instanceof BlockEvent) {
            return ((BlockEvent) event).getBlock().getWorld().getName();
        }
        if (event instanceof InventoryInteractEvent) {
            return ((InventoryInteractEvent) event).getWhoClicked().getWorld().getName();
        }
        return null;
    }
}
