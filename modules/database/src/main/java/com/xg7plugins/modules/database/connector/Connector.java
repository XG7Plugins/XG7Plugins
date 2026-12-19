package com.xg7plugins.modules.database.connector;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabasePoolConfig;

import java.sql.Connection;

public interface Connector {

    void connect(Plugin plugin, DatabaseConfig config, DatabasePoolConfig poolConfig) throws Exception;

    void disconnect(Plugin plugin) throws Exception;

    Connection getConnection(Plugin plugin) throws Exception;

    ConnectionType getType();

    default boolean isPooled() {
        return getType() != ConnectionType.SQLITE;
    }
}
