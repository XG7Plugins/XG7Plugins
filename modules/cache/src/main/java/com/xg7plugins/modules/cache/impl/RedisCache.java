package com.xg7plugins.modules.cache.impl;

import com.google.gson.Gson;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.modules.cache.Cache;
import com.xg7plugins.modules.cache.CacheOptions;
import com.xg7plugins.modules.cache.RedisConfig;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Value;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Getter
@AllArgsConstructor
public class RedisCache<K, V> implements Cache<K, V> {

    private final PluginKey pluginKey;
    private final Gson gson;
    private final Supplier<JedisPool> poolSupplier;
    private final Supplier<RedisConfig> configSupplier;
    private final CacheOptions options;

    @Override
    public CompletableFuture<Void> put(K key, V value) {
        return CompletableFuture.runAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                String redisKey = pluginKey.toString();
                String jsonKey = serialize(key);
                String jsonValue = serialize(value);

                jedis.hset(redisKey, jsonKey, jsonValue);
                if (configSupplier.get().isCacheExpires()) {
                    jedis.hexpire(redisKey, options.getExpireTime().toSeconds(), jsonKey);
                }
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<V> get(K key) {
        return CompletableFuture.supplyAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                String redisKey = pluginKey.toString();
                String jsonKey = serialize(key);
                String rawValue = jedis.hget(redisKey, jsonKey);

                if (rawValue == null) return null;

                if (configSupplier.get().isCacheExpires() && !options.isExpireAfterWrite()) {
                    jedis.hexpire(redisKey, options.getExpireTime().toSeconds(), jsonKey);
                }

                return deserialize(rawValue);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<V> get(K key, Function<? super K, ? extends V> mappingFunction) {
        return CompletableFuture.supplyAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                String redisKey = pluginKey.toString();
                String jsonKey = serialize(key);
                String rawValue = jedis.hget(redisKey, jsonKey);

                if (rawValue == null) {
                    V loaded = mappingFunction.apply(key);
                    if (loaded == null) return null;

                    jedis.hset(redisKey, jsonKey, serialize(loaded));
                    if (configSupplier.get().isCacheExpires()) {
                        jedis.hexpire(redisKey, options.getExpireTime().toSeconds(), jsonKey);
                    }

                    return loaded;
                }

                if (configSupplier.get().isCacheExpires() && !options.isExpireAfterWrite()) {
                    jedis.hexpire(redisKey, options.getExpireTime().toSeconds(), jsonKey);
                }

                return deserialize(rawValue);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<Void> remove(K key) {
        return CompletableFuture.runAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                jedis.hdel(pluginKey.toString(), serialize(key));
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<Void> clear() {
        return CompletableFuture.runAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                jedis.del(pluginKey.toString());
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<Boolean> containsKey(K key) {
        return CompletableFuture.supplyAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                return jedis.hexists(pluginKey.toString(), serialize(key));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    @Override
    public CompletableFuture<Map<K,V>> asMap() {
        return CompletableFuture.supplyAsync(() -> {
            try (Jedis jedis = poolSupplier.get().getResource()) {
                Map<String, String> redisMap = jedis.hgetAll(pluginKey.toString());

                return redisMap.entrySet().stream()
                        .collect(Collectors.toMap(
                                entry -> deserialize(entry.getKey()),
                                entry -> deserialize(entry.getValue())
                        ));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, CorePlugin.get().getTaskManager().getExecutor("cache"));
    }

    private String serialize(Object obj) {
        return gson.toJson(TypedEntry.of(obj.getClass().getName(), gson.toJson(obj)));
    }

    @SuppressWarnings("unchecked")
    private <T> T deserialize(String raw) {
        TypedEntry entry = gson.fromJson(raw, TypedEntry.class);
        try {
            Class<?> type = Class.forName(entry.getClassName());
            return (T) gson.fromJson(entry.getJson(), type);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Could not deserialize cached type: " + entry.getClassName(), e);
        }
    }

    @Value(staticConstructor = "of")
    static class TypedEntry {
        String className;
        String json;
    }
}