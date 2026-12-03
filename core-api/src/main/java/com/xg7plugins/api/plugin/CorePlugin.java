package com.xg7plugins.api.plugin;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.utils.PluginLogger;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public final class CorePlugin implements Plugin {

    @Getter
    private static CorePlugin instance;

    private final Map<String, Plugin> plugins = new ConcurrentHashMap<>();

    private final Platform platform;
    private final Plugin host;

    @Override
    public String name() {
        return host.name();
    }

    @Override
    public PluginDescription description() {
        return host.description();
    }

    @Override
    public File getDataFolder() {
        return host.getDataFolder();
    }

    @Override
    public Object getHandle() {
        return host.getHandle();
    }

    @Override
    public PluginLogger getPluginLogger() {
        return host.getPluginLogger();
    }

    @Override
    public void setPluginEnabled(boolean enabled) {
        host.setPluginEnabled(enabled);
    }

    @Override
    public boolean isPluginEnabled() {
        return host.isPluginEnabled();
    }

    @Override
    public String getPrefix() {
        return host.getPrefix();
    }

    @Override
    public <T> T getHandle(Class<T> type) {
        return (T) host.getHandle();
    }

    public void registerPlugin(Plugin plugin) {
        plugins.put(plugin.name(), plugin);
    }
    public void unregisterPlugin(Plugin plugin) {
        plugins.remove(plugin.name());
    }
    public Plugin getPlugin(String name) {
        return plugins.get(name);
    }
    public boolean isPluginRegistered(String name) {
        return plugins.containsKey(name);
    }


    public void loadPlugin(Plugin plugin) {
        long msLoading = System.currentTimeMillis();
        registerPlugin(plugin);

        PluginLogger logger = plugin.getPluginLogger();
        logger.log("Loading plugin " + plugin.name() + "...");

        if (isHost(plugin)) {
            logger.log("Loading platform...");
            platform.initialize(this);
        }

        plugin.onPluginLoad();

        logger.info("load", "Loading platform hooks & metrics...");
        platform.onPluginLoad(plugin);

        if (!plugin.getCustomReloadCauses().isEmpty()) {
            logger.info("load", "Registering custom reload causes...");
            for (ReloadCause cause : plugin.getCustomReloadCauses()) {
                logger.info("load", "Registering reload cause: " + cause.getName() + " for plugin: " + plugin.name());
                ReloadCause.registerCause(plugin, cause);
            }
        }

        // TODO: Dependencies & Extensions loading
        plugin.onPluginLoad();

        logger.log("Plugin " + plugin.getPrefix() + " loaded in " + (System.currentTimeMillis() - msLoading) + "ms.");
    }

    public void enablePlugin(Plugin plugin) {
        long msEnabling = System.currentTimeMillis();
        PluginLogger logger = plugin.getPluginLogger();

        logger.log("Enabling plugin " + plugin.getPrefix() + "...");

        if (isHost(plugin)) {
            logger.log("Enabling platform...");
            platform.enable();
        }

        // TODO: Modules initializing

        logger.info("load", "Registering listeners...");
        platform.getEventBus().registerPluginListeners(plugin);
        platform.onPluginEnable(plugin);

        plugin.onPluginEnable();
        plugin.setPluginEnabled(true);

        logger.log("Plugin " + plugin.getPrefix() + " enabled in " + (System.currentTimeMillis() - msEnabling) + "ms.");
    }

    public void reloadPlugin(Plugin plugin, ReloadCause cause) {
        long msReloading = System.currentTimeMillis();
        PluginLogger logger = plugin.getPluginLogger();

        logger.log("Reloading plugin " + plugin.getPrefix() + " (Cause: " + cause.getName() + ")...");
        plugin.onPluginReload(cause);
        logger.log("Plugin " + plugin.getPrefix() + " reloaded in " + (System.currentTimeMillis() - msReloading) + "ms.");
    }

    public void disablePlugin(Plugin plugin) {
        PluginLogger logger = plugin.getPluginLogger();
        logger.log("Disabling " + plugin.getPrefix() + "...");

        plugin.onPluginDisable();

        logger.info("info", "Disabling plugin events...");
        platform.getEventBus().unregisterAllListeners(plugin);
        platform.onPluginDisable(plugin);

        // TODO: Modules disabling

        plugin.setPluginEnabled(false);
        unregisterPlugin(plugin);
    }

    public static CorePlugin get() {
        if (instance == null) {
            throw new IllegalStateException("CorePlugin has not been initialized yet!");
        }
        return instance;
    }

    public static boolean isInitialized() {
        return instance != null;
    }

    public static void initialize(Platform platform, Plugin host) {
        if (instance == null) instance = new CorePlugin(platform, host);
    }

    public static void shutdown(Plugin caller) {
        if (instance != null && instance.isHost(caller)) {
            instance.plugins.clear();
            instance = null;
        }
    }

    public boolean isHost(Plugin plugin) {
        return this.host == plugin || this.host.equals(plugin);
    }
}
