package com.xg7plugins.api.module;

import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.dependency.PluginDependency;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.ReloadCause;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

public interface Module {

    String getId();

    default Set<String> getRequiredDependencies() {
        return Collections.emptySet();
    }
    default Set<String> getSoftDependencies() {
        return Collections.emptySet();
    }
    default List<LibraryDependency> getLibraryDependencies() {
        return Collections.emptyList();
    }
    default List<PluginDependency> getPluginDependencies() {
        return Collections.emptyList();
    }

    default boolean canBeEnabled(CorePlugin core) {
        return true;
    }

    default void onLoad(CorePlugin core) {}

    void onEnable(CorePlugin core) throws Exception;

    default void onDisable(CorePlugin core) {}

    default void onReload(CorePlugin core, ReloadCause cause) {}

    default Map<String, ExecutorService> getExecutors() {
        return Collections.emptyMap();
    }

    default List<Object> getScheduledTasks() {
        return Collections.emptyList();
    }

    default List<Listener> getListeners() {
        return Collections.emptyList();
    }

    default List<Command> getCommands() {
        return Collections.emptyList();
    }

    default List<ReloadCause> reloadCauses() {
        return Collections.emptyList();
    }

}