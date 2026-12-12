package com.xg7plugins.api.command.condition.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.annotation.conditions.OnlyConsole;
import com.xg7plugins.api.command.annotation.conditions.OnlyPlayer;
import com.xg7plugins.api.command.condition.CommandCondition;
import com.xg7plugins.api.command.node.CommandNode;

public class ActorCondition implements CommandCondition {

    public CommandState canExecute(CommandActor actor, CommandNode node) {

        if (node.getMethod() != null) {
            if (node.getMethod().hasAnnotation(OnlyConsole.class) && actor instanceof PlatformPlayer) {
                return CommandState.IS_A_PLAYER;
            }
            if (node.getMethod().hasAnnotation(OnlyPlayer.class) && !(actor instanceof PlatformPlayer)) {
                return CommandState.NOT_A_PLAYER;
            }
        }

        if (node.getHolderClass().hasAnnotation(OnlyPlayer.class) && !(actor instanceof PlatformPlayer)) {
            return CommandState.NOT_A_PLAYER;
        }
        if (node.getHolderClass().hasAnnotation(OnlyConsole.class) && actor instanceof PlatformPlayer) {
            return CommandState.IS_A_PLAYER;
        }

        return CommandState.FINE;
    }

}
