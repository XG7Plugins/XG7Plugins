package com.xg7plugins.api.command;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.command.processor.CommandExecutionContext;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.AllArgsConstructor;

import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@AllArgsConstructor
public class CommandExecutor {

    private final CommandManager commandManager;

    public void execute(CommandActor actor, String label, String[] args) {
        CommandNode current = commandManager.getRootCommands().get(StringCases.toLowerCase(label));
        if (current == null) {
            CommandState.COMMAND_NOT_FOUND.send(actor);
            return;
        }

        CommandExecutionContext context = new CommandExecutionContext(commandManager.getPlugin(), actor, current, label, args);
        long start = System.currentTimeMillis();

        int argIndex = 0;
        while (argIndex < args.length) {
            Optional<CommandNode> next = current.getChild(args[argIndex]);
            if (!next.isPresent()) break;
            current = next.get();
            argIndex++;
        }
        context.setNode(current);

        CommandState state = getPreProcessState(actor, current);
        if (state.isError()) {
            context.setState(state);
            state.send(actor);
            return;
        }

        if (!current.hasExecutor()) {
            CommandState syntaxError = CommandState.syntaxError(current.getFullSyntax());
            context.setState(syntaxError);
            syntaxError.send(actor);
            return;
        }

        String[] remainingArgs = Arrays.copyOfRange(args, argIndex, args.length);
        try {
            invokeNode(start, actor, current, remainingArgs, context);
        } finally {
            if (context.getState() != CommandState.PENDING) {
                commandManager.getAuditLog().record(context, System.currentTimeMillis() - start);
            }
        }
    }

    private void invokeNode(long start, CommandActor actor, CommandNode node, String[] rawArgs, CommandExecutionContext context) {
        CommandState bestError =  getPreProcessState(actor, node);
        int bestMatchedArgs = -1;

        if (bestError.isError()) {
            context.setState(bestError);
            bestError.send(actor);
            return;
        }

        bestError = null;

        for (CommandMethod exec : node.getCommandMethods()) {
            CommandState methodState = getMethodPreProcessState(actor, node, exec);
            if (methodState.isError()) {
                if (bestError == null) bestError = methodState;
                continue;
            }

            List<CommandArg> expectedArgs = exec.getArgs();
            long requiredCount = expectedArgs.stream().filter(CommandArg::isRequired).count();
            boolean hasGreedy = !expectedArgs.isEmpty() && expectedArgs.get(expectedArgs.size() - 1).isGreedy();

            if (rawArgs.length < requiredCount || (!hasGreedy && rawArgs.length > expectedArgs.size())) {
                if (bestMatchedArgs < 0) {
                    bestError = CommandState.syntaxError(node.getFullSyntax());
                }
                continue;
            }

            context.setCommandMethod(exec);
            context.setAuditForced(false);

            final int[] matchedInThisMethod = {0};

            ReflectionMethod method = exec.getMethod();
            Parameter[] parameters = method.getParameters();
            Object[] invokeParams = new Object[parameters.length];

            int paramCursor = 0;
            if (parameters.length > 0 && CommandActor.class.isAssignableFrom(parameters[0].getType())) {
                invokeParams[0] = actor;
                paramCursor = 1;
            }

            try {
                for (int i = 0; i < expectedArgs.size(); i++) {
                    CommandArg cmdArg = expectedArgs.get(i);
                    int targetIndex = paramCursor + i;

                    if (i >= rawArgs.length) {
                        invokeParams[targetIndex] = getDefaultPrimitiveValue(cmdArg.getType());
                        continue;
                    }

                    String input = cmdArg.isGreedy()
                            ? String.join(" ", Arrays.copyOfRange(rawArgs, i, rawArgs.length))
                            : rawArgs[i];

                    ArgumentResolver<?> resolver = commandManager.getArgumentResolver(cmdArg.getType());
                    if (resolver == null) {
                        throw new IllegalStateException("No ArgumentResolver registered for type: " + cmdArg.getType().getName());
                    }

                    invokeParams[targetIndex] = resolver.resolve(actor, input);
                    matchedInThisMethod[0]++;
                }

                exec.getProcessors().forEach(cp -> cp.preRun(context));

                if (context.isAsync()) {

                    CorePlugin.get().getTaskManager().runAsync("commands", () -> {
                        Object result = method.invoke(invokeParams);
                        CommandState state = (result instanceof CommandState) ? (CommandState) result : CommandState.FINE;
                        if (state != CommandState.FINE) state.send(actor);
                        context.setState(state);
                        commandManager.getAuditLog().record(context, System.currentTimeMillis() - start);
                        exec.getProcessors().forEach(cp -> cp.postRun(context, state));
                    });

                    context.setState(CommandState.PENDING);
                    commandManager.getAuditLog().record(context, System.currentTimeMillis() - start);
                    return;
                }

                Object result = method.invoke(invokeParams);
                CommandState state = (result instanceof CommandState) ? (CommandState) result : CommandState.FINE;

                if (state != CommandState.FINE) state.send(actor);
                context.setState(state);
                exec.getProcessors().forEach(cp -> cp.postRun(context, result));
                return;
            } catch (ArgumentParseException e) {
                context.setState(e.getCommandState());
                if (matchedInThisMethod[0] > bestMatchedArgs) {
                    bestMatchedArgs = matchedInThisMethod[0];
                    bestError = e.getCommandState();
                }
            } catch (Exception e) {
                context.setState(CommandState.ERROR);
                CommandState.ERROR.send(actor);
                throw new RuntimeException(e);
            }
        }

        CommandState terminal = bestError != null ? bestError : CommandState.syntaxError(node.getFullSyntax());
        context.setState(terminal);
        terminal.send(actor);
        if (context.getCommandMethod() != null) {
            context.getCommandMethod().getProcessors().forEach(cp -> cp.postRun(context, terminal));
        }

    }

    public boolean canBeSuggested(CommandActor actor, CommandNode node) {
        if (lacksPermission(actor, node)) {
            return false;
        }

        for (CommandExecutionCondition condition : commandManager.getGlobalExecutionConditions()) {
            CommandState state = condition.test(actor, node, null);
            if (state.isError()) return false;
        }

        for (CommandExecutionCondition condition : node.getExecutionConditions()) {
            CommandState state = condition.test(actor, node, null);
            if (state.isError()) return false;
        }

        if (node.getCommandMethods().isEmpty()) return true;

        return node.getCommandMethods().stream().noneMatch(cm -> getMethodPreProcessState(actor, node, cm).isError());
    }

    private boolean lacksPermission(CommandActor actor, CommandNode node) {
        for (CommandNode current = node; current != null; current = current.getParent()) {
            if (current.getPermission() != null && !current.getPermission().isEmpty()
                    && !actor.hasPermission(current.getPermission())) {
                return true;
            }
        }
        return false;
    }

    public CommandState getPreProcessState(CommandActor actor, CommandNode node) {
        for (CommandNode current = node; current != null; current = current.getParent()) {
            if (current.getPermission() != null && !current.getPermission().isEmpty()
                    && !actor.hasPermission(current.getPermission())) {
                return CommandState.NO_PERMISSION;
            }
        }

        for (CommandExecutionCondition condition : commandManager.getGlobalExecutionConditions()) {
            CommandState state = condition.test(actor, node, null);
            if (state.isError()) {
                return state;
            }
        }

        if (node == null) return CommandState.ERROR;

        for (CommandExecutionCondition condition : node.getExecutionConditions()) {
            CommandState state = condition.test(actor, node, null);
            if (state.isError()) {
                return state;
            }
        }

        return CommandState.FINE;
    }

    public CommandState getMethodPreProcessState(CommandActor actor, CommandNode node, CommandMethod method) {

        if (method != null) {
            for (CommandExecutionCondition condition : method.getExecutionConditions()) {
                CommandState state = condition.test(actor, node, method);
                if (state.isError()) return state;
            }
        }

        return CommandState.FINE;
    }

    private Object getDefaultPrimitiveValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        if (type == float.class) return 0.0f;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return '\0';
        return null;
    }
}