package com.xg7plugins.folia.utils;

import com.xg7plugins.spigot.utils.BukkitMetrics;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class FoliaMetrics {

    public static BukkitMetrics load(JavaPlugin plugin, int serviceId) {
        return BukkitMetrics.loadBukkitMetrics(plugin, serviceId, submitDataTask ->
                Bukkit.getGlobalRegionScheduler().run(plugin, t -> submitDataTask.run()));
    }
}
