package com.xg7plugins.modules.lang.player;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.repository.Repository;

import java.util.UUID;

public class PlayerDataRepository implements Repository<UUID, PlayerData> {

    private final Plugin plugin;

    public PlayerDataRepository(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    @Override
    public Class<PlayerData> getEntityClass() {
        return PlayerData.class;
    }
}
