package com.xg7plugins.modules.lang.player;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.repository.Repository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@RequiredArgsConstructor
@Getter
public class LangDataRepository implements Repository<UUID, LangData> {

    private final Plugin plugin;

}
