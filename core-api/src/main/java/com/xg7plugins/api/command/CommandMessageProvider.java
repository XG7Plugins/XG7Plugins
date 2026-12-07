package com.xg7plugins.api.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;

@FunctionalInterface
public interface CommandMessageProvider {

    String resolve(Plugin plugin, CommandActor actor, String statusCode);
}