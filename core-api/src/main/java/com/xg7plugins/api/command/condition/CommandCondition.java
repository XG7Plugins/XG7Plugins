package com.xg7plugins.api.command.condition;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.Plugin;

public interface CommandCondition {

    default boolean shouldRegister(Plugin plugin, CommandNode node) {
        return true;
    }

    default CommandState preProcessState(CommandActor actor, CommandNode node, CommandMethod exec) {
        return CommandState.FINE;
    }

}
