package com.xg7plugins.api.command.completer;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.command.node.CommandArg;
import com.xg7plugins.api.command.node.CommandNode;
import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CommandTabCompleter {

    private final CommandManager commandManager;


    public List<String> completeRootCommands(CommandActor actor, String currentInput) {

        if (currentInput == null) return Collections.emptyList();

        final Comparator<String> SORTING_METHOD = Comparator
                .<String, Boolean>comparing(name -> !name.toLowerCase().startsWith(currentInput.toLowerCase()))
                .thenComparing(String.CASE_INSENSITIVE_ORDER);

        List<String> rootCandidates = commandManager.getRootCommands().values().stream()
                .distinct()
                .filter(node -> !commandManager.getCommandExecutor().getPreProcessState(actor, node).isError())
                .flatMap(node -> {
                    List<String> names = new ArrayList<>();
                    names.add(node.getId());
                    names.addAll(node.getAliases());
                    return names.stream();
                })
                .sorted(SORTING_METHOD)
                .collect(Collectors.toList());

        rootCandidates = applyProcessors(actor, null, null, rootCandidates);

        return rootCandidates.stream()
                .filter(name -> name != null && name.toLowerCase().startsWith(currentInput.toLowerCase()))
                .distinct()
                .sorted(SORTING_METHOD)
                .collect(Collectors.toList());
    }

    public List<String> complete(CommandActor actor, String rootLabel, String[] args) {
        CommandNode current = commandManager.getRootCommands().get(rootLabel.toLowerCase());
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

        List<CommandArg> methodArgs = current.getArgs();
        if (!methodArgs.isEmpty() && !commandManager.getCommandExecutor().getPreProcessState(actor, current).isError()) {
            int argPos = (args.length - 1) - argIndex;
            CommandArg targetArg = null;

            if (argPos < methodArgs.size()) targetArg = methodArgs.get(argPos);
            else if (methodArgs.get(methodArgs.size() - 1).isGreedy()) targetArg = methodArgs.get(methodArgs.size() - 1);

            if (targetArg != null) {
                List<String> argSuggestions = new ArrayList<>(resolveRawSuggestions(actor, targetArg, rawCurrentInput));
                argSuggestions = applyProcessors(actor, current, targetArg, argSuggestions);
                candidates.addAll(argSuggestions);
            }
        }

        return candidates.stream()
                .filter(s -> s != null && s.toLowerCase().startsWith(rawCurrentInput.toLowerCase()))
                .distinct()
                .collect(Collectors.toList());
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
            Function<CommandActor, Collection<String>> provider = commandManager.getSuggestionProviders().get(arg.getSuggestionProviderID().toLowerCase());
            if (provider != null) {
                Collection<String> provided = provider.apply(actor);
                return provided != null ? provided : Collections.emptyList();
            }
        }

        ArgumentResolver<?> resolver = commandManager.getArgumentResolvers().get(arg.getType());
        if (resolver != null) {
            return resolver.tabComplete(actor, currentInput);
        }

        return Collections.emptyList();
    }
}