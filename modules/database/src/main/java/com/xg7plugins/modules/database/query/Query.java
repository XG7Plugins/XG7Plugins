package com.xg7plugins.modules.database.query;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.database.entity.Column;
import com.xg7plugins.modules.database.entity.Entity;
import com.xg7plugins.modules.database.entity.FKey;
import com.xg7plugins.modules.database.entity.Pkey;
import com.xg7plugins.modules.database.entity.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.*;
import java.util.function.Consumer;

public class Query {

    @Getter
    private final String initialTable;
    private final List<Pair<JoinType, String>> joinTables;
    private final List<Pair<String, List<String>>> columns = new ArrayList<>();
    private boolean selectAll = false;
    @Getter
    private final List<Object> params = new ArrayList<>();
    private String where;
    private final Map<String, String> conditions = new HashMap<>();
    private String additionalCommands;

    @Getter
    private Consumer<Exception> error;

    @Getter
    private Consumer<QueryResult> result;

    @Getter
    private final Plugin plugin;

    @Getter
    private String query;

    public Query(Plugin plugin, String table) {
        this.plugin = plugin;
        this.initialTable = table;
        this.joinTables = new ArrayList<>();
    }

    public static Query selectFrom(Plugin plugin, String table) {
        return new Query(plugin, table);
    }

    public static Query selectFrom(Plugin plugin, Class<? extends Entity<?>> entityClass) {
        return new Query(plugin, tableName(entityClass));
    }

    public static Query selectFrom(Plugin plugin, Class<? extends Entity<?>> entityClass, Object id) {
        Objects.requireNonNull(id, "ID cannot be null");

        String initialTable = tableName(entityClass);
        Query query = new Query(plugin, initialTable);
        query.allColumns();

        String idColumn = getPrimaryKeyColumn(entityClass);
        if (idColumn == null) {
            throw new IllegalStateException("Primary key not found for " + entityClass.getSimpleName());
        }

        selectNestedLists(query, entityClass, idColumn);

        query.where(initialTable + "." + idColumn + " = ?");
        query.params(id);

        return query;
    }

    public static Query selectAllFrom(Plugin plugin, Class<? extends Entity<?>> entityClass) {
        String initialTable = tableName(entityClass);
        Query query = new Query(plugin, initialTable);
        query.allColumns();

        String idColumn = getPrimaryKeyColumn(entityClass);
        if (idColumn != null) {
            selectNestedLists(query, entityClass, idColumn);
        }

        return query;
    }

    private static String tableName(Class<?> clazz) {
        Table table = clazz.getAnnotation(Table.class);
        return (table != null && !table.name().isEmpty())
                ? table.name().toLowerCase(Locale.ROOT)
                : StringCases.toSnakeCase(clazz.getSimpleName());
    }

    private static String columnName(Field field) {
        Column column = field.getAnnotation(Column.class);
        return (column != null && !column.name().isEmpty())
                ? column.name().toLowerCase(Locale.ROOT)
                : StringCases.toSnakeCase(field.getName());
    }

    private static String getPrimaryKeyColumn(Class<?> clazz) {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(Pkey.class)) {
                return columnName(field);
            }
        }
        return null;
    }

    private static void selectNestedLists(Query query, Class<?> listClass, String localId) {
        for (Field nestedField : listClass.getDeclaredFields()) {
            nestedField.setAccessible(true);

            if (!Collection.class.isAssignableFrom(nestedField.getType())) continue;

            ParameterizedType nestedType = (ParameterizedType) nestedField.getGenericType();
            Class<?> nestedListClass = (Class<?>) nestedType.getActualTypeArguments()[0];

            if (!Entity.class.isAssignableFrom(nestedListClass)) continue;

            String tableName = tableName(listClass);
            String listTableName = tableName(nestedListClass);

            query.leftJoin(listTableName);

            String idColumn = null;
            String fkeyColumn = null;

            for (Field field : nestedListClass.getDeclaredFields()) {
                field.setAccessible(true);
                if (field.isAnnotationPresent(FKey.class)) {
                    fkeyColumn = columnName(field);
                    continue;
                }

                if (field.isAnnotationPresent(Pkey.class)) {
                    idColumn = columnName(field);
                }
            }

            if (idColumn == null) throw new IllegalStateException("Primary key not found for " + listTableName);
            if (fkeyColumn == null) throw new IllegalStateException("Foreign key not found for " + listTableName);

            query.on(tableName + "." + localId + " = " + listTableName + "." + fkeyColumn);

            selectNestedLists(query, nestedListClass, idColumn);
        }
    }

    public Query allColumns() {
        this.selectAll = true;
        return this;
    }

    @SafeVarargs
    public final Query columns(Pair<String, List<String>>... columns) {
        this.columns.addAll(Arrays.asList(columns));
        return this;
    }

    public Query innerJoin(String table) {
        this.joinTables.add(new Pair<>(JoinType.INNER_JOIN, table));
        return this;
    }

    public Query leftJoin(String table) {
        this.joinTables.add(new Pair<>(JoinType.LEFT_JOIN, table));
        return this;
    }

    public Query rightJoin(String table) {
        this.joinTables.add(new Pair<>(JoinType.RIGHT_JOIN, table));
        return this;
    }

    public Query fullJoin(String table) {
        this.joinTables.add(new Pair<>(JoinType.FULL_JOIN, table));
        return this;
    }

    public Query additionalCommands(String additionalCommands) {
        this.additionalCommands = additionalCommands;
        return this;
    }

    public Query on(String condition) {
        this.conditions.put(this.joinTables.get(this.joinTables.size() - 1).getSecond(), condition);
        return this;
    }

    public Query where(String condition) {
        this.where = condition;
        return this;
    }

    public Query params(Object... params) {
        Collections.addAll(this.params, params);
        return this;
    }

    public Query onError(Consumer<Exception> error) {
        this.error = error;
        return this;
    }

    public Query onResult(Consumer<QueryResult> result) {
        this.result = result;
        return this;
    }

    public QueryResult process() throws Exception {
        return process(DatabaseModule.manager());
    }

    public QueryResult process(DatabaseManager manager) throws Exception {
        StringBuilder builder = new StringBuilder("SELECT ");

        if (this.selectAll || this.columns.isEmpty()) {
            builder.append("*");
        } else {
            boolean firstColumn = true;
            for (Pair<String, List<String>> entry : this.columns) {
                String table = entry.getFirst();
                List<String> columns = entry.getSecond();

                for (String column : columns) {
                    if (!firstColumn) builder.append(", ");
                    builder.append(table).append(".").append(column);
                    firstColumn = false;
                }
            }
        }

        builder.append(" FROM ").append(initialTable);

        for (Pair<JoinType, String> table : this.joinTables) {
            builder.append(" ").append(table.getFirst().getSql()).append(" ").append(table.getSecond());
            if (conditions.containsKey(table.getSecond())) {
                builder.append(" ON ").append(conditions.get(table.getSecond()));
            }
        }

        if (this.where != null && !this.where.isEmpty()) {
            builder.append(" WHERE ").append(this.where);
        }

        if (this.additionalCommands != null && !this.additionalCommands.isEmpty()) {
            builder.append(" ").append(additionalCommands);
        }

        this.query = builder.toString();

        QueryResult queryResult = manager.getProcessor().processQuery(this);

        if (this.result != null) {
            this.result.accept(queryResult);
        }

        return queryResult;
    }

    @Getter
    @AllArgsConstructor
    enum JoinType {
        INNER_JOIN("INNER JOIN"),
        LEFT_JOIN("LEFT JOIN"),
        RIGHT_JOIN("RIGHT JOIN"),
        FULL_JOIN("FULL JOIN");

        private final String sql;
    }
}