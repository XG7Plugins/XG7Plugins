package com.xg7plugins.api.command.node;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.*;
import com.xg7plugins.api.command.annotation.*;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.command.annotation.arguments.Suggestions;
import com.xg7plugins.api.command.annotation.conditions.CommandExecutionConditionLink;
import com.xg7plugins.api.command.annotation.hooks.CommandRegistrationHookLink;
import com.xg7plugins.api.command.annotation.processors.CommandNodeProcessorLink;
import com.xg7plugins.api.command.annotation.processors.CommandProcessorLink;
import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.reflection.ReflectionObject;

import java.lang.annotation.Annotation;
import java.lang.reflect.Parameter;
import java.util.*;

public class CommandTreeBuilder {

    public CommandNode build(Plugin plugin, Command command,
                             Map<Class<? extends CommandNodeProcessor>, CommandNodeProcessor> nodeProcessorMap,
                             List<CommandNodeProcessor> globalNodeProcessors,
                             Map<Class<? extends CommandExecutionCondition>, CommandExecutionCondition> executionConditionMap,
                             Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks,
                             Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {

        if (!command.shouldRegister()) {
            plugin.getPluginLogger().info("commands",
                    "Skipped §e" + command.getClass().getSimpleName() + " §7(shouldRegister=false).");
            return null;
        }

        ReflectionClass rClass = ReflectionClass.of(command.getClass());
        ReflectionObject rObject = ReflectionObject.of(command);

        CommandInfo info = rClass.getAnnotation(CommandInfo.class);
        if (info == null) {
            throw new IllegalArgumentException("Command class " + command.getClass().getName() + " must be annotated with @CommandInfo");
        }

        CommandNode root = new CommandNode(info.id(), plugin, info.description(), info.permission(), rClass);
        root.addAliases(info.aliases());
        root.getNodeProcessors().addAll(extractNodeProcessors(rClass.getAnnotations(), nodeProcessorMap));
        root.getNodeProcessors().addAll(globalNodeProcessors);
        root.getExecutionConditions().addAll(extractExecutionConditions(rClass.getAnnotations(), executionConditionMap));

        if (!processNode(plugin, root)) {
            plugin.getPluginLogger().info("commands", "Skipped §e/" + info.id() + " §7(a node processor refused it).");
            return null;
        }

        populateNode(plugin, root, rClass, rObject, nodeProcessorMap, globalNodeProcessors,
                executionConditionMap, hooks, processorMap);

        return root;
    }

    public CommandNode buildDynamic(Plugin plugin, Command commandInstance,
                                    String id, String description, String permission, List<String> aliases,
                                    Map<Class<? extends CommandNodeProcessor>, CommandNodeProcessor> nodeProcessorMap,
                                    List<CommandNodeProcessor> globalNodeProcessors,
                                    Map<Class<? extends CommandExecutionCondition>, CommandExecutionCondition> executionConditionMap,
                                    Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks,
                                    Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {
        ReflectionClass rClass = ReflectionClass.of(commandInstance.getClass());
        ReflectionObject rObject = ReflectionObject.of(commandInstance);

        CommandNode root = new CommandNode(id, plugin, description, permission, rClass);
        root.addAliases(aliases);
        root.getNodeProcessors().addAll(extractNodeProcessors(rClass.getAnnotations(), nodeProcessorMap));
        root.getNodeProcessors().addAll(globalNodeProcessors);
        root.getExecutionConditions().addAll(extractExecutionConditions(rClass.getAnnotations(), executionConditionMap));

        if (!processNode(plugin, root)) {
            plugin.getPluginLogger().info("commands", "Skipped §e/" + id + " §7(a node processor refused it).");
            return null;
        }

        populateNode(plugin, root, rClass, rObject, nodeProcessorMap, globalNodeProcessors,
                executionConditionMap, hooks, processorMap);

        return root;
    }

    private void populateNode(Plugin plugin, CommandNode node, ReflectionClass rClass, ReflectionObject instance,
                              Map<Class<? extends CommandNodeProcessor>, CommandNodeProcessor> nodeProcessorMap,
                              List<CommandNodeProcessor> globalNodeProcessors,
                              Map<Class<? extends CommandExecutionCondition>, CommandExecutionCondition> executionConditionMap,
                              Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks,
                              Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {

        Collection<CommandExecutionCondition> classExecutionConditions =
                extractExecutionConditions(rClass.getAnnotations(), executionConditionMap);
        Collection<CommandRegistrationHook> classHooks = extractHooks(rClass.getAnnotations(), hooks);
        Collection<CommandProcessor> classProcessors = extractProcessors(rClass.getAnnotations(), processorMap);

        int scannedMethods = 0;
        int annotatedMethods = 0;

        for (ReflectionMethod method : instance.getMethods()) {

            scannedMethods++;

            if (method.hasAnnotation(Default.class)) {
                Default def = method.getAnnotation(Default.class);
                String syntax = def.value().trim();
                annotatedMethods++;

                CommandMethod exec = new CommandMethod(rClass, method, syntax);
                exec.getArgs().addAll(parseArguments(method, syntax));
                exec.getExecutionConditions().addAll(mergeExecutionConditions(method.getAnnotations(), classExecutionConditions, executionConditionMap));
                exec.getProcessors().addAll(mergeProcessors(method.getAnnotations(), classProcessors, processorMap));

                node.addMethod(exec);
                runHooks(plugin, node, exec, method.getAnnotations(), classHooks, hooks, globalNodeProcessors);
                continue;
            }

            if (method.hasAnnotation(SubcommandInfo.class)) {
                SubcommandInfo subInfo = method.getAnnotation(SubcommandInfo.class);
                ParsedHeader subHeader = parseHeader(subInfo.value());
                annotatedMethods++;

                if (subHeader.path.isEmpty()) {
                    CommandMethod exec = new CommandMethod(rClass, method, subHeader.rawSyntax);
                    exec.getArgs().addAll(parseArguments(method, subHeader.rawSyntax));
                    exec.getExecutionConditions().addAll(mergeExecutionConditions(method.getAnnotations(), classExecutionConditions, executionConditionMap));
                    exec.getProcessors().addAll(mergeProcessors(method.getAnnotations(), classProcessors, processorMap));

                    node.addMethod(exec);
                    runHooks(plugin, node, exec, method.getAnnotations(), classHooks, hooks, globalNodeProcessors);
                    continue;
                }

                CommandNode childNode = resolveOrCreatePath(plugin, node, subHeader.path, subInfo, rClass, globalNodeProcessors);
                if (childNode == null) {
                    continue;
                }

                CommandNode parentOfLeaf = childNode.getParent() != null ? childNode.getParent() : node;
                for (String alias : subInfo.aliases()) {
                    if (!childNode.getAliases().contains(alias)) {
                        childNode.addAlias(alias);
                    }
                    parentOfLeaf.registerChildAlias(alias, childNode);
                }

                CommandMethod exec = new CommandMethod(rClass, method, subHeader.rawSyntax);
                exec.getArgs().addAll(parseArguments(method, subHeader.rawSyntax));
                exec.getExecutionConditions().addAll(mergeExecutionConditions(method.getAnnotations(), classExecutionConditions, executionConditionMap));
                exec.getProcessors().addAll(mergeProcessors(method.getAnnotations(), classProcessors, processorMap));

                childNode.addMethod(exec);
                runHooks(plugin, childNode, exec, method.getAnnotations(), classHooks, hooks, globalNodeProcessors);
            }
        }

        plugin.getPluginLogger().info("commands", "Scanned §b" + node.getCommandPath()
                + " §8(§a" + annotatedMethods + " annotated methods§8/§7" + scannedMethods + " scanned§8, §a"
                + node.getPrimaryChildren().size() + " subcommands§8)");

        for (SubCommand subCommand : getSubCommands(instance)) {
            if (!subCommand.shouldRegister()) continue;
            ReflectionClass subClass = ReflectionClass.of(subCommand.getClass());
            ReflectionObject subObj = ReflectionObject.of(subCommand);

            CommandInfo subInfo = subClass.getAnnotation(CommandInfo.class);
            if (subInfo == null) continue;

            CommandNode subCommandRoot = new CommandNode(subInfo.id(), plugin, subInfo.description(), subInfo.permission(), subClass);
            subCommandRoot.addAliases(subInfo.aliases());
            subCommandRoot.getNodeProcessors().addAll(extractNodeProcessors(subClass.getAnnotations(), nodeProcessorMap));
            subCommandRoot.getNodeProcessors().addAll(globalNodeProcessors);
            subCommandRoot.getExecutionConditions().addAll(extractExecutionConditions(subClass.getAnnotations(), executionConditionMap));

            if (!processNode(plugin, subCommandRoot)) {
                plugin.getPluginLogger().info("commands", "Skipped §e/" + subCommandRoot.getFullSyntax() + " §7(a node processor refused it).");
                continue;
            }

            populateNode(plugin, subCommandRoot, subClass, subObj, nodeProcessorMap, globalNodeProcessors,
                    executionConditionMap, hooks, processorMap);

            node.addChild(subCommandRoot);
            for (String alias : subInfo.aliases()) node.registerChildAlias(alias, subCommandRoot);
        }
    }

    private CommandNode resolveOrCreatePath(Plugin plugin, CommandNode root, List<String> path,
                                            SubcommandInfo subInfo, ReflectionClass rClass,
                                            List<CommandNodeProcessor> globalNodeProcessors) {
        CommandNode current = root;

        for (int i = 0; i < path.size(); i++) {
            String segment = path.get(i);
            boolean isLeaf = (i == path.size() - 1);

            CommandNode next = current.getChild(segment).orElse(null);

            if (next == null) {
                String desc = isLeaf ? subInfo.description() : "";
                String perm = isLeaf ? subInfo.permission() : "";

                next = new CommandNode(segment, plugin, desc, perm, rClass);
                current.addChild(next);

                next.getNodeProcessors().addAll(globalNodeProcessors);

                if (!processNode(plugin, next)) {
                    plugin.getPluginLogger().info("commands", "Skipped §e/" + next.getFullSyntax() + " §7(a node processor refused it).");
                    final CommandNode refused = next;
                    current.getChildren().values().removeIf(child -> child == refused);
                    current.getPrimaryChildren().removeIf(child -> child == refused);
                    return null;
                }
            } else if (isLeaf) {
                if (next.getDescription().isEmpty() && !subInfo.description().isEmpty()) {
                    next.setDescription(subInfo.description());
                }
                if (next.getPermission().isEmpty() && !subInfo.permission().isEmpty()) {
                    next.setPermission(subInfo.permission());
                }
            }

            current = next;
        }

        return current;
    }

    private void runHooks(Plugin plugin, CommandNode node, CommandMethod exec,
                          Annotation[] methodAnnotations,
                          Collection<CommandRegistrationHook> classHooks,
                          Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks,
                          List<CommandNodeProcessor> globalNodeProcessors) {
        Set<CommandRegistrationHook> merged = new LinkedHashSet<>(extractHooks(methodAnnotations, hooks));
        merged.addAll(classHooks);

        for (CommandRegistrationHook hook : merged) {
            Set<CommandNode> before = Collections.newSetFromMap(new IdentityHashMap<>());
            before.addAll(node.getPrimaryChildren());

            hook.onRegister(plugin, node, exec);

            for (CommandNode child : new ArrayList<>(node.getPrimaryChildren())) {
                if (before.contains(child)) continue;
                processHookChild(plugin, node, child, globalNodeProcessors);
            }
        }
    }

    private void processHookChild(Plugin plugin, CommandNode parent, CommandNode child,
                                  List<CommandNodeProcessor> globalNodeProcessors) {
        child.getNodeProcessors().addAll(globalNodeProcessors);

        for (CommandExecutionCondition condition : parent.getExecutionConditions()) {
            if (!child.getExecutionConditions().contains(condition)) {
                child.getExecutionConditions().add(condition);
            }
        }

        if (processNode(plugin, child)) return;

        plugin.getPluginLogger().info("commands",
                "Skipped §e/" + child.getFullSyntax() + " §7(created by a registration hook, refused by a node processor).");
        parent.getChildren().values().removeIf(existing -> existing == child);
        parent.getPrimaryChildren().removeIf(existing -> existing == child);
    }

    private boolean processNode(Plugin plugin, CommandNode node) {
        for (CommandNodeProcessor processor : node.getNodeProcessors()) {
            if (!processor.process(plugin, node)) {
                return false;
            }
        }
        return true;
    }

    private Collection<CommandRegistrationHook> extractHooks(Annotation[] annotations,
                                                             Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks) {
        if (annotations == null || annotations.length == 0) {
            return Collections.emptyList();
        }

        Set<CommandRegistrationHook> found = new LinkedHashSet<>();
        for (Annotation annotation : annotations) {
            CommandRegistrationHookLink meta = annotation instanceof CommandRegistrationHookLink
                    ? (CommandRegistrationHookLink) annotation
                    : annotation.annotationType().getAnnotation(CommandRegistrationHookLink.class);

            if (meta != null) {
                CommandRegistrationHook hook = hooks.computeIfAbsent(
                        meta.value(),
                        clazz -> (CommandRegistrationHook) ReflectionClass.of(clazz).newInstance().getObject()
                );
                found.add(hook);
            }
        }
        return found;
    }

    private List<CommandProcessor> mergeProcessors(Annotation[] methodAnnotations,
                                                   Collection<CommandProcessor> classProcessors,
                                                   Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {
        Set<CommandProcessor> merged = new LinkedHashSet<>(extractProcessors(methodAnnotations, processorMap));
        merged.addAll(classProcessors);
        return new ArrayList<>(merged);
    }

    private Collection<CommandProcessor> extractProcessors(Annotation[] annotations,
                                                           Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {
        if (annotations == null || annotations.length == 0) {
            return Collections.emptyList();
        }

        Set<CommandProcessor> found = new LinkedHashSet<>();
        for (Annotation annotation : annotations) {
            CommandProcessorLink meta = annotation instanceof CommandProcessorLink
                    ? (CommandProcessorLink) annotation
                    : annotation.annotationType().getAnnotation(CommandProcessorLink.class);

            if (meta != null) {
                CommandProcessor processor = processorMap.computeIfAbsent(
                        meta.value(),
                        clazz -> (CommandProcessor) ReflectionClass.of(clazz).newInstance().getObject()
                );
                found.add(processor);
            }
        }
        return found;
    }

    private List<CommandExecutionCondition> mergeExecutionConditions(Annotation[] methodAnnotations,
                                                                     Collection<CommandExecutionCondition> classConditions,
                                                                     Map<Class<? extends CommandExecutionCondition>, CommandExecutionCondition> conditionMap) {
        Set<CommandExecutionCondition> merged = new LinkedHashSet<>(extractExecutionConditions(methodAnnotations, conditionMap));
        merged.addAll(classConditions);
        return new ArrayList<>(merged);
    }

    private Collection<CommandExecutionCondition> extractExecutionConditions(Annotation[] annotations,
                                                                            Map<Class<? extends CommandExecutionCondition>, CommandExecutionCondition> conditionMap) {
        if (annotations == null || annotations.length == 0) {
            return Collections.emptyList();
        }

        Set<CommandExecutionCondition> found = new LinkedHashSet<>();
        for (Annotation annotation : annotations) {
            CommandExecutionConditionLink meta = annotation instanceof CommandExecutionConditionLink
                    ? (CommandExecutionConditionLink) annotation
                    : annotation.annotationType().getAnnotation(CommandExecutionConditionLink.class);

            if (meta != null) {
                CommandExecutionCondition condition = conditionMap.computeIfAbsent(
                        meta.value(),
                        clazz -> (CommandExecutionCondition) ReflectionClass.of(clazz).newInstance().getObject()
                );
                found.add(condition);
            }
        }
        return found;
    }

    private Collection<CommandNodeProcessor> extractNodeProcessors(Annotation[] annotations,
                                                                   Map<Class<? extends CommandNodeProcessor>, CommandNodeProcessor> nodeProcessorMap) {
        if (annotations == null || annotations.length == 0) {
            return Collections.emptyList();
        }

        Set<CommandNodeProcessor> found = new LinkedHashSet<>();
        for (Annotation annotation : annotations) {
            CommandNodeProcessorLink meta = annotation instanceof CommandNodeProcessorLink
                    ? (CommandNodeProcessorLink) annotation
                    : annotation.annotationType().getAnnotation(CommandNodeProcessorLink.class);

            if (meta != null) {
                CommandNodeProcessor processor = nodeProcessorMap.computeIfAbsent(
                        meta.value(),
                        clazz -> (CommandNodeProcessor) ReflectionClass.of(clazz).newInstance().getObject()
                );
                found.add(processor);
            }
        }
        return found;
    }

    private List<CommandArg> parseArguments(ReflectionMethod method, String rawSyntax) {
        List<CommandArg> args = new ArrayList<>();
        Parameter[] params = method.getMethod().getParameters();
        String[] syntaxTokens = (rawSyntax == null || rawSyntax.trim().isEmpty())
                ? new String[0]
                : rawSyntax.trim().split("\\s+");

        int tokenIndex = 0;

        for (int i = 0; i < params.length; i++) {
            Parameter param = params[i];

            if (i == 0 && CommandActor.class.isAssignableFrom(param.getType())) {
                continue;
            }

            boolean isGreedy = param.isAnnotationPresent(Guloso.class);
            if (isGreedy && i != params.length - 1) {
                throw new IllegalStateException("@Guloso can only be used on the last parameter of " + method.getMethod().getName());
            }

            String argID = param.getName();
            boolean required = true;

            if (tokenIndex < syntaxTokens.length) {
                String token = syntaxTokens[tokenIndex++];
                if (token.startsWith("[") && token.endsWith("]")) {
                    required = false;
                    argID = token.substring(1, token.length() - 1);
                } else if (token.startsWith("<") && token.endsWith(">")) {
                    argID = token.substring(1, token.length() - 1);
                } else {
                    argID = token;
                }
            }

            String suggestionProviderID = null;
            Collection<String> suggestions = null;

            if (param.isAnnotationPresent(SuggestFrom.class)) {
                suggestionProviderID = param.getAnnotation(SuggestFrom.class).value();
            }

            if (param.isAnnotationPresent(Suggestions.class)) {
                suggestions = Arrays.asList(param.getAnnotation(Suggestions.class).value());
            }

            args.add(new CommandArg(argID, param.getType(), required, isGreedy, suggestionProviderID, suggestions));
        }

        return args;
    }

    private ParsedHeader parseHeader(String rawValue) {
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) {
            return new ParsedHeader(Collections.emptyList(), "");
        }

        String[] tokens = trimmed.split("\\s+");
        List<String> path = new ArrayList<>();
        int syntaxStart = tokens.length;

        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            if ((token.startsWith("<") && token.endsWith(">")) || (token.startsWith("[") && token.endsWith("]"))) {
                syntaxStart = i;
                break;
            }
            path.add(StringCases.toLowerCase(token));
        }

        String rawSyntax = syntaxStart < tokens.length
                ? String.join(" ", Arrays.copyOfRange(tokens, syntaxStart, tokens.length))
                : "";

        return new ParsedHeader(path, rawSyntax);
    }

    private List<SubCommand> getSubCommands(ReflectionObject rObject) {
        Object instance = rObject.getObject();
        List<SubCommand> subCommands = new ArrayList<>();

        if (instance instanceof Command) {
            CommandInfo info = rObject.getRClass().getAnnotation(CommandInfo.class);
            if (info != null) {
                for (Class<? extends SubCommand> subCommandClass : info.subcommands()) {
                    subCommands.add((SubCommand) ReflectionClass.of(subCommandClass).newInstance().getObject());
                }
            }
        }

        return subCommands;
    }

    private static class ParsedHeader {
        final List<String> path;
        final String rawSyntax;

        ParsedHeader(List<String> path, String rawSyntax) {
            this.path = path;
            this.rawSyntax = rawSyntax;
        }
    }
}
