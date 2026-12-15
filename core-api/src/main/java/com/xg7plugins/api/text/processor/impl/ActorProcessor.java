package com.xg7plugins.api.text.processor.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;

public class ActorProcessor implements TextProcessor {
    @Override
    public int priority() {
        return 25;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {
        if (text == null || text.isEmpty() || actor == null) return text;
        if (!actor.isPlayer()) return text;

        PlatformPlayer player = actor.asPlayer();

        return text.replace("%player%", player.getName())
                   .replace("%player_uuid%", player.getUniqueId().toString())
                   .replace("%player_locale%", player.getLocale());

    }
}
