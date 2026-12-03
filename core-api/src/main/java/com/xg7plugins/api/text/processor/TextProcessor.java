package com.xg7plugins.api.text.processor;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;

public interface TextProcessor {

    int priority();

    String process(Plugin plugin, String text, CommandActor actor);
}
