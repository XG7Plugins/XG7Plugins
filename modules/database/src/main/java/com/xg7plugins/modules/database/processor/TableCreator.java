package com.xg7plugins.modules.database.processor;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.database.ConnectionType;
import com.xg7plugins.modules.database.DatabaseConfig;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.FKey;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static com.xg7plugins.api.utils.StringCases.toSnakeCase;

public class TableCreator {

    private static final Map<Class<?>, String> TYPE_MAP = new HashMap<>();

    static {
        TYPE_MAP.put(String.class, "VARCHAR");
        TYPE_MAP.put(char.class, "CHAR");
        TYPE_MAP.put(Character.class, "CHAR");
        TYPE_MAP.put(int.class, "INT");
        TYPE_MAP.put(Integer.class, "INT");
        TYPE_MAP.put(long.class, "BIGINT");
        TYPE_MAP.put(Long.class, "BIGINT");
        TYPE_MAP.put(float.class, "FLOAT");
        TYPE_MAP.put(Float.class, "FLOAT");
        TYPE_MAP.put(double.class, "DOUBLE");
        TYPE_MAP.put(Double.class, "DOUBLE");
        TYPE_MAP.put(boolean.class, "BOOLEAN");
        TYPE_MAP.put(Boolean.class, "BOOLEAN");
        TYPE_MAP.put(byte[].class, "BLOB");
        TYPE_MAP.put(Time.class, "BIGINT");
        TYPE_MAP.put(UUID.class, "UUID");
    }

    private final DatabaseManager databaseManager;

    public TableCreator(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public static String getSQLType(Class<?> clazz, int size) {
        if (clazz.isEnum()) {
            return "VARCHAR(" + (size < 1 ? 255 : size) + ")";
        }

        String type = TYPE_MAP.get(clazz);
        if (type == null) return null;

        switch (type) {
            case "VARCHAR":
                int finalSize = (size < 1) ? (clazz == UUID.class ? 36 : 255) : size;
                return "VARCHAR(" + finalSize + ")";
            case "INT":
                return "INT";
            case "BIGINT":
                return "BIGINT";
            case "UUID":
                return "VARCHAR(" + (size < 1 ? 36 : size) + ")";
            default:
                return type;
        }
    }

    public CompletableFuture<Void> createTableOf(Plugin plugin, Class<? extends Entity<?>> clazz) {
        try {
            clazz.getDeclaredConstructor();
        } catch (NoSuchMethodException e) {
            throw new IllegalEntityException(clazz);
        }

        return CompletableFuture.runAsync(() -> createTableSync(plugin, clazz), DatabaseModule.databaseExecutor());
    }

    @SuppressWarnings("unchecked")
    private void createTableSync(Plugin plugin, Class<? extends Entity<?>> clazz) {
        plugin.getPluginLogger().info("database", "Checking table for entity " + clazz.getSimpleName() + " ...");

        try {
            StringBuilder query = new StringBuilder();
            Table tableAnn = clazz.getAnnotation(Table.class);
            String tableName = (tableAnn != null && !tableAnn.name().isEmpty())
                    ? tableAnn.name()
                    : toSnakeCase(clazz.getSimpleName());
            query.append("CREATE TABLE IF NOT EXISTS ").append(tableName).append("(");

            List<Class<? extends Entity<?>>> children = new ArrayList<>();
            List<String> fkeys = new ArrayList<>();
            List<Field> fields = new ArrayList<>(Arrays.asList(clazz.getDeclaredFields()));

            int i = 0;
            while (i < fields.size()) {
                Field field = fields.get(i++);
                field.setAccessible(true);

                if (Modifier.isTransient(field.getModifiers())) continue;

                Column colAnn = field.getAnnotation(Column.class);
                String columnName = (colAnn != null && !colAnn.name().isEmpty())
                        ? colAnn.name()
                        : toSnakeCase(field.getName());
                int size = colAnn != null ? colAnn.length() : -1;

                if (Collection.class.isAssignableFrom(field.getType())) {
                    ParameterizedType parameterizedType = (ParameterizedType) field.getGenericType();
                    Class<?> genericType = (Class<?>) parameterizedType.getActualTypeArguments()[0];
                    if (Entity.class.isAssignableFrom(genericType)) {
                        children.add((Class<? extends Entity<?>>) genericType);
                    }
                    continue;
                }

                String sqlType = getSQLType(field.getType(), size);
                if (sqlType == null) {
                    Collections.addAll(fields, field.getType().getDeclaredFields());
                    continue;
                }

                query.append(columnName).append(" ").append(sqlType);

                if (field.isAnnotationPresent(Pkey.class)) query.append(" PRIMARY KEY");

                query.append(", ");

                if (field.isAnnotationPresent(FKey.class)) {
                    FKey fKey = field.getAnnotation(FKey.class);
                    String referenceName = fKey.origin_table().isAnnotationPresent(Table.class)
                            ? fKey.origin_table().getAnnotation(Table.class).name()
                            : fKey.origin_table().getSimpleName();

                    fkeys.add("FOREIGN KEY (" + columnName + ") REFERENCES " + referenceName + "(" + fKey.origin_column() + ") ON DELETE CASCADE");
                }
            }

            fkeys.forEach(fkey -> query.append(fkey).append(", "));

            if (query.toString().endsWith(", ")) query.setLength(query.length() - 2);

            query.append(")");

            Connection connection = databaseManager.getConnection(plugin);
            if (connection == null) {
                plugin.getPluginLogger().severe("Failed to get database connection to create table for " + clazz.getSimpleName());
                return;
            }

            synchronized (connection) {
                try (PreparedStatement stmt = connection.prepareStatement(query.toString())) {
                    stmt.executeUpdate();
                    connection.commit();
                } catch (SQLException e) {
                    try {
                        connection.rollback();
                    } catch (SQLException rollbackError) {
                        plugin.getPluginLogger().severe("Error rolling back table creation: " + rollbackError.getMessage(), rollbackError);
                    }
                    throw e;
                } finally {
                    databaseManager.releaseConnection(plugin, connection);
                }
            }

            plugin.getPluginLogger().info("database", "Table for entity " + clazz.getSimpleName() + " created successfully.");

            for (Class<? extends Entity<?>> child : children) {
                createTableSync(plugin, child);
            }
        } catch (Throwable e) {
            plugin.getPluginLogger().severe("Failed to create table for entity " + clazz.getSimpleName() + ": " + e.getMessage(), e);
            throw new RuntimeException(e);
        }
    }
}
