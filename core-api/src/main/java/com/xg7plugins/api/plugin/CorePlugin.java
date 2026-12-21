package com.xg7plugins.api.plugin;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.CoreMainCommand;
import com.xg7plugins.api.command.MainCommand;
import com.xg7plugins.api.command.impl.TaskCommand;
import com.xg7plugins.api.command.impl.VariableCommand;
import com.xg7plugins.api.dependency.DependencyManager;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleManager;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.services.Service;
import com.xg7plugins.api.services.cooldown.CooldownService;
import com.xg7plugins.api.services.countdown.CountdownService;
import com.xg7plugins.api.tasks.TaskManager;
import com.xg7plugins.api.utils.PluginLogger;
import lombok.Getter;

@Getter
public class CorePlugin {

    @Getter
    private static CorePlugin instance;

    private final Map<String, Plugin> plugins = new ConcurrentHashMap<>();

    private final Platform platform;
    private final Plugin host;

    private final DependencyManager dependencyManager;
    private final TaskManager taskManager;
    private final ModuleManager moduleManager = new ModuleManager(this);

    private final Map<Class<?>, Service> coreServices = new ConcurrentHashMap<>();

    private CorePlugin(Platform platform, Plugin host) {
        this.platform = platform;
        this.host = host;
        this.taskManager = new TaskManager(platform.getScheduler());
        this.dependencyManager = new DependencyManager(
                platform.getPluginHandler(),
                platform.getMinecraftVersion(),
                host.getDataFolder()
        );
    }

    public File getDataFolder() {
        return host.getDataFolder();
    }

    public PluginLogger getPluginLogger() {
        return host.getPluginLogger();
    }

    public void registerPlugin(Plugin plugin) {
        plugins.put(plugin.id(), plugin);
    }
    public void unregisterPlugin(Plugin plugin) {
        plugins.remove(plugin.id());
    }
    public Plugin getPlugin(String name) {
        return plugins.get(name);
    }
    public boolean isPluginRegistered(String name) {
        return plugins.containsKey(name);
    }

    public void registerService(Service service) {
        coreServices.put(service.getClass(), service);
    }

    public <T> T getService(Class<T> serivceClass) {
        return (T) coreServices.get(serivceClass);
    }

    public <T extends Module> Optional<T> getModule(Class<T> moduleClass) {
        return moduleManager.getModule(moduleClass);
    }

    public <T extends Module> Optional<T> getModule(String moduleID) {
        return moduleManager.getModule(moduleID);
    }


    public void loadPlugin(Plugin plugin) {
        long msLoading = System.currentTimeMillis();
        registerPlugin(plugin);

        PluginLogger logger = plugin.getPluginLogger();
        logger.log("Loading plugin " + plugin.id() + "...");

        if (isHost(plugin)) {

            logger.log("Loading services...");
            registerService(new CooldownService());
            registerService(new CountdownService(taskManager));

            logger.log("Loading platform...");
            platform.initialize(this);

        }

        logger.info("load", "Setting up command manager...");
        setupCommandManager(plugin);

        logger.info("load", "Loading platform hooks & metrics...");
        platform.onPluginLoad(plugin);

        if (!plugin.getCustomReloadCauses().isEmpty()) {
            logger.info("load", "Registering custom reload causes...");
            for (ReloadCause cause : plugin.getCustomReloadCauses()) {
                logger.info("load", "Registering reload cause: " + cause.getName() + " for plugin: " + plugin.id());
                ReloadCause.registerCause(plugin, cause);
            }
        }

        logger.info("load", "Loading library dependencies...");
        if (!dependencyManager.loadLibraries(plugin, plugin.getLibraryDependencies())) {
            logger.severe("Failed to load required library dependencies for " + plugin.id() + ", disabling plugin...");
            platform.getPluginHandler().disableNativePlugin(plugin.getHandle());
            return;
        }

        logger.info("load", "Loading plugin dependencies...");
        if (!dependencyManager.loadPlugins(plugin, plugin.getPluginDependencies())) {
            logger.severe("Failed to load required plugin dependencies for " + plugin.id() + ", disabling plugin...");
            platform.getPluginHandler().disableNativePlugin(plugin.getHandle());
            return;
        }

        plugin.onPluginLoad();

        logger.log("Plugin " + plugin.getPrefix() + " loaded in " + (System.currentTimeMillis() - msLoading) + "ms.");
    }

    private void setupCommandManager(Plugin plugin) {
        CommandManager commandManager = plugin.getCommandManager();
        if (commandManager == null) return;

        commandManager.registerDefaultExtensions();

        commandManager.registerSuggestionProvider("reload_causes", actor -> {
            List<String> causes = new ArrayList<>(Arrays.asList(
                    ReloadCause.ALL.getName(),
                    ReloadCause.EVENTS.getName(),
                    ReloadCause.TASKS.getName(),
                    ReloadCause.EXTENSIONS.getName()
            ));

            causes.addAll(ReloadCause.getGlobalCauses().stream().map(ReloadCause::getName).collect(Collectors.toList()));

            List<ReloadCause> custom = ReloadCause.getCausesOf(plugin);

            if (custom == null) return causes;

            causes.addAll(custom.stream().map(ReloadCause::getName).collect(Collectors.toList()));

            return causes;
        });

        if (commandManager.getMainCommandNode() == null
                && plugin.getMetadata() != null
                && plugin.getMetadata().mainCommandName() != null
                && !plugin.getMetadata().mainCommandName().isEmpty()) {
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

            logger.log("Loading platform modules...");

            try {
                moduleManager.registerModules(platform.requiredModules().toArray(new Module[0]));
            } catch (ClassNotFoundException e) {
                logger.severe("REQUIRED PLATFORM MODULE NOT LOADED OR NOT FOUND IN PLUGIN'S JAR, disabling the entire plugin ecosystem...", e);
                List<Plugin> registered = new ArrayList<>(plugins.values());
                registered.forEach(p -> platform.getPluginHandler().disableNativePlugin(p.getHandle()));
                return;
            }

            logger.log("Executing enable process...");
            platform.enable();

            logger.log("Registering core commands...");
            plugin.getCommandManager().register(new TaskCommand(getHost()));
            plugin.getCommandManager().register(new VariableCommand());

        }

        logger.log("Loading plugin modules...");
        try {
            moduleManager.registerModules(plugin.getRequiredModules().toArray(new Module[0]));
        } catch (ClassNotFoundException e) {
            logger.severe("REQUIRED MODULE NOT LOADED OR NOT FOUND IN PLUGIN'S JAR, disabling plugin...", e);
            try {
                platform.getPluginHandler().disableNativePlugin(plugin.getHandle());
            } catch (Throwable ignored) {}
            throw new RuntimeException(e);
        }

        try {
            moduleManager.registerModules(plugin.getSoftModules().toArray(new Module[0]));
        } catch (Throwable e) {
            logger.warn("load", "An optional module wasn't loaded successfully, skipping it but some features may not work.");
        }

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
            plugin.getPluginLogger().info("commands", "No commands to register for §b" + plugin.id() + "§7.");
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
                if (commandManager.register(command)) registered++;
                else skipped++;
            } catch (Exception e) {
                plugin.getPluginLogger().severe("Failed to register command §e" + command.getClass().getSimpleName(), e);
                skipped++;
            }
        }

        plugin.getPluginLogger().info("commands", "Registered §b" + registered + " §7command(s) for §b"
                + plugin.id()
                + (skipped > 0 ? " §8(§e" + skipped + " skipped§8)" : ""));
    }

    public void reloadPlugin(Plugin plugin, ReloadCause cause) {
        if (cause == null) cause = ReloadCause.ALL;

        long msReloading = System.currentTimeMillis();
        PluginLogger logger = plugin.getPluginLogger();

        logger.log("Reloading plugin " + plugin.getPrefix() + " (Cause: " + cause.getName() + ")...");
        try {
            moduleManager.reloadAll(cause);

            if (cause.equals(ReloadCause.EVENTS)) {
                platform.getEventBus().unregisterAllListeners(plugin);
                platform.getEventBus().registerPluginListeners(plugin);
                if (isHost(plugin)) moduleManager.reloadListeners(plugin);
            }

            if (cause.equals(ReloadCause.TASKS)) {
                taskManager.cancelAll(plugin);
                CooldownService cooldownService = getService(CooldownService.class);
                if (cooldownService != null) cooldownService.clearFor(plugin);
                taskManager.reloadTimerTasks(plugin);
            }

            plugin.onPluginReload(cause);
            logger.log("Plugin " + plugin.getPrefix() + " reloaded in " + (System.currentTimeMillis() - msReloading) + "ms.");

        } catch (Throwable e) {
            logger.severe("An error occurred while reloading plugin: " + plugin.id(), e);
        }
    }

    public void disablePlugin(Plugin plugin) {
        PluginLogger logger = plugin.getPluginLogger();
        logger.log("Disabling " + plugin.getPrefix() + "...");

        plugin.onPluginDisable();

        logger.info("info", "Cancelling plugin tasks...");
        taskManager.cancelAll(plugin);

        logger.info("info", "Disabling plugin events...");
        platform.getEventBus().unregisterAllListeners(plugin);
        platform.onPluginDisable(plugin);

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
            instance = new CorePlugin(
                    platform,
                    host
            );
        }
    }

    public static void shutdown(Plugin caller) {
        if (instance != null && instance.isHost(caller)) {
            instance.plugins.clear();
            instance.moduleManager.disableAll();
            instance.taskManager.shutdown();
            instance = null;
        }
    }

    public boolean isHost(Plugin plugin) {
        return this.host == plugin || this.host.equals(plugin);
    }
}
