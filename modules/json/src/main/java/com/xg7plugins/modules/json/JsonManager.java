package com.xg7plugins.modules.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;

import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * Handles async JSON file operations.
 * Obtain the instance via {@link JsonModule#getManager()} / {@link JsonModule#manager()}.
 */
public class JsonManager {

    private final Map<Type, Object> adapters = new ConcurrentHashMap<>();
    private volatile Gson gson = buildGson();
    private final Executor ioExecutor = CorePlugin.get().getTaskManager().getExecutor("files");

    private Gson buildGson() {
        GsonBuilder builder = new GsonBuilder().setPrettyPrinting();
        for (Map.Entry<Type, Object> entry : adapters.entrySet()) {
            builder.registerTypeAdapter(entry.getKey(), entry.getValue());
        }
        return builder.create();
    }

    public void registerAdapter(Type type, Object adapter) {
        adapters.put(type, adapter);
        this.gson = buildGson();
    }

    public Gson gson() {
        return gson;
    }

    private File resolveFile(Plugin plugin, String path) {
        return new File(plugin.getDataFolder(), path);
    }

    public CompletableFuture<Boolean> saveJson(Plugin plugin, String path, Object object) {
        File file = resolveFile(plugin, path);
        return CompletableFuture.supplyAsync(() -> {
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    return false;
                }
                try (Writer writer = Files.newBufferedWriter(
                        file.toPath(), StandardCharsets.UTF_8)) {
                    gson.toJson(object, writer);
                }
                return true;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, ioExecutor);
    }

    public CompletableFuture<Boolean> saveEntry(Plugin plugin, String path, String key, Object value) {
        return loadRaw(plugin, path)
                .thenCompose(root -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    if (root instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> existing = (Map<String, Object>) root;
                        map = new LinkedHashMap<>(existing);
                    }
                    map.put(key, value);
                    return saveJson(plugin, path, map);
                });
    }

    public <T> CompletableFuture<T> load(Plugin plugin, String path, Class<T> type) {
        return load(plugin, path, (Type) type);
    }

    public <T> CompletableFuture<T> load(Plugin plugin, String path, TypeToken<T> typeToken) {
        return load(plugin, path, typeToken.getType());
    }

    public <T> CompletableFuture<T> load(Plugin plugin, String path, Type type) {
        File file = resolveFile(plugin, path);
        return CompletableFuture.supplyAsync(() -> {
            if (!file.exists()) return null;
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                return gson.fromJson(reader, type);
            }  catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, ioExecutor);
    }

    private CompletableFuture<Object> loadRaw(Plugin plugin, String path) {
        return load(plugin, path, Object.class);
    }

    public <T> CompletableFuture<T> loadEntry(Plugin plugin, String path, String key, Class<T> type) {
        return loadRaw(plugin, path).thenApply(root -> {
            if (!(root instanceof Map)) return null;
            Object raw = ((Map<?, ?>) root).get(key);
            if (raw == null) return null;
            try {
                return gson.fromJson(gson.toJsonTree(raw), type);
            } catch (Exception e) {
                return null;
            }
        });
    }
}