package com.xg7plugins.modules.database.connector.connectors;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabasePoolConfig;
import com.xg7plugins.modules.database.connector.Connector;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MySQLConnector implements Connector {

    protected final Map<String, HikariDataSource> connections = new ConcurrentHashMap<>();

    @Override
    public void connect(Plugin plugin, DatabaseConfig config, DatabasePoolConfig poolConfig) throws Exception {
        if (!ConnectionType.MYSQL.isDriverLoaded()) {
            throw new SQLException("MySQL JDBC driver is not loaded");
        }

        plugin.getPluginLogger().info("database", "Connecting " + plugin.id() + " to MySQL database...");

        HikariConfig hikariConfig = setupHikariConfig(plugin, config, poolConfig, ConnectionType.MYSQL);

        HikariDataSource old = connections.put(plugin.id(), new HikariDataSource(hikariConfig));
        if (old != null && !old.isClosed()) old.close();

        plugin.getPluginLogger().info("database", "Successfully connected to MySQL database.");
    }

    @Override
    public void disconnect(Plugin plugin) {
        HikariDataSource dataSource = connections.remove(plugin.id());
        if (dataSource == null) return;

        plugin.getPluginLogger().info("database", "Disconnecting " + plugin.id() + " from SQL database...");
        if (!dataSource.isClosed()) dataSource.close();
    }

    @Override
    public Connection getConnection(Plugin plugin) throws Exception {
        HikariDataSource dataSource = connections.get(plugin.id());
        if (dataSource == null) return null;
        return dataSource.getConnection();
    }

    @Override
    public ConnectionType getType() {
        return ConnectionType.MYSQL;
    }

    protected HikariConfig setupHikariConfig(Plugin plugin, DatabaseConfig config, DatabasePoolConfig poolConfig, ConnectionType type) {
        HikariConfig hikariConfig = new HikariConfig();

        hikariConfig.setDriverClassName(type.getDriverClassName());
        hikariConfig.setJdbcUrl(config.hasURL()
                ? config.getUrl()
                : type.getUrlPrefix() + config.getHost() + ":" + config.getPort() + "/" + config.getDatabase());

        if (config.getUsername() != null && !config.getUsername().trim().isEmpty()) {
            hikariConfig.setUsername(config.getUsername());
            hikariConfig.setPassword(config.getPassword() == null ? "" : config.getPassword());
        }

        hikariConfig.setAutoCommit(poolConfig.isAutoCommit());
        hikariConfig.setMaximumPoolSize(poolConfig.getMaxPoolSize());
        hikariConfig.setMinimumIdle(poolConfig.getMinIdle());
        hikariConfig.setPoolName(plugin.id() + "-pool");
        hikariConfig.setConnectionTimeout(poolConfig.getConnectionTimeout().toMilliseconds());
        hikariConfig.setIdleTimeout(poolConfig.getIdleTimeout().toMilliseconds());
        hikariConfig.setKeepaliveTime(poolConfig.getKeepAliveTime().toMilliseconds());
        hikariConfig.setConnectionTestQuery(poolConfig.getConnectionTestQuery());

        return hikariConfig;
    }
}
