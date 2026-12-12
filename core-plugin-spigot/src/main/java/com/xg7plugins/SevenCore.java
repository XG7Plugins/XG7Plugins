package com.xg7plugins;


import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginDescription;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.List;

public final class SevenCore extends JavaPlugin implements Plugin {

    @Getter
    @Setter
    private volatile boolean pluginEnabled = true;

    private final BukkitPlatform platform = new BukkitPlatform();
    private final PluginLogger logger = new PluginLogger(this, Bukkit.getLogger());

    private final SevenCoreDescription description = new SevenCoreDescription();

    @Override
    public String name() {
        return "SevenCore";
    }

    @Override
    public PluginDescription description() {
        return description;
    }

    @Override
    public Platform getPlatform() {
        return platform;
    }

    @Override
    public Object getHandle() {
        return this;
    }

    @Override
    public PluginLogger getPluginLogger() {
        return logger;
    }

    @Override
    public void onPluginPreload() {
        logger.info("test", "onPluginPreload");
    }

    @Override
    public void onPluginLoad() {
        logger.info("test", "onPluginLoad");
    }

    @Override
    public void onPluginEnable() {
        logger.info("test", "onPluginEnable");
    }

    @Override
    public void onPluginReload(ReloadCause cause) {
        logger.info("test", "onPluginReload: " + (cause != null ? cause.getName() : "null"));
    }

    @Override
    public void onPluginDisable() {
        logger.info("test", "onPluginDisable");
    }

    @Override
    public void onLoad() {
        if (!CorePlugin.isInitialized()) {
            CorePlugin.initialize(platform, this);
        }
        CorePlugin.get().loadPlugin(this);
    }


    @Override
    public void onEnable() {
        CorePlugin.get().enablePlugin(this);
    }

    @Override
    public void onDisable() {
        if (CorePlugin.isInitialized()) {
            CorePlugin.get().disablePlugin(this);
            CorePlugin.shutdown(this);
        }
    }

    @Override
    public List<Listener> loadEventListeners() {
        return Collections.singletonList(new TestListener());
    }
}