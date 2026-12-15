package com.xg7plugins.api.plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.CoreMainCommand;
import com.xg7plugins.api.command.MainCommand;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.scheduler.TaskManager;
import com.xg7plugins.api.utils.PluginLogger;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public class CorePlugin {

    @Getter
    private static CorePlugin instance;

    private final Map<String, Plugin> plugins = new ConcurrentHashMap<>();

    private final Platform platform;
    private final Plugin host;

    private final TaskManager taskManager;

    public PluginLogger getPluginLogger() {
        return host.getPluginLogger();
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

        logger.info("load", "Setting up command manager...");
        setupCommandManager(plugin);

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

    private void setupCommandManager(Plugin plugin) {
        CommandManager commandManager = plugin.getCommandManager();
        if (commandManager == null) return;

        commandManager.registerDefaultArgumentResolvers();

        commandManager.registerSuggestionProvider("reload_causes", actor -> {
            List<String> causes = new ArrayList<>(Arrays.asList(
                    ReloadCause.ALL.getName(),
                    ReloadCause.DATABASE.getName(),
                    ReloadCause.CONFIG.getName(),
                    ReloadCause.EVENTS.getName(),
                    ReloadCause.TASKS.getName(),
                    ReloadCause.EXTENSIONS.getName()
            ));

            for (Plugin registered : plugins.values()) {
                List<ReloadCause> custom = ReloadCause.getCausesOf(registered);
                if (custom == null) continue;
                for (ReloadCause cause : custom) {
                    if (!causes.contains(cause.getName())) {
                        causes.add(cause.getName());
                    }
                }
            }

            return causes;
        });

        if (commandManager.getMainCommandNode() == null
                && plugin.description() != null
                && plugin.description().mainCommandName() != null
                && !plugin.description().mainCommandName().isEmpty()) {
            MainCommand mainCommand = isHost(plugin)
                    ? new CoreMainCommand(this)
                    : new MainCommand(plugin);
            commandManager.initMainCommand(mainCommand);
        }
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

        logger.info("load", "Registering commands...");
        registerPluginCommands(plugin);

        platform.onPluginEnable(plugin);

        plugin.onPluginEnable();
        plugin.setPluginEnabled(true);

        logger.log("Plugin " + plugin.getPrefix() + " enabled in " + (System.currentTimeMillis() - msEnabling) + "ms.");
    }

    private void registerPluginCommands(Plugin plugin) {
        CommandManager commandManager = plugin.getCommandManager();
        if (commandManager == null) {
            plugin.getPluginLogger().warn("commands", "No CommandManager found, skipping command registration.");
            return;
        }

        List<Command> commands = plugin.loadCommands();
        if (commands == null || commands.isEmpty()) {
            plugin.getPluginLogger().info("commands", "No commands to register for §b" + plugin.name() + "§7.");
            return;
        }

        int registered = 0;
        int skipped = 0;

        for (Command command : commands) {
            if (command == null) {
                skipped++;
                continue;
            }

            if (!command.shouldRegister()) {
                plugin.getPluginLogger().info("commands",
                        "Skipped command §e" + command.getClass().getSimpleName() + " §7(shouldRegister=false).");
                skipped++;
                continue;
            }

            try {
                if (commandManager.register(command)) {
                    registered++;
                } else {
                    skipped++;
                }
            } catch (Exception e) {
                plugin.getPluginLogger().severe(
                        "Failed to register command §e" + command.getClass().getSimpleName(), e);
                skipped++;
            }
        }

        plugin.getPluginLogger().info("commands", "Registered §b" + registered + " §7command(s) for §b"
                + plugin.name()
                + (skipped > 0 ? " §8(§e" + skipped + " skipped§8)" : ""));
    }

    public void reloadPlugin(Plugin plugin, ReloadCause cause) {
        long msReloading = System.currentTimeMillis();
        PluginLogger logger = plugin.getPluginLogger();

        logger.log("Reloading plugin " + plugin.getPrefix() + " (Cause: " + cause.getName() + ")...");
        try {
            plugin.onPluginReload(cause);
            logger.log("Plugin " + plugin.getPrefix() + " reloaded in " + (System.currentTimeMillis() - msReloading) + "ms.");

        } catch (Throwable e) {
            logger.severe("An error occurred while reloading plugin: " + plugin.name(), e);
        }
    }

    public void disablePlugin(Plugin plugin) {
        PluginLogger logger = plugin.getPluginLogger();
        logger.log("Disabling " + plugin.getPrefix() + "...");

        plugin.onPluginDisable();

        logger.info("info", "Cancelling plugin tasks...");
        if (taskManager != null) {
            taskManager.cancelAll(plugin);
        }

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
        if (instance == null) {
            instance = new CorePlugin(platform, host, new TaskManager(
                    platform.getScheduler(),
                    Math.max(1, Runtime.getRuntime().availableProcessors())
            ));
        }
    }

    public static void shutdown(Plugin caller) {
        if (instance != null && instance.isHost(caller)) {
            if (instance.taskManager != null) {
                instance.taskManager.shutdown();
            }
            instance.plugins.clear();
            instance = null;
        }
    }

    public boolean isHost(Plugin plugin) {
        return this.host == plugin || this.host.equals(plugin);
    }
}
