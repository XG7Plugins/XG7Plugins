package com.xg7plugins.api.plugin;

import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.dependency.PluginDependency;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.tasks.ScheduledTask;
import com.xg7plugins.api.utils.PluginLogger;

import java.io.File;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public interface Plugin {

    String id();
    PluginMetadata getMetadata();

    Platform getPlatform();
    Object getHandle();
    PluginLogger getPluginLogger();

    File getDataFolder();
    InputStream getResource(String name);
    void saveResource(String path, boolean replace);

    CommandManager getCommandManager();

    void setPluginEnabled(boolean enabled);
    boolean isPluginEnabled();

    default void onPluginPreload() {};
    default void onPluginLoad() {};
    default void onPluginEnable() {};
    default void onPluginReload(ReloadCause cause) {};
    default void onPluginDisable() {};

    default List<Listener> loadEventListeners() {
        return Collections.emptyList();
    }
    default List<Command> loadCommands() {
        return Collections.emptyList();
    }

    default String getPrefix() {
        return getMetadata().defaultPrefix();
    }

    default <T> T getHandle(Class<T> type) {
        return type.cast(getHandle());
    }

    default Set<ReloadCause> getCustomReloadCauses() {
        return Collections.emptySet();
    }

    default Set<ScheduledTask> getScheduledTasks() {
        if (!CorePlugin.isInitialized()) return Collections.emptySet();
        return CorePlugin.get().getTaskManager().getScheduledTasks(this);
    }

    default Set<Module> getRequiredModules() throws ClassNotFoundException {
        return Collections.emptySet();
    }
    default Set<Module> getSoftModules() {
        return Collections.emptySet();
    }
    default List<LibraryDependency> getLibraryDependencies() {
        return Collections.emptyList();
    }
    default List<PluginDependency> getPluginDependencies() {
        return Collections.emptyList();
    }

    default boolean isCore() {
        if (!CorePlugin.isInitialized()) return false;
        return CorePlugin.get().isHost(this);
    }

    //TODO: The rest implementations

}
