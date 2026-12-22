package com.xg7plugins.modules.json.file;

import com.google.gson.reflect.TypeToken;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.json.JsonManager;
import com.xg7plugins.modules.json.JsonModule;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.File;
import java.lang.reflect.Type;
import java.util.concurrent.CompletableFuture;

@Getter
@AllArgsConstructor
public class JsonFile<T> {

    private final Plugin plugin;
    private final String path;
    private final Type type;
    private final JsonManager manager;

    public JsonFile(Plugin plugin, String path, Class<T> type) {
        this(plugin, path, type, JsonModule.manager());
    }

    public JsonFile(Plugin plugin, String path, TypeToken<T> typeToken) {
        this(plugin, path, typeToken.getType(), JsonModule.manager());
    }

    public File getFile() {
        return new File(plugin.getDataFolder(), path);
    }

    public boolean exists() {
        return getFile().exists();
    }

    public CompletableFuture<T> load() {
        return manager.load(plugin, path, type);
    }

    public CompletableFuture<Boolean> save(T value) {
        return manager.saveJson(plugin, path, value);
    }


    public CompletableFuture<Boolean> delete() {
        File file = getFile();
        return CompletableFuture.supplyAsync(() -> file.exists() && file.delete());
    }
}
