package com.xg7plugins.api.command;

import com.xg7plugins.api.actor.CommandActor;

import java.lang.annotation.Annotation;

@FunctionalInterface
public interface CommandCondition {
    boolean test(CommandActor actor);

    default void init(Annotation annotation) {

    }

    default CommandState getErrorState() {
        return CommandState.ERROR;
    }

}
