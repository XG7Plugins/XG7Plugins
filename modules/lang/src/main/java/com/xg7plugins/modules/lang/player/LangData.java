package com.xg7plugins.modules.lang.player;

import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.Pkey;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class LangData implements Entity<UUID> {

    @Pkey
    @EqualsAndHashCode.Include
    private UUID playerId;

    private String langId;

    @Override
    public UUID getID() {
        return playerId;
    }
}
