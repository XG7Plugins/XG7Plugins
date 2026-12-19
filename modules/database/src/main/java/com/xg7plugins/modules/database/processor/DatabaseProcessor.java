package com.xg7plugins.modules.database.processor;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;
import com.xg7plugins.modules.database.query.Query;
import com.xg7plugins.modules.database.query.QueryResult;
import com.xg7plugins.modules.database.query.Transaction;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.*;

public class DatabaseProcessor {

    private final DatabaseManager databaseManager;

    public DatabaseProcessor(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    private int queryTimeoutSeconds() {
        long millis = databaseManager.getPoolConfig().getConnectionTimeout().toMilliseconds();
        return (int) Math.max(1L, millis / 1000L);
    }

    private void setParam(PreparedStatement ps, int index, Object value) throws SQLException {
        if (value == null) {
            ps.setObject(index, null);
            return;
        }
        if (value instanceof UUID) {
            ps.setString(index, value.toString());
            return;
        }
        if (value instanceof Enum) {
            ps.setString(index, ((Enum<?>) value).name());
            return;
        }
        if (value instanceof Time) {
            ps.setLong(index, ((Time) value).toMilliseconds());
            return;
        }
        ps.setObject(index, value);
    }

    public void processTransaction(Transaction transaction) throws Exception {
        if (transaction == null) throw new NullPointerException("Transaction is null");
        if (databaseManager == null) {
            NullPointerException ex = new NullPointerException("Database manager is null");
            if (transaction.getError() != null) transaction.getError().accept(ex);
            throw ex;
        }

        Plugin plugin = transaction.getPlugin();
        Connection connection = databaseManager.getConnection(plugin);

        if (connection == null) {
            RuntimeException ex = new RuntimeException("Failed to get a database connection for plugin: " + plugin.id());
            if (transaction.getError() != null) transaction.getError().accept(ex);
            throw ex;
        }

        synchronized (connection) {
            PreparedStatement ps = null;
            String currentQuery = "";

            try {
                for (Pair<String, List<Object>> query : transaction.getQueries()) {
                    currentQuery = query.getFirst();
                    ps = connection.prepareStatement(currentQuery);
                    ps.setQueryTimeout(queryTimeoutSeconds());

                    List<Object> params = query.getSecond();
                    for (int i = 0; i < params.size(); i++) {
                        setParam(ps, i + 1, params.get(i));
                    }

                    ps.executeUpdate();
                    ps.close();
                    ps = null;
                }

                connection.commit();
                databaseManager.clearCache(plugin);

                if (transaction.getSuccess() != null) {
                    transaction.getSuccess().run();
                }
            } catch (SQLException e) {
                plugin.getPluginLogger().severe("Error while processing transaction query: " + currentQuery + " - " + e.getMessage(), e);

                try {
                    connection.rollback();
                    if (ps != null) {
                        try {
                            ps.close();
                        } catch (SQLException ignored) {
                        }
                    }
                    if (transaction.getError() != null) {
                        transaction.getError().accept(e);
                    }
                } catch (SQLException rollbackError) {
                    plugin.getPluginLogger().severe("Error rolling back transaction: " + rollbackError.getMessage(), rollbackError);
                    throw new RuntimeException(rollbackError);
                }

                throw new RuntimeException(e);
            } finally {
                if (ps != null) {
                    try {
                        ps.close();
                    } catch (SQLException ignored) {
                    }
                }
                databaseManager.releaseConnection(plugin, connection);
            }
        }
    }

    public QueryResult processQuery(Query query) throws Exception {
        if (query == null) throw new NullPointerException("Query is null");
        if (databaseManager == null) {
            NullPointerException ex = new NullPointerException("Database manager is null");
            if (query.getError() != null) query.getError().accept(ex);
            throw ex;
        }

        Plugin plugin = query.getPlugin();
        Connection connection = databaseManager.getConnection(plugin);

        if (connection == null) {
            RuntimeException ex = new RuntimeException("Failed to get a database connection for plugin: " + plugin.id());
            if (query.getError() != null) query.getError().accept(ex);
            throw ex;
        }

        synchronized (connection) {
            try (PreparedStatement ps = connection.prepareStatement(query.getQuery())) {
                ps.setQueryTimeout(queryTimeoutSeconds());

                for (int i = 0; i < query.getParams().size(); i++) {
                    setParam(ps, i + 1, query.getParams().get(i));
                }

                try (ResultSet rs = ps.executeQuery()) {
                    List<Map<String, Object>> results = new ArrayList<>();
                    ResultSetMetaData metaData = rs.getMetaData();
                    int columnCount = metaData.getColumnCount();

                    while (rs.next()) {
                        Map<String, Object> map = new HashMap<>();

                        for (int i = 1; i <= columnCount; i++) {
                            String tableName = metaData.getTableName(i);
                            String columnName = metaData.getColumnName(i);

                            if (tableName == null || tableName.isEmpty()) {
                                tableName = query.getInitialTable();
                            }

                            Object value = rs.getObject(i);
                            String qualified = StringCases.toLowerCase((tableName + "." + columnName));
                            map.put(qualified, value);

                            String plain = StringCases.toLowerCase(columnName);
                            if (!map.containsKey(plain)) {
                                map.put(plain, value);
                            }
                        }

                        results.add(map);
                    }

                    return new QueryResult(plugin, databaseManager, results.iterator());
                }
            } catch (SQLException e) {
                if (query.getError() != null) {
                    query.getError().accept(new RuntimeException("Error while processing query: " + query.getQuery(), e));
                }
                throw new RuntimeException(e);
            } finally {
                databaseManager.releaseConnection(plugin, connection);
            }
        }
    }

    public boolean exists(Plugin plugin, Class<? extends Entity> table, Object id) {
        if (plugin == null || table == null || id == null) return false;

        if (databaseManager.containsCachedEntity(plugin, id.toString()).join()) {
            return true;
        }

        String idColumn = getPrimaryKeyColumnName(table);
        if (idColumn == null) return false;

        String tableName = table.isAnnotationPresent(Table.class) ? table.getAnnotation(Table.class).name() : table.getSimpleName();
        String sql = "SELECT 1 FROM " + tableName + " WHERE " + idColumn + " = ?";

        Connection connection = null;
        try {
            connection = databaseManager.getConnection(plugin);
            if (connection == null) return false;

            synchronized (connection) {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setQueryTimeout(queryTimeoutSeconds());
                    setParam(ps, 1, id);

                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next();
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            if (connection != null) databaseManager.releaseConnection(plugin, connection);
        }
    }

    private String getPrimaryKeyColumnName(Class<?> table) {
        for (Field field : table.getDeclaredFields()) {
            if (field.isAnnotationPresent(Pkey.class)) {
                if (field.isAnnotationPresent(Column.class)) {
                    return field.getAnnotation(Column.class).name();
                }
                return field.getName();
            }
        }
        return null;
    }
}
