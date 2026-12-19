package com.xg7plugins.modules.config;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.config.bind.ConfigBinder;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.typeadapter.ConfigTypeAdapter;
import lombok.Getter;

import java.io.IOException;
import java.util.*;

/**
 * Manages configuration files for plugins.
 * Handles loading, reloading, and accessing configuration files.
 * Also provides type adaptation support for configuration values.
 */
@Getter
public class ConfigManager {

    private final Map<String, ConfigFile> configs = new HashMap<>();
    private final Map<Class<?>, ConfigTypeAdapter<?>> adapters = new HashMap<>();
    private final List<Class<?>> bindings = new ArrayList<>();

    private final Plugin plugin;

    /**
     * Initializes the ConfigManager with default and custom configurations.
     *
     * @param plugin  The plugin instance that owns these configurations
     * @param configs Array of configuration names to load (can be null)
     */
    public ConfigManager(Plugin plugin, String[] configs) {
        this.plugin = plugin;

        if (plugin.getPluginLogger() != null) {
            plugin.getPluginLogger().info("config", "Loading configs of " + plugin.getMetadata().name());
        }

        putConfig(new ConfigFile(plugin, "config"));
        putConfig(new ConfigFile(plugin, "commands"));

        if (plugin.isCore()) {
            putConfig(new ConfigFile(plugin, "core/core"));
            putConfig(new ConfigFile(plugin, "core/core-commands"));
        }

        if (configs == null) return;

        Arrays.stream(configs).forEach(config -> putConfig(new ConfigFile(plugin, config)));
    }

    public ConfigManager(Plugin plugin) {
        this(plugin, null);
    }

    public void bind(Class<?> configClass) {
        bindings.add(configClass);
        ConfigBinder.load(this, configClass, false);
    }

    public void saveBindings() {
        for (Class<?> configClass : bindings) {
            ConfigBinder.save(this, configClass);
        }
    }

    /**
     * Reloads all registered configurations from their files.
     */
    public void reloadConfigs() throws IOException {
        for (ConfigFile configFile : configs.values()) {
            configFile.reload();
        }
        for (Class<?> configClass : bindings) {
            ConfigBinder.load(this, configClass, true);
        }
    }

    /**
     * Registers a configuration with the specified name.
     *
     * @param config The configuration instance to register
     */
    public void putConfig(ConfigFile config) {
        config.setConfigManager(this);
        configs.put(config.getName(), config);
    }

    /**
     * Retrieves a configuration by its name.
     *
     * @param name The name of the configuration to retrieve
     * @return The configuration instance, or null if not found
     */
    public ConfigFile getConfig(String name) {
        return configs.get(name);
    }

    /**
     * Registers a type adapter for converting configuration values.
     *
     * @param adapter The adapter instance to handle the type conversion
     * @param <T>     The type parameter for the adapter
     */
    public <T> void registerAdapter(ConfigTypeAdapter<T> adapter) {
        if (plugin.getPluginLogger() != null) {
            plugin.getPluginLogger().info("load", "Registering type adapter for: " + adapter.getTargetType().getSimpleName());
        }
        adapters.put(adapter.getTargetType(), adapter);
    }

    public static ConfigManager of(Plugin plugin) {
        return ConfigModule.get().getConfigManager(plugin);
    }

}
