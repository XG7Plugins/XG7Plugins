package com.xg7plugins.api.command.argument;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;

import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public interface ArgumentResolver<T> {

    T resolve(CommandActor actor, String input) throws ArgumentParseException;

    default List<String> tabComplete(CommandActor actor, String input) {
        return Collections.emptyList();
    }

    // Fábrica para resolvers simples sem tabComplete (ex: UUID, LocalDate, Pattern)
    static <T> ArgumentResolver<T> of(Function<String, T> parser, String typeName) {
        return (actor, input) -> {
            try {
                return parser.apply(input);
            } catch (Exception e) {
                throw new ArgumentParseException(input, CommandState.typeError(input, typeName));
            }
        };
    }

    static <T> ArgumentResolver<T> of(Function<String, T> parser, String typeName, BiFunction<CommandActor, String, List<String>> completer) {
        return new ArgumentResolver<T>() {
            @Override
            public T resolve(CommandActor actor, String input) throws ArgumentParseException {
                try {
                    return parser.apply(input);
                } catch (Exception e) {
                    throw new ArgumentParseException(input, CommandState.typeError(input, typeName));
                }
            }

            @Override
            public List<String> tabComplete(CommandActor actor, String input) {
                return completer.apply(actor, input);
            }
        };
    }
}
