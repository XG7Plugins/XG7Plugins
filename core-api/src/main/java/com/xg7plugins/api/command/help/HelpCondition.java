package com.xg7plugins.api.command.help;

import com.xg7plugins.api.actor.CommandActor;

@FunctionalInterface
public interface HelpCondition {

    boolean canRenderFor(CommandActor actor);

}
