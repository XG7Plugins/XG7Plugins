package com.xg7plugins.api.command.condition.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.annotation.conditions.OnlyConsole;
import com.xg7plugins.api.command.annotation.conditions.OnlyPlayer;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;

public class ActorCondition implements CommandExecutionCondition {

    @Override
    public CommandState test(CommandActor actor, CommandNode node, CommandMethod commandMethod) {

        if (commandMethod != null) {
            if (commandMethod.getMethod().hasAnnotation(OnlyConsole.class)) {
                return actor.isPlayer() ? CommandState.IS_A_PLAYER : CommandState.FINE;
            }
            if (commandMethod.getMethod().hasAnnotation(OnlyPlayer.class)) {
                return !actor.isPlayer() ? CommandState.NOT_A_PLAYER : CommandState.FINE;
            }
        }

        if (node.getHolderClass() != null) {
            if (node.getHolderClass().hasAnnotation(OnlyPlayer.class) && !actor.isPlayer()) {
                return CommandState.NOT_A_PLAYER;
            }
            if (node.getHolderClass().hasAnnotation(OnlyConsole.class) && actor.isPlayer()) {
                return CommandState.IS_A_PLAYER;
            }
        }

        return CommandState.FINE;
    }

}
