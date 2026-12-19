package com.xg7plugins.modules.database.connector.connectors;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabasePoolConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.sql.SQLException;

public class H2Connector extends MySQLConnector {

    @Override
    public void connect(Plugin plugin, DatabaseConfig config, DatabasePoolConfig poolConfig) throws Exception {
        if (!ConnectionType.H2.isDriverLoaded()) {
            throw new SQLException("H2 JDBC driver is not loaded");
        }

        plugin.getPluginLogger().info("database", "Connecting " + plugin.id() + " to H2 database...");

        HikariConfig hikariConfig = setupHikariConfig(plugin, config, poolConfig, ConnectionType.H2);

        if (!config.hasURL()) {
            File folder = plugin.getDataFolder();
            if (!folder.exists()) folder.mkdirs();

            String databaseName = config.getDatabase() == null || config.getDatabase().trim().isEmpty()
                    ? "data"
                    : config.getDatabase().trim();

            File file = new File(folder, databaseName);
            hikariConfig.setJdbcUrl(ConnectionType.H2.getUrlPrefix() + file.getAbsolutePath());
        }

        HikariDataSource old = connections.put(plugin.id(), new HikariDataSource(hikariConfig));
        if (old != null && !old.isClosed()) old.close();

        plugin.getPluginLogger().info("database", "Successfully connected to H2 database.");
    }

    @Override
    public ConnectionType getType() {
        return ConnectionType.H2;
    }
}
