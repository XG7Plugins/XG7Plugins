package com.xg7plugins.api.command.node;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.*;
import com.xg7plugins.api.command.annotation.*;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.command.annotation.arguments.Suggestions;
import com.xg7plugins.api.command.annotation.conditions.CommandConditionLink;
import com.xg7plugins.api.command.annotation.hooks.CommandRegistrationHookLink;
import com.xg7plugins.api.command.annotation.processors.CommandProcessorLink;
import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.condition.CommandCondition;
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
                             Map<Class<? extends CommandCondition>, CommandCondition> conditionMap,
                             List<CommandCondition> globalConditions,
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
        root.getConditions().addAll(extractConditions(rClass.getAnnotations(), conditionMap));
        root.getConditions().addAll(globalConditions);

        if (!shouldRegister(plugin, root)) {
            plugin.getPluginLogger().info("commands", "Skipped §e/" + info.id() + " §7(a registration condition refused it).");
            return null;
        }

        populateNode(plugin, root, rClass, rObject, conditionMap, globalConditions, hooks, processorMap);

        return root;
    }

    public CommandNode buildDynamic(Plugin plugin, Command commandInstance,
                                    String id, String description, String permission, List<String> aliases,
                                    Map<Class<? extends CommandCondition>, CommandCondition> conditionMap,
                                    List<CommandCondition> globalConditions,
                                    Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks,
                                    Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {
        ReflectionClass rClass = ReflectionClass.of(commandInstance.getClass());
        ReflectionObject rObject = ReflectionObject.of(commandInstance);

        CommandNode root = new CommandNode(id, plugin, description, permission, rClass);
        root.addAliases(aliases);
        root.getConditions().addAll(extractConditions(rClass.getAnnotations(), conditionMap));

        populateNode(plugin, root, rClass, rObject, conditionMap, globalConditions, hooks, processorMap);

        return root;
    }

    private void populateNode(Plugin plugin, CommandNode node, ReflectionClass rClass, ReflectionObject instance,
                              Map<Class<? extends CommandCondition>, CommandCondition> conditionMap,
                              List<CommandCondition> globalConditions,
                              Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks,
                              Map<Class<? extends CommandProcessor>, CommandProcessor> processorMap) {

        Collection<CommandCondition> classConditions = extractConditions(rClass.getAnnotations(), conditionMap);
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
                exec.getConditions().addAll(mergeConditions(method.getAnnotations(), classConditions, conditionMap));
                exec.getProcessors().addAll(mergeProcessors(method.getAnnotations(), classProcessors, processorMap));

                node.addMethod(exec);
                runHooks(plugin, node, exec, method.getAnnotations(), classHooks, hooks);
                continue;
            }

            if (method.hasAnnotation(SubcommandInfo.class)) {
                SubcommandInfo subInfo = method.getAnnotation(SubcommandInfo.class);
                ParsedHeader subHeader = parseHeader(subInfo.value());
                annotatedMethods++;

                if (subHeader.path.isEmpty()) {
                    CommandMethod exec = new CommandMethod(rClass, method, subHeader.rawSyntax);
                    exec.getArgs().addAll(parseArguments(method, subHeader.rawSyntax));
                    exec.getConditions().addAll(mergeConditions(method.getAnnotations(), classConditions, conditionMap));
                    exec.getProcessors().addAll(mergeProcessors(method.getAnnotations(), classProcessors, processorMap));

                    node.addMethod(exec);
                    runHooks(plugin, node, exec, method.getAnnotations(), classHooks, hooks);
                    continue;
                }

                CommandNode childNode = resolveOrCreatePath(plugin, node, subHeader.path, subInfo, rClass, globalConditions);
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
                exec.getConditions().addAll(mergeConditions(method.getAnnotations(), classConditions, conditionMap));
                exec.getProcessors().addAll(mergeProcessors(method.getAnnotations(), classProcessors, processorMap));

                childNode.addMethod(exec);
                runHooks(plugin, childNode, exec, method.getAnnotations(), classHooks, hooks);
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
            subCommandRoot.getConditions().addAll(extractConditions(subClass.getAnnotations(), conditionMap));
            subCommandRoot.getConditions().addAll(globalConditions);

            if (!shouldRegister(plugin, subCommandRoot)) {
                plugin.getPluginLogger().info("commands", "Skipped §e/" + subCommandRoot.getFullSyntax() + " §7(a registration condition refused it).");
                continue;
            }

            populateNode(plugin, subCommandRoot, subClass, subObj, conditionMap, globalConditions, hooks, processorMap);

            node.addChild(subCommandRoot);
            for (String alias : subInfo.aliases()) node.registerChildAlias(alias, subCommandRoot);
        }
    }

    private CommandNode resolveOrCreatePath(Plugin plugin, CommandNode root, List<String> path,
                                            SubcommandInfo subInfo, ReflectionClass rClass,
                                            List<CommandCondition> globalConditions) {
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

                next.getConditions().addAll(globalConditions);

                if (!shouldRegister(plugin, next)) {
                    plugin.getPluginLogger().info("commands", "Skipped §e/" + next.getFullSyntax() + " §7(a registration condition refused it).");
                    current.getChildren().remove(next.getId());
                    current.getPrimaryChildren().remove(next);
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
                          Map<Class<? extends CommandRegistrationHook>, CommandRegistrationHook> hooks) {
        Set<CommandRegistrationHook> merged = new LinkedHashSet<>(extractHooks(methodAnnotations, hooks));
        merged.addAll(classHooks);

        for (CommandRegistrationHook hook : merged) {
            hook.onRegister(plugin, node, exec);
        }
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

    private List<CommandCondition> mergeConditions(Annotation[] methodAnnotations,
                                                   Collection<CommandCondition> classConditions,
                                                   Map<Class<? extends CommandCondition>, CommandCondition> conditionMap) {
        Set<CommandCondition> merged = new LinkedHashSet<>(extractConditions(methodAnnotations, conditionMap));
        merged.addAll(classConditions);
        return new ArrayList<>(merged);
    }

    private Collection<CommandCondition> extractConditions(Annotation[] annotations,
                                                           Map<Class<? extends CommandCondition>, CommandCondition> conditionMap) {
        if (annotations == null || annotations.length == 0) {
            return Collections.emptyList();
        }

        Set<CommandCondition> found = new LinkedHashSet<>();
        for (Annotation annotation : annotations) {
            CommandConditionLink meta = annotation instanceof CommandConditionLink
                    ? (CommandConditionLink) annotation
                    : annotation.annotationType().getAnnotation(CommandConditionLink.class);

            if (meta != null) {
                CommandCondition condition = conditionMap.computeIfAbsent(
                        meta.value(),
                        clazz -> (CommandCondition) ReflectionClass.of(clazz).newInstance().getObject()
                );
                found.add(condition);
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

    private boolean shouldRegister(Plugin plugin, CommandNode node) {
        return node.getConditions().stream().allMatch(c -> c.shouldRegister(plugin, node));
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