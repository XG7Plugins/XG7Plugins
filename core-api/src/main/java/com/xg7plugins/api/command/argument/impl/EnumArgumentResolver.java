package com.xg7plugins.api.command.argument.impl;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.argument.ArgumentResolver;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class EnumArgumentResolver<E extends Enum<E>> implements ArgumentResolver<E> {

    private final Class<E> enumClass;
    private final List<String> constantNames;

    public EnumArgumentResolver(Class<E> enumClass) {
        this.enumClass = enumClass;
        this.constantNames = Arrays.stream(enumClass.getEnumConstants())
                .map(e -> StringCases.toLowerCase(e.name()))
                .collect(Collectors.toList());
    }

    @Override
    public E resolve(CommandActor actor, String input) throws ArgumentParseException {
        try {
            return Enum.valueOf(enumClass, StringCases.toUpperCase(input.trim()));
        } catch (IllegalArgumentException e) {
            throw new ArgumentParseException(input, CommandState.typeError(input, enumClass.getSimpleName()));
        }
    }

    @Override
    public List<String> tabComplete(CommandActor actor, String input) {
        return constantNames;
    }
}
