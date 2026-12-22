package com.xg7plugins.modules.cache;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.services.cooldown.CooldownService;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Getter
public class CacheModule implements Module {

    public static final String ID = "cache";

    private final CacheManager manager = new CacheManager();

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public List<LibraryDependency> getLibraryDependencies() {
        return Arrays.asList(
                LibraryDependency.ofClass(
                        "caffeine",
                        "https://repo1.maven.org/maven2/com/github/ben-manes/caffeine/caffeine/2.9.3/caffeine-2.9.3.jar",
                        "com.github.benmanes.caffeine.cache.Caffeine",
                        true
                ),
                LibraryDependency.ofClass(
                        "gson",
                        "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar",
                        "com.google.gson.Gson",
                        true
                )
        );
    }

    public CooldownService getCooldownService() {
        return manager.getCooldownService();
    }

    public static CacheModule get() {
        return CorePlugin.get().getModule(CacheModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    public static CacheManager manager() {
        return get().getManager();
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "Loading cache module...");
    }

    @Override
    public void onEnable(CorePlugin core) {
        ReloadCause.registerGlobalCause(new ReloadCause(ID));
        core.getPluginLogger().info("load", "Cache module enabled.");
    }

    @Override
    public void onDisable(CorePlugin core) {
        manager.shutdown();
        core.getPluginLogger().info("info", "Cache module disabled.");
    }

    @Override
    public void onReload(CorePlugin core, ReloadCause cause) {
        if (cause != null && !cause.equals(ID) && !cause.equals(ReloadCause.MODULES)) return;

        core.getPluginLogger().info("reload", "Reloading cache module...");
        manager.getCaches().values().forEach(c -> c.clear().join());
    }
}
