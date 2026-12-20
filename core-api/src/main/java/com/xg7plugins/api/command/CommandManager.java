package com.xg7plugins.api.command;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.command.argument.impl.*;
import com.xg7plugins.api.command.audit.CommandAuditLog;
import com.xg7plugins.api.command.completer.CommandTabCompleter;
import com.xg7plugins.api.command.completer.SuggestionProcessor;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.command.help.HelpSender;
import com.xg7plugins.api.command.node.*;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.countdown.CountdownService;
import com.xg7plugins.api.services.countdown.command.confirm.ConfirmHook;
import com.xg7plugins.api.services.countdown.command.confirm.ConfirmProcessor;
import com.xg7plugins.api.services.countdown.command.warmup.WarmupProcessor;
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
    private final Map<Class<? extends CommandNodeProcessor>, CommandNodeProcessor> nodeProcessorMap = new HashMap<>();
    private final List<CommandNodeProcessor> globalNodeProcessors = new ArrayList<>();
    private final Map<Class<? extends CommandExecutionCondition>, CommandExecutionCondition> executionConditionMap = new HashMap<>();
    private final List<CommandExecutionCondition> globalExecutionConditions = new ArrayList<>();
    private final Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> registrationHooks = new HashMap<>();
    private final Map<Class<? extends CommandProcessor>, CommandProcessor> executionProcessors = new HashMap<>();
    private final Map<String, Function<CommandActor, Collection<String>>> suggestionProviders = new HashMap<>();
    private final List<SuggestionProcessor> suggestionProcessors = new ArrayList<>();

    private final CommandAuditLog auditLog = new CommandAuditLog(this);

    private final CommandTreeBuilder treeBuilder = new CommandTreeBuilder();
    private final CommandTabCompleter tabCompleter = new CommandTabCompleter(this);
    private final CommandExecutor commandExecutor = new CommandExecutor(this);
    private final HelpSender helpSender = new HelpSender();

    @Setter
    private CommandAliasProvider aliasProvider = CommandAliasProvider.defaultProvider();


    public void registerArgumentResolver(Class<?> type, ArgumentResolver<?> resolver) {
        argumentResolvers.put(type, resolver);
    }

    public void registerDefaultExtensions() {

        //Argument resolvers

        Arrays.stream(Parser.values()).forEach(p -> {
            ParserArgumentResolver<?> resolver = new ParserArgumentResolver<>(p);
            p.getClasses().forEach(c -> argumentResolvers.put(c, resolver));
        });
        argumentResolvers.put(OfflinePlatformPlayer.class, new OfflinePlatformPlayerResolver());
        argumentResolvers.put(PlatformPlayer.class, new PlatformPlayerResolver());
        argumentResolvers.put(Plugin.class, new PluginResolver());

        argumentResolvers.put(UUID.class, ArgumentResolver.of(UUID::fromString, "UUID"));
        argumentResolvers.put(Time.class, ArgumentResolver.of(Time::fromString, "Time"));

        // Processors

        CountdownService service = plugin.getPlatform().getCore().getService(CountdownService.class);

        ConfirmProcessor processor = new ConfirmProcessor(service);
        executionProcessors.put(ConfirmProcessor.class, processor);
        executionProcessors.put(WarmupProcessor.class, new WarmupProcessor(service));

        // Hooks

        registrationHooks.put(ConfirmHook.class, new ConfirmHook(processor));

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

    public void registerNodeProcessor(CommandNodeProcessor processor) {
        nodeProcessorMap.put(processor.getClass(), processor);
    }

    public void registerGlobalNodeProcessor(CommandNodeProcessor processor) {
        nodeProcessorMap.put(processor.getClass(), processor);
        globalNodeProcessors.add(processor);
    }

    public void registerExecutionCondition(CommandExecutionCondition condition) {
        executionConditionMap.put(condition.getClass(), condition);
    }

    public void registerGlobalExecutionCondition(CommandExecutionCondition condition) {
        executionConditionMap.put(condition.getClass(), condition);
        globalExecutionConditions.add(condition);
    }

    public void registerCommandRegistrationHook(CommandRegistrationHook processor) {
        registrationHooks.put(processor.getClass(), processor);
    }

    public boolean register(Command command) {
        CommandNode root = treeBuilder.build(plugin, command, nodeProcessorMap, globalNodeProcessors,
                executionConditionMap, registrationHooks, executionProcessors);
        if (root == null) {
            plugin.getPluginLogger().info("commands",
                    "Command §e" + command.getClass().getSimpleName() + " §7was not built (skipped by builder).");
            return false;
        }

        rootCommands.put(root.getId(), root);
        for (String alias : root.getAliases()) {
            rootCommands.put(StringCases.toLowerCase(alias), root);
        }

        if (mainCommandNode != null) mainCommandNode.attachRoot(root);

        plugin.getPluginLogger().info("commands", "Built command tree §b/" + root.getId()
                + " §8(§a" + root.getCommandMethods().size() + " executors§8, §a"
                + root.getPrimaryChildren().size() + " subcommands§8"
                + (root.getAliases().isEmpty() ? "" : ", aliases=" + root.getAliases()) + ")");

        plugin.getPlatform().getCommandRegistrar().register(plugin, root);
        return true;
    }

    public void registerSuggestionProvider(String key, Supplier<Collection<String>> provider) {
        suggestionProviders.put(StringCases.toLowerCase(key), actor -> provider.get());
    }

    public void registerSuggestionProvider(String key, Function<CommandActor, Collection<String>> provider) {
        suggestionProviders.put(StringCases.toLowerCase(key), provider);
    }

    public void registerSuggestionProcessor(SuggestionProcessor processor) {
        suggestionProcessors.add(processor);
    }

    public void unregisterNodeProcessor(CommandNodeProcessor processor) {
        if (processor == null) return;
        nodeProcessorMap.values().removeIf(existing -> existing == processor);
        globalNodeProcessors.remove(processor);
    }

    public void unregisterExecutionCondition(CommandExecutionCondition condition) {
        if (condition == null) return;
        executionConditionMap.values().removeIf(existing -> existing == condition);
        globalExecutionConditions.remove(condition);
    }

    public void unregisterSuggestionProcessor(SuggestionProcessor processor) {
        suggestionProcessors.remove(processor);
    }

    public void initMainCommand(MainCommand mainCommand) {
        this.mainCommandNode = treeBuilder.buildDynamic(
                plugin,
                mainCommand,
                plugin.getMetadata().mainCommandName(),
                "Main command of " + plugin.id(),
                "",
                plugin.getMetadata().mainCommandAliases(),
                nodeProcessorMap,
                globalNodeProcessors,
                executionConditionMap,
                registrationHooks,
                executionProcessors
        );

        if (mainCommandNode == null) {
            plugin.getPluginLogger().info("commands",
                    "Main command §e/" + plugin.getMetadata().mainCommandName() + " §7was not built (skipped by builder).");
            return;
        }


        for (CommandNode existingRoot : new HashSet<>(rootCommands.values())) {
            if (existingRoot != mainCommandNode) mainCommandNode.attachRoot(existingRoot);
        }

        rootCommands.put(mainCommandNode.getId(), mainCommandNode);
        for (String alias : mainCommandNode.getAliases()) rootCommands.put(StringCases.toLowerCase(alias), mainCommandNode);

        plugin.getPlatform().getCommandRegistrar().register(plugin, mainCommandNode);
    }

}