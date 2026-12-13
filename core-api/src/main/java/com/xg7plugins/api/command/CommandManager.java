package com.xg7plugins.api.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.command.argument.impl.*;
import com.xg7plugins.api.command.completer.CommandTabCompleter;
import com.xg7plugins.api.command.completer.SuggestionProcessor;
import com.xg7plugins.api.command.condition.CommandCondition;
import com.xg7plugins.api.command.help.HelpSender;
import com.xg7plugins.api.command.node.*;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.Parser;
import com.xg7plugins.api.utils.time.Time;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

@Getter
@RequiredArgsConstructor
public class CommandManager {

    private final Plugin plugin;

    private final Map<String, CommandNode> rootCommands = new HashMap<>();
    private CommandNode mainCommandNode;

    private final Map<Class<?>, ArgumentResolver<?>> argumentResolvers = new HashMap<>();
    private final Map<Class<? extends CommandCondition>, CommandCondition> commandConditions = new HashMap<>();
    private final List<CommandCondition> globalConditions = new ArrayList<>();
    private final Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> registrationHooks = new HashMap<>();
    private final Map<String, Function<CommandActor, Collection<String>>> suggestionProviders = new HashMap<>();
    private final List<SuggestionProcessor> suggestionProcessors = new ArrayList<>();

    private final CommandTreeBuilder treeBuilder = new CommandTreeBuilder();
    private final CommandTabCompleter tabCompleter = new CommandTabCompleter(this);
    private final CommandExecutor commandExecutor = new CommandExecutor(this);
    private final HelpSender helpSender = new HelpSender();

    @Setter
    private CommandAliasProvider aliasProvider = CommandAliasProvider.defaultProvider();


    public void registerArgumentResolver(Class<?> type, ArgumentResolver<?> resolver) {
        argumentResolvers.put(type, resolver);
    }

    public void registerDefaultArgumentResolvers() {
        Arrays.stream(Parser.values()).forEach(p -> {
            ParserArgumentResolver<?> resolver = new ParserArgumentResolver<>(p);
            p.getClasses().forEach(c -> argumentResolvers.put(c, resolver));
        });
        argumentResolvers.put(OfflinePlatformPlayer.class, new OfflinePlatformPlayerResolver());
        argumentResolvers.put(PlatformPlayer.class, new PlatformPlayerResolver());
        argumentResolvers.put(Plugin.class, new PluginResolver());

        argumentResolvers.put(UUID.class, ArgumentResolver.of(UUID::fromString, "UUID"));
        argumentResolvers.put(Time.class, ArgumentResolver.of(Time::fromString, "Time"));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> ArgumentResolver<T> getArgumentResolver(Class<T> clazz) {
        ArgumentResolver<?> resolver = argumentResolvers.get(clazz);
        if (resolver != null) {
            return (ArgumentResolver<T>) resolver;
        }

        if (clazz.isEnum()) {
            ArgumentResolver<T> enumResolver = new EnumArgumentResolver(clazz);
            argumentResolvers.put(clazz, enumResolver);
            return enumResolver;
        }

        return null;
    }

    public void registerCondition(CommandCondition condition) {
        commandConditions.put(condition.getClass(), condition);
    }

    public void registerGlobalCondition(CommandCondition condition) {
        commandConditions.put(condition.getClass(), condition);
        globalConditions.add(condition);
    }

    public void registerCommandRegistrationHook(CommandRegistrationHook processor) {
        registrationHooks.put(processor.getClass(), processor);
    }

    public void register(Command command) {
        CommandNode root = treeBuilder.build(plugin, command, commandConditions, globalConditions, registrationHooks);
        if (root == null) return;

        rootCommands.put(root.getId(), root);

        if (mainCommandNode != null) mainCommandNode.attachRoot(root);

        plugin.getPlatform().registerPlatformCommand(plugin, root);
    }

    public void registerSuggestionProvider(String key, Supplier<Collection<String>> provider) {
        suggestionProviders.put(key.toLowerCase(), actor -> provider.get());
    }

    public void registerSuggestionProvider(String key, Function<CommandActor, Collection<String>> provider) {
        suggestionProviders.put(key.toLowerCase(), provider);
    }

    public void registerSuggestionProcessor(SuggestionProcessor processor) {
        suggestionProcessors.add(processor);
    }

    public void initMainCommand(MainCommand mainCommand) {
        this.mainCommandNode = treeBuilder.buildDynamic(
                plugin,
                mainCommand,
                plugin.description().mainCommandName(),
                "Main command of " + plugin.name(),
                "",
                plugin.description().mainCommandAliases(),
                commandConditions,
                globalConditions,
                registrationHooks
        );


        for (CommandNode existingRoot : new HashSet<>(rootCommands.values())) {
            if (existingRoot != mainCommandNode) mainCommandNode.attachRoot(existingRoot);
        }

        rootCommands.put(mainCommandNode.getId(), mainCommandNode);
        for (String alias : mainCommandNode.getAliases()) rootCommands.put(alias.toLowerCase(), mainCommandNode);

        plugin.getPlatform().registerPlatformCommand(plugin, mainCommandNode);
    }

}