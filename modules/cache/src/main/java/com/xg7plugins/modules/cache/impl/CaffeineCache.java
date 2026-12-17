package com.xg7plugins.modules.cache.impl;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.modules.cache.Cache;
import com.xg7plugins.modules.cache.CacheOptions;
import lombok.Getter;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Getter
public final class CaffeineCache<K,V> implements Cache<K,V> {

    private final PluginKey pluginKey;
    private final com.github.benmanes.caffeine.cache.Cache<K,V> cache;

    public CaffeineCache(PluginKey pluginKey, CacheOptions options) {

        this.pluginKey = pluginKey;

        Caffeine<Object, Object> cacheBuilder = Caffeine.newBuilder();

        if (!options.getExpireTime().isZero()) {
            if (options.isExpireAfterWrite()) cacheBuilder.expireAfterWrite(options.getExpireTime().toMilliseconds(), TimeUnit.MILLISECONDS);
            else cacheBuilder.expireAfterAccess(options.getExpireTime().toMilliseconds(), TimeUnit.MILLISECONDS);

            cache = cacheBuilder.build();

            return;
        }

        throw new RuntimeException("Expire time must be greater than 0");

    }

    @Override
    public CompletableFuture<Void> put(K key, V value) {
        cache.put(key, value);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<V> get(K key) {
        return CompletableFuture.completedFuture(cache.getIfPresent(key));
    }

    @Override
    public CompletableFuture<V> get(K key, Function<? super K, ? extends V> mappingFunction) {
        return CompletableFuture.supplyAsync(() -> cache.get(key, mappingFunction), CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<Void> remove(K key) {
        cache.invalidate(key);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> clear() {
        cache.invalidateAll();
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Boolean> containsKey(K key) {
        return CompletableFuture.completedFuture(cache.asMap().containsKey(key));
    }

    @Override
    public CompletableFuture<Map<K, V>> asMap() {
        return CompletableFuture.completedFuture(cache.asMap());
    }
}
