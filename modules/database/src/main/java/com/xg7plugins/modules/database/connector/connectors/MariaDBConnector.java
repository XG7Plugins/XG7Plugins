package com.xg7plugins.modules.database.connector.connectors;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabasePoolConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.SQLException;

public class MariaDBConnector extends MySQLConnector {

    @Override
    public void connect(Plugin plugin, DatabaseConfig config, DatabasePoolConfig poolConfig) throws Exception {
        if (!ConnectionType.MARIADB.isDriverLoaded()) {
            throw new SQLException("MariaDB JDBC driver is not loaded");
        }

        plugin.getPluginLogger().info("database", "Connecting " + plugin.id() + " to MariaDB database...");

        HikariConfig hikariConfig = setupHikariConfig(plugin, config, poolConfig, ConnectionType.MARIADB);

        HikariDataSource old = connections.put(plugin.id(), new HikariDataSource(hikariConfig));
        if (old != null && !old.isClosed()) old.close();

        plugin.getPluginLogger().info("database", "Successfully connected to MariaDB database.");
    }

    @Override
    public ConnectionType getType() {
        return ConnectionType.MARIADB;
    }
}
