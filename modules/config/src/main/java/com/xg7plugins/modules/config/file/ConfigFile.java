package com.xg7plugins.modules.config.file;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.FileUtil;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.ConfigModule;
import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.dvs.versioning.BasicVersioning;
import dev.dejvokep.boostedyaml.settings.dumper.DumperSettings;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;
import lombok.Getter;
import lombok.Setter;
import lombok.SneakyThrows;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@Getter
public class ConfigFile {

    private static final Gson GSON = new Gson();

    private static final GeneralSettings GENERAL_SETTINGS = GeneralSettings.builder()
            .setUseDefaults(false)
            .build();

    private static final LoaderSettings LOADER_SETTINGS = LoaderSettings.builder()
            .setCreateFileIfAbsent(false)
            .setAutoUpdate(true)
            .build();

    private static final UpdaterSettings UPDATER_SETTINGS = UpdaterSettings.builder()
            .setVersioning(new BasicVersioning("config-version"))
            .setKeepAll(true)
            .build();

    private static final DumperSettings DUMPER_SETTINGS = DumperSettings.builder()
            .setIndentation(2)
            .build();

    private final Plugin plugin;
    private final String name;
    private final File configFile;

    @Setter
    private ConfigManager configManager;

    private final YamlDocument document;

    public ConfigFile(Plugin plugin, String name) {
        this(plugin, name, true);
    }

    @SneakyThrows
    public ConfigFile(Plugin plugin, String name, boolean createIfAbsent) {
        this.plugin = plugin;
        this.name = name;

        if (plugin.getPluginLogger() != null) {
            plugin.getPluginLogger().info("config", "Loading " + name + ".yml...");
        }

        String fileName = name + ".yml";
        File file = new File(plugin.getDataFolder(), fileName);
        InputStream resource = FileUtil.fromResource(plugin, fileName);
        boolean preExisting = file.exists();

        if (!file.exists()) {
            if (resource != null) {
                resource.close();
                FileUtil.getOrSaveResource(plugin, fileName, false);
            }
            else if (createIfAbsent) FileUtil.createFile(plugin, fileName, false);
            else throw new FileNotFoundException("Config '" + fileName + "' not found for plugin " + plugin.id());
        }

        try (InputStream updateStream = FileUtil.fromResource(plugin, fileName)) {

            if (updateStream != null && preExisting) {
                File backup = new File(plugin.getDataFolder(), name + "-old.yml");
                Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            this.document = updateStream == null ?
                    YamlDocument.create(file, GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS) :
                    YamlDocument.create(
                    file,
                    updateStream,
                    GENERAL_SETTINGS,
                    LOADER_SETTINGS,
                    DUMPER_SETTINGS,
                    UPDATER_SETTINGS
            );
        }

        this.configFile = file;
    }

    public ConfigFile(Plugin plugin, File configFile) throws IOException {
        this.configFile = configFile;
        this.plugin = plugin;
        this.name = configFile.getName().replace(".yml", "").replace(".yaml", "");

        if (!configFile.exists()) throw new FileNotFoundException("File doesn't exist!");

        this.document = YamlDocument.create(configFile, GENERAL_SETTINGS, LOADER_SETTINGS, DUMPER_SETTINGS);
    }

    public static ConfigFile of(String name, Plugin plugin) {
        return of(name, plugin, true);
    }

    public static ConfigFile of(String name, Plugin plugin, boolean createIfAbsent) {
        ConfigManager manager = managerOf(plugin);
        if (manager.getConfigs().containsKey(name)) return manager.getConfigs().get(name);

        ConfigFile config = new ConfigFile(plugin, name, createIfAbsent);
        manager.putConfig(config);
        return config;
    }

    public static ConfigFile of(File file, Plugin plugin) throws IOException {
        return new ConfigFile(plugin, file);
    }

    public static ConfigFile mainConfigOf(Plugin plugin) {
        return ConfigFile.of("config", plugin);
    }

    private static ConfigManager managerOf(Plugin plugin) {
        return ConfigModule.get().getConfigManager(plugin);
    }

    public <T> T getFromRoot(Class<T> type) {
        try {
            return GSON.fromJson(GSON.toJson(ConfigSection.toMap(document)), type);
        } catch (JsonParseException e) {
            throw new RuntimeException("Could not convert config '" + name + "' to " + type.getSimpleName(), e);
        }
    }

    @SneakyThrows
    public void save() {
        if (plugin.getPluginLogger() != null) plugin.getPluginLogger().info("config", "Saving " + name + ".yml...");
        document.save();
        if (plugin.getPluginLogger() != null) plugin.getPluginLogger().info("config", "Saved!");
    }

    public void reload() throws IOException {
        if (plugin.getPluginLogger() != null) plugin.getPluginLogger().info("load", "Reloading " + name + ".yml...");

        document.reload();
        ConfigManager manager = configManager != null ? configManager : managerOf(plugin);
        manager.putConfig(this);
        if (plugin.getPluginLogger() != null) plugin.getPluginLogger().info("load", "Reloaded");
    }

    public boolean exists() {
        return configFile.exists();
    }

    public ConfigSection section(String path) {
        return new ConfigSection(this, path, document);
    }

    public ConfigSection root() {
        return section("");
    }
}