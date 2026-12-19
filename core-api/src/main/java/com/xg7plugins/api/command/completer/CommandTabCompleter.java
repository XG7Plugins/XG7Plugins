package com.xg7plugins.api.command.completer;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.command.node.CommandMethod;
import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CommandTabCompleter {

    private final CommandManager commandManager;

    public List<String> completeRootCommands(CommandActor actor, String currentInput) {
        if (currentInput == null) return Collections.emptyList();

        String lowerInput = StringCases.toLowerCase(currentInput);

        List<String> rootCandidates = commandManager.getRootCommands().values().stream()
                .distinct()
                .filter(node -> commandManager.getCommandExecutor().canBeSuggested(actor, node))
                .flatMap(node -> {
                    List<String> names = new ArrayList<>();
                    names.add(node.getId());
                    names.addAll(node.getAliases());
                    return names.stream();
                })
                .collect(Collectors.toList());

        rootCandidates = applyProcessors(actor, null, null, rootCandidates);

        return rootCandidates.stream()
                .filter(name -> name != null && StringCases.toLowerCase(name).startsWith(lowerInput))
                .distinct()
                .sorted(Comparator
                        .<String, Boolean>comparing(name -> !StringCases.toLowerCase(name).startsWith(lowerInput))
                        .thenComparing(String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public List<String> complete(CommandActor actor, String rootLabel, String[] args) {
        CommandNode current = commandManager.getRootCommands().get(StringCases.toLowerCase(rootLabel));
        if (current == null) {
            return Collections.emptyList();
        }

        if (args.length == 0) {
            return completeRootCommands(actor, rootLabel);
        }

        int argIndex = 0;
        while (argIndex < args.length - 1) {
            Optional<CommandNode> next = current.getChild(args[argIndex]);
            if (!next.isPresent()) break;
            current = next.get();
            argIndex++;
        }

        String rawCurrentInput = args[args.length - 1];
        List<String> candidates = new ArrayList<>();

        if (argIndex == args.length - 1) {
            List<String> subSuggestions = new ArrayList<>();
            for (CommandNode child : current.getPrimaryChildren()) {
                if (!commandManager.getCommandExecutor().getPreProcessState(actor, child).isError()) {
                    subSuggestions.add(child.getId());
                }
            }

            subSuggestions = applyProcessors(actor, current, null, subSuggestions);
            candidates.addAll(subSuggestions);
        }

        if (current.hasExecutor() && !commandManager.getCommandExecutor().getPreProcessState(actor, current).isError()) {
            int argPos = (args.length - 1) - argIndex;

            for (CommandMethod exec : current.getCommandMethods()) {

                if (commandManager.getCommandExecutor().getMethodPreProcessState(actor, current, exec).isError()) continue;


                List<CommandArg> methodArgs = exec.getArgs();
                if (methodArgs.isEmpty()) continue;

                if (!matchesPreviousArgs(actor, methodArgs, args, argIndex, argPos)) {
                    continue;
                }

                CommandArg targetArg = null;
                if (argPos < methodArgs.size()) targetArg = methodArgs.get(argPos);
                else if (methodArgs.get(methodArgs.size() - 1).isGreedy()) targetArg = methodArgs.get(methodArgs.size() - 1);

                if (targetArg != null) {
                    List<String> argSuggestions = new ArrayList<>(resolveRawSuggestions(actor, targetArg, rawCurrentInput));
                    argSuggestions = applyProcessors(actor, current, targetArg, argSuggestions);
                    candidates.addAll(argSuggestions);
                }
            }
        }

        return candidates.stream()
                .filter(s -> s != null && StringCases.toLowerCase(s).startsWith(StringCases.toLowerCase(rawCurrentInput)))
                .distinct()
                .collect(Collectors.toList());
    }

    private boolean matchesPreviousArgs(CommandActor actor, List<CommandArg> methodArgs,
                                        String[] args, int argIndex, int argPos) {
        for (int i = 0; i < argPos; i++) {
            if (i >= methodArgs.size()) return methodArgs.get(methodArgs.size() - 1).isGreedy();

            CommandArg prevArg = methodArgs.get(i);
            if (prevArg.isGreedy()) return true;

            ArgumentResolver<?> resolver = commandManager.getArgumentResolver(prevArg.getType());
            if (resolver != null) {
                try {
                    resolver.resolve(actor, args[argIndex + i]);
                } catch (Exception e) {
                    return false;
                }
            }
        }
        return true;
    }

    private List<String> applyProcessors(CommandActor actor, CommandNode node, CommandArg arg, List<String> suggestions) {
        List<String> result = suggestions;
        for (SuggestionProcessor processor : commandManager.getSuggestionProcessors()) {
            result = processor.process(actor, node, arg, result);
        }
        return result;
    }

    private Collection<String> resolveRawSuggestions(CommandActor actor, CommandArg arg, String currentInput) {
        if (arg.getSuggestions() != null && !arg.getSuggestions().isEmpty()) return arg.getSuggestions();

        if (arg.getSuggestionProviderID() != null && !arg.getSuggestionProviderID().isEmpty()) {
            Function<CommandActor, Collection<String>> provider = commandManager.getSuggestionProviders().get(StringCases.toLowerCase(arg.getSuggestionProviderID()));
            if (provider != null) {
                Collection<String> provided = provider.apply(actor);
                return provided != null ? provided : Collections.emptyList();
            }
        }

        ArgumentResolver<?> resolver = commandManager.getArgumentResolver(arg.getType());
        if (resolver != null) {
            return resolver.tabComplete(actor, currentInput);
        }

        return Collections.emptyList();
    }
}