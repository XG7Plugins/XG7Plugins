package com.xg7plugins.api.text.processor.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;
import com.xg7plugins.api.utils.time.TimeParser;

public class TimeProcessor implements TextProcessor {

    @Override
    public int priority() {
        return 30;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {
        if (!text.contains("@")) return text;

        try {
            return TimeParser.remainingTimeForValue(text);
        } catch (TimeParser.TimeParseException e) {
            plugin.getPluginLogger().severe("Failed to parse time in text: " + text + ". Error: " + e.getMessage());
            return text;
        }
    }

}
