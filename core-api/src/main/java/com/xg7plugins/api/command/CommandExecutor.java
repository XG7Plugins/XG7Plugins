package com.xg7plugins.api.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.command.condition.CommandCondition;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.node.CommandArg;
import com.xg7plugins.api.command.node.CommandNode;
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
        CommandNode current = commandManager.rootCommands.get(label.toLowerCase());
        if (current == null) {
            CommandState.COMMAND_NOT_FOUND.send(actor);
            return;
        }

        int argIndex = 0;
        while (argIndex < args.length) {
            Optional<CommandNode> next = current.getChild(args[argIndex]);
            if (!next.isPresent()) break;
            current = next.get();
            argIndex++;
        }

        CommandState state = getPreProcessState(actor, current);
        if (state.isError()) {
            state.send(actor);
            return;
        }

        String[] remainingArgs = Arrays.copyOfRange(args, argIndex, args.length);
        invokeNode(actor, current, remainingArgs);
    }

    private void invokeNode(CommandActor actor, CommandNode node, String[] rawArgs) {
        List<CommandArg> expectedArgs = node.getArgs();
        long requiredCount = expectedArgs.stream().filter(CommandArg::isRequired).count();

        if (rawArgs.length < requiredCount) {
            CommandState.syntaxError(node.getFullSyntax()).send(actor);
            return;
        }

        ReflectionMethod method = node.getMethod();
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

                // Se tiver @Guloso, junta todos os tokens restantes em uma única String
                String input = cmdArg.isGreedy()
                        ? String.join(" ", Arrays.copyOfRange(rawArgs, i, rawArgs.length))
                        : rawArgs[i];

                ArgumentResolver<?> resolver = commandManager.argumentResolvers.get(cmdArg.getType());
                if (resolver == null) {
                    throw new IllegalStateException("No ArgumentResolver registered for type: " + cmdArg.getType().getName());
                }

                invokeParams[targetIndex] = resolver.resolve(actor, input);
            }

            Object result = node.getMethod().invoke(invokeParams);
            if (result instanceof CommandState) {
                ((CommandState) result).send(actor);
            }

        } catch (ArgumentParseException e) {
            e.getCommandState().send(actor);
        } catch (Exception e) {
            CommandState.ERROR.send(actor);
            throw new RuntimeException(e);
        }
    }

    public CommandState getPreProcessState(CommandActor actor, CommandNode node) {
        if (node.getPermission() != null && !node.getPermission().isEmpty()
                && !actor.hasPermission(node.getPermission())) {
            return CommandState.NO_PERMISSION;
        }

        for (CommandCondition condition : commandManager.commandConditions) {
            CommandState state = condition.preProcessState(actor, node);
            if (state.isError()) {
                return state;
            }
        }

        if (!node.hasExecutor()) {
            return CommandState.syntaxError(node.getFullSyntax());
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
