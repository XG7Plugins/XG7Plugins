package com.xg7plugins.modules.cache;

import com.google.gson.Gson;
import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.modules.cache.impl.RedisCache;
import com.xg7plugins.modules.cache.network.RedisNetworkMessenger;
import org.jetbrains.annotations.NotNull;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.time.Duration;
import java.util.Arrays;

public final class RedisBackend {

    private volatile Object pool;
    private volatile RedisNetworkMessenger messenger;
    private volatile RedisConfig configuration = RedisConfig.disabled();

    public boolean isConnected() {
        Object p = pool;
        if (p == null) return false;
        try {
            return !(Boolean) p.getClass().getMethod("isClosed").invoke(p);
        } catch (Exception e) {
            return false;
        }
    }

    RedisConfig getConfiguration() {
        return configuration;
    }

    public void configure(RedisConfig config) {
        this.configuration = config != null ? config : RedisConfig.disabled();
        disconnect();
        if (!this.configuration.isValid()) return;

        ensureJedisLoaded();

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMinIdle(configuration.getMinIdleConnections());
        poolConfig.setMaxIdle(configuration.getMaxIdleConnections());
        poolConfig.setMaxTotal(configuration.getMaxConnections());
        poolConfig.setMaxWait(Duration.ofMillis(configuration.getMaxWaitTime()));

        this.pool = getNewPool(poolConfig);

        RedisNetworkMessenger m = messenger;
        if (m == null) {
            m = new RedisNetworkMessenger(() -> (JedisPool) pool, () -> configuration);
            messenger = m;
        }
        m.refresh();
    }

    private @NotNull JedisPool getNewPool(JedisPoolConfig poolConfig) {
        String password = (configuration.getPassword() == null || configuration.getPassword().isEmpty())
                ? null
                : configuration.getPassword();

        JedisPool newPool;
        if (configuration.isUserAuthEnabled() && configuration.getUsername() != null && !configuration.getUsername().isEmpty()) {
            newPool = new JedisPool(
                    poolConfig,
                    configuration.getHost(),
                    configuration.getPort(),
                    configuration.getTimeoutMillis(),
                    configuration.getUsername(),
                    password,
                    configuration.getDatabase(),
                    configuration.isSsl()
            );
        } else {
            newPool = new JedisPool(
                    poolConfig,
                    configuration.getHost(),
                    configuration.getPort(),
                    configuration.getTimeoutMillis(),
                    password,
                    configuration.getDatabase(),
                    configuration.isSsl()
            );
        }
        return newPool;
    }

    public void disconnect() {
        RedisNetworkMessenger m = messenger;
        if (m != null) m.stopSessions();

        Object p = pool;
        if (p != null) {
            try {
                if (!(Boolean) p.getClass().getMethod("isClosed").invoke(p)) {
                    p.getClass().getMethod("close").invoke(p);
                }
            } catch (Exception ignored) {
            }
            pool = null;
        }
    }

    public void shutdown() {
        disconnect();
        RedisNetworkMessenger m = messenger;
        if (m != null) {
            m.shutdown();
            messenger = null;
        }
    }

    public void refreshMessenger() {
        RedisNetworkMessenger m = messenger;
        if (m != null) m.refresh();
    }

    public <K, V> Cache<K, V> createCache(PluginKey key, Gson gson, CacheOptions options) {
        return new RedisCache<>(
                key,
                gson,
                () -> (JedisPool) pool,
                () -> configuration,
                options
        );
    }

    private static void ensureJedisLoaded() {
        if (ReflectionClass.exists("redis.clients.jedis.Jedis")) return;
        if (!CorePlugin.isInitialized()) return;

        LibraryDependency jedis = LibraryDependency.ofClass(
                "jedis",
                "https://repo1.maven.org/maven2/redis/clients/jedis/5.2.0/jedis-5.2.0.jar",
                "redis.clients.jedis.Jedis",
                true
        );
        LibraryDependency commonsPool = LibraryDependency.ofClass(
                "commons-pool2",
                "https://repo1.maven.org/maven2/org/apache/commons/commons-pool2/2.12.0/commons-pool2-2.12.0.jar",
                "org.apache.commons.pool2.impl.GenericObjectPoolConfig",
                true
        );

        CorePlugin.get().getDependencyManager().loadLibraries(
                CorePlugin.get().getHost(),
                Arrays.asList(jedis, commonsPool)
        );
    }

    public static RedisBackend create() {
        ensureJedisLoaded();
        return new RedisBackend();
    }
}
