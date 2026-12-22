package com.xg7plugins.modules.json;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.utils.time.Time;
import lombok.Getter;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * JSON module: file persistence + optional object caching.
 * Lifecycle only; logic lives in {@link JsonManager}.
 * Soft-depends on the CacheModule; uses an in-memory TTL cache when absent.
 */
@Getter
public class JsonModule implements Module {

    public static final String ID = "json";

    private JsonManager manager;

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public List<LibraryDependency> getLibraryDependencies() {
        return Collections.singletonList(LibraryDependency.ofClass(
                "gson",
                "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar",
                "com.google.gson.Gson",
                true
        ));
    }

    public static JsonModule get() {
        return CorePlugin.get().getModule(JsonModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    public static JsonManager manager() {
        return get().getManager();
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "Json module loaded!");
    }

    @Override
    public void onEnable(CorePlugin core) {
        manager = new JsonManager();
        core.getPluginLogger().info("load", "Json module enabled.");
    }

    @Override
    public void onDisable(CorePlugin core) {
        core.getPluginLogger().info("info", "Json module disabled.");
    }

}
