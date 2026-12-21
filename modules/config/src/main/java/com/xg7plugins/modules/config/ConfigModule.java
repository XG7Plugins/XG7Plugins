package com.xg7plugins.modules.config;

import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.server.ServerInfo;
import com.xg7plugins.api.utils.http.HTTP;
import com.xg7plugins.api.utils.time.TimeFormat;
import com.xg7plugins.modules.cache.CacheModule;
import com.xg7plugins.modules.config.bind.DebugConfigApplier;
import com.xg7plugins.modules.config.core.CoreConfig;
import com.xg7plugins.modules.config.core.RedisConfigBind;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.hooks.ConfigCommandNodeProcessor;
import com.xg7plugins.modules.config.hooks.ConfigEventCondition;
import lombok.Getter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Entry point for the configuration module, bundling YAML and JSON support.
 */
@Getter
public class ConfigModule implements Module {

    public static final String ID = "config";

    private final Map<String, ConfigManager> configManagers = new ConcurrentHashMap<>();

    @Override
    public String getId() {
        return ID;
    }

    public static ConfigModule get() {
        return CorePlugin.get().getModule(ConfigModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    @Override
    public Set<String> getSoftDependencies() {
        return Collections.unmodifiableSet(new HashSet<>(Arrays.asList("cache", "database")));
    }

    @Override
    public List<LibraryDependency> getLibraryDependencies() {
        return Arrays.asList(
                LibraryDependency.ofClass(
                        "boosted-yaml",
                        "https://repo1.maven.org/maven2/dev/dejvokep/boosted-yaml/1.3.7/boosted-yaml-1.3.7.jar",
                        "dev.dejvokep.boostedyaml.YamlDocument",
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


    public ConfigManager getConfigManager(Plugin plugin) {
        return configManagers.computeIfAbsent(StringCases.toLowerCase(plugin.id()), id -> {
            ConfigManager manager = new ConfigManager(plugin, null);
            applyDebugConfig(plugin, manager);
            return manager;
        });
    }

    public ConfigManager createConfigManager(Plugin plugin, String... configs) {
        ConfigManager manager = new ConfigManager(plugin, configs);
        configManagers.put(StringCases.toLowerCase(plugin.id()), manager);
        applyDebugConfig(plugin, manager);
        return manager;
    }

    private void applyDebugConfig(Plugin plugin, ConfigManager manager) {
        ConfigFile config = manager.getConfig("config");
        if (config != null) DebugConfigApplier.apply(plugin, config);
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "Loading config module...");
    }

    @Override
    public void onEnable(CorePlugin core) {
        ConfigManager coreManager = getConfigManager(core.getHost());
        coreManager.bind(CoreConfig.class);
        core.getModule(CacheModule.class).ifPresent(module -> coreManager.bind(RedisConfigBind.class));
        applyCoreApiDefaults(core);

        registerCommandHooks(core);
        registerEventHooks(core);

        ReloadCause.registerGlobalCause(new ReloadCause(ID));

        core.getPluginLogger().info("load", "Config module enabled.");
    }

    @Override
    public void onDisable(CorePlugin core) {
        core.getPluginLogger().info("info", "Config module disabled.");
        configManagers.clear();
    }

    private void applyCoreApiDefaults(CorePlugin core) {
        core.getTaskManager().resizeDefaultPool(CoreConfig.SCHEDULED_TASKS_THREADS);
        HTTP.setDefaultTimeout(CoreConfig.HTTP_REQUESTS_TIMEOUT);
        applyReloadableCoreApiDefaults(core);
        core.getModule(CacheModule.class).ifPresent(module ->
                module.getManager().configureRedis(RedisConfigBind.toRedisConfig()));
    }

    private void applyReloadableCoreApiDefaults(CorePlugin core) {

        Map<TimeFormat, String> placeholders = new EnumMap<>(TimeFormat.class);
        placeholders.put(TimeFormat.MILLISECONDS, CoreConfig.TimePlaceholders.MILLISECONDS);
        placeholders.put(TimeFormat.SECONDS, CoreConfig.TimePlaceholders.SECONDS);
        placeholders.put(TimeFormat.MINUTES, CoreConfig.TimePlaceholders.MINUTES);
        placeholders.put(TimeFormat.HOURS, CoreConfig.TimePlaceholders.HOURS);
        placeholders.put(TimeFormat.DAYS, CoreConfig.TimePlaceholders.DAYS);
        TimeFormat.setTimePlaceholders(placeholders);

        ServerInfo platformDefaults = core.getPlatform().getDefaultServerInfo();

        String configuredName = CoreConfig.Server.SERVER_NAME;
        String configuredAddress = CoreConfig.Server.IP;
        Integer configuredPort = CoreConfig.Server.PORT;

        boolean hasName = !isBlank(configuredName);
        boolean hasAddress = !isBlank(configuredAddress);
        boolean hasPort = configuredPort != null && configuredPort > 0 && configuredPort <= 65535;

        if (!hasName && !hasAddress && !hasPort) {
            core.getPlatform().setServerInfo(null);
            return;
        }

        String name = hasName ? configuredName : platformDefaults.getName();
        String address = hasAddress ? configuredAddress : platformDefaults.getAddress();
        int port = hasPort ? configuredPort : platformDefaults.getPort();

        core.getPlatform().setServerInfo(new ServerInfo(name, address, port, platformDefaults.getPlatformType()));
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void registerCommandHooks(CorePlugin core) {

        core.getHost().getCommandManager().registerNodeProcessor(new ConfigCommandNodeProcessor());
    }

    private void registerEventHooks(CorePlugin core) {

        core.getPlatform().getEventBus().registerEventCondition(new ConfigEventCondition());

    }

    @Override
    public void onReload(CorePlugin core, ReloadCause cause) {
        if (cause != null && !cause.equals(ID) && !cause.equals(ReloadCause.MODULES)) {
            for (ConfigManager manager : configManagers.values()) {
                applyDebugConfig(manager.getPlugin(), manager);
            }
            return;
        }

        core.getPluginLogger().info("reload", "Reloading config module...");

        for (ConfigManager manager : configManagers.values()) {
            try {
                manager.reloadConfigs();
                applyDebugConfig(manager.getPlugin(), manager);
            } catch (IOException e) {
                core.getPluginLogger().severe("Failed to reload configs of plugin '" + manager.getPlugin().id() + "': " + e.getMessage(), e);
            }
        }

        applyReloadableCoreApiDefaults(core);
    }
}
