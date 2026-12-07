package com.xg7plugins.api.command.node;

import com.xg7plugins.api.actor.CommandActor;

import java.util.Collections;
import java.util.List;

public interface ArgumentResolver<T> {

    T parse(CommandActor actor, String input) throws ArgumentParseException;

    default List<String> tabComplete(CommandActor actor, String currentInput) {
        return Collections.emptyList();
    }

}
