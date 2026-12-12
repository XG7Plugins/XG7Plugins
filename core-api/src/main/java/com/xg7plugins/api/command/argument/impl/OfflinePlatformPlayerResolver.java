package com.xg7plugins.api.command.argument.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.plugin.CorePlugin;

import java.util.UUID;

public class OfflinePlatformPlayerResolver implements ArgumentResolver<OfflinePlatformPlayer> {
    @Override
    public OfflinePlatformPlayer resolve(CommandActor actor, String input) {
        OfflinePlatformPlayer player;

        try {
            player = CorePlugin.get().getPlatform().getOfflinePlatformPlayer(UUID.fromString(input));
        } catch (IllegalArgumentException ignored) {
            player = CorePlugin.get().getPlatform().getOfflinePlatformPlayer(input);
        }

        return player;
    }
}
