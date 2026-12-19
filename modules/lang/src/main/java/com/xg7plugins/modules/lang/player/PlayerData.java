package com.xg7plugins.modules.lang.player;

import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class PlayerData implements Entity<UUID> {

    @Pkey
    private UUID playerId;

    private String langId;

    public PlayerData(UUID playerId, String langId) {
        this.playerId = playerId;
        this.langId = langId;
    }

    @Override
    public UUID getID() {
        return playerId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerData)) return false;
        PlayerData that = (PlayerData) o;
        return playerId != null && playerId.equals(that.playerId);
    }

    @Override
    public int hashCode() {
        return playerId == null ? 0 : playerId.hashCode();
    }
}
