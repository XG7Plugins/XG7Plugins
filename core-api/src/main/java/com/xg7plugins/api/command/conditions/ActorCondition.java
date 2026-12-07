package com.xg7plugins.api.command.conditions;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandCondition;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.annotation.conditions.OnlyConsole;
import com.xg7plugins.api.command.annotation.conditions.OnlyPlayer;

import java.lang.annotation.Annotation;

public class ActorCondition implements CommandCondition {

    private Annotation annotation;

    @Override
    public boolean test(CommandActor actor) {
        if (annotation == null) return false;
        if (annotation.annotationType() == OnlyPlayer.class) {
            return actor instanceof PlatformPlayer;
        }
        if (annotation.annotationType() == OnlyConsole.class) {
            return !(actor instanceof PlatformPlayer);
        }
        return false;
    }

    public void init(Annotation annotation) {
        this.annotation = annotation;
    }

    public CommandState getErrorState() {
        if (annotation != null && annotation.annotationType() == OnlyConsole.class) {
            return CommandState.IS_A_PLAYER;
        }
        return CommandState.NOT_A_PLAYER;
    }

}
