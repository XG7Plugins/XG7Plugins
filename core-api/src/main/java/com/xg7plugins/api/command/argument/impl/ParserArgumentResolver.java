package com.xg7plugins.api.command.argument.impl;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.utils.Parser;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RequiredArgsConstructor
public class ParserArgumentResolver<T> implements ArgumentResolver<T> {

    private final Parser parser;

    @Override
    public T resolve(CommandActor actor, String input) throws ArgumentParseException {
        try {
            if (parser == Parser.CHAR && input.length() != 1) {
                throw new ArgumentParseException(input, CommandState.typeError(input, "char"));
            }
            return parser.convert(input);
        }catch (Exception e) {
            throw new ArgumentParseException(input, CommandState.typeError(input, StringCases.toLowerCase(parser.name())));
        }
    }

    @Override
    public List<String> tabComplete(CommandActor actor, String input) {
        if (parser.isBoolean()) {
            return Arrays.asList("true", "false");
        }
        return Collections.emptyList();
    }
}