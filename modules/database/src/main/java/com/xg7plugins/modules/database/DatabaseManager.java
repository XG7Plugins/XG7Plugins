package com.xg7plugins.modules.database;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.cache.Cache;
import com.xg7plugins.modules.cache.CacheManager;
import com.xg7plugins.modules.cache.CacheModule;
import com.xg7plugins.modules.cache.CacheOptions;
import com.xg7plugins.modules.database.connector.Connector;
import com.xg7plugins.modules.database.connector.ConnectorRegistry;
import com.xg7plugins.modules.database.connector.connectors.H2Connector;
import com.xg7plugins.modules.database.connector.connectors.MariaDBConnector;
import com.xg7plugins.modules.database.connector.connectors.MySQLConnector;
import com.xg7plugins.modules.database.connector.connectors.SQLiteConnector;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.Table;
import com.xg7plugins.modules.database.processor.DatabaseProcessor;
import com.xg7plugins.modules.database.processor.TableCreator;
import com.xg7plugins.modules.database.repository.Repository;
import com.xg7plugins.modules.database.repository.RepositoryManager;
import com.xg7plugins.modules.database.task.DatabaseKeepAlive;
import lombok.Getter;
import lombok.Setter;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class DatabaseManager {

    private final DatabaseProcessor processor = new DatabaseProcessor(this);
    private final RepositoryManager repositoryManager = new RepositoryManager();
    private final TableCreator tableCreator = new TableCreator(this);
    private final ConnectorRegistry connectorRegistry;

    private final Map<String, DatabaseConfig> pluginConfigs = new ConcurrentHashMap<>();
    private final Map<String, Plugin> connectedPlugins = new ConcurrentHashMap<>();
    private final Map<String, List<Class<? extends Entity<?>>>> pluginEntities = new ConcurrentHashMap<>();

    @Setter
    private volatile Cache<EntityCacheKey, Entity<?>> cachedEntities;

    @Setter
    private volatile CacheManager cacheManager;

    @Setter
    private volatile Time cacheExpires = Time.minutes(30);

    @Setter
    private volatile DatabasePoolConfig poolConfig = DatabasePoolConfig.defaults();

    public DatabaseManager() {
        connectorRegistry = new ConnectorRegistry();
        connectorRegistry.registerConnector(new SQLiteConnector());
        connectorRegistry.registerConnector(new H2Connector());
        connectorRegistry.registerConnector(new MySQLConnector());
        connectorRegistry.registerConnector(new MariaDBConnector());

        initCache(Time.minutes(30));
    }

    public void initCache(Time entityExpires) {
        cacheExpires = entityExpires == null ? Time.minutes(30) : entityExpires;
        cachedEntities = null;
    }

    private Cache<EntityCacheKey, Entity<?>> cache(Plugin plugin) {
        Cache<EntityCacheKey, Entity<?>> current = cachedEntities;
        if (current != null) return current;

        synchronized (this) {
            if (cachedEntities != null) return cachedEntities;

            Plugin cachePlugin = null;
            if (CorePlugin.isInitialized()) cachePlugin = CorePlugin.get().getHost();
            if (cachePlugin == null) cachePlugin = plugin;
            if (cachePlugin == null && !connectedPlugins.isEmpty()) cachePlugin = connectedPlugins.values().iterator().next();
            if (cachePlugin == null) return null;

            CacheManager cache = cacheManager;
            if (cache == null && CorePlugin.isInitialized()) {
                cache = CacheModule.get().getManager();
            }
            if (cache == null) cache = new CacheManager();

            Time expires = cacheExpires;
            if (expires == null) expires = poolConfig == null ? null : poolConfig.getCacheExpires();
            if (expires == null) expires = Time.minutes(30);

            cachedEntities = cache.create(
                    cachePlugin,
                    "database-entities",
                    CacheOptions.builder()
                            .expireTime(expires)
                            .localOnly(false)
                            .build()
            );
            return cachedEntities;
        }
    }

    @SafeVarargs
    public final void connectPlugin(Plugin plugin, DatabaseConfig config, Class<? extends Entity<?>>... entityClasses) {
        if (plugin == null || config == null) return;

        pluginConfigs.put(plugin.id(), config);
        Class<? extends Entity<?>>[] finalEntities = entityClasses == null ? new Class[0] : entityClasses;
        pluginEntities.put(plugin.id(), Arrays.asList(finalEntities));

        PluginLogger logger = plugin.getPluginLogger();
        logger.info("database", "Connecting " + plugin.id() + " to database...");

        if (!config.isValid()) {
            logger.severe("Connection aborted! Invalid database configuration for plugin " + plugin.id() + "!");
            return;
        }

        Connector connector = connectorRegistry.getConnector(config.getType());
        if (connector == null) {
            logger.severe("Connection aborted! Connection type not found: " + config.getType());
            return;
        }

        if (!config.getType().isDriverLoaded() && CorePlugin.isInitialized()) {
            LibraryDependency driver = config.getType().toDependency();
            CorePlugin.get().getDependencyManager().loadLibraries(plugin, Collections.singletonList(driver));
        }

        try {
            connector.connect(plugin, config, poolConfig);

            connectedPlugins.put(plugin.id(), plugin);
            if (config.getType() == ConnectionType.SQLITE) startKeepAliveTask();
            logger.info("database", "Successfully connected to database!");
            logger.info("database", "Checking tables...");

            Arrays.stream(finalEntities).forEach(entityClass -> tableCreator.createTableOf(plugin, entityClass));
        } catch (Exception e) {
            logger.severe("Connection aborted! Error connecting with database type: " + config.getType(), e);
        }

    }

    @SafeVarargs
    public final void connectPlugin(Plugin plugin, Class<? extends Entity<?>>... entityClasses) {
        if (plugin == null) return;
        DatabaseConfig config = pluginConfigs.get(plugin.id());
        connectPlugin(plugin, config != null ? config : DatabaseConfig.sqlite(), entityClasses);
    }

    public DatabaseConfig getConfig(Plugin plugin) {
        if (plugin == null) return null;
        return pluginConfigs.get(plugin.id());
    }

    public void configurePlugin(Plugin plugin, DatabaseConfig config) {
        if (plugin == null || config == null) return;
        pluginConfigs.put(plugin.id(), config);
    }

    public Connection getConnection(Plugin plugin) throws Exception {
        if (plugin == null) return null;
        DatabaseConfig config = pluginConfigs.get(plugin.id());
        if (config == null) return null;

        Connector connector = connectorRegistry.getConnector(config.getType());
        if (connector == null) return null;

        return connector.getConnection(plugin);
    }

    public void releaseConnection(Plugin plugin, Connection connection) {
        if (connection == null) return;

        DatabaseConfig config = plugin == null ? null : pluginConfigs.get(plugin.id());
        boolean pooled = config == null || config.getType() != ConnectionType.SQLITE;
        if (!pooled) return;

        try {
            if (!connection.isClosed()) connection.close();
        } catch (SQLException ignored) {
        }
    }

    public void disconnectPlugin(Plugin plugin) {
        if (plugin == null) return;

        DatabaseConfig config = pluginConfigs.get(plugin.id());
        if (config != null) {
            Connector connector = connectorRegistry.getConnector(config.getType());
            if (connector != null) {
                try {
                    connector.disconnect(plugin);
                } catch (Exception e) {
                    if (plugin.getPluginLogger() != null) {
                        plugin.getPluginLogger().severe("Error while disconnecting database: " + e.getMessage(), e);
                    }
                }
            }
        }

        connectedPlugins.remove(plugin.id());
        if (!hasSQLiteConnection()) stopKeepAliveTask();
        clearCache(plugin);
    }

    public void reloadConnection(Plugin plugin) {
        if (plugin == null) return;

        DatabaseConfig config = pluginConfigs.get(plugin.id());
        if (config == null) return;

        List<Class<? extends Entity<?>>> entities = pluginEntities.get(plugin.id());
        if (entities == null) entities = Collections.emptyList();

        disconnectPlugin(plugin);

        @SuppressWarnings("unchecked")
        Class<? extends Entity<?>>[] array = entities.toArray(new Class[0]);
        connectPlugin(plugin, config, array);
    }

    public void reloadConnections() {
        for (Plugin plugin : new ArrayList<>(connectedPlugins.values())) {
            reloadConnection(plugin);
        }
    }

    public void registerRepositories(List<Repository<?, ?>> repositories) {
        if (repositories == null) return;
        repositories.forEach(repositoryManager::registerRepository);
    }

    public void registerRepository(Repository<?, ?> repository) {
        repositoryManager.registerRepository(repository);
    }

    public void shutdown() {
        for (Plugin plugin : new ArrayList<>(connectedPlugins.values())) {
            try {
                disconnectPlugin(plugin);
            } catch (Exception e) {
                if (plugin != null && plugin.getPluginLogger() != null) {
                    plugin.getPluginLogger().severe("Error while disconnecting database: " + e.getMessage(), e);
                }
            }
        }

        connectedPlugins.clear();
        pluginEntities.clear();
        repositoryManager.clear();
        stopKeepAliveTask();
    }

    public void keepAliveSQLiteConnections() {
        Connector connector = connectorRegistry.getConnector(ConnectionType.SQLITE);
        if (connector == null) return;

        for (Plugin plugin : new ArrayList<>(connectedPlugins.values())) {
            DatabaseConfig config = pluginConfigs.get(plugin.id());
            if (config == null || config.getType() != ConnectionType.SQLITE) continue;

            try {
                Connection connection = connector.getConnection(plugin);
                if (connection == null || connection.isClosed()) continue;
                try (Statement statement = connection.createStatement()) {
                    statement.execute("SELECT 1");
                }
            } catch (Exception e) {
                PluginLogger logger = plugin.getPluginLogger();
                if (logger != null) {
                    logger.severe("Failed to keep SQLite connection alive for plugin " + plugin.id() + ": " + e.getMessage(), e);
                }
            }
        }
    }

    private boolean hasSQLiteConnection() {
        for (Plugin plugin : connectedPlugins.values()) {
            DatabaseConfig config = pluginConfigs.get(plugin.id());
            if (config != null && config.getType() == ConnectionType.SQLITE) return true;
        }
        return false;
    }

    private void startKeepAliveTask() {
        if (!CorePlugin.isInitialized()) return;
        CorePlugin core = CorePlugin.get();
        core.getTaskManager().startTimerTask(core.getHost(), DatabaseKeepAlive.ID);
    }

    private void stopKeepAliveTask() {
        if (!CorePlugin.isInitialized()) return;
        CorePlugin core = CorePlugin.get();
        core.getTaskManager().cancelTimerTask(core.getHost(), DatabaseKeepAlive.ID);
    }

    private String resolveTableName(Class<?> entityClass) {
        Table table = entityClass.getAnnotation(Table.class);
        return (table != null && !table.name().isEmpty())
                ? table.name().toLowerCase(Locale.ROOT)
                : StringCases.toSnakeCase(entityClass.getSimpleName());
    }

    private EntityCacheKey buildKey(Plugin plugin, Class<?> entityClass, Object id) {
        return EntityCacheKey.of(plugin.id(), resolveTableName(entityClass), id);
    }

    public void cacheEntity(Plugin plugin, Class<? extends Entity<?>> entityClass, Object id, Entity<?> entity) {
        Cache<EntityCacheKey, Entity<?>> cache = cache(plugin);
        if (cache != null && plugin != null && entityClass != null && id != null) {
            cache.put(buildKey(plugin, entityClass, id), entity);
        }
    }

    public void cacheEntity(Plugin plugin, Object id, Entity<?> entity) {
        if (entity == null) return;
        @SuppressWarnings("unchecked")
        Class<? extends Entity<?>> entityClass = (Class<? extends Entity<?>>) entity.getClass();
        cacheEntity(plugin, entityClass, id, entity);
    }

    public void unCacheEntity(Plugin plugin, Class<? extends Entity<?>> entityClass, Object id) {
        Cache<EntityCacheKey, Entity<?>> cache = cache(plugin);
        if (cache != null && plugin != null && entityClass != null && id != null) {
            cache.remove(buildKey(plugin, entityClass, id));
        }
    }

    public <T extends Entity<?>> CompletableFuture<T> getCachedEntity(Plugin plugin, Class<T> entityClass, Object id) {
        Cache<EntityCacheKey, Entity<?>> cache = cache(plugin);
        if (cache == null || plugin == null || entityClass == null || id == null) {
            return CompletableFuture.completedFuture(null);
        }
        return cache.get(buildKey(plugin, entityClass, id)).thenApply(entity -> {
            @SuppressWarnings("unchecked")
            T cached = (T) entity;
            return cached;
        });
    }

    public CompletableFuture<Boolean> containsCachedEntity(Plugin plugin, Class<? extends Entity<?>> entityClass, Object id) {
        Cache<EntityCacheKey, Entity<?>> cache = cache(plugin);
        if (cache == null || plugin == null || entityClass == null || id == null) {
            return CompletableFuture.completedFuture(false);
        }
        return cache.containsKey(buildKey(plugin, entityClass, id));
    }

    public <T extends Entity<?>> CompletableFuture<List<T>> getAllCachedEntities(Class<T> entityClass) {
        Cache<EntityCacheKey, Entity<?>> cache = cache(null);
        if (cache == null) return CompletableFuture.completedFuture(Collections.emptyList());

        return cache.asMap().thenApply(map -> {
            List<T> entities = new ArrayList<>();

            for (Entity<?> entity : map.values()) {
                if (entity != null && entityClass.isAssignableFrom(entity.getClass())) {
                    @SuppressWarnings("unchecked")
                    T typed = (T) entity;
                    entities.add(typed);
                }
            }

            return entities;
        });
    }

    public CompletableFuture<Void> clearCache(Plugin plugin) {
        Cache<EntityCacheKey, Entity<?>> cache = cache(plugin);
        if (cache == null || plugin == null) return CompletableFuture.completedFuture(null);

        String pluginId = plugin.id();
        return cache.asMap().thenAccept(map -> {
            for (EntityCacheKey key : new ArrayList<>(map.keySet())) {
                if (key.getPluginId().equals(pluginId)) {
                    cache.remove(key);
                }
            }
        });
    }
}