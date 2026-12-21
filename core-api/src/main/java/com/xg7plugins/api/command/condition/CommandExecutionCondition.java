package com.xg7plugins.api.command.condition;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;

@FunctionalInterface
public interface CommandExecutionCondition {
    CommandState test(CommandActor actor, CommandNode node, CommandMethod exec);
}
