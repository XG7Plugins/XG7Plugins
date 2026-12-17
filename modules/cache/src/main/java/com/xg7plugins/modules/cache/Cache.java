package com.xg7plugins.modules.cache;

import com.xg7plugins.api.utils.PluginKey;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

public interface Cache<K, V> {

    K getPluginKey();

    CompletableFuture<Void> put(K key, V value);

    CompletableFuture<V> get(K key);

    CompletableFuture<V> get(K key, Function<? super K, ? extends V> mappingFunction);

    default CompletableFuture<V> get(K key, Supplier<? extends V> supplier) {
        return get(key, k -> supplier.get());
    }
    CompletableFuture<Void> remove(K key);

    CompletableFuture<Void> clear();

    CompletableFuture<Boolean> containsKey(K key);

    CompletableFuture<Map<K, V>> asMap();
}
