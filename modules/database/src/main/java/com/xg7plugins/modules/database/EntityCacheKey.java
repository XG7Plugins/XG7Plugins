package com.xg7plugins.modules.database;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@EqualsAndHashCode
public final class EntityCacheKey {

    private final String pluginId;
    private final String table;
    private final Object entityId;

    public static EntityCacheKey of(String pluginId, String table, Object entityId) {
        return new EntityCacheKey(pluginId, table, entityId);
    }

    @Override
    public String toString() {
        return pluginId + ":" + table + ":" + entityId;
    }
}