package com.xg7plugins.spigot.actor;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.actor.PlayerRegistry;
import com.xg7plugins.api.platform.Platform;
import org.bukkit.entity.Player;

import java.util.UUID;

public class BukkitPlayerRegistry extends PlayerRegistry<Player> {

    public BukkitPlayerRegistry(Platform platform) {
        super(platform);
    }

    @Override
    protected UUID uuidOf(Player handle) {
        return handle.getUniqueId();
    }

    @Override
    protected PlatformPlayer wrap(Player handle) {
        return new BukkitPlatformPlayer(handle);
    }
}
