package com.xg7plugins;


import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.impl.TaskCommand;
import com.xg7plugins.api.command.impl.VariableCommand;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.PluginMetadata;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.modules.cache.CacheModule;
import com.xg7plugins.modules.config.ConfigModule;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.json.JsonModule;
import com.xg7plugins.modules.lang.LangModule;
import com.xg7plugins.modules.nms.NMSModule;
import com.xg7plugins.spigot.command.BukkitRootCommandListener;
import com.xg7plugins.spigot.plugin.SpigotPlugin;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;

@Getter
public final class SevenCore extends SpigotPlugin {

    @Getter(AccessLevel.NONE)
    private final SevenCoreMetadata metadata = new SevenCoreMetadata();

    @Override
    public String id() {
        return "7Core";
    }

    @Override
    public PluginMetadata getMetadata() {
        return metadata;
    }


    @Override
    public void onPluginPreload() {
        pluginLogger.info("test", "onPluginPreload");
    }

    @Override
    public void onPluginLoad() {
        pluginLogger.info("test", "onPluginLoad");

        pluginLogger.info("test", "Registering scheduled test task executors...");
        platform.getCore().getTaskManager().registerExecutor("test", Executors.newSingleThreadExecutor());
    }

    @Override
    public void onPluginEnable() {
        pluginLogger.info("test", "onPluginEnable");

        pluginLogger.info("test", "Registering scheduled test tasks...");
        CorePlugin.get().getTaskManager().registerTimerTasks(this, new SchedulerTestTask());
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
    public List<Listener> loadEventListeners() {
        return Arrays.asList(new TestListener(), new BukkitRootCommandListener(this, () -> true));
    }

    @Override
    public Set<Module> getRequiredModules() {
        return new java.util.LinkedHashSet<>(Arrays.asList(new CacheModule(), new ConfigModule(), new DatabaseModule(), new JsonModule(), new LangModule()));
    }

    @Override
    public Set<Module> getSoftModules() {
        return java.util.Collections.singleton(new NMSModule());
    }

    @Override
    public List<Command> loadCommands() {
        return Arrays.asList(
                new TestCommand(CacheModule.get().getManager())
        );
    }

}