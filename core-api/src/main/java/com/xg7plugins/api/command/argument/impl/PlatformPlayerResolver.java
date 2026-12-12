package com.xg7plugins.api.command.argument.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.plugin.CorePlugin;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class PlatformPlayerResolver implements ArgumentResolver<PlatformPlayer> {
    @Override
    public PlatformPlayer resolve(CommandActor actor, String input) throws ArgumentParseException {
        PlatformPlayer player;

        try {
            player = CorePlugin.get().getPlatform().getPlayer(UUID.fromString(input));
        } catch (IllegalArgumentException ignored) {
            player = CorePlugin.get().getPlatform().getPlayer(input);
        }

        if (player == null) {
            throw new ArgumentParseException(input, CommandState.PLAYER_NOT_FOUND);
        }

        return player;
    }

    public List<String> tabComplete(CommandActor actor, String input) {
        return CorePlugin.get().getPlatform().getOnlinePlayers().stream().map(CommandActor::getName).collect(Collectors.toList());
    }
}
