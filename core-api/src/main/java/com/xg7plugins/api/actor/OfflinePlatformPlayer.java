package com.xg7plugins.api.actor;

import com.xg7plugins.api.plugin.CorePlugin;

import java.util.UUID;

public interface OfflinePlatformPlayer {
    String getName();
    UUID getUniqueId();
    <T> T getHandle();

    boolean isOnline();

    default PlatformPlayer getPlayer() {
        return CorePlugin.get().getPlatform().getPlayer(getUniqueId());
    }
}
