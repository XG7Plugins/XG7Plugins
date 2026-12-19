package com.xg7plugins.modules.lang;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.ConfigModule;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.file.ConfigSection;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.lang.player.PlayerData;
import com.xg7plugins.modules.lang.player.PlayerDataRepository;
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

    private static final List<String> DEFAULT_LANG_CANDIDATES = Collections.unmodifiableList(Arrays.asList("en", "pt", "es"));
    private static final String LANG_FOLDER = "langs";

    private final Map<String, Lang> langs = new ConcurrentHashMap<>();
    private final Set<UUID> pendingPlayerLoads = ConcurrentHashMap.newKeySet();
    private final Set<String> loadedPlugins = ConcurrentHashMap.newKeySet();
    private final Set<String> defaultLangs = ConcurrentHashMap.newKeySet();

    @Setter
    private Plugin host;

    private volatile String mainLang = "en";
    private volatile boolean autoChoseLang = true;
    private volatile boolean langEnabled = true;

    public LangManager(Plugin host) {
        this.host = host;
        defaultLangs.addAll(DEFAULT_LANG_CANDIDATES);
        reloadSettings();
    }

    public void reloadSettings() {
        defaultLangs.clear();
        defaultLangs.addAll(DEFAULT_LANG_CANDIDATES);

        if (host == null || !CorePlugin.isInitialized()) return;
        if (!CorePlugin.get().getModule("config").isPresent()) return;

        try {
            ConfigFile config = ConfigFile.mainConfigOf(host);
            ConfigSection root = config.root();

            String configuredMain = normalizeLangId(root.get("main-lang", "en"));
            mainLang = configuredMain == null ? "en" : configuredMain;
            autoChoseLang = root.get("auto-chose-lang", true);
            langEnabled = root.get("lang-enabled", true);

            List<String> configuredLangs = root.getList("langs", String.class).orElse(Collections.emptyList());
            for (String lang : configuredLangs) {
                String normalized = normalizeLangId(lang);
                if (normalized != null) defaultLangs.add(normalized);
            }
            defaultLangs.add(mainLang);
        } catch (Throwable ignored) {
        }
    }

    public CompletableFuture<Void> loadLangsFrom(Plugin plugin) {
        if (plugin == null) return CompletableFuture.completedFuture(null);
        return CompletableFuture.runAsync(() -> loadLangsSync(plugin), executor());
    }

    public void loadLangsSync(Plugin plugin) {
        if (plugin == null) return;

        loadedPlugins.add(plugin.id());

        Set<String> ids = discoverLangIds(plugin);
        for (String id : ids) {
            loadLang(plugin, id);
        }
    }

    private Set<String> discoverLangIds(Plugin plugin) {
        Set<String> ids = new LinkedHashSet<>();
        ids.add(mainLang);
        ids.addAll(defaultLangs);

        File folder = new File(plugin.getDataFolder(), LANG_FOLDER);
        if (!folder.isDirectory()) {
            for (String candidate : new ArrayList<>(ids)) {
                ensureLangFile(plugin, candidate);
            }
        }

        List<String> files = listLangFiles(plugin);
        for (String file : files) {
            String normalized = normalizeLangId(file);
            if (normalized != null) ids.add(normalized);
        }

        for (String candidate : new ArrayList<>(ids)) {
            ensureLangFile(plugin, candidate);
        }

        for (String file : listLangFiles(plugin)) {
            String normalized = normalizeLangId(file);
            if (normalized != null) ids.add(normalized);
        }

        return ids;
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

        String key = key(plugin, id);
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

    private ConfigFile openLangConfig(Plugin plugin, String id) throws Exception {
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

        String target = normalizeLangId(langId);
        if (!langEnabled) target = mainLang;
        if (target == null) target = mainLang;

        Lang lang = langs.get(key(targetPlugin, target));
        if (lang == null) lang = langs.get(key(targetPlugin, mainLang));
        if (lang == null) lang = loadLang(targetPlugin, target);
        if (lang == null && !target.equals(mainLang)) lang = loadLang(targetPlugin, mainLang);
        if (lang == null) lang = new Lang(targetPlugin, null, target);
        return lang;
    }

    public Lang getLangByPlayer(Plugin plugin, PlatformPlayer player) {
        if (player == null) return getLang(plugin, mainLang);

        PlayerData data = getCachedPlayerData(player.getUniqueId());
        if (data != null && data.getLangId() != null && !data.getLangId().trim().isEmpty()) {
            return getLang(plugin, data.getLangId());
        }

        schedulePlayerDataLoad(plugin, player);
        return getLang(plugin, mainLang);
    }

    private PlayerData getCachedPlayerData(UUID playerId) {
        if (playerId == null || !CorePlugin.isInitialized() || host == null) return null;

        Optional<DatabaseModule> database = CorePlugin.get().getModule(DatabaseModule.class);
        if (!database.isPresent()) return null;

        try {
            CompletableFuture<?> future = database.get().manager().getCachedEntity(host, playerId.toString());
            Object cached = future.getNow(null);
            if (cached instanceof PlayerData) return (PlayerData) cached;
        } catch (Throwable ignored) {
        }
        return null;
    }

    public void handlePlayerJoin(PlatformPlayer player) {
        if (player == null) return;
        schedulePlayerDataLoad(host, player);
    }

    public void handlePlayerQuit(PlatformPlayer player) {
        if (player == null) return;

        UUID playerId = player.getUniqueId();
        pendingPlayerLoads.remove(playerId);

        if (!CorePlugin.isInitialized() || host == null) return;
        Optional<DatabaseModule> database = CorePlugin.get().getModule(DatabaseModule.class);
        if (!database.isPresent()) return;

        database.get().manager().unCacheEntity(host, playerId.toString());
    }

    private void schedulePlayerDataLoad(Plugin plugin, PlatformPlayer player) {
        if (player == null || !CorePlugin.isInitialized() || host == null) return;

        UUID playerId = player.getUniqueId();
        if (playerId == null || !pendingPlayerLoads.add(playerId)) return;

        CompletableFuture.runAsync(() -> {
            try {
                Optional<DatabaseModule> database = CorePlugin.get().getModule(DatabaseModule.class);
                if (!database.isPresent()) return;

                DatabaseManager manager = database.get().manager();
                Plugin dataPlugin = host;
                if (manager.getConfig(dataPlugin) == null) return;
                if (!manager.getConnectedPlugins().containsKey(dataPlugin.id())) return;

                PlayerDataRepository repository = new PlayerDataRepository(dataPlugin);
                PlayerData data = repository.get(playerId);

                if (data == null) {
                    String selected = autoChoseLang ? getNewLangFor(dataPlugin, player) : mainLang;
                    repository.add(new PlayerData(playerId, selected));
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

        String normalizedLocale = StringCases.toLowerCase(locale.trim());
        String localeLanguage = normalizedLocale.split("[_-]", 2)[0];
        String languageFallback = null;
        String prefix = targetPlugin.id() + ":";

        for (Map.Entry<String, Lang> entry : langs.entrySet()) {
            if (!entry.getKey().startsWith(prefix)) continue;

            Lang lang = entry.getValue();
            if (lang == null || !lang.has("locale")) continue;

            String configured = StringCases.toLowerCase(lang.get("locale").trim());
            if (configured.equals(normalizedLocale)) return lang.getLangId();

            String configuredLanguage = configured.split("[_-]", 2)[0];
            if (languageFallback == null && configuredLanguage.equals(localeLanguage)) {
                languageFallback = lang.getLangId();
            }
        }

        return languageFallback == null ? mainLang : languageFallback;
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

                DatabaseManager manager = database.get().manager();
                if (manager.getConfig(dataPlugin) == null) return false;
                if (!manager.getConnectedPlugins().containsKey(dataPlugin.id())) return false;

                PlayerDataRepository repository = new PlayerDataRepository(dataPlugin);
                PlayerData existing = repository.get(playerId);
                PlayerData updated = new PlayerData(playerId, normalized);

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
        return langs.containsKey(key(targetPlugin, normalized));
    }

    public boolean hasLang(String pluginAndLang) {
        if (pluginAndLang == null || pluginAndLang.trim().isEmpty()) return false;
        if (pluginAndLang.contains(":")) return langs.containsKey(pluginAndLang);
        return hasLang(host, pluginAndLang);
    }

    public Set<String> getDefLangs() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(defaultLangs));
    }

    public void unloadPlugin(Plugin plugin) {
        if (plugin == null) return;

        String prefix = plugin.id() + ":";
        langs.keySet().removeIf(key -> key.startsWith(prefix));
        loadedPlugins.remove(plugin.id());
    }

    public void clear() {
        langs.clear();
        loadedPlugins.clear();
        pendingPlayerLoads.clear();
    }

    private String key(Plugin plugin, String langId) {
        return plugin.id() + ":" + langId;
    }

    public static String normalizeLangId(String langId) {
        if (langId == null) return null;
        String trimmed = langId.trim();
        if (trimmed.isEmpty()) return null;
        if (!trimmed.matches("[A-Za-z0-9_-]+")) return null;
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
