package com.xg7plugins.spigot.text.processor;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;
import me.clip.placeholderapi.PlaceholderAPI;

public class PlaceholderAPIProcessor implements TextProcessor {
    @Override
    public int priority() {
        return 20;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {

        if (!actor.isPlayer()) return text;

        return PlaceholderAPI.setPlaceholders(actor.getHandle(), text);
    }
}
