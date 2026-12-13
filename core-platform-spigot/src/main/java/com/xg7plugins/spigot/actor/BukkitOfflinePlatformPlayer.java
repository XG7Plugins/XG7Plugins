package com.xg7plugins.spigot.actor;

import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

@AllArgsConstructor
@Getter
public class BukkitOfflinePlatformPlayer implements OfflinePlatformPlayer {

    private final OfflinePlayer handle;

    @Override
    public String getName() {
        return handle.getName();
    }

    @Override
    public UUID getUniqueId() {
        return handle.getUniqueId();
    }

    @Override
    public <T> T getHandle() {
        return (T) handle;
    }

    @Override
    public boolean isOnline() {
        return handle.isOnline();
    }
}
