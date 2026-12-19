package com.xg7plugins.modules.cache;

import com.google.gson.Gson;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.services.cooldown.CooldownService;
import com.xg7plugins.api.server.NetworkMessenger;
import com.xg7plugins.modules.cache.impl.CaffeineCache;
import com.xg7plugins.modules.cache.impl.RedisCache;
import com.xg7plugins.modules.cache.network.RedisNetworkMessenger;
import lombok.Getter;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Entry point for the Cache module, bundling Caffeine and Redis (Jedis) support.
 */
@Getter
public class CacheModule implements Module, NetworkMessenger {

    public static final String ID = "cache";

    private JedisPool pool;
    private RedisConfig redisConfiguration = RedisConfig.disabled();

    private final Gson gson = new Gson();

    private final Map<PluginKey, Cache<?, ?>> caches = new ConcurrentHashMap<>();
    private final RedisNetworkMessenger redisNetworkMessenger = new RedisNetworkMessenger(() -> pool, () -> redisConfiguration);

    public CooldownService getCooldownService() {
        return CorePlugin.get().getService(CooldownService.class);
    }

    /**
     * Local cache storage using Caffeine cache implementation
     */

    @Override
    public String getId() {
        return ID;
    }

    public static CacheModule get() {
        return CorePlugin.get().getModule(CacheModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    @SuppressWarnings("unchecked")
    public <K, V> Cache<K, V> create(Plugin plugin, String name, CacheOptions options) {
        PluginKey key = PluginKey.of(plugin, name);

        return (Cache<K, V>) caches.computeIfAbsent(key, k -> {
            if (isRedisConnected() && !options.isLocalOnly()) {
                return new RedisCache<>(k, gson, () -> pool, () -> redisConfiguration, options);
            }
            return new CaffeineCache<>(k, options);
        });
    }

    public void configureRedis(RedisConfig config) {
        redisConfiguration = config;
        connectRedis();
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "Loading cache module...");
    }

    @Override
    public void onEnable(CorePlugin core) throws Exception {
        ReloadCause.registerGlobalCause(new ReloadCause(ID));
        core.getPluginLogger().info("load", "Cache module enabled.");
    }

    @Override
    public void onDisable(CorePlugin core) {
        core.getPluginLogger().info("info", "Cache module disabled.");
        disconnectRedis();
        redisNetworkMessenger.shutdown();
    }

    public NetworkMessenger getNetworkMessenger() {
        return this;
    }

    @Override
    public boolean isAvailable() {
        return isRedisConnected();
    }

    @Override
    public void publish(String channel, String payload) {
        if (!isAvailable()) return;
        redisNetworkMessenger.publish(channel, payload);
    }

    @Override
    public void subscribe(String channel, Consumer<String> listener) {
        redisNetworkMessenger.subscribe(channel, listener);
    }

    @Override
    public void unsubscribe(String channel) {
        redisNetworkMessenger.unsubscribe(channel);
    }

    @Override
    public void shutdown() {
        redisNetworkMessenger.shutdown();
    }

    public boolean isRedisConnected() {
        return pool != null && !pool.isClosed();
    }

    private void connectRedis() {
        disconnectRedis();

        if (!redisConfiguration.isValid()) return;

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMinIdle(redisConfiguration.getMinIdleConnections());
        poolConfig.setMaxIdle(redisConfiguration.getMaxIdleConnections());
        poolConfig.setMaxTotal(redisConfiguration.getMaxConnections());
        poolConfig.setMaxWait(Duration.ofMillis(redisConfiguration.getMaxWaitTime()));

        String password = (redisConfiguration.getPassword() == null || redisConfiguration.getPassword().isEmpty())
                ? null
                : redisConfiguration.getPassword();

        if (redisConfiguration.isUserAuthEnabled() && redisConfiguration.getUsername() != null && !redisConfiguration.getUsername().isEmpty()) {
            this.pool = new JedisPool(
                    poolConfig,
                    redisConfiguration.getHost(),
                    redisConfiguration.getPort(),
                    redisConfiguration.getTimeoutMillis(),
                    redisConfiguration.getUsername(),
                    password,
                    redisConfiguration.getDatabase(),
                    redisConfiguration.isSsl()
            );
        } else {
            this.pool = new JedisPool(
                    poolConfig,
                    redisConfiguration.getHost(),
                    redisConfiguration.getPort(),
                    redisConfiguration.getTimeoutMillis(),
                    password,
                    redisConfiguration.getDatabase(),
                    redisConfiguration.isSsl()
            );
        }
        redisNetworkMessenger.refresh();
    }

    private void disconnectRedis() {
        redisNetworkMessenger.stopSessions();
        if (pool != null) {
            if (!pool.isClosed()) pool.close();
            pool = null;
        }
    }

    @Override
    public void onReload(CorePlugin core, ReloadCause cause) {
        if (cause != null && !cause.equals(ID) && !cause.equals(ReloadCause.MODULES)) return;

        core.getPluginLogger().info("reload", "Reloading cache module...");
    }
}
