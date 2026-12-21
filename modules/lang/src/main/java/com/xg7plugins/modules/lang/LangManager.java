package com.xg7plugins.modules.lang;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.ConfigModule;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.file.ConfigSection;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.lang.player.LangData;
import com.xg7plugins.modules.lang.player.LangDataRepository;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;

@Getter
public class LangManager {

    private static final String LANG_FOLDER = "langs";

    private final Map<PluginKey, Lang> langs = new ConcurrentHashMap<>();
    private final Set<UUID> pendingPlayerLoads = ConcurrentHashMap.newKeySet();

    @Setter
    private Plugin host;

    private volatile String mainLang = "en_us";
    private volatile boolean autoChoseLang = true;
    private volatile boolean langEnabled = true;

    public LangManager(Plugin host) {
        this.host = host;
        reloadSettings();
    }

    public void reloadSettings() {
        if (host == null || !CorePlugin.isInitialized()) return;
        if (!CorePlugin.get().getModule("config").isPresent()) return;

        try {
            ConfigFile config = ConfigFile.mainConfigOf(host);
            ConfigSection root = config.root();

            String configuredMain = normalizeLangId(root.get("main-lang", "en_us"));
            mainLang = configuredMain == null ? "en_us" : configuredMain;
            autoChoseLang = root.get("auto-chose-lang", true);
            langEnabled = root.get("lang-enabled", true);
        } catch (Throwable ignored) {
        }
    }

    public CompletableFuture<Void> loadLangsFrom(Plugin plugin) {
        if (plugin == null) return CompletableFuture.completedFuture(null);
        return CompletableFuture.runAsync(() -> loadLangsSync(plugin), executor());
    }

    public void loadLangsSync(Plugin plugin) {
        if (plugin == null) return;

        File folder = new File(plugin.getDataFolder(), LANG_FOLDER);
        if (!folder.isDirectory()) {
            ensureLangFile(plugin, mainLang);
        }

        for (String file : listLangFiles(plugin)) {
            String normalized = normalizeLangId(file);
            if (normalized != null) {
                loadLang(plugin, normalized);
            }
        }

    }

    private List<String> listLangFiles(Plugin plugin) {
        File folder = new File(plugin.getDataFolder(), LANG_FOLDER);
        if (!folder.isDirectory()) return Collections.emptyList();

        File[] files = folder.listFiles();
        if (files == null) return Collections.emptyList();

        List<String> names = new ArrayList<>();
        for (File file : files) {
            if (!file.isFile()) continue;
            String name = file.getName();
            if (!name.endsWith(".yml") && !name.endsWith(".yaml")) continue;
            int dot = name.lastIndexOf('.');
            names.add(dot > 0 ? name.substring(0, dot) : name);
        }
        return names;
    }

    private void ensureLangFile(Plugin plugin, String langId) {
        if (plugin == null || langId == null) return;

        File file = new File(new File(plugin.getDataFolder(), LANG_FOLDER), langId + ".yml");
        if (file.exists()) return;

        String resourcePath = LANG_FOLDER + "/" + langId + ".yml";
        try (InputStream stream = plugin.getResource(resourcePath)) {
            if (stream == null) return;
        } catch (Throwable ignored) {
            return;
        }

        try {
            plugin.saveResource(resourcePath, false);
        } catch (Throwable ignored) {
        }
    }

    public Lang loadLang(Plugin plugin, String langId) {
        if (plugin == null) return null;

        String id = normalizeLangId(langId);
        if (id == null) return null;

        PluginKey key = PluginKey.of(plugin, id);
        Lang existing = langs.get(key);
        if (existing != null) return existing;

        synchronized (this) {
            existing = langs.get(key);
            if (existing != null) return existing;

            ensureLangFile(plugin, id);

            File file = new File(new File(plugin.getDataFolder(), LANG_FOLDER), id + ".yml");
            if (!file.exists()) return null;

            try {
                ConfigFile config = openLangConfig(plugin, id);
                Lang lang = new Lang(plugin, config, id);
                langs.put(key, lang);
                return lang;
            } catch (Throwable e) {
                if (plugin.getPluginLogger() != null) {
                    plugin.getPluginLogger().warn("lang", "Failed to load language '" + id + "' for plugin " + plugin.id() + ": " + e.getMessage());
                }
                return null;
            }
        }
    }

    private ConfigFile openLangConfig(Plugin plugin, String id) {
        String name = LANG_FOLDER + "/" + id;

        if (CorePlugin.isInitialized() && CorePlugin.get().getModule("config").isPresent()) {
            ConfigManager manager = ConfigModule.get().getConfigManager(plugin);
            synchronized (manager) {
                ConfigFile config = new ConfigFile(plugin, name, false);
                manager.putConfig(config);
                return config;
            }
        }

        return new ConfigFile(plugin, name, false);
    }

    public Lang getLang(Plugin plugin, String langId) {
        Plugin targetPlugin = plugin == null ? host : plugin;
        if (targetPlugin == null) return new Lang(null, null, normalizeLangId(langId));

        String target = langEnabled ? normalizeLangId(langId) : mainLang;
        if (target == null) target = mainLang;

        Lang lang = langs.get(PluginKey.of(targetPlugin, target));
        if (lang == null) lang = langs.get(PluginKey.of(targetPlugin, mainLang));
        if (lang == null) lang = loadLang(targetPlugin, target);
        if (lang == null && !target.equals(mainLang)) lang = loadLang(targetPlugin, mainLang);
        if (lang == null) {
            for (Map.Entry<PluginKey, Lang> entry : langs.entrySet()) {
                if (entry.getKey().isSamePlugin(targetPlugin)) {
                    lang = entry.getValue();
                    break;
                }
            }
        }
        if (lang == null) lang = new Lang(targetPlugin, null, target);
        return lang;
    }

    public Lang getLangByPlayer(Plugin plugin, PlatformPlayer player) {
        if (player == null) return getLang(plugin, mainLang);

        LangData data = getCachedPlayerData(player.getUniqueId());
        if (data != null && data.getLangId() != null && !data.getLangId().trim().isEmpty()) {
            return getLang(plugin, data.getLangId());
        }

        schedulePlayerDataLoad(player);
        return getLang(plugin, mainLang);
    }

    public LangData getCachedPlayerData(UUID playerId) {
        if (playerId == null || !CorePlugin.isInitialized() || host == null) return null;

        DatabaseManager database = DatabaseModule.manager();
        try {
            CompletableFuture<?> future = database.getCachedEntity(host, LangData.class, playerId);
            Object cached = future.getNow(null);
            if (cached instanceof LangData) return (LangData) cached;
        } catch (Throwable ignored) {
        }
        return null;
    }

    public void handlePlayerJoin(PlatformPlayer player) {
        if (player == null) return;
        schedulePlayerDataLoad(player);
    }

    public void handlePlayerQuit(PlatformPlayer player) {
        if (player == null) return;
        pendingPlayerLoads.remove(player.getUniqueId());
    }

    private void schedulePlayerDataLoad(PlatformPlayer player) {
        if (player == null || !CorePlugin.isInitialized() || host == null) return;

        UUID playerId = player.getUniqueId();
        if (playerId == null || !pendingPlayerLoads.add(playerId)) return;

        CompletableFuture.runAsync(() -> {
            try {
                Optional<DatabaseModule> database = CorePlugin.get().getModule(DatabaseModule.class);
                if (!database.isPresent()) return;

                DatabaseManager manager = database.get().getManager();
                Plugin dataPlugin = host;
                if (manager.getConfig(dataPlugin) == null) return;
                if (!manager.getConnectedPlugins().containsKey(dataPlugin.id())) return;

                LangDataRepository repository = new LangDataRepository(dataPlugin);
                LangData data = repository.get(playerId);

                if (data == null || data.getLangId() == null) {
                    String selected = autoChoseLang ? getNewLangFor(dataPlugin, player) : mainLang;
                    LangData created = new LangData(playerId, selected);
                    if (data == null) repository.add(created);
                    else repository.update(created);
                }
            } catch (Throwable e) {
                if (host != null && host.getPluginLogger() != null) {
                    host.getPluginLogger().warn("lang", "Failed to load language data for player " + player.getName() + ": " + e.getMessage());
                }
            } finally {
                pendingPlayerLoads.remove(playerId);
            }
        }, databaseExecutor());
    }

    public String getNewLangFor(PlatformPlayer player) {
        return getNewLangFor(host, player);
    }

    public String getNewLangFor(Plugin plugin, PlatformPlayer player) {
        if (!autoChoseLang || player == null) return mainLang;

        String locale = player.getLocale();
        if (locale == null || locale.trim().isEmpty()) return mainLang;

        Plugin targetPlugin = plugin == null ? host : plugin;
        if (targetPlugin == null) return mainLang;

        String normalizedLocale = normalizeLangId(locale);
        if (normalizedLocale == null) return mainLang;

        if (langs.containsKey(PluginKey.of(targetPlugin, normalizedLocale))) {
            return normalizedLocale;
        }

        int separator = normalizedLocale.indexOf('_');
        if (separator > 0) {
            String baseLang = normalizedLocale.substring(0, separator);
            if (langs.containsKey(PluginKey.of(targetPlugin, baseLang))) {
                return baseLang;
            }
        }

        return mainLang;
    }

    public CompletableFuture<Boolean> setPlayerLang(Plugin plugin, PlatformPlayer player, String langId) {
        if (player == null || player.getUniqueId() == null) return CompletableFuture.completedFuture(false);

        String normalized = normalizeLangId(langId);
        if (normalized == null) return CompletableFuture.completedFuture(false);

        Plugin dataPlugin = host == null ? plugin : host;
        if (dataPlugin == null) return CompletableFuture.completedFuture(false);

        UUID playerId = player.getUniqueId();

        return CompletableFuture.supplyAsync(() -> {
            try {
                if (!CorePlugin.isInitialized()) return false;

                Optional<DatabaseModule> database = CorePlugin.get().getModule(DatabaseModule.class);
                if (!database.isPresent()) return false;

                DatabaseManager manager = database.get().getManager();
                if (manager.getConfig(dataPlugin) == null) return false;
                if (!manager.getConnectedPlugins().containsKey(dataPlugin.id())) return false;

                LangDataRepository repository = new LangDataRepository(dataPlugin);
                LangData existing = repository.get(playerId);
                LangData updated = new LangData(playerId, normalized);

                boolean success = existing == null ? repository.add(updated) : repository.update(updated);
                if (success) pendingPlayerLoads.remove(playerId);
                return success;
            } catch (Throwable e) {
                if (dataPlugin.getPluginLogger() != null) {
                    dataPlugin.getPluginLogger().warn("lang", "Failed to set language for player " + player.getName() + ": " + e.getMessage());
                }
                return false;
            }
        }, databaseExecutor());
    }

    public boolean hasLang(Plugin plugin, String langId) {
        Plugin targetPlugin = plugin == null ? host : plugin;
        String normalized = normalizeLangId(langId);
        if (targetPlugin == null || normalized == null) return false;
        return langs.containsKey(PluginKey.of(targetPlugin, normalized));
    }

    public void unloadPlugin(Plugin plugin) {
        if (plugin == null) return;
        langs.keySet().removeIf(key -> key.isSamePlugin(plugin));
    }

    public void clear() {
        langs.clear();
        pendingPlayerLoads.clear();
    }

    public static String normalizeLangId(String langId) {
        if (langId == null) return null;
        String trimmed = langId.trim().replace('-', '_');
        if (trimmed.isEmpty()) return null;
        if (!trimmed.matches("[A-Za-z0-9_]+")) return null;
        return StringCases.toLowerCase(trimmed);
    }

    private Executor databaseExecutor() {
        if (CorePlugin.isInitialized()) {
            ExecutorService executor = CorePlugin.get().getTaskManager().getExecutor(DatabaseModule.ID);
            if (executor != null) return executor;
        }
        return executor();
    }

    private Executor executor() {
        if (CorePlugin.isInitialized()) {
            ExecutorService executor = CorePlugin.get().getTaskManager().getExecutor("files");
            if (executor != null) return executor;
        }
        return ForkJoinPool.commonPool();
    }
}