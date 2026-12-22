package com.xg7plugins.modules.cache;

import com.google.gson.Gson;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.cooldown.CooldownService;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import com.xg7plugins.modules.cache.impl.CaffeineCache;
import lombok.Getter;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Getter
public class CacheManager {

    private RedisConfig redisConfiguration = RedisConfig.disabled();

    private volatile Gson gson;

    private final Map<PluginKey, Cache<?, ?>> caches = new ConcurrentHashMap<>();

    private volatile ReflectionObject redisBackend;

    public CooldownService getCooldownService() {
        return CorePlugin.get().getService(CooldownService.class);
    }

    public CompletableFuture<Void> clearAll() {
        return CompletableFuture.runAsync(() -> caches.values().forEach(c -> c.clear().join()));
    }

    @SuppressWarnings("unchecked")
    public <K, V> Cache<K, V> create(Plugin plugin, String name, CacheOptions options) {
        PluginKey key = PluginKey.of(plugin, name);

        return (Cache<K, V>) caches.computeIfAbsent(key, k -> {
            if (isRedisConnected() && !options.isLocalOnly()) return createRedisCache(k, options);
            return new CaffeineCache<>(k, options);
        });
    }

    public void configureRedis(RedisConfig config) {
        this.redisConfiguration = config != null ? config : RedisConfig.disabled();

        if (!this.redisConfiguration.isValid()) return;

        if (this.redisBackend == null) {
            this.redisBackend = ReflectionClass.of("com.xg7plugins.modules.cache.RedisBackend")
                    .getMethod("create")
                    .invokeToRObject();
        }

        this.redisBackend.getMethod("configure").invoke(this.redisConfiguration);
    }

    public boolean isRedisConnected() {
        ReflectionObject backend = redisBackend;
        if (backend == null) return false;
        return backend.getMethod("isConnected").invoke();
    }

    public void shutdown() {
        ReflectionObject backend = redisBackend;
        if (backend != null) {
            backend.getMethod("shutdown").invoke();
            redisBackend = null;
        }
        caches.clear();
    }

    private <K, V> Cache<K, V> createRedisCache(PluginKey key, CacheOptions options) {

        if (this.gson == null) {
            synchronized (this) {
                if (gson == null) this.gson = new Gson();
            }
        }

        if (redisBackend == null) throw new IllegalStateException("Redis backend not initialized");
        return redisBackend.getMethod("createCache", PluginKey.class, Gson.class, CacheOptions.class)
                .invoke(key, this.gson, options);
    }
}
