package com.xg7plugins.api.command.node;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.*;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.command.annotation.arguments.Suggestions;
import com.xg7plugins.api.command.condition.CommandCondition;
import com.xg7plugins.api.command.annotation.*;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.reflection.ReflectionObject;

import java.lang.reflect.Parameter;
import java.util.*;
import java.util.stream.Collectors;

public class CommandTreeBuilder {

    public CommandNode build(Plugin plugin, Command command, List<CommandCondition> conditions, List<CommandNodeProcessor> processors) {
        ReflectionClass rClass = ReflectionClass.of(command.getClass());
        ReflectionObject rObject = ReflectionObject.of(command);

        CommandInfo info = rClass.getAnnotation(CommandInfo.class);
        if (info == null) {
            throw new IllegalArgumentException("Command class " + command.getClass().getName() + " must be annotated with @CommandInfo");
        }

        CommandNode root = new CommandNode(rClass, info.id(), info.description(), info.permission(), "");
        root.addAliases(info.aliases());

        if (!shouldRegister(plugin, root, conditions)) {
            return null;
        }

        populateNode(plugin, root, rClass, rObject, conditions, processors);

        for (CommandNodeProcessor processor : processors) {
            processor.process(plugin, root);
        }

        return root;
    }

    private void populateNode(Plugin plugin, CommandNode node, ReflectionClass rClass, ReflectionObject command,
                              List<CommandCondition> conditions, List<CommandNodeProcessor> processors) {

        for (ReflectionMethod method : rClass.getMethods()) {

            if (method.hasAnnotation(Default.class)) {
                Default def = method.getAnnotation(Default.class);
                String syntax = def.value().trim();

                node.setMethod(method);
                node.setRawSyntax(syntax);
                node.setArgs(parseArguments(method, syntax));
                continue;
            }

            if (method.hasAnnotation(SubcommandInfo.class)) {
                SubcommandInfo subInfo = method.getAnnotation(SubcommandInfo.class);
                ParsedHeader subHeader = parseHeader(subInfo.value());

                CommandNode childNode = new CommandNode(subHeader.id, subInfo.description(), subInfo.permission(), subHeader.rawSyntax);
                childNode.setMethod(method);
                childNode.setArgs(parseArguments(method, subHeader.rawSyntax));
                childNode.addAliases(subInfo.aliases());

                node.addChild(childNode);

                if (!shouldRegister(plugin, childNode, conditions)) {
                    node.getChildren().remove(childNode.getId());
                    node.getPrimaryChildren().remove(childNode);
                    continue;
                }

                for (String alias : subInfo.aliases()) {
                    node.registerChildAlias(alias, childNode);
                }

                for (CommandNodeProcessor processor : processors) {
                    processor.process(plugin, node);
                }
            }
        }

        for (SubCommand subCommand : getSubCommands(command)) {
            ReflectionClass subClass = ReflectionClass.of(subCommand.getClass());
            ReflectionObject subObj = ReflectionObject.of(subCommand);

            CommandInfo subInfo = subClass.getAnnotation(CommandInfo.class);
            if (subInfo == null) continue;

            CommandNode subCommandRoot = new CommandNode(rClass, subInfo.id(), subInfo.description(), subInfo.permission(), "");

            subCommandRoot.addAliases(subInfo.aliases());

            if (!shouldRegister(plugin, subCommandRoot, conditions)) {
                continue;
            }

            populateNode(plugin, subCommandRoot, rClass, subObj, conditions, processors);

            for (CommandNodeProcessor processor : processors) {
                processor.process(plugin, subCommandRoot);
            }

            node.addChild(subCommandRoot);

        }

        if (!node.hasExecutor() && !node.getPrimaryChildren().isEmpty()) {
            String childrenSyntax = node.getPrimaryChildren().stream()
                    .map(CommandNode::getId)
                    .collect(Collectors.joining("|", "<", ">"));
            node.setRawSyntax(childrenSyntax);
        }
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
                throw new IllegalStateException("@Greedy can only be used on the last parameter of " + method.getMethod().getName());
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
        String[] parts = trimmed.split("\\s+", 2);
        String id = parts[0].toLowerCase();
        String syntax = parts.length > 1 ? parts[1] : "";
        return new ParsedHeader(id, syntax);
    }

    private boolean shouldRegister(Plugin plugin, CommandNode node, List<CommandCondition> conditions) {
        for (CommandCondition condition : conditions) {
            if (!condition.shouldRegister(plugin, node)) {
                return false;
            }
        }
        return true;
    }

    private List<SubCommand> getSubCommands(ReflectionObject rObject) {
        Object instance = rObject.getObject();

        List<SubCommand> subCommands = new ArrayList<>();

        if (instance instanceof Command) {
            CommandInfo info = rObject.getRClass().getAnnotation(CommandInfo.class);

            for (Class<SubCommand> subCommandClass : info.subcommands()) {
                subCommands.add((SubCommand) ReflectionClass.of(subCommandClass).newInstance().getObject());
            }

        }

        return subCommands;
    }

    private static class ParsedHeader {
        final String id;
        final String rawSyntax;

        ParsedHeader(String id, String rawSyntax) {
            this.id = id;
            this.rawSyntax = rawSyntax;
        }
    }
}