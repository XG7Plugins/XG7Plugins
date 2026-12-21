package com.xg7plugins.folia.platform;

import com.xg7plugins.api.platform.PlatformType;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.folia.scheduler.FoliaPlatformScheduler;
import com.xg7plugins.folia.utils.FoliaMetrics;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class FoliaPlatform extends BukkitPlatform {

    private final FoliaPlatformScheduler foliaScheduler = new FoliaPlatformScheduler(this);

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.FOLIA;
    }

    @Override
    public FoliaPlatformScheduler getScheduler() {
        return foliaScheduler;
    }

    @Override
    public void initialize(CorePlugin plugin) {
        super.initialize(plugin);
        plugin.getTaskManager().setPlatformScheduler(foliaScheduler);
    }

    @Override
    public void onPluginLoad(Plugin plugin) {
        plugin.getPluginLogger().info("load", "Loading metrics...");
        FoliaMetrics.load(plugin.getHandle(JavaPlugin.class), plugin.getMetadata().metricsId());
    }
}
