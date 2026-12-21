package com.xg7plugins.modules.database;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.modules.database.repository.Repository;
import com.xg7plugins.modules.database.task.DatabaseKeepAlive;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.cache.CacheModule;
import lombok.Getter;

import java.sql.Connection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;

@Getter
public class DatabaseModule implements Module {

    public static final String ID = "database";

    private final DatabaseManager manager = new DatabaseManager();
    private final DatabaseKeepAlive keepAliveTask = new DatabaseKeepAlive(manager);

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public Set<String> getRequiredDependencies() {
        return Collections.singleton(CacheModule.ID);
    }

    @Override
    public List<LibraryDependency> getLibraryDependencies() {
        return Collections.singletonList(LibraryDependency.ofClass(
                "HikariCP",
                "https://repo1.maven.org/maven2/com/zaxxer/HikariCP/4.0.3/HikariCP-4.0.3.jar",
                "com.zaxxer.hikari.HikariDataSource",
                true
        ));
    }

    @Override
    public List<Object> getScheduledTasks() {
        return Collections.singletonList(keepAliveTask);
    }

    @Override
    public Map<String, ExecutorService> getExecutors() {
        return Collections.singletonMap(ID, Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "seven-api-database");
            thread.setDaemon(true);
            return thread;
        }));
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "Loading database module...");
    }

    @Override
    public void onEnable(CorePlugin core) {

        ReloadCause.registerGlobalCause(new ReloadCause(ID));
        manager.setCacheManager(CacheModule.get().getManager());

        core.getPluginLogger().info("load", "Database module enabled.");
    }

    @Override
    public void onDisable(CorePlugin core) {
        manager.shutdown();
        core.getPluginLogger().info("info", "Database module disabled.");
    }

    @Override
    public void onReload(CorePlugin core, ReloadCause cause) {
        if (cause != null && !cause.equals(ReloadCause.MODULES) && !cause.equals(ID)) return;

        core.getPluginLogger().info("reload", "Reloading database module...");
        manager.reloadConnections();
    }

    public void configurePool(DatabasePoolConfig poolConfig) {
        if (poolConfig != null) manager.setPoolConfig(poolConfig);
    }

    public DatabasePoolConfig getPoolConfig() {
        return manager.getPoolConfig();
    }

    public void configure(Plugin plugin, DatabaseConfig config) {
        manager.configurePlugin(plugin, config);
    }

    public DatabaseConfig getConfig(Plugin plugin) {
        return manager.getConfig(plugin);
    }

    @SafeVarargs
    public final void connectPlugin(Plugin plugin, DatabaseConfig config, Class<? extends Entity<?>>... entityClasses) {
        manager.connectPlugin(plugin, config, entityClasses);
    }

    @SafeVarargs
    public final void connectPlugin(Plugin plugin, Class<? extends Entity<?>>... entityClasses) {
        manager.connectPlugin(plugin, entityClasses);
    }

    public void disconnectPlugin(Plugin plugin) {
        manager.disconnectPlugin(plugin);
    }

    public Connection getConnection(Plugin plugin) throws Exception {
        return manager.getConnection(plugin);
    }

    public void registerRepositories(List<Repository<?, ?>> repositories) {
        manager.registerRepositories(repositories);
    }

    public void registerRepository(Repository<?, ?> repository) {
        manager.registerRepository(repository);
    }

    public void reloadConnection(Plugin plugin) {
        manager.reloadConnection(plugin);
    }

    public static DatabaseModule get() {
        return CorePlugin.get().getModule(DatabaseModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    public static DatabaseManager manager() {
        return get().getManager();
    }

    public static Executor databaseExecutor() {
        if (CorePlugin.isInitialized()) {
            ExecutorService executor = CorePlugin.get().getTaskManager().getExecutor(ID);
            if (executor != null) return executor;
        }
        return ForkJoinPool.commonPool();
    }
}
