package com.xg7plugins.modules.database.connector.connectors;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabasePoolConfig;
import com.xg7plugins.modules.database.connector.Connector;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SQLiteConnector implements Connector {

    protected final Map<String, Connection> connections = new ConcurrentHashMap<>();

    @Override
    public void connect(Plugin plugin, DatabaseConfig config, DatabasePoolConfig poolConfig) throws Exception {
        if (!ConnectionType.SQLITE.isDriverLoaded()) {
            throw new SQLException("SQLite JDBC driver is not loaded");
        }

        plugin.getPluginLogger().info("database", "Connecting " + plugin.id() + " to SQLite database...");

        String jdbcUrl;
        if (config.hasURL()) {
            jdbcUrl = config.getUrl();
        } else {
            File folder = plugin.getDataFolder();
            if (!folder.exists()) folder.mkdirs();

            File file = new File(folder, "data.db");
            if (!file.exists()) file.createNewFile();

            jdbcUrl = ConnectionType.SQLITE.getUrlPrefix() + file.getAbsolutePath();
        }

        Connection connection = DriverManager.getConnection(jdbcUrl);
        connection.setAutoCommit(poolConfig.isAutoCommit());

        Connection old = connections.put(plugin.id(), connection);
        if (old != null && !old.isClosed()) old.close();

        plugin.getPluginLogger().info("database", "Successfully connected to SQLite database.");
    }

    @Override
    public void disconnect(Plugin plugin) throws Exception {
        Connection connection = connections.remove(plugin.id());
        if (connection == null) return;

        plugin.getPluginLogger().info("database", "Disconnecting " + plugin.id() + " from SQLite database...");
        if (!connection.isClosed()) connection.close();
    }

    @Override
    public Connection getConnection(Plugin plugin) throws Exception {
        return connections.get(plugin.id());
    }

    @Override
    public ConnectionType getType() {
        return ConnectionType.SQLITE;
    }
}
