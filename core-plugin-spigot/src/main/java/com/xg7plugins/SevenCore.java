package com.xg7plugins;


import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.PluginDescription;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.spigot.command.BukkitRootCommandListener;
import com.xg7plugins.spigot.event.listener.BukkitConnectionListener;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Getter

public final class SevenCore extends JavaPlugin implements Plugin {

    @Setter
    private volatile boolean pluginEnabled = true;

    private final BukkitPlatform platform = new BukkitPlatform();
    private final PluginLogger pluginLogger = new PluginLogger(this, Bukkit.getLogger());
    private final CommandManager commandManager = new CommandManager(this);

    @Getter(AccessLevel.NONE)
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
    public Object getHandle() {
        return this;
    }

    @Override
    public void onPluginPreload() {
        pluginLogger.info("test", "onPluginPreload");
    }

    @Override
    public void onPluginLoad() {
        pluginLogger.info("test", "onPluginLoad");
    }

    @Override
    public void onPluginEnable() {
        pluginLogger.info("test", "onPluginEnable");
    }

    @Override
    public void onPluginReload(ReloadCause cause) {
        pluginLogger.info("test", "onPluginReload: " + (cause != null ? cause.getName() : "null"));
    }

    @Override
    public void onPluginDisable() {
        pluginLogger.info("test", "onPluginDisable");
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
        return Arrays.asList(new TestListener(), new BukkitRootCommandListener(this, () -> true));
    }

    @Override
    public List<Command> loadCommands() {
        return Arrays.asList(new TestCommand());
    }
}