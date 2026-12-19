package com.xg7plugins.api.text.processor.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;
import com.xg7plugins.api.utils.Variables;

public class VariableProcessor implements TextProcessor {
    @Override
    public int priority() {
        return 30;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {

        if (actor.isPlayer()) text = Variables.replaceAllVariables(actor.asPlayer().getUniqueId(), text);

        return Variables.replaceGlobalVariables(text);

    }
}
