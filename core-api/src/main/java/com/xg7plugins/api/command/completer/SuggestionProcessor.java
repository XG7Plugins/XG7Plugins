package com.xg7plugins.api.command.completer;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.node.CommandNode;

import java.util.List;

@FunctionalInterface
public interface SuggestionProcessor {
    List<String> process(CommandActor actor, CommandNode node, CommandArg arg, List<String> suggestions);
}