package com.xg7plugins.modules.lang;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.completer.SuggestionProcessor;
import com.xg7plugins.api.dependency.LibraryDependency;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.modules.config.ConfigModule;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.lang.hooks.LangCommandNodeProcessor;
import com.xg7plugins.modules.lang.hooks.LangSuggestionProcessor;
import com.xg7plugins.modules.lang.listener.LangPlayerListener;
import com.xg7plugins.modules.lang.player.LangData;
import com.xg7plugins.modules.lang.player.LangDataRepository;
import lombok.Getter;

import java.util.*;

@Getter
public class LangModule implements Module {

    public static final String ID = "lang";

    private final LangManager manager = new LangManager(null);
    private final LangTextProcessor textProcessor = new LangTextProcessor();
    private final LangCommandNodeProcessor commandNodeProcessor = new LangCommandNodeProcessor();
    private final SuggestionProcessor suggestionProcessor = new LangSuggestionProcessor();
    private final Listener playerListener = new LangPlayerListener();

    private final Set<String> hookedPlugins = new HashSet<>();

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public Set<String> getRequiredDependencies() {
        return new HashSet<>(Arrays.asList(ConfigModule.ID, DatabaseModule.ID));
    }

    @Override
    public List<LibraryDependency> getLibraryDependencies() {
        return Collections.singletonList(LibraryDependency.ofClass(
                "adventure-api",
                "https://repo1.maven.org/maven2/net/kyori/adventure-api/4.26.1/adventure-api-4.26.1.jar",
                "net.kyori.adventure.text.Component",
                false
        ));
    }

    @Override
    public List<Listener> getListeners() {
        return Collections.singletonList(playerListener);
    }

    public static LangModule get() {
        return CorePlugin.get().getModule(LangModule.class)
                .orElseThrow(() -> new ModuleNotFoundException(ID));
    }

    public static LangManager manager() {
        return get().getManager();
    }

    @Override
    public void onLoad(CorePlugin core) {
        core.getPluginLogger().info("load", "Loading lang module...");
        for (Plugin plugin : new ArrayList<>(core.getPlugins().values())) {
            registerPlugin(plugin);
        }
        core.getPluginLogger().info("load", "Lang module loaded!");
    }

    @Override
    public void onEnable(CorePlugin core) {
        ReloadCause.registerGlobalCause(new ReloadCause(ID));

        manager.setHost(core.getHost());
        manager.reloadSettings();
        connectDatabase(core);
        core.getPlatform().getTextProvider().registerProcessor(textProcessor);

        for (PlatformPlayer player : new ArrayList<>(core.getPlatform().getOnlinePlayers())) {
            manager.handlePlayerJoin(player);
        }

        core.getPluginLogger().info("load", "Lang module enabled.");
    }

    private void connectDatabase(CorePlugin core) {
        Optional<DatabaseModule> database = core.getModule(DatabaseModule.class);
        if (!database.isPresent()) return;

        DatabaseModule module = database.get();
        Plugin host = core.getHost();

        if (module.getConfig(host) == null) {
            module.configure(host, DatabaseConfig.sqlite());
        }

        if (!module.getManager().getConnectedPlugins().containsKey(host.id())) {
            module.connectPlugin(host, LangData.class);
        } else {
            module.getManager().getTableCreator().createTableOf(host, LangData.class);
        }

        module.registerRepository(new LangDataRepository(host));
    }

    public void registerPlugin(Plugin plugin) {
        if (plugin == null) return;

        registerHooks(plugin);
        manager.loadLangsSync(plugin);
    }

    public void registerHooks(Plugin plugin) {
        if (plugin == null || plugin.getCommandManager() == null) return;

        CommandManager commandManager = plugin.getCommandManager();
        if (commandManager.getGlobalNodeProcessors().stream().noneMatch(LangCommandNodeProcessor.class::isInstance)) {
            commandManager.registerGlobalNodeProcessor(commandNodeProcessor);
        }
        if (commandManager.getSuggestionProcessors().stream().noneMatch(LangSuggestionProcessor.class::isInstance)) {
            commandManager.registerSuggestionProcessor(suggestionProcessor);
        }

        hookedPlugins.add(plugin.id());
    }

    @Override
    public void onReload(CorePlugin core, ReloadCause cause) {
        if (cause != null) {
            boolean accepted = cause.equals(ID)
                    || cause.equals("config")
                    || cause.equals(ReloadCause.ALL.getName())
                    || cause.equals(ReloadCause.MODULES);
            if (!accepted) return;
        }

        core.getPluginLogger().info("reload", "Reloading lang module...");

        manager.reloadSettings();
        manager.clear();

        for (Plugin plugin : new ArrayList<>(core.getPlugins().values())) {
            registerHooks(plugin);
            manager.loadLangsFrom(plugin);
        }

        for (PlatformPlayer player : new ArrayList<>(core.getPlatform().getOnlinePlayers())) {
            manager.handlePlayerJoin(player);
        }
    }

    @Override
    public void onDisable(CorePlugin core) {
        core.getPlatform().getTextProvider().unregisterProcessor(textProcessor);

        for (Plugin plugin : new ArrayList<>(core.getPlugins().values())) {
            CommandManager commandManager = plugin.getCommandManager();
            if (commandManager == null) continue;
            commandManager.unregisterNodeProcessor(commandNodeProcessor);
            commandManager.unregisterSuggestionProcessor(suggestionProcessor);
        }

        hookedPlugins.clear();
        manager.clear();

        core.getPluginLogger().info("info", "Lang module disabled.");
    }
}
